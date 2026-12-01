package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.NotificationSeverity
import com.example.model.OsNotificationItem
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoolGray
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassElevated
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ShutdownRed
import com.example.ui.theme.WinBlue
import com.example.ui.theme.WinControlFill

@Composable
fun OsToastNotificationBanner(
    toast: OsNotificationItem?,
    onDismiss: () -> Unit,
    onClick: (OsNotificationItem) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = toast != null,
        enter = fadeIn() + slideInHorizontally { it / 2 },
        exit = fadeOut() + slideOutHorizontally { it / 2 },
        modifier = modifier
    ) {
        if (toast != null) {
            val (icon, tint) = when (toast.severity) {
                NotificationSeverity.SUCCESS -> Icons.Rounded.CheckCircle to EmeraldSuccess
                NotificationSeverity.WARNING -> Icons.Rounded.WarningAmber to AmberWarning
                NotificationSeverity.SECURITY -> Icons.Rounded.Security to ShutdownRed
                NotificationSeverity.INFO -> Icons.Rounded.Info to CyanAccent
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = GlassElevated,
                modifier = Modifier
                    .padding(top = 14.dp, end = 14.dp)
                    .widthIn(min = 250.dp, max = 330.dp)
                    .border(1.dp, tint.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                    .clickable { onClick(toast) }
                    .testTag("os_toast_notification")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = toast.appTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = tint,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(22.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Dismiss notification", tint = CoolGray, modifier = Modifier.size(14.dp))
                        }
                    }
                    Text(
                        text = toast.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = IceWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = toast.body,
                        style = MaterialTheme.typography.bodySmall,
                        color = CoolGray,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun RunCommandDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    onExecute: (String) -> Unit
) {
    if (!visible) return
    var commandText by remember { mutableStateOf("") }
    val presets = remember {
        listOf("cmd", "gpedit.msc", "bitlocker", "snip", "taskmgr", "ms-settings:personalization", "notepad", "calc")
    }

    val accent = MaterialTheme.colorScheme.primary
    OsInWindowDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Terminal, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Run (Win + R)")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Type the name of a program, folder, document, or Windows 11 resource, and DeskDroid OS will open it for you.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CoolGray
                )
                Win11TextBox(
                    value = commandText,
                    onValueChange = { commandText = it },
                    label = "Open:",
                    placeholder = "e.g. cmd, gpedit.msc, calc, snip",
                    onSubmit = { if (commandText.isNotBlank()) onExecute(commandText) },
                    testTag = "run_dialog_input",
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                ) {
                    presets.forEach { preset ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(WinControlFill)
                                .border(1.dp, GlassBorder, RoundedCornerShape(4.dp))
                                .clickable { commandText = preset }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(preset, style = MaterialTheme.typography.labelSmall, color = accent)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Win11FluentButton(
                text = "OK",
                isPrimary = true,
                enabled = commandText.isNotBlank(),
                icon = Icons.Rounded.PlayArrow,
                onClick = { onExecute(commandText) },
                testTag = "run_dialog_ok_button"
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun QuickShortcutBarOverlay(
    visible: Boolean,
    onRunClick: () -> Unit,
    onSnipClick: () -> Unit,
    onClipboardClick: () -> Unit,
    onLockClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = GlassElevated,
            modifier = Modifier
                .padding(top = 8.dp)
                .border(1.dp, GlassBorder, RoundedCornerShape(20.dp))
                .testTag("quick_shortcut_bar")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                ShortcutChip(Icons.Rounded.Terminal, "Win+R", CyanAccent, onRunClick)
                ShortcutChip(Icons.Rounded.ContentCut, "Win+Shift+S", Color(0xFFF472B6), onSnipClick)
                ShortcutChip(Icons.Rounded.ContentPaste, "Win+V", EmeraldSuccess, onClipboardClick)
                ShortcutChip(Icons.Rounded.Lock, "Ctrl+Alt+Del", AmberWarning, onLockClick)
            }
        }
    }
}

@Composable
private fun ShortcutChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(WinControlFill)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(13.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = IceWhite,
            fontWeight = FontWeight.Medium
        )
    }
}
