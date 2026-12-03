package com.example.system.terminal

import android.content.Context
import com.example.data.db.TermuxDatabaseStore
import com.example.model.NanoEditorState
import com.example.model.SystemTelemetry
import com.example.model.TerminalBootstrapStatus
import com.example.model.TerminalProfile
import com.example.model.TerminalTabSession
import com.example.model.TerminalUiState
import com.example.model.TermuxEngineMode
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
    var onFontSizeChanged: ((Float) -> Unit)? = null,
    var onRequestPermission: ((String) -> Unit)? = null,
    var onOpenTarget: ((String, Boolean) -> Unit)? = null
) {
    val dbStore = TermuxDatabaseStore(context)
    val packageManager = TermuxPackageManager(context, dbStore)
    val apiBridge = TermuxApiBridge(
        context = context,
        onRequestPermission = { perm -> onRequestPermission?.invoke(perm) },
        onOpenUrlOrFile = { target, isUrl -> onOpenTarget?.invoke(target, isUrl) }
    )
    private val userspaceTools = UserspaceCliTools(context, packageManager, apiBridge)
    val nativeRuntime = TermuxNativeRuntime(context, packageManager.getOkHttpClient(), dbStore, apiBridge)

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

    @Volatile
    private var latestTelemetry: SystemTelemetry = SystemTelemetry()

    init {
        observeRoomCatalogFlows()
    }

    private fun observeRoomCatalogFlows() {
        scope.launch {
            dbStore.packagesFlow.collect { pkgs ->
                _uiState.update {
                    it.copy(
                        packageCatalog = pkgs,
                        installedPackagesCount = pkgs.count { p -> p.isInstalled },
                        availablePackagesCount = pkgs.size
                    )
                }
            }
        }
        scope.launch {
            dbStore.reposFlow.collect { repos ->
                val lastTs = repos.maxOfOrNull { it.lastSyncedAt } ?: 0L
                val label = if (lastTs <= 0L) "Cached catalog (Room)"
                else SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(lastTs))
                _uiState.update { it.copy(repos = repos, repoLastSyncedLabel = label) }
            }
        }
        scope.launch {
            dbStore.envVarsFlow.collect { persistedEnv ->
                _uiState.update { it.copy(persistedEnvVars = persistedEnv) }
                sessionRuntime.values.forEach { rt ->
                    persistedEnv.forEach { (k, v) -> rt.envVars.putIfAbsent(k, v) }
                }
            }
        }
        scope.launch {
            dbStore.aliasesFlow.collect { persistedAliases ->
                _uiState.update { it.copy(persistedAliases = persistedAliases) }
                sessionRuntime.values.forEach { rt ->
                    persistedAliases.forEach { (k, v) -> rt.aliases.putIfAbsent(k, v) }
                }
            }
        }
    }

    fun shutdown() {
        sessionRuntime.keys.toList().forEach { interruptActiveProcess(it, silent = true) }
        apiBridge.shutdown()
    }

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
        val persistedAliases = dbStore.getAliasesBlocking()
        val aliases = (loadAliasesFromBashrc() + persistedAliases).toMutableMap()
        val persistedEnv = dbStore.getEnvVarsBlocking()
        val restoredWithCleanPrompts = savedTabs.map { tab ->
            val dir = File(tab.cwd).takeIf { it.exists() && it.isDirectory }
                ?: packageManager.homeDir.apply { mkdirs() }
            val disp = packageManager.toDisplayCwd(dir)
            if (!sessionRuntime.containsKey(tab.id)) {
                val env = buildDefaultEnvVars(dir)
                env.putAll(persistedEnv)
                env["PWD"] = dir.absolutePath
                sessionRuntime[tab.id] = RuntimeSessionData(
                    cwd = dir,
                    envVars = env,
                    aliases = aliases.toMutableMap()
                )
            }
            tab.copy(
                displayCwd = disp,
                promptLabel = buildPromptLabel(tab.profile, disp)
            )
        }
        val activeId = restoredWithCleanPrompts.firstOrNull { it.id == savedActiveTabId }?.id
            ?: restoredWithCleanPrompts.first().id
        _uiState.update {
            it.copy(
                tabs = restoredWithCleanPrompts,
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
                    bootstrapStepLabel = "Initializing Room-backed Termux environment...",
                    bootstrapError = null
                )
            }
            apiBridge.startLoopbackBridgeIfNeeded { latestTelemetry }

            val result = packageManager.bootstrapIfNeeded(forceReset) { progress, step ->
                _uiState.update {
                    it.copy(bootstrapProgress = progress, bootstrapStepLabel = step)
                }
            }
            result.onSuccess {
                val defaultEnv = mapOf(
                    "TERM" to "xterm-256color",
                    "LANG" to "en_US.UTF-8",
                    "EDITOR" to "nano",
                    "USER" to "u0_a104"
                )
                val defaultAliases = loadAliasesFromBashrc()
                dbStore.seedEnvVarsIfEmpty(defaultEnv)
                dbStore.seedAliasesIfEmpty(defaultAliases)

                val nativeReady = withContext(Dispatchers.IO) { nativeRuntime.isNativeRootfsReady() }
                val prootVerified = if (nativeReady) {
                    withContext(Dispatchers.IO) { nativeRuntime.verifyPRootExecWorks() }
                } else false

                val catalog = dbStore.getAllPackages()
                val savedEnginePref = dbStore.getEnvVars()["DESKDROID_ENGINE_MODE"]
                val mode = when {
                    savedEnginePref == TermuxEngineMode.BUILTIN_ENGINE.name -> TermuxEngineMode.BUILTIN_ENGINE
                    prootVerified -> TermuxEngineMode.NATIVE_PROOT
                    else -> TermuxEngineMode.BUILTIN_ENGINE
                }
                val nativeStatus = when {
                    mode == TermuxEngineMode.NATIVE_PROOT -> "Native PRoot active (${nativeRuntime.termuxArch()})"
                    nativeReady -> "Built-in Engine active (PRoot available)"
                    else -> "Built-in Engine active (Native PRoot rootfs not downloaded)"
                }
                _uiState.update {
                    it.copy(
                        bootstrapStatus = TerminalBootstrapStatus.READY,
                        bootstrapProgress = 1f,
                        engineMode = mode,
                        nativeRootfsInstalled = nativeReady,
                        nativeRootfsStatusLabel = nativeStatus,
                        packageCatalog = catalog,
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

    fun toggleEngineMode() {
        val current = _uiState.value.engineMode
        if (current == TermuxEngineMode.NATIVE_PROOT) {
            scope.launch { dbStore.setEnvVar("DESKDROID_ENGINE_MODE", TermuxEngineMode.BUILTIN_ENGINE.name) }
            _uiState.update {
                it.copy(
                    engineMode = TermuxEngineMode.BUILTIN_ENGINE,
                    nativeRootfsStatusLabel = "Built-in Engine selected manually"
                )
            }
            return
        }
        scope.launch {
            val ready = withContext(Dispatchers.IO) { nativeRuntime.isNativeRootfsReady() }
            if (!ready) {
                _uiState.update {
                    it.copy(
                        engineMode = TermuxEngineMode.BUILTIN_ENGINE,
                        nativeRootfsStatusLabel = "Download Native PRoot Rootfs first (~35 MB)"
                    )
                }
                return@launch
            }
            val works = withContext(Dispatchers.IO) { nativeRuntime.verifyPRootExecWorks() }
            if (works) {
                dbStore.setEnvVar("DESKDROID_ENGINE_MODE", TermuxEngineMode.NATIVE_PROOT.name)
                _uiState.update {
                    it.copy(
                        engineMode = TermuxEngineMode.NATIVE_PROOT,
                        nativeRootfsInstalled = true,
                        nativeRootfsStatusLabel = "Native PRoot active (${nativeRuntime.termuxArch()})"
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        engineMode = TermuxEngineMode.BUILTIN_ENGINE,
                        nativeRootfsInstalled = true,
                        nativeRootfsStatusLabel = "Kernel SELinux blocked PRoot execve(); using Built-in Engine"
                    )
                }
            }
        }
    }

    fun requestDrawerTab(tabName: String?) {
        _uiState.update { it.copy(requestedDrawerTab = tabName) }
    }

    fun triggerNativeBootstrapInstall() {
        if (_uiState.value.nativeRootfsDownloading) return
        scope.launch {
            _uiState.update {
                it.copy(
                    nativeRootfsDownloading = true,
                    nativeRootfsProgress = 0.02f,
                    nativeRootfsStatusLabel = "Preparing Termux native bootstrap..."
                )
            }
            apiBridge.startLoopbackBridgeIfNeeded { latestTelemetry }
            val result = nativeRuntime.installNativeBootstrap { progress, step ->
                _uiState.update {
                    it.copy(nativeRootfsProgress = progress, nativeRootfsStatusLabel = step)
                }
            }
            result.onSuccess { msg ->
                val prootWorks = withContext(Dispatchers.IO) { nativeRuntime.verifyPRootExecWorks() }
                _uiState.update {
                    it.copy(
                        nativeRootfsDownloading = false,
                        nativeRootfsInstalled = nativeRuntime.isNativeRootfsReady(),
                        nativeRootfsProgress = 1f,
                        engineMode = if (prootWorks) TermuxEngineMode.NATIVE_PROOT else TermuxEngineMode.BUILTIN_ENGINE,
                        nativeRootfsStatusLabel = msg
                    )
                }
                val tabId = _uiState.value.activeTabId
                if (tabId.isNotBlank()) {
                    appendLines(tabId, listOf(AnsiParser.green("[Termux Bootstrap] $msg")))
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        nativeRootfsDownloading = false,
                        nativeRootfsProgress = 0f,
                        nativeRootfsStatusLabel = "Native install failed: ${err.message}"
                    )
                }
            }
        }
    }

    fun syncRepositoriesNow() {
        if (_uiState.value.repoSyncInProgress) return
        scope.launch {
            _uiState.update { it.copy(repoSyncInProgress = true) }
            val op = packageManager.syncRepositories()
            _uiState.update {
                it.copy(
                    repoSyncInProgress = false,
                    repoLastSyncedLabel = packageManager.getLastSyncedLabel()
                )
            }
            val tabId = _uiState.value.activeTabId
            if (tabId.isNotBlank()) {
                appendLines(tabId, op.lines)
            }
        }
    }

    fun installPackageFromUi(pkgName: String) {
        submitInput("pkg install -y $pkgName", latestTelemetry, allowTerminalPolicy = true)
    }

    fun removePackageFromUi(pkgName: String) {
        submitInput("pkg remove -y $pkgName", latestTelemetry, allowTerminalPolicy = true)
    }

    fun upsertEnvVarFromUi(key: String, value: String) {
        val cleanKey = key.trim()
        if (cleanKey.isBlank()) return
        sessionRuntime.values.forEach { it.envVars[cleanKey] = value }
        scope.launch { dbStore.setEnvVar(cleanKey, value) }
    }

    fun removeEnvVarFromUi(key: String) {
        sessionRuntime.values.forEach { it.envVars.remove(key) }
        scope.launch { dbStore.removeEnvVar(key) }
    }

    fun upsertAliasFromUi(name: String, command: String) {
        val cleanName = name.trim()
        val cleanCmd = command.trim()
        if (cleanName.isBlank() || cleanCmd.isBlank()) return
        sessionRuntime.values.forEach { it.aliases[cleanName] = cleanCmd }
        scope.launch { dbStore.setAlias(cleanName, cleanCmd) }
    }

    fun removeAliasFromUi(name: String) {
        sessionRuntime.values.forEach { it.aliases.remove(name) }
        scope.launch { dbStore.removeAlias(name) }
    }

    fun clearHistoryFromUi() {
        scope.launch {
            dbStore.clearHistory()
            _uiState.update { state ->
                state.copy(tabs = state.tabs.map { it.copy(commandHistory = emptyList()) })
            }
            notifyTabsChanged()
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
        env.putAll(dbStore.getEnvVarsBlocking())
        env["PWD"] = startCwd.absolutePath
        val aliases = (loadAliasesFromBashrc() + dbStore.getAliasesBlocking()).toMutableMap()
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
            lines = banner.map { AnsiParser.parseLine(it).copy(isCompactHint = true) },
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
        _uiState.update { s -> s.copy(ctrlArmed = s.ctrlLocked, altArmed = s.altLocked) }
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
            val builtins = listOf(
                "help", "pkg", "apt", "dpkg", "cd", "ls", "ll", "cat", "pwd", "clear",
                "export", "unset", "alias", "which", "history", "python", "node", "git",
                "sed", "awk", "jq", "sqlite3", "termux-battery-status", "termux-clipboard-get",
                "termux-toast", "termux-notification", "systeminfo", "tasklist", "apps", "open"
            )
            (pkgCmds + builtins + rt.aliases.keys).distinct().filter { it.startsWith(token) }.sorted()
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
        latestTelemetry = telemetry
        val rt = sessionRuntime[tabId] ?: return
        val tab = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
        clearAutocompleteSuggestions()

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
                val updatedHist = (t.commandHistory + cmd).takeLast(500)
                t.copy(commandHistory = updatedHist)
            }
        }

        val job = scope.launch {
            updateTab(tabId) { it.copy(isRunningProcess = true, runningCommandLabel = cmd.substringBefore(' ')) }
            try {
                val useProot = _uiState.value.engineMode == TermuxEngineMode.NATIVE_PROOT && nativeRuntime.isNativeRootfsReady()
                if (ShellCommandParser.looksLikeCompoundBashScript(cmd)) {
                    if (useProot) {
                        val (_, lines) = withContext(Dispatchers.IO) {
                            nativeRuntime.runPRootCommandSync(
                                command = cmd,
                                cwd = rt.cwd,
                                envVars = rt.envVars,
                                aliases = rt.aliases
                            )
                        }
                        appendLines(tabId, lines)
                    } else {
                        val evaluator = BashScriptEvaluator(
                            resolvePath = { p -> packageManager.resolveTerminalPath(p, rt.cwd.absolutePath) },
                            envProvider = { rt.envVars },
                            aliasProvider = { rt.aliases },
                            executePipeline = { line, stdin ->
                                executePipelineCapturing(tabId, rt, line, telemetry, stdin)
                            }
                        )
                        val (_, lines) = evaluator.evaluateScript(cmd)
                        appendLines(tabId, lines)
                    }
                } else {
                    val segments = ShellCommandParser.splitChainedCommands(cmd)
                    var lastExit = 0
                    for ((op, segment) in segments) {
                        if (op == "&&" && lastExit != 0) continue
                        if (op == "||" && lastExit == 0) continue
                        lastExit = executePipelineSegment(tabId, rt, segment, telemetry, streamOutput = true).first
                        rt.envVars["?"] = lastExit.toString()
                    }
                }
            } finally {
                refreshPackageCounts()
                updateTab(tabId) { it.copy(isRunningProcess = false, runningCommandLabel = "") }
                notifyTabsChanged()
            }
        }
        rt.activeJob = job
    }

    private suspend fun executePipelineCapturing(
        tabId: String,
        rt: RuntimeSessionData,
        segment: String,
        telemetry: SystemTelemetry,
        initialStdin: String?
    ): Pair<Int, List<String>> = executePipelineSegment(
        tabId = tabId,
        rt = rt,
        segment = segment,
        telemetry = telemetry,
        streamOutput = false,
        initialStdin = initialStdin
    )

    private suspend fun executePipelineSegment(
        tabId: String,
        rt: RuntimeSessionData,
        segment: String,
        telemetry: SystemTelemetry,
        streamOutput: Boolean,
        initialStdin: String? = null
    ): Pair<Int, List<String>> {
        val redir = ShellCommandParser.extractRedirections(segment)
        val resolvePath: (String) -> File = { p -> packageManager.resolveTerminalPath(p, rt.cwd.absolutePath) }
        val pipeParts = ShellCommandParser.splitByPipeOutsideQuotes(redir.command)
        var pipedInput: String? = if (redir.stdinFile != null) {
            val f = resolvePath(redir.stdinFile)
            if (f.exists() && f.isFile) f.readText() else null
        } else {
            initialStdin
        }
        var lastExit = 0
        val finalCaptured = mutableListOf<String>()

        for ((idx, stageRaw) in pipeParts.withIndex()) {
            val isLastStage = idx == pipeParts.lastIndex
            val stageExpanded = ShellCommandParser.expandAliasesAndEnv(stageRaw.trim(), rt.envVars, rt.aliases)
            val rawTokens = ShellCommandParser.tokenizeShellArgs(stageExpanded)
            val tokens = ShellCommandParser.expandTokenGlobs(rawTokens, resolvePath)
            if (tokens.isEmpty()) continue

            val verb = tokens[0]
            val args = tokens.drop(1)
            val captureOutput = !streamOutput || !isLastStage || redir.stdoutFile != null || redir.stderrFile != null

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
            if (isLastStage) {
                if (redir.stdoutFile != null) {
                    val outFile = resolvePath(redir.stdoutFile)
                    withContext(Dispatchers.IO) {
                        outFile.parentFile?.mkdirs()
                        val capturedOut = pipedInput.orEmpty()
                        val textToWrite = if (capturedOut.isEmpty()) "" else "$capturedOut\n"
                        if (redir.stdoutAppend) outFile.appendText(textToWrite) else outFile.writeText(textToWrite)
                    }
                } else if (streamOutput && stageResult.capturedLines.isNotEmpty()) {
                    appendLines(tabId, stageResult.capturedLines)
                } else if (!streamOutput) {
                    finalCaptured.addAll(stageResult.capturedLines)
                }
            }
        }
        return lastExit to finalCaptured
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
        val nativeReady = nativeRuntime.isNativeRootfsReady()
        val useProot = _uiState.value.engineMode == TermuxEngineMode.NATIVE_PROOT && nativeReady

        when (verb) {
            "clear", "cls" -> {
                updateTab(tabId) { it.copy(lines = emptyList()) }
                return SingleCmdResult(emptyList(), 0)
            }
            "packages", "drawer", "inspector" -> {
                val target = if (_uiState.value.requestedDrawerTab == "PACKAGES") null else "PACKAGES"
                requestDrawerTab(target)
                return SingleCmdResult(emptyList(), 0)
            }
            "newtab" -> {
                openNewTab(TerminalProfile.TERMUX_BASH)
                return SingleCmdResult(emptyList(), 0)
            }
            "extrakeys", "keys" -> {
                toggleExtraKeysBar()
                return SingleCmdResult(emptyList(), 0)
            }
            "exit" -> {
                closeTab(tabId)
                return SingleCmdResult(emptyList(), 0)
            }
            "help" -> return SingleCmdResult(buildHelpLines())
            "pwd" -> return SingleCmdResult(listOf(rt.cwd.absolutePath))
            "true", ":" -> return SingleCmdResult(emptyList(), 0)
            "false" -> return SingleCmdResult(emptyList(), 1)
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
                if (args.isEmpty()) {
                    return SingleCmdResult(rt.envVars.entries.map { "declare -x ${it.key}=\"${it.value}\"" })
                }
                args.forEach { entry ->
                    if (entry.contains('=')) {
                        val k = entry.substringBefore('=').trim()
                        val v = entry.substringAfter('=').trim().trim('"', '\'')
                        if (k.isNotBlank()) {
                            rt.envVars[k] = v
                            dbStore.setEnvVar(k, v)
                        }
                    }
                }
                return SingleCmdResult(emptyList(), 0)
            }
            "unset" -> {
                args.forEach { k ->
                    rt.envVars.remove(k)
                    dbStore.removeEnvVar(k)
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
                        val k = a.substringBefore('=').trim()
                        val v = a.substringAfter('=').trim().trim('\'', '"')
                        if (k.isNotBlank()) {
                            rt.aliases[k] = v
                            dbStore.setAlias(k, v)
                        }
                    }
                }
                return SingleCmdResult(emptyList(), 0)
            }
            "unalias" -> {
                args.forEach { k ->
                    rt.aliases.remove(k)
                    dbStore.removeAlias(k)
                }
                return SingleCmdResult(emptyList(), 0)
            }
            "history" -> {
                val hist = _uiState.value.tabs.firstOrNull { it.id == tabId }?.commandHistory.orEmpty()
                return SingleCmdResult(hist.mapIndexed { idx, c -> String.format(Locale.US, "%4d  %s", idx + 1, c) })
            }
            "which", "type" -> {
                val target = args.firstOrNull().orEmpty()
                val nativeBin = File(nativeRuntime.binDir, target)
                val bin = File(packageManager.binDir, target)
                val sysBin = File("/system/bin", target)
                return when {
                    target in rt.aliases -> SingleCmdResult(listOf("$target: aliased to '${rt.aliases[target]}'"))
                    useProot && nativeBin.exists() -> SingleCmdResult(listOf("/data/data/com.termux/files/usr/bin/$target"))
                    bin.exists() -> SingleCmdResult(listOf(bin.absolutePath))
                    sysBin.exists() -> SingleCmdResult(listOf(sysBin.absolutePath))
                    else -> SingleCmdResult(listOf(AnsiParser.red("$target not found")), 1)
                }
            }
            "nano" -> {
                if (!packageManager.isCommandAvailable("nano")) {
                    return SingleCmdResult(listOf(AnsiParser.yellow("The program nano is not installed. Install it by executing:\n pkg install nano")), 127)
                }
                val fileArg = args.firstOrNull() ?: "untitled.txt"
                val file = resolvePath(fileArg)
                val initial = if (file.exists() && file.isFile) file.readText() else ""
                updateTab(tabId) {
                    it.copy(nanoEditor = NanoEditorState(filePath = file.absolutePath, displayName = file.name, content = initial))
                }
                return SingleCmdResult(emptyList(), 0)
            }
            "pkg", "apt", "apt-get" -> {
                val op = packageManager.handlePkgOrAptCommand(verb, args, nativeRootfsActive = nativeReady)
                if (op.pendingConfirmCommand != null && op.requiresConfirmationPrompt != null) {
                    rt.pendingConfirmCommand = op.pendingConfirmCommand
                    updateTab(tabId) { it.copy(awaitingStdinPrompt = op.requiresConfirmationPrompt) }
                }
                return SingleCmdResult(op.lines, op.exitCode)
            }
            "dpkg", "dpkg-deb" -> {
                val op = packageManager.handleDpkgCommand(args, resolvePath, nativeRootfsActive = nativeReady)
                return SingleCmdResult(op.lines, op.exitCode)
            }
        }

        // DeskDroid Windows 11 OS Bridge (open, apps, systeminfo, tasklist, ipconfig, web, shutdown, lock, restart, gpedit)
        val bridgeLines = onDeskDroidBridge(rawLine)
        if (bridgeLines != null) {
            return SingleCmdResult(bridgeLines, 0)
        }

        // Execute bash/sh scripts (e.g. `bash myscript.sh arg1` or `./myscript.sh`)
        if ((verb == "bash" || verb == "sh") && args.firstOrNull()?.endsWith(".sh") == true) {
            return executeShellScriptFile(tabId, rt, args.first(), args.drop(1), stdinText, telemetry, useProot, streamDirectly)
        }
        if ((verb.startsWith("./") || verb.startsWith("/")) && verb.endsWith(".sh")) {
            return executeShellScriptFile(tabId, rt, verb, args, stdinText, telemetry, useProot, streamDirectly)
        }
        if ((verb == "bash" || verb == "sh") && args.firstOrNull() == "-c" && args.size >= 2) {
            val inlineScript = args.drop(1).joinToString(" ")
            return if (useProot) {
                runInPRoot(tabId, rt, inlineScript, stdinText, streamDirectly)
            } else {
                val evaluator = BashScriptEvaluator(resolvePath, { rt.envVars }, { rt.aliases }) { line, s ->
                    executePipelineCapturing(tabId, rt, line, telemetry, s)
                }
                val (code, out) = evaluator.evaluateScript(inlineScript, emptyList(), stdinText)
                SingleCmdResult(out, code)
            }
        }

        // In Native PRoot mode, prefer authentic Termux ARM64 ELF binaries when installed in termux_root/usr/bin
        if (useProot && !apiBridge.isHandledCommand(verb) && File(nativeRuntime.binDir, verb).exists()) {
            return runInPRoot(tabId, rt, rawLine, stdinText, streamDirectly)
        }

        // Userspace / Built-in Engine Commands (including Termux-API, Python 3, Node V8, Git, SQLite3, jq, sed, awk, etc.)
        if (userspaceTools.isHandledTool(verb)) {
            val isOptionalPackageTool = verb in setOf("jq", "sqlite3", "cowsay", "figlet", "neofetch", "screenfetch", "tree", "htop")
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
            val res = userspaceTools.execute(verb, args, stdinText, rt.cwd, rt.envVars, telemetry, resolvePath)
            return SingleCmdResult(res.lines, res.exitCode)
        }

        // Built-in core POSIX commands when not routed to PRoot
        when (verb) {
            "echo" -> return SingleCmdResult(listOf(args.joinToString(" ")))
            "whoami" -> return SingleCmdResult(listOf(rt.envVars["USER"] ?: "u0_a104"))
            "date" -> return SingleCmdResult(listOf(SimpleDateFormat("EEE MMM dd HH:mm:ss z yyyy", Locale.US).format(Date())))
            "ls", "dir" -> return SingleCmdResult(runLs(args, rt.cwd, resolvePath))
            "cat" -> return SingleCmdResult(runCat(args, stdinText, resolvePath))
            "mkdir" -> {
                args.filterNot { it.startsWith("-") }.forEach { resolvePath(it).mkdirs() }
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
                args.filterNot { it.startsWith("-") }.forEach { path ->
                    val f = resolvePath(path)
                    if (f.exists()) if (f.isDirectory && recursive) f.deleteRecursively() else f.delete()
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
        }

        if (useProot) {
            return runInPRoot(tabId, rt, rawLine, stdinText, streamDirectly)
        }
        return runSystemShellProcess(tabId, rt, rawLine, stdinText, streamDirectly)
    }

    private suspend fun executeShellScriptFile(
        tabId: String,
        rt: RuntimeSessionData,
        scriptPath: String,
        scriptArgs: List<String>,
        stdinText: String?,
        telemetry: SystemTelemetry,
        useProot: Boolean,
        streamDirectly: Boolean
    ): SingleCmdResult {
        val file = packageManager.resolveTerminalPath(scriptPath, rt.cwd.absolutePath)
        if (!file.exists() || !file.isFile) {
            return SingleCmdResult(listOf(AnsiParser.red("bash: $scriptPath: No such file or directory")), 127)
        }
        if (useProot) {
            val argJoined = scriptArgs.joinToString(" ") { "'${it.replace("'", "'\"'\"'")}'" }
            return runInPRoot(tabId, rt, "bash '${file.absolutePath}' $argJoined".trim(), stdinText, streamDirectly)
        }
        val evaluator = BashScriptEvaluator(
            resolvePath = { p -> packageManager.resolveTerminalPath(p, rt.cwd.absolutePath) },
            envProvider = { rt.envVars },
            aliasProvider = { rt.aliases },
            executePipeline = { line, stdin ->
                executePipelineCapturing(tabId, rt, line, telemetry, stdin)
            }
        )
        val (code, out) = evaluator.evaluateScript(file.readText(), scriptArgs, stdinText)
        if (streamDirectly && out.isNotEmpty()) {
            appendLines(tabId, out)
            return SingleCmdResult(emptyList(), code)
        }
        return SingleCmdResult(out, code)
    }

    private suspend fun runInPRoot(
        tabId: String,
        rt: RuntimeSessionData,
        commandLine: String,
        stdinText: String?,
        streamDirectly: Boolean
    ): SingleCmdResult = withContext(Dispatchers.IO) {
        runCatching {
            val captured = mutableListOf<String>()
            val (code, _) = nativeRuntime.runPRootCommandSync(
                command = commandLine,
                cwd = rt.cwd,
                envVars = rt.envVars,
                aliases = rt.aliases,
                stdinText = stdinText,
                onStreamLine = { line ->
                    if (streamDirectly) appendLines(tabId, listOf(line)) else captured.add(line)
                },
                onProcessStarted = { proc -> rt.activeProcess = proc }
            )
            rt.activeProcess = null
            SingleCmdResult(if (streamDirectly) emptyList() else captured, code)
        }.getOrElse { err ->
            rt.activeProcess = null
            SingleCmdResult(listOf(AnsiParser.red("proot: ${err.message ?: "execution error"}")), 1)
        }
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
                    if (streamDirectly) appendLines(tabId, listOf(line)) else captured.add(line)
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

    private fun runCat(args: List<String>, stdinText: String?, resolvePath: (String) -> File): List<String> {
        if (args.isEmpty()) return stdinText?.split('\n') ?: listOf("Usage: cat <file>")
        val out = mutableListOf<String>()
        args.filterNot { it.startsWith("-") }.forEach { path ->
            val f = resolvePath(path)
            if (!f.exists() || f.isDirectory) out.add(AnsiParser.red("cat: $path: No such file or is directory"))
            else out.addAll(f.readLines().take(400))
        }
        return out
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
            AnsiParser.cyan("DeskDroid OS") + AnsiParser.dim(" • Termux Room Terminal"),
            AnsiParser.dim("Auto-saved in Room DB (pkg, env, alias, tabs)  |  ~/storage/shared"),
            AnsiParser.dim("Commands: pkg, python3, node, git, packages, clear, help")
        )
        TerminalProfile.ANDROID_SH -> listOf(
            AnsiParser.green("DeskDroid OS") + AnsiParser.dim(" • Android Shell (/system/bin/sh)")
        )
        TerminalProfile.WINDOWS_CMD -> listOf(
            AnsiParser.cyan("DeskDroid OS") + AnsiParser.dim(" • Command Prompt [11.0.26100]  |  help")
        )
    }

    private fun buildPromptLabel(profile: TerminalProfile, displayCwd: String): String = when (profile) {
        TerminalProfile.TERMUX_BASH -> {
            if (displayCwd == "~") "${AnsiParser.green("DeskDroid OS")} \$ "
            else "${AnsiParser.green("DeskDroid OS")} ${AnsiParser.blue(displayCwd)} \$ "
        }
        TerminalProfile.ANDROID_SH -> "${AnsiParser.cyan("DeskDroid OS")} ${AnsiParser.dim(displayCwd)} \$ "
        TerminalProfile.WINDOWS_CMD -> "DeskDroid OS ${displayCwd.removePrefix("~/").replace('/', '\\')}> "
    }

    private fun buildHelpLines(): List<String> = listOf(
        AnsiParser.bold(AnsiParser.cyan("Termux & Windows Terminal Commands (Room DB Persisted):")),
        "  ${AnsiParser.green("Packages:")}  pkg update | upgrade | search | show | install | remove | list-all",
        "             apt update | install <pkg> | dpkg -l | dpkg -i <file.deb>",
        "  ${AnsiParser.green("Runtimes:")}  python3 <file.py|-c>, pip list/install, node <file.js|-e>, git <cmd>",
        "  ${AnsiParser.green("Bash/Text:")} bash <script.sh>, if/for/while/case, sed, awk, jq, sqlite3, grep",
        "  ${AnsiParser.green("Termux-API:")}termux-battery-status, termux-clipboard-get/set, termux-toast, termux-location,",
        "             termux-vibrate, termux-notification, termux-camera-info, termux-wifi-connectioninfo",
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

    private fun refreshPackageCounts() {
        val cat = packageManager.loadCatalog()
        _uiState.update {
            it.copy(
                packageCatalog = cat,
                installedPackagesCount = cat.count { p -> p.isInstalled },
                availablePackagesCount = cat.size,
                repoLastSyncedLabel = packageManager.getLastSyncedLabelBlocking()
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
