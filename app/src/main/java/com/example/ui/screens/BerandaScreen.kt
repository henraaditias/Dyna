package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.AppNotificationMode
import com.example.domain.model.ShortcutAppItem
import com.example.domain.model.UserSettings
import com.example.ui.components.BentoCard
import com.example.ui.components.DynaConfirmationDialog
import com.example.ui.theme.DynaMonoTypography
import com.example.ui.theme.LocalDynaStrings
import com.example.ui.theme.LocalDynaTokens
import com.example.ui.viewmodel.DynaUiState
import kotlin.math.roundToInt

private enum class NotifFilterTab {
  ALL,
  COMPACT_SIDE,
  FULL_SCREEN,
}

@Composable
fun BerandaScreen(
  uiState: DynaUiState,
  onAddShortcut: (String) -> Unit,
  onRemoveShortcut: (String) -> Unit,
  onReorderShortcut: (Int, Int) -> Unit,
  onSetAppNotificationMode: (String, AppNotificationMode) -> Unit,
  getAppIconBitmap: (String) -> Bitmap?,
  modifier: Modifier = Modifier,
  onResetAppNotificationModes: () -> Unit = {},
) {
  val tokens = LocalDynaTokens.current
  val strings = LocalDynaStrings.current

  val orderedApps =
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

  var showAddShortcutPicker by remember { mutableStateOf(false) }
  var shortcutPendingRemoval by remember { mutableStateOf<ShortcutAppItem?>(null) }

  var searchQuery by remember { mutableStateOf("") }
  var selectedFilterTab by remember { mutableStateOf(NotifFilterTab.ALL) }

  val fullCount =
    remember(uiState.installedApps, uiState.settings.appNotificationModes) {
      uiState.installedApps.count {
        uiState.settings.notificationModeFor(it.packageName) == AppNotificationMode.FULL_SCREEN
      }
    }
  val sideCount = (uiState.installedApps.size - fullCount).coerceAtLeast(0)

  val filteredApps =
    remember(
      uiState.installedApps,
      uiState.settings.appNotificationModes,
      searchQuery,
      selectedFilterTab,
    ) {
      val trimmed = searchQuery.trim()
      uiState.installedApps.filter { app ->
        val mode = uiState.settings.notificationModeFor(app.packageName)
        val matchesTab =
          when (selectedFilterTab) {
            NotifFilterTab.ALL -> true
            NotifFilterTab.COMPACT_SIDE -> mode == AppNotificationMode.COMPACT_SIDE
            NotifFilterTab.FULL_SCREEN -> mode == AppNotificationMode.FULL_SCREEN
          }
        val matchesQuery =
          trimmed.isEmpty() ||
            app.label.contains(trimmed, ignoreCase = true) ||
            app.packageName.contains(trimmed, ignoreCase = true)
        matchesTab && matchesQuery
      }
    }

  LazyColumn(
    modifier =
      modifier
        .fillMaxSize()
        .statusBarsPadding()
        .testTag("home_notif_filter_list"),
    contentPadding =
      PaddingValues(
        start = 16.dp,
        end = 16.dp,
        top = 16.dp,
        bottom = tokens.bottomNavClearance,
      ),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    item(key = "home_header") {
      Text(
        text = strings.homeTitle,
        style = MaterialTheme.typography.headlineLarge,
        color = tokens.textPrimary,
        modifier = Modifier.padding(bottom = 12.dp).testTag("beranda_title"),
      )
    }

    item(key = "home_shortcuts_card") {
      BentoCard(
        headerLabel = strings.shortcutsSectionTitle,
        headerAction = {
          Text(
            text = "${orderedApps.size}/${UserSettings.MAX_GRID_SHORTCUTS}",
            style = DynaMonoTypography.LabelMono,
            color = tokens.textSecondary,
          )
        },
      ) {
        AppShortcutsPagerGrid(
          orderedApps = orderedApps,
          getAppIconBitmap = getAppIconBitmap,
          onTapAdd = { showAddShortcutPicker = true },
          onTapAppToRemove = { app -> shortcutPendingRemoval = app },
          onReorderShortcut = onReorderShortcut,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = "${strings.shortcutsHint} ${strings.shortcutsReorderHint}",
          style = MaterialTheme.typography.bodySmall,
          color = tokens.textSecondary,
        )
      }
      Spacer(modifier = Modifier.height(12.dp))
    }

    item(key = "home_notif_filter_header") {
      AppNotificationFilterHeaderCard(
        totalCount = uiState.installedApps.size,
        sideCount = sideCount,
        fullCount = fullCount,
        searchQuery = searchQuery,
        selectedTab = selectedFilterTab,
        onSearchQueryChange = { searchQuery = it },
        onSelectTab = { selectedFilterTab = it },
        onResetAllToSide = onResetAppNotificationModes,
      )
    }

    if (filteredApps.isEmpty()) {
      item(key = "home_notif_empty") {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(tokens.radiusMd),
          color = tokens.surfaceRaised,
          border = BorderStroke(1.dp, tokens.borderHairline),
        ) {
          Text(
            text = strings.shortcutsEmptyInstalled,
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp, horizontal = 12.dp),
          )
        }
      }
    } else {
      items(items = filteredApps, key = { it.packageName }) { app ->
        val currentMode = uiState.settings.notificationModeFor(app.packageName)
        CompactAppNotificationRow(
          app = app,
          currentMode = currentMode,
          getAppIconBitmap = getAppIconBitmap,
          onSelectMode = { mode -> onSetAppNotificationMode(app.packageName, mode) },
        )
      }
    }
  }

  if (showAddShortcutPicker) {
    val existingPackages = remember(orderedApps) { orderedApps.map { it.packageName }.toSet() }
    val candidates =
      remember(uiState.installedApps, existingPackages) {
        uiState.installedApps.filterNot { existingPackages.contains(it.packageName) }
      }
    ShortcutAppPickerDialog(
      apps = candidates,
      getAppIconBitmap = getAppIconBitmap,
      onSelectApp = { pkg ->
        onAddShortcut(pkg)
        showAddShortcutPicker = false
      },
      onDismiss = { showAddShortcutPicker = false },
    )
  }

  shortcutPendingRemoval?.let { app ->
    DynaConfirmationDialog(
      title = strings.shortcutsRemoveTitle,
      body = "${app.label}: ${strings.shortcutsRemoveConfirm}",
      confirmLabel = strings.removeAction,
      cancelLabel = strings.cancelAction,
      onConfirm = {
        onRemoveShortcut(app.packageName)
        shortcutPendingRemoval = null
      },
      onDismiss = { shortcutPendingRemoval = null },
    )
  }
}

