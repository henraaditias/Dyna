package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.ActivityState
import com.example.domain.model.ActivityType
import com.example.domain.model.AppLanguage
import com.example.domain.model.BatterySnapshot
import com.example.domain.model.ExpressionState
import com.example.domain.model.IdleDisplayMode
import com.example.domain.model.IdlePlacement
import com.example.domain.model.IdleSideInfoType
import com.example.domain.model.IslandAppearance
import com.example.domain.model.PrayerSchedule
import com.example.domain.model.QuickMenuCategory
import com.example.domain.model.QuickMenuItem
import com.example.domain.model.ShortcutAppItem
import com.example.domain.model.WeatherSnapshot
import com.example.ui.theme.DynaMonoTypography
import com.example.ui.theme.DynaPalette
import com.example.ui.theme.LocalDynaStrings
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DynaIslandPill(
  activity: ActivityState,
  appearance: IslandAppearance,
  isExpanded: Boolean,
  showNotificationPreview: Boolean,
  isReplying: Boolean = false,
  isDimmed: Boolean = false,
  isIslandHidden: Boolean = false,
  quickMenuCategory: QuickMenuCategory = QuickMenuCategory.NONE,
  quickMenuItems: List<QuickMenuItem> = QuickMenuItem.defaultItems,
  transientExpression: ExpressionState? = null,
  batteryState: BatterySnapshot = BatterySnapshot(),
  weather: WeatherSnapshot = WeatherSnapshot(),
  prayerSchedule: PrayerSchedule = PrayerSchedule(),
  shortcutSlots: List<ShortcutAppItem?> = emptyList(),
  installedApps: List<ShortcutAppItem> = emptyList(),
  appIconProvider: (String) -> Bitmap? = { null },
  language: AppLanguage = AppLanguage.ID,
  hideTopDotEnabled: Boolean = true,
  maxWidthDp: Float = 344f,
  onClick: () -> Unit,
  onDoubleClick: () -> Unit = {},
  onLongClick: () -> Unit = {},
  onSwipeUpCollapse: () -> Unit = onClick,
  onHideIsland: () -> Unit = {},
  onRestoreIsland: () -> Unit = {},
  onDragHiddenOffset: (Float, Float, Boolean) -> Unit = { _, _, _ -> },
  onToggleTimerPause: () -> Unit = {},
  onStopTimer: () -> Unit = {},
  onStartTimer: (Int) -> Unit = {},
  onStartStopwatch: () -> Unit = {},
  onToggleStopwatchPause: () -> Unit = {},
  onLapStopwatch: () -> Unit = {},
  onStopStopwatch: () -> Unit = {},
  onDismissNotification: () -> Unit = {},
  onMarkNotificationRead: () -> Unit = {},
  onOpenNotificationApp: () -> Unit = {},
  onStartReply: () -> Unit = {},
  onCancelReply: () -> Unit = {},
  onSendReply: (String) -> Unit = {},
  onMediaPlayPause: () -> Unit = {},
  onMediaNext: () -> Unit = {},
  onMediaPrevious: () -> Unit = {},
  onMediaFavorite: () -> Unit = {},
  onDismissMedia: () -> Unit = {},
  onRestoreMedia: () -> Unit = {},
  onCallAnswer: () -> Unit = {},
  onCallToggleMute: () -> Unit = {},
  onCallToggleVideo: () -> Unit = {},
  onCallDecline: () -> Unit = {},
  onDismissCall: () -> Unit = {},
  onRestoreCall: () -> Unit = {},
  onDismissCharging: () -> Unit = {},
  onDismissLowBattery: () -> Unit = {},
  onDismissPrayerAlarm: () -> Unit = {},
  onSelectQuickCategory: (QuickMenuCategory) -> Unit = {},
  onOpenCalendarDate: (LocalDate) -> Unit = {},
  onRefreshWeather: () -> Unit = {},
  onLaunchShortcut: (String) -> Unit = {},
  onAssignShortcutSlot: (Int, String?) -> Unit = { _, _ -> },
  onOpenShortcutsSettings: () -> Unit = {},
  onSelectExpression: (ExpressionState) -> Unit = {},
  onSelectIdleMode: (IdleDisplayMode) -> Unit = {},
  onSelectIdlePlacement: (IdlePlacement) -> Unit = {},
  onSwapSecondaryActivity: (ActivityType) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val resolvedTheme = appearance.resolvedColors()
  val bgColor = Color(resolvedTheme.backgroundArgb)
  val fgColor = Color(resolvedTheme.foregroundArgb)
  val accentColor = Color(resolvedTheme.accentArgb)
  val iconColor = Color(resolvedTheme.iconArgb)
  val surfaceColor = fgColor.copy(alpha = 0.09f)
  val borderColor = fgColor.copy(alpha = 0.16f)
  val haptic = LocalHapticFeedback.current
  val strings = LocalDynaStrings.current

  if (isIslandHidden) {
    HiddenTopDot(
      bgColor = bgColor,
      accentColor = accentColor,
      borderColor = borderColor,
      restoreDescription = strings.pillRestoreIslandCd,
      onRestore = {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onRestoreIsland()
      },
      onDragOffset = onDragHiddenOffset,
      modifier = modifier,
    )
    return
  }

  val isIdleMenuDockOpen =
    isExpanded &&
      activity.type == ActivityType.IDLE &&
      (quickMenuCategory == QuickMenuCategory.MENU || quickMenuCategory == QuickMenuCategory.NONE)

  val isCardExpanded = isExpanded && !isIdleMenuDockOpen

  val activeExpression =
    transientExpression
      ?: when {
        isIdleMenuDockOpen -> ExpressionState.CHEERFUL
        isCardExpanded && activity.type == ActivityType.IDLE ->
          when (quickMenuCategory) {
            QuickMenuCategory.MOOD_PICKER -> appearance.selectedExpression
            else -> ExpressionState.SMIRK
          }
        else -> activity.expressionOverride ?: appearance.selectedExpression
      }

  val punchExtraWidth =
    if (activity.type == ActivityType.IDLE && appearance.punchHoleModeEnabled) {
      appearance.punchHoleWidthDp.coerceIn(18f, 44f)
    } else {
      0f
    }

  val collapsedWidth =
    when (activity.type) {
      ActivityType.IDLE ->
        if (appearance.punchHoleModeEnabled) {
          (appearance.widthDp + punchExtraWidth).coerceIn(138f, maxWidthDp)
        } else {
          when (appearance.idleDisplayMode) {
            IdleDisplayMode.CIRCLE_FACE -> appearance.heightDp.coerceIn(32f, 54f)
            IdleDisplayMode.PILL_CENTER_FACE -> appearance.widthDp.coerceIn(92f, maxWidthDp)
            IdleDisplayMode.PILL_LEFT_FACE_INFO -> appearance.widthDp.coerceIn(124f, maxWidthDp)
          }
        }
      ActivityType.TIMER,
      ActivityType.STOPWATCH -> (appearance.widthDp + 36f).coerceIn(156f, maxWidthDp)
      ActivityType.CHARGING ->
        (appearance.widthDp + 24f).coerceIn(156f, 196f).coerceAtMost(maxWidthDp)
      ActivityType.NOTIFICATION,
      ActivityType.MEDIA,
      ActivityType.CALL,
      ActivityType.LOW_BATTERY,
      ActivityType.PRAYER_ALARM -> (appearance.widthDp + 56f).coerceIn(184f, maxWidthDp)
    }

  val targetWidthDp =
    when {
      isCardExpanded && activity.type == ActivityType.NOTIFICATION ->
        appearance.notificationWidthDp.coerceIn(240f, maxWidthDp)
      isCardExpanded && activity.type == ActivityType.IDLE ->
        appearance.menuWidthDp.coerceIn(250f, maxWidthDp)
      isCardExpanded -> maxWidthDp.coerceIn(260f, 344f)
      isIdleMenuDockOpen -> collapsedWidth.coerceIn(32f, maxWidthDp)
      else -> collapsedWidth.coerceIn(32f, maxWidthDp)
    }

  val targetHeightDp =
    when {
      isCardExpanded ->
        when (activity.type) {
          ActivityType.IDLE ->
            when (quickMenuCategory) {
              QuickMenuCategory.CALENDAR -> appearance.menuHeightDp.coerceIn(210f, 290f)
              QuickMenuCategory.SHORTCUTS -> appearance.menuHeightDp.coerceIn(220f, 300f)
              QuickMenuCategory.MOOD_PICKER -> appearance.menuHeightDp.coerceIn(220f, 260f)
              QuickMenuCategory.PRAYER -> 154f
              QuickMenuCategory.WEATHER -> 146f
              QuickMenuCategory.MENU,
              QuickMenuCategory.NONE -> 40f
            }
          ActivityType.TIMER -> 132f
          ActivityType.STOPWATCH -> if (activity.lapTimesFormatted.isNotEmpty()) 128f else 98f
          ActivityType.NOTIFICATION -> {
            val baseNotifH =
              when {
                isReplying -> 178f
                activity.replyCapability != null -> 154f
                else -> 118f
              }
            baseNotifH.coerceAtMost(appearance.notificationMaxHeightDp.coerceIn(112f, 240f))
          }
          ActivityType.MEDIA -> 162f
          ActivityType.CALL -> 134f
          ActivityType.CHARGING -> 112f
          ActivityType.LOW_BATTERY,
          ActivityType.PRAYER_ALARM -> 96f
        }
      else -> appearance.heightDp.coerceIn(30f, 54f)
    }

  val targetRadiusDp =
    when {
      activity.type == ActivityType.IDLE &&
        (!isExpanded || isIdleMenuDockOpen) &&
        !appearance.punchHoleModeEnabled &&
        appearance.idleDisplayMode == IdleDisplayMode.CIRCLE_FACE -> 999f
      isCardExpanded -> appearance.cornerRadiusDp.coerceIn(18f, 28f)
      appearance.idlePlacement == IdlePlacement.FIXED_TOP && activity.type == ActivityType.IDLE ->
        appearance.cornerRadiusDp.coerceIn(14f, 24f)
      else -> appearance.cornerRadiusDp.coerceIn(16f, 28f)
    }

  val speed = appearance.animationSpeedMultiplier.coerceIn(0.6f, 1.5f)
  val springSpec =
    if (appearance.animationEnabled) {
      spring<androidx.compose.ui.unit.Dp>(
        dampingRatio = 0.86f,
        stiffness = Spring.StiffnessMediumLow * speed,
      )
    } else {
      snap()
    }

  val animWidth by
    animateDpAsState(targetValue = targetWidthDp.dp, animationSpec = springSpec, label = "pill_w")
  val animHeight by
    animateDpAsState(targetValue = targetHeightDp.dp, animationSpec = springSpec, label = "pill_h")
  val animRadius by
    animateDpAsState(targetValue = targetRadiusDp.dp, animationSpec = springSpec, label = "pill_r")

  val targetAlpha =
    when {
      activity.type == ActivityType.NOTIFICATION && isCardExpanded ->
        appearance.notificationOpacity.coerceIn(0.70f, 1.0f)
      isDimmed && !isExpanded && appearance.autoDimEnabled ->
        appearance.dimmedOpacity.coerceIn(0.25f, 0.85f)
      else -> 1f
    }

  val animAlpha by
    animateFloatAsState(
      targetValue = targetAlpha,
      animationSpec = tween(durationMillis = if (appearance.animationEnabled) 260 else 0),
      label = "pill_alpha",
    )

  val islandDescription = stringResource(R.string.cd_dyna_island)

  Column(
    modifier = modifier.graphicsLayer { alpha = animAlpha },
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Surface(
        modifier =
          Modifier.testTag("dyna_island_pill")
            .semantics { contentDescription = islandDescription }
            .width(animWidth)
            .heightIn(min = animHeight)
            .clip(RoundedCornerShape(animRadius))
            .pointerInput(isExpanded, isReplying) {
              if (isExpanded && !isReplying) {
                detectVerticalDragGestures { _, dragAmount ->
                  if (dragAmount < -18f) {
                    onSwipeUpCollapse()
                  }
                }
              }
            }
            .combinedClickable(
              enabled = !isReplying,
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
              },
              onDoubleClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onDoubleClick()
              },
              onLongClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onLongClick()
              },
            ),
        shape = RoundedCornerShape(animRadius),
        color = bgColor,
        border =
          BorderStroke(
            width =
              if (activity.type == ActivityType.NOTIFICATION) {
                1.dp + (1.2.dp * rememberInfiniteTransition(label = "notification_glow").animateFloat(
                  initialValue = 0f,
                  targetValue = 1f,
                  animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 900, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse,
                  ),
                  label = "glow_w",
                ).value)
              } else {
                1.dp
              },
            color =
              if (activity.type == ActivityType.NOTIFICATION) {
                lerp(
                  borderColor,
                  accentColor,
                  rememberInfiniteTransition(label = "notification_glow_c").animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                      animation = tween(durationMillis = 900, easing = LinearEasing),
                      repeatMode = RepeatMode.Reverse,
                    ),
                    label = "glow_c",
                  ).value
                )
              } else {
                borderColor
              },
          ),
      ) {
        AnimatedContent(
          targetState = Triple(isCardExpanded, isIdleMenuDockOpen, activity to quickMenuCategory),
          contentKey = { (cardExp, dockOpen, pair) ->
            "${cardExp}_${dockOpen}_${pair.first.type}_${pair.first.id}_${pair.second}_${pair.first.isCallMuted}_${pair.first.mediaIsPlaying}_${pair.first.batteryLevel}_${pair.first.isChargingFull}"
          },
          transitionSpec = {
            val duration = if (appearance.animationEnabled) (180 / speed).toInt() else 0
            (fadeIn(tween(duration)) + slideInVertically(tween(duration)) { it / 8 })
              .togetherWith(fadeOut(tween((duration * 0.6f).toInt())))
          },
          label = "pill_content",
        ) { (cardExpanded, dockOpen, statePair) ->
          val state = statePair.first
          val category = statePair.second
          when {
            dockOpen ->
              CompactMenuOpenHeaderContent(
                appearance = appearance,
                collapsedWidthDp = collapsedWidth,
                expression = activeExpression,
                fgColor = fgColor,
                accentColor = accentColor,
                iconColor = iconColor,
              )
            !cardExpanded ->
              CollapsedPillContent(
                activity = state,
                appearance = appearance,
                expression = activeExpression,
                batteryState = batteryState,
                weather = weather,
                prayerSchedule = prayerSchedule,
                fgColor = fgColor,
                accentColor = accentColor,
                iconColor = iconColor,
              )
            else ->
              Box(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)
              ) {
                when (state.type) {
                  ActivityType.IDLE ->
                    IdleQuickCategoryPanel(
                      category = category,
                      appearance = appearance.copy(selectedExpression = activeExpression),
                      weather = weather,
                      prayerSchedule = prayerSchedule,
                      shortcutSlots = shortcutSlots,
                      installedApps = installedApps,
                      appIconProvider = appIconProvider,
                      language = language,
                      hideTopDotEnabled = hideTopDotEnabled,
                      bgColor = bgColor,
                      fgColor = fgColor,
                      accentColor = accentColor,
                      iconColor = iconColor,
                      surfaceColor = surfaceColor,
                      borderColor = borderColor,
                      onSelectCategory = onSelectQuickCategory,
                      onCollapse = onClick,
                      onHideIsland = onHideIsland,
                      onOpenCalendarDate = onOpenCalendarDate,
                      onRefreshWeather = onRefreshWeather,
                      onStartTimer = onStartTimer,
                      onStartStopwatch = onStartStopwatch,
                      onLaunchShortcut = onLaunchShortcut,
                      onAssignShortcutSlot = onAssignShortcutSlot,
                      onOpenShortcutsSettings = onOpenShortcutsSettings,
                      onSelectExpression = onSelectExpression,
                      onSelectIdleMode = onSelectIdleMode,
                      onSelectIdlePlacement = onSelectIdlePlacement,
                    )
                  ActivityType.NOTIFICATION ->
                    ExpandedNotificationContent(
                      activity = state,
                      bgColor = bgColor,
                      fgColor = fgColor,
                      accentColor = accentColor,
                      iconColor = iconColor,
                      surfaceColor = surfaceColor,
                      borderColor = borderColor,
                      showNotificationPreview = showNotificationPreview,
                      isReplying = isReplying,
                      onCollapse = onClick,
                      onDismissNotification = onDismissNotification,
                      onMarkRead = onMarkNotificationRead,
                      onOpenApp = onOpenNotificationApp,
                      onStartReply = onStartReply,
                      onCancelReply = onCancelReply,
                      onSendReply = onSendReply,
                    )
                  ActivityType.TIMER ->
                    ExpandedTimerOrStopwatchContent(
                      activity = state,
                      isStopwatch = false,
                      fgColor = fgColor,
                      accentColor = accentColor,
                      iconColor = iconColor,
                      surfaceColor = surfaceColor,
                      borderColor = borderColor,
                      onTogglePause = onToggleTimerPause,
                      onLap = {},
                      onStop = onStopTimer,
                    )
                  ActivityType.STOPWATCH ->
                    ExpandedTimerOrStopwatchContent(
                      activity = state,
                      isStopwatch = true,
                      fgColor = fgColor,
                      accentColor = accentColor,
                      iconColor = iconColor,
                      surfaceColor = surfaceColor,
                      borderColor = borderColor,
                      onTogglePause = onToggleStopwatchPause,
                      onLap = onLapStopwatch,
                      onStop = onStopStopwatch,
                    )
                  ActivityType.MEDIA ->
                    ExpandedMediaContent(
                      activity = state,
                      bgColor = bgColor,
                      fgColor = fgColor,
                      accentColor = accentColor,
                      iconColor = iconColor,
                      surfaceColor = surfaceColor,
                      borderColor = borderColor,
                      onPrevious = onMediaPrevious,
                      onPlayPause = onMediaPlayPause,
                      onNext = onMediaNext,
                      onToggleFavorite = onMediaFavorite,
                      onCollapse = onClick,
                      onDismiss = onDismissMedia,
                    )
                  ActivityType.CALL ->
                    ExpandedCallContent(
                      activity = state,
                      fgColor = fgColor,
                      iconColor = iconColor,
                      surfaceColor = surfaceColor,
                      borderColor = borderColor,
                      onAnswer = onCallAnswer,
                      onToggleMute = onCallToggleMute,
                      onToggleVideo = onCallToggleVideo,
                      onDecline = onCallDecline,
                      onCollapse = onClick,
                      onDismiss = onDismissCall,
                    )
                  ActivityType.CHARGING ->
                    ExpandedChargingContent(
                      activity = state,
                      fgColor = fgColor,
                      iconColor = iconColor,
                      surfaceColor = surfaceColor,
                      borderColor = borderColor,
                      onCollapse = onClick,
                      onDismiss = onDismissCharging,
                    )
                  ActivityType.LOW_BATTERY -> {
                    val (icon, tint) = systemActivityIcon(ActivityType.LOW_BATTERY)
                    ExpandedSystemBannerContent(
                      activity = state,
                      icon = icon,
                      tintColor = tint,
                      fgColor = fgColor,
                      iconColor = iconColor,
                      surfaceColor = surfaceColor,
                      borderColor = borderColor,
                      onDismiss = onDismissLowBattery,
                    )
                  }
                  ActivityType.PRAYER_ALARM -> {
                    val (icon, tint) = systemActivityIcon(ActivityType.PRAYER_ALARM)
                    ExpandedSystemBannerContent(
                      activity = state,
                      icon = icon,
                      tintColor = tint,
                      fgColor = fgColor,
                      iconColor = iconColor,
                      surfaceColor = surfaceColor,
                      borderColor = borderColor,
                      onDismiss = onDismissPrayerAlarm,
                    )
                  }
                }
              }
          }
        }
      }

      val badge = activity.secondaryBadge
      if (!isExpanded && badge != null) {
        val badgeIcon =
          when (badge.type) {
            ActivityType.MEDIA -> Icons.Filled.MusicNote
            ActivityType.TIMER,
            ActivityType.STOPWATCH -> Icons.Filled.Timer
            ActivityType.CHARGING -> Icons.Filled.BatteryChargingFull
            ActivityType.LOW_BATTERY -> Icons.Filled.BatteryAlert
            ActivityType.CALL -> Icons.Filled.Call
            ActivityType.PRAYER_ALARM -> Icons.Filled.Mosque
            else -> Icons.Filled.Notifications
          }
        val badgeAppIcon =
          remember(badge.packageName, badge.type) {
            if (badge.type == ActivityType.NOTIFICATION && !badge.packageName.isNullOrBlank()) {
              appIconProvider(badge.packageName)
            } else {
              null
            }
          }
        Surface(
          modifier =
            Modifier.height(appearance.heightDp.coerceIn(30f, 44f).dp)
              .clip(CircleShape)
              .clickable { onSwapSecondaryActivity(badge.type) }
              .testTag("dyna_secondary_badge"),
          shape = CircleShape,
          color = bgColor,
          border =
            BorderStroke(
              1.dp,
              if (badge.type == ActivityType.NOTIFICATION) accentColor.copy(alpha = 0.55f)
              else borderColor,
            ),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            if (badgeAppIcon != null) {
              Image(
                bitmap = badgeAppIcon.asImageBitmap(),
                contentDescription = badge.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(16.dp).clip(CircleShape),
              )
            } else {
              Icon(
                imageVector = badgeIcon,
                contentDescription = badge.label,
                tint = if (badge.type == ActivityType.NOTIFICATION) accentColor else fgColor,
                modifier = Modifier.size(14.dp),
              )
            }
            if (badge.type == ActivityType.NOTIFICATION) {
              Box(
                modifier =
                  Modifier.size(5.dp)
                    .clip(CircleShape)
                    .background(accentColor)
              )
            }
          }
        }
      }
    }

    AnimatedVisibility(
      visible = isIdleMenuDockOpen,
      enter =
        if (appearance.animationEnabled) fadeIn(tween(150)) + expandVertically()
        else fadeIn(snap()),
      exit =
        if (appearance.animationEnabled) fadeOut(tween(110)) + shrinkVertically()
        else fadeOut(snap()),
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(modifier = Modifier.height(6.dp))
        BelowIslandIconMenuDock(
          items = quickMenuItems,
          bgColor = bgColor,
          fgColor = fgColor,
          accentColor = accentColor,
          surfaceColor = surfaceColor,
          borderColor = borderColor,
          iconColor = iconColor,
          hasHiddenMedia = activity.hasHiddenMedia,
          hasHiddenCall = activity.hasHiddenCall,
          onRestoreMedia = onRestoreMedia,
          onRestoreCall = onRestoreCall,
          onSelectItem = { item ->
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            when {
              item.targetCategory != null -> onSelectQuickCategory(item.targetCategory)
              item == QuickMenuItem.TIMER_1M -> onStartTimer(60)
              item == QuickMenuItem.STOPWATCH -> onStartStopwatch()
              item == QuickMenuItem.HIDE_ISLAND -> onHideIsland()
            }
          },
        )
      }
    }
  }
}

