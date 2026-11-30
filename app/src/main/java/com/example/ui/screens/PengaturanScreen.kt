package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppLanguage
import com.example.domain.model.BatterySaverMode
import com.example.domain.model.CitySearchResult
import com.example.domain.model.DashboardThemeMode
import com.example.ui.components.BentoCard
import com.example.ui.components.DynaConfirmationDialog
import com.example.ui.components.DynaLogoMark
import com.example.ui.components.DynaSecondaryButton
import com.example.ui.components.DynaSettingRow
import com.example.ui.components.DynaStatusBadge
import com.example.ui.components.DynaSwitch
import com.example.ui.theme.DynaMonoTypography
import com.example.ui.theme.LocalDynaStrings
import com.example.ui.theme.LocalDynaTokens
import com.example.ui.viewmodel.DynaUiState

private data class CompactModuleToggle(
  val title: String,
  val checked: Boolean,
  val onCheckedChange: (Boolean) -> Unit,
  val testTag: String,
)

@Composable
fun PengaturanScreen(
  uiState: DynaUiState,
  onRefreshPermissions: () -> Unit,
  onSetLanguage: (AppLanguage) -> Unit,
  onSetDashboardThemeMode: (DashboardThemeMode) -> Unit,
  onSetOverlayEnabled: (Boolean) -> Unit,
  onSetBatterySaverMode: (BatterySaverMode) -> Unit,
  onSetCalendarEnabled: (Boolean) -> Unit,
  onSetWeatherEnabled: (Boolean) -> Unit,
  onSetShortcutsEnabled: (Boolean) -> Unit,
  onSetNotificationActivityEnabled: (Boolean) -> Unit,
  onSetShowNotificationPreview: (Boolean) -> Unit,
  onSetMediaActivityEnabled: (Boolean) -> Unit,
  onSetCallActivityEnabled: (Boolean) -> Unit,
  onSetBatteryActivityEnabled: (Boolean) -> Unit,
  onSetTimerActivityEnabled: (Boolean) -> Unit,
  onSetStopwatchEnabled: (Boolean) -> Unit,
  onSetPrayerAlarmEnabled: (Boolean) -> Unit,
  onSetHideTopDotEnabled: (Boolean) -> Unit,
  onSearchCities: (String) -> Unit,
  onClearCitySearch: () -> Unit,
  onSelectCity: (String, Double, Double) -> Unit,
  onUseCurrentGpsLocation: () -> Unit,
  onResetAllSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalDynaTokens.current
  val strings = LocalDynaStrings.current
  val settings = uiState.settings
  val permissions = uiState.permissions

  var showPrivacyDialog by remember { mutableStateOf(false) }
  var showCityPicker by remember { mutableStateOf(false) }
  var showResetDialog by remember { mutableStateOf(false) }

  val locationLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
      onRefreshPermissions()
    }
  val calendarLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
      onRefreshPermissions()
    }
  val postNotifLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
      onRefreshPermissions()
    }

  if (showPrivacyDialog) {
    AlertDialog(
      onDismissRequest = { showPrivacyDialog = false },
      shape = RoundedCornerShape(tokens.radiusLg),
      containerColor = tokens.surfaceCard,
      titleContentColor = tokens.textPrimary,
      textContentColor = tokens.textSecondary,
      title = { Text(text = strings.settingsPrivacyTitle, style = MaterialTheme.typography.titleLarge) },
      text = { Text(text = strings.settingsPrivacyBody, style = MaterialTheme.typography.bodyMedium) },
      confirmButton = {
        TextButton(
          onClick = { showPrivacyDialog = false },
          shape = RoundedCornerShape(tokens.radiusMd),
        ) {
          Text(strings.closeAction, color = tokens.accentPrimary)
        }
      },
    )
  }

  if (showCityPicker) {
    CityPickerDialog(
      currentCity = settings.cityName,
      searchResults = uiState.citySearchResults,
      isSearching = uiState.isSearchingCity,
      onSearch = onSearchCities,
      onUseGps = {
        onUseCurrentGpsLocation()
        showCityPicker = false
      },
      onSelectCity = { city ->
        onSelectCity(city.name, city.latitude, city.longitude)
        showCityPicker = false
      },
      onDismiss = {
        onClearCitySearch()
        showCityPicker = false
      },
    )
  }

  if (showResetDialog) {
    DynaConfirmationDialog(
      title = strings.settingsResetConfirmTitle,
      body = strings.settingsResetConfirmBody,
      confirmLabel = strings.settingsResetAction,
      cancelLabel = strings.cancelAction,
      onConfirm = {
        showResetDialog = false
        onResetAllSettings()
      },
      onDismiss = { showResetDialog = false },
    )
  }

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .statusBarsPadding()
        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = tokens.bottomNavClearance),
    verticalArrangement = Arrangement.spacedBy(20.dp),
  ) {
    // Clean Monochrome Header
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      DynaLogoMark(size = 42.dp)
      Column {
        Text(
          text = strings.settingsTitle,
          style = MaterialTheme.typography.headlineLarge,
          color = tokens.textPrimary,
          modifier = Modifier.testTag("pengaturan_title"),
        )
        Text(
          text = "${strings.appName} ${strings.settingsHeaderSubtitle}",
          style = DynaMonoTypography.LabelMono,
          color = tokens.textSecondary,
        )
      }
    }

    // Optional Permissions & Privacy
    BentoCard(headerLabel = strings.settingsPermSection) {
      OptionalPermissionRow(
        title = strings.settingsLocationPerm,
        description = strings.settingsLocationPermDesc,
        granted = permissions.hasLocationPermission,
        onRequest = { locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
        testTag = "settings_perm_location",
      )
      HorizontalDivider(color = tokens.borderHairline, modifier = Modifier.padding(vertical = 8.dp))
      OptionalPermissionRow(
        title = strings.settingsCalendarPerm,
        description = strings.settingsCalendarPermDesc,
        granted = permissions.hasCalendarPermission,
        onRequest = { calendarLauncher.launch(Manifest.permission.READ_CALENDAR) },
        testTag = "settings_perm_calendar",
      )
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        HorizontalDivider(color = tokens.borderHairline, modifier = Modifier.padding(vertical = 8.dp))
        OptionalPermissionRow(
          title = strings.settingsPostNotifPerm,
          description = strings.settingsPostNotifPermDesc,
          granted = permissions.hasPostNotificationsPermission,
          onRequest = { postNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
          testTag = "settings_perm_post_notif",
        )
      }
      HorizontalDivider(color = tokens.borderHairline, modifier = Modifier.padding(vertical = 8.dp))
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(tokens.radiusSm))
            .clickable { showPrivacyDialog = true }
            .padding(vertical = 8.dp)
            .testTag("settings_privacy_row"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(
            imageVector = Icons.Outlined.Lock,
            contentDescription = null,
            tint = tokens.textSecondary,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = strings.settingsPrivacyRow,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = tokens.textPrimary,
          )
        }
        Icon(
          imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
          contentDescription = null,
          tint = tokens.textMuted,
          modifier = Modifier.size(18.dp),
        )
      }
    }

    // General Appearance & System
    BentoCard(headerLabel = strings.settingsGeneralSection) {
      DynaSettingRow(title = strings.settingsLanguageLabel) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          SegmentedPillChip(
            label = "ID",
            selected = settings.language == AppLanguage.ID,
            onClick = { onSetLanguage(AppLanguage.ID) },
            testTag = "settings_lang_id",
          )
          SegmentedPillChip(
            label = "EN",
            selected = settings.language == AppLanguage.EN,
            onClick = { onSetLanguage(AppLanguage.EN) },
            testTag = "settings_lang_en",
          )
        }
      }

      DynaSettingRow(title = strings.settingsThemeLabel) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          SegmentedPillChip(
            label = strings.settingsThemeDark,
            selected = settings.dashboardThemeMode == DashboardThemeMode.DARK,
            onClick = { onSetDashboardThemeMode(DashboardThemeMode.DARK) },
            testTag = "settings_theme_dark",
          )
          SegmentedPillChip(
            label = strings.settingsThemeLight,
            selected = settings.dashboardThemeMode == DashboardThemeMode.LIGHT,
            onClick = { onSetDashboardThemeMode(DashboardThemeMode.LIGHT) },
            testTag = "settings_theme_light",
          )
        }
      }

      DynaSettingRow(
        title = strings.settingsOverlaySwitch,
        description = strings.settingsOverlaySwitchDesc,
      ) {
        DynaSwitch(
          checked = settings.isOverlayEnabled,
          onCheckedChange = onSetOverlayEnabled,
          testTag = "settings_overlay_switch",
        )
      }

      Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = strings.settingsBatterySaverLabel,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = tokens.textPrimary,
          )
          if (uiState.isBatterySaverActive) {
            DynaStatusBadge(
              text = strings.settingsBatterySaverActiveBadge,
              dotColor = tokens.statusActive,
              borderColor = tokens.statusActive.copy(alpha = 0.45f),
            )
          }
        }
        Text(
          text = strings.settingsBatterySaverDesc,
          style = MaterialTheme.typography.bodySmall,
          color = tokens.textSecondary,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          SegmentedPillChip(
            label = strings.settingsBatterySaverOff,
            selected = settings.batterySaverMode == BatterySaverMode.OFF,
            onClick = { onSetBatterySaverMode(BatterySaverMode.OFF) },
            testTag = "settings_battery_saver_off",
            modifier = Modifier.weight(1f),
          )
          SegmentedPillChip(
            label = strings.settingsBatterySaverAuto,
            selected = settings.batterySaverMode == BatterySaverMode.AUTO,
            onClick = { onSetBatterySaverMode(BatterySaverMode.AUTO) },
            testTag = "settings_battery_saver_auto",
            modifier = Modifier.weight(1f),
          )
          SegmentedPillChip(
            label = strings.settingsBatterySaverOn,
            selected = settings.batterySaverMode == BatterySaverMode.ALWAYS_ON,
            onClick = { onSetBatterySaverMode(BatterySaverMode.ALWAYS_ON) },
            testTag = "settings_battery_saver_on",
            modifier = Modifier.weight(1f),
          )
        }
      }
      HorizontalDivider(color = tokens.borderHairline)

      Row(
        modifier =
          Modifier.fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(tokens.radiusSm))
            .clickable { showCityPicker = true }
            .padding(vertical = 8.dp)
            .testTag("settings_city_row"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = strings.settingsCityLabel,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = tokens.textPrimary,
          )
          Text(
            text = settings.cityName,
            style = DynaMonoTypography.LabelMono,
            color = tokens.textSecondary,
          )
        }
        Icon(
          imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
          contentDescription = null,
          tint = tokens.textMuted,
          modifier = Modifier.size(18.dp),
        )
      }
    }

    // Compact 2-Column Dynamic Island Modules
    BentoCard(headerLabel = strings.settingsFeaturesSection) {
      val compactModules =
        listOf(
          CompactModuleToggle(
            title = strings.settingsCalendarToggle,
            checked = settings.calendarEnabled,
            onCheckedChange = onSetCalendarEnabled,
            testTag = "settings_toggle_calendar",
          ),
          CompactModuleToggle(
            title = strings.settingsWeatherToggle,
            checked = settings.weatherEnabled,
            onCheckedChange = onSetWeatherEnabled,
            testTag = "settings_toggle_weather",
          ),
          CompactModuleToggle(
            title = strings.settingsShortcutsToggle,
            checked = settings.shortcutsEnabled,
            onCheckedChange = onSetShortcutsEnabled,
            testTag = "settings_toggle_shortcuts",
          ),
          CompactModuleToggle(
            title = strings.settingsNotifToggle,
            checked = settings.notificationActivityEnabled,
            onCheckedChange = onSetNotificationActivityEnabled,
            testTag = "settings_toggle_notif",
          ),
          CompactModuleToggle(
            title = strings.settingsMediaToggle,
            checked = settings.mediaActivityEnabled,
            onCheckedChange = onSetMediaActivityEnabled,
            testTag = "settings_toggle_media",
          ),
          CompactModuleToggle(
            title = strings.settingsCallToggle,
            checked = settings.callActivityEnabled,
            onCheckedChange = onSetCallActivityEnabled,
            testTag = "settings_toggle_call",
          ),
          CompactModuleToggle(
            title = strings.settingsBatteryToggle,
            checked = settings.batteryActivityEnabled,
            onCheckedChange = onSetBatteryActivityEnabled,
            testTag = "settings_toggle_battery",
          ),
          CompactModuleToggle(
            title = strings.settingsTimerToggle,
            checked = settings.timerActivityEnabled,
            onCheckedChange = onSetTimerActivityEnabled,
            testTag = "settings_toggle_timer",
          ),
          CompactModuleToggle(
            title = strings.settingsStopwatchToggle,
            checked = settings.stopwatchEnabled,
            onCheckedChange = onSetStopwatchEnabled,
            testTag = "settings_toggle_stopwatch",
          ),
          CompactModuleToggle(
            title = strings.settingsPrayerToggle,
            checked = settings.prayerAlarmEnabled,
            onCheckedChange = onSetPrayerAlarmEnabled,
            testTag = "settings_toggle_prayer",
          ),
          CompactModuleToggle(
            title = strings.settingsHideDotToggle,
            checked = settings.hideTopDotEnabled,
            onCheckedChange = onSetHideTopDotEnabled,
            testTag = "settings_toggle_hide_dot",
          ),
        )

      Column(
        modifier = Modifier.fillMaxWidth().testTag("settings_compact_modules_grid"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        compactModules.chunked(2).forEach { rowItems ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            rowItems.forEach { mod ->
              Surface(
                modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                shape = RoundedCornerShape(tokens.radiusMd),
                color = tokens.surfaceRaised,
                border = BorderStroke(1.dp, tokens.borderHairline),
              ) {
                Row(
                  modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = mod.title,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 4.dp),
                  )
                  DynaSwitch(
                    checked = mod.checked,
                    onCheckedChange = mod.onCheckedChange,
                    testTag = mod.testTag,
                  )
                }
              }
            }
            if (rowItems.size == 1) {
              Spacer(modifier = Modifier.weight(1f))
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(6.dp))
      DynaSettingRow(
        title = strings.settingsNotifPreviewToggle,
        description = strings.settingsNotifPreviewDesc,
        enabled = settings.notificationActivityEnabled,
        showDivider = false,
      ) {
        DynaSwitch(
          checked = settings.showNotificationPreview,
          onCheckedChange = onSetShowNotificationPreview,
          enabled = settings.notificationActivityEnabled,
          testTag = "settings_toggle_notif_preview",
        )
      }
    }

    // Extension Placeholder & Reset
    BentoCard {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(vertical = 4.dp)
            .testTag("settings_extension_row"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = strings.settingsExtensionTitle,
          style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
          color = tokens.textMuted,
        )
        Surface(
          shape = RoundedCornerShape(tokens.radiusSm),
          color = tokens.surfaceRaised,
          border = BorderStroke(1.dp, tokens.borderHairline),
        ) {
          Text(
            text = strings.settingsExtensionSubtitle,
            style = DynaMonoTypography.LabelMono,
            color = tokens.textMuted,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }

      HorizontalDivider(color = tokens.borderHairline, modifier = Modifier.padding(vertical = 12.dp))

      Text(
        text = strings.settingsResetTitle,
        style = MaterialTheme.typography.titleMedium,
        color = tokens.textPrimary,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = strings.settingsResetDesc,
        style = MaterialTheme.typography.bodySmall,
        color = tokens.textSecondary,
      )
      Spacer(modifier = Modifier.height(12.dp))
      DynaSecondaryButton(
        text = strings.settingsResetTitle,
        onClick = { showResetDialog = true },
        icon = Icons.Outlined.RestartAlt,
        testTag = "settings_reset_button",
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}

@Composable
private fun OptionalPermissionRow(
  title: String,
  description: String,
  granted: Boolean,
  onRequest: () -> Unit,
  testTag: String,
) {
  val tokens = LocalDynaTokens.current
  val strings = LocalDynaStrings.current
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
        color = tokens.textPrimary,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = description,
        style = MaterialTheme.typography.bodySmall,
        color = tokens.textSecondary,
      )
    }
    if (granted) {
      DynaStatusBadge(
        text = strings.gateGranted,
        dotColor = tokens.statusActive,
        borderColor = tokens.statusActive.copy(alpha = 0.45f),
      )
    } else {
      Surface(
        modifier =
          Modifier.heightIn(min = 48.dp)
            .clip(RoundedCornerShape(tokens.radiusSm))
            .clickable(onClick = onRequest)
            .testTag(testTag),
        shape = RoundedCornerShape(tokens.radiusSm),
        color = tokens.surfaceRaised,
        border = BorderStroke(1.dp, tokens.borderStrong),
      ) {
        Box(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = strings.gateOpenSettings,
            style = DynaMonoTypography.LabelMono,
            color = tokens.textPrimary,
          )
        }
      }
    }
  }
}

