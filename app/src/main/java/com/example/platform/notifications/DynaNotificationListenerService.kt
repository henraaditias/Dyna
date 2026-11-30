package com.example.platform.notifications

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.media.AudioManager
import android.media.session.MediaSession
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.DynaApplication
import com.example.domain.model.AppNotificationMode
import com.example.domain.model.CallSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class DynaNotificationListenerService : NotificationListenerService() {

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  override fun onListenerConnected() {
    super.onListenerConnected()
    val container = (application as? DynaApplication)?.container ?: return
    container.permissionStateProvider.refresh()
    container.mediaSessionMonitor.start(
      ComponentName(this, DynaNotificationListenerService::class.java)
    )
  }

  override fun onListenerDisconnected() {
    super.onListenerDisconnected()
    val container = (application as? DynaApplication)?.container ?: return
    container.mediaSessionMonitor.stop()
    container.permissionStateProvider.refresh()
  }

  override fun onNotificationPosted(sbn: StatusBarNotification?) {
    if (sbn == null) return
    if (sbn.packageName == packageName) return

    val notification = sbn.notification ?: return
    if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

    val extras = notification.extras ?: return
    val container = (application as? DynaApplication)?.container ?: return

    val mediaToken =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        extras.getParcelable(Notification.EXTRA_MEDIA_SESSION, MediaSession.Token::class.java)
      } else {
        @Suppress("DEPRECATION")
        extras.getParcelable(Notification.EXTRA_MEDIA_SESSION) as? MediaSession.Token
      }
    val isMediaStyle =
      mediaToken != null ||
        notification.category == Notification.CATEGORY_TRANSPORT ||
        extras.getString(Notification.EXTRA_TEMPLATE)?.contains("MediaStyle", ignoreCase = true) == true
    if (isMediaStyle) {
      if (mediaToken != null) {
        container.mediaSessionMonitor.onMediaNotificationToken(mediaToken)
      } else {
        container.mediaSessionMonitor.refreshSessions()
      }
      return
    }

    val rawTitle = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim()
    val rawText =
      (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
          ?: extras.getCharSequence(Notification.EXTRA_TEXT))
        ?.toString()
        ?.trim()

    if (rawTitle.isNullOrEmpty() && rawText.isNullOrEmpty()) return

    val appName =
      runCatching {
          val info = packageManager.getApplicationInfo(sbn.packageName, 0)
          packageManager.getApplicationLabel(info).toString()
        }
        .getOrDefault(sbn.packageName)

    val title = rawTitle ?: appName

    val isCallNotification =
      notification.category == Notification.CATEGORY_CALL ||
        (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
          extras.containsKey(Notification.EXTRA_CALL_PERSON))

    if (isCallNotification) {
      val (hasAnswer, hasDecline) =
        container.notificationReplyManager.registerCallActions(sbn.key, notification)
      val isVideo =
        title.contains("video", ignoreCase = true) ||
          rawText.orEmpty().contains("video", ignoreCase = true)
      val actionMuted = container.notificationReplyManager.extractCallMuteState(notification)
      val systemMuted = container.notificationReplyManager.isSystemMicrophoneMuted(this)
      val initiallyMuted = actionMuted ?: systemMuted
      scope.launch {
        val settings = container.settingsRepository.settings.first()
        if (!settings.callActivityEnabled || !settings.isOverlayEnabled) return@launch
        container.activityRepository.onCallPosted(
          CallSnapshot(
            key = sbn.key,
            appName = appName,
            callerName = title,
            statusLabel = rawText ?: "Panggilan aktif",
            isVideoCall = isVideo,
            isMuted = initiallyMuted,
            hasAnswerAction = hasAnswer,
            hasDeclineAction = hasDecline,
          ),
          autoExpand = true,
        )
      }
      return
    }

    if (
      container.notificationReplyManager.shouldIgnoreAsReplyEcho(
        key = sbn.key,
        notification = notification,
        title = title,
        text = rawText,
      )
    ) {
      return
    }

    val replyCapability =
      container.notificationReplyManager.extractAndRegister(
        key = sbn.key,
        notification = notification,
      )
    val hasMarkReadAction =
      container.notificationReplyManager.registerMarkReadAction(
        key = sbn.key,
        notification = notification,
      )
    val hasContentIntent =
      container.notificationReplyManager.registerContentIntent(sbn.key, notification)

    scope.launch {
      val settings = container.settingsRepository.settings.first()
      if (!settings.notificationActivityEnabled || !settings.isOverlayEnabled) return@launch

      val appMode = settings.notificationModeFor(sbn.packageName)
      val compactSideOnly = appMode == AppNotificationMode.COMPACT_SIDE
      val autoExpand = !compactSideOnly

      container.activityRepository.onNotificationPosted(
        key = sbn.key,
        appName = appName,
        title = title,
        text = if (settings.showNotificationPreview) rawText else null,
        autoExpand = autoExpand,
        replyCapability = replyCapability,
        hasMarkReadAction = hasMarkReadAction,
        hasContentIntent = hasContentIntent,
        sourcePackageName = sbn.packageName,
        compactSideOnly = compactSideOnly,
      )
    }
  }

  override fun onNotificationRemoved(sbn: StatusBarNotification?) {
    if (sbn == null) return
    val container = (application as? DynaApplication)?.container ?: return
    container.notificationReplyManager.remove(sbn.key)
    container.activityRepository.onCallRemoved(sbn.key)
    container.activityRepository.onNotificationRemoved(sbn.key)
  }

  override fun onDestroy() {
    (application as? DynaApplication)?.container?.mediaSessionMonitor?.stop()
    scope.cancel()
    super.onDestroy()
  }
}