@Composable
private fun AppShortcutsPagerGrid(
  orderedApps: List<ShortcutAppItem>,
  getAppIconBitmap: (String) -> Bitmap?,
  onTapAdd: () -> Unit,
  onTapAppToRemove: (ShortcutAppItem) -> Unit,
  onReorderShortcut: (Int, Int) -> Unit,
) {
  val tokens = LocalDynaTokens.current
  val strings = LocalDynaStrings.current
  val haptic = LocalHapticFeedback.current
  val density = LocalDensity.current

  val hasAddTile = orderedApps.size < UserSettings.MAX_GRID_SHORTCUTS
  val totalVisibleTiles = orderedApps.size + if (hasAddTile) 1 else 0
  val pageCount = if (totalVisibleTiles > 8) 2 else 1
  val pagerState = rememberPagerState(pageCount = { pageCount })

  var draggedGlobalIndex by remember { mutableStateOf<Int?>(null) }
  var dragOffsetX by remember { mutableFloatStateOf(0f) }
  var dragOffsetY by remember { mutableFloatStateOf(0f) }

  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    HorizontalPager(
      state = pagerState,
      modifier = Modifier.fillMaxWidth().testTag("beranda_shortcuts_pager"),
    ) { page ->
      val pageOffset = page * 8
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        for (row in 0 until 2) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            for (col in 0 until 4) {
              val globalIndex = pageOffset + row * 4 + col
              val app = orderedApps.getOrNull(globalIndex)
              when {
                app != null -> {
                  val isDragged = draggedGlobalIndex == globalIndex
                  val iconBitmap = remember(app.packageName) { getAppIconBitmap(app.packageName) }
                  Surface(
                    modifier =
                      Modifier.weight(1f)
                        .heightIn(min = 76.dp)
                        .graphicsLayer {
                          if (isDragged) {
                            translationX = dragOffsetX
                            translationY = dragOffsetY
                            scaleX = 1.06f
                            scaleY = 1.06f
                          }
                        }
                        .clip(RoundedCornerShape(tokens.radiusMd))
                        .pointerInput(globalIndex, orderedApps.size) {
                          val cellW = with(density) { 80.dp.toPx() }
                          val cellH = with(density) { 84.dp.toPx() }
                          detectDragGesturesAfterLongPress(
                            onDragStart = {
                              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                              draggedGlobalIndex = globalIndex
                              dragOffsetX = 0f
                              dragOffsetY = 0f
                            },
                            onDrag = { change, dragAmount ->
                              change.consume()
                              dragOffsetX += dragAmount.x
                              dragOffsetY += dragAmount.y
                            },
                            onDragCancel = {
                              draggedGlobalIndex = null
                              dragOffsetX = 0f
                              dragOffsetY = 0f
                            },
                            onDragEnd = {
                              val colDelta = (dragOffsetX / cellW).roundToInt()
                              val rowDelta = (dragOffsetY / cellH).roundToInt()
                              val targetIdx =
                                (globalIndex + rowDelta * 4 + colDelta).coerceIn(
                                  0,
                                  (orderedApps.size - 1).coerceAtLeast(0),
                                )
                              if (targetIdx != globalIndex) {
                                onReorderShortcut(globalIndex, targetIdx)
                              }
                              draggedGlobalIndex = null
                              dragOffsetX = 0f
                              dragOffsetY = 0f
                            },
                          )
                        }
                        .clickable { onTapAppToRemove(app) }
                        .testTag("beranda_shortcut_tile_$globalIndex"),
                    shape = RoundedCornerShape(tokens.radiusMd),
                    color = tokens.surfaceRaised,
                    border =
                      BorderStroke(
                        1.dp,
                        if (isDragged) tokens.accentPrimary else tokens.borderHairline,
                      ),
                  ) {
                    Column(
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.Center,
                    ) {
                      if (iconBitmap != null) {
                        Image(
                          bitmap = iconBitmap.asImageBitmap(),
                          contentDescription = app.label,
                          contentScale = ContentScale.Crop,
                          modifier = Modifier.size(34.dp).clip(RoundedCornerShape(9.dp)),
                        )
                      } else {
                        Box(
                          modifier =
                            Modifier.size(34.dp)
                              .clip(RoundedCornerShape(9.dp))
                              .background(tokens.surfaceInset),
                          contentAlignment = Alignment.Center,
                        ) {
                          Icon(
                            imageVector = Icons.Filled.Apps,
                            contentDescription = app.label,
                            tint = tokens.textPrimary,
                            modifier = Modifier.size(18.dp),
                          )
                        }
                      }
                      Spacer(modifier = Modifier.height(6.dp))
                      Text(
                        text = app.label,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                      )
                    }
                  }
                }
                hasAddTile && globalIndex == orderedApps.size -> {
                  Surface(
                    modifier =
                      Modifier.weight(1f)
                        .heightIn(min = 76.dp)
                        .clip(RoundedCornerShape(tokens.radiusMd))
                        .clickable(onClick = onTapAdd)
                        .testTag("beranda_shortcut_add_button"),
                    shape = RoundedCornerShape(tokens.radiusMd),
                    color = tokens.surfaceInset,
                    border = BorderStroke(1.dp, tokens.borderStrong),
                  ) {
                    Column(
                      modifier = Modifier.padding(6.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.Center,
                    ) {
                      Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = strings.shortcutsAddLabel,
                        tint = tokens.textPrimary,
                        modifier = Modifier.size(22.dp),
                      )
                      Spacer(modifier = Modifier.height(4.dp))
                      Text(
                        text = strings.shortcutsAddLabel,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = tokens.textSecondary,
                        maxLines = 1,
                      )
                    }
                  }
                }
                else -> {
                  Spacer(modifier = Modifier.weight(1f).height(76.dp))
                }
              }
            }
          }
        }
      }
    }

    if (pageCount > 1) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        repeat(pageCount) { idx ->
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
private fun ShortcutAppPickerDialog(
  apps: List<ShortcutAppItem>,
  getAppIconBitmap: (String) -> Bitmap?,
  onSelectApp: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val tokens = LocalDynaTokens.current
  val strings = LocalDynaStrings.current
  var query by remember { mutableStateOf("") }
  val filtered =
    remember(apps, query) {
      val trimmed = query.trim()
      if (trimmed.isEmpty()) apps
      else apps.filter { it.label.contains(trimmed, ignoreCase = true) }
    }

  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(tokens.radiusLg),
    containerColor = tokens.surfaceCard,
    titleContentColor = tokens.textPrimary,
    title = { Text(text = strings.shortcutsPickerTitle, style = MaterialTheme.typography.titleLarge) },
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
                text = strings.shortcutsSearchHint,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textMuted,
              )
            }
            BasicTextField(
              value = query,
              onValueChange = { query = it },
              singleLine = true,
              textStyle = MaterialTheme.typography.bodyMedium.copy(color = tokens.textPrimary),
              cursorBrush = SolidColor(tokens.accentPrimary),
              modifier = Modifier.fillMaxWidth().testTag("shortcut_picker_search"),
            )
          }
        }

        if (filtered.isEmpty()) {
          Text(
            text = strings.shortcutsEmptyInstalled,
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textSecondary,
            modifier = Modifier.padding(vertical = 12.dp),
          )
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxWidth().height(260.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            items(filtered, key = { it.packageName }) { app ->
              val bmp = remember(app.packageName) { getAppIconBitmap(app.packageName) }
              Surface(
                modifier =
                  Modifier.fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(tokens.radiusMd))
                    .clickable { onSelectApp(app.packageName) }
                    .testTag("shortcut_pick_${app.packageName}"),
                shape = RoundedCornerShape(tokens.radiusMd),
                color = tokens.surfaceRaised,
                border = BorderStroke(1.dp, tokens.borderHairline),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  if (bmp != null) {
                    Image(
                      bitmap = bmp.asImageBitmap(),
                      contentDescription = app.label,
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.size(28.dp).clip(RoundedCornerShape(7.dp)),
                    )
                  } else {
                    Icon(
                      imageVector = Icons.Filled.Apps,
                      contentDescription = app.label,
                      tint = tokens.textSecondary,
                      modifier = Modifier.size(22.dp),
                    )
                  }
                  Spacer(modifier = Modifier.width(12.dp))
                  Text(
                    text = app.label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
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

@Composable
private fun AppNotificationFilterHeaderCard(
  totalCount: Int,
  sideCount: Int,
  fullCount: Int,
  searchQuery: String,
  selectedTab: NotifFilterTab,
  onSearchQueryChange: (String) -> Unit,
  onSelectTab: (NotifFilterTab) -> Unit,
  onResetAllToSide: () -> Unit,
) {
  val tokens = LocalDynaTokens.current
  val strings = LocalDynaStrings.current

  BentoCard(
    headerLabel = strings.homeNotifFilterTitle,
    headerAction = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (fullCount > 0) {
          Box(
            modifier =
              Modifier.heightIn(min = 48.dp)
                .clip(RoundedCornerShape(tokens.radiusSm))
                .clickable(role = Role.Button, onClick = onResetAllToSide)
                .testTag("notif_filter_reset_all"),
            contentAlignment = Alignment.Center,
          ) {
            Surface(
              shape = RoundedCornerShape(tokens.radiusSm),
              color = tokens.surfaceRaised,
              border = BorderStroke(1.dp, tokens.borderStrong),
            ) {
              Text(
                text = strings.notifResetAllSide,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = tokens.textPrimary,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }
        }
        Text(
          text = "$totalCount",
          style = DynaMonoTypography.LabelMono,
          color = tokens.textSecondary,
        )
      }
    },
  ) {
    Text(
      text = strings.homeNotifFilterDesc,
      style = MaterialTheme.typography.bodySmall,
      color = tokens.textSecondary,
    )
    Spacer(modifier = Modifier.height(10.dp))

    // Compact search field with 1-tap clear
    Surface(
      modifier = Modifier.fillMaxWidth().height(42.dp),
      shape = RoundedCornerShape(tokens.radiusMd),
      color = tokens.surfaceInset,
      border = BorderStroke(1.dp, tokens.borderHairline),
    ) {
      Row(
        modifier = Modifier.padding(start = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Filled.Search,
          contentDescription = null,
          tint = tokens.textSecondary,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
          if (searchQuery.isEmpty()) {
            Text(
              text = strings.shortcutsSearchHint,
              style = MaterialTheme.typography.bodySmall,
              color = tokens.textMuted,
            )
          }
          BasicTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodySmall.copy(color = tokens.textPrimary),
            cursorBrush = SolidColor(tokens.accentPrimary),
            modifier = Modifier.fillMaxWidth().testTag("home_notif_filter_search"),
          )
        }
        if (searchQuery.isNotEmpty()) {
          Box(
            modifier =
              Modifier.size(48.dp)
                .clip(CircleShape)
                .clickable { onSearchQueryChange("") }
                .testTag("home_notif_filter_clear"),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = strings.notifSearchClearCd,
              tint = tokens.textSecondary,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(8.dp))

    // Compact filter tabs for fast triage on devices with many apps
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      val tabs =
        listOf(
          Triple(NotifFilterTab.ALL, "${strings.notifFilterAll} ($totalCount)", "notif_filter_tab_ALL"),
          Triple(
            NotifFilterTab.COMPACT_SIDE,
            "${strings.modeCompactSide} ($sideCount)",
            "notif_filter_tab_COMPACT_SIDE",
          ),
          Triple(
            NotifFilterTab.FULL_SCREEN,
            "${strings.modeFullScreen} ($fullCount)",
            "notif_filter_tab_FULL_SCREEN",
          ),
        )
      tabs.forEach { (tab, label, tag) ->
        val selected = selectedTab == tab
        Box(
          modifier =
            Modifier.weight(1f)
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(tokens.radiusSm))
              .semantics { this.selected = selected }
              .clickable(role = Role.Tab) { onSelectTab(tab) }
              .testTag(tag),
          contentAlignment = Alignment.Center,
        ) {
          Surface(
            modifier = Modifier.fillMaxWidth().height(32.dp),
            shape = RoundedCornerShape(tokens.radiusSm),
            color = if (selected) tokens.accentPrimary else tokens.surfaceInset,
            border =
              BorderStroke(
                1.dp,
                if (selected) tokens.accentPrimary else tokens.borderHairline,
              ),
          ) {
            Box(
              modifier = Modifier.padding(horizontal = 6.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = label,
                style =
                  MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                  ),
                color = if (selected) tokens.onAccentPrimary else tokens.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CompactAppNotificationRow(
  app: ShortcutAppItem,
  currentMode: AppNotificationMode,
  getAppIconBitmap: (String) -> Bitmap?,
  onSelectMode: (AppNotificationMode) -> Unit,
) {
  val tokens = LocalDynaTokens.current
  val strings = LocalDynaStrings.current
  val isFull = currentMode == AppNotificationMode.FULL_SCREEN
  val bmp = remember(app.packageName) { getAppIconBitmap(app.packageName) }

  Surface(
    modifier = Modifier.fillMaxWidth().testTag("notif_filter_item_${app.packageName}"),
    shape = RoundedCornerShape(tokens.radiusMd),
    color = if (isFull) tokens.surfaceCard else tokens.surfaceRaised,
    border =
      BorderStroke(
        1.dp,
        if (isFull) tokens.accentPrimary.copy(alpha = 0.45f) else tokens.borderHairline,
      ),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (bmp != null) {
        Image(
          bitmap = bmp.asImageBitmap(),
          contentDescription = app.label,
          contentScale = ContentScale.Crop,
          modifier = Modifier.size(26.dp).clip(RoundedCornerShape(7.dp)),
        )
      } else {
        Box(
          modifier =
            Modifier.size(26.dp)
              .clip(RoundedCornerShape(7.dp))
              .background(tokens.surfaceInset),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.Apps,
            contentDescription = app.label,
            tint = tokens.textSecondary,
            modifier = Modifier.size(16.dp),
          )
        }
      }

      Text(
        text = app.label,
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
        color = tokens.textPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )

      // Compact 2-choice segmented pill (48dp accessible hit boxes around 30dp visual pills)
      Row(
        modifier =
          Modifier.clip(RoundedCornerShape(tokens.radiusSm))
            .background(tokens.surfaceInset)
            .border(1.dp, tokens.borderHairline, RoundedCornerShape(tokens.radiusSm))
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        CompactModeTogglePill(
          label = strings.modeCompactSide,
          selected = !isFull,
          highlightAccent = false,
          onClick = { onSelectMode(AppNotificationMode.COMPACT_SIDE) },
          tag = "notif_mode_${app.packageName}_${AppNotificationMode.COMPACT_SIDE.name}",
        )
        CompactModeTogglePill(
          label = strings.modeFullScreen,
          selected = isFull,
          highlightAccent = true,
          onClick = { onSelectMode(AppNotificationMode.FULL_SCREEN) },
          tag = "notif_mode_${app.packageName}_${AppNotificationMode.FULL_SCREEN.name}",
        )
      }
    }
  }
}

@Composable
private fun CompactModeTogglePill(
  label: String,
  selected: Boolean,
  highlightAccent: Boolean,
  onClick: () -> Unit,
  tag: String,
) {
  val tokens = LocalDynaTokens.current
  val pillColor =
    when {
      selected && highlightAccent -> tokens.accentPrimary
      selected -> tokens.surfaceRaised
      else -> Color.Transparent
    }
  val textColor =
    when {
      selected && highlightAccent -> tokens.onAccentPrimary
      selected -> tokens.textPrimary
      else -> tokens.textMuted
    }
  val borderColor =
    when {
      selected && highlightAccent -> tokens.accentPrimary
      selected -> tokens.borderStrong
      else -> Color.Transparent
    }

  Box(
    modifier =
      Modifier.widthIn(min = 58.dp)
        .heightIn(min = 48.dp)
        .clip(RoundedCornerShape(tokens.radiusSm))
        .semantics { this.selected = selected }
        .clickable(role = Role.RadioButton, onClick = onClick)
        .testTag(tag),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      modifier = Modifier.height(30.dp),
      shape = RoundedCornerShape(tokens.radiusSm),
      color = pillColor,
      border = if (borderColor == Color.Transparent) null else BorderStroke(1.dp, borderColor),
    ) {
      Box(
        modifier = Modifier.padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = label,
          style =
            MaterialTheme.typography.bodySmall.copy(
              fontSize = 11.sp,
              fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
          color = textColor,
          maxLines = 1,
        )
      }
    }
  }
}

