package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.ActivityType
import com.example.domain.model.IdleDisplayMode
import com.example.domain.model.IdlePlacement
import com.example.domain.model.IdleSideInfoType
import com.example.domain.model.IslandAppearance
import com.example.domain.model.IslandThemeColors
import com.example.domain.model.IslandThemePreset
import com.example.domain.model.QuickMenuCategory
import com.example.domain.model.ShortcutAppItem
import com.example.domain.model.withPowerSaverApplied
import com.example.ui.components.BentoCard
import com.example.ui.components.DynaIslandPill
import com.example.ui.components.DynaSecondaryButton
import com.example.ui.components.DynaSettingRow
import com.example.ui.components.DynaStatusBadge
import com.example.ui.components.DynaSwitch
import com.example.ui.theme.DynaMonoTypography
import com.example.ui.theme.LocalDynaStrings
import com.example.ui.theme.LocalDynaTokens
import com.example.ui.viewmodel.DynaUiState
import java.time.LocalDate
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private enum class ColorEditTarget {
  BG,
  FG,
  ACCENT,
}

@Composable
fun GayaScreen(
  uiState: DynaUiState,
  onUpdateAppearance: ((IslandAppearance) -> IslandAppearance) -> Unit,
  onSetThemePreset: (IslandThemePreset) -> Unit,
  onUpdateCustomColors: (IslandThemeColors) -> Unit,
  onResetAppearance: () -> Unit,
  onTestNotification: () -> Unit,
  onTestChatNotification: () -> Unit,
  onTestMusic: () -> Unit,
  onTestCall: () -> Unit,
  onToggleOverlayExpanded: () -> Unit,
  onSelectQuickCategory: (QuickMenuCategory) -> Unit,
  onHideIsland: () -> Unit,
  onRestoreIsland: () -> Unit,
  onStartTimer: (Int) -> Unit,
  onToggleTimerPause: () -> Unit,
  onStopTimer: () -> Unit,
  onStartStopwatch: () -> Unit,
  onToggleStopwatchPause: () -> Unit,
  onLapStopwatch: () -> Unit,
  onStopStopwatch: () -> Unit,
  onDismissNotification: () -> Unit,
  onStartReply: () -> Unit,
  onCancelReply: () -> Unit,
  onSendSimulatedReply: () -> Unit,
  onMediaPlayPause: () -> Unit,
  onMediaFavorite: () -> Unit,
  onDismissMedia: () -> Unit,
  onCallToggleMute: () -> Unit,
  onCallToggleVideo: () -> Unit,
  onDismissCall: () -> Unit,
  onLaunchShortcut: (String) -> Unit,
  onOpenCalendarDate: (LocalDate) -> Unit,
  onRefreshWeather: () -> Unit,
  onSwapSecondaryActivity: (ActivityType) -> Unit,
  getAppIconBitmap: (String) -> Bitmap?,
  modifier: Modifier = Modifier,
  onRestoreMedia: () -> Unit = {},
  onRestoreCall: () -> Unit = {},
  onTestCharging: () -> Unit = {},
  onDismissCharging: () -> Unit = {},
) {
  val tokens = LocalDynaTokens.current
  val strings = LocalDynaStrings.current
  val appearance = uiState.settings.appearance
  val coroutineScope = rememberCoroutineScope()
  val pagerState = rememberPagerState(pageCount = { 4 })

  val orderedShortcuts =
    remember(
      uiState.settings.pinnedShortcutPackages,
      uiState.settings.shortcutSlots,
      uiState.installedApps,
    ) {
      uiState.settings.orderedShortcuts().mapNotNull { pkg ->
        uiState.installedApps.firstOrNull { it.packageName == pkg }
          ?: ShortcutAppItem(packageName = pkg, label = pkg.substringAfterLast('.'))
      }
    }

  val slideTitles =
    listOf(
      strings.styleSlideIdleTitle,
      strings.styleSlideColorTitle,
      strings.styleSlideNotifTitle,
      strings.styleSlideMenuTitle,
    )

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .testTag("gaya_scroll_column")
        .verticalScroll(rememberScrollState())
        .statusBarsPadding()
        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = tokens.bottomNavClearance),
    verticalArrangement = Arrangement.spacedBy(24.dp),
  ) {
    Text(
      text = strings.styleTitle,
      style = MaterialTheme.typography.headlineLarge,
      color = tokens.textPrimary,
      modifier = Modifier.testTag("gaya_title"),
    )

    // Top Live Interactive Preview Container
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Surface(
        modifier = Modifier.fillMaxWidth().testTag("gaya_preview_card"),
        shape = RoundedCornerShape(tokens.radiusXl),
        color = tokens.surfaceInset,
        border = BorderStroke(1.dp, tokens.borderHairline),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 16.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = strings.stylePreviewLabel,
            style = DynaMonoTypography.LabelMono,
            color = tokens.textMuted,
          )
          Spacer(modifier = Modifier.height(14.dp))
          Box(
            modifier = Modifier.fillMaxWidth().heightIn(min = 124.dp),
            contentAlignment = Alignment.TopCenter,
          ) {
            DynaIslandPill(
              activity = uiState.activity,
              appearance = appearance.withPowerSaverApplied(uiState.isBatterySaverActive),
              isExpanded = uiState.isOverlayExpanded,
              showNotificationPreview = uiState.settings.showNotificationPreview,
              isReplying = uiState.isReplying,
              isDimmed = uiState.isDimmed,
              isIslandHidden = uiState.isIslandHidden,
              quickMenuCategory = uiState.quickMenuCategory,
              quickMenuItems = uiState.settings.enabledQuickMenuItems(),
              batteryState = uiState.batteryState,
              weather = uiState.weather,
              prayerSchedule = uiState.prayerSchedule,
              shortcutSlots = orderedShortcuts,
              installedApps = uiState.installedApps,
              appIconProvider = getAppIconBitmap,
              language = uiState.settings.language,
              hideTopDotEnabled = uiState.settings.hideTopDotEnabled,
              maxWidthDp = 312f,
              onClick = onToggleOverlayExpanded,
              onSwipeUpCollapse = onToggleOverlayExpanded,
              onHideIsland = onHideIsland,
              onRestoreIsland = onRestoreIsland,
              onToggleTimerPause = onToggleTimerPause,
              onStopTimer = onStopTimer,
              onStartTimer = onStartTimer,
              onStartStopwatch = onStartStopwatch,
              onToggleStopwatchPause = onToggleStopwatchPause,
              onLapStopwatch = onLapStopwatch,
              onStopStopwatch = onStopStopwatch,
              onDismissNotification = onDismissNotification,
              onMarkNotificationRead = onDismissNotification,
              onStartReply = onStartReply,
              onCancelReply = onCancelReply,
              onSendReply = { onSendSimulatedReply() },
              onMediaPlayPause = onMediaPlayPause,
              onMediaFavorite = onMediaFavorite,
              onDismissMedia = onDismissMedia,
              onRestoreMedia = onRestoreMedia,
              onCallToggleMute = onCallToggleMute,
              onCallToggleVideo = onCallToggleVideo,
              onCallDecline = onDismissCall,
              onDismissCall = onDismissCall,
              onRestoreCall = onRestoreCall,
              onDismissCharging = onDismissCharging,
              onSelectQuickCategory = onSelectQuickCategory,
              onOpenCalendarDate = onOpenCalendarDate,
              onRefreshWeather = onRefreshWeather,
              onLaunchShortcut = onLaunchShortcut,
              onSelectExpression = { exp ->
                onUpdateAppearance { it.copy(selectedExpression = exp) }
              },
              onSelectIdleMode = { mode ->
                onUpdateAppearance { it.copy(idleDisplayMode = mode) }
              },
              onSelectIdlePlacement = { placement ->
                onUpdateAppearance { it.copy(idlePlacement = placement) }
              },
              onSwapSecondaryActivity = onSwapSecondaryActivity,
            )
          }
        }
      }

      // 4 Horizontally Scrollable Test Action Buttons (Notification, Chat, Music, Call)
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("gaya_test_buttons_row"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        GayaTestActionButton(
          label = strings.styleTestNotif,
          onClick = onTestNotification,
          testTag = "gaya_test_notif",
        )
        GayaTestActionButton(
          label = strings.styleTestChat,
          onClick = onTestChatNotification,
          testTag = "gaya_test_chat",
        )
        GayaTestActionButton(
          label = strings.styleTestMusic,
          onClick = onTestMusic,
          testTag = "gaya_test_music",
        )
        GayaTestActionButton(
          label = strings.styleTestCall,
          onClick = onTestCall,
          testTag = "gaya_test_call",
        )
        GayaTestActionButton(
          label = strings.styleTestCharging,
          onClick = onTestCharging,
          testTag = "gaya_test_charging",
        )
      }
    }

    // Bottom 4-Slide Controls Pager (Idle, Color, Notification, Menu)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        slideTitles.forEachIndexed { idx, title ->
          val selected = pagerState.currentPage == idx
          Surface(
            modifier =
              Modifier.weight(1f)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(tokens.radiusMd))
                .clickable { coroutineScope.launch { pagerState.scrollToPage(idx) } }
                .testTag("gaya_slide_tab_$idx"),
            shape = RoundedCornerShape(tokens.radiusMd),
            color = if (selected) tokens.accentPrimary else tokens.surfaceCard,
            border =
              BorderStroke(1.dp, if (selected) tokens.accentPrimary else tokens.borderHairline),
          ) {
            Box(
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = title,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = if (selected) tokens.onAccentPrimary else tokens.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      HorizontalPager(
        state = pagerState,
        verticalAlignment = Alignment.Top,
        modifier = Modifier.fillMaxWidth().testTag("gaya_controls_pager"),
      ) { page ->
        when (page) {
          0 ->
            GayaIdleSlide(
              uiState = uiState,
              appearance = appearance,
              onUpdateAppearance = onUpdateAppearance,
            )
          1 ->
            GayaColorSlide(
              appearance = appearance,
              onSetThemePreset = onSetThemePreset,
              onUpdateCustomColors = onUpdateCustomColors,
            )
          2 ->
            GayaNotificationSlide(
              appearance = appearance,
              onUpdateAppearance = onUpdateAppearance,
            )
          else ->
            GayaMenuSlide(
              appearance = appearance,
              onUpdateAppearance = onUpdateAppearance,
              onResetAppearance = onResetAppearance,
            )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        repeat(4) { idx ->
          val active = pagerState.currentPage == idx
          Box(
            modifier =
              Modifier.padding(horizontal = 4.dp)
                .size(if (active) 7.dp else 6.dp)
                .clip(CircleShape)
                .background(if (active) tokens.accentPrimary else tokens.borderStrong)
          )
        }
      }
    }
  }
}

