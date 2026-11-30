package com.example

import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import com.example.data.activities.LiveActivityRepository
import com.example.domain.model.ActivityState
import com.example.domain.model.ActivityType
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppNotificationMode
import com.example.domain.model.BatterySnapshot
import com.example.domain.model.CallSnapshot
import com.example.domain.model.DashboardThemeMode
import com.example.domain.model.ExpressionState
import com.example.domain.model.IdleDisplayMode
import com.example.domain.model.IdleSideInfoType
import com.example.domain.model.IslandAppearance
import com.example.domain.model.IslandThemeColors
import com.example.domain.model.IslandThemePreset
import com.example.domain.model.MediaSnapshot
import com.example.domain.model.PermissionSnapshot
import com.example.domain.model.QuickMenuCategory
import com.example.domain.model.QuickMenuItem
import com.example.domain.model.ReplyCapability
import com.example.domain.model.ShortcutAppItem
import android.os.BatteryManager
import com.example.domain.model.BatteryPluggedMode
import com.example.domain.model.UserSettings
import com.example.domain.model.withPowerSaverApplied
import com.example.platform.battery.BatteryMonitor
import com.example.platform.notifications.NotificationReplyManager
import com.example.ui.components.DynaIslandPill
import com.example.ui.navigation.DynaApp
import com.example.ui.navigation.DynaRoute
import com.example.ui.screens.BerandaScreen
import com.example.ui.screens.GayaScreen
import com.example.ui.screens.PengaturanScreen
import com.example.ui.screens.PermissionGateScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.DynaPalette
import com.example.ui.theme.DynaTheme
import com.example.ui.viewmodel.DynaUiState
import java.time.LocalDate
import java.util.TimeZone
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun `app name matches Dyna`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Dyna", appName)
  }

  @Test
  fun `manifest declares overlay notification calendar audio and boot permissions`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val info =
      context.packageManager.getPackageInfo(
        context.packageName,
        PackageManager.GET_PERMISSIONS or PackageManager.GET_SERVICES or PackageManager.GET_RECEIVERS,
      )
    val permissions = info.requestedPermissions?.toList().orEmpty()
    assertTrue(permissions.contains(android.Manifest.permission.SYSTEM_ALERT_WINDOW))
    assertTrue(permissions.contains(android.Manifest.permission.FOREGROUND_SERVICE_SPECIAL_USE))
    assertTrue(permissions.contains(android.Manifest.permission.READ_CALENDAR))
    assertTrue(permissions.contains(android.Manifest.permission.RECEIVE_BOOT_COMPLETED))
    assertTrue(permissions.contains(android.Manifest.permission.MODIFY_AUDIO_SETTINGS))

    val serviceNames = info.services?.map { it.name }.orEmpty()
    assertTrue(serviceNames.any { it.endsWith("DynaOverlayService") })
    assertTrue(serviceNames.any { it.endsWith("DynaNotificationListenerService") })
  }

  @Test
  fun `monochrome defaults enforce dark charcoal Indonesian and zero pure black or white`() {
    val defaults = UserSettings()
    assertEquals(DashboardThemeMode.DARK, defaults.dashboardThemeMode)
    assertEquals(AppLanguage.ID, defaults.language)
    assertTrue(IslandThemeColors.Midnight.hasReadableContrast)

    val allColors =
      listOf(
        DynaPalette.LightCanvasBg,
        DynaPalette.LightSurfaceCard,
        DynaPalette.LightTextPrimary,
        DynaPalette.DarkCanvasBg,
        DynaPalette.DarkSurfaceCard,
        DynaPalette.DarkTextPrimary,
        DynaPalette.IslandBg,
        DynaPalette.IslandSurface,
        DynaPalette.IslandTextPrimary,
      )
    allColors.forEach { color ->
      assertNotEquals(0xFF000000L, color.value.toLong() and 0xFFFFFFFFL)
      assertNotEquals(0xFFFFFFFFL, color.value.toLong() and 0xFFFFFFFFL)
    }
  }

  @Test
  fun `island theme presets and custom colors resolve accurately`() {
    val custom =
      IslandThemeColors(
        backgroundArgb = 0xFF102030L,
        foregroundArgb = 0xFFF4F4F5L,
        accentArgb = 0xFF2ECC8BL,
        iconArgb = 0xFFA1A1AAL,
      )
    val auroraApp = IslandAppearance(themePreset = IslandThemePreset.AURORA, customColors = custom)
    assertEquals(IslandThemeColors.Aurora, auroraApp.resolvedColors())

    val customApp = IslandAppearance(themePreset = IslandThemePreset.CUSTOM, customColors = custom)
    assertEquals(custom, customApp.resolvedColors())
  }

  @Test
  fun `live activity repository handles priority 6 notification interrupt and resume over call and media`() =
    runTest {
      val repo = LiveActivityRepository()
      assertEquals(ActivityType.IDLE, repo.currentActivity.first().type)

      repo.onMediaUpdated(
        MediaSnapshot(
          packageName = "com.spotify.music",
          appName = "Spotify",
          title = "Lagu Santai",
          artist = "Artis",
          isPlaying = true,
          hasFavoriteAction = true,
        )
      )
      assertEquals(ActivityType.MEDIA, repo.currentActivity.first().type)

      repo.onCallPosted(
        CallSnapshot(
          key = "call-1",
          appName = "WhatsApp",
          callerName = "Andi",
          statusLabel = "Panggilan berlangsung",
          hasAnswerAction = false,
          hasDeclineAction = true,
        )
      )
      assertEquals(ActivityType.CALL, repo.currentActivity.first().type)
      assertFalse(repo.currentActivity.first().isCallMuted)

      repo.toggleCallMute()
      assertTrue(repo.currentActivity.first().isCallMuted)
      repo.toggleCallVideo()
      assertTrue(repo.currentActivity.first().isCallVideoActive)

      val replyCap = ReplyCapability("Balas", "Balas Budi", listOf("Sebentar"))
      repo.onNotificationPosted(
        key = "notif-interrupt",
        appName = "WhatsApp",
        title = "Budi",
        text = "Jadi meeting?",
        autoExpand = true,
        replyCapability = replyCap,
        hasMarkReadAction = true,
        sourcePackageName = "com.whatsapp",
      )
      assertEquals(ActivityType.NOTIFICATION, repo.currentActivity.first().type)
      assertTrue(repo.currentActivity.first().hasMarkReadAction)
      assertEquals(ActivityType.CALL, repo.currentActivity.first().secondaryBadge?.type)

      repo.dismissActiveNotification()
      assertEquals(ActivityType.CALL, repo.currentActivity.first().type)

      repo.dismissCall()
      assertEquals(ActivityType.MEDIA, repo.currentActivity.first().type)

      repo.onMediaUpdated(null)
      assertEquals(ActivityType.IDLE, repo.currentActivity.first().type)
      assertFalse(repo.isOverlayExpanded.first())
    }

  @Test
  fun `live activity repository split music and call tests dismissMedia and interactionTick behave properly`() =
    runTest {
      val repo = LiveActivityRepository()
      val initialTick = repo.interactionTick.first()

      repo.triggerTestNotification(autoCollapseSeconds = 5)
      assertEquals(ActivityType.NOTIFICATION, repo.currentActivity.first().type)
      assertTrue(repo.isOverlayExpanded.first())
      repo.dismissActiveNotification()
      assertEquals(ActivityType.IDLE, repo.currentActivity.first().type)

      repo.triggerTestChatNotification(autoCollapseSeconds = 5)
      assertEquals(ActivityType.NOTIFICATION, repo.currentActivity.first().type)
      assertNotNull(repo.currentActivity.first().replyCapability)
      repo.dismissActiveNotification()

      repo.triggerTestMusic()
      assertEquals(ActivityType.MEDIA, repo.currentActivity.first().type)
      assertTrue(repo.isOverlayExpanded.first())
      repo.toggleSimulatedMediaFavorite()
      assertTrue(repo.currentActivity.first().mediaIsFavorited)
      repo.toggleSimulatedMediaPlayPause()
      assertFalse(repo.currentActivity.first().mediaIsPlaying)

      repo.dismissMedia()
      assertEquals(ActivityType.IDLE, repo.currentActivity.first().type)

      // Calling notifyInteraction advances interactionTick and clears dimmed state
      repo.notifyInteraction()
      assertTrue(repo.interactionTick.first() > initialTick)

      repo.triggerTestCall()
      assertEquals(ActivityType.CALL, repo.currentActivity.first().type)
      assertTrue(repo.isOverlayExpanded.first())
      repo.dismissCall()
      assertEquals(ActivityType.IDLE, repo.currentActivity.first().type)

      // Dismissing real media suppresses duplicate re-appearance until track changes
      val spotifyTrack =
        MediaSnapshot(
          packageName = "com.spotify.music",
          appName = "Spotify",
          title = "Track A",
          artist = "Artist A",
          isPlaying = true,
        )
      repo.onMediaUpdated(spotifyTrack)
      assertEquals(ActivityType.MEDIA, repo.currentActivity.first().type)
      repo.dismissMedia()
      assertEquals(ActivityType.IDLE, repo.currentActivity.first().type)
      repo.onMediaUpdated(spotifyTrack)
      assertEquals(ActivityType.IDLE, repo.currentActivity.first().type)
      repo.onMediaUpdated(spotifyTrack.copy(title = "Track B"))
      assertEquals(ActivityType.MEDIA, repo.currentActivity.first().type)
    }

  @Test
  fun `notification reply manager extracts remote input mute video call actions and suppresses echo`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    var fakeNowMs = 1_000L
    val manager = NotificationReplyManager(clockMs = { fakeNowMs })

    val remoteInput =
      RemoteInput.Builder("key_text_reply")
        .setLabel("Balas Budi")
        .setChoices(arrayOf("Oke", "Nanti"))
        .build()
    val pendingIntent =
      PendingIntent.getBroadcast(
        context,
        10,
        Intent("com.example.TEST_REPLY_ACTION"),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
      )
    val replyAction =
      Notification.Action.Builder(0, "Balas", pendingIntent).addRemoteInput(remoteInput).build()
    val notification =
      Notification.Builder(context, "test_channel")
        .setSmallIcon(android.R.drawable.ic_dialog_email)
        .setContentTitle("Budi")
        .setContentText("Lagi di mana?")
        .addAction(replyAction)
        .build()

    val capability = manager.extractAndRegister("chat-1", notification)
    assertNotNull(capability)
    assertEquals("Balas", capability?.actionLabel)
    assertEquals("Balas Budi", capability?.placeholder)
    assertEquals(listOf("Oke", "Nanti"), capability?.quickChoices)

    val sent =
      manager.sendReply(
        context = context,
        key = "chat-1",
        replyText = "Lagi di rumah",
        titleSnapshot = "Budi",
        textSnapshot = "Lagi di mana?",
      )
    assertTrue(sent)

    fakeNowMs += 500L
    val echoNotification =
      Notification.Builder(context, "test_channel")
        .setSmallIcon(android.R.drawable.ic_dialog_email)
        .setContentTitle("Budi")
        .setContentText("Lagi di mana?")
        .setRemoteInputHistory(arrayOf("Lagi di rumah"))
        .build()
    assertTrue(
      manager.shouldIgnoreAsReplyEcho(
        key = "chat-1",
        notification = echoNotification,
        title = "Budi",
        text = "Lagi di mana?",
      )
    )

    // Verify call mute and video action extraction
    val mutePi =
      PendingIntent.getBroadcast(
        context,
        21,
        Intent("com.example.TEST_MUTE"),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    val videoPi =
      PendingIntent.getBroadcast(
        context,
        22,
        Intent("com.example.TEST_VIDEO"),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    val declinePi =
      PendingIntent.getBroadcast(
        context,
        23,
        Intent("com.example.TEST_DECLINE"),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    val callNotification =
      Notification.Builder(context, "call_channel")
        .setSmallIcon(android.R.drawable.ic_menu_call)
        .setContentTitle("Andi")
        .addAction(Notification.Action.Builder(0, "Mute", mutePi).build())
        .addAction(Notification.Action.Builder(0, "Video", videoPi).build())
        .addAction(Notification.Action.Builder(0, "Hang up", declinePi).build())
        .build()

    val (_, hasDecline) = manager.registerCallActions("call-test", callNotification)
    assertTrue(hasDecline)
    assertTrue(manager.triggerCallVideoOrOpenApp(context, "call-test"))
    manager.toggleCallMuteAction(context, "call-test", desiredMuted = true)
    assertTrue(manager.triggerCallDecline(context, "call-test"))
  }

  @Test
  fun `dyna island pill displays reply button mark read and quick reply`() {
    val chatActivity =
      ActivityState(
        id = "chat-key-1",
        type = ActivityType.NOTIFICATION,
        title = "Budi",
        subtitle = "Jadi ketemu jam 5?",
        sourceAppName = "WhatsApp",
        hasMarkReadAction = true,
        replyCapability =
          ReplyCapability(
            actionLabel = "Balas",
            placeholder = "Ketik balasan...",
            quickChoices = listOf("Jadi!"),
          ),
      )

    var startedReply = false
    var sentMessage: String? = null
    var markedRead = false

    composeTestRule.setContent {
      DynaTheme {
        DynaIslandPill(
          activity = chatActivity,
          appearance = IslandAppearance(animationEnabled = false),
          isExpanded = true,
          showNotificationPreview = true,
          isReplying = false,
          onClick = {},
          onStartReply = { startedReply = true },
          onMarkNotificationRead = { markedRead = true },
          onSendReply = { sentMessage = it },
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("pill_notif_mark_read").assertIsDisplayed().performClick()
    assertTrue(markedRead)

    composeTestRule.onNodeWithTag("pill_reply_button").assertIsDisplayed().performClick()
    assertTrue(startedReply)

    composeTestRule.onNodeWithTag("pill_quick_reply_0").assertIsDisplayed().performClick()
    assertEquals("Jadi!", sentMessage)
  }

  @Test
  fun `dyna island pill composer sends custom text reply`() {
    val chatActivity =
      ActivityState(
        id = "chat-key-2",
        type = ActivityType.NOTIFICATION,
        title = "Budi",
        subtitle = "Sudah sampai?",
        sourceAppName = "Telegram",
        replyCapability = ReplyCapability(actionLabel = "Balas", placeholder = "Ketik balasan..."),
      )

    var sentMessage: String? = null

    composeTestRule.setContent {
      DynaTheme {
        DynaIslandPill(
          activity = chatActivity,
          appearance = IslandAppearance(animationEnabled = false),
          isExpanded = true,
          showNotificationPreview = true,
          isReplying = true,
          onClick = {},
          onSendReply = { sentMessage = it },
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("pill_reply_input").performTextInput("Sebentar lagi")
    composeTestRule.onNodeWithTag("pill_reply_send_button").performClick()
    assertEquals("Sebentar lagi", sentMessage)
  }

  @Test
  fun `dyna island pill renders explicit close buttons on expanded music and call cards`() {
    var mediaDismissed = false
    var callDismissed = false

    val mediaActivity =
      ActivityState(
        id = "media-1",
        type = ActivityType.MEDIA,
        title = "Lagu Favorit",
        subtitle = "Artis",
        sourceAppName = "Spotify",
        mediaArtist = "Artis",
        mediaIsPlaying = true,
      )
    val callActivity =
      ActivityState(
        id = "call-2",
        type = ActivityType.CALL,
        title = "Siti",
        subtitle = "01:12",
        sourceAppName = "WhatsApp",
      )
    var activeActivity by mutableStateOf(mediaActivity)

    composeTestRule.setContent {
      DynaTheme {
        DynaIslandPill(
          activity = activeActivity,
          appearance = IslandAppearance(animationEnabled = false),
          isExpanded = true,
          showNotificationPreview = true,
          onClick = {},
          onDismissMedia = { mediaDismissed = true },
          onDismissCall = { callDismissed = true },
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("pill_media_close").assertIsDisplayed().performClick()
    assertTrue(mediaDismissed)

    composeTestRule.runOnUiThread { activeActivity = callActivity }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("pill_call_close").assertIsDisplayed().performClick()
    assertTrue(callDismissed)
  }

  @Test
  fun `dyna island pill supports idle side info battery clock and punch hole mode`() {
    composeTestRule.setContent {
      DynaTheme {
        DynaIslandPill(
          activity = ActivityState.Idle,
          appearance =
            IslandAppearance(
              idleDisplayMode = IdleDisplayMode.PILL_LEFT_FACE_INFO,
              idleSideInfoType = IdleSideInfoType.BATTERY,
              punchHoleModeEnabled = true,
              punchHoleWidthDp = 28f,
              animationEnabled = false,
            ),
          batteryState = BatterySnapshot(levelPercent = 87, isCharging = false),
          isExpanded = false,
          showNotificationPreview = true,
          onClick = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("dyna_island_pill").assertIsDisplayed()
    composeTestRule.onNodeWithText("87%", useUnmergedTree = true).assertIsDisplayed()
  }

  @Test
  fun `below island quick menu renders 1 row pager with 5 items per slide`() {
    composeTestRule.setContent {
      DynaTheme {
        DynaIslandPill(
          activity = ActivityState.Idle,
          appearance = IslandAppearance(animationEnabled = false),
          isExpanded = true,
          showNotificationPreview = true,
          quickMenuCategory = QuickMenuCategory.MENU,
          quickMenuItems = QuickMenuItem.entries.toList(),
          onClick = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("quick_menu_dock").assertIsDisplayed()
    composeTestRule.onNodeWithTag("quick_menu_pager").assertIsDisplayed()
    composeTestRule.onNodeWithTag("quick_menu_item_calendar").assertIsDisplayed()
  }

  @Test
  fun `idle quick category menu calendar supports week steppers and month year switchers`() {
    var openedDate: LocalDate? = null
    val today = LocalDate.now()

    composeTestRule.setContent {
      DynaTheme {
        DynaIslandPill(
          activity = ActivityState.Idle,
          appearance =
            IslandAppearance(
              idleDisplayMode = IdleDisplayMode.PILL_LEFT_FACE_INFO,
              selectedExpression = ExpressionState.HEART_EYES,
              animationEnabled = false,
            ),
          isExpanded = true,
          showNotificationPreview = true,
          quickMenuCategory = QuickMenuCategory.CALENDAR,
          onClick = {},
          onOpenCalendarDate = { openedDate = it },
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("calendar_prev_week").assertIsDisplayed().performClick()
    composeTestRule.onNodeWithTag("calendar_next_week").assertIsDisplayed().performClick()
    composeTestRule.mainClock.advanceTimeBy(400L)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("calendar_prev_month").assertIsDisplayed().performClick()
    composeTestRule.onNodeWithTag("calendar_next_year").assertIsDisplayed().performClick()
    composeTestRule.onNodeWithTag("calendar_day_${today.dayOfMonth}").assertIsDisplayed().performClick()
    assertNotNull(openedDate)
  }

  @Test
  fun `shortcuts panel in pill shows manage CTA when empty`() {
    var manageClicked = false

    composeTestRule.setContent {
      DynaTheme {
        DynaIslandPill(
          activity = ActivityState.Idle,
          appearance = IslandAppearance(animationEnabled = false),
          isExpanded = true,
          showNotificationPreview = true,
          quickMenuCategory = QuickMenuCategory.SHORTCUTS,
          shortcutSlots = emptyList(),
          onClick = {},
          onOpenShortcutsSettings = { manageClicked = true },
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("pill_open_shortcuts_settings").assertIsDisplayed().performClick()
    assertTrue(manageClicked)
  }

  @Test
  fun `shortcuts panel in pill renders 2 page grid when populated`() {
    val sampleApps =
      (1..10).map { idx ->
        ShortcutAppItem(packageName = "com.app.test$idx", label = "App $idx")
      }

    composeTestRule.setContent {
      DynaTheme {
        DynaIslandPill(
          activity = ActivityState.Idle,
          appearance = IslandAppearance(animationEnabled = false),
          isExpanded = true,
          showNotificationPreview = true,
          quickMenuCategory = QuickMenuCategory.SHORTCUTS,
          shortcutSlots = sampleApps,
          onClick = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("pill_shortcuts_pager", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("pill_shortcut_item_com.app.test1").assertIsDisplayed()
  }

  @Test
  fun `splash screen auto skips to beranda when required permissions granted`() {
    var autoSkipResult: Boolean? = null

    composeTestRule.setContent {
      DynaTheme {
        SplashScreen(
          permissions =
            PermissionSnapshot(hasOverlayPermission = true, hasNotificationAccess = true),
          onSplashCompleted = { autoSkipResult = it },
        )
      }
    }

    composeTestRule.mainClock.advanceTimeBy(900L)
    composeTestRule.waitForIdle()
    assertEquals(true, autoSkipResult)
  }

  @Test
  fun `permission gate screen requires both overlay and notification permissions`() {
    composeTestRule.setContent {
      DynaTheme {
        PermissionGateScreen(
          permissions =
            PermissionSnapshot(hasOverlayPermission = true, hasNotificationAccess = false),
          onOpenOverlaySettings = {},
          onOpenNotificationSettings = {},
          onContinue = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("permission_gate_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("gate_continue_button").performScrollTo().assertIsNotEnabled()
  }

  @Test
  fun `permission gate screen enables continue button once both permissions granted`() {
    var continued = false
    composeTestRule.setContent {
      DynaTheme {
        PermissionGateScreen(
          permissions =
            PermissionSnapshot(hasOverlayPermission = true, hasNotificationAccess = true),
          onOpenOverlaySettings = {},
          onOpenNotificationSettings = {},
          onContinue = { continued = true },
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule
      .onNodeWithTag("gate_continue_button")
      .performScrollTo()
      .assertIsEnabled()
      .performClick()
    assertTrue(continued)
  }

  @Test
  fun `beranda screen renders compact notification filters with side default and supports many apps`() {
    val manyApps =
      listOf(ShortcutAppItem(packageName = "com.whatsapp", label = "WhatsApp")) +
        (1..45).map { idx ->
          ShortcutAppItem(packageName = "com.example.app$idx", label = "App $idx")
        }
    var modes by mutableStateOf(mapOf<String, AppNotificationMode>())
    var resetCalled = false

    composeTestRule.setContent {
      DynaTheme {
        BerandaScreen(
          uiState =
            DynaUiState(
              settings =
                UserSettings(
                  pinnedShortcutPackages = listOf("com.whatsapp"),
                  appNotificationModes = modes,
                ),
              installedApps = manyApps,
            ),
          onAddShortcut = {},
          onRemoveShortcut = {},
          onReorderShortcut = { _, _ -> },
          onSetAppNotificationMode = { pkg, mode ->
            modes =
              modes.toMutableMap().apply {
                if (mode == AppNotificationMode.COMPACT_SIDE) remove(pkg) else put(pkg, mode)
              }
          },
          onResetAppNotificationModes = {
            resetCalled = true
            modes = emptyMap()
          },
          getAppIconBitmap = { null },
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("beranda_title").assertIsDisplayed()
    composeTestRule.onNodeWithTag("beranda_shortcut_tile_0").assertIsDisplayed()
    composeTestRule.onNodeWithTag("beranda_shortcut_add_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("history_lazy_list").assertDoesNotExist()
    composeTestRule.onNodeWithTag("history_empty_state").assertDoesNotExist()

    // Filter header & default COMPACT_SIDE selection
    composeTestRule.onNodeWithTag("home_notif_filter_list").assertIsDisplayed()
    composeTestRule
      .onNodeWithTag("home_notif_filter_list")
      .performScrollToNode(hasTestTag("notif_filter_item_com.whatsapp"))
    composeTestRule.onNodeWithTag("notif_mode_com.whatsapp_COMPACT_SIDE").assertIsSelected()

    // Switch WhatsApp to FULL_SCREEN and verify tab filtering + reset all
    composeTestRule.onNodeWithTag("notif_mode_com.whatsapp_FULL_SCREEN").performClick()
    composeTestRule.waitForIdle()
    assertEquals(AppNotificationMode.FULL_SCREEN, modes["com.whatsapp"])
    composeTestRule.onNodeWithTag("notif_mode_com.whatsapp_FULL_SCREEN").assertIsSelected()

    composeTestRule.onNodeWithTag("notif_filter_tab_FULL_SCREEN").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("notif_filter_item_com.whatsapp").assertIsDisplayed()
    composeTestRule.onNodeWithTag("notif_filter_item_com.example.app45").assertDoesNotExist()

    // Switch back to ALL and confirm apps past index 30 (app45) are reachable via LazyColumn
    composeTestRule.onNodeWithTag("notif_filter_tab_ALL").performClick()
    composeTestRule.waitForIdle()
    composeTestRule
      .onNodeWithTag("home_notif_filter_list")
      .performScrollToNode(hasTestTag("notif_filter_item_com.example.app45"))
    composeTestRule.onNodeWithTag("notif_filter_item_com.example.app45").assertIsDisplayed()

    // Scroll back to header and verify reset all to side
    composeTestRule
      .onNodeWithTag("home_notif_filter_list")
      .performScrollToNode(hasTestTag("notif_filter_reset_all"))
    composeTestRule.onNodeWithTag("notif_filter_reset_all").performClick()
    composeTestRule.waitForIdle()
    assertTrue(resetCalled)
    assertTrue(modes.isEmpty())
  }

  @Test
  fun `gaya screen triggers 4 split test buttons color slide and 4 pager slides`() {
    var testNotifCount = 0
    var testChatCount = 0
    var testMusicCount = 0
    var testCallCount = 0
    var selectedPreset: IslandThemePreset? = null
    var updatedColors: IslandThemeColors? = null

    composeTestRule.setContent {
      DynaTheme {
        GayaScreen(
          uiState = DynaUiState(),
          onUpdateAppearance = {},
          onSetThemePreset = { selectedPreset = it },
          onUpdateCustomColors = { updatedColors = it },
          onResetAppearance = {},
          onTestNotification = { testNotifCount++ },
          onTestChatNotification = { testChatCount++ },
          onTestMusic = { testMusicCount++ },
          onTestCall = { testCallCount++ },
          onToggleOverlayExpanded = {},
          onSelectQuickCategory = {},
          onHideIsland = {},
          onRestoreIsland = {},
          onStartTimer = {},
          onToggleTimerPause = {},
          onStopTimer = {},
          onStartStopwatch = {},
          onToggleStopwatchPause = {},
          onLapStopwatch = {},
          onStopStopwatch = {},
          onDismissNotification = {},
          onStartReply = {},
          onCancelReply = {},
          onSendSimulatedReply = {},
          onMediaPlayPause = {},
          onMediaFavorite = {},
          onDismissMedia = {},
          onCallToggleMute = {},
          onCallToggleVideo = {},
          onDismissCall = {},
          onLaunchShortcut = {},
          onOpenCalendarDate = {},
          onRefreshWeather = {},
          onSwapSecondaryActivity = {},
          getAppIconBitmap = { null },
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("gaya_preview_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("gaya_test_notif").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("gaya_test_chat").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("gaya_test_music").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("gaya_test_call").performScrollTo().performClick()
    assertEquals(1, testNotifCount)
    assertEquals(1, testChatCount)
    assertEquals(1, testMusicCount)
    assertEquals(1, testCallCount)

    // Slide 1: Color slide (Presets + Target Accent + Swatch)
    composeTestRule.onNodeWithTag("gaya_slide_tab_1").performScrollTo().performClick()
    composeTestRule.mainClock.advanceTimeBy(500L)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("gaya_controls_pager").performScrollTo()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("gaya_color_preset_AURORA").performClick()
    assertEquals(IslandThemePreset.AURORA, selectedPreset)
    composeTestRule.onNodeWithTag("gaya_color_target_accent").performClick()
    composeTestRule.onNodeWithTag("gaya_color_swatch_2").performClick()
    assertNotNull(updatedColors)

    // Slide 2: Notification
    composeTestRule.onNodeWithTag("gaya_slide_tab_2").performScrollTo().performClick()
    composeTestRule.mainClock.advanceTimeBy(500L)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("gaya_controls_pager").performScrollTo()
    composeTestRule.onNodeWithTag("gaya_slider_notif_width").assertIsDisplayed()

    // Slide 3: Menu
    composeTestRule.onNodeWithTag("gaya_slide_tab_3").performScrollTo().performClick()
    composeTestRule.mainClock.advanceTimeBy(500L)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("gaya_controls_pager").performScrollTo()
    composeTestRule.onNodeWithTag("gaya_reset_dimensions").assertIsDisplayed()
  }

  @Test
  fun `pengaturan screen switches language theme renders compact module grid and extension placeholder`() {
    var selectedLang: AppLanguage? = null
    var selectedTheme: DashboardThemeMode? = null

    composeTestRule.setContent {
      DynaTheme {
        PengaturanScreen(
          uiState = DynaUiState(),
          onRefreshPermissions = {},
          onSetLanguage = { selectedLang = it },
          onSetDashboardThemeMode = { selectedTheme = it },
          onSetOverlayEnabled = {},
          onSetBatterySaverMode = {},
          onSetCalendarEnabled = {},
          onSetWeatherEnabled = {},
          onSetShortcutsEnabled = {},
          onSetNotificationActivityEnabled = {},
          onSetShowNotificationPreview = {},
          onSetMediaActivityEnabled = {},
          onSetCallActivityEnabled = {},
          onSetBatteryActivityEnabled = {},
          onSetTimerActivityEnabled = {},
          onSetStopwatchEnabled = {},
          onSetPrayerAlarmEnabled = {},
          onSetHideTopDotEnabled = {},
          onSearchCities = {},
          onClearCitySearch = {},
          onSelectCity = { _, _, _ -> },
          onUseCurrentGpsLocation = {},
          onResetAllSettings = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_lang_en").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("settings_theme_light").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("settings_compact_modules_grid").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("settings_extension_row").performScrollTo().assertIsDisplayed()
    assertEquals(AppLanguage.EN, selectedLang)
    assertEquals(DashboardThemeMode.LIGHT, selectedTheme)
  }

  @Test
  fun `dyna app switches between 3 tabs returns to beranda and active tab click is safe`() {
    val app = ApplicationProvider.getApplicationContext<DynaApplication>()

    composeTestRule.setContent {
      DynaApp(appContainer = app.container, initialRoute = DynaRoute.BERANDA)
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("floating_bottom_nav_pill").assertIsDisplayed()
    composeTestRule.onNodeWithTag("beranda_title").assertIsDisplayed()
    composeTestRule.onNodeWithTag("nav_beranda").performClick() // safe no-op on selected tab

    composeTestRule.onNodeWithTag("nav_gaya").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("gaya_title").assertIsDisplayed()

    composeTestRule.onNodeWithTag("nav_pengaturan").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("pengaturan_title").assertIsDisplayed()

    // Verify Beranda remains clickable after visiting Gaya and Pengaturan
    composeTestRule.onNodeWithTag("nav_beranda").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("beranda_title").assertIsDisplayed()
  }

  @Test
  fun `hidden top dot restores dynamic island on tap`() {
    var restoreCount = 0

    composeTestRule.setContent {
      DynaTheme {
        DynaIslandPill(
          activity = ActivityState.Idle,
          appearance = IslandAppearance(animationEnabled = false),
          isExpanded = false,
          showNotificationPreview = true,
          isIslandHidden = true,
          onClick = {},
          onRestoreIsland = { restoreCount++ },
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("dyna_hidden_top_dot").assertIsDisplayed().performClick()
    composeTestRule.onNodeWithTag("dyna_hidden_top_dot").performClick()
    assertEquals(2, restoreCount)
  }

  @Test
  fun `prayer time calculator produces ordered daily entries for Jakarta`() {
    val schedule =
      com.example.domain.prayer.PrayerTimeCalculator.computeSchedule(
        cityName = "Jakarta",
        latitude = -6.2088,
        longitude = 106.8456,
        timeZone = TimeZone.getTimeZone("Asia/Jakarta"),
      )
    assertEquals("Jakarta", schedule.cityName)
    assertEquals(5, schedule.entries.size)
    val times = schedule.entries.map { it.hour * 60 + it.minute }
    for (i in 0 until times.lastIndex) {
      assertTrue("Expected ordered prayer times but got $times", times[i] < times[i + 1])
    }
  }

  @Test
  fun `soft dismiss keeps media and call restorable via badge and restore actions`() = runTest {
    var fakeClock = 10_000L
    val repo = LiveActivityRepository(clockMs = { fakeClock })

    val spotifyTrack =
      MediaSnapshot(
        packageName = "com.spotify.music",
        appName = "Spotify",
        title = "Sora",
        artist = "Kenshi",
        isPlaying = true,
        durationMs = 200_000L,
        positionMs = 30_000L,
        positionUpdatedElapsedMs = fakeClock,
      )
    repo.onMediaUpdated(spotifyTrack)
    repo.dismissMedia()

    val idleWithHiddenMedia = repo.currentActivity.first()
    assertEquals(ActivityType.IDLE, idleWithHiddenMedia.type)
    assertTrue(idleWithHiddenMedia.hasHiddenMedia)
    assertEquals(ActivityType.MEDIA, idleWithHiddenMedia.secondaryBadge?.type)

    // Restoring music opens expanded media view again
    repo.restoreMedia()
    assertEquals(ActivityType.MEDIA, repo.currentActivity.first().type)
    assertTrue(repo.isOverlayExpanded.first())
    assertFalse(repo.currentActivity.first().hasHiddenMedia)

    // Call soft-dismiss keeps ongoing notification updates minimized until restored or removed
    val waCall =
      CallSnapshot(
        key = "wa-call-1",
        appName = "WhatsApp",
        callerName = "Budi",
        statusLabel = "00:12",
      )
    repo.onCallPosted(waCall, autoExpand = true)
    assertEquals(ActivityType.CALL, repo.currentActivity.first().type)
    repo.dismissCall()
    assertTrue(repo.currentActivity.first().hasHiddenCall)
    assertEquals(ActivityType.CALL, repo.currentActivity.first().secondaryBadge?.type)

    // Ongoing notification timer tick update should NOT re-open dismissed call
    repo.onCallPosted(waCall.copy(statusLabel = "00:15"), autoExpand = true)
    assertTrue(repo.currentActivity.first().hasHiddenCall)

    repo.restoreCall()
    assertEquals(ActivityType.CALL, repo.currentActivity.first().type)
    assertEquals("00:15", repo.currentActivity.first().subtitle)
    assertTrue(repo.isOverlayExpanded.first())

    // System mic sync updates non-test call state
    repo.syncCallMuteFromSystem(true)
    assertTrue(repo.currentActivity.first().isCallMuted)

    repo.onCallRemoved("wa-call-1")
    assertFalse(repo.currentActivity.first().hasHiddenCall)
  }

  @Test
  fun `spotify collection custom actions and whatsapp mute states parse accurately`() {
    assertTrue(
      com.example.platform.media.MediaSessionMonitor.isFavoriteCustomAction(
        "com.spotify.music.ACTION_ADD_TO_COLLECTION",
        "Add to collection",
      )
    )
    assertFalse(
      com.example.platform.media.MediaSessionMonitor.isFavoriteActionSaved(
        "com.spotify.music.ACTION_ADD_TO_COLLECTION",
        "Tambahkan ke Koleksi",
      )
    )
    assertTrue(
      com.example.platform.media.MediaSessionMonitor.isFavoriteActionSaved(
        "com.spotify.music.ACTION_REMOVE_FROM_COLLECTION",
        "Hapus dari Koleksi",
      )
    )

    val context = ApplicationProvider.getApplicationContext<Context>()
    val manager = NotificationReplyManager()
    val mutePi =
      PendingIntent.getBroadcast(
        context,
        88,
        Intent("com.example.WA_MUTE"),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    val unmutedCallNotif =
      Notification.Builder(context, "wa_calls")
        .setSmallIcon(android.R.drawable.ic_menu_call)
        .setContentTitle("Rina")
        .addAction(Notification.Action.Builder(0, "Bisukan", mutePi).build())
        .build()
    assertEquals(false, manager.extractCallMuteState(unmutedCallNotif))

    val mutedCallNotif =
      Notification.Builder(context, "wa_calls")
        .setSmallIcon(android.R.drawable.ic_menu_call)
        .setContentTitle("Rina")
        .addAction(Notification.Action.Builder(0, "Bunyikan", mutePi).build())
        .build()
    assertEquals(true, manager.extractCallMuteState(mutedCallNotif))
  }

  @Test
  fun `expanded media card displays left right timestamps and advances real time`() {
    val mediaActivity =
      ActivityState(
        id = "media_spotify",
        type = ActivityType.MEDIA,
        title = "Midnight Study",
        subtitle = "Lo-Fi Ensemble",
        sourceAppName = "Spotify",
        mediaArtist = "Lo-Fi Ensemble",
        mediaIsPlaying = true,
        mediaDurationMs = 210_000L, // 03:30
        mediaPositionMs = 84_000L, // 01:24
        mediaPositionUpdatedAtMs = 0L,
        mediaPlaybackSpeed = 1f,
        progress = 0.4f,
      )

    composeTestRule.setContent {
      DynaTheme {
        DynaIslandPill(
          activity = mediaActivity,
          appearance = IslandAppearance(animationEnabled = false),
          isExpanded = true,
          showNotificationPreview = true,
          onClick = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("pill_media_progress", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("pill_media_elapsed", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("pill_media_duration", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithText("01:24", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithText("03:30", useUnmergedTree = true).assertIsDisplayed()

    composeTestRule.mainClock.advanceTimeBy(3_100L)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("01:27", useUnmergedTree = true).assertIsDisplayed()
  }

  @Test
  fun `idle menu keeps exact idle dimensions exposes restore icons and left aligns second slide`() {
    var restoredMedia = false
    var restoredCall = false
    val idleState =
      ActivityState.Idle.copy(
        hasHiddenMedia = true,
        hasHiddenCall = true,
      )

    composeTestRule.setContent {
      DynaTheme {
        DynaIslandPill(
          activity = idleState,
          appearance =
            IslandAppearance(
              idleDisplayMode = IdleDisplayMode.PILL_CENTER_FACE,
              widthDp = 104f,
              heightDp = 36f,
              animationEnabled = false,
            ),
          isExpanded = true,
          showNotificationPreview = true,
          quickMenuCategory = QuickMenuCategory.MENU,
          quickMenuItems = QuickMenuItem.defaultItems,
          onClick = {},
          onRestoreMedia = { restoredMedia = true },
          onRestoreCall = { restoredCall = true },
        )
      }
    }

    composeTestRule.waitForIdle()
    val pillBounds =
      composeTestRule.onNodeWithTag("dyna_island_pill").fetchSemanticsNode().boundsInRoot
    val density = ApplicationProvider.getApplicationContext<Context>().resources.displayMetrics.density
    val pillWidthDp = (pillBounds.right - pillBounds.left) / density
    assertEquals(104f, pillWidthDp, 2f)

    composeTestRule.onNodeWithTag("quick_menu_restore_call").assertIsDisplayed().performClick()
    composeTestRule.onNodeWithTag("quick_menu_restore_media").assertIsDisplayed().performClick()
    assertTrue(restoredCall)
    assertTrue(restoredMedia)

    // Slide 2 has 3 items (Prayer, Mood, Hide); verify the first item starts at the left edge of the pager
    val pagerBoundsBefore =
      composeTestRule.onNodeWithTag("quick_menu_pager").fetchSemanticsNode().boundsInRoot
    composeTestRule.onNodeWithTag("quick_menu_pager").performTouchInput {
      swipeLeft(startX = right - 10f, endX = left + 10f, durationMillis = 150)
    }
    composeTestRule.mainClock.advanceTimeBy(600L)
    composeTestRule.waitForIdle()
    val prayerNode = composeTestRule.onNodeWithTag("quick_menu_item_prayer").assertIsDisplayed()
    val prayerLeftDp = (prayerNode.fetchSemanticsNode().boundsInRoot.left - pagerBoundsBefore.left) / density
    assertTrue("Expected slide 2 item aligned left, offset=$prayerLeftDp", prayerLeftDp in -2f..12f)
  }

  @Test
  fun `splash screen evaluates updated permissions after refresh callback`() {
    var result: Boolean? = null
    var perms by mutableStateOf(PermissionSnapshot(false, false))

    composeTestRule.setContent {
      DynaTheme {
        SplashScreen(
          permissions = perms,
          onRefreshPermissions = {
            perms = PermissionSnapshot(hasOverlayPermission = true, hasNotificationAccess = true)
          },
          onSplashCompleted = { result = it },
        )
      }
    }

    composeTestRule.mainClock.advanceTimeBy(900L)
    composeTestRule.waitForIdle()
    assertEquals(true, result)
  }

  @Test
  fun `compact gaya idle slide exposes horizontal modes and 2x2 geometry sliders`() {
    var latestAppearance: IslandAppearance? = null

    composeTestRule.setContent {
      DynaTheme {
        GayaScreen(
          uiState = DynaUiState(),
          onUpdateAppearance = { fn -> latestAppearance = fn(IslandAppearance()) },
          onSetThemePreset = {},
          onUpdateCustomColors = {},
          onResetAppearance = {},
          onTestNotification = {},
          onTestChatNotification = {},
          onTestMusic = {},
          onTestCall = {},
          onToggleOverlayExpanded = {},
          onSelectQuickCategory = {},
          onHideIsland = {},
          onRestoreIsland = {},
          onStartTimer = {},
          onToggleTimerPause = {},
          onStopTimer = {},
          onStartStopwatch = {},
          onToggleStopwatchPause = {},
          onLapStopwatch = {},
          onStopStopwatch = {},
          onDismissNotification = {},
          onStartReply = {},
          onCancelReply = {},
          onSendSimulatedReply = {},
          onMediaPlayPause = {},
          onMediaFavorite = {},
          onDismissMedia = {},
          onCallToggleMute = {},
          onCallToggleVideo = {},
          onDismissCall = {},
          onLaunchShortcut = {},
          onOpenCalendarDate = {},
          onRefreshWeather = {},
          onSwapSecondaryActivity = {},
          getAppIconBitmap = { null },
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("gaya_controls_pager").performScrollTo()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("gaya_idle_mode_CIRCLE_FACE").assertIsDisplayed().performClick()
    assertEquals(IdleDisplayMode.CIRCLE_FACE, latestAppearance?.idleDisplayMode)
    composeTestRule.onNodeWithTag("gaya_slider_idle_width").assertIsDisplayed()
    composeTestRule.onNodeWithTag("gaya_slider_idle_height").assertIsDisplayed()
    composeTestRule.onNodeWithTag("gaya_scroll_column").performTouchInput {
      swipeUp(startY = height * 0.75f, endY = height * 0.35f, durationMillis = 800L)
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("gaya_slider_top_offset").assertIsDisplayed()
    composeTestRule.onNodeWithTag("gaya_slider_horizontal_offset").assertIsDisplayed()
  }

  @Test
  fun `battery monitor parses ac usb wireless full and disconnected intents`() {
    val acIntent =
      Intent(Intent.ACTION_BATTERY_CHANGED).apply {
        putExtra(BatteryManager.EXTRA_LEVEL, 74)
        putExtra(BatteryManager.EXTRA_SCALE, 100)
        putExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_CHARGING)
        putExtra(BatteryManager.EXTRA_PLUGGED, BatteryManager.BATTERY_PLUGGED_AC)
      }
    val acSnap = BatteryMonitor.parseBatteryIntent(acIntent)
    assertTrue(acSnap.isCharging)
    assertFalse(acSnap.isFull)
    assertEquals(74, acSnap.levelPercent)
    assertEquals(BatteryPluggedMode.AC, acSnap.pluggedMode)

    val fullIntent =
      Intent(Intent.ACTION_BATTERY_CHANGED).apply {
        putExtra(BatteryManager.EXTRA_LEVEL, 100)
        putExtra(BatteryManager.EXTRA_SCALE, 100)
        putExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_FULL)
        putExtra(BatteryManager.EXTRA_PLUGGED, BatteryManager.BATTERY_PLUGGED_WIRELESS)
      }
    val fullSnap = BatteryMonitor.parseBatteryIntent(fullIntent)
    assertTrue(fullSnap.isCharging)
    assertTrue(fullSnap.isFull)
    assertEquals(BatteryPluggedMode.WIRELESS, fullSnap.pluggedMode)

    val disconnectedSnap =
      BatteryMonitor.parseBatteryIntent(acIntent, actionOverride = Intent.ACTION_POWER_DISCONNECTED)
    assertFalse(disconnectedSnap.isCharging)
    assertEquals(BatteryPluggedMode.NONE, disconnectedSnap.pluggedMode)
  }

  @Test
  fun `live activity repository keeps charging plugin active while connected and clears on unplug`() =
    runTest {
      val repo = LiveActivityRepository()

      repo.onBatteryUpdated(
        BatterySnapshot(
          levelPercent = 64,
          isCharging = true,
          isFull = false,
          pluggedMode = BatteryPluggedMode.USB,
          pluggedTypeLabel = "Pengisian USB",
        ),
        showChargingBanner = true,
      )
      val activeCharging = repo.currentActivity.first()
      assertEquals(ActivityType.CHARGING, activeCharging.type)
      assertEquals(64, activeCharging.batteryLevel)
      assertEquals(BatteryPluggedMode.USB, activeCharging.chargingPluggedMode)
      assertFalse(repo.isOverlayExpanded.first())

      // Percentage update stays visible in compact charging pill
      repo.onBatteryUpdated(
        BatterySnapshot(
          levelPercent = 65,
          isCharging = true,
          isFull = false,
          pluggedMode = BatteryPluggedMode.USB,
          pluggedTypeLabel = "Pengisian USB",
        ),
        showChargingBanner = true,
      )
      assertEquals(ActivityType.CHARGING, repo.currentActivity.first().type)
      assertEquals(65, repo.currentActivity.first().batteryLevel)

      // Dismissing hides charging only for current session until unplugged and reconnected
      repo.dismissChargingBanner()
      assertEquals(ActivityType.IDLE, repo.currentActivity.first().type)

      repo.onBatteryUpdated(
        BatterySnapshot(levelPercent = 65, isCharging = false, pluggedMode = BatteryPluggedMode.NONE),
        showChargingBanner = true,
      )
      assertEquals(ActivityType.IDLE, repo.currentActivity.first().type)

      repo.onBatteryUpdated(
        BatterySnapshot(
          levelPercent = 66,
          isCharging = true,
          pluggedMode = BatteryPluggedMode.AC,
          pluggedTypeLabel = "Pengisian Cepat AC",
        ),
        showChargingBanner = true,
      )
      assertEquals(ActivityType.CHARGING, repo.currentActivity.first().type)
      assertEquals(66, repo.currentActivity.first().batteryLevel)

      // Disabling plugin clears charging pill immediately
      repo.onBatteryUpdated(
        BatterySnapshot(levelPercent = 66, isCharging = true, pluggedMode = BatteryPluggedMode.AC),
        showChargingBanner = false,
      )
      assertEquals(ActivityType.IDLE, repo.currentActivity.first().type)
    }

  @Test
  fun `dyna island pill displays compact charging pill with percentage and status and expands on tap`() {
    var expanded by mutableStateOf(false)
    var batteryLevel by mutableStateOf(78)
    var isFull by mutableStateOf(false)
    var dismissed = false

    composeTestRule.setContent {
      DynaTheme(language = AppLanguage.EN) {
        val activity =
          ActivityState(
            id = "charging_live",
            type = ActivityType.CHARGING,
            title = if (isFull) "Baterai Penuh $batteryLevel%" else "Mengisi Daya $batteryLevel%",
            subtitle = "Pengisian Cepat AC",
            isOngoing = true,
            priority = 2,
            batteryLevel = batteryLevel,
            isChargingFull = isFull,
            chargingPluggedMode = BatteryPluggedMode.AC,
            progress = batteryLevel / 100f,
          )
        DynaIslandPill(
          activity = activity,
          appearance = IslandAppearance(animationEnabled = false),
          isExpanded = expanded,
          showNotificationPreview = true,
          batteryState =
            BatterySnapshot(
              levelPercent = batteryLevel,
              isCharging = true,
              isFull = isFull,
              pluggedMode = BatteryPluggedMode.AC,
            ),
          language = AppLanguage.EN,
          onClick = { expanded = !expanded },
          onDismissCharging = { dismissed = true },
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("pill_charging_icon", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("pill_charging_status", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithText("Charging", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("pill_charging_percent", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithText("78%", useUnmergedTree = true).assertIsDisplayed()

    // Live update to 100% full changes status to Charged
    batteryLevel = 100
    isFull = true
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Charged", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithText("100%", useUnmergedTree = true).assertIsDisplayed()

    // Tapping compact pill expands detailed charging card (wait past combinedClickable double-tap timeout)
    composeTestRule.onNodeWithTag("dyna_island_pill").performClick()
    composeTestRule.mainClock.advanceTimeBy(450L)
    composeTestRule.waitForIdle()
    assertTrue(expanded)
    composeTestRule.onNodeWithTag("pill_charging_expanded_title", useUnmergedTree = true)
      .assertIsDisplayed()
    composeTestRule.onNodeWithTag("pill_charging_progress", useUnmergedTree = true)
      .assertIsDisplayed()
    composeTestRule.onNodeWithTag("pill_charging_dismiss").performClick()
    assertTrue(dismissed)
  }

  @Test
  fun `compact side notification keeps idle primary with side badge and expands on badge tap`() =
    runTest {
      val repo = LiveActivityRepository()

      repo.onNotificationPosted(
        key = "side-notif-1",
        appName = "Instagram",
        title = "Dina",
        text = "Menyukai foto Anda",
        autoExpand = false,
        sourcePackageName = "com.instagram.android",
        compactSideOnly = true,
      )

      val idleWithSideBadge = repo.currentActivity.first()
      assertEquals(ActivityType.IDLE, idleWithSideBadge.type)
      assertFalse(repo.isOverlayExpanded.first())
      assertEquals(ActivityType.NOTIFICATION, idleWithSideBadge.secondaryBadge?.type)
      assertEquals("com.instagram.android", idleWithSideBadge.secondaryBadge?.packageName)

      // Tapping the side notification badge expands the full notification card
      repo.swapToSecondaryActivity(ActivityType.NOTIFICATION)
      val expandedNotif = repo.currentActivity.first()
      assertEquals(ActivityType.NOTIFICATION, expandedNotif.type)
      assertEquals("Dina", expandedNotif.title)
      assertTrue(repo.isOverlayExpanded.first())

      // Collapsing folds back cleanly to Idle with the side notification badge
      repo.setOverlayExpanded(false)
      assertEquals(ActivityType.IDLE, repo.currentActivity.first().type)
      assertEquals(ActivityType.NOTIFICATION, repo.currentActivity.first().secondaryBadge?.type)

      // Dismissing removes it completely
      repo.dismissActiveNotification()
      assertEquals(ActivityType.IDLE, repo.currentActivity.first().type)
      assertEquals(null, repo.currentActivity.first().secondaryBadge)
    }

  @Test
  fun `user settings defaults all apps to compact side and persists full screen overrides`() =
    runTest {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val settingsRepo = com.example.data.settings.DataStoreSettingsRepository(context)
      settingsRepo.resetAllSettings()

      val initial = settingsRepo.settings.first()
      assertEquals(AppNotificationMode.COMPACT_SIDE, initial.notificationModeFor("com.whatsapp"))

      settingsRepo.setAppNotificationMode("com.whatsapp", AppNotificationMode.FULL_SCREEN)
      val updated = settingsRepo.settings.first()
      assertEquals(AppNotificationMode.FULL_SCREEN, updated.notificationModeFor("com.whatsapp"))
      assertEquals(AppNotificationMode.COMPACT_SIDE, updated.notificationModeFor("com.telegram"))

      settingsRepo.resetAppNotificationModes()
      val afterReset = settingsRepo.settings.first()
      assertEquals(AppNotificationMode.COMPACT_SIDE, afterReset.notificationModeFor("com.whatsapp"))
    }

  @Test
  fun `side notification badge matches idle height as a perfect circle with app logo only`() {
    val logoBitmap = android.graphics.Bitmap.createBitmap(48, 48, android.graphics.Bitmap.Config.ARGB_8888)
    val idleWithNotifBadge =
      ActivityState.Idle.copy(
        secondaryBadge =
          com.example.domain.model.SecondaryActivityBadge(
            type = ActivityType.NOTIFICATION,
            label = "WhatsApp",
            packageName = "com.whatsapp",
          )
      )

    composeTestRule.setContent {
      DynaTheme {
        DynaIslandPill(
          activity = idleWithNotifBadge,
          appearance = IslandAppearance(heightDp = 48f, animationEnabled = false),
          isExpanded = false,
          showNotificationPreview = true,
          appIconProvider = { pkg -> if (pkg == "com.whatsapp") logoBitmap else null },
          onClick = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    val pillBounds = composeTestRule.onNodeWithTag("dyna_island_pill").fetchSemanticsNode().boundsInRoot
    val badgeNode = composeTestRule.onNodeWithTag("dyna_secondary_badge").assertIsDisplayed()
    val badgeBounds = badgeNode.fetchSemanticsNode().boundsInRoot
    val density = ApplicationProvider.getApplicationContext<Context>().resources.displayMetrics.density

    val pillHeightDp = (pillBounds.bottom - pillBounds.top) / density
    val badgeWidthDp = (badgeBounds.right - badgeBounds.left) / density
    val badgeHeightDp = (badgeBounds.bottom - badgeBounds.top) / density

    assertEquals(48f, pillHeightDp, 1.5f)
    assertEquals(48f, badgeWidthDp, 1.5f)
    assertEquals(48f, badgeHeightDp, 1.5f)
    assertEquals(badgeWidthDp, badgeHeightDp, 0.5f)
    composeTestRule.onNodeWithTag("dyna_secondary_badge_logo", useUnmergedTree = true).assertIsDisplayed()
  }

  @Test
  fun `battery saver evaluates auto manual and charging thresholds and persists mode`() =
    runTest {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val settingsRepo = com.example.data.settings.DataStoreSettingsRepository(context)
      settingsRepo.resetAllSettings()

      val defaultSettings = settingsRepo.settings.first()
      assertEquals(
        com.example.domain.model.BatterySaverMode.AUTO,
        defaultSettings.batterySaverMode,
      )
      assertFalse(
        defaultSettings.isPowerSavingEffective(
          systemPowerSaveMode = false,
          battery = BatterySnapshot(levelPercent = 60, isCharging = false),
        )
      )
      assertTrue(
        defaultSettings.isPowerSavingEffective(
          systemPowerSaveMode = true,
          battery = BatterySnapshot(levelPercent = 85, isCharging = false),
        )
      )
      assertTrue(
        defaultSettings.isPowerSavingEffective(
          systemPowerSaveMode = false,
          battery = BatterySnapshot(levelPercent = 18, isCharging = false),
        )
      )
      assertFalse(
        defaultSettings.isPowerSavingEffective(
          systemPowerSaveMode = false,
          battery = BatterySnapshot(levelPercent = 15, isCharging = true),
        )
      )

      val powerSavedAppearance = IslandAppearance().withPowerSaverApplied(true)
      assertFalse(powerSavedAppearance.animationEnabled)
      assertTrue(powerSavedAppearance.autoDimEnabled)
      assertTrue(powerSavedAppearance.autoDimDelaySeconds <= 3)

      settingsRepo.setBatterySaverMode(com.example.domain.model.BatterySaverMode.ALWAYS_ON)
      assertEquals(
        com.example.domain.model.BatterySaverMode.ALWAYS_ON,
        settingsRepo.settings.first().batterySaverMode,
      )

      settingsRepo.setBatterySaverMode(com.example.domain.model.BatterySaverMode.OFF)
      val offSettings = settingsRepo.settings.first()
      assertFalse(
        offSettings.isPowerSavingEffective(
          systemPowerSaveMode = true,
          battery = BatterySnapshot(levelPercent = 10, isCharging = false),
        )
      )
    }

  @Test
  fun `pengaturan screen displays version 1_1 and allows selecting battery saver mode`() {
    var selectedMode: com.example.domain.model.BatterySaverMode? = null
    composeTestRule.setContent {
      DynaTheme {
        com.example.ui.screens.PengaturanScreen(
          uiState =
            com.example.ui.viewmodel.DynaUiState(
              settings =
                UserSettings(
                  batterySaverMode = com.example.domain.model.BatterySaverMode.AUTO
                ),
              isBatterySaverActive = true,
            ),
          onRefreshPermissions = {},
          onSetLanguage = {},
          onSetDashboardThemeMode = {},
          onSetOverlayEnabled = {},
          onSetBatterySaverMode = { selectedMode = it },
          onSetCalendarEnabled = {},
          onSetWeatherEnabled = {},
          onSetShortcutsEnabled = {},
          onSetNotificationActivityEnabled = {},
          onSetShowNotificationPreview = {},
          onSetMediaActivityEnabled = {},
          onSetCallActivityEnabled = {},
          onSetBatteryActivityEnabled = {},
          onSetTimerActivityEnabled = {},
          onSetStopwatchEnabled = {},
          onSetPrayerAlarmEnabled = {},
          onSetHideTopDotEnabled = {},
          onSearchCities = {},
          onClearCitySearch = {},
          onSelectCity = { _, _, _ -> },
          onUseCurrentGpsLocation = {},
          onResetAllSettings = {},
        )
      }
    }

    composeTestRule.onNodeWithText("Dyna Versi 1.1 Monokrom").assertIsDisplayed()
    composeTestRule.onNodeWithText("Hemat Daya Aktif").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("settings_battery_saver_on").performScrollTo().performClick()
    assertEquals(com.example.domain.model.BatterySaverMode.ALWAYS_ON, selectedMode)
  }
}
