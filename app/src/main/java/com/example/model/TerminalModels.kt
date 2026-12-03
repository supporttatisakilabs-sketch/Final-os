package com.example.model

enum class TerminalProfile(
    val displayName: String,
    val shortBadge: String,
    val defaultShellName: String
) {
    TERMUX_BASH("Termux Bash", ">_", "bash"),
    ANDROID_SH("Android Shell", "$", "/system/bin/sh"),
    WINDOWS_CMD("Command Prompt", "C:\\", "cmd.exe")
}

enum class TerminalBootstrapStatus {
    NOT_INITIALIZED,
    INITIALIZING,
    READY,
    ERROR
}

enum class TermuxEngineMode(val label: String) {
    NATIVE_PROOT("Native PRoot"),
    BUILTIN_ENGINE("Built-in Engine")
}

enum class TermuxExecutionKind(val badgeLabel: String) {
    BUILTIN_ENGINE("Engine Ready"),
    NATIVE_PROOT("PRoot Ready"),
    HYBRID("Hybrid Ready"),
    ELF_REQUIRES_PROOT("Needs Native Rootfs")
}

data class AnsiSpan(
    val text: String,
    val fgColorArgb: Long? = null,
    val bgColorArgb: Long? = null,
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val isUnderline: Boolean = false,
    val isDim: Boolean = false,
    val linkUrl: String? = null
)

data class AnsiTerminalLine(
    val id: String,
    val spans: List<AnsiSpan>,
    val rawText: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isCompactHint: Boolean = false
)

data class TermuxPackageInfo(
    val name: String,
    val version: String,
    val section: String,
    val description: String,
    val sizeKb: Int,
    val installedSizeKb: Int = sizeKb * 2,
    val dependencies: List<String> = emptyList(),
    val provides: List<String> = emptyList(),
    val filenameUrl: String = "",
    val sha256: String = "",
    val homepage: String = "https://packages.termux.org",
    val executionKind: TermuxExecutionKind = TermuxExecutionKind.BUILTIN_ENGINE,
    val isCore: Boolean = false,
    val isInstalled: Boolean = false,
    val installedVersion: String? = null,
    val installedFiles: List<String> = emptyList(),
    val updatedAt: Long = 0L
)

data class TermuxRepoInfo(
    val id: String,
    val url: String,
    val distribution: String,
    val component: String,
    val enabled: Boolean,
    val lastSyncedAt: Long,
    val packageCount: Int
)

data class NanoEditorState(
    val filePath: String,
    val displayName: String,
    val content: String,
    val isModified: Boolean = false,
    val statusMessage: String = "[ New / Loaded ]  ^O Write Out   ^X Exit   ^K Clear"
)

data class TerminalTabSession(
    val id: String,
    val title: String,
    val profile: TerminalProfile,
    val cwd: String,
    val displayCwd: String,
    val promptLabel: String,
    val lines: List<AnsiTerminalLine> = emptyList(),
    val isRunningProcess: Boolean = false,
    val runningCommandLabel: String = "",
    val awaitingStdinPrompt: String? = null,
    val commandHistory: List<String> = emptyList(),
    val nanoEditor: NanoEditorState? = null
)

data class TerminalUiState(
    val bootstrapStatus: TerminalBootstrapStatus = TerminalBootstrapStatus.NOT_INITIALIZED,
    val bootstrapProgress: Float = 0f,
    val bootstrapStepLabel: String = "Preparing Termux prefix...",
    val bootstrapError: String? = null,
    val engineMode: TermuxEngineMode = TermuxEngineMode.BUILTIN_ENGINE,
    val nativeRootfsInstalled: Boolean = false,
    val nativeRootfsDownloading: Boolean = false,
    val nativeRootfsProgress: Float = 0f,
    val nativeRootfsStatusLabel: String = "Built-in Engine active (Native PRoot not downloaded)",
    val repoSyncInProgress: Boolean = false,
    val tabs: List<TerminalTabSession> = emptyList(),
    val activeTabId: String = "",
    val installedPackagesCount: Int = 0,
    val availablePackagesCount: Int = 0,
    val repoLastSyncedLabel: String = "Not synced",
    val packageCatalog: List<TermuxPackageInfo> = emptyList(),
    val repos: List<TermuxRepoInfo> = emptyList(),
    val persistedEnvVars: Map<String, String> = emptyMap(),
    val persistedAliases: Map<String, String> = emptyMap(),
    val fontSizeSp: Float = 10.5f,
    val showExtraKeysBar: Boolean = true,
    val ctrlArmed: Boolean = false,
    val ctrlLocked: Boolean = false,
    val altArmed: Boolean = false,
    val altLocked: Boolean = false,
    val autocompleteSuggestions: List<String> = emptyList(),
    val requestedDrawerTab: String? = null
) {
    val activeTab: TerminalTabSession?
        get() = tabs.firstOrNull { it.id == activeTabId } ?: tabs.firstOrNull()
}
