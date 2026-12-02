package com.example.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.TerminalTabSession
import com.example.model.TerminalUiState
import com.example.model.TermuxEngineMode
import com.example.model.TermuxExecutionKind
import com.example.model.TermuxPackageInfo
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoolGray
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IceWhite
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ShutdownRed
import com.example.ui.theme.WinControlFill
import com.example.ui.theme.WinTextMuted

enum class TerminalInspectorTab(val label: String) {
    PACKAGES("Packages"),
    ENV_ALIAS("Env & Aliases"),
    HISTORY("History")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TermuxInspectorDrawer(
    uiState: TerminalUiState,
    tab: TerminalTabSession,
    selectedInspectorTab: TerminalInspectorTab,
    onSelectInspectorTab: (TerminalInspectorTab) -> Unit,
    onClose: () -> Unit,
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
    onPickCommand: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF171A21))
            .border(1.dp, GlassBorder)
            .heightIn(max = 260.dp)
            .testTag(
                if (selectedInspectorTab == TerminalInspectorTab.HISTORY) "terminal_history_drawer"
                else "terminal_inspector_drawer"
            )
    ) {
        // Drawer Tab Strip
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF12151B))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            TerminalInspectorTab.entries.forEach { entry ->
                val active = entry == selectedInspectorTab
                Text(
                    text = when (entry) {
                        TerminalInspectorTab.PACKAGES -> "Packages (${uiState.installedPackagesCount}/${uiState.availablePackagesCount})"
                        TerminalInspectorTab.ENV_ALIAS -> "Env (${uiState.persistedEnvVars.size}) & Alias (${uiState.persistedAliases.size})"
                        TerminalInspectorTab.HISTORY -> "History (${tab.commandHistory.size})"
                    },
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    color = if (active) ObsidianDeep else IceWhite,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (active) CyanAccent else WinControlFill)
                        .clickable { onSelectInspectorTab(entry) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Close inspector drawer", tint = CoolGray, modifier = Modifier.size(15.dp))
            }
        }
        HorizontalDivider(color = GlassBorder)

        when (selectedInspectorTab) {
            TerminalInspectorTab.PACKAGES -> PackagesInspectorContent(
                uiState = uiState,
                onToggleEngineMode = onToggleEngineMode,
                onInstallNativeBootstrap = onInstallNativeBootstrap,
                onSyncRepos = onSyncRepos,
                onInstallPackage = onInstallPackage,
                onRemovePackage = onRemovePackage
            )
            TerminalInspectorTab.ENV_ALIAS -> EnvAliasInspectorContent(
                uiState = uiState,
                onUpsertEnvVar = onUpsertEnvVar,
                onRemoveEnvVar = onRemoveEnvVar,
                onUpsertAlias = onUpsertAlias,
                onRemoveAlias = onRemoveAlias
            )
            TerminalInspectorTab.HISTORY -> HistoryInspectorContent(
                history = tab.commandHistory,
                onClearHistory = onClearHistory,
                onPickCommand = onPickCommand
            )
        }
    }
}

