package com.example.ui.apps

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AnsiTerminalLine
import com.example.model.NanoEditorState
import com.example.model.TerminalBootstrapStatus
import com.example.model.TerminalProfile
import com.example.model.TerminalTabSession
import com.example.model.TerminalUiState
import com.example.model.TermuxEngineMode
import com.example.system.terminal.AnsiParser
import com.example.ui.components.Win11PivotTab
import com.example.ui.theme.CoolGray
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassElevated
import com.example.ui.theme.IceWhite
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ShutdownRed
import com.example.ui.theme.WinControlAlt
import com.example.ui.theme.WinControlFill
import com.example.ui.theme.WinTextMuted
import kotlinx.coroutines.launch

@Composable
fun TerminalWindow(
    uiState: TerminalUiState,
    onEnsureBootstrapped: (Boolean) -> Unit,
    onOpenTab: (TerminalProfile) -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onClearTab: () -> Unit,
    onAdjustFontSize: (Float) -> Unit,
    onToggleExtraKeysBar: () -> Unit,
    onToggleCtrl: (Boolean) -> Unit,
    onToggleAlt: (Boolean) -> Unit,
    onConsumeSingleModifiers: () -> Unit,
    onInterruptProcess: () -> Unit,
    onSendEof: () -> Unit,
    onAutocomplete: (String) -> String,
    onClearAutocomplete: () -> Unit,
    onNanoChange: (String) -> Unit,
    onNanoSave: () -> Unit,
    onNanoClose: (Boolean) -> Unit,
    onCopyAll: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onSubmitInput: (String) -> Unit,
    onToggleEngineMode: () -> Unit = {},
    onInstallNativeBootstrap: () -> Unit = {},
    onSyncRepos: () -> Unit = {},
    onInstallPackage: (String) -> Unit = {},
    onRemovePackage: (String) -> Unit = {},
    onUpsertEnvVar: (String, String) -> Unit = { _, _ -> },
    onRemoveEnvVar: (String) -> Unit = {},
    onUpsertAlias: (String, String) -> Unit = { _, _ -> },
    onRemoveAlias: (String) -> Unit = {},
    onClearHistory: () -> Unit = {}
) {
    LaunchedEffect(Unit) {
        onEnsureBootstrapped(false)
    }

    var showInspectorDrawer by remember { mutableStateOf(false) }
    var activeInspectorTab by remember { mutableStateOf(TerminalInspectorTab.PACKAGES) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianDeep)
    ) {
        TerminalTabStrip(
            uiState = uiState,
            showInspectorDrawer = showInspectorDrawer,
            activeInspectorTab = activeInspectorTab,
            onTogglePackagesDrawer = {
                if (showInspectorDrawer && activeInspectorTab == TerminalInspectorTab.PACKAGES) {
                    showInspectorDrawer = false
                } else {
                    activeInspectorTab = TerminalInspectorTab.PACKAGES
                    showInspectorDrawer = true
                }
            },
            onToggleHistoryDrawer = {
                if (showInspectorDrawer && activeInspectorTab == TerminalInspectorTab.HISTORY) {
                    showInspectorDrawer = false
                } else {
                    activeInspectorTab = TerminalInspectorTab.HISTORY
                    showInspectorDrawer = true
                }
            },
            onToggleEngineMode = onToggleEngineMode,
            onOpenTab = onOpenTab,
            onSelectTab = onSelectTab,
            onCloseTab = onCloseTab,
            onClearTab = onClearTab,
            onAdjustFontSize = onAdjustFontSize,
            onToggleExtraKeysBar = onToggleExtraKeysBar,
            onCopyAll = {
                val raw = uiState.activeTab?.lines?.joinToString("\n") { it.rawText }.orEmpty()
                onCopyAll(raw)
            },
            onRebootstrap = { onEnsureBootstrapped(true) }
        )

        HorizontalDivider(color = GlassBorder)

        when (uiState.bootstrapStatus) {
            TerminalBootstrapStatus.NOT_INITIALIZED,
            TerminalBootstrapStatus.INITIALIZING -> {
                BootstrapProgressPane(
                    progress = uiState.bootstrapProgress,
                    stepLabel = uiState.bootstrapStepLabel,
                    error = null,
                    onRetry = { onEnsureBootstrapped(true) },
                    modifier = Modifier.weight(1f)
                )
            }
            TerminalBootstrapStatus.ERROR -> {
                BootstrapProgressPane(
                    progress = uiState.bootstrapProgress,
                    stepLabel = uiState.bootstrapStepLabel,
                    error = uiState.bootstrapError ?: "Bootstrap failed",
                    onRetry = { onEnsureBootstrapped(true) },
                    modifier = Modifier.weight(1f)
                )
            }
            TerminalBootstrapStatus.READY -> {
                val activeTab = uiState.activeTab
                if (activeTab != null) {
                    val nano = activeTab.nanoEditor
                    if (nano != null) {
                        NanoEditorPane(
                            nano = nano,
                            fontSizeSp = uiState.fontSizeSp,
                            onChange = onNanoChange,
                            onSave = onNanoSave,
                            onExit = onNanoClose,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        ActiveTerminalSessionPane(
                            uiState = uiState,
                            tab = activeTab,
                            showInspectorDrawer = showInspectorDrawer,
                            activeInspectorTab = activeInspectorTab,
                            onSelectInspectorTab = { activeInspectorTab = it },
                            onDismissInspectorDrawer = { showInspectorDrawer = false },
                            onToggleEngineMode = onToggleEngineMode,
                            onInstallNativeBootstrap = onInstallNativeBootstrap,
                            onSyncRepos = onSyncRepos,
                            onInstallPackage = onInstallPackage,
                            onRemovePackage = onRemovePackage,
                            onUpsertEnvVar = onUpsertEnvVar,
                            onRemoveEnvVar = onRemoveEnvVar,
                            onUpsertAlias = onUpsertAlias,
                            onRemoveAlias = onRemoveAlias,
                            onClearHistory = onClearHistory,
                            onInterruptProcess = onInterruptProcess,
                            onSendEof = onSendEof,
                            onClearTab = onClearTab,
                            onToggleCtrl = onToggleCtrl,
                            onToggleAlt = onToggleAlt,
                            onConsumeSingleModifiers = onConsumeSingleModifiers,
                            onAutocomplete = onAutocomplete,
                            onClearAutocomplete = onClearAutocomplete,
                            onOpenUrl = onOpenUrl,
                            onSubmitInput = onSubmitInput,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TerminalTabStrip(
    uiState: TerminalUiState,
    showInspectorDrawer: Boolean,
    activeInspectorTab: TerminalInspectorTab,
    onTogglePackagesDrawer: () -> Unit,
    onToggleHistoryDrawer: () -> Unit,
    onToggleEngineMode: () -> Unit,
    onOpenTab: (TerminalProfile) -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onClearTab: () -> Unit,
    onAdjustFontSize: (Float) -> Unit,
    onToggleExtraKeysBar: () -> Unit,
    onCopyAll: () -> Unit,
    onRebootstrap: () -> Unit
) {
    var showProfileMenu by remember { mutableStateOf(false) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .background(Color(0xFF1A1A1A))
            .padding(horizontal = 6.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState())
        ) {
            uiState.tabs.forEachIndexed { idx, tab ->
                val selected = tab.id == uiState.activeTab?.id
                Box(
                    modifier = Modifier
                        .height(28.dp)
                        .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                        .background(if (selected) ObsidianDeep else Color(0xFF252525))
                        .border(
                            width = 1.dp,
                            color = if (selected) GlassBorder else Color.Transparent,
                            shape = RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)
                        )
                        .clickable { onSelectTab(tab.id) }
                        .padding(horizontal = 7.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Text(
                            text = tab.profile.shortBadge,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (tab.isRunningProcess) EmeraldSuccess else CyanAccent
                        )
                        Text(
                            text = "${tab.title} ${if (idx > 0) "#${idx + 1}" else ""}".trim(),
                            fontSize = 10.5.sp,
                            color = if (selected) IceWhite else CoolGray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (tab.isRunningProcess) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldSuccess)
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close tab",
                            tint = WinTextMuted,
                            modifier = Modifier
                                .size(14.dp)
                                .clickable { onCloseTab(tab.id) }
                        )
                    }
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(CyanAccent)
                        )
                    }
                }
            }

            IconButton(
                onClick = { onOpenTab(TerminalProfile.TERMUX_BASH) },
                modifier = Modifier.size(30.dp).testTag("terminal_tab_add")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "New Termux tab", tint = IceWhite, modifier = Modifier.size(16.dp))
            }

            Box {
                IconButton(
                    onClick = { showProfileMenu = true },
                    modifier = Modifier.size(28.dp).testTag("terminal_profile_menu")
                ) {
                    Icon(Icons.Rounded.ArrowDropDown, contentDescription = "Choose shell profile", tint = CoolGray, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(
                    expanded = showProfileMenu,
                    onDismissRequest = { showProfileMenu = false },
                    modifier = Modifier.background(GlassElevated)
                ) {
                    TerminalProfile.entries.forEach { profile ->
                        DropdownMenuItem(
                            text = { Text("${profile.shortBadge}  ${profile.displayName}", color = IceWhite) },
                            onClick = {
                                showProfileMenu = false
                                onOpenTab(profile)
                            }
                        )
                    }
                    HorizontalDivider(color = GlassBorder)
                    DropdownMenuItem(
                        text = { Text("Repair / Re-sync Termux Bootstrap", color = CyanAccent) },
                        leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp)) },
                        onClick = {
                            showProfileMenu = false
                            onRebootstrap()
                        }
                    )
                }
            }
        }

        // Compact Terminal Toolbar
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (uiState.engineMode == TermuxEngineMode.NATIVE_PROOT) "PRoot" else "Engine",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = if (uiState.engineMode == TermuxEngineMode.NATIVE_PROOT) EmeraldSuccess else CyanAccent,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(WinControlFill)
                    .clickable { onToggleEngineMode() }
                    .padding(horizontal = 5.dp, vertical = 2.dp)
                    .padding(end = 2.dp)
            )
            Text(
                text = "pkg:${uiState.installedPackagesCount}",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 9.sp,
                color = EmeraldSuccess,
                modifier = Modifier
                    .clickable { onTogglePackagesDrawer() }
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
            IconButton(
                onClick = onTogglePackagesDrawer,
                modifier = Modifier.size(26.dp).testTag("terminal_packages_toggle")
            ) {
                Icon(
                    Icons.Rounded.Inventory2,
                    contentDescription = "Packages and Env Drawer",
                    tint = if (showInspectorDrawer && activeInspectorTab != TerminalInspectorTab.HISTORY) CyanAccent else CoolGray,
                    modifier = Modifier.size(14.dp)
                )
            }
            IconButton(onClick = { onAdjustFontSize(-1f) }, modifier = Modifier.size(24.dp)) {
                Icon(Icons.Rounded.ZoomOut, contentDescription = "Decrease font", tint = CoolGray, modifier = Modifier.size(14.dp))
            }
            IconButton(onClick = { onAdjustFontSize(1f) }, modifier = Modifier.size(24.dp)) {
                Icon(Icons.Rounded.ZoomIn, contentDescription = "Increase font", tint = CoolGray, modifier = Modifier.size(14.dp))
            }
            IconButton(
                onClick = onToggleHistoryDrawer,
                modifier = Modifier.size(24.dp).testTag("terminal_history_toggle")
            ) {
                Icon(
                    Icons.Rounded.History,
                    contentDescription = "Command History",
                    tint = if (showInspectorDrawer && activeInspectorTab == TerminalInspectorTab.HISTORY) CyanAccent else CoolGray,
                    modifier = Modifier.size(14.dp)
                )
            }
            IconButton(onClick = onToggleExtraKeysBar, modifier = Modifier.size(24.dp)) {
                Icon(
                    Icons.Rounded.Keyboard,
                    contentDescription = "Toggle extra keys",
                    tint = if (uiState.showExtraKeysBar) CyanAccent else WinTextMuted,
                    modifier = Modifier.size(14.dp)
                )
            }
            IconButton(onClick = onCopyAll, modifier = Modifier.size(24.dp)) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy terminal output", tint = CoolGray, modifier = Modifier.size(13.dp))
            }
            IconButton(onClick = onClearTab, modifier = Modifier.size(24.dp)) {
                Icon(Icons.Rounded.ClearAll, contentDescription = "Clear terminal", tint = CoolGray, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun BootstrapProgressPane(
    progress: Float,
    stepLabel: String,
    error: String?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF161616))
                .border(1.dp, GlassBorder, RoundedCornerShape(10.dp))
                .padding(20.dp)
        ) {
            Text(
                text = "Termux Bootstrap Environment",
                style = MaterialTheme.typography.titleMedium,
                color = IceWhite
            )
            Text(
                text = error ?: stepLabel,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 12.sp,
                color = if (error != null) ShutdownRed else CyanAccent
            )
            if (error == null) {
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    color = CyanAccent,
                    trackColor = WinControlFill,
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp))
                )
            } else {
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = ObsidianDeep)
                ) {
                    Text("Retry Bootstrap")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveTerminalSessionPane(
    uiState: TerminalUiState,
    tab: TerminalTabSession,
    showInspectorDrawer: Boolean,
    activeInspectorTab: TerminalInspectorTab,
    onSelectInspectorTab: (TerminalInspectorTab) -> Unit,
    onDismissInspectorDrawer: () -> Unit,
    onToggleEngineMode: () -> Unit,
    onInstallNativeBootstrap: () -> Unit,
    onSyncRepos: () -> Unit,
    onInstallPackage: (String) -> Unit,
    onRemovePackage: (String) -> Unit,
    onUpsertEnvVar: (String, String) -> Unit,
    onRemoveEnvVar: (String) -> Unit,
    onUpsertAlias: (String, String) -> Unit,
    onRemoveAlias: (String) -> Unit,
    onClearHistory: () -> Unit,
    onInterruptProcess: () -> Unit,
    onSendEof: () -> Unit,
    onClearTab: () -> Unit,
    onToggleCtrl: (Boolean) -> Unit,
    onToggleAlt: (Boolean) -> Unit,
    onConsumeSingleModifiers: () -> Unit,
    onAutocomplete: (String) -> String,
    onClearAutocomplete: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onSubmitInput: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var inputField by remember(tab.id) { mutableStateOf(TextFieldValue("")) }
    var historyIndex by remember(tab.id) { mutableIntStateOf(-1) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(tab.lines.size, tab.id) {
        if (tab.lines.isNotEmpty()) {
            listState.scrollToItem(tab.lines.lastIndex)
        }
    }

    val promptAnnotated = remember(tab.promptLabel, tab.awaitingStdinPrompt, tab.isRunningProcess) {
        val raw = when {
            tab.awaitingStdinPrompt != null -> tab.awaitingStdinPrompt
            tab.isRunningProcess -> AnsiParser.cyan("[stdin]> ")
            else -> tab.promptLabel
        }
        buildAnsiAnnotatedString(AnsiParser.parseLine(raw), onOpenUrl)
    }

    fun submitCurrent() {
        val text = inputField.text
        inputField = TextFieldValue("")
        historyIndex = -1
        onSubmitInput(text)
    }

    fun navigateHistory(up: Boolean) {
        val hist = tab.commandHistory
        if (hist.isEmpty()) return
        historyIndex = if (up) {
            if (historyIndex == -1) hist.lastIndex else (historyIndex - 1).coerceAtLeast(0)
        } else {
            if (historyIndex == -1) -1 else if (historyIndex >= hist.lastIndex) -1 else historyIndex + 1
        }
        val nextText = if (historyIndex in hist.indices) hist[historyIndex] else ""
        inputField = TextFieldValue(nextText, TextRange(nextText.length))
    }

    fun handleSpecialCombo(keyChar: Char): Boolean {
        if (uiState.ctrlArmed) {
            when (keyChar.lowercaseChar()) {
                'c' -> {
                    onInterruptProcess()
                    inputField = TextFieldValue("")
                    onConsumeSingleModifiers()
                    return true
                }
                'd' -> {
                    onSendEof()
                    onConsumeSingleModifiers()
                    return true
                }
                'l' -> {
                    onClearTab()
                    onConsumeSingleModifiers()
                    return true
                }
            }
            onConsumeSingleModifiers()
        }
        return false
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Quick Termux starter strip
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF141414))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            listOf(
                "pkg update",
                "pkg list-all",
                "python3 -c \"print(2**10)\"",
                "termux-battery-status",
                "neofetch",
                "ls -la ~/storage",
                "termux-info",
                "help"
            ).forEach { quick ->
                Win11PivotTab(
                    selected = false,
                    label = quick,
                    onClick = { onSubmitInput(quick) }
                )
            }
        }

        // Collapsible Room-backed Termux Inspector Drawer (Packages, Env & Aliases, History)
        AnimatedVisibility(visible = showInspectorDrawer) {
            TermuxInspectorDrawer(
                uiState = uiState,
                tab = tab,
                selectedInspectorTab = activeInspectorTab,
                onSelectInspectorTab = onSelectInspectorTab,
                onClose = onDismissInspectorDrawer,
                onToggleEngineMode = onToggleEngineMode,
                onInstallNativeBootstrap = onInstallNativeBootstrap,
                onSyncRepos = onSyncRepos,
                onInstallPackage = onInstallPackage,
                onRemovePackage = onRemovePackage,
                onUpsertEnvVar = onUpsertEnvVar,
                onRemoveEnvVar = onRemoveEnvVar,
                onUpsertAlias = onUpsertAlias,
                onRemoveAlias = onRemoveAlias,
                onClearHistory = onClearHistory,
                onPickCommand = { cmd ->
                    inputField = TextFieldValue(cmd, TextRange(cmd.length))
                    onDismissInspectorDrawer()
                }
            )
        }

        SelectionContainer(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(1.5.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                items(tab.lines, key = { it.id }) { line ->
                    val annotated = remember(line.id, line.rawText) {
                        buildAnsiAnnotatedString(line, onOpenUrl)
                    }
                    Text(
                        text = annotated,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = uiState.fontSizeSp.sp,
                        lineHeight = (uiState.fontSizeSp + 3.5f).sp,
                        softWrap = true,
                        color = Color(0xFFDCDCDC),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // TAB Autocomplete chips (wraps onto multiple lines cleanly)
        AnimatedVisibility(visible = uiState.autocompleteSuggestions.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1B1B1B))
                    .heightIn(max = 76.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                uiState.autocompleteSuggestions.forEach { suggestion ->
                    Text(
                        text = suggestion,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        color = CyanAccent,
                        softWrap = true,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(WinControlFill)
                            .clickable {
                                val tokens = inputField.text.split(' ').toMutableList()
                                if (tokens.isEmpty()) tokens.add(suggestion) else tokens[tokens.lastIndex] = suggestion
                                val updated = tokens.joinToString(" ")
                                inputField = TextFieldValue(updated, TextRange(updated.length))
                                onClearAutocomplete()
                            }
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
        }

        // Wrapping Prompt & Multi-Line Command Input Bar
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF151515))
                .border(1.dp, GlassBorder)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(
                text = promptAnnotated,
                fontFamily = JetBrainsMonoFamily,
                fontSize = (uiState.fontSizeSp - 0.5f).coerceAtLeast(9f).sp,
                lineHeight = (uiState.fontSizeSp + 2.5f).sp,
                softWrap = true,
                color = EmeraldSuccess,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (tab.isRunningProcess) "> " else "$ ",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = uiState.fontSizeSp.sp,
                    lineHeight = (uiState.fontSizeSp + 3.5f).sp,
                    fontWeight = FontWeight.Bold,
                    color = if (tab.isRunningProcess) CyanAccent else EmeraldSuccess,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
                BasicTextField(
                    value = inputField,
                    onValueChange = { next ->
                        val prevText = inputField.text
                        if (uiState.ctrlArmed && next.text.length > prevText.length) {
                            val added = next.text.last()
                            if (handleSpecialCombo(added)) return@BasicTextField
                        }
                        // Execute immediately when soft keyboard inserts a single newline unless escaped with '\'
                        if (next.text.length == prevText.length + 1 && next.text.endsWith('\n') && !prevText.endsWith('\\')) {
                            val cmd = prevText
                            inputField = TextFieldValue("")
                            historyIndex = -1
                            onClearAutocomplete()
                            onSubmitInput(cmd)
                            return@BasicTextField
                        }
                        inputField = next
                        onClearAutocomplete()
                    },
                    singleLine = false,
                    maxLines = 6,
                    textStyle = TextStyle(
                        fontFamily = JetBrainsMonoFamily,
                        color = IceWhite,
                        fontSize = uiState.fontSizeSp.sp,
                        lineHeight = (uiState.fontSizeSp + 3.5f).sp
                    ),
                    cursorBrush = SolidColor(CyanAccent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { submitCurrent() }),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 20.dp, max = 112.dp)
                        .padding(vertical = 2.dp)
                        .onPreviewKeyEvent { ev ->
                            if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                            when {
                                (ev.key == Key.Enter || ev.key == Key.NumPadEnter) && !ev.isShiftPressed -> {
                                    submitCurrent()
                                    true
                                }
                                ev.isCtrlPressed && ev.key == Key.C -> {
                                    onInterruptProcess()
                                    true
                                }
                                ev.isCtrlPressed && ev.key == Key.D -> {
                                    onSendEof()
                                    true
                                }
                                ev.isCtrlPressed && ev.key == Key.L -> {
                                    onClearTab()
                                    true
                                }
                                ev.key == Key.DirectionUp && !inputField.text.contains('\n') -> {
                                    navigateHistory(up = true)
                                    true
                                }
                                ev.key == Key.DirectionDown && !inputField.text.contains('\n') -> {
                                    navigateHistory(up = false)
                                    true
                                }
                                ev.key == Key.Tab -> {
                                    val next = onAutocomplete(inputField.text)
                                    inputField = TextFieldValue(next, TextRange(next.length))
                                    true
                                }
                                else -> false
                            }
                        }
                        .testTag("terminal_input")
                )
                if (tab.isRunningProcess) {
                    IconButton(
                        onClick = onInterruptProcess,
                        modifier = Modifier.size(28.dp).testTag("terminal_stop_btn")
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = "Ctrl+C Stop", tint = ShutdownRed, modifier = Modifier.size(16.dp))
                    }
                }
                IconButton(
                    onClick = { submitCurrent() },
                    modifier = Modifier.size(28.dp).testTag("terminal_run_btn")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Execute command", tint = CyanAccent, modifier = Modifier.size(16.dp))
                }
            }
        }

        // Termux 2-Row Extra-Keys Bar
        AnimatedVisibility(visible = uiState.showExtraKeysBar) {
            TermuxExtraKeysBar(
                ctrlArmed = uiState.ctrlArmed,
                ctrlLocked = uiState.ctrlLocked,
                altArmed = uiState.altArmed,
                altLocked = uiState.altLocked,
                onKeyPress = { keyLabel, isDoubleTap ->
                    when (keyLabel) {
                        "CTRL" -> onToggleCtrl(isDoubleTap)
                        "ALT" -> onToggleAlt(isDoubleTap)
                        "ESC" -> {
                            onClearAutocomplete()
                            inputField = TextFieldValue("")
                        }
                        "TAB" -> {
                            val next = onAutocomplete(inputField.text)
                            inputField = TextFieldValue(next, TextRange(next.length))
                        }
                        "↑" -> navigateHistory(up = true)
                        "↓" -> navigateHistory(up = false)
                        "←" -> {
                            val pos = (inputField.selection.start - 1).coerceAtLeast(0)
                            inputField = inputField.copy(selection = TextRange(pos))
                        }
                        "→" -> {
                            val pos = (inputField.selection.start + 1).coerceAtMost(inputField.text.length)
                            inputField = inputField.copy(selection = TextRange(pos))
                        }
                        "HOME" -> inputField = inputField.copy(selection = TextRange(0))
                        "END" -> inputField = inputField.copy(selection = TextRange(inputField.text.length))
                        "PGUP" -> scope.launch {
                            val target = (listState.firstVisibleItemIndex - 8).coerceAtLeast(0)
                            listState.scrollToItem(target)
                        }
                        "PGDN" -> scope.launch {
                            if (tab.lines.isNotEmpty()) {
                                val target = (listState.firstVisibleItemIndex + 8).coerceAtMost(tab.lines.lastIndex)
                                listState.scrollToItem(target)
                            }
                        }
                        else -> {
                            val cur = inputField.text
                            val pos = inputField.selection.start.coerceIn(0, cur.length)
                            val updated = cur.substring(0, pos) + keyLabel + cur.substring(pos)
                            inputField = TextFieldValue(updated, TextRange(pos + keyLabel.length))
                        }
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TermuxExtraKeysBar(
    ctrlArmed: Boolean,
    ctrlLocked: Boolean,
    altArmed: Boolean,
    altLocked: Boolean,
    onKeyPress: (String, Boolean) -> Unit
) {
    val rows = remember {
        listOf(
            listOf("ESC", "/", "-", "HOME", "↑", "END", "PGUP"),
            listOf("TAB", "CTRL", "ALT", "←", "↓", "→", "PGDN")
        )
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF181818))
            .padding(horizontal = 6.dp, vertical = 5.dp)
            .testTag("terminal_extra_keys")
    ) {
        rows.forEach { rowKeys ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                rowKeys.forEach { key ->
                    val active = (key == "CTRL" && ctrlArmed) || (key == "ALT" && altArmed)
                    val locked = (key == "CTRL" && ctrlLocked) || (key == "ALT" && altLocked)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(30.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(
                                when {
                                    locked -> CyanAccent
                                    active -> WinControlAlt
                                    else -> WinControlFill
                                }
                            )
                            .border(
                                width = 1.dp,
                                color = if (active) CyanAccent else GlassBorder,
                                shape = RoundedCornerShape(5.dp)
                            )
                            .combinedClickable(
                                onClick = { onKeyPress(key, false) },
                                onDoubleClick = { onKeyPress(key, true) }
                            )
                    ) {
                        Text(
                            text = if (locked) "$key*" else key,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (locked) ObsidianDeep else if (active) CyanAccent else IceWhite,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NanoEditorPane(
    nano: NanoEditorState,
    fontSizeSp: Float,
    onChange: (String) -> Unit,
    onSave: () -> Unit,
    onExit: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ObsidianDeep)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(IceWhite)
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = "GNU nano 7.2   File: ${nano.displayName}",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = ObsidianDeep
            )
            Text(
                text = if (nano.isModified) "Modified" else "Saved",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                color = ObsidianDeep
            )
        }

        BasicTextField(
            value = nano.content,
            onValueChange = onChange,
            textStyle = MaterialTheme.typography.labelMedium.copy(
                color = IceWhite,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp + 5f).sp
            ),
            cursorBrush = SolidColor(CyanAccent),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(10.dp)
                .testTag("terminal_nano_editor")
        )

        Text(
            text = nano.statusMessage,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 11.sp,
            color = ObsidianDeep,
            modifier = Modifier
                .fillMaxWidth()
                .background(CoolGray)
                .padding(horizontal = 10.dp, vertical = 3.dp)
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF181818))
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            NanoShortcutChip("^O Write Out", CyanAccent) { onSave() }
            NanoShortcutChip("^X Save & Exit", EmeraldSuccess) { onExit(true) }
            NanoShortcutChip("^Q Discard & Exit", ShutdownRed) { onExit(false) }
            Spacer(Modifier.weight(1f))
            Text(
                text = "${nano.content.lines().size} lines",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                color = WinTextMuted,
                modifier = Modifier.align(Alignment.CenterVertically)
            )
        }
    }
}

@Composable
private fun NanoShortcutChip(label: String, accent: Color, onClick: () -> Unit) {
    Text(
        text = label,
        fontFamily = JetBrainsMonoFamily,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = accent,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(WinControlFill)
            .border(1.dp, GlassBorder, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    )
}

private fun buildAnsiAnnotatedString(
    line: AnsiTerminalLine,
    onOpenUrl: (String) -> Unit
): AnnotatedString = buildAnnotatedString {
    line.spans.forEach { span ->
        val start = length
        append(span.text)
        val end = length
        if (end > start) {
            val fgColor = when {
                span.fgColorArgb != null && span.isDim -> Color(span.fgColorArgb).copy(alpha = 0.65f)
                span.fgColorArgb != null -> Color(span.fgColorArgb)
                span.isDim -> Color(0xFF888888)
                else -> Color.Unspecified
            }
            val bgColor = if (span.bgColorArgb != null) Color(span.bgColorArgb) else Color.Unspecified
            addStyle(
                style = SpanStyle(
                    color = fgColor,
                    background = bgColor,
                    fontWeight = if (span.isBold) FontWeight.Bold else null,
                    fontStyle = if (span.isItalic) FontStyle.Italic else null,
                    textDecoration = if (span.isUnderline) TextDecoration.Underline else null
                ),
                start = start,
                end = end
            )
            if (span.linkUrl != null) {
                addLink(
                    clickable = LinkAnnotation.Clickable(
                        tag = span.linkUrl,
                        styles = TextLinkStyles(
                            style = SpanStyle(
                                color = CyanAccent,
                                textDecoration = TextDecoration.Underline
                            )
                        )
                    ) {
                        onOpenUrl(span.linkUrl)
                    },
                    start = start,
                    end = end
                )
            }
        }
    }
}
