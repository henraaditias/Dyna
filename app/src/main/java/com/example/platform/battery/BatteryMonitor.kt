package com.example.platform.battery

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.core.content.ContextCompat
import com.example.domain.model.BatteryPluggedMode
import com.example.domain.model.BatterySnapshot
import com.example.domain.repository.ActivityRepository
import com.example.domain.repository.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class BatteryMonitor(
  private val context: Context,
  private val activityRepository: ActivityRepository,
  private val settingsRepository: SettingsRepository,
  private val scope: CoroutineScope,
) {
  private var isRegistered = false
  private var settingsJob: Job? = null
  private var latestSnapshot: BatterySnapshot? = null

  private val receiver =
    object : BroadcastReceiver() {
      override fun onReceive(context: Context?, intent: Intent?) {
        val action = intent?.action
        val batteryIntent =
          if (action == Intent.ACTION_BATTERY_CHANGED) {
            intent
          } else {
            this@BatteryMonitor.context.registerReceiver(
              null,
              IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            )
          }
        handleBatteryIntent(batteryIntent, actionOverride = action)
      }
    }

  fun start() {
    if (isRegistered) return
    val filter =
      IntentFilter().apply {
        addAction(Intent.ACTION_BATTERY_CHANGED)
        addAction(Intent.ACTION_POWER_CONNECTED)
        addAction(Intent.ACTION_POWER_DISCONNECTED)
        addAction(Intent.ACTION_BATTERY_LOW)
      }
    val sticky =
      ContextCompat.registerReceiver(
        context,
        receiver,
        filter,
        ContextCompat.RECEIVER_NOT_EXPORTED,
      )
    isRegistered = true
    handleBatteryIntent(sticky, actionOverride = sticky?.action)

    settingsJob?.cancel()
    settingsJob =
      scope.launch {
        settingsRepository.settings
          .map { it.batteryActivityEnabled }
          .distinctUntilChanged()
          .collectLatest { enabled ->
            latestSnapshot?.let { snapshot ->
              activityRepository.onBatteryUpdated(snapshot = snapshot, showChargingBanner = enabled)
            }
          }
      }
  }

  fun stop() {
    settingsJob?.cancel()
    settingsJob = null
    if (!isRegistered) return
    runCatching { context.unregisterReceiver(receiver) }
    isRegistered = false
  }

  private fun handleBatteryIntent(intent: Intent?, actionOverride: String? = intent?.action) {
    if (intent == null) return
    val snapshot = parseBatteryIntent(intent, actionOverride)
    latestSnapshot = snapshot

    scope.launch {
      val enabled = settingsRepository.settings.first().batteryActivityEnabled
      activityRepository.onBatteryUpdated(snapshot = snapshot, showChargingBanner = enabled)
    }
  }

  companion object {
    fun parseBatteryIntent(intent: Intent, actionOverride: String? = intent.action): BatterySnapshot {
      val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
      val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
      val percent = if (level >= 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 100

      val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
      val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
      val pluggedMode =
        when {
          actionOverride == Intent.ACTION_POWER_DISCONNECTED -> BatteryPluggedMode.NONE
          (plugged and BatteryManager.BATTERY_PLUGGED_AC) != 0 -> BatteryPluggedMode.AC
          (plugged and BatteryManager.BATTERY_PLUGGED_USB) != 0 -> BatteryPluggedMode.USB
          (plugged and BatteryManager.BATTERY_PLUGGED_WIRELESS) != 0 -> BatteryPluggedMode.WIRELESS
          else -> BatteryPluggedMode.NONE
        }

      val isFull = status == BatteryManager.BATTERY_STATUS_FULL &&
        actionOverride != Intent.ACTION_POWER_DISCONNECTED
      val isPlugged = pluggedMode != BatteryPluggedMode.NONE
      val isCharging =
        when (actionOverride) {
          Intent.ACTION_POWER_DISCONNECTED -> false
          Intent.ACTION_POWER_CONNECTED -> true
          else ->
            status == BatteryManager.BATTERY_STATUS_CHARGING ||
              isFull ||
              (status != BatteryManager.BATTERY_STATUS_DISCHARGING &&
                status != BatteryManager.BATTERY_STATUS_NOT_CHARGING &&
                isPlugged)
        }

      val pluggedLabel =
        when (pluggedMode) {
          BatteryPluggedMode.AC -> "Pengisian Cepat AC"
          BatteryPluggedMode.USB -> "Pengisian USB"
          BatteryPluggedMode.WIRELESS -> "Pengisian Nirkabel"
          BatteryPluggedMode.NONE ->
            if (isFull) "Terisi Penuh"
            else if (isCharging) "Mengisi Daya"
            else "Baterai"
        }

      return BatterySnapshot(
        levelPercent = percent,
        isCharging = isCharging,
        isFull = isFull,
        isLow = !isCharging && percent <= 15,
        pluggedMode = pluggedMode,
        pluggedTypeLabel = pluggedLabel,
      )
    }
  }
}