@Composable
private fun PackagesInspectorContent(
    uiState: TerminalUiState,
    onToggleEngineMode: () -> Unit,
    onInstallNativeBootstrap: () -> Unit,
    onSyncRepos: () -> Unit,
    onInstallPackage: (String) -> Unit,
    onRemovePackage: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var installedOnly by remember { mutableStateOf(false) }

    val filteredPackages = remember(uiState.packageCatalog, query, installedOnly) {
        val q = query.trim().lowercase()
        uiState.packageCatalog
            .asSequence()
            .filter { !installedOnly || it.isInstalled }
            .filter {
                q.isEmpty() || it.name.lowercase().contains(q) || it.description.lowercase().contains(q)
            }
            .take(80)
            .toList()
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp)
    ) {
        // Native PRoot + Repo Sync Status Card
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF1F2430))
                .border(1.dp, GlassBorder, RoundedCornerShape(6.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (uiState.engineMode == TermuxEngineMode.NATIVE_PROOT) {
                        "Engine: Native PRoot Active"
                    } else {
                        "Engine: Built-in Room Engine"
                    },
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (uiState.engineMode == TermuxEngineMode.NATIVE_PROOT) EmeraldSuccess else CyanAccent
                )
                Text(
                    text = "${uiState.nativeRootfsStatusLabel} • Synced: ${uiState.repoLastSyncedLabel}",
                    fontSize = 9.5.sp,
                    color = CoolGray,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (uiState.nativeRootfsDownloading) {
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { uiState.nativeRootfsProgress.coerceIn(0f, 1f) },
                        color = CyanAccent,
                        trackColor = WinControlFill,
                        modifier = Modifier.fillMaxWidth().height(4.dp)
                    )
                }
            }
            if (!uiState.nativeRootfsInstalled) {
                SmallTermButton(
                    label = if (uiState.nativeRootfsDownloading) "Downloading..." else "Enable PRoot",
                    accent = EmeraldSuccess,
                    enabled = !uiState.nativeRootfsDownloading,
                    onClick = onInstallNativeBootstrap
                )
            } else {
                SmallTermButton(
                    label = "Switch Mode",
                    accent = CyanAccent,
                    onClick = onToggleEngineMode
                )
            }
            SmallTermButton(
                label = if (uiState.repoSyncInProgress) "Syncing..." else "Sync Repo",
                accent = AmberWarning,
                enabled = !uiState.repoSyncInProgress,
                onClick = onSyncRepos
            )
        }

        // Search & Filter Row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(5.dp))
                    .background(ObsidianDeep)
                    .border(1.dp, GlassBorder, RoundedCornerShape(5.dp))
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Icon(Icons.Rounded.Search, contentDescription = "Search packages", tint = CoolGray, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text("Search ${uiState.availablePackagesCount} packages (python, git, ffmpeg...)", fontSize = 10.sp, color = WinTextMuted, maxLines = 1)
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = IceWhite),
                        cursorBrush = SolidColor(CyanAccent),
                        modifier = Modifier.fillMaxWidth().testTag("termux_pkg_search_input")
                    )
                }
            }
            SmallTermButton(
                label = if (installedOnly) "Installed ✓" else "All Pkgs",
                accent = if (installedOnly) EmeraldSuccess else IceWhite,
                onClick = { installedOnly = !installedOnly }
            )
        }

        // Package List (Room DB backed)
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 140.dp)
                .testTag("termux_packages_list")
        ) {
            items(filteredPackages, key = { it.name }) { pkg ->
                PackageCatalogRow(
                    pkg = pkg,
                    onInstall = { onInstallPackage(pkg.name) },
                    onRemove = { onRemovePackage(pkg.name) }
                )
            }
        }
    }
}

@Composable
private fun PackageCatalogRow(
    pkg: TermuxPackageInfo,
    onInstall: () -> Unit,
    onRemove: () -> Unit
) {
    val badgeColor = when (pkg.executionKind) {
        TermuxExecutionKind.BUILTIN_ENGINE -> CyanAccent
        TermuxExecutionKind.NATIVE_PROOT -> EmeraldSuccess
        TermuxExecutionKind.HYBRID -> Color(0xFF7DD3FC)
        TermuxExecutionKind.ELF_REQUIRES_PROOT -> AmberWarning
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(5.dp))
            .background(Color(0xFF1F222A))
            .padding(horizontal = 8.dp, vertical = 5.dp)
    ) {
        Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = badgeColor, modifier = Modifier.size(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "${pkg.name} ${pkg.version}",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (pkg.isInstalled) EmeraldSuccess else IceWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = pkg.executionKind.badgeLabel,
                    fontSize = 8.5.sp,
                    color = badgeColor
                )
            }
            Text(
                text = pkg.description.ifBlank { "${pkg.section} package (${pkg.sizeKb} kB)" },
                fontSize = 9.5.sp,
                color = CoolGray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (pkg.isInstalled && !pkg.isCore) {
            SmallTermButton(label = "Remove", accent = ShutdownRed, onClick = onRemove)
        } else if (pkg.isInstalled) {
            Text("Core", fontSize = 9.sp, color = EmeraldSuccess, fontFamily = JetBrainsMonoFamily)
        } else {
            SmallTermButton(label = "Install", accent = CyanAccent, onClick = onInstall)
        }
    }
}