@Composable
private fun HiddenTopDot(
  bgColor: Color,
  accentColor: Color,
  borderColor: Color,
  restoreDescription: String,
  onRestore: () -> Unit,
  onDragOffset: (Float, Float, Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current.density
  Box(
    modifier =
      modifier
        .width(56.dp)
        .height(48.dp)
        .semantics { contentDescription = restoreDescription }
        .pointerInput(density) {
          detectDragGestures(
            onDrag = { change, dragAmount ->
              change.consume()
              onDragOffset(dragAmount.x / density, dragAmount.y / density, false)
            },
            onDragEnd = { onDragOffset(0f, 0f, true) },
          )
        }
        .clickable(onClick = onRestore)
        .testTag("dyna_hidden_top_dot"),
    contentAlignment = Alignment.TopCenter,
  ) {
    Surface(
      modifier = Modifier.padding(top = 4.dp).width(38.dp).height(14.dp),
      shape = CircleShape,
      color = bgColor.copy(alpha = 0.92f),
      border = BorderStroke(1.dp, borderColor),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
      ) {
        Box(
          modifier =
            Modifier.size(5.dp).clip(CircleShape).background(accentColor.copy(alpha = 0.95f))
        )
        Box(
          modifier =
            Modifier.width(10.dp).height(2.dp).clip(CircleShape).background(accentColor.copy(alpha = 0.4f))
        )
      }
    }
  }
}

