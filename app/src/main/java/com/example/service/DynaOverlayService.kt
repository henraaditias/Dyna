package com.example.service

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.DynaApplication
import com.example.MainActivity
import com.example.R
import com.example.domain.model.ActivityType
import com.example.domain.model.IdlePlacement
import com.example.platform.notifications.DynaNotificationListenerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class DynaOverlayService : Service() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var autoCollapseJob: Job? = null
  private var autoDimJob: Job? = null
  private var systemEventsReceiver: BroadcastReceiver? = null

  override fun onCreate() {
    super.onCreate()
    createNotificationChannel()
    val container = (application as DynaApplication).container

    if (!Settings.canDrawOverlays(this)) {
      serviceScope.launch { container.settingsRepository.setOverlayEnabled(false) }
      stopSelf()
      return
    }

    val notification = buildForegroundNotification()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      startForeground(
        NOTIFICATION_ID,
        notification,
        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
      )
    } else {
      startForeground(NOTIFICATION_ID, notification)
    }

    syncDeviceState()
    registerSystemEventsReceiver()

    container.batteryMonitor.start()
    container.weatherAndPrayerProvider.refreshSchedule()
    container.mediaSessionMonitor.start(
      ComponentName(this, DynaNotificationListenerService::class.java)
    )
    serviceScope.launch {
      container.weatherAndPrayerProvider.refreshWeather(force = false)
    }
    container.overlayWindowController.attachIfPermitted(topOffsetDp = 10f, horizontalOffsetDp = 0f)

    // Observe appearance updates live so sliders/themes/placement immediately reflect at top
    serviceScope.launch {
      combine(
          container.settingsRepository.settings,
          container.activityRepository.isIslandHidden,
        ) { settings, hidden -> settings to hidden }
        .collectLatest { (settings, hidden) ->
          container.permissionStateProvider.refresh()
          if (!Settings.canDrawOverlays(this@DynaOverlayService)) {
            container.overlayWindowController.detach()
            container.settingsRepository.setOverlayEnabled(false)
            stopSelf()
            return@collectLatest
          }
          if (!settings.isOverlayEnabled) {
            container.overlayWindowController.detach()
            stopSelf()
            return@collectLatest
          }
          val effectiveTopOffset =
            when {
              hidden -> settings.appearance.hiddenOffsetY.coerceIn(0f, 140f)
              settings.appearance.idlePlacement == IdlePlacement.FIXED_TOP ->
                if (settings.appearance.punchHoleModeEnabled) 4f else 0f
              else -> settings.appearance.topOffsetDp
            }
          val effectiveHorizontalOffset =
            if (hidden) settings.appearance.hiddenOffsetX.coerceIn(-160f, 160f)
            else settings.appearance.horizontalOffsetDp
          container.overlayWindowController.attachIfPermitted(
            topOffsetDp = effectiveTopOffset,
            horizontalOffsetDp = effectiveHorizontalOffset,
          )
        }
    }

    // Hide overlay on lock screen and in landscape unless showing a temporary notification
    serviceScope.launch {
      combine(
          container.activityRepository.isDeviceLocked,
          container.activityRepository.isLandscape,
          container.activityRepository.currentActivity,
        ) { locked, landscape, activity ->
          !(locked || (landscape && activity.type != ActivityType.NOTIFICATION))
        }
        .collectLatest { shouldBeVisible ->
          container.overlayWindowController.setVisible(shouldBeVisible)
        }
    }

    // Actively mirror system microphone mute changes while a real VoIP/WhatsApp call is active
    serviceScope.launch {
      combine(
          container.activityRepository.currentActivity,
          container.activityRepository.isDeviceLocked,
          container.settingsRepository.settings,
          container.activityRepository.isSystemPowerSaveMode,
          container.activityRepository.batteryState,
        ) { activity, locked, settings, sysPowerSave, battery ->
          val activeCall = activity.type == ActivityType.CALL && !activity.isTestSimulation
          val powerSaveActive = settings.isPowerSavingEffective(sysPowerSave, battery)
          Triple(activeCall, locked, powerSaveActive)
        }
        .collectLatest { (activeCall, locked, powerSaveActive) ->
          if (activeCall && !locked) {
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            val pollIntervalMs = if (powerSaveActive) 2_500L else 900L
            while (true) {
              if (audioManager != null) {
                val isMuted = runCatching { audioManager.isMicrophoneMute }.getOrDefault(false)
                container.activityRepository.syncCallMuteFromSystem(isMuted)
              }
              delay(pollIntervalMs)
            }
          }
        }
    }

    // Auto-finish notifications directly back to Idle unless user is actively replying;
    // reset dim timer on any user interaction and keep Idle quick menu open until user closes/taps outside.
    serviceScope.launch {
      combine(
          combine(
            container.settingsRepository.settings,
            container.activityRepository.currentActivity,
            container.activityRepository.isReplying,
            container.activityRepository.isOverlayExpanded,
          ) { settings, activity, isReplying, expanded ->
            TimeoutObservation(
              autoSeconds = settings.appearance.autoCollapseSeconds,
              autoDimEnabled = settings.appearance.autoDimEnabled,
              autoDimDelaySeconds = settings.appearance.autoDimDelaySeconds,
              activityType = activity.type,
              activityId = activity.id,
              secondaryBadgeType = activity.secondaryBadge?.type,
              eventVersion = activity.eventVersion,
              isReplying = isReplying,
              expanded = expanded,
              interactionTick = 0L,
              powerSaveActive = false,
            )
          },
          container.activityRepository.interactionTick,
          container.settingsRepository.settings,
          container.activityRepository.isSystemPowerSaveMode,
          container.activityRepository.batteryState,
        ) { obs, tick, settings, sysPowerSave, battery ->
          obs.copy(
            interactionTick = tick,
            powerSaveActive = settings.isPowerSavingEffective(sysPowerSave, battery),
          )
        }
        .collectLatest { obs ->
          autoCollapseJob?.cancel()
          autoDimJob?.cancel()

          val hasSideNotifBadge = obs.secondaryBadgeType == ActivityType.NOTIFICATION
          if (obs.autoSeconds > 0 && obs.activityType == ActivityType.NOTIFICATION && !obs.isReplying) {
            autoCollapseJob =
              launch {
                delay(obs.autoSeconds * 1000L)
                container.notificationReplyManager.remove(obs.activityId)
                container.activityRepository.dismissActiveNotification()
              }
          } else if (obs.autoSeconds > 0 && hasSideNotifBadge && !obs.isReplying) {
            autoCollapseJob =
              launch {
                delay(maxOf(obs.autoSeconds * 2, 12) * 1000L)
                container.activityRepository.dismissActiveNotification()
              }
          }

          val effectiveAutoDimEnabled = obs.autoDimEnabled || obs.powerSaveActive
          val effectiveAutoDimDelay =
            if (obs.powerSaveActive) obs.autoDimDelaySeconds.coerceIn(2, 3)
            else obs.autoDimDelaySeconds.coerceIn(2, 30)

          if (
            effectiveAutoDimEnabled &&
              obs.activityType == ActivityType.IDLE &&
              !obs.expanded &&
              !container.activityRepository.isIslandHidden.value &&
              !container.activityRepository.isDeviceLocked.value
          ) {
            autoDimJob =
              launch {
                delay(effectiveAutoDimDelay * 1000L)
                container.activityRepository.setDimmed(true)
              }
          }
        }
    }
  }

  override fun onConfigurationChanged(newConfig: Configuration) {
    super.onConfigurationChanged(newConfig)
    val container = (application as DynaApplication).container
    container.activityRepository.setLandscape(
      newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE
    )
  }

  private fun syncDeviceState(assumeUnlocked: Boolean = false) {
    val container = (application as DynaApplication).container
    val keyguard = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
    val isInteractive = powerManager?.isInteractive != false
    val isLocked =
      if (assumeUnlocked) !isInteractive
      else !isInteractive || keyguard?.isKeyguardLocked == true
    container.activityRepository.setDeviceLocked(isLocked)
    container.activityRepository.setSystemPowerSaveMode(powerManager?.isPowerSaveMode == true)
    container.activityRepository.setLandscape(
      resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    )
  }

  private fun registerSystemEventsReceiver() {
    val container = (application as DynaApplication).container
    val receiver =
      object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
          when (intent?.action) {
            Intent.ACTION_SCREEN_OFF -> container.activityRepository.setDeviceLocked(true)
            Intent.ACTION_SCREEN_ON,
            Intent.ACTION_USER_PRESENT,
            Intent.ACTION_DREAMING_STOPPED -> {
              syncDeviceState(assumeUnlocked = intent.action == Intent.ACTION_USER_PRESENT)
              if (!container.activityRepository.isDeviceLocked.value) {
                if (!container.overlayWindowController.isAttached.value) {
                  container.overlayWindowController.attachIfPermitted(
                    topOffsetDp = 10f,
                    horizontalOffsetDp = 0f,
                  )
                }
                container.overlayWindowController.setVisible(true)
                container.activityRepository.notifyInteraction()
                container.mediaSessionMonitor.refreshSessions()
                container.weatherAndPrayerProvider.refreshSchedule()
              }
            }
            PowerManager.ACTION_POWER_SAVE_MODE_CHANGED -> {
              val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
              container.activityRepository.setSystemPowerSaveMode(powerManager?.isPowerSaveMode == true)
            }
            AudioManager.ACTION_MICROPHONE_MUTE_CHANGED -> {
              val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
              if (audioManager != null) {
                val isMuted = runCatching { audioManager.isMicrophoneMute }.getOrDefault(false)
                container.activityRepository.syncCallMuteFromSystem(isMuted)
              }
            }
          }
        }
      }
    val filter =
      IntentFilter().apply {
        addAction(Intent.ACTION_SCREEN_ON)
        addAction(Intent.ACTION_SCREEN_OFF)
        addAction(Intent.ACTION_USER_PRESENT)
        addAction(Intent.ACTION_DREAMING_STOPPED)
        addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
          addAction(AudioManager.ACTION_MICROPHONE_MUTE_CHANGED)
        }
      }
    ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
    systemEventsReceiver = receiver
  }

  private data class TimeoutObservation(
    val autoSeconds: Int,
    val autoDimEnabled: Boolean,
    val autoDimDelaySeconds: Int,
    val activityType: ActivityType,
    val activityId: String,
    val secondaryBadgeType: ActivityType?,
    val eventVersion: Long,
    val isReplying: Boolean,
    val expanded: Boolean,
    val interactionTick: Long,
    val powerSaveActive: Boolean,
  )

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    if (intent?.action == ACTION_STOP_OVERLAY) {
      val container = (application as DynaApplication).container
      container.overlayWindowController.detach()
      serviceScope.launch {
        container.settingsRepository.setOverlayEnabled(false)
        stopSelf()
      }
      return START_NOT_STICKY
    }

    if (!Settings.canDrawOverlays(this)) {
      stopSelf()
      return START_NOT_STICKY
    }

    val container = (application as DynaApplication).container
    syncDeviceState()
    container.mediaSessionMonitor.refreshSessions()

    return START_STICKY
  }

  override fun onDestroy() {
    autoCollapseJob?.cancel()
    autoDimJob?.cancel()
    systemEventsReceiver?.let { runCatching { unregisterReceiver(it) } }
    systemEventsReceiver = null
    val container = (application as DynaApplication).container
    container.batteryMonitor.stop()
    container.mediaSessionMonitor.stop()
    container.overlayWindowController.detach()
    serviceScope.cancel()
    super.onDestroy()
  }

  override fun onBind(intent: Intent?): IBinder? = null

  private fun createNotificationChannel() {
    val manager = getSystemService(NotificationManager::class.java)
    val channel =
      NotificationChannel(
          CHANNEL_ID,
          getString(R.string.fgs_channel_name),
          NotificationManager.IMPORTANCE_LOW,
        )
        .apply {
          description = getString(R.string.fgs_channel_desc)
          setShowBadge(false)
        }
    manager.createNotificationChannel(channel)
  }

  private fun buildForegroundNotification(): Notification {
    val openAppIntent =
      PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
      )
    val stopIntent =
      PendingIntent.getService(
        this,
        1,
        Intent(this, DynaOverlayService::class.java).setAction(ACTION_STOP_OVERLAY),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
      )

    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.mipmap.ic_launcher_round)
      .setContentTitle(getString(R.string.fgs_notif_title))
      .setContentText(getString(R.string.fgs_notif_body))
      .setContentIntent(openAppIntent)
      .setOngoing(true)
      .setSilent(true)
      .addAction(0, getString(R.string.fgs_action_stop), stopIntent)
      .build()
  }

  companion object {
    private const val CHANNEL_ID = "dyna_overlay_channel"
    private const val NOTIFICATION_ID = 1001
    const val ACTION_STOP_OVERLAY = "com.example.action.STOP_OVERLAY"

    fun start(context: Context) {
      if (!Settings.canDrawOverlays(context)) return
      val intent = Intent(context, DynaOverlayService::class.java)
      ContextCompat.startForegroundService(context, intent)
    }

    fun stop(context: Context) {
      context.stopService(Intent(context, DynaOverlayService::class.java))
    }
  }
}