@Composable
private fun EnvAliasInspectorContent(
    uiState: TerminalUiState,
    onUpsertEnvVar: (String, String) -> Unit,
    onRemoveEnvVar: (String) -> Unit,
    onUpsertAlias: (String, String) -> Unit,
    onRemoveAlias: (String) -> Unit
) {
    var envKey by remember { mutableStateOf("") }
    var envVal by remember { mutableStateOf("") }
    var aliasName by remember { mutableStateOf("") }
    var aliasCmd by remember { mutableStateOf("") }

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(8.dp)
    ) {
        Text("Environment Variables (Persisted in Room)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = CyanAccent)
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            CompactMonoInput(envKey, { envKey = it }, "KEY", Modifier.weight(0.9f))
            CompactMonoInput(envVal, { envVal = it }, "VALUE", Modifier.weight(1.3f))
            SmallTermButton(label = "Add Env", accent = EmeraldSuccess) {
                if (envKey.isNotBlank()) {
                    onUpsertEnvVar(envKey.trim(), envVal)
                    envKey = ""
                    envVal = ""
                }
            }
        }
        uiState.persistedEnvVars.entries.forEach { (k, v) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(WinControlFill)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text("$k=$v", fontFamily = JetBrainsMonoFamily, fontSize = 9.5.sp, color = IceWhite, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                IconButton(onClick = { onRemoveEnvVar(k) }, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete $k", tint = ShutdownRed, modifier = Modifier.size(13.dp))
                }
            }
        }

        HorizontalDivider(color = GlassBorder)
        Text("Aliases (Persisted in Room)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = CyanAccent)
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            CompactMonoInput(aliasName, { aliasName = it }, "alias", Modifier.weight(0.8f))
            CompactMonoInput(aliasCmd, { aliasCmd = it }, "command", Modifier.weight(1.4f))
            SmallTermButton(label = "Add Alias", accent = EmeraldSuccess) {
                if (aliasName.isNotBlank() && aliasCmd.isNotBlank()) {
                    onUpsertAlias(aliasName.trim(), aliasCmd.trim())
                    aliasName = ""
                    aliasCmd = ""
                }
            }
        }
        uiState.persistedAliases.entries.forEach { (k, v) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(WinControlFill)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text("alias $k='$v'", fontFamily = JetBrainsMonoFamily, fontSize = 9.5.sp, color = IceWhite, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                IconButton(onClick = { onRemoveAlias(k) }, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete alias $k", tint = ShutdownRed, modifier = Modifier.size(13.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HistoryInspectorContent(
    history: List<String>,
    onClearHistory: () -> Unit,
    onPickCommand: (String) -> Unit
) {
    val historyItems = remember(history) { history.asReversed().distinct().take(60) }
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Saved History (Room DB):", fontFamily = JetBrainsMonoFamily, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = CyanAccent)
            Spacer(Modifier.weight(1f))
            if (historyItems.isNotEmpty()) {
                SmallTermButton(label = "Clear", accent = ShutdownRed, onClick = onClearHistory)
            }
        }
        if (historyItems.isEmpty()) {
            Text("History: No commands run yet in this session.", fontFamily = JetBrainsMonoFamily, fontSize = 9.5.sp, color = CoolGray)
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                historyItems.forEach { cmd ->
                    Text(
                        text = cmd,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.5.sp,
                        lineHeight = 13.sp,
                        color = IceWhite,
                        softWrap = true,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(WinControlFill)
                            .border(1.dp, GlassBorder, RoundedCornerShape(4.dp))
                            .clickable { onPickCommand(cmd) }
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactMonoInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(ObsidianDeep)
            .border(1.dp, GlassBorder, RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        if (value.isEmpty()) {
            Text(placeholder, fontFamily = JetBrainsMonoFamily, fontSize = 9.5.sp, color = WinTextMuted, maxLines = 1)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 9.5.sp, color = IceWhite),
            cursorBrush = SolidColor(CyanAccent),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SmallTermButton(
    label: String,
    accent: Color,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = accent.copy(alpha = 0.16f),
            contentColor = accent,
            disabledContainerColor = WinControlFill,
            disabledContentColor = WinTextMuted
        ),
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier
            .heightIn(min = 26.dp)
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
    ) {
        Text(label, fontFamily = JetBrainsMonoFamily, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}