@Composable
private fun CompactMenuOpenHeaderContent(
  appearance: IslandAppearance,
  collapsedWidthDp: Float,
  expression: ExpressionState,
  fgColor: Color,
  accentColor: Color,
  iconColor: Color,
) {
  val faceSize = (appearance.heightDp * 0.64f).coerceIn(18f, 26f).dp
  if (!appearance.punchHoleModeEnabled && appearance.idleDisplayMode == IdleDisplayMode.CIRCLE_FACE) {
    Box(
      modifier = Modifier.fillMaxWidth().padding(4.dp),
      contentAlignment = Alignment.Center,
    ) {
      DynamicIslandFace(
        expression = expression,
        featureColor = fgColor,
        accentColor = accentColor,
        animationEnabled = appearance.animationEnabled,
        sizeDp = faceSize,
      )
    }
    return
  }

  if (appearance.punchHoleModeEnabled) {
    val cutoutGap = appearance.punchHoleWidthDp.coerceIn(18f, 44f).dp
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
        DynamicIslandFace(
          expression = expression,
          featureColor = fgColor,
          accentColor = accentColor,
          animationEnabled = appearance.animationEnabled,
          sizeDp = faceSize,
        )
      }
      Spacer(modifier = Modifier.width(cutoutGap))
      Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
        Icon(
          imageVector = Icons.Filled.Close,
          contentDescription = "Tutup",
          tint = iconColor,
          modifier = Modifier.size(14.dp),
        )
      }
    }
    return
  }

  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    DynamicIslandFace(
      expression = expression,
      featureColor = fgColor,
      accentColor = accentColor,
      animationEnabled = appearance.animationEnabled,
      sizeDp = faceSize,
    )
    if (collapsedWidthDp >= 136f) {
      Text(
        text = "MENU",
        style = DynaMonoTypography.LabelMono.copy(fontSize = 10.sp),
        color = iconColor,
      )
    }
    Icon(
      imageVector = Icons.Filled.Close,
      contentDescription = "Tutup",
      tint = iconColor,
      modifier = Modifier.size(14.dp),
    )
  }
}

