package com.example

import android.app.Application
import android.content.Context
import android.os.Looper
import android.provider.Settings
import android.view.View
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.test.core.app.ApplicationProvider
import com.example.model.AppLaunchResolution
import com.example.model.AppRoutePreference
import com.example.model.DesktopAppType
import com.example.model.DesktopPreferencesState
import com.example.model.DesktopSessionPhase
import com.example.model.MouseCursorShape
import com.example.model.RightClickTarget
import com.example.model.RunCommandResolution
import com.example.model.resolveRunCommand
import com.example.system.InOsAppRouter
import com.example.system.SystemLockController
import com.example.system.VirtualMouseController
import com.example.viewmodel.DeskDroidViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("DeskDroid OS", appName)
    }

    @Test
    fun `in-os app router maps browsers, web apps, built-in suites inside and native-only outside`() {
        assertEquals(
            AppLaunchResolution.BuiltInWindow(DesktopAppType.BROWSER),
            InOsAppRouter.resolve("com.android.chrome", "Chrome")
        )
        assertEquals(
            AppLaunchResolution.InOsWebApp("YouTube", "https://www.youtube.com"),
            InOsAppRouter.resolve("com.google.android.youtube", "YouTube")
        )
        assertEquals(
            AppLaunchResolution.InOsWebApp("WhatsApp Web", "https://web.whatsapp.com"),
            InOsAppRouter.resolve("com.whatsapp", "WhatsApp")
        )
        assertEquals(
            AppLaunchResolution.BuiltInWindow(DesktopAppType.GALLERY),
            InOsAppRouter.resolve("com.google.android.apps.photos", "Photos")
        )
        assertEquals(
            AppLaunchResolution.BuiltInWindow(DesktopAppType.CLOCK),
            InOsAppRouter.resolve("com.android.deskclock", "Clock")
        )
        assertEquals(
            AppLaunchResolution.BuiltInWindow(DesktopAppType.CALENDAR),
            InOsAppRouter.resolve("com.google.android.calendar", "Calendar")
        )
        assertEquals(
            AppLaunchResolution.ExternalNativeApp("com.android.dialer"),
            InOsAppRouter.resolve("com.android.dialer", "Phone")
        )
        assertEquals(
            AppLaunchResolution.ExternalNativeApp("com.bKash.customerapp"),
            InOsAppRouter.resolve("com.bKash.customerapp", "bKash")
        )
    }

    @Test
    fun `launcher settings fallback chain includes home and default apps`() {
        val actions = SystemLockController.buildLauncherSettingsFallbackIntents().map { it.action }
        assertEquals(
            listOf(
                Settings.ACTION_HOME_SETTINGS,
                Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS,
                Settings.ACTION_SETTINGS
            ),
            actions
        )
    }

    @Test
    fun `inside only mode defaults to false so mandatory external apps open directly`() {
        val defaults = DesktopPreferencesState()
        assertFalse(defaults.insideOnlyMode)

        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DeskDroidViewModel(app)
        assertFalse(vm.preferences.value.insideOnlyMode)

        // Chrome launches inside built-in Edge Browser window without leaving DeskDroid OS
        assertTrue(vm.launchInstalledOrInsideApp("com.android.chrome"))
        assertTrue(vm.windows.value.any { it.appType == DesktopAppType.BROWSER })

        vm.markExternalLaunchInFlight(1500L)
        assertTrue(vm.shouldSuppressAutoLock())
    }

    @Test
    fun `virtual mouse supports volume wheel toggle, volume zone detection, and wheel scroll steps`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dummyView = View(context).apply { layout(0, 0, 1080, 1920) }
        val mouse = VirtualMouseController()
        mouse.updateScreenSize(1080f, 1920f)
        mouse.updateTrackpadBounds(Rect(800f, 1400f, 1060f, 1880f))
        mouse.updateTaskbarVolumeBounds(Rect(700f, 1840f, 920f, 1920f))

        assertFalse(mouse.isWheelVolumeMode)
        mouse.toggleWheelVolumeMode()
        assertTrue(mouse.isWheelVolumeMode)
        mouse.setWheelVolumeModeEnabled(false)
        assertFalse(mouse.isWheelVolumeMode)

        mouse.moveBy(Offset(760f - mouse.cursorPosition.x, 1880f - mouse.cursorPosition.y), 1f, null)
        assertTrue(mouse.isCursorOverVolumeZone())
        assertEquals(MouseCursorShape.HAND, mouse.cursorShape)

        // Move cursor over main workspace and scroll smoothly via wheel steps
        mouse.moveBy(Offset(300f - mouse.cursorPosition.x, 400f - mouse.cursorPosition.y), 1f, null)
        assertFalse(mouse.isCursorOverVolumeZone())
        assertEquals(MouseCursorShape.ARROW, mouse.cursorShape)
        assertTrue(mouse.performWheelScrollStep(dummyView, 24f))
        assertTrue(mouse.performWheelScrollStep(dummyView, -18f))
        mouse.endWheelScroll(dummyView)
    }

    @Test
    fun `virtual mouse resolves right-click targets, cursor shapes, and left press drag cycle`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dummyView = View(context).apply { layout(0, 0, 1080, 1920) }
        val mouse = VirtualMouseController()
        mouse.updateScreenSize(1080f, 1920f)

        val shortcut = RightClickTarget.DesktopShortcutItem("browser", "Microsoft Edge", DesktopAppType.BROWSER)
        mouse.registerShortcutRegion(Rect(40f, 40f, 140f, 140f), shortcut)

        val winTarget = RightClickTarget.WindowFrame("w1", DesktopAppType.NOTEPAD, "Notepad")
        mouse.registerWindowRegion(20, Rect(200f, 150f, 700f, 550f), winTarget)
        mouse.registerResizeRegion("w1", Rect(660f, 510f, 700f, 550f))
        mouse.registerTextInputRegion("note_input", Rect(220f, 220f, 600f, 480f))

        // Over shortcut -> HAND & DesktopShortcutItem target
        mouse.moveBy(Offset(80f - mouse.cursorPosition.x, 80f - mouse.cursorPosition.y), 1f, dummyView)
        assertEquals(MouseCursorShape.HAND, mouse.cursorShape)
        assertEquals(shortcut, mouse.resolveRightClickTarget())

        // Over text input inside window -> IBEAM & TextInputBox target
        mouse.moveBy(Offset(320f - mouse.cursorPosition.x, 300f - mouse.cursorPosition.y), 1f, dummyView)
        assertEquals(MouseCursorShape.IBEAM, mouse.cursorShape)
        assertEquals(RightClickTarget.TextInputBox("note_input"), mouse.resolveRightClickTarget())

        // Over window area outside text input -> ARROW & WindowFrame target
        mouse.moveBy(Offset(640f - mouse.cursorPosition.x, 180f - mouse.cursorPosition.y), 1f, dummyView)
        assertEquals(MouseCursorShape.ARROW, mouse.cursorShape)
        assertEquals(winTarget, mouse.resolveRightClickTarget())

        // Over resize corner -> RESIZE
        mouse.moveBy(Offset(680f - mouse.cursorPosition.x, 530f - mouse.cursorPosition.y), 1f, dummyView)
        assertEquals(MouseCursorShape.RESIZE, mouse.cursorShape)

        // Holding L button switches shape to GRAB until released
        mouse.beginLeftPress(dummyView)
        assertTrue(mouse.isLeftButtonHeld)
        assertEquals(MouseCursorShape.GRAB, mouse.cursorShape)
        mouse.endLeftPress(dummyView)
        assertFalse(mouse.isLeftButtonHeld)

        // Empty wallpaper -> DesktopWallpaper target & ARROW
        mouse.moveBy(Offset(950f - mouse.cursorPosition.x, 900f - mouse.cursorPosition.y), 1f, dummyView)
        assertEquals(MouseCursorShape.ARROW, mouse.cursorShape)
        assertEquals(RightClickTarget.DesktopWallpaper, mouse.resolveRightClickTarget())
    }

    @Test
    fun `virtual mouse applies pointer acceleration and supports middle-click auto-scroll and double-click`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dummyView = View(context).apply { layout(0, 0, 1080, 1920) }
        val mouse = VirtualMouseController()
        mouse.updateScreenSize(1080f, 1920f)

        val startX = mouse.cursorPosition.x
        // Micro precision movement (<=2.2px) uses 0.88x precision factor
        mouse.moveByAccelerated(Offset(2f, 0f), 1f, dummyView)
        val slowDelta = mouse.cursorPosition.x - startX
        assertTrue(slowDelta < 2f && slowDelta > 1.5f)

        // Fast swipe accelerates (>1.5x)
        val midX = mouse.cursorPosition.x
        mouse.moveByAccelerated(Offset(20f, 0f), 1f, dummyView)
        val fastDelta = mouse.cursorPosition.x - midX
        assertTrue(fastDelta > 35f)

        // Middle-click toggles AUTOSCROLL mode and cursor shape
        mouse.toggleAutoScrollMiddleClick(dummyView)
        assertTrue(mouse.isAutoScrollMode)
        assertEquals(MouseCursorShape.AUTOSCROLL, mouse.cursorShape)

        // Left-click exits auto-scroll cleanly
        mouse.performLeftClick(dummyView)
        assertFalse(mouse.isAutoScrollMode)
        assertEquals(MouseCursorShape.ARROW, mouse.cursorShape)

        // Double-click records timestamp cleanly
        mouse.performDoubleClick(dummyView)
        assertTrue(mouse.lastClickTimestamp > 0L)
    }

    private fun awaitCondition(timeoutMs: Long = 3000L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!predicate() && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idleFor(30, TimeUnit.MILLISECONDS)
            Thread.sleep(20)
        }
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue("Condition was not met within ${timeoutMs}ms", predicate())
    }

    @Test
    fun `viewmodel clipboard, clock alarms, and calendar events update cleanly`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DeskDroidViewModel(app)

        vm.recordClipboardText("DeskDroid OS Pro")
        awaitCondition { vm.preferences.value.clipboardEntries.any { it.text == "DeskDroid OS Pro" } }
        val clip = vm.preferences.value.clipboardEntries.first { it.text == "DeskDroid OS Pro" }

        vm.toggleClipboardPin(clip.id)
        awaitCondition { vm.preferences.value.clipboardEntries.firstOrNull { it.id == clip.id }?.isPinned == true }

        vm.addClockAlarm(7, 30, "Morning Standup")
        awaitCondition { vm.preferences.value.clockAlarms.any { it.label == "Morning Standup" && it.isEnabled } }

        vm.addCalendarEvent("2026-11-28", "Release APK", "04:00 PM")
        awaitCondition { vm.preferences.value.calendarEvents.any { it.title == "Release APK" } }
    }

    @Test
    fun `viewmodel volume controls adjust media volume and show HUD`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DeskDroidViewModel(app)

        vm.setVolumeFraction(0.5f, showHud = true)
        assertTrue(vm.isVolumeHudVisible.value)

        vm.adjustVolumeByStep(1)
        assertTrue(vm.isVolumeHudVisible.value)
        assertTrue(vm.volumeFraction.value in 0f..1f)

        shadowOf(Looper.getMainLooper()).idleFor(1800, TimeUnit.MILLISECONDS)
        assertFalse(vm.isVolumeHudVisible.value)
    }

    @Test
    fun `permission and settings fallback chains end with general Android settings`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val allFilesActions = SystemLockController.openAllFilesAccessIntents(context).map { it.action }
        assertTrue(allFilesActions.contains(Settings.ACTION_APPLICATION_DETAILS_SETTINGS))
        assertEquals(Settings.ACTION_SETTINGS, allFilesActions.last())

        val writeSettingsActions = SystemLockController.openWriteSettingsIntents(context).map { it.action }
        assertTrue(writeSettingsActions.contains(Settings.ACTION_APPLICATION_DETAILS_SETTINGS))
        assertEquals(Settings.ACTION_SETTINGS, writeSettingsActions.last())

        val defaultLauncherActions = SystemLockController.openDefaultLauncherIntents(context).map { it.action }
        assertTrue(defaultLauncherActions.contains(Settings.ACTION_HOME_SETTINGS))
        assertEquals(Settings.ACTION_SETTINGS, defaultLauncherActions.last())

        val appDetailsActions = SystemLockController.openAppDetailsIntents(context).map { it.action }
        assertEquals(
            listOf(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Settings.ACTION_SETTINGS),
            appDetailsActions
        )
    }

    @Test
    fun `shutdown resets cleanly on activity stop and boots fresh on reopen`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DeskDroidViewModel(app)
        vm.signInToDesktop()
        vm.openAppWindow(DesktopAppType.NOTEPAD)
        assertEquals(DesktopSessionPhase.DESKTOP, vm.sessionPhase.value)
        assertTrue(vm.windows.value.isNotEmpty())

        var exitCalled = false
        vm.beginShutdownSequence {
            exitCalled = true
            true
        }
        assertTrue(vm.isShuttingDown.value)
        assertTrue(vm.isShutdownInProgress.value)

        // Advance Robolectric main looper past the 420ms shutdown beat
        shadowOf(Looper.getMainLooper()).idleFor(600, TimeUnit.MILLISECONDS)
        assertTrue(exitCalled)

        // Simulate Activity stopping after launching Settings / exiting
        vm.onActivityStopped()
        assertFalse(vm.isShuttingDown.value)
        assertFalse(vm.isShutdownInProgress.value)

        // Simulate user opening DeskDroid OS again -> must clear windows and start fresh Boot
        vm.onActivityForegrounded()
        assertFalse(vm.isShuttingDown.value)
        assertTrue(vm.windows.value.isEmpty())
        assertEquals(DesktopSessionPhase.BOOTING, vm.sessionPhase.value)
    }

    @Test
    fun `shutdown watchdog recovers if exit fails so UI never hangs`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DeskDroidViewModel(app)
        vm.signInToDesktop()

        vm.beginShutdownSequence { false }
        assertTrue(vm.isShuttingDown.value)

        // Advance past 420ms + 1200ms safety watchdog without calling onActivityStopped
        shadowOf(Looper.getMainLooper()).idleFor(2000, TimeUnit.MILLISECONDS)

        assertFalse(vm.isShuttingDown.value)
        assertFalse(vm.isShutdownInProgress.value)
    }

    @Test
    fun `strict mouse-only mode defaults to false while snap to default button defaults to true and both are toggleable`() {
        val defaults = DesktopPreferencesState()
        assertFalse(defaults.strictMouseOnlyMode)
        assertTrue(defaults.snapCursorToDefaultButton)
        assertFalse(defaults.showPointerTrails)
        assertEquals(3, defaults.wheelScrollLines)
        assertTrue(defaults.topEdgeSystemShadeEnabled)

        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DeskDroidViewModel(app)
        assertFalse(vm.preferences.value.strictMouseOnlyMode)
        assertTrue(vm.preferences.value.snapCursorToDefaultButton)

        vm.setStrictMouseOnlyMode(true)
        awaitCondition { vm.preferences.value.strictMouseOnlyMode }
        vm.setStrictMouseOnlyMode(false)
        awaitCondition { !vm.preferences.value.strictMouseOnlyMode }

        vm.setSnapCursorToDefaultButton(false)
        awaitCondition { !vm.preferences.value.snapCursorToDefaultButton }

        vm.setShowPointerTrails(true)
        awaitCondition { vm.preferences.value.showPointerTrails }
    }

    @Test
    fun `virtual mouse handles middle-click tab close, taskbar action, browser and taskbar right-click targets`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dummyView = View(context).apply { layout(0, 0, 1080, 1920) }
        val mouse = VirtualMouseController()
        mouse.updateScreenSize(1080f, 1920f)

        // Browser window + content region + tab region
        val browserWinTarget = RightClickTarget.WindowFrame("win_browser", DesktopAppType.BROWSER, "Microsoft Edge")
        mouse.registerWindowRegion(30, Rect(50f, 50f, 950f, 800f), browserWinTarget)
        mouse.registerBrowserContentRegion("win_browser", Rect(50f, 160f, 950f, 800f))

        var tabClosed = false
        mouse.registerBrowserTabRegion("tab_1", Rect(60f, 90f, 220f, 130f)) {
            tabClosed = true
        }

        // Middle-click on tab closes it cleanly without entering pan/auto-scroll
        mouse.snapCursorTo(Offset(120f, 110f))
        mouse.performMiddleClick(dummyView)
        assertTrue(tabClosed)
        assertFalse(mouse.isAutoScrollMode)

        // Right-click inside browser WebView content resolves to BrowserPage
        mouse.snapCursorTo(Offset(400f, 450f))
        assertEquals(
            RightClickTarget.BrowserPage("win_browser", "Microsoft Edge"),
            mouse.resolveRightClickTarget()
        )

        // Taskbar area & taskbar window pill handling
        mouse.updateTaskbarAreaBounds(Rect(0f, 1820f, 1080f, 1920f))
        mouse.snapCursorTo(Offset(150f, 1870f))
        assertEquals(RightClickTarget.TaskbarArea, mouse.resolveRightClickTarget())

        var middleClickedWindowId: String? = null
        mouse.onMiddleClickTaskbarWindow = { win -> middleClickedWindowId = win.id }
        val taskbarWin = com.example.model.DesktopWindow(id = "win_notes", appType = DesktopAppType.NOTEPAD)
        mouse.registerTaskbarWindowRegion(Rect(420f, 1830f, 480f, 1910f), taskbarWin)
        mouse.snapCursorTo(Offset(450f, 1870f))
        mouse.performMiddleClick(dummyView)
        assertEquals("win_notes", middleClickedWindowId)
        assertFalse(mouse.isAutoScrollMode)

        // Blocked touch notification updates timestamp
        assertEquals(0L, mouse.blockedTouchPulseTimestamp)
        mouse.notifyBlockedFingerTouch()
        assertTrue(mouse.blockedTouchPulseTimestamp > 0L)
    }

    @Test
    fun `in-os app router respects per-app overrides and resolves all 9 ms-settings routes`() {
        val externalOverride = mapOf("com.android.chrome" to AppRoutePreference.EXTERNAL)
        assertEquals(
            AppLaunchResolution.ExternalNativeApp("com.android.chrome"),
            InOsAppRouter.resolve("com.android.chrome", "Chrome", externalOverride)
        )

        val inOsOverride = mapOf("com.bKash.customerapp" to AppRoutePreference.IN_OS)
        val bkashResolution = InOsAppRouter.resolve("com.bKash.customerapp", "bKash", inOsOverride)
        assertTrue(bkashResolution is AppLaunchResolution.InOsWebApp)

        val expectedTabs = listOf(
            "ms-settings:display" to 0,
            "ms-settings:bluetooth" to 1,
            "ms-settings:network" to 2,
            "ms-settings:personalization" to 3,
            "ms-settings:apps" to 4,
            "ms-settings:accounts" to 5,
            "ms-settings:dateandtime" to 6,
            "ms-settings:privacy" to 7,
            "ms-settings:windowsupdate" to 8
        )
        expectedTabs.forEach { (cmd, expectedTab) ->
            val resolved = resolveRunCommand(cmd)
            assertEquals(
                RunCommandResolution.OpenApp(DesktopAppType.SETTINGS, settingsTabIndex = expectedTab),
                resolved
            )
        }
    }

    @Test
    fun `virtual mouse handles horizontal wheel tilt navigation, scroll lines, and top-edge shade pull`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dummyView = View(context).apply { layout(0, 0, 1080, 1920) }
        val mouse = VirtualMouseController()
        mouse.updateScreenSize(1080f, 1920f)

        var backTriggered = 0
        var forwardTriggered = 0
        var shadePulled = 0
        mouse.onWheelTiltBack = { backTriggered++ }
        mouse.onWheelTiltForward = { forwardTriggered++ }
        mouse.onTopEdgeShadePull = { shadePulled++ }
        mouse.wheelScrollLines = 6
        mouse.topEdgeShadeEnabled = true

        val explorerTarget = RightClickTarget.WindowFrame("win_exp", DesktopAppType.FILE_EXPLORER, "File Explorer")
        mouse.registerWindowRegion(40, Rect(100f, 120f, 900f, 900f), explorerTarget)
        mouse.snapCursorTo(Offset(400f, 400f))

        assertTrue(mouse.performWheelHorizontalTilt(isForward = false, targetView = dummyView))
        assertTrue(mouse.performWheelHorizontalTilt(isForward = true, targetView = dummyView))
        assertEquals(1, backTriggered)
        assertEquals(1, forwardTriggered)
        assertTrue(mouse.performWheelScrollStep(dummyView, 16f))
        mouse.endWheelScroll(dummyView)

        // Move to top edge to arm pull-down, then drag downward past threshold
        mouse.moveBy(Offset(500f - mouse.cursorPosition.x, 5f - mouse.cursorPosition.y), 1f, dummyView)
        mouse.moveBy(Offset(0f, 42f), 1f, dummyView)
        assertEquals(1, shadePulled)
    }

    @Test
    fun `viewmodel file explorer back and forward navigation restores history stacks`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val root = File(app.filesDir, "explorer_nav_test").apply { mkdirs() }
        val dirA = File(root, "FolderA").apply { mkdirs() }
        val dirB = File(root, "FolderB").apply { mkdirs() }
        val dirC = File(root, "FolderC").apply { mkdirs() }

        val vm = DeskDroidViewModel(app)
        vm.loadDirectory(dirA.absolutePath)
        awaitCondition { vm.currentDirectory.value == dirA.absolutePath }

        vm.loadDirectory(dirB.absolutePath)
        awaitCondition { vm.currentDirectory.value == dirB.absolutePath }

        vm.loadDirectory(dirC.absolutePath)
        awaitCondition { vm.currentDirectory.value == dirC.absolutePath }

        vm.navigateExplorerBack()
        awaitCondition { vm.currentDirectory.value == dirB.absolutePath }

        vm.navigateExplorerBack()
        awaitCondition { vm.currentDirectory.value == dirA.absolutePath }

        vm.navigateExplorerForward()
        awaitCondition { vm.currentDirectory.value == dirB.absolutePath }
    }

    @Test
    fun `terminal bootstraps prefix, runs pkg install with confirmation, pipes, sqlite3, nano, and multi-tab`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DeskDroidViewModel(app)

        vm.ensureTerminalBootstrapped(forceReset = true)
        awaitCondition(5000L) {
            vm.terminalUiState.value.bootstrapStatus == com.example.model.TerminalBootstrapStatus.READY
        }
        assertTrue(vm.terminalUiState.value.tabs.isNotEmpty())
        assertTrue(vm.terminalEngine.packageManager.homeDir.exists())
        assertTrue(vm.terminalEngine.packageManager.storageLinkDir.exists())

        // 1. pkg install prompts [Y/n] then installs on "y" confirmation
        vm.submitTerminalInput("pkg install jq sqlite cowsay")
        awaitCondition(4000L) {
            vm.terminalUiState.value.activeTab?.awaitingStdinPrompt?.contains("[Y/n]") == true
        }
        vm.submitTerminalInput("y")
        awaitCondition(4000L) {
            val tab = vm.terminalUiState.value.activeTab
            tab != null && !tab.isRunningProcess &&
                tab.lines.any { it.rawText.contains("Installed") && it.rawText.contains("package") }
        }
        assertTrue(vm.terminalEngine.packageManager.isCommandAvailable("jq"))
        assertTrue(vm.terminalEngine.packageManager.isCommandAvailable("sqlite3"))

        // 2. Pipeline & file redirection & jq filter
        vm.submitTerminalInput("echo '{\"os\":\"DeskDroid\",\"ver\":11}' > info.json && jq -r .os info.json")
        awaitCondition(4000L) {
            val tab = vm.terminalUiState.value.activeTab
            tab != null && !tab.isRunningProcess && tab.lines.any { it.rawText.trim() == "DeskDroid" }
        }

        // 3. Real Android SQLite3 CLI query
        vm.submitTerminalInput("sqlite3 test.db \"CREATE TABLE t(val INT); INSERT INTO t VALUES(42); SELECT val FROM t;\"")
        awaitCondition(4000L) {
            val tab = vm.terminalUiState.value.activeTab
            tab != null && !tab.isRunningProcess && tab.lines.any { it.rawText.trim() == "42" }
        }

        // 4. Install & open nano in-terminal editor and save file
        vm.submitTerminalInput("pkg install -y nano && nano hello.txt")
        awaitCondition(4000L) {
            vm.terminalUiState.value.activeTab?.nanoEditor != null
        }
        vm.updateTerminalNanoContent("Line from Nano Termux")
        vm.closeTerminalNano(saveBeforeExit = true)
        awaitCondition(3000L) {
            vm.terminalUiState.value.activeTab?.nanoEditor == null &&
                File(vm.terminalEngine.packageManager.homeDir, "hello.txt").readText() == "Line from Nano Termux"
        }

        // 5. Uninstall optional package
        vm.submitTerminalInput("pkg uninstall cowsay")
        awaitCondition(4000L) {
            !vm.terminalEngine.packageManager.isCommandAvailable("cowsay")
        }

        // 6. Multi-tab open, switch, and close
        val firstTabId = vm.terminalUiState.value.activeTabId
        vm.openTerminalTab(com.example.model.TerminalProfile.ANDROID_SH)
        assertEquals(2, vm.terminalUiState.value.tabs.size)
        val secondTabId = vm.terminalUiState.value.activeTabId
        assertFalse(firstTabId == secondTabId)

        vm.selectTerminalTab(firstTabId)
        assertEquals(firstTabId, vm.terminalUiState.value.activeTabId)

        vm.closeTerminalTab(secondTabId)
        assertEquals(1, vm.terminalUiState.value.tabs.size)
    }

    @Test
    fun `pro desktop overhaul supports 2d icon placement, batch desktop ops, theme toggle, sticky notes, focus, notepad tabs, and code editor`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DeskDroidViewModel(app)

        // 1. Dark & Light Win11 Mica theme switching
        assertTrue(vm.preferences.value.isDarkTheme)
        vm.setIsDarkTheme(false)
        awaitCondition { !vm.preferences.value.isDarkTheme }
        vm.setIsDarkTheme(true)
        awaitCondition { vm.preferences.value.isDarkTheme }

        // 2. Free 2D Desktop Icon Placement & Swap
        val initialSlots = mapOf(
            "pc" to com.example.model.DesktopGridSlot(0, 0),
            "terminal" to com.example.model.DesktopGridSlot(0, 1)
        )
        vm.placeDesktopIconAtSlot("pc", 3, 2, initialSlots)
        awaitCondition {
            !vm.preferences.value.autoArrangeDesktopIcons &&
                vm.preferences.value.desktopIconGridPositions["pc"] == com.example.model.DesktopGridSlot(3, 2)
        }
        vm.swapDesktopIconSlots(
            "pc",
            "terminal",
            vm.preferences.value.desktopIconGridPositions
        )
        awaitCondition {
            vm.preferences.value.desktopIconGridPositions["pc"] == com.example.model.DesktopGridSlot(0, 1) &&
                vm.preferences.value.desktopIconGridPositions["terminal"] == com.example.model.DesktopGridSlot(3, 2)
        }

        // 3. Batch Copy & Compress to ZIP -> Move to Desktop
        val testDir = File(app.filesDir, "batch_pro_src").apply { mkdirs() }
        val fileA = File(testDir, "note_a.txt").apply { writeText("Alpha") }
        val fileB = File(testDir, "note_b.txt").apply { writeText("Beta") }
        vm.copyPathsToDesktop(listOf(fileA.absolutePath, fileB.absolutePath))
        awaitCondition {
            vm.desktopFiles.value.any { it.name == "note_a.txt" } &&
                vm.desktopFiles.value.any { it.name == "note_b.txt" }
        }
        val desktopNotePaths = vm.desktopFiles.value
            .filter { it.name == "note_a.txt" || it.name == "note_b.txt" }
            .map { it.path }
        val desktopDirPath = File(desktopNotePaths.first()).parent!!
        vm.compressPathsToZip(desktopNotePaths, desktopDirPath)
        awaitCondition {
            vm.desktopFiles.value.any { it.name.endsWith(".zip") }
        }

        // 4. Multi-tab Notepad & DeskCode Editor
        val initialNoteTabs = vm.notepadTabs.value.size
        vm.addNotepadTab()
        assertEquals(initialNoteTabs + 1, vm.notepadTabs.value.size)

        vm.addNewCodeTab("demo.py")
        val codeTab = vm.codeEditorTabs.value.last()
        vm.updateCodeTabContent(codeTab.id, "print('DeskDroid Pro')")
        vm.saveCodeTab(codeTab.id, "demo.py")
        awaitCondition {
            val savedPath = vm.codeEditorTabs.value.firstOrNull { it.id == codeTab.id }?.filePath
            savedPath != null && File(savedPath).exists()
        }

        // 5. Sticky Notes & Focus Tasks / Sessions
        vm.addStickyNote(
            title = "Build Check",
            content = "Verify release build",
            color = com.example.model.StickyNoteColor.MINT
        )
        awaitCondition { vm.preferences.value.stickyNotes.any { it.title == "Build Check" } }
        val sticky = vm.preferences.value.stickyNotes.first { it.title == "Build Check" }
        vm.togglePinStickyNote(sticky.id)
        awaitCondition {
            vm.preferences.value.stickyNotes.any { it.id == sticky.id && it.isPinnedToDesktop }
        }

        vm.addFocusTask("Polish Win11 Shell")
        awaitCondition { vm.preferences.value.focusTasks.any { it.title == "Polish Win11 Shell" } }
        vm.recordFocusSessionCompleted()
        awaitCondition { vm.preferences.value.focusCompletedToday >= 1 }
    }

    @Test
    fun `room database persists settings, tabs, terminal sessions, and history across viewmodel recreation`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm1 = DeskDroidViewModel(app)

        assertEquals(10.5f, com.example.model.TerminalUiState().fontSizeSp, 0.01f)
        assertEquals(10.5f, DesktopPreferencesState().terminalFontSizeSp, 0.01f)

        vm1.setPcUserName("Sakib Workstation")
        vm1.addNotepadTab()
        vm1.updateNotepadText("Persisted via Room SQLite")

        vm1.addNewCodeTab("persist_test.kt")
        val codeTabId = vm1.codeEditorTabs.value.last().id
        vm1.updateCodeTabContent(codeTabId, "fun main() = println(\"Room\")")

        vm1.ensureTerminalBootstrapped(forceReset = true)
        awaitCondition(5000L) {
            vm1.terminalUiState.value.bootstrapStatus == com.example.model.TerminalBootstrapStatus.READY
        }
        vm1.adjustTerminalFontSize(-1.0f)
        vm1.submitTerminalInput("echo ROOM_PERSIST_OK")
        awaitCondition(4000L) {
            val tab = vm1.terminalUiState.value.activeTab
            tab != null && !tab.isRunningProcess &&
                tab.lines.any { it.rawText.trim() == "ROOM_PERSIST_OK" }
        }
        // Allow debounced Room writes to commit before creating a fresh ViewModel instance
        shadowOf(Looper.getMainLooper()).idleFor(600, TimeUnit.MILLISECONDS)
        Thread.sleep(250)

        val vm2 = DeskDroidViewModel(app)
        awaitCondition(4000L) {
            vm2.preferences.value.pcUserName == "Sakib Workstation" &&
                vm2.notepadTabs.value.any { it.content == "Persisted via Room SQLite" } &&
                vm2.codeEditorTabs.value.any { it.title == "persist_test.kt" && it.content.contains("println(\"Room\")") } &&
                kotlin.math.abs(vm2.terminalUiState.value.fontSizeSp - 9.5f) < 0.05f &&
                vm2.terminalUiState.value.tabs.any { tab ->
                    tab.lines.any { it.rawText.trim() == "ROOM_PERSIST_OK" } &&
                        tab.commandHistory.contains("echo ROOM_PERSIST_OK")
                }
        }
    }

    @Test
    fun `startup skips multi-permission blast and skips storage oobe once user taps skip`() {
        val defaults = DesktopPreferencesState()
        assertFalse(defaults.requireMandatoryLockGate)
        assertFalse(defaults.hasCompletedStorageOobe)

        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm1 = DeskDroidViewModel(app)

        // Advance past 1200ms boot splash -> without storage permission & not yet skipped, lands on OOBE_SETUP
        shadowOf(Looper.getMainLooper()).idleFor(1500, TimeUnit.MILLISECONDS)
        awaitCondition(3000L) { vm1.sessionPhase.value != DesktopSessionPhase.BOOTING }

        vm1.skipStorageOobe()
        awaitCondition(3000L) {
            vm1.preferences.value.hasCompletedStorageOobe &&
                vm1.sessionPhase.value == DesktopSessionPhase.SIGN_IN
        }

        // Next cold launch skips OOBE directly into SIGN_IN even without camera/mic/location/storage
        val vm2 = DeskDroidViewModel(app)
        shadowOf(Looper.getMainLooper()).idleFor(1500, TimeUnit.MILLISECONDS)
        awaitCondition(3000L) { vm2.sessionPhase.value == DesktopSessionPhase.SIGN_IN }
    }

    @Test
    fun `this pc defaults to home view, hides dotfiles by default, persists view settings, and batch moves or copies files`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm1 = DeskDroidViewModel(app)

        // 1. Default Explorer tab opens cleanly on "This PC"
        val firstTab = vm1.explorerTabs.value.firstOrNull()
        assertTrue(firstTab != null && firstTab.showThisPcHome && firstTab.title == "This PC")

        // 2. Hidden files are excluded by default, shown when toggled, and View/Hidden settings persist in Room
        val testRoot = File(app.filesDir, "this_pc_vis_test").apply {
            deleteRecursively()
            mkdirs()
        }
        val visibleFile = File(testRoot, "Report.txt").apply { writeText("Visible") }
        val hiddenFile = File(testRoot, ".secret_cache").apply { writeText("Hidden") }
        val destFolder = File(testRoot, "ArchiveDest").apply { mkdirs() }

        vm1.loadDirectory(testRoot.absolutePath)
        awaitCondition(3000L) {
            vm1.currentDirectory.value == testRoot.absolutePath &&
                vm1.files.value.any { it.name == "Report.txt" }
        }
        assertFalse(vm1.files.value.any { it.name == ".secret_cache" })

        vm1.setExplorerShowHidden(true)
        vm1.setExplorerViewMode(com.example.model.ExplorerViewMode.TILES)
        awaitCondition(3000L) {
            vm1.preferences.value.explorerShowHidden &&
                vm1.preferences.value.explorerViewMode == com.example.model.ExplorerViewMode.TILES &&
                vm1.files.value.any { it.name == ".secret_cache" }
        }

        // Batch copy then batch move into ArchiveDest
        val copySrc = File(testRoot, "SlideDeck.txt").apply { writeText("Deck") }
        vm1.copyPathsToFolder(listOf(visibleFile.absolutePath, copySrc.absolutePath), destFolder.absolutePath)
        awaitCondition(3000L) {
            File(destFolder, "Report.txt").exists() && File(destFolder, "SlideDeck.txt").exists()
        }

        val moveTargetDir = File(testRoot, "MovedDest").apply { mkdirs() }
        vm1.updateSelectedExplorerPaths(setOf(visibleFile.absolutePath, copySrc.absolutePath))
        vm1.movePathsToFolder(listOf(visibleFile.absolutePath, copySrc.absolutePath), moveTargetDir.absolutePath)
        awaitCondition(3000L) {
            File(moveTargetDir, "Report.txt").exists() &&
                File(moveTargetDir, "SlideDeck.txt").exists() &&
                !visibleFile.exists() &&
                !copySrc.exists() &&
                vm1.selectedExplorerPaths.value.isEmpty()
        }

        shadowOf(Looper.getMainLooper()).idleFor(600, TimeUnit.MILLISECONDS)
        Thread.sleep(200)

        val vm2 = DeskDroidViewModel(app)
        awaitCondition(3000L) {
            vm2.preferences.value.explorerShowHidden &&
                vm2.preferences.value.explorerViewMode == com.example.model.ExplorerViewMode.TILES
        }
        assertTrue(hiddenFile.exists())
    }

    @Test
    fun `virtual mouse left drag starts explorer marquee on unselected items and yields on already selected items`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dummyView = View(context).apply { layout(0, 0, 1080, 1920) }
        val mouse = VirtualMouseController()
        mouse.updateScreenSize(1080f, 1920f)

        val winRect = Rect(60f, 80f, 960f, 1000f)
        val contentRect = Rect(220f, 180f, 940f, 960f)
        mouse.registerWindowRegion(
            50,
            winRect,
            RightClickTarget.WindowFrame("win_files", DesktopAppType.FILE_EXPLORER, "This PC")
        )
        mouse.explorerContentBounds = contentRect

        val unselectedNode = com.example.model.FileItemNode(
            name = "Photo.jpg",
            path = "/storage/emulated/0/Photo.jpg",
            isDirectory = false,
            sizeBytes = 1024L,
            lastModified = 1L,
            extension = "jpg",
            category = com.example.model.FileMimeCategory.IMAGE
        )
        val selectedNode = com.example.model.FileItemNode(
            name = "Notes.txt",
            path = "/storage/emulated/0/Notes.txt",
            isDirectory = false,
            sizeBytes = 512L,
            lastModified = 1L,
            extension = "txt",
            category = com.example.model.FileMimeCategory.TEXT
        )
        mouse.registerFileExplorerItemRegion(Rect(240f, 200f, 900f, 260f), unselectedNode)
        mouse.registerFileExplorerItemRegion(Rect(240f, 280f, 900f, 340f), selectedNode)
        mouse.selectedFileExplorerPaths = setOf(selectedNode.path)

        // 1. Pressing & dragging >= 12px over an UNSELECTED item starts Explorer marquee selection
        mouse.snapCursorTo(Offset(350f, 230f))
        mouse.beginLeftPress(dummyView)
        assertTrue(mouse.isExplorerMarqueeActive)
        assertEquals(null, mouse.explorerMarqueeRect)

        mouse.moveBy(Offset(140f, 110f), 1f, dummyView)
        assertTrue(mouse.explorerMarqueeRect != null)
        assertTrue(mouse.explorerMarqueeRect!!.width >= 100f)
        mouse.endLeftPress(dummyView)
        assertFalse(mouse.isExplorerMarqueeActive)
        assertEquals(null, mouse.explorerMarqueeRect)

        // 2. Pressing & dragging over an ALREADY SELECTED item does NOT hijack as marquee (allows payload drag)
        mouse.snapCursorTo(Offset(350f, 310f))
        mouse.beginLeftPress(dummyView)
        assertFalse(mouse.isExplorerMarqueeActive)
        mouse.endLeftPress(dummyView)
    }
}

