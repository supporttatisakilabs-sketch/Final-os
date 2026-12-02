package com.example.system.terminal

import android.content.Context
import com.example.model.AnsiTerminalLine
import com.example.model.NanoEditorState
import com.example.model.SystemTelemetry
import com.example.model.TerminalBootstrapStatus
import com.example.model.TerminalProfile
import com.example.model.TerminalTabSession
import com.example.model.TerminalUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class TerminalShellEngine(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onDeskDroidBridge: (String) -> List<String>?,
    var onTabsOrOutputChanged: ((List<TerminalTabSession>, String) -> Unit)? = null,
    var onCommandRecorded: ((String) -> Unit)? = null,
    var onFontSizeChanged: ((Float) -> Unit)? = null
) {
    val packageManager = TermuxPackageManager(context)
    private val userspaceTools = UserspaceCliTools(context, packageManager)

    private data class RuntimeSessionData(
        var cwd: File,
        val envVars: MutableMap<String, String>,
        val aliases: MutableMap<String, String>,
        var activeProcess: Process? = null,
        var activeStdin: BufferedWriter? = null,
        var activeJob: Job? = null,
        var pendingConfirmCommand: String? = null
    )

    private val sessionRuntime = ConcurrentHashMap<String, RuntimeSessionData>()

    private val _uiState = MutableStateFlow(TerminalUiState())
    val uiState: StateFlow<TerminalUiState> = _uiState.asStateFlow()

    fun setFontSizeSp(sizeSp: Float) {
        val clamped = sizeSp.coerceIn(8.5f, 18.0f)
        _uiState.update { it.copy(fontSizeSp = clamped) }
    }

    fun restoreSavedSession(
        savedTabs: List<TerminalTabSession>,
        savedActiveTabId: String,
        fontSizeSp: Float
    ) {
        val clampedFont = fontSizeSp.coerceIn(8.5f, 18.0f)
        if (savedTabs.isEmpty()) {
            _uiState.update { it.copy(fontSizeSp = clampedFont) }
            return
        }
        val aliases = loadAliasesFromBashrc()
        savedTabs.forEach { tab ->
            val dir = File(tab.cwd).takeIf { it.exists() && it.isDirectory } ?: packageManager.homeDir.apply { mkdirs() }
            if (!sessionRuntime.containsKey(tab.id)) {
                sessionRuntime[tab.id] = RuntimeSessionData(
                    cwd = dir,
                    envVars = buildDefaultEnvVars(dir),
                    aliases = aliases.toMutableMap()
                )
            }
        }
        val activeId = savedTabs.firstOrNull { it.id == savedActiveTabId }?.id ?: savedTabs.first().id
        _uiState.update {
            it.copy(
                tabs = savedTabs,
                activeTabId = activeId,
                fontSizeSp = clampedFont
            )
        }
    }

    private fun buildDefaultEnvVars(cwd: File): MutableMap<String, String> = linkedMapOf(
        "HOME" to packageManager.homeDir.absolutePath,
        "PREFIX" to packageManager.prefixDir.absolutePath,
        "PATH" to "${packageManager.binDir.absolutePath}:/system/bin:/system/xbin:/vendor/bin",
        "TERM" to "xterm-256color",
        "LANG" to "en_US.UTF-8",
        "USER" to "u0_a104",
        "PWD" to cwd.absolutePath,
        "TMPDIR" to packageManager.tmpDir.absolutePath,
        "SHELL" to "${packageManager.binDir.absolutePath}/bash"
    )

    fun initializeBootstrapIfNeeded(forceReset: Boolean = false) {
        if (!forceReset && _uiState.value.bootstrapStatus == TerminalBootstrapStatus.READY && _uiState.value.tabs.isNotEmpty()) {
            return
        }
        if (_uiState.value.bootstrapStatus == TerminalBootstrapStatus.INITIALIZING) return

        scope.launch {
            _uiState.update {
                it.copy(
                    bootstrapStatus = TerminalBootstrapStatus.INITIALIZING,
                    bootstrapProgress = 0.05f,
                    bootstrapStepLabel = "Initializing Termux environment...",
                    bootstrapError = null
                )
            }
            val result = packageManager.bootstrapIfNeeded(forceReset) { progress, step ->
                _uiState.update {
                    it.copy(bootstrapProgress = progress, bootstrapStepLabel = step)
                }
            }
            result.onSuccess {
                val catalog = packageManager.loadCatalog()
                _uiState.update {
                    it.copy(
                        bootstrapStatus = TerminalBootstrapStatus.READY,
                        bootstrapProgress = 1f,
                        installedPackagesCount = catalog.count { p -> p.isInstalled },
                        availablePackagesCount = catalog.size,
                        repoLastSyncedLabel = packageManager.getLastSyncedLabel()
                    )
                }
                if (_uiState.value.tabs.isEmpty()) {
                    openNewTab(TerminalProfile.TERMUX_BASH)
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        bootstrapStatus = TerminalBootstrapStatus.ERROR,
                        bootstrapError = err.message ?: "Bootstrap initialization failed"
                    )
                }
            }
        }
    }

    fun openNewTab(
        profile: TerminalProfile = TerminalProfile.TERMUX_BASH,
        initialDirPath: String? = null
    ): String {
        val tabId = "term_${UUID.randomUUID().toString().take(8)}"
        val customDir = initialDirPath?.let { File(it) }?.takeIf { it.exists() && it.isDirectory && it.canRead() }
        val startCwd = customDir ?: if (profile == TerminalProfile.ANDROID_SH) {
            packageManager.storageLinkDir.takeIf { it.exists() } ?: packageManager.homeDir
        } else {
            packageManager.homeDir.apply { mkdirs() }
        }
        val env = buildDefaultEnvVars(startCwd)
        val aliases = loadAliasesFromBashrc()
        sessionRuntime[tabId] = RuntimeSessionData(cwd = startCwd, envVars = env, aliases = aliases)

        val banner = buildWelcomeBanner(profile)
        val displayCwd = packageManager.toDisplayCwd(startCwd)
        val tab = TerminalTabSession(
            id = tabId,
            title = customDir?.name?.ifBlank { profile.displayName } ?: profile.displayName,
            profile = profile,
            cwd = startCwd.absolutePath,
            displayCwd = displayCwd,
            promptLabel = buildPromptLabel(profile, displayCwd),
            lines = banner.map { AnsiParser.parseLine(it) },
            commandHistory = _uiState.value.tabs.firstOrNull()?.commandHistory.orEmpty()
        )
        _uiState.update { state ->
            state.copy(tabs = state.tabs + tab, activeTabId = tabId)
        }
        notifyTabsChanged()
        return tabId
    }

    fun selectTab(tabId: String) {
        _uiState.update { it.copy(activeTabId = tabId, autocompleteSuggestions = emptyList()) }
        notifyTabsChanged()
    }

    fun closeTab(tabId: String) {
        interruptActiveProcess(tabId, silent = true)
        sessionRuntime.remove(tabId)
        val remaining = _uiState.value.tabs.filterNot { it.id == tabId }
        if (remaining.isEmpty()) {
            _uiState.update { it.copy(tabs = emptyList(), activeTabId = "") }
            openNewTab(TerminalProfile.TERMUX_BASH)
        } else {
            val nextActive = if (_uiState.value.activeTabId == tabId) remaining.last().id else _uiState.value.activeTabId
            _uiState.update { it.copy(tabs = remaining, activeTabId = nextActive) }
            notifyTabsChanged()
        }
    }

    fun clearActiveTab() {
        val id = _uiState.value.activeTabId
        updateTab(id) { it.copy(lines = emptyList()) }
        notifyTabsChanged()
    }

    fun adjustFontSize(deltaSp: Float) {
        val next = (_uiState.value.fontSizeSp + deltaSp).coerceIn(8.5f, 18.0f)
        _uiState.update { it.copy(fontSizeSp = next) }
        onFontSizeChanged?.invoke(next)
    }

    fun toggleExtraKeysBar() {
        _uiState.update { it.copy(showExtraKeysBar = !it.showExtraKeysBar) }
    }

    fun toggleCtrlModifier(doubleTapLock: Boolean = false) {
        _uiState.update { s ->
            if (doubleTapLock) s.copy(ctrlArmed = true, ctrlLocked = true)
            else if (s.ctrlLocked || s.ctrlArmed) s.copy(ctrlArmed = false, ctrlLocked = false)
            else s.copy(ctrlArmed = true, ctrlLocked = false)
        }
    }

    fun toggleAltModifier(doubleTapLock: Boolean = false) {
        _uiState.update { s ->
            if (doubleTapLock) s.copy(altArmed = true, altLocked = true)
            else if (s.altLocked || s.altArmed) s.copy(altArmed = false, altLocked = false)
            else s.copy(altArmed = true, altLocked = false)
        }
    }

    fun consumeSingleTapModifiers() {
        _uiState.update { s ->
            s.copy(
                ctrlArmed = s.ctrlLocked,
                altArmed = s.altLocked
            )
        }
    }

    fun interruptActiveProcess(tabId: String = _uiState.value.activeTabId, silent: Boolean = false) {
        val rt = sessionRuntime[tabId] ?: return
        rt.activeProcess?.destroyForcibly()
        rt.activeProcess = null
        runCatching { rt.activeStdin?.close() }
        rt.activeStdin = null
        rt.activeJob?.cancel()
        rt.activeJob = null
        rt.pendingConfirmCommand = null
        if (!silent) {
            appendLines(tabId, listOf(AnsiParser.red("^C")))
        }
        updateTab(tabId) {
            it.copy(isRunningProcess = false, runningCommandLabel = "", awaitingStdinPrompt = null)
        }
    }

    fun sendEofToActiveProcess(tabId: String = _uiState.value.activeTabId) {
        val rt = sessionRuntime[tabId] ?: return
        if (rt.activeStdin != null) {
            runCatching {
                rt.activeStdin?.flush()
                rt.activeStdin?.close()
            }
            rt.activeStdin = null
            appendLines(tabId, listOf(AnsiParser.dim("^D")))
        } else if (rt.pendingConfirmCommand != null) {
            rt.pendingConfirmCommand = null
            appendLines(tabId, listOf(AnsiParser.yellow("Aborted.")))
            updateTab(tabId) { it.copy(awaitingStdinPrompt = null, isRunningProcess = false) }
        }
    }

    fun updateNanoContent(newContent: String) {
        val tabId = _uiState.value.activeTabId
        updateTab(tabId) { tab ->
            val nano = tab.nanoEditor ?: return@updateTab tab
            tab.copy(nanoEditor = nano.copy(content = newContent, isModified = true, statusMessage = "[ Modified ]  ^O Save   ^X Exit"))
        }
    }

    fun saveNanoEditor() {
        val tabId = _uiState.value.activeTabId
        val tab = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
        val nano = tab.nanoEditor ?: return
        runCatching {
            val f = File(nano.filePath)
            f.parentFile?.mkdirs()
            f.writeText(nano.content)
            val linesCount = nano.content.lines().size
            updateTab(tabId) {
                it.copy(nanoEditor = nano.copy(isModified = false, statusMessage = "[ Wrote $linesCount lines to ${nano.displayName} ]"))
            }
        }.onFailure { err ->
            updateTab(tabId) {
                it.copy(nanoEditor = nano.copy(statusMessage = "[ Error writing: ${err.message} ]"))
            }
        }
    }

    fun closeNanoEditor(saveBeforeExit: Boolean = false) {
        if (saveBeforeExit) saveNanoEditor()
        val tabId = _uiState.value.activeTabId
        updateTab(tabId) { it.copy(nanoEditor = null) }
    }

    fun computeTabAutocomplete(currentInput: String, tabId: String = _uiState.value.activeTabId): String {
        val rt = sessionRuntime[tabId] ?: return currentInput
        val trimmedLeft = currentInput.trimStart()
        val token = trimmedLeft.substringAfterLast(' ')
        val isFirstWord = !trimmedLeft.contains(' ')
        val candidates = if (isFirstWord) {
            val pkgCmds = packageManager.loadCatalog().filter { it.isInstalled }.flatMap { it.provides }
            val builtins = listOf("help", "pkg", "apt", "dpkg", "cd", "ls", "ll", "cat", "pwd", "clear", "export", "alias", "which", "history", "systeminfo", "tasklist", "apps", "open")
            (pkgCmds + builtins).distinct().filter { it.startsWith(token) }.sorted()
        } else {
            val parentPart = if (token.contains('/')) token.substringBeforeLast('/') else ""
            val prefixName = if (token.contains('/')) token.substringAfterLast('/') else token
            val searchDir = if (parentPart.isEmpty()) rt.cwd else packageManager.resolveTerminalPath(parentPart, rt.cwd.absolutePath)
            searchDir.listFiles()
                ?.map { if (it.isDirectory) "${it.name}/" else it.name }
                ?.filter { it.startsWith(prefixName, ignoreCase = true) }
                ?.sorted()
                ?.map { if (parentPart.isEmpty()) it else "$parentPart/$it" }
                ?: emptyList()
        }
        _uiState.update { it.copy(autocompleteSuggestions = candidates.take(8)) }
        if (candidates.size == 1) {
            val replacement = candidates.first()
            val head = currentInput.dropLast(token.length)
            _uiState.update { it.copy(autocompleteSuggestions = emptyList()) }
            return head + replacement
        }
        return currentInput
    }

    fun clearAutocompleteSuggestions() {
        if (_uiState.value.autocompleteSuggestions.isNotEmpty()) {
            _uiState.update { it.copy(autocompleteSuggestions = emptyList()) }
        }
    }

    fun submitInput(
        rawInput: String,
        telemetry: SystemTelemetry,
        allowTerminalPolicy: Boolean,
        tabId: String = _uiState.value.activeTabId
    ) {
        val rt = sessionRuntime[tabId] ?: return
        val tab = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
        clearAutocompleteSuggestions()

        // 1. Pending pkg/apt [Y/n] confirmation
        val pendingPkgCmd = rt.pendingConfirmCommand
        if (pendingPkgCmd != null) {
            val answer = rawInput.trim().lowercase()
            appendLines(tabId, listOf("${tab.awaitingStdinPrompt ?: "[Y/n] "}$rawInput"))
            rt.pendingConfirmCommand = null
            updateTab(tabId) { it.copy(awaitingStdinPrompt = null) }
            if (answer.isEmpty() || answer == "y" || answer == "yes") {
                executeCommandInternal(tabId, pendingPkgCmd, telemetry, allowTerminalPolicy, recordHistory = false)
            } else {
                appendLines(tabId, listOf(AnsiParser.yellow("Abort.")))
            }
            return
        }

        // 2. Active running subprocess stdin
        val activeWriter = rt.activeStdin
        if (tab.isRunningProcess && activeWriter != null) {
            appendLines(tabId, listOf(rawInput))
            scope.launch(Dispatchers.IO) {
                runCatching {
                    activeWriter.write(rawInput + "\n")
                    activeWriter.flush()
                }
            }
            return
        }

        val cmd = rawInput.trim()
        if (cmd.isEmpty()) {
            appendLines(tabId, listOf(tab.promptLabel))
            return
        }
        executeCommandInternal(tabId, cmd, telemetry, allowTerminalPolicy, recordHistory = true)
    }

    private fun executeCommandInternal(
        tabId: String,
        cmd: String,
        telemetry: SystemTelemetry,
        allowTerminalPolicy: Boolean,
        recordHistory: Boolean
    ) {
        val rt = sessionRuntime[tabId] ?: return
        val tab = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: return

        appendLines(tabId, listOf("${tab.promptLabel}$cmd"))

        if (!allowTerminalPolicy) {
            appendLines(
                tabId,
                listOf(AnsiParser.red("ACCESS DENIED: Windows Terminal is disabled by Local Group Policy (gpedit.msc)."))
            )
            return
        }

        if (recordHistory) {
            runCatching { File(packageManager.homeDir, ".bash_history").appendText("$cmd\n") }
            onCommandRecorded?.invoke(cmd)
            updateTab(tabId) { t ->
                val updatedHist = (t.commandHistory + cmd).takeLast(150)
                t.copy(commandHistory = updatedHist)
            }
        }

        val job = scope.launch {
            updateTab(tabId) { it.copy(isRunningProcess = true, runningCommandLabel = cmd.substringBefore(' ')) }
            try {
                val segments = splitChainedCommands(cmd)
                var lastExit = 0
                for ((op, segment) in segments) {
                    if (op == "&&" && lastExit != 0) continue
                    if (op == "||" && lastExit == 0) continue
                    lastExit = executePipelineSegment(tabId, rt, segment, telemetry)
                }
            } finally {
                refreshPackageCounts()
                updateTab(tabId) { it.copy(isRunningProcess = false, runningCommandLabel = "") }
            }
        }
        rt.activeJob = job
    }

    private suspend fun executePipelineSegment(
        tabId: String,
        rt: RuntimeSessionData,
        segment: String,
        telemetry: SystemTelemetry
    ): Int {
        // Check redirection (> or >>) outside quotes
        val (cmdWithoutRedirect, redirectTarget, appendMode) = extractRedirection(segment)
        val pipeParts = splitByPipeOutsideQuotes(cmdWithoutRedirect)
        var pipedInput: String? = null
        var lastExit = 0

        for ((idx, stageRaw) in pipeParts.withIndex()) {
            val isLastStage = idx == pipeParts.lastIndex
            val stageExpanded = expandAliasesAndEnv(stageRaw.trim(), rt)
            val tokens = tokenizeShellArgs(stageExpanded)
            if (tokens.isEmpty()) continue

            val verb = tokens[0]
            val args = tokens.drop(1)

            // Capture output if feeding into a pipe or redirecting to a file
            val captureOutput = !isLastStage || redirectTarget != null
            val stageResult = runSingleCommand(
                tabId = tabId,
                rt = rt,
                verb = verb,
                args = args,
                rawLine = stageExpanded,
                stdinText = pipedInput,
                telemetry = telemetry,
                streamDirectly = !captureOutput
            )
            lastExit = stageResult.exitCode
            pipedInput = stageResult.capturedLines.joinToString("\n")
            if (captureOutput && isLastStage && redirectTarget != null) {
                val outFile = packageManager.resolveTerminalPath(redirectTarget, rt.cwd.absolutePath)
                withContext(Dispatchers.IO) {
                    outFile.parentFile?.mkdirs()
                    val textToWrite = (pipedInput ?: "") + if (pipedInput.isNullOrEmpty()) "" else "\n"
                    if (appendMode) outFile.appendText(textToWrite) else outFile.writeText(textToWrite)
                }
            } else if (!captureOutput && stageResult.capturedLines.isNotEmpty()) {
                appendLines(tabId, stageResult.capturedLines)
            }
        }
        return lastExit
    }

    private data class SingleCmdResult(
        val capturedLines: List<String> = emptyList(),
        val exitCode: Int = 0
    )

    private suspend fun runSingleCommand(
        tabId: String,
        rt: RuntimeSessionData,
        verb: String,
        args: List<String>,
        rawLine: String,
        stdinText: String?,
        telemetry: SystemTelemetry,
        streamDirectly: Boolean
    ): SingleCmdResult {
        val resolvePath: (String) -> File = { path -> packageManager.resolveTerminalPath(path, rt.cwd.absolutePath) }

        when (verb) {
            "clear", "cls" -> {
                updateTab(tabId) { it.copy(lines = emptyList()) }
                return SingleCmdResult(emptyList(), 0)
            }
            "exit" -> {
                closeTab(tabId)
                return SingleCmdResult(emptyList(), 0)
            }
            "help" -> return SingleCmdResult(buildHelpLines())
            "pwd" -> return SingleCmdResult(listOf(rt.cwd.absolutePath))
            "cd" -> {
                val destArg = args.firstOrNull() ?: "~"
                val target = resolvePath(destArg)
                return if (!target.exists()) {
                    SingleCmdResult(listOf(AnsiParser.red("bash: cd: $destArg: No such file or directory")), 1)
                } else if (!target.isDirectory) {
                    SingleCmdResult(listOf(AnsiParser.red("bash: cd: $destArg: Not a directory")), 1)
                } else {
                    rt.cwd = target
                    rt.envVars["PWD"] = target.absolutePath
                    val disp = packageManager.toDisplayCwd(target)
                    updateTab(tabId) {
                        it.copy(
                            cwd = target.absolutePath,
                            displayCwd = disp,
                            promptLabel = buildPromptLabel(it.profile, disp)
                        )
                    }
                    SingleCmdResult(emptyList(), 0)
                }
            }
            "export" -> {
                args.forEach { entry ->
                    if (entry.contains('=')) {
                        val k = entry.substringBefore('=').trim()
                        val v = entry.substringAfter('=').trim()
                        rt.envVars[k] = v
                    }
                }
                return SingleCmdResult(emptyList(), 0)
            }
            "env", "printenv" -> return SingleCmdResult(rt.envVars.entries.map { "${AnsiParser.cyan(it.key)}=${it.value}" })
            "alias" -> {
                if (args.isEmpty()) {
                    return SingleCmdResult(rt.aliases.entries.map { "alias ${it.key}='${it.value}'" })
                }
                args.forEach { a ->
                    if (a.contains('=')) {
                        rt.aliases[a.substringBefore('=').trim()] = a.substringAfter('=').trim()
                    }
                }
                return SingleCmdResult(emptyList(), 0)
            }
            "unalias" -> {
                args.forEach { rt.aliases.remove(it) }
                return SingleCmdResult(emptyList(), 0)
            }
            "history" -> {
                val hist = _uiState.value.tabs.firstOrNull { it.id == tabId }?.commandHistory.orEmpty()
                return SingleCmdResult(hist.mapIndexed { idx, c -> String.format(Locale.US, "%4d  %s", idx + 1, c) })
            }
            "which", "type" -> {
                val target = args.firstOrNull().orEmpty()
                val bin = File(packageManager.binDir, target)
                val sysBin = File("/system/bin", target)
                return when {
                    target in rt.aliases -> SingleCmdResult(listOf("$target: aliased to '${rt.aliases[target]}'"))
                    bin.exists() -> SingleCmdResult(listOf(bin.absolutePath))
                    sysBin.exists() -> SingleCmdResult(listOf(sysBin.absolutePath))
                    else -> SingleCmdResult(listOf(AnsiParser.red("$target not found")), 1)
                }
            }
            "echo" -> return SingleCmdResult(listOf(args.joinToString(" ")))
            "whoami" -> return SingleCmdResult(listOf(rt.envVars["USER"] ?: "u0_a104"))
            "date" -> return SingleCmdResult(listOf(SimpleDateFormat("EEE MMM dd HH:mm:ss z yyyy", Locale.US).format(Date())))
            "ls", "dir" -> return SingleCmdResult(runLs(args, rt.cwd, resolvePath))
            "cat" -> {
                if (args.isEmpty()) {
                    return if (stdinText != null) SingleCmdResult(stdinText.split('\n'))
                    else SingleCmdResult(listOf("Usage: cat <file>"), 1)
                }
                val out = mutableListOf<String>()
                var code = 0
                args.filterNot { it.startsWith("-") }.forEach { path ->
                    val f = resolvePath(path)
                    if (!f.exists() || f.isDirectory) {
                        out.add(AnsiParser.red("cat: $path: No such file or is directory"))
                        code = 1
                    } else {
                        out.addAll(f.readLines().take(400))
                    }
                }
                return SingleCmdResult(out, code)
            }
            "mkdir" -> {
                val targets = args.filterNot { it.startsWith("-") }
                targets.forEach { resolvePath(it).mkdirs() }
                return SingleCmdResult(emptyList(), 0)
            }
            "touch" -> {
                args.forEach {
                    val f = resolvePath(it)
                    f.parentFile?.mkdirs()
                    if (!f.exists()) f.createNewFile() else f.setLastModified(System.currentTimeMillis())
                }
                return SingleCmdResult(emptyList(), 0)
            }
            "rm" -> {
                val recursive = args.any { it.contains('r') || it.contains('R') }
                val targets = args.filterNot { it.startsWith("-") }
                targets.forEach { path ->
                    val f = resolvePath(path)
                    if (f.exists()) {
                        if (f.isDirectory && recursive) f.deleteRecursively() else f.delete()
                    }
                }
                return SingleCmdResult(emptyList(), 0)
            }
            "cp" -> {
                val clean = args.filterNot { it.startsWith("-") }
                if (clean.size < 2) return SingleCmdResult(listOf("Usage: cp <src> <dst>"), 1)
                val src = resolvePath(clean[0])
                var dst = resolvePath(clean[1])
                if (!src.exists()) return SingleCmdResult(listOf(AnsiParser.red("cp: ${clean[0]}: No such file")), 1)
                if (dst.isDirectory) dst = File(dst, src.name)
                src.copyRecursively(dst, overwrite = true)
                return SingleCmdResult(emptyList(), 0)
            }
            "mv" -> {
                val clean = args.filterNot { it.startsWith("-") }
                if (clean.size < 2) return SingleCmdResult(listOf("Usage: mv <src> <dst>"), 1)
                val src = resolvePath(clean[0])
                var dst = resolvePath(clean[1])
                if (!src.exists()) return SingleCmdResult(listOf(AnsiParser.red("mv: ${clean[0]}: No such file")), 1)
                if (dst.isDirectory) dst = File(dst, src.name)
                if (!src.renameTo(dst)) {
                    src.copyRecursively(dst, overwrite = true)
                    src.deleteRecursively()
                }
                return SingleCmdResult(emptyList(), 0)
            }
            "grep", "egrep" -> return SingleCmdResult(runGrep(args, stdinText, resolvePath))
            "head" -> {
                val n = args.indexOf("-n").let { if (it >= 0) args.getOrNull(it + 1)?.toIntOrNull() ?: 10 else 10 }
                val fileArg = args.lastOrNull { !it.startsWith("-") && it.toIntOrNull() == null }
                val lines = if (fileArg != null) resolvePath(fileArg).takeIf { it.exists() }?.readLines() ?: emptyList() else stdinText?.lines() ?: emptyList()
                return SingleCmdResult(lines.take(n))
            }
            "tail" -> {
                val n = args.indexOf("-n").let { if (it >= 0) args.getOrNull(it + 1)?.toIntOrNull() ?: 10 else 10 }
                val fileArg = args.lastOrNull { !it.startsWith("-") && it.toIntOrNull() == null }
                val lines = if (fileArg != null) resolvePath(fileArg).takeIf { it.exists() }?.readLines() ?: emptyList() else stdinText?.lines() ?: emptyList()
                return SingleCmdResult(lines.takeLast(n))
            }
            "wc" -> {
                val fileArg = args.lastOrNull { !it.startsWith("-") }
                val text = if (fileArg != null) resolvePath(fileArg).takeIf { it.exists() }?.readText() ?: "" else stdinText ?: ""
                val lineCount = if (text.isEmpty()) 0 else text.lines().size
                val wordCount = text.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
                return SingleCmdResult(listOf("  $lineCount  $wordCount  ${text.length} ${fileArg ?: ""}"))
            }
            "nano" -> {
                if (!packageManager.isCommandAvailable("nano")) {
                    return SingleCmdResult(listOf(AnsiParser.yellow("The program nano is not installed. Install it by executing:\n pkg install nano")), 127)
                }
                val fileArg = args.firstOrNull() ?: "untitled.txt"
                val file = resolvePath(fileArg)
                val initial = if (file.exists() && file.isFile) file.readText() else ""
                updateTab(tabId) {
                    it.copy(
                        nanoEditor = NanoEditorState(
                            filePath = file.absolutePath,
                            displayName = file.name,
                            content = initial
                        )
                    )
                }
                return SingleCmdResult(emptyList(), 0)
            }
            "pkg", "apt", "apt-get" -> {
                val op = packageManager.handlePkgOrAptCommand(verb, args)
                if (op.pendingConfirmCommand != null && op.requiresConfirmationPrompt != null) {
                    rt.pendingConfirmCommand = op.pendingConfirmCommand
                    updateTab(tabId) { it.copy(awaitingStdinPrompt = op.requiresConfirmationPrompt) }
                }
                return SingleCmdResult(op.lines, op.exitCode)
            }
            "dpkg", "dpkg-deb" -> {
                val op = packageManager.handleDpkgCommand(args, resolvePath)
                return SingleCmdResult(op.lines, op.exitCode)
            }
        }

        // Userspace CLI Tools (check if package is installed for optional tools)
        if (userspaceTools.isHandledTool(verb)) {
            val isOptionalPackageTool = verb in setOf("jq", "sqlite3", "cowsay", "figlet", "neofetch", "screenfetch", "tree", "htop", "python", "python3", "node", "js")
            if (isOptionalPackageTool && !packageManager.isCommandAvailable(verb)) {
                val ownerPkg = packageManager.defaultCatalog().firstOrNull { verb == it.name || verb in it.provides }?.name ?: verb
                return SingleCmdResult(
                    listOf(
                        AnsiParser.yellow("The program $verb is not installed. Install it by executing:"),
                        " ${AnsiParser.cyan("pkg install $ownerPkg")}"
                    ),
                    127
                )
            }
            val res = userspaceTools.execute(verb, args, stdinText, rt.cwd, telemetry, resolvePath)
            return SingleCmdResult(res.lines, res.exitCode)
        }

        // DeskDroid Windows 11 OS Bridge (open, apps, systeminfo, tasklist, ipconfig, web, shutdown, lock, restart)
        val bridgeLines = onDeskDroidBridge(rawLine)
        if (bridgeLines != null) {
            return SingleCmdResult(bridgeLines, 0)
        }

        // Real /system/bin/sh + Toybox execution fallback
        return runSystemShellProcess(tabId, rt, rawLine, stdinText, streamDirectly)
    }

    private suspend fun runSystemShellProcess(
        tabId: String,
        rt: RuntimeSessionData,
        commandLine: String,
        stdinText: String?,
        streamDirectly: Boolean
    ): SingleCmdResult = withContext(Dispatchers.IO) {
        val captured = mutableListOf<String>()
        runCatching {
            val pb = ProcessBuilder("/system/bin/sh", "-c", commandLine)
            pb.directory(if (rt.cwd.exists()) rt.cwd else packageManager.homeDir)
            pb.redirectErrorStream(true)
            pb.environment().putAll(rt.envVars)
            val proc = pb.start()
            rt.activeProcess = proc
            val writer = BufferedWriter(OutputStreamWriter(proc.outputStream))
            rt.activeStdin = writer
            if (stdinText != null) {
                writer.write(stdinText)
                writer.flush()
                writer.close()
                rt.activeStdin = null
            }

            BufferedReader(InputStreamReader(proc.inputStream)).use { reader ->
                while (true) {
                    val line = reader.readLine() ?: break
                    if (streamDirectly) {
                        appendLines(tabId, listOf(line))
                    } else {
                        captured.add(line)
                    }
                }
            }
            val exitCode = proc.waitFor()
            rt.activeProcess = null
            rt.activeStdin = null
            SingleCmdResult(if (streamDirectly) emptyList() else captured, exitCode)
        }.getOrElse { err ->
            rt.activeProcess = null
            rt.activeStdin = null
            SingleCmdResult(listOf(AnsiParser.red("sh: ${err.message ?: "execution error"}")), 1)
        }
    }

    private fun runLs(args: List<String>, cwd: File, resolvePath: (String) -> File): List<String> {
        val showAll = args.any { it.startsWith("-") && it.contains('a') }
        val longFmt = args.any { it.startsWith("-") && it.contains('l') }
        val pathArg = args.lastOrNull { !it.startsWith("-") }
        val target = if (pathArg != null) resolvePath(pathArg) else cwd
        if (!target.exists()) return listOf(AnsiParser.red("ls: cannot access '${target.name}': No such file or directory"))
        if (!target.isDirectory) return listOf(target.name)
        val items = target.listFiles()
            ?.filter { showAll || !it.name.startsWith(".") }
            ?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
            ?: emptyList()
        if (items.isEmpty()) return listOf(AnsiParser.dim("(empty directory)"))
        return if (longFmt) {
            val df = SimpleDateFormat("MMM dd HH:mm", Locale.US)
            listOf("total ${items.size}") + items.take(200).map { f ->
                val perms = if (f.isDirectory) "drwxr-xr-x" else if (f.canExecute()) "-rwxr-xr-x" else "-rw-r--r--"
                val styledName = when {
                    f.isDirectory -> AnsiParser.blue(AnsiParser.bold("${f.name}/"))
                    f.canExecute() -> AnsiParser.green(f.name)
                    f.name.endsWith(".zip") || f.name.endsWith(".deb") || f.name.endsWith(".gz") -> AnsiParser.red(f.name)
                    else -> f.name
                }
                String.format(Locale.US, "%s  1 u0_a %8d %s %s", perms, f.length(), df.format(Date(f.lastModified())), styledName)
            }
        } else {
            items.take(200).chunked(3).map { row ->
                row.joinToString("   ") { f ->
                    if (f.isDirectory) AnsiParser.blue(AnsiParser.bold("${f.name}/"))
                    else if (f.canExecute()) AnsiParser.green(f.name)
                    else f.name
                }
            }
        }
    }

    private fun runGrep(args: List<String>, stdinText: String?, resolvePath: (String) -> File): List<String> {
        val ignoreCase = args.contains("-i")
        val lineNums = args.contains("-n")
        val pos = args.filterNot { it.startsWith("-") }
        val pattern = pos.getOrNull(0) ?: return listOf("Usage: grep [-i] [-n] <pattern> [file]")
        val regex = Regex(Regex.escape(pattern), if (ignoreCase) setOf(RegexOption.IGNORE_CASE) else emptySet())
        val sourceLines = if (pos.size >= 2) {
            val f = resolvePath(pos[1])
            if (!f.exists()) return listOf(AnsiParser.red("grep: ${pos[1]}: No such file"))
            f.readLines()
        } else {
            stdinText?.lines() ?: emptyList()
        }
        val out = mutableListOf<String>()
        sourceLines.forEachIndexed { idx, line ->
            if (regex.containsMatchIn(line)) {
                val highlighted = regex.replace(line) { m -> AnsiParser.red(AnsiParser.bold(m.value)) }
                out.add(if (lineNums) "${AnsiParser.green("${idx + 1}:")}$highlighted" else highlighted)
            }
        }
        return out
    }

    private fun buildWelcomeBanner(profile: TerminalProfile): List<String> = when (profile) {
        TerminalProfile.TERMUX_BASH -> listOf(
            AnsiParser.bold(AnsiParser.cyan("Welcome to Termux!  [DeskDroid Windows Terminal]")),
            "",
            "Wiki & Docs:    https://wiki.termux.com",
            "Working with packages:",
            "  * Search:     ${AnsiParser.green("pkg search <query>")}",
            "  * Install:    ${AnsiParser.green("pkg install <package>")}   (e.g. nano, curl, jq, sqlite, neofetch)",
            "  * Upgrade:    ${AnsiParser.green("pkg update && pkg upgrade")}",
            "Storage bridge: ${AnsiParser.cyan("~/storage/shared")} -> /sdcard  (${AnsiParser.dim("termux-setup-storage")})",
            ""
        )
        TerminalProfile.ANDROID_SH -> listOf(
            AnsiParser.green("Android System Shell (/system/bin/sh + Toybox)"),
            AnsiParser.dim("Connected to DeskDroid OS storage & real Android shell."),
            ""
        )
        TerminalProfile.WINDOWS_CMD -> listOf(
            "Microsoft Windows [Version 11.0.26100.1]",
            "(c) DeskDroid OS Workstation Shell. Type 'help' or 'pkg list-all'.",
            ""
        )
    }

    private fun buildPromptLabel(profile: TerminalProfile, displayCwd: String): String = when (profile) {
        TerminalProfile.TERMUX_BASH -> "${AnsiParser.green("u0_a@deskdroid")}:${AnsiParser.blue(displayCwd)}\$ "
        TerminalProfile.ANDROID_SH -> "${AnsiParser.cyan("android")}:$displayCwd\$ "
        TerminalProfile.WINDOWS_CMD -> "C:\\Users\\Admin\\${displayCwd.removePrefix("~/").replace('/', '\\')}> "
    }

    private fun buildHelpLines(): List<String> = listOf(
        AnsiParser.bold(AnsiParser.cyan("Termux & Windows Terminal Commands:")),
        "  ${AnsiParser.green("Packages:")}  pkg update | upgrade | search | show | install | remove | list-all",
        "             apt update | install <pkg> | dpkg -l | dpkg -i <file.deb>",
        "  ${AnsiParser.green("Files:")}     ls [-la], cd, pwd, cat, mkdir, touch, cp, mv, rm [-r], tree, grep",
        "  ${AnsiParser.green("Editors:")}   nano <file>, zip / unzip, tar / gzip, jq, sqlite3 <db>",
        "  ${AnsiParser.green("Network:")}   curl <url>, wget <url>, ipconfig, ping <host>, web <url>",
        "  ${AnsiParser.green("Termux:")}    termux-info, termux-setup-storage, termux-clipboard-get/set, neofetch",
        "  ${AnsiParser.green("Win11 OS:")}  systeminfo, tasklist, apps, open <app>, gpedit, lock, shutdown"
    )

    private fun loadAliasesFromBashrc(): MutableMap<String, String> {
        val map = mutableMapOf("ll" to "ls -la", "la" to "ls -a", "cls" to "clear", ".." to "cd ..")
        val bashrc = File(packageManager.homeDir, ".bashrc")
        if (bashrc.exists()) {
            bashrc.readLines().forEach { line ->
                val t = line.trim()
                if (t.startsWith("alias ") && t.contains('=')) {
                    val body = t.removePrefix("alias ").trim()
                    val k = body.substringBefore('=').trim()
                    val v = body.substringAfter('=').trim().trim('\'', '"')
                    if (k.isNotEmpty() && v.isNotEmpty()) map[k] = v
                }
            }
        }
        return map
    }

    private fun expandAliasesAndEnv(raw: String, rt: RuntimeSessionData): String {
        val firstWord = raw.substringBefore(' ')
        var expanded = if (firstWord in rt.aliases) {
            rt.aliases[firstWord] + raw.removePrefix(firstWord)
        } else {
            raw
        }
        rt.envVars.forEach { (k, v) ->
            expanded = expanded.replace("\$$k", v).replace("\${$k}", v)
        }
        return expanded
    }

    private fun tokenizeShellArgs(input: String): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var quote: Char? = null
        var escaped = false
        for (c in input) {
            when {
                escaped -> { cur.append(c); escaped = false }
                c == '\\' && quote != '\'' -> escaped = true
                quote != null -> if (c == quote) quote = null else cur.append(c)
                c == '\'' || c == '"' -> quote = c
                c.isWhitespace() -> if (cur.isNotEmpty()) { out.add(cur.toString()); cur.clear() }
                else -> cur.append(c)
            }
        }
        if (cur.isNotEmpty()) out.add(cur.toString())
        return out
    }

    private fun splitChainedCommands(input: String): List<Pair<String, String>> {
        val result = mutableListOf<Pair<String, String>>()
        val buf = StringBuilder()
        var quote: Char? = null
        var nextOp = ""
        var i = 0
        while (i < input.length) {
            val c = input[i]
            if (quote != null) {
                if (c == quote) quote = null
                buf.append(c)
                i++
                continue
            }
            if (c == '\'' || c == '"') {
                quote = c; buf.append(c); i++; continue
            }
            if (c == ';') {
                val seg = buf.toString().trim()
                if (seg.isNotEmpty()) result.add(nextOp to seg)
                buf.clear(); nextOp = ";"; i++; continue
            }
            if (i + 1 < input.length && ((c == '&' && input[i + 1] == '&') || (c == '|' && input[i + 1] == '|'))) {
                val op = input.substring(i, i + 2)
                val seg = buf.toString().trim()
                if (seg.isNotEmpty()) result.add(nextOp to seg)
                buf.clear(); nextOp = op; i += 2; continue
            }
            buf.append(c); i++
        }
        val tail = buf.toString().trim()
        if (tail.isNotEmpty()) result.add(nextOp to tail)
        return result
    }

    private fun splitByPipeOutsideQuotes(input: String): List<String> {
        val parts = mutableListOf<String>()
        val buf = StringBuilder()
        var quote: Char? = null
        for (c in input) {
            if (quote != null) {
                if (c == quote) quote = null
                buf.append(c)
            } else if (c == '\'' || c == '"') {
                quote = c; buf.append(c)
            } else if (c == '|') {
                parts.add(buf.toString()); buf.clear()
            } else {
                buf.append(c)
            }
        }
        if (buf.isNotEmpty()) parts.add(buf.toString())
        return parts
    }

    private fun extractRedirection(input: String): Triple<String, String?, Boolean> {
        var quote: Char? = null
        var i = 0
        while (i < input.length) {
            val c = input[i]
            if (quote != null) {
                if (c == quote) quote = null
            } else if (c == '\'' || c == '"') {
                quote = c
            } else if (c == '>') {
                val append = i + 1 < input.length && input[i + 1] == '>'
                val cmd = input.substring(0, i).trim()
                val target = input.substring(i + if (append) 2 else 1).trim()
                return Triple(cmd, target.ifBlank { null }, append)
            }
            i++
        }
        return Triple(input, null, false)
    }

    private fun refreshPackageCounts() {
        val cat = packageManager.loadCatalog()
        _uiState.update {
            it.copy(
                installedPackagesCount = cat.count { p -> p.isInstalled },
                availablePackagesCount = cat.size,
                repoLastSyncedLabel = packageManager.getLastSyncedLabel()
            )
        }
    }

    private fun appendLines(tabId: String, rawLines: List<String>) {
        if (rawLines.isEmpty()) return
        val clear = rawLines.any { AnsiParser.containsClearScreen(it) }
        val parsed = rawLines.flatMap { AnsiParser.parseLines(it) }
        updateTab(tabId) { tab ->
            val next = if (clear) parsed else (tab.lines + parsed).takeLast(500)
            tab.copy(lines = next)
        }
        notifyTabsChanged()
    }

    private fun updateTab(tabId: String, transform: (TerminalTabSession) -> TerminalTabSession) {
        _uiState.update { state ->
            state.copy(tabs = state.tabs.map { if (it.id == tabId) transform(it) else it })
        }
    }

    private fun notifyTabsChanged() {
        val state = _uiState.value
        onTabsOrOutputChanged?.invoke(state.tabs, state.activeTabId)
    }
}
