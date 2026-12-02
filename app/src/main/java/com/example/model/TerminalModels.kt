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
    val timestamp: Long = System.currentTimeMillis()
)

data class TermuxPackageInfo(
    val name: String,
    val version: String,
    val section: String,
    val description: String,
    val sizeKb: Int,
    val dependencies: List<String> = emptyList(),
    val provides: List<String> = emptyList(),
    val homepage: String = "https://packages.termux.dev",
    val isCore: Boolean = false,
    val isInstalled: Boolean = false,
    val installedVersion: String? = null,
    val installedFiles: List<String> = emptyList()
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
    val tabs: List<TerminalTabSession> = emptyList(),
    val activeTabId: String = "",
    val installedPackagesCount: Int = 0,
    val availablePackagesCount: Int = 0,
    val repoLastSyncedLabel: String = "Not synced",
    val fontSizeSp: Float = 10.5f,
    val showExtraKeysBar: Boolean = true,
    val ctrlArmed: Boolean = false,
    val ctrlLocked: Boolean = false,
    val altArmed: Boolean = false,
    val altLocked: Boolean = false,
    val autocompleteSuggestions: List<String> = emptyList()
) {
    val activeTab: TerminalTabSession?
        get() = tabs.firstOrNull { it.id == activeTabId } ?: tabs.firstOrNull()
}