@Composable
private fun CollapsedPillContent(
  activity: ActivityState,
  appearance: IslandAppearance,
  expression: ExpressionState,
  batteryState: BatterySnapshot,
  weather: WeatherSnapshot,
  prayerSchedule: PrayerSchedule,
  fgColor: Color,
  accentColor: Color,
  iconColor: Color,
) {
  val horizontalPad =
    if (
      activity.type == ActivityType.IDLE &&
        !appearance.punchHoleModeEnabled &&
        appearance.idleDisplayMode == IdleDisplayMode.CIRCLE_FACE
    ) {
      4.dp
    } else {
      12.dp
    }

  var now by remember { mutableStateOf(LocalDateTime.now()) }
  LaunchedEffect(appearance.idleSideInfoType) {
    if (appearance.idleSideInfoType == IdleSideInfoType.CLOCK_DATE) {
      while (true) {
        now = LocalDateTime.now()
        delay(15_000L)
      }
    }
  }

  val sideInfoLabel =
    when (appearance.idleSideInfoType) {
      IdleSideInfoType.WEATHER ->
        weather.temperatureC?.let { "${it.roundToInt()}°C" } ?: "--°C"
      IdleSideInfoType.PRAYER ->
        prayerSchedule.nextPrayer?.let { "${it.name.label.take(3)} ${it.formattedTime}" } ?: "Shalat"
      IdleSideInfoType.BATTERY -> "${batteryState.levelPercent}%"
      IdleSideInfoType.CLOCK_DATE ->
        "${now.format(DateTimeFormatter.ofPattern("HH:mm"))} • ${now.format(DateTimeFormatter.ofPattern("dd/MM"))}"
      IdleSideInfoType.NONE -> null
    }

  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = horizontalPad, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    when (activity.type) {
      ActivityType.IDLE -> {
        val faceSize = (appearance.heightDp * 0.64f).coerceIn(18f, 28f).dp
        if (appearance.punchHoleModeEnabled) {
          val cutoutGap = appearance.punchHoleWidthDp.coerceIn(18f, 44f).dp
          Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            DynamicIslandFace(
              expression = expression,
              featureColor = fgColor,
              accentColor = accentColor,
              animationEnabled = appearance.animationEnabled,
              sizeDp = faceSize,
            )
          }
          Spacer(modifier = Modifier.width(cutoutGap))
          Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            if (sideInfoLabel != null) {
              Text(
                text = sideInfoLabel,
                style = DynaMonoTypography.LabelMono.copy(fontSize = 10.sp),
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            } else {
              Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(accentColor))
            }
          }
        } else {
          when (appearance.idleDisplayMode) {
            IdleDisplayMode.CIRCLE_FACE,
            IdleDisplayMode.PILL_CENTER_FACE -> {
              Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                DynamicIslandFace(
                  expression = expression,
                  featureColor = fgColor,
                  accentColor = accentColor,
                  animationEnabled = appearance.animationEnabled,
                  sizeDp = faceSize,
                )
              }
            }
            IdleDisplayMode.PILL_LEFT_FACE_INFO -> {
              if (sideInfoLabel == null) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                  DynamicIslandFace(
                    expression = expression,
                    featureColor = fgColor,
                    accentColor = accentColor,
                    animationEnabled = appearance.animationEnabled,
                    sizeDp = faceSize,
                  )
                }
              } else {
                DynamicIslandFace(
                  expression = expression,
                  featureColor = fgColor,
                  accentColor = accentColor,
                  animationEnabled = appearance.animationEnabled,
                  sizeDp = faceSize,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = sideInfoLabel,
                  style = DynaMonoTypography.LabelMono.copy(fontSize = 11.sp),
                  color = fgColor,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
      ActivityType.NOTIFICATION -> {
        Icon(
          imageVector =
            if (activity.replyCapability != null) Icons.AutoMirrored.Filled.Reply
            else Icons.Filled.Notifications,
          contentDescription = null,
          tint = iconColor,
          modifier = Modifier.size(15.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = activity.title,
          style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
          color = fgColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(fgColor))
      }
      ActivityType.TIMER,
      ActivityType.STOPWATCH -> {
        Icon(
          imageVector = Icons.Filled.Timer,
          contentDescription = null,
          tint = iconColor,
          modifier = Modifier.size(15.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = activity.title,
          style = DynaMonoTypography.LabelMono,
          color = fgColor,
          maxLines = 1,
        )
      }
      ActivityType.MEDIA -> {
        val art = activity.mediaAlbumArt
        if (art != null) {
          Image(
            bitmap = art.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(18.dp).clip(RoundedCornerShape(5.dp)),
          )
        } else {
          Icon(
            imageVector = Icons.Filled.MusicNote,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(15.dp),
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = activity.title,
          style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
          color = fgColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
      }
      ActivityType.CALL -> {
        val indicatorColor =
          if (activity.isCallMuted) DynaPalette.IslandIndicatorMute
          else DynaPalette.IslandIndicatorLive
        Icon(
          imageVector = Icons.Filled.Call,
          contentDescription = null,
          tint = indicatorColor,
          modifier = Modifier.size(15.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = activity.title,
          style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
          color = fgColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Box(
          modifier =
            Modifier.size(7.dp)
              .clip(CircleShape)
              .background(indicatorColor)
              .testTag("pill_call_mic_indicator")
        )
      }
      ActivityType.CHARGING -> {
        val strings = LocalDynaStrings.current
        val percent = (activity.batteryLevel ?: batteryState.levelPercent).coerceIn(0, 100)
        val isFull = activity.isChargingFull || percent >= 100
        val chargingTint = DynaPalette.IslandIndicatorLive
        val statusText = if (isFull) strings.pillChargedCompact else strings.pillChargingCompact

        Box(
          modifier =
            Modifier.size(20.dp)
              .clip(CircleShape)
              .background(chargingTint.copy(alpha = 0.16f))
              .testTag("pill_charging_icon"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.BatteryChargingFull,
            contentDescription = null,
            tint = chargingTint,
            modifier = Modifier.size(13.dp),
          )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = statusText,
          style =
            MaterialTheme.typography.bodySmall.copy(
              fontWeight = FontWeight.Medium,
              fontSize = 11.sp,
            ),
          color = fgColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f).testTag("pill_charging_status"),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Box(
            modifier =
              Modifier.width(16.dp)
                .height(7.dp)
                .clip(CircleShape)
                .background(fgColor.copy(alpha = 0.14f)),
            contentAlignment = Alignment.CenterStart,
          ) {
            Box(
              modifier =
                Modifier.fillMaxWidth(fraction = (percent / 100f).coerceIn(0.12f, 1f))
                  .height(7.dp)
                  .clip(CircleShape)
                  .background(chargingTint)
            )
          }
          Text(
            text = "$percent%",
            style =
              DynaMonoTypography.LabelMono.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
              ),
            color = chargingTint,
            maxLines = 1,
            modifier = Modifier.testTag("pill_charging_percent"),
          )
        }
      }
      ActivityType.LOW_BATTERY,
      ActivityType.PRAYER_ALARM -> {
        val (icon, tint) = systemActivityIcon(activity.type)
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = tint,
          modifier = Modifier.size(15.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = activity.title,
          style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
          color = fgColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}