@Composable
private fun SegmentedPillChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalDynaTokens.current
  Surface(
    modifier =
      modifier
        .heightIn(min = 48.dp)
        .clip(RoundedCornerShape(tokens.radiusSm))
        .clickable(onClick = onClick)
        .testTag(testTag),
    shape = RoundedCornerShape(tokens.radiusSm),
    color = if (selected) tokens.accentPrimary else tokens.surfaceRaised,
    border = BorderStroke(1.dp, if (selected) tokens.accentPrimary else tokens.borderHairline),
  ) {
    Box(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = label,
        style = DynaMonoTypography.LabelMono,
        color = if (selected) tokens.onAccentPrimary else tokens.textSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun CityPickerDialog(
  currentCity: String,
  searchResults: List<CitySearchResult>,
  isSearching: Boolean,
  onSearch: (String) -> Unit,
  onUseGps: () -> Unit,
  onSelectCity: (CitySearchResult) -> Unit,
  onDismiss: () -> Unit,
) {
  val tokens = LocalDynaTokens.current
  val strings = LocalDynaStrings.current
  var query by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(tokens.radiusLg),
    containerColor = tokens.surfaceCard,
    titleContentColor = tokens.textPrimary,
    title = {
      Column {
        Text(text = strings.settingsCityDialogTitle, style = MaterialTheme.typography.titleLarge)
        Text(
          text = currentCity,
          style = DynaMonoTypography.LabelMono,
          color = tokens.textSecondary,
        )
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(tokens.radiusMd))
              .background(tokens.surfaceInset)
              .border(1.dp, tokens.borderHairline, RoundedCornerShape(tokens.radiusMd))
              .padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Filled.Search,
            contentDescription = null,
            tint = tokens.textMuted,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
              Text(
                text = strings.settingsCitySearchHint,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textMuted,
              )
            }
            BasicTextField(
              value = query,
              onValueChange = {
                query = it
                onSearch(it)
              },
              singleLine = true,
              textStyle = MaterialTheme.typography.bodyMedium.copy(color = tokens.textPrimary),
              cursorBrush = SolidColor(tokens.accentPrimary),
              modifier = Modifier.fillMaxWidth().testTag("settings_city_search_input"),
            )
          }
        }

        DynaSecondaryButton(
          text = strings.settingsUseGps,
          onClick = onUseGps,
          icon = Icons.Filled.LocationOn,
          testTag = "settings_use_gps_button",
          modifier = Modifier.fillMaxWidth(),
        )

        if (!isSearching && searchResults.isNotEmpty()) {
          LazyColumn(
            modifier = Modifier.fillMaxWidth().height(180.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            items(searchResults) { city ->
              Surface(
                modifier =
                  Modifier.fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(tokens.radiusMd))
                    .clickable { onSelectCity(city) },
                shape = RoundedCornerShape(tokens.radiusMd),
                color = tokens.surfaceRaised,
                border = BorderStroke(1.dp, tokens.borderHairline),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = listOfNotNull(city.name, city.country).joinToString(", "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = onDismiss,
        shape = RoundedCornerShape(tokens.radiusMd),
      ) {
        Text(strings.closeAction, color = tokens.textSecondary)
      }
    },
  )
}
