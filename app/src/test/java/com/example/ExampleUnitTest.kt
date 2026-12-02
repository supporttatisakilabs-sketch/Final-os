package com.example

import android.view.MotionEvent
import android.view.View
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.model.DesktopAppType
import com.example.model.DesktopPreferencesState
import com.example.model.DesktopSessionPhase
import com.example.model.DesktopWindow
import com.example.model.GroupPolicyState
import com.example.model.MouseCursorShape
import com.example.model.RightClickTarget
import com.example.model.RunCommandResolution
import com.example.model.computeShouldShowBootLockGate
import com.example.model.filterWindowsForDesktop
import com.example.model.isDesktopMouseActive
import com.example.model.resolveRunCommand
import com.example.system.ArchiveAndVaultOperations
import com.example.system.SyntheticTouchSpec
import com.example.system.TouchDispatchScheduler
import com.example.system.VirtualMouseController
import com.example.system.Win11SoundKind
import com.example.system.Win11SoundSynthesizer
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class RecordingTouchScheduler : TouchDispatchScheduler {
    override val acceptsNullTargetInTests: Boolean = true

    data class ScheduledItem(val runAtDelayMs: Long, val block: () -> Unit)

    val queue = mutableListOf<ScheduledItem>()
    val dispatched = mutableListOf<SyntheticTouchSpec>()

    override fun postDelayed(delayMs: Long, block: () -> Unit) {
        queue.add(ScheduledItem(delayMs, block))
    }

    override fun cancelPending() {
        queue.clear()
    }

    override fun dispatchTouch(targetView: View?, spec: SyntheticTouchSpec): Boolean {
        dispatched.add(spec)
        return true
    }

    fun flushAll() {
        // Execute in scheduled delay order to simulate Main Looper execution
        while (queue.isNotEmpty()) {
            val next = queue.minByOrNull { it.runAtDelayMs } ?: break
            queue.remove(next)
            next.block()
        }
    }
}