@Composable
private fun GayaTestActionButton(
  label: String,
  onClick: () -> Unit,
  testTag: String,
) {
  val tokens = LocalDynaTokens.current
  Surface(
    modifier =
      Modifier.heightIn(min = 48.dp)
        .clip(RoundedCornerShape(tokens.radiusMd))
        .clickable(onClick = onClick)
        .testTag(testTag),
    shape = RoundedCornerShape(tokens.radiusMd),
    color = tokens.surfaceCard,
    border = BorderStroke(1.dp, tokens.borderStrong),
  ) {
    Box(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
        color = tokens.textPrimary,
        textAlign = TextAlign.Center,
        maxLines = 1,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GayaIdleSlide(
  uiState: DynaUiState,
  appearance: IslandAppearance,
  onUpdateAppearance: ((IslandAppearance) -> IslandAppearance) -> Unit,
) {
  val tokens = LocalDynaTokens.current
  val strings = LocalDynaStrings.current

  BentoCard(headerLabel = strings.styleSlideIdleTitle) {
    Text(
      text = strings.styleIdleLayoutLabel,
      style = MaterialTheme.typography.bodySmall,
      color = tokens.textSecondary,
    )
    Spacer(modifier = Modifier.height(6.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      IdleDisplayMode.entries.forEach { mode ->
        val selected = appearance.idleDisplayMode == mode
        Surface(
          modifier =
            Modifier.weight(1f)
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(tokens.radiusMd))
              .clickable { onUpdateAppearance { it.copy(idleDisplayMode = mode) } }
              .testTag("gaya_idle_mode_${mode.name}"),
          shape = RoundedCornerShape(tokens.radiusMd),
          color = if (selected) tokens.accentPrimary else tokens.surfaceRaised,
          border =
            BorderStroke(1.dp, if (selected) tokens.accentPrimary else tokens.borderHairline),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
          ) {
            Box(
              modifier =
                Modifier.size(7.dp)
                  .clip(CircleShape)
                  .background(if (selected) tokens.onAccentPrimary else tokens.borderStrong)
            )
            Text(
              text = mode.localizedLabel(uiState.settings.language),
              style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium),
              color = if (selected) tokens.onAccentPrimary else tokens.textPrimary,
              textAlign = TextAlign.Center,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(10.dp))
    HorizontalDivider(color = tokens.borderHairline)
    Spacer(modifier = Modifier.height(8.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      GayaSliderControl(
        label = strings.styleWidthLabel,
        valueText = "${appearance.widthDp.roundToInt()} dp",
        value = appearance.widthDp,
        valueRange = 92f..220f,
        onValueChange = { v -> onUpdateAppearance { it.copy(widthDp = v) } },
        testTag = "gaya_slider_idle_width",
        modifier = Modifier.weight(1f),
      )
      GayaSliderControl(
        label = strings.styleHeightLabel,
        valueText = "${appearance.heightDp.roundToInt()} dp",
        value = appearance.heightDp,
        valueRange = 30f..54f,
        onValueChange = { v -> onUpdateAppearance { it.copy(heightDp = v) } },
        testTag = "gaya_slider_idle_height",
        modifier = Modifier.weight(1f),
      )
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      GayaSliderControl(
        label = strings.styleTopOffsetLabel,
        valueText = "${appearance.topOffsetDp.roundToInt()} dp",
        value = appearance.topOffsetDp,
        valueRange = 0f..48f,
        onValueChange = { v -> onUpdateAppearance { it.copy(topOffsetDp = v) } },
        testTag = "gaya_slider_top_offset",
        modifier = Modifier.weight(1f),
      )
      GayaSliderControl(
        label = strings.styleHorizontalOffsetLabel,
        valueText = "${appearance.horizontalOffsetDp.roundToInt()} dp",
        value = appearance.horizontalOffsetDp,
        valueRange = -64f..64f,
        onValueChange = { v -> onUpdateAppearance { it.copy(horizontalOffsetDp = v) } },
        testTag = "gaya_slider_horizontal_offset",
        modifier = Modifier.weight(1f),
      )
    }

    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = strings.styleSideInfoLabel,
      style = MaterialTheme.typography.bodySmall,
      color = tokens.textSecondary,
    )
    Spacer(modifier = Modifier.height(6.dp))
    FlowRow(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      IdleSideInfoType.entries.forEach { infoType ->
        val selected = appearance.idleSideInfoType == infoType
        Surface(
          modifier =
            Modifier.heightIn(min = 48.dp)
              .clip(RoundedCornerShape(tokens.radiusMd))
              .clickable { onUpdateAppearance { it.copy(idleSideInfoType = infoType) } }
              .testTag("gaya_side_info_${infoType.name}"),
          shape = RoundedCornerShape(tokens.radiusMd),
          color = if (selected) tokens.accentPrimary else tokens.surfaceRaised,
          border =
            BorderStroke(1.dp, if (selected) tokens.accentPrimary else tokens.borderHairline),
        ) {
          Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = infoType.localizedLabel(uiState.settings.language),
              style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
              color = if (selected) tokens.onAccentPrimary else tokens.textPrimary,
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(8.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      val placements =
        listOf(
          IdlePlacement.FLOATING to strings.stylePlacementFloating,
          IdlePlacement.FIXED_TOP to strings.stylePlacementFixed,
        )
      placements.forEach { (placement, label) ->
        val selected = appearance.idlePlacement == placement
        Surface(
          modifier =
            Modifier.weight(1f)
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(tokens.radiusMd))
              .clickable { onUpdateAppearance { it.copy(idlePlacement = placement) } }
              .testTag("gaya_placement_${placement.name}"),
          shape = RoundedCornerShape(tokens.radiusMd),
          color = if (selected) tokens.accentPrimary else tokens.surfaceRaised,
          border =
            BorderStroke(1.dp, if (selected) tokens.accentPrimary else tokens.borderHairline),
        ) {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(
              text = label,
              style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
              color = if (selected) tokens.onAccentPrimary else tokens.textPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(8.dp))
    DynaSettingRow(
      title = strings.stylePunchHoleLabel,
      description = strings.stylePunchHoleDesc,
      showDivider = true,
    ) {
      DynaSwitch(
        checked = appearance.punchHoleModeEnabled,
        onCheckedChange = { enabled ->
          onUpdateAppearance { it.copy(punchHoleModeEnabled = enabled) }
        },
        testTag = "gaya_punch_hole_switch",
      )
    }
    if (appearance.punchHoleModeEnabled) {
      GayaSliderControl(
        label = strings.stylePunchHoleWidthLabel,
        valueText = "${appearance.punchHoleWidthDp.roundToInt()} dp",
        value = appearance.punchHoleWidthDp,
        valueRange = 18f..44f,
        onValueChange = { v -> onUpdateAppearance { it.copy(punchHoleWidthDp = v) } },
        testTag = "gaya_slider_punch_hole_width",
      )
    }

    DynaSettingRow(
      title = strings.styleAutoDimLabel,
      showDivider = appearance.autoDimEnabled,
    ) {
      DynaSwitch(
        checked = appearance.autoDimEnabled,
        onCheckedChange = { enabled -> onUpdateAppearance { it.copy(autoDimEnabled = enabled) } },
        testTag = "gaya_auto_dim_switch",
      )
    }
    if (appearance.autoDimEnabled) {
      GayaSliderControl(
        label = strings.styleAutoDimDelayLabel,
        valueText = "${appearance.autoDimDelaySeconds} s",
        value = appearance.autoDimDelaySeconds.toFloat(),
        valueRange = 2f..15f,
        onValueChange = { v -> onUpdateAppearance { it.copy(autoDimDelaySeconds = v.roundToInt()) } },
        testTag = "gaya_slider_dim_delay",
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GayaColorSlide(
  appearance: IslandAppearance,
  onSetThemePreset: (IslandThemePreset) -> Unit,
  onUpdateCustomColors: (IslandThemeColors) -> Unit,
) {
  val tokens = LocalDynaTokens.current
  val strings = LocalDynaStrings.current
  val resolved = appearance.resolvedColors()
  var editTarget by remember { mutableStateOf(ColorEditTarget.BG) }

  val targetArgb =
    when (editTarget) {
      ColorEditTarget.BG -> resolved.backgroundArgb
      ColorEditTarget.FG -> resolved.foregroundArgb
      ColorEditTarget.ACCENT -> resolved.accentArgb
    }

  val hsv = remember(targetArgb) {
    val out = FloatArray(3)
    AndroidColor.colorToHSV((targetArgb and 0xFFFFFFFFL).toInt(), out)
    out
  }
  val hue = hsv[0]
  val sat = hsv[1]
  val value = hsv[2]

  fun applyColorChange(newColor: Color) {
    val argbLong = newColor.toArgb().toLong() and 0xFFFFFFFFL
    val updated =
      when (editTarget) {
        ColorEditTarget.BG -> resolved.copy(backgroundArgb = argbLong)
        ColorEditTarget.FG -> {
          val mutedIcon = newColor.copy(alpha = 0.72f).toArgb().toLong() and 0xFFFFFFFFL
          resolved.copy(foregroundArgb = argbLong, iconArgb = mutedIcon)
        }
        ColorEditTarget.ACCENT -> resolved.copy(accentArgb = argbLong)
      }
    onUpdateCustomColors(updated)
  }

  BentoCard(headerLabel = strings.styleSlideColorTitle) {
    Text(
      text = strings.styleColorPresetLabel,
      style = MaterialTheme.typography.bodySmall,
      color = tokens.textSecondary,
    )
    Spacer(modifier = Modifier.height(8.dp))
    FlowRow(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      IslandThemePreset.entries.forEach { preset ->
        val selected = appearance.themePreset == preset
        val presetColors =
          when (preset) {
            IslandThemePreset.MIDNIGHT -> IslandThemeColors.Midnight
            IslandThemePreset.MINIMAL -> IslandThemeColors.Minimal
            IslandThemePreset.AURORA -> IslandThemeColors.Aurora
            IslandThemePreset.AMBER -> IslandThemeColors.Amber
            IslandThemePreset.COBALT -> IslandThemeColors.Cobalt
            IslandThemePreset.CUSTOM -> appearance.customColors
          }
        Surface(
          modifier =
            Modifier.heightIn(min = 48.dp)
              .clip(RoundedCornerShape(tokens.radiusMd))
              .clickable { onSetThemePreset(preset) }
              .testTag("gaya_color_preset_${preset.name}"),
          shape = RoundedCornerShape(tokens.radiusMd),
          color = if (selected) tokens.accentPrimary else tokens.surfaceRaised,
          border =
            BorderStroke(1.dp, if (selected) tokens.accentPrimary else tokens.borderHairline),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Box(
              modifier =
                Modifier.size(14.dp)
                  .clip(CircleShape)
                  .background(Color(presetColors.backgroundArgb))
                  .border(1.dp, Color(presetColors.accentArgb), CircleShape)
            )
            Text(
              text = preset.displayName,
              style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
              color = if (selected) tokens.onAccentPrimary else tokens.textPrimary,
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))
    DynaStatusBadge(
      text =
        if (resolved.hasReadableContrast) strings.styleContrastGood else strings.styleContrastLow,
      dotColor = if (resolved.hasReadableContrast) tokens.statusActive else tokens.statusDanger,
      borderColor =
        (if (resolved.hasReadableContrast) tokens.statusActive else tokens.statusDanger)
          .copy(alpha = 0.45f),
      modifier = Modifier.testTag("gaya_color_contrast_badge"),
    )

    Spacer(modifier = Modifier.height(14.dp))
    HorizontalDivider(color = tokens.borderHairline)
    Spacer(modifier = Modifier.height(12.dp))

    // Target selector: Background / Text / Accent
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      val targets =
        listOf(
          Triple(ColorEditTarget.BG, strings.styleColorBgLabel, "gaya_color_target_bg"),
          Triple(ColorEditTarget.FG, strings.styleColorFgLabel, "gaya_color_target_fg"),
          Triple(ColorEditTarget.ACCENT, strings.styleColorAccentLabel, "gaya_color_target_accent"),
        )
      targets.forEach { (target, label, tag) ->
        val selected = editTarget == target
        val previewHex =
          when (target) {
            ColorEditTarget.BG -> resolved.backgroundArgb
            ColorEditTarget.FG -> resolved.foregroundArgb
            ColorEditTarget.ACCENT -> resolved.accentArgb
          }
        Surface(
          modifier =
            Modifier.weight(1f)
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(tokens.radiusMd))
              .clickable { editTarget = target }
              .testTag(tag),
          shape = RoundedCornerShape(tokens.radiusMd),
          color = if (selected) tokens.accentPrimary else tokens.surfaceRaised,
          border =
            BorderStroke(1.dp, if (selected) tokens.accentPrimary else tokens.borderHairline),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            Box(
              modifier =
                Modifier.size(12.dp)
                  .clip(CircleShape)
                  .background(Color(previewHex))
                  .border(1.dp, tokens.borderStrong, CircleShape)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = label,
              style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
              color = if (selected) tokens.onAccentPrimary else tokens.textPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Hex readout + quick curated swatches for the selected target
    val swatches =
      when (editTarget) {
        ColorEditTarget.BG ->
          listOf(0xFF141416L, 0xFF1B1F27L, 0xFF101C18L, 0xFF21171AL, 0xFF0F172AL, 0xFFF2F2F5L)
        ColorEditTarget.FG ->
          listOf(0xFFF1F1F3L, 0xFFE2E8F0L, 0xFFFAF5FFL, 0xFFFEF3C7L, 0xFF18181BL, 0xFF27272AL)
        ColorEditTarget.ACCENT ->
          listOf(0xFFF1F1F3L, 0xFF2ECC8BL, 0xFF38BDF8L, 0xFFFFB74DL, 0xFFF472B6L, 0xFFA78BFAL)
      }

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        swatches.forEachIndexed { idx, swatchArgb ->
          val isCurrent = (targetArgb and 0xFFFFFFL) == (swatchArgb and 0xFFFFFFL)
          Box(
            modifier =
              Modifier.size(30.dp)
                .clip(RoundedCornerShape(tokens.radiusSm))
                .background(Color(swatchArgb))
                .border(
                  width = if (isCurrent) 2.dp else 1.dp,
                  color = if (isCurrent) tokens.accentPrimary else tokens.borderStrong,
                  shape = RoundedCornerShape(tokens.radiusSm),
                )
                .clickable { applyColorChange(Color(swatchArgb)) }
                .testTag("gaya_color_swatch_$idx")
          )
        }
      }
      Text(
        text = "#${((targetArgb and 0xFFFFFFL)).toString(16).uppercase().padStart(6, '0')}",
        style = DynaMonoTypography.LabelMono,
        color = tokens.textSecondary,
        modifier = Modifier.testTag("gaya_color_hex_value"),
      )
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Interactive 2D Saturation & Brightness Pad
    SvColorPad(
      hue = hue,
      saturation = sat,
      value = value,
      onSvChange = { newSat, newVal ->
        val rgbInt = AndroidColor.HSVToColor(floatArrayOf(hue, newSat, newVal))
        applyColorChange(Color(rgbInt))
      },
      modifier =
        Modifier.fillMaxWidth()
          .height(96.dp)
          .clip(RoundedCornerShape(tokens.radiusMd))
          .border(1.dp, tokens.borderHairline, RoundedCornerShape(tokens.radiusMd))
          .testTag("gaya_color_sv_pad"),
    )

    Spacer(modifier = Modifier.height(10.dp))

    // Hue Spectrum Strip
    HueSpectrumBar(
      hue = hue,
      onHueChange = { newHue ->
        val rgbInt = AndroidColor.HSVToColor(floatArrayOf(newHue, sat.coerceAtLeast(0.05f), value))
        applyColorChange(Color(rgbInt))
      },
      modifier =
        Modifier.fillMaxWidth()
          .height(28.dp)
          .clip(RoundedCornerShape(tokens.radiusSm))
          .border(1.dp, tokens.borderHairline, RoundedCornerShape(tokens.radiusSm))
          .testTag("gaya_color_hue_bar"),
    )
  }
}

@Composable
private fun SvColorPad(
  hue: Float,
  saturation: Float,
  value: Float,
  onSvChange: (Float, Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val pureHueColor = remember(hue) { Color(AndroidColor.HSVToColor(floatArrayOf(hue, 1f, 1f))) }
  Box(
    modifier =
      modifier
        .pointerInput(hue) {
          detectTapGestures { pos ->
            val s = (pos.x / size.width.toFloat()).coerceIn(0f, 1f)
            val v = (1f - (pos.y / size.height.toFloat())).coerceIn(0f, 1f)
            onSvChange(s, v)
          }
        }
        .pointerInput(hue) {
          detectDragGestures { change, _ ->
            change.consume()
            val s = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
            val v = (1f - (change.position.y / size.height.toFloat())).coerceIn(0f, 1f)
            onSvChange(s, v)
          }
        }
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      drawRect(
        brush = Brush.horizontalGradient(listOf(Color(0xFFF4F4F5L), pureHueColor))
      )
      drawRect(
        brush = Brush.verticalGradient(listOf(Color.Transparent, Color(0xFF101012L)))
      )
      val cx = (saturation.coerceIn(0f, 1f)) * size.width
      val cy = (1f - value.coerceIn(0f, 1f)) * size.height
      drawCircle(
        color = Color(0xFFF4F4F5L),
        radius = 8.dp.toPx(),
        center = Offset(cx, cy),
        style = Stroke(width = 2.5.dp.toPx()),
      )
      drawCircle(
        color = Color(0xFF141416L),
        radius = 6.dp.toPx(),
        center = Offset(cx, cy),
        style = Stroke(width = 1.5.dp.toPx()),
      )
    }
  }
}

@Composable
private fun HueSpectrumBar(
  hue: Float,
  onHueChange: (Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val spectrum = remember {
    listOf(
      Color(0xFFEF4444L),
      Color(0xFFF59E0BL),
      Color(0xFF22C55EL),
      Color(0xFF06B6D4L),
      Color(0xFF3B82F6L),
      Color(0xFFA855F7L),
      Color(0xFFEC4899L),
      Color(0xFFEF4444L),
    )
  }
  Box(
    modifier =
      modifier
        .pointerInput(Unit) {
          detectTapGestures { pos ->
            val h = ((pos.x / size.width.toFloat()).coerceIn(0f, 1f) * 360f).coerceIn(0f, 359.9f)
            onHueChange(h)
          }
        }
        .pointerInput(Unit) {
          detectDragGestures { change, _ ->
            change.consume()
            val h =
              ((change.position.x / size.width.toFloat()).coerceIn(0f, 1f) * 360f).coerceIn(
                0f,
                359.9f,
              )
            onHueChange(h)
          }
        }
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      drawRect(brush = Brush.horizontalGradient(spectrum))
      val thumbX = (hue.coerceIn(0f, 360f) / 360f) * size.width
      drawCircle(
        color = Color(0xFFF4F4F5L),
        radius = 8.dp.toPx(),
        center = Offset(thumbX, size.height / 2f),
        style = Stroke(width = 2.5.dp.toPx()),
      )
    }
  }
}

@Composable
private fun GayaNotificationSlide(
  appearance: IslandAppearance,
  onUpdateAppearance: ((IslandAppearance) -> IslandAppearance) -> Unit,
) {
  val strings = LocalDynaStrings.current
  BentoCard(headerLabel = strings.styleSlideNotifTitle) {
    GayaSliderControl(
      label = strings.styleNotifWidthLabel,
      valueText = "${appearance.notificationWidthDp.roundToInt()} dp",
      value = appearance.notificationWidthDp,
      valueRange = 240f..344f,
      onValueChange = { v -> onUpdateAppearance { it.copy(notificationWidthDp = v) } },
      testTag = "gaya_slider_notif_width",
    )
    GayaSliderControl(
      label = strings.styleNotifMaxHeightLabel,
      valueText = "${appearance.notificationMaxHeightDp.roundToInt()} dp",
      value = appearance.notificationMaxHeightDp,
      valueRange = 112f..240f,
      onValueChange = { v -> onUpdateAppearance { it.copy(notificationMaxHeightDp = v) } },
      testTag = "gaya_slider_notif_height",
    )
    GayaSliderControl(
      label = strings.styleNotifOpacityLabel,
      valueText = "${(appearance.notificationOpacity * 100).roundToInt()}%",
      value = appearance.notificationOpacity,
      valueRange = 0.70f..1.00f,
      onValueChange = { v -> onUpdateAppearance { it.copy(notificationOpacity = v) } },
      testTag = "gaya_slider_notif_opacity",
    )
    GayaSliderControl(
      label = strings.styleAutoCollapseLabel,
      valueText = "${appearance.autoCollapseSeconds} s",
      value = appearance.autoCollapseSeconds.toFloat(),
      valueRange = 3f..15f,
      onValueChange = { v -> onUpdateAppearance { it.copy(autoCollapseSeconds = v.roundToInt()) } },
      testTag = "gaya_slider_auto_collapse",
    )
  }
}

@Composable
private fun GayaMenuSlide(
  appearance: IslandAppearance,
  onUpdateAppearance: ((IslandAppearance) -> IslandAppearance) -> Unit,
  onResetAppearance: () -> Unit,
) {
  val strings = LocalDynaStrings.current
  BentoCard(headerLabel = strings.styleSlideMenuTitle) {
    GayaSliderControl(
      label = strings.styleMenuWidthLabel,
      valueText = "${appearance.menuWidthDp.roundToInt()} dp",
      value = appearance.menuWidthDp,
      valueRange = 250f..344f,
      onValueChange = { v -> onUpdateAppearance { it.copy(menuWidthDp = v) } },
      testTag = "gaya_slider_menu_width",
    )
    GayaSliderControl(
      label = strings.styleMenuHeightLabel,
      valueText = "${appearance.menuHeightDp.roundToInt()} dp",
      value = appearance.menuHeightDp,
      valueRange = 210f..300f,
      onValueChange = { v -> onUpdateAppearance { it.copy(menuHeightDp = v) } },
      testTag = "gaya_slider_menu_height",
    )
    Spacer(modifier = Modifier.height(10.dp))
    DynaSecondaryButton(
      text = strings.styleResetGeometry,
      onClick = onResetAppearance,
      icon = Icons.Outlined.RestartAlt,
      testTag = "gaya_reset_dimensions",
      modifier = Modifier.fillMaxWidth(),
    )
  }
}

@Composable
private fun GayaSliderControl(
  label: String,
  valueText: String,
  value: Float,
  valueRange: ClosedFloatingPointRange<Float>,
  onValueChange: (Float) -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalDynaTokens.current
  Column(modifier = modifier.fillMaxWidth().padding(vertical = 2.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
        color = tokens.textPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      Spacer(modifier = Modifier.width(4.dp))
      Text(
        text = valueText,
        style = DynaMonoTypography.LabelMono.copy(fontSize = 11.sp),
        color = tokens.textSecondary,
        maxLines = 1,
      )
    }
    Slider(
      value = value.coerceIn(valueRange.start, valueRange.endInclusive),
      onValueChange = onValueChange,
      valueRange = valueRange,
      modifier = Modifier.fillMaxWidth().testTag(testTag),
      colors =
        SliderDefaults.colors(
          thumbColor = tokens.accentPrimary,
          activeTrackColor = tokens.accentPrimary,
          inactiveTrackColor = tokens.surfaceRaised,
        ),
    )
  }
}
