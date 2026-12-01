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
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.SystemTelemetry
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoolGray
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassElevated
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ShutdownRed
import com.example.ui.theme.WinControlFill

@Composable
fun BootLockGateOverlay(
    telemetry: SystemTelemetry,
    onRequestDefaultLauncher: () -> Unit,
    onOpenHomeSettingsFallback: () -> Unit,
    onActivateScreenPinning: () -> Unit,
    onOpenPinningSecuritySettings: () -> Unit,
    onRefreshStatus: () -> Unit,
    onShutdownClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xEB101010))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .clickable(enabled = true) {}
            .padding(16.dp)
            .testTag("boot_lock_gate_overlay")
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = GlassElevated,
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .border(1.dp, GlassBorder, RoundedCornerShape(8.dp))
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Win11StartLogo(modifier = Modifier.size(30.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Windows 11 Security Lock Gate",
                            style = MaterialTheme.typography.headlineSmall,
                            color = IceWhite
                        )
                        Text(
                            text = "Keep Home & Back locked inside DeskDroid OS until Shut Down.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CoolGray
                        )
                    }
                }

                GateStepCard(
                    stepNumber = "1",
                    title = "Default Home Launcher",
                    description = if (telemetry.isDefaultLauncher) {
                        "Active — Home button stays inside DeskDroid OS."
                    } else {
                        "Required so pressing Home never exits to your phone's old launcher."
                    },
                    isDone = telemetry.isDefaultLauncher,
                    icon = Icons.Rounded.Home,
                    primaryButtonLabel = if (telemetry.isDefaultLauncher) "Active" else "Set Default Home",
                    onPrimaryClick = onRequestDefaultLauncher,
                    secondaryLabel = "Home Settings",
                    onSecondaryClick = onOpenHomeSettingsFallback,
                    primaryTestTag = "gate_set_home_button"
                )

                GateStepCard(
                    stepNumber = "2",
                    title = "Screen Pinning Lock (LockTask)",
                    description = if (telemetry.isInLockTaskMode) {
                        "Active — Navigation bar & Recents are locked until Shut Down."
                    } else {
                        "Tap 'Activate Lock' then confirm Android's pin popup."
                    },
                    isDone = telemetry.isInLockTaskMode,
                    icon = Icons.Rounded.Lock,
                    primaryButtonLabel = if (telemetry.isInLockTaskMode) "Locked" else "Activate Lock",
                    onPrimaryClick = onActivateScreenPinning,
                    secondaryLabel = "Pinning Settings",
                    onSecondaryClick = onOpenPinningSecuritySettings,
                    primaryTestTag = "gate_activate_pin_button"
                )

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Win11FluentButton(
                        text = "Recheck Lock Status",
                        isPrimary = false,
                        icon = Icons.Rounded.Security,
                        onClick = onRefreshStatus
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(ShutdownRed)
                            .clickable(onClick = onShutdownClick)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("gate_shutdown_button")
                    ) {
                        Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, tint = IceWhite, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Shut Down", style = MaterialTheme.typography.bodySmall, color = IceWhite)
                    }
                }
            }
        }
    }
}

@Composable
private fun GateStepCard(
    stepNumber: String,
    title: String,
    description: String,
    isDone: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    primaryButtonLabel: String,
    onPrimaryClick: () -> Unit,
    secondaryLabel: String,
    onSecondaryClick: () -> Unit,
    primaryTestTag: String
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(WinControlFill)
            .border(
                1.dp,
                if (isDone) EmeraldSuccess.copy(alpha = 0.55f) else AmberWarning.copy(alpha = 0.45f),
                RoundedCornerShape(6.dp)
            )
            .padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isDone) Icons.Rounded.CheckCircle else icon,
                contentDescription = null,
                tint = if (isDone) EmeraldSuccess else CyanAccent,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text("Step $stepNumber: $title", style = MaterialTheme.typography.titleSmall, color = IceWhite)
                Text(description, style = MaterialTheme.typography.bodySmall, color = CoolGray)
            }
        }

        if (!isDone) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Win11FluentButton(
                    text = primaryButtonLabel,
                    isPrimary = true,
                    onClick = onPrimaryClick,
                    testTag = primaryTestTag,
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