class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun preferences_defaults_allow_hybrid_touch_and_snap_to_default() {
        val defaults = DesktopPreferencesState()
        assertFalse(defaults.strictMouseOnlyMode)
        assertTrue(defaults.snapCursorToDefaultButton)
        assertFalse(defaults.showPointerTrails)
        assertTrue(defaults.isFloatingMouseVisible)
    }

    @Test
    fun mouse_activation_gate_only_allows_unlocked_desktop_home() {
        assertFalse(
            isDesktopMouseActive(
                isFloatingMouseVisible = true,
                sessionPhase = DesktopSessionPhase.BOOTING,
                shouldShowBootLockGate = false,
                isShuttingDown = false,
                isShutdownInProgress = false
            )
        )
        assertFalse(
            isDesktopMouseActive(
                isFloatingMouseVisible = true,
                sessionPhase = DesktopSessionPhase.OOBE_SETUP,
                shouldShowBootLockGate = false,
                isShuttingDown = false,
                isShutdownInProgress = false
            )
        )
        assertFalse(
            isDesktopMouseActive(
                isFloatingMouseVisible = true,
                sessionPhase = DesktopSessionPhase.SIGN_IN,
                shouldShowBootLockGate = false,
                isShuttingDown = false,
                isShutdownInProgress = false
            )
        )

        val gateActiveOnDesktop = computeShouldShowBootLockGate(
            requireMandatoryLockGate = true,
            isDefaultLauncher = false,
            isInLockTaskMode = false,
            isShuttingDown = false,
            isShutdownInProgress = false,
            sessionPhase = DesktopSessionPhase.DESKTOP
        )
        assertTrue(gateActiveOnDesktop)
        assertFalse(
            isDesktopMouseActive(
                isFloatingMouseVisible = true,
                sessionPhase = DesktopSessionPhase.DESKTOP,
                shouldShowBootLockGate = gateActiveOnDesktop,
                isShuttingDown = false,
                isShutdownInProgress = false
            )
        )

        assertTrue(
            isDesktopMouseActive(
                isFloatingMouseVisible = true,
                sessionPhase = DesktopSessionPhase.DESKTOP,
                shouldShowBootLockGate = false,
                isShuttingDown = false,
                isShutdownInProgress = false
            )
        )
        assertFalse(
            isDesktopMouseActive(
                isFloatingMouseVisible = true,
                sessionPhase = DesktopSessionPhase.DESKTOP,
                shouldShowBootLockGate = false,
                isShuttingDown = true,
                isShutdownInProgress = false
            )
        )
    }

    @Test
    fun virtual_mouse_schedules_non_reentrant_clicks_double_clicks_drags_and_reset() {
        var fakeTimeMs = 1000L
        val scheduler = RecordingTouchScheduler()
        val mouse = VirtualMouseController(
            uptimeClock = { fakeTimeMs },
            customTouchScheduler = scheduler
        )
        mouse.updateScreenSize(1080f, 1920f)
        mouse.snapCursorTo(Offset(320f, 480f))

        // 1. Single left-click must enqueue async (not synchronous re-entrant!) and maintain DOWN -> UP timing
        mouse.performLeftClick(null)
        assertTrue(scheduler.dispatched.isEmpty())
        assertEquals(2, scheduler.queue.size)
        scheduler.flushAll()

        assertEquals(2, scheduler.dispatched.size)
        assertEquals(MotionEvent.ACTION_DOWN, scheduler.dispatched[0].action)
        assertEquals(MotionEvent.ACTION_UP, scheduler.dispatched[1].action)
        assertEquals(scheduler.dispatched[0].downTimeMs, scheduler.dispatched[1].downTimeMs)
        assertTrue(scheduler.dispatched[1].eventTimeMs >= scheduler.dispatched[0].downTimeMs + 18L)

        // 2. Double-click must schedule 4 strictly ordered non-overlapping pulses: DOWN -> UP -> DOWN -> UP
        scheduler.dispatched.clear()
        fakeTimeMs = 2000L
        mouse.performDoubleClick(null)
        scheduler.flushAll()
        assertEquals(4, scheduler.dispatched.size)
        assertEquals(
            listOf(
                MotionEvent.ACTION_DOWN,
                MotionEvent.ACTION_UP,
                MotionEvent.ACTION_DOWN,
                MotionEvent.ACTION_UP
            ),
            scheduler.dispatched.map { it.action }
        )
        assertTrue(scheduler.dispatched[2].downTimeMs > scheduler.dispatched[1].eventTimeMs)

        // 3. Left paddle hold + simultaneous sensor movement over a window sends DOWN -> MOVE -> UP on same downTime
        scheduler.dispatched.clear()
        fakeTimeMs = 3000L
        mouse.registerWindowRegion(
            1,
            Rect(200f, 300f, 800f, 900f),
            RightClickTarget.WindowFrame("w_drag", DesktopAppType.NOTEPAD, "Notepad")
        )
        mouse.beginLeftPress(null)
        fakeTimeMs = 3015L
        mouse.moveBy(Offset(45f, 30f), 1.0f, null)
        fakeTimeMs = 3050L
        mouse.endLeftPress(null)
        scheduler.flushAll()

        assertEquals(
            listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE, MotionEvent.ACTION_UP),
            scheduler.dispatched.map { it.action }
        )
        val dragDown = scheduler.dispatched[0].downTimeMs
        assertTrue(scheduler.dispatched.all { it.downTimeMs == dragDown })
        assertEquals(Offset(365f, 510f), scheduler.dispatched[1].windowPos)

        // 3b. Left paddle hold + movement on empty desktop wallpaper activates smooth marquee box selection
        mouse.unregisterWindowRegion("w_drag")
        mouse.snapCursorTo(Offset(150f, 200f))
        mouse.beginLeftPress(null)
        assertTrue(mouse.isDesktopMarqueeActive)
        mouse.moveBy(Offset(120f, 90f), 1.0f, null)
        val marquee = mouse.marqueeSelectionRect
        assertNotNull(marquee)
        assertEquals(120f, marquee!!.width, 0.1f)
        assertEquals(90f, marquee.height, 0.1f)
        mouse.endLeftPress(null)
        assertFalse(mouse.isDesktopMarqueeActive)

        // 4. Reset overlay interaction clears held state, trackpad bounds, and emits ACTION_CANCEL cleanly
        scheduler.dispatched.clear()
        fakeTimeMs = 4000L
        mouse.isMouseOverlayInteractive = true
        mouse.updateTrackpadBounds(Rect(700f, 1200f, 950f, 1650f))
        mouse.snapCursorTo(Offset(200f, 200f))
        mouse.beginLeftPress(null)
        scheduler.flushAll()
        scheduler.dispatched.clear()

        mouse.resetOverlayInteraction(null)
        scheduler.flushAll()
        assertFalse(mouse.isLeftButtonHeld)
        assertFalse(mouse.isMouseOverlayInteractive)
        assertEquals(Rect.Zero, mouse.trackpadBounds)
        assertEquals(listOf(MotionEvent.ACTION_CANCEL), scheduler.dispatched.map { it.action })
    }

    @Test
    fun virtual_mouse_resolves_targets_trails_and_middle_click_without_android_runtime() {
        var fakeTimeMs = 1000L
        val mouse = VirtualMouseController(
            uptimeClock = { fakeTimeMs += 50L; fakeTimeMs },
            customTouchScheduler = RecordingTouchScheduler()
        )
        mouse.updateScreenSize(1080f, 1920f)

        val browserWin = RightClickTarget.WindowFrame("w_browser", DesktopAppType.BROWSER, "Microsoft Edge")
        mouse.registerWindowRegion(10, Rect(40f, 40f, 960f, 900f), browserWin)
        mouse.registerBrowserContentRegion("w_browser", Rect(40f, 160f, 960f, 900f))

        var tabClosed = false
        mouse.registerBrowserTabRegion("tab1", Rect(50f, 70f, 200f, 120f)) {
            tabClosed = true
        }

        // Middle click over Edge tab closes the tab instead of entering auto-scroll
        mouse.snapCursorTo(Offset(100f, 95f))
        mouse.performMiddleClick(null)
        assertTrue(tabClosed)
        assertFalse(mouse.isAutoScrollMode)

        // Right-click over Edge WebView area resolves to BrowserPage
        mouse.snapCursorTo(Offset(300f, 450f))
        assertEquals(RightClickTarget.BrowserPage("w_browser", "Microsoft Edge"), mouse.resolveRightClickTarget())

        // Right-click over Taskbar empty space resolves to TaskbarArea
        mouse.updateTaskbarAreaBounds(Rect(0f, 1820f, 1080f, 1920f))
        mouse.snapCursorTo(Offset(180f, 1860f))
        assertEquals(RightClickTarget.TaskbarArea, mouse.resolveRightClickTarget())

        // Middle click over Taskbar window pill invokes callback
        var middleWinId: String? = null
        mouse.onMiddleClickTaskbarWindow = { middleWinId = it.id }
        mouse.registerTaskbarWindowRegion(Rect(400f, 1825f, 460f, 1915f), DesktopWindow(id = "w_term", appType = DesktopAppType.TERMINAL))
        mouse.snapCursorTo(Offset(430f, 1870f))
        assertEquals(MouseCursorShape.HAND, mouse.cursorShape)
        mouse.performMiddleClick(null)
        assertEquals("w_term", middleWinId)
        assertFalse(mouse.isAutoScrollMode)

        // Pointer trails accumulate when enabled & clear cleanly
        mouse.showPointerTrailsEnabled = true
        mouse.moveBy(Offset(20f, 10f), 1f, null)
        mouse.moveBy(Offset(20f, 10f), 1f, null)
        assertTrue(mouse.cursorTrailPoints.isNotEmpty())
        mouse.clearCursorTrails()
        assertTrue(mouse.cursorTrailPoints.isEmpty())

        // Explorer marquee box select & edge auto-scroll
        mouse.explorerContentBounds = Rect(100f, 200f, 800f, 700f)
        mouse.registerWindowRegion(
            20,
            Rect(100f, 150f, 800f, 700f),
            RightClickTarget.WindowFrame("w_exp", DesktopAppType.FILE_EXPLORER, "File Explorer")
        )
        mouse.snapCursorTo(Offset(300f, 350f))
        mouse.beginLeftPress(null)
        assertTrue(mouse.isExplorerMarqueeActive)
        mouse.moveBy(Offset(0f, 335f), 1f, null) // near bottom edge -> positive auto-scroll
        assertTrue(mouse.explorerAutoScrollDelta > 0f)
        mouse.endLeftPress(null)
        assertFalse(mouse.isExplorerMarqueeActive)
        assertEquals(0f, mouse.explorerAutoScrollDelta, 0.01f)

        // Right-click over Start button bounds takes priority over TaskbarArea for Win+X Quick Link menu
        mouse.updateStartButtonBounds(Rect(360f, 1825f, 405f, 1915f))
        mouse.snapCursorTo(Offset(380f, 1870f))
        assertEquals(RightClickTarget.StartButton, mouse.resolveRightClickTarget())
    }

    @Test
    fun win11_pro_run_command_and_virtual_desktop_filtering_work() {
        assertEquals(
            RunCommandResolution.OpenApp(DesktopAppType.TERMINAL),
            resolveRunCommand("cmd")
        )
        assertEquals(
            RunCommandResolution.OpenApp(DesktopAppType.GROUP_POLICY),
            resolveRunCommand("gpedit.msc")
        )
        assertEquals(
            RunCommandResolution.OpenApp(DesktopAppType.BITLOCKER_VAULT),
            resolveRunCommand("bitlocker")
        )
        assertEquals(
            RunCommandResolution.OpenApp(DesktopAppType.SNIPPING_TOOL),
            resolveRunCommand("snippingtool")
        )
        assertEquals(
            RunCommandResolution.OpenApp(DesktopAppType.SETTINGS, settingsTabIndex = 3),
            resolveRunCommand("ms-settings:personalization")
        )
        val urlRes = resolveRunCommand("https://example.com")
        assertTrue(urlRes is RunCommandResolution.OpenUrl)
        assertEquals(
            RunCommandResolution.Unknown("foobar_unknown"),
            resolveRunCommand("foobar_unknown")
        )

        val d1Win = DesktopWindow(id = "w1", appType = DesktopAppType.NOTEPAD, desktopIndex = 1)
        val d2Win = DesktopWindow(id = "w2", appType = DesktopAppType.BROWSER, desktopIndex = 2)
        val pinnedWin = DesktopWindow(id = "w3", appType = DesktopAppType.TASK_MANAGER, desktopIndex = 0)
        val all = listOf(d1Win, d2Win, pinnedWin)

        assertEquals(listOf(d1Win, pinnedWin), filterWindowsForDesktop(all, 1))
        assertEquals(listOf(d2Win, pinnedWin), filterWindowsForDesktop(all, 2))
    }

    @Test
    fun archive_zip_and_bitlocker_aes_gcm_vault_roundtrip_work() {
        val tempRoot = Files.createTempDirectory("deskdroid_pro_test").toFile()
        try {
            val sampleFolder = File(tempRoot, "ProjectDocs").apply { mkdirs() }
            val secretFile = File(sampleFolder, "secret.txt")
            val secretBody = "Windows 11 Pro Enterprise Secret Payload 2026"
            secretFile.writeText(secretBody)

            // 1. ZIP compression & extraction roundtrip
            val outZip = File(tempRoot, "ProjectDocs.zip")
            val zipResult = ArchiveAndVaultOperations.compressToZip(sampleFolder, outZip)
            assertTrue(zipResult.isSuccess)
            val zipFile = zipResult.getOrNull()
            assertNotNull(zipFile)
            assertTrue(zipFile!!.exists() && zipFile.name.endsWith(".zip"))

            sampleFolder.deleteRecursively()
            assertFalse(sampleFolder.exists())

            val extractResult = ArchiveAndVaultOperations.extractZipArchive(zipFile, tempRoot)
            assertTrue(extractResult.isSuccess)
            val extractedFile = File(extractResult.getOrNull()!!, "ProjectDocs/secret.txt")
            assertTrue(extractedFile.exists())
            assertEquals(secretBody, extractedFile.readText())

            // 2. BitLocker AES-256-GCM lock, wrong-PIN rejection, and unlock roundtrip
            val vaultDir = File(tempRoot, ".vault").apply { mkdirs() }
            val lockTarget = File(tempRoot, "passport.txt").apply { writeText("TOP-SECRET-DATA") }
            val lockRes = ArchiveAndVaultOperations.lockFileToVault(lockTarget, vaultDir, "4321")
            assertTrue(lockRes.isSuccess)
            assertFalse(lockTarget.exists())

            val entry = lockRes.getOrThrow()
            val entries = ArchiveAndVaultOperations.listVaultEntries(vaultDir)
            assertEquals(1, entries.size)
            assertEquals("passport.txt", entries[0].originalName)

            val wrongPinRes = ArchiveAndVaultOperations.unlockFileFromVault(entry, vaultDir, "0000", tempRoot)
            assertTrue(wrongPinRes.isFailure)

            val okUnlockRes = ArchiveAndVaultOperations.unlockFileFromVault(entry, vaultDir, "4321", tempRoot)
            assertTrue(okUnlockRes.isSuccess)
            val restored = okUnlockRes.getOrThrow()
            assertTrue(restored.exists())
            assertEquals("TOP-SECRET-DATA", restored.readText())
            assertTrue(ArchiveAndVaultOperations.listVaultEntries(vaultDir).isEmpty())
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun sound_synthesizer_and_group_policy_defaults_are_valid() {
        val prefs = DesktopPreferencesState()
        assertTrue(prefs.showBatteryPercentage)
        assertTrue(prefs.enableWin11Sounds)
        assertEquals(GroupPolicyState(), prefs.groupPolicy)

        Win11SoundKind.entries.forEach { kind ->
            val pcm = Win11SoundSynthesizer.synthesizeToneSamples(kind)
            assertTrue("Sound $kind must synthesize non-empty PCM", pcm.size > 500)
        }
    }

    @Test
    fun ansi_parser_parses_16_256_rgb_colors_urls_and_carriage_returns() {
        val styled = com.example.system.terminal.AnsiParser.parseLine(
            "\u001B[1;92mOK\u001B[0m \u001B[38;5;45mCyan256\u001B[0m \u001B[38;2;255;120;10mRGB\u001B[0m https://wiki.termux.com"
        )
        assertEquals("OK Cyan256 RGB https://wiki.termux.com", styled.rawText)
        val okSpan = styled.spans.first { it.text == "OK" }
        assertTrue(okSpan.isBold)
        assertEquals(0xFF16C60CL, okSpan.fgColorArgb)

        val rgbSpan = styled.spans.first { it.text == "RGB" }
        assertEquals(0xFFFF780AL, rgbSpan.fgColorArgb)

        val urlSpan = styled.spans.first { it.linkUrl != null }
        assertEquals("https://wiki.termux.com", urlSpan.linkUrl)
        assertTrue(urlSpan.isUnderline)

        val progress = com.example.system.terminal.AnsiParser.parseLine("10%\r50%\r100% Done")
        assertEquals("100% Done", progress.rawText)
    }
}
