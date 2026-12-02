package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.PermissionActionType
import com.example.model.PermissionStatusItem
import com.example.model.SystemTelemetry
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoolGray
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ShutdownRed
import com.example.ui.theme.WinControlFill
import com.example.ui.theme.WinSubtleFill

@Composable
fun Win11OobeWizard(
    permissions: List<PermissionStatusItem>,
    telemetry: SystemTelemetry,
    requireMandatoryLockGate: Boolean,
    onActionPermission: (PermissionStatusItem) -> Unit,
    onRequestDefaultLauncher: () -> Unit,
    onOpenHomeSettingsFallback: () -> Unit,
    onActivateScreenPinning: () -> Unit,
    onOpenPinningSecuritySettings: () -> Unit,
    onRefreshStatus: () -> Unit,
    onSkipSetup: () -> Unit,
    onFinishSetup: () -> Unit,
    onShutdownClick: () -> Unit
) {
    val allFilesItem = remember(permissions) {
        permissions.firstOrNull { it.actionType == PermissionActionType.ALL_FILES_ACCESS }
    }
    val allStorageGranted = allFilesItem?.isGranted == true
    val lockGateSatisfied = !requireMandatoryLockGate ||
        (telemetry.isDefaultLauncher && telemetry.isInLockTaskMode)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
            .testTag("win11_oobe_wizard")
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = ObsidianSurface,
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .border(1.dp, GlassBorder, RoundedCornerShape(10.dp))
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Win11StartLogo(modifier = Modifier.size(26.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Windows 11 Pro Setup",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = IceWhite
                            )
                            Text(
                                text = "Quick Storage Setup • Other permissions ask only when needed",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanAccent
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(ShutdownRed.copy(alpha = 0.2f))
                            .border(1.dp, ShutdownRed.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                            .clickable(onClick = onShutdownClick)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("oobe_shutdown_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PowerSettingsNew,
                            contentDescription = "Shut Down PC",
                            tint = IceWhite,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Shut Down",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = IceWhite
                        )
                    }
                }

                HorizontalDivider(color = GlassBorder)

                Text(
                    text = "File Storage Access (Optional)",
                    style = MaterialTheme.typography.headlineSmall,
                    color = IceWhite
                )
                Text(
                    text = "Allow All Files Access so 'This PC' File Explorer and Terminal can browse your internal storage folders. You can skip this and grant it anytime later.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CoolGray
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(WinSubtleFill)
                        .border(
                            width = 1.dp,
                            color = if (allStorageGranted) EmeraldSuccess.copy(alpha = 0.55f) else GlassBorder,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(12.dp)
                ) {
                    Icon(
                        imageVector = if (allStorageGranted) Icons.Rounded.CheckCircle else Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = if (allStorageGranted) EmeraldSuccess else AmberWarning,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "All Files Storage Access",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = IceWhite
                        )
                        Text(
                            text = if (allStorageGranted) {
                                "Granted — Full Internal Storage (D:) ready."
                            } else {
                                "Required only for browsing full device storage. Local Workspace (C:) works without it."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = CoolGray
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Win11FluentButton(
                        text = if (allStorageGranted) "Granted" else "Allow Storage",
                        isPrimary = !allStorageGranted,
                        icon = Icons.Rounded.Storage,
                        onClick = {
                            if (allFilesItem != null) {
                                onActionPermission(allFilesItem)
                            }
                        },
                        testTag = "oobe_allow_storage_button"
                    )
                }

                if (requireMandatoryLockGate) {
                    HorizontalDivider(color = GlassBorder)
                    Text(
                        text = "Kiosk Home & Lock Guard",
                        style = MaterialTheme.typography.titleSmall,
                        color = IceWhite
                    )
                    OobeLockCard(
                        icon = Icons.Rounded.Home,
                        title = "Default Home Launcher",
                        description = if (telemetry.isDefaultLauncher) "Active — Home key stays inside DeskDroid OS." else "Set DeskDroid OS as your Home app.",
                        isDone = telemetry.isDefaultLauncher,
                        primaryLabel = if (telemetry.isDefaultLauncher) "Active" else "Set Default Home",
                        onPrimaryClick = onRequestDefaultLauncher,
                        secondaryLabel = "Home Settings",
                        onSecondaryClick = onOpenHomeSettingsFallback,
                        testTag = "gate_set_home_button"
                    )
                    OobeLockCard(
                        icon = Icons.Rounded.Lock,
                        title = "Auto Screen Pinning Lock",
                        description = if (telemetry.isInLockTaskMode) "Active — Back & Recents locked until Shut Down." else "Tap Activate Lock and confirm Android's pin prompt.",
                        isDone = telemetry.isInLockTaskMode,
                        primaryLabel = if (telemetry.isInLockTaskMode) "Locked" else "Activate Lock",
                        onPrimaryClick = onActivateScreenPinning,
                        secondaryLabel = "Pinning Settings",
                        onSecondaryClick = onOpenPinningSecuritySettings,
                        testTag = "gate_activate_pin_button"
                    )
                }

                HorizontalDivider(color = GlassBorder)

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Win11FluentButton(
                        text = "Recheck",
                        isPrimary = false,
                        icon = Icons.Rounded.Refresh,
                        onClick = onRefreshStatus
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!allStorageGranted && !requireMandatoryLockGate) {
                            Win11FluentButton(
                                text = "Skip",
                                isPrimary = false,
                                onClick = onSkipSetup,
                                testTag = "oobe_skip_button"
                            )
                        }
                        Win11FluentButton(
                            text = when {
                                requireMandatoryLockGate && !lockGateSatisfied -> "Complete Lock Steps"
                                allStorageGranted -> "Enter Desktop"
                                else -> "Continue to Desktop"
                            },
                            isPrimary = true,
                            enabled = lockGateSatisfied,
                            onClick = onFinishSetup,
                            testTag = "oobe_finish_button"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OobeLockCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    isDone: Boolean,
    primaryLabel: String,
    onPrimaryClick: () -> Unit,
    secondaryLabel: String,
    onSecondaryClick: () -> Unit,
    testTag: String
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(WinControlFill)
            .border(1.dp, if (isDone) EmeraldSuccess.copy(alpha = 0.5f) else GlassBorder, RoundedCornerShape(6.dp))
            .padding(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (isDone) Icons.Rounded.CheckCircle else icon,
                contentDescription = null,
                tint = if (isDone) EmeraldSuccess else CyanAccent,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = IceWhite)
                Text(description, style = MaterialTheme.typography.bodySmall, color = CoolGray)
            }
        }
        if (!isDone) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Win11FluentButton(
                    text = primaryLabel,
                    isPrimary = true,
                    onClick = onPrimaryClick,
                    testTag = testTag,
                    modifier = Modifier.weight(1f)
                )
                Win11FluentButton(
                    text = secondaryLabel,
                    isPrimary = false,
                    onClick = onSecondaryClick,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
