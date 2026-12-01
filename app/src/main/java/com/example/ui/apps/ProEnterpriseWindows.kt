package com.example.ui.apps

import android.app.Activity
import android.graphics.BitmapFactory
import android.view.View
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.EnhancedEncryption
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.FileItemNode
import com.example.model.GroupPolicyState
import com.example.model.VaultEntry
import com.example.ui.components.Win11FluentButton
import com.example.ui.components.Win11TextBox
import com.example.ui.components.Win11Toggle
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoolGray
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ShutdownRed
import com.example.ui.theme.WinControlFill
import com.example.ui.theme.WinSubtleFill
import com.example.viewmodel.DeskDroidViewModel
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun SnippingToolWindow(
    latestScreenshotPath: String?,
    recentScreenshots: List<File>,
    onCaptureNow: (Activity?, View?) -> Unit,
    onOpenScreenshot: (String) -> Unit,
    onCopyPath: (String) -> Unit,
    onRefresh: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val rootView = LocalView.current
    var delaySeconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(delaySeconds) {
        if (delaySeconds > 0) {
            delay(1000L)
            val next = delaySeconds - 1
            delaySeconds = next
            if (next == 0) {
                onCaptureNow(activity, rootView)
            }
        }
    }

    val previewBitmap = remember(latestScreenshotPath) {
        latestScreenshotPath?.let { path ->
            runCatching {
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                BitmapFactory.decodeFile(path, opts)?.asImageBitmap()
            }.getOrNull()
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianSurface)
            .padding(12.dp)
            .testTag("snipping_tool_window")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(WinSubtleFill)
                .border(1.dp, GlassBorder, RoundedCornerShape(6.dp))
                .padding(8.dp)
        ) {
            Icon(Icons.Rounded.ContentCut, contentDescription = null, tint = Color(0xFFF472B6), modifier = Modifier.size(20.dp))
            Text("Snipping Tool", style = MaterialTheme.typography.titleSmall, color = IceWhite)
            Spacer(modifier = Modifier.weight(1f))
            Win11FluentButton(
                text = "New Snip",
                isPrimary = true,
                enabled = delaySeconds == 0,
                icon = Icons.Rounded.CameraAlt,
                testTag = "snip_new_button",
                onClick = { onCaptureNow(activity, rootView) }
            )
            Win11FluentButton(
                text = if (delaySeconds > 0) "Capturing in ${delaySeconds}s..." else "3s Delay",
                isPrimary = false,
                enabled = delaySeconds == 0,
                icon = Icons.Rounded.Timer,
                testTag = "snip_delay_button",
                onClick = { delaySeconds = 3 }
            )
            IconButton(onClick = onRefresh) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh screenshots", tint = CoolGray)
            }
        }

        if (previewBitmap != null && latestScreenshotPath != null) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(ObsidianDeep)
                    .border(1.dp, GlassBorder, RoundedCornerShape(6.dp))
                    .padding(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = File(latestScreenshotPath).name,
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Win11FluentButton(
                            text = "Copy Path",
                            isPrimary = false,
                            icon = Icons.Rounded.ContentCopy,
                            onClick = { onCopyPath(latestScreenshotPath) }
                        )
                        Win11FluentButton(
                            text = "View",
                            isPrimary = true,
                            icon = Icons.Rounded.OpenInNew,
                            onClick = { onOpenScreenshot(latestScreenshotPath) }
                        )
                    }
                }
                Image(
                    bitmap = previewBitmap,
                    contentDescription = "Latest desktop screenshot",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(4.dp))
                )
            }
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(ObsidianDeep)
                    .border(1.dp, GlassBorder, RoundedCornerShape(6.dp))
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.ContentCut, contentDescription = null, tint = Color(0xFFF472B6), modifier = Modifier.size(38.dp))
                    Text("Click 'New Snip' to capture your DeskDroid OS desktop", style = MaterialTheme.typography.bodyMedium, color = IceWhite)
                    Text("Saved automatically to Pictures/Screenshots & Photos", style = MaterialTheme.typography.labelSmall, color = CoolGray)
                }
            }
        }

        if (recentScreenshots.isNotEmpty()) {
            Text("Recent Captures (${recentScreenshots.size})", style = MaterialTheme.typography.labelMedium, color = CoolGray)
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth().height(92.dp)
            ) {
                items(recentScreenshots.take(8), key = { it.absolutePath }) { file ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(WinControlFill)
                            .clickable { onOpenScreenshot(file.absolutePath) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(file.name, style = MaterialTheme.typography.bodySmall, color = IceWhite, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(DeskDroidViewModel.formatBytes(file.length()), style = MaterialTheme.typography.labelSmall, color = CyanAccent)
                    }
                }
            }
        }
    }
}

