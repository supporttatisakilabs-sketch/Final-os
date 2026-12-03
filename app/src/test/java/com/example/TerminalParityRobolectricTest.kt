package com.example

import android.app.Application
import android.os.Looper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.DeskDroidDatabase
import com.example.data.db.TermuxDatabaseStore
import com.example.model.TerminalBootstrapStatus
import com.example.system.terminal.TermuxNativeRuntime
import com.example.viewmodel.DeskDroidViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TerminalParityRobolectricTest {

    private fun awaitCondition(timeoutMs: Long = 5000L, debugInfo: (() -> String)? = null, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idleFor(40, TimeUnit.MILLISECONDS)
            if (predicate()) return
            Thread.sleep(20)
        }
        shadowOf(Looper.getMainLooper()).idleFor(100, TimeUnit.MILLISECONDS)
        val extra = debugInfo?.invoke()?.let { " | $it" }.orEmpty()
        assertTrue("Condition was not satisfied within ${timeoutMs}ms$extra", predicate())
    }

    @Test
    fun `room v2 persists env vars, aliases, installed packages, and history across fresh viewmodels`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm1 = DeskDroidViewModel(app)
        vm1.ensureTerminalBootstrapped(forceReset = true)
        awaitCondition { vm1.terminalUiState.value.bootstrapStatus == TerminalBootstrapStatus.READY }

        vm1.submitTerminalInput("export MY_ROOM_VAR=deskdroid_v2 && alias greet='echo HelloRoom' && pkg install -y jq")
        awaitCondition {
            val tab = vm1.terminalUiState.value.activeTab
            tab != null && !tab.isRunningProcess &&
                vm1.terminalUiState.value.persistedEnvVars["MY_ROOM_VAR"] == "deskdroid_v2" &&
                vm1.terminalUiState.value.persistedAliases["greet"] == "echo HelloRoom" &&
                vm1.terminalEngine.packageManager.isCommandAvailable("jq")
        }

        // Open a second ViewModel pointing to the exact same Room database
        val vm2 = DeskDroidViewModel(app)
        vm2.ensureTerminalBootstrapped(forceReset = false)
        awaitCondition { vm2.terminalUiState.value.bootstrapStatus == TerminalBootstrapStatus.READY }

        assertEquals("deskdroid_v2", vm2.terminalUiState.value.persistedEnvVars["MY_ROOM_VAR"])
        assertEquals("echo HelloRoom", vm2.terminalUiState.value.persistedAliases["greet"])
        assertTrue(vm2.terminalEngine.packageManager.isCommandAvailable("jq"))

        // Run persisted alias + persisted env var in the fresh ViewModel
        vm2.submitTerminalInput("greet && echo \$MY_ROOM_VAR")
        awaitCondition {
            val tab = vm2.terminalUiState.value.activeTab
            tab != null && !tab.isRunningProcess &&
                tab.lines.any { it.rawText.trim() == "HelloRoom" } &&
                tab.lines.any { it.rawText.trim() == "deskdroid_v2" }
        }
    }

    @Test
    fun `room migration 1 to 2 preserves v1 terminal history rows`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val dbName = "migration_verify_test.db"
        app.deleteDatabase(dbName)

        val factory = FrameworkSQLiteOpenHelperFactory()
        val helper = factory.create(
            SupportSQLiteOpenHelper.Configuration.builder(app)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `terminal_tabs` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `profileName` TEXT NOT NULL, `cwd` TEXT NOT NULL, `displayCwd` TEXT NOT NULL, `promptLabel` TEXT NOT NULL, `serializedLines` TEXT NOT NULL, `sortOrder` INTEGER NOT NULL, `isActive` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                        )
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `terminal_history` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `command` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)"
                        )
                        db.execSQL("INSERT INTO `terminal_history` (`command`, `createdAt`) VALUES ('pkg install python', 123456)")
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )
        val rawDb = helper.writableDatabase
        DeskDroidDatabase.MIGRATION_1_2.migrate(rawDb)

        val cursor = rawDb.query("SELECT command FROM terminal_history")
        assertTrue(cursor.moveToFirst())
        assertEquals("pkg install python", cursor.getString(0))
        cursor.close()

        val tableCheck = rawDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name='termux_packages'")
        assertTrue(tableCheck.moveToFirst())
        tableCheck.close()
        rawDb.close()
        app.deleteDatabase(dbName)
    }

    @Test
    fun `parses real Debian Packages RFC822 index and unpacks real ar + data tar gz deb`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val store = TermuxDatabaseStore(app)
        val vm = DeskDroidViewModel(app)
        val samplePackagesIndex = """
            Package: ripgrep
            Architecture: aarch64
            Installed-Size: 4096
            Version: 14.1.0
            Depends: libgcc
            Provides: rg
            Filename: pool/main/r/ripgrep/ripgrep_14.1.0_aarch64.deb
            Size: 1200000
            SHA256: abcdef123456
            Section: utils
            Homepage: https://github.com/BurntSushi/ripgrep
            Description: Fast line-oriented search tool
             Written in Rust.
            
            Package: fzf
            Architecture: aarch64
            Version: 0.53.0
            Filename: pool/main/f/fzf/fzf_0.53.0_aarch64.deb
            Size: 900000
            Section: utils
            Description: Command-line fuzzy finder
        """.trimIndent()

        val parsed = vm.terminalEngine.packageManager.parsePackagesIndexStream(
            ByteArrayInputStream(samplePackagesIndex.toByteArray(StandardCharsets.UTF_8)),
            "https://packages.termux.org/apt/termux-main"
        )
        assertEquals(2, parsed.size)
        assertEquals("ripgrep", parsed[0].name)
        assertEquals("14.1.0", parsed[0].version)
        assertEquals(listOf("libgcc"), parsed[0].dependencies)
        assertEquals("pool/main/r/ripgrep/ripgrep_14.1.0_aarch64.deb", parsed[0].filenameUrl)
        assertEquals("abcdef123456", parsed[0].sha256)

        // Build a synthetic valid Debian .deb (ar archive containing data.tar.gz)
        val scriptContent = "#!/bin/sh\necho deb_ok\n".toByteArray(StandardCharsets.UTF_8)
        val tarBytes = buildSingleFileTar("./data/data/com.termux/files/usr/bin/hello_deb", scriptContent)
        val tarGzOut = ByteArrayOutputStream()
        GZIPOutputStream(tarGzOut).use { it.write(tarBytes) }
        val debBytes = buildArArchive("data.tar.gz", tarGzOut.toByteArray())

        val testUsr = File(app.filesDir, "deb_extract_test_usr").apply { deleteRecursively(); mkdirs() }
        val (extracted, hasElf) = TermuxNativeRuntime.extractDebIntoUsr(debBytes, testUsr)
        assertFalse(hasElf)
        val extractedScript = File(testUsr, "bin/hello_deb")
        assertTrue("Extracted script must exist", extractedScript.exists())
        assertTrue(extracted.any { it.endsWith("bin/hello_deb") })
        assertTrue(extractedScript.readText().contains("deb_ok"))
        testUsr.deleteRecursively()
        assertTrue(store.hashCode() != 0)
    }

    @Test
    fun `bash scripting, python3 AST, node js, git, sed, awk, jq, and termux-api execute accurately`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DeskDroidViewModel(app)
        vm.ensureTerminalBootstrapped(forceReset = true)
        awaitCondition { vm.terminalUiState.value.bootstrapStatus == TerminalBootstrapStatus.READY }

        // 1. Compound Bash script file with function, if/else, for loop, $(...)
        val home = vm.terminalEngine.packageManager.homeDir
        File(home, "test_loop.sh").writeText(
            """
            greet() {
              echo "hi_${'$'}1"
            }
            for x in alpha beta; do
              if [ "${'$'}x" = "beta" ]; then
                greet "${'$'}x"
              fi
            done
            """.trimIndent() + "\n"
        )
        vm.submitTerminalInput("bash test_loop.sh")
        awaitCondition(
            debugInfo = {
                val st = vm.terminalUiState.value
                val t = st.activeTab
                "status=${st.bootstrapStatus}, tabs=${st.tabs.size}, activeId=${st.activeTabId}, running=${t?.isRunningProcess}, label=${t?.runningCommandLabel}, lines=${t?.lines?.map { it.rawText }}"
            }
        ) {
            val tab = vm.terminalUiState.value.activeTab
            tab != null && !tab.isRunningProcess
        }
        val loopLines = vm.terminalUiState.value.activeTab?.lines?.map { it.rawText }.orEmpty()
        assertTrue("Expected 'hi_beta' in terminal lines, got: $loopLines", loopLines.any { it.trim() == "hi_beta" })

        // 2. Python 3 AST runtime (def + recursion + list comprehension + json)
        File(home, "fib.py").writeText(
            """
            import json
            def fib(n):
                if n <= 1:
                    return n
                return fib(n - 1) + fib(n - 2)
            vals = [fib(i) for i in range(6)]
            print(json.dumps({"fib5": fib(5), "seq": vals}))
            """.trimIndent() + "\n"
        )
        vm.submitTerminalInput("python3 fib.py")
        awaitCondition(debugInfo = { "lines=${vm.terminalUiState.value.activeTab?.lines?.map { it.rawText }}" }) {
            val tab = vm.terminalUiState.value.activeTab
            tab != null && !tab.isRunningProcess &&
                tab.lines.any { it.rawText.replace(" ", "").contains("\"fib5\":5") }
        }

        // 3. Node.js runtime (-e expression)
        vm.submitTerminalInput("node -e \"const a = 6; console.log(a * 7)\"")
        awaitCondition(debugInfo = { "lines=${vm.terminalUiState.value.activeTab?.lines?.map { it.rawText }}" }) {
            val tab = vm.terminalUiState.value.activeTab
            tab != null && !tab.isRunningProcess && tab.lines.any { it.rawText.trim() == "42" }
        }

        // 4. Git workflow (init, add, commit, status, log)
        vm.submitTerminalInput("mkdir -p repo_demo && cd repo_demo && git init && touch readme.md && git add readme.md && git commit -m \"initial commit\" && git log --oneline")
        awaitCondition(debugInfo = { "lines=${vm.terminalUiState.value.activeTab?.lines?.map { it.rawText }}" }) {
            val tab = vm.terminalUiState.value.activeTab
            tab != null && !tab.isRunningProcess && tab.lines.any { it.rawText.contains("initial commit") }
        }

        // 5. sed & awk pipeline
        vm.submitTerminalInput("echo 'apple 10' | sed 's/apple/mango/' | awk '{print \$1\":\"\$2}'")
        awaitCondition(debugInfo = { "lines=${vm.terminalUiState.value.activeTab?.lines?.map { it.rawText }}" }) {
            val tab = vm.terminalUiState.value.activeTab
            tab != null && !tab.isRunningProcess && tab.lines.any { it.rawText.trim() == "mango:10" }
        }

        // 6. Termux-API hardware & clipboard bridge
        vm.submitTerminalInput("termux-clipboard-set DeskDroidToken && termux-clipboard-get && termux-battery-status")
        awaitCondition(debugInfo = { "lines=${vm.terminalUiState.value.activeTab?.lines?.map { it.rawText }}" }) {
            val tab = vm.terminalUiState.value.activeTab
            tab != null && !tab.isRunningProcess &&
                tab.lines.any { it.rawText.contains("DeskDroidToken") } &&
                tab.lines.any { it.rawText.contains("\"percentage\"") }
        }
    }

    @Test
    fun `clean terminal has compact 3-line banner, DeskDroid OS prompt, Yn confirmation, and drawer command`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DeskDroidViewModel(app)
        vm.ensureTerminalBootstrapped(forceReset = true)
        awaitCondition { vm.terminalUiState.value.bootstrapStatus == TerminalBootstrapStatus.READY }

        val initialTab = vm.terminalUiState.value.activeTab!!
        assertTrue("Expected compact 2-3 line banner, got ${initialTab.lines.size}", initialTab.lines.size in 2..3)
        assertTrue("Expected compact hint flag on welcome lines", initialTab.lines.all { it.isCompactHint })
        assertTrue("Expected DeskDroid OS $ prompt, got '${initialTab.promptLabel}'", initialTab.promptLabel.contains("DeskDroid OS") && initialTab.promptLabel.trimEnd().endsWith("$"))

        // pkg install without -y should keep [Y/n] confirmation prompt, then persist in Room DB
        vm.submitTerminalInput("pkg install tree")
        awaitCondition { vm.terminalUiState.value.activeTab?.awaitingStdinPrompt?.contains("[Y/n]") == true }
        vm.submitTerminalInput("y")
        awaitCondition {
            val tab = vm.terminalUiState.value.activeTab
            tab != null && !tab.isRunningProcess &&
                tab.awaitingStdinPrompt == null &&
                vm.terminalEngine.packageManager.isCommandAvailable("tree")
        }

        // 'packages' command opens inspector drawer without needing a top bar
        vm.submitTerminalInput("packages")
        awaitCondition { vm.terminalUiState.value.requestedDrawerTab == "PACKAGES" }
        vm.submitTerminalInput("packages")
        awaitCondition { vm.terminalUiState.value.requestedDrawerTab == null }
    }

    private fun buildSingleFileTar(path: String, content: ByteArray): ByteArray {
        val header = ByteArray(512)
        val nameBytes = path.toByteArray(StandardCharsets.UTF_8)
        System.arraycopy(nameBytes, 0, header, 0, nameBytes.size.coerceAtMost(100))
        "0000755\u0000".toByteArray().copyInto(header, 100)
        "0000000\u0000".toByteArray().copyInto(header, 108)
        "0000000\u0000".toByteArray().copyInto(header, 116)
        val sizeOctal = String.format("%011o\u0000", content.size).toByteArray()
        sizeOctal.copyInto(header, 124)
        "00000000000\u0000".toByteArray().copyInto(header, 136)
        for (i in 148 until 156) header[i] = ' '.code.toByte()
        header[156] = '0'.code.toByte()
        val checksum = header.sumOf { it.toInt() and 0xFF }
        val chkStr = String.format("%06o\u0000 ", checksum).toByteArray()
        chkStr.copyInto(header, 148)

        val out = ByteArrayOutputStream()
        out.write(header)
        out.write(content)
        val pad = (512 - (content.size % 512)) % 512
        if (pad > 0) out.write(ByteArray(pad))
        out.write(ByteArray(1024)) // EOF blocks
        return out.toByteArray()
    }

    private fun buildArArchive(memberName: String, memberData: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write("!<arch>\n".toByteArray(StandardCharsets.US_ASCII))
        val hdr = String.format(
            "%-16s%-12s%-6s%-6s%-8s%-10d`\n",
            memberName,
            "0",
            "0",
            "0",
            "100644",
            memberData.size
        )
        out.write(hdr.toByteArray(StandardCharsets.US_ASCII))
        out.write(memberData)
        if (memberData.size % 2 != 0) out.write('\n'.code)
        return out.toByteArray()
    }
}