@Composable
fun BitLockerVaultWindow(
    entries: List<VaultEntry>,
    candidateFiles: List<FileItemNode>,
    hasPinConfigured: Boolean,
    requirePinPolicy: Boolean,
    statusMessage: String?,
    onSetVaultPin: (String) -> Unit,
    onLockFile: (String, String) -> Unit,
    onUnlockEntry: (VaultEntry, String) -> Unit,
    onDeleteEntry: (VaultEntry) -> Unit,
    onRefresh: () -> Unit
) {
    var pinInput by remember { mutableStateOf("") }
    var newPinDraft by remember { mutableStateOf("") }
    var showPinSetup by remember { mutableStateOf(false) }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianSurface)
            .padding(12.dp)
            .testTag("bitlocker_vault_window")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.EnhancedEncryption, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("BitLocker Personal Vault (AES-256-GCM)", style = MaterialTheme.typography.titleMedium, color = IceWhite)
                    Text(
                        text = if (hasPinConfigured) "PIN Protection Active • ${entries.size} encrypted items"
                        else if (requirePinPolicy) "Set a Vault PIN to encrypt files"
                        else "Optional PIN mode (Policy override)",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasPinConfigured) EmeraldSuccess else AmberWarning
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Win11FluentButton(
                    text = if (hasPinConfigured) "Change PIN" else "Set PIN",
                    isPrimary = false,
                    onClick = { showPinSetup = !showPinSetup }
                )
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh vault", tint = CoolGray)
                }
            }
        }

        if (!statusMessage.isNullOrBlank()) {
            Text(
                text = statusMessage,
                style = MaterialTheme.typography.bodySmall,
                color = CyanAccent,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(CyanAccent.copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }

        if (showPinSetup || (!hasPinConfigured && requirePinPolicy)) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(WinSubtleFill)
                    .border(1.dp, GlassBorder, RoundedCornerShape(6.dp))
                    .padding(10.dp)
            ) {
                Win11TextBox(
                    value = newPinDraft,
                    onValueChange = { newPinDraft = it },
                    singleLine = true,
                    isPassword = true,
                    label = "New Vault PIN (4+ chars)",
                    modifier = Modifier.weight(1f),
                    testTag = "vault_new_pin_input"
                )
                Win11FluentButton(
                    text = "Save PIN",
                    isPrimary = true,
                    enabled = newPinDraft.trim().length >= 4,
                    testTag = "vault_save_pin_button",
                    onClick = {
                        if (newPinDraft.trim().length >= 4) {
                            onSetVaultPin(newPinDraft.trim())
                            pinInput = newPinDraft.trim()
                            newPinDraft = ""
                            showPinSetup = false
                        }
                    }
                )
            }
        }

        Win11TextBox(
            value = pinInput,
            onValueChange = { pinInput = it },
            singleLine = true,
            isPassword = true,
            leadingIcon = Icons.Rounded.Lock,
            label = "Active Vault PIN (used to encrypt & decrypt)",
            modifier = Modifier.fillMaxWidth(),
            testTag = "vault_active_pin_input"
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().weight(1f)) {
            // Left: Locked Encrypted Files
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(6.dp))
                    .background(ObsidianDeep)
                    .border(1.dp, GlassBorder, RoundedCornerShape(6.dp))
                    .padding(10.dp)
            ) {
                Text("Encrypted Vault (${entries.size})", style = MaterialTheme.typography.titleSmall, color = EmeraldSuccess)
                HorizontalDivider(color = GlassBorder)
                if (entries.isEmpty()) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Text("No files locked yet.", style = MaterialTheme.typography.bodySmall, color = CoolGray)
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxSize()) {
                        items(entries, key = { it.id }) { entry ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(WinControlFill)
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.originalName, style = MaterialTheme.typography.bodySmall, color = IceWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(DeskDroidViewModel.formatBytes(entry.sizeBytes), style = MaterialTheme.typography.labelSmall, color = CoolGray)
                                }
                                IconButton(
                                    onClick = { onUnlockEntry(entry, pinInput) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Rounded.LockOpen, contentDescription = "Unlock & Restore", tint = CyanAccent, modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = { onDeleteEntry(entry) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Rounded.DeleteForever, contentDescription = "Shred", tint = ShutdownRed, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Right: Workspace files quick lock
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(6.dp))
                    .background(ObsidianDeep)
                    .border(1.dp, GlassBorder, RoundedCornerShape(6.dp))
                    .padding(10.dp)
            ) {
                Text("Lock Workspace File", style = MaterialTheme.typography.titleSmall, color = IceWhite)
                HorizontalDivider(color = GlassBorder)
                val lockable = remember(candidateFiles) { candidateFiles.filter { !it.isDirectory } }
                if (lockable.isEmpty()) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Text("Open a folder in Explorer or add Desktop files to encrypt.", style = MaterialTheme.typography.bodySmall, color = CoolGray)
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxSize()) {
                        items(lockable, key = { it.path }) { node ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(WinControlFill)
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(node.name, style = MaterialTheme.typography.bodySmall, color = IceWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(DeskDroidViewModel.formatBytes(node.sizeBytes), style = MaterialTheme.typography.labelSmall, color = CoolGray)
                                }
                                IconButton(
                                    onClick = { onLockFile(node.path, pinInput) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Encrypt into Vault", tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GroupPolicyWindow(
    policy: GroupPolicyState,
    onUpdatePolicy: (GroupPolicyState) -> Unit,
    onResetDefaults: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianSurface)
            .padding(12.dp)
            .verticalScroll(rememberScrollState())
            .testTag("group_policy_window")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Policy, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("Local Group Policy Editor (gpedit.msc)", style = MaterialTheme.typography.titleMedium, color = IceWhite)
                    Text("Computer Configuration > Administrative Templates", style = MaterialTheme.typography.labelSmall, color = CoolGray)
                }
            }
            Win11FluentButton(
                text = "Reset Defaults",
                isPrimary = false,
                onClick = onResetDefaults
            )
        }

        HorizontalDivider(color = GlassBorder)

        PolicyToggleRow(
            category = "System > Shell",
            title = "Allow Run (Win+R) Command Dialog",
            subtitle = "Controls access to quick execution commands via Win+R",
            checked = policy.allowRunDialog,
            onCheckedChange = { onUpdatePolicy(policy.copy(allowRunDialog = it)) }
        )
        PolicyToggleRow(
            category = "System > Command Prompt",
            title = "Allow Windows Terminal Execution",
            subtitle = "Enables or restricts running CLI commands in Windows Terminal",
            checked = policy.allowTerminal,
            onCheckedChange = { onUpdatePolicy(policy.copy(allowTerminal = it)) }
        )
        PolicyToggleRow(
            category = "Start Menu and Taskbar",
            title = "Allow Taskbar & Personalization Changes",
            subtitle = "Allows changing Taskbar alignment, shortcut bar, and wallpapers",
            checked = policy.allowTaskbarCustomization,
            onCheckedChange = { onUpdatePolicy(policy.copy(allowTaskbarCustomization = it)) }
        )
        PolicyToggleRow(
            category = "Windows Components > File Explorer",
            title = "Allow ZIP Archive Compression & Extraction",
            subtitle = "Controls Compress to .zip and Extract Here context actions",
            checked = policy.allowZipArchive,
            onCheckedChange = { onUpdatePolicy(policy.copy(allowZipArchive = it)) }
        )
        PolicyToggleRow(
            category = "Windows Components > File Explorer",
            title = "Allow Moving Files to Recycle Bin",
            subtitle = "Prevent accidental file deletion across Desktop and File Explorer",
            checked = policy.allowFileDelete,
            onCheckedChange = { onUpdatePolicy(policy.copy(allowFileDelete = it)) }
        )
        PolicyToggleRow(
            category = "Windows Components > Search",
            title = "Allow Global Workspace File Indexing",
            subtitle = "Includes Documents, Downloads, and Desktop files in Start Search",
            checked = policy.allowGlobalFileIndex,
            onCheckedChange = { onUpdatePolicy(policy.copy(allowGlobalFileIndex = it)) }
        )
        PolicyToggleRow(
            category = "BitLocker Drive Encryption",
            title = "Require Vault PIN for BitLocker Files",
            subtitle = "Enforces PIN setup before encrypting personal documents",
            checked = policy.requireVaultPin,
            onCheckedChange = { onUpdatePolicy(policy.copy(requireVaultPin = it)) }
        )
    }
}

@Composable
private fun PolicyToggleRow(
    category: String,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(WinControlFill)
            .border(1.dp, GlassBorder, RoundedCornerShape(6.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(category, style = MaterialTheme.typography.labelSmall, color = CyanAccent, fontWeight = FontWeight.SemiBold)
            Text(title, style = MaterialTheme.typography.bodyMedium, color = IceWhite, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = CoolGray)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = if (checked) "Enabled" else "Disabled",
            style = MaterialTheme.typography.labelSmall,
            color = if (checked) EmeraldSuccess else ShutdownRed
        )
        Spacer(modifier = Modifier.width(8.dp))
        Win11Toggle(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
