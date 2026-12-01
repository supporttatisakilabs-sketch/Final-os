package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.example.ui.theme.WinBlue
import com.example.ui.theme.WinControlFill
import com.example.ui.theme.WinSubtleFill

@Composable
fun Win11OobeWizard(
    permissions: List<PermissionStatusItem>,
    telemetry: SystemTelemetry,
    requireMandatoryLockGate: Boolean,
    hasAutoPrompted: Boolean,
    onAutoPromptRuntimePermissions: () -> Unit,
    onGrantAllRuntime: () -> Unit,
    onActionPermission: (PermissionStatusItem) -> Unit,
    onRequestDefaultLauncher: () -> Unit,
    onOpenHomeSettingsFallback: () -> Unit,
    onActivateScreenPinning: () -> Unit,
    onOpenPinningSecuritySettings: () -> Unit,
    onRefreshStatus: () -> Unit,
    onFinishSetup: () -> Unit,
    onShutdownClick: () -> Unit
) {
    val runtimeItems = remember(permissions) {
        permissions.filter { it.actionType == PermissionActionType.RUNTIME_PERMISSION }
    }
    val storageAndSystemItems = remember(permissions) {
        permissions.filter {
            it.actionType == PermissionActionType.ALL_FILES_ACCESS ||
                it.actionType == PermissionActionType.WRITE_SETTINGS
        }
    }
    val allRuntimeGranted = runtimeItems.all { it.isGranted }
    val allStorageGranted = storageAndSystemItems.firstOrNull {
        it.actionType == PermissionActionType.ALL_FILES_ACCESS
    }?.isGranted == true
    val lockGateSatisfied = !requireMandatoryLockGate ||
        (telemetry.isDefaultLauncher && telemetry.isInLockTaskMode)

    // Automatically jump to the first incomplete step & request runtime permissions on first entry
    var currentStep by remember {
        mutableIntStateOf(
            when {
                !allRuntimeGranted -> 0
                !allStorageGranted -> 1
                else -> 2
            }
        )
    }

    LaunchedEffect(Unit) {
        if (!hasAutoPrompted && !allRuntimeGranted) {
            onAutoPromptRuntimePermissions()
        }
    }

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
            shape = RoundedCornerShape(8.dp),
            color = ObsidianSurface,
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxWidth()
                .border(1.dp, GlassBorder, RoundedCornerShape(8.dp))
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWide = maxWidth >= 560.dp

                if (isWide) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(440.dp)
                    ) {
                        OobeSidebar(
                            currentStep = currentStep,
                            allRuntimeGranted = allRuntimeGranted,
                            allStorageGranted = allStorageGranted,
                            lockGateSatisfied = lockGateSatisfied,
                            onSelectStep = { currentStep = it },
                            onShutdownClick = onShutdownClick,
                            modifier = Modifier.width(240.dp).fillMaxHeight()
                        )
                        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(GlassBorder))
                        OobeStepContent(
                            currentStep = currentStep,
                            runtimeItems = runtimeItems,
                            storageItems = storageAndSystemItems,
                            telemetry = telemetry,
                            requireMandatoryLockGate = requireMandatoryLockGate,
                            lockGateSatisfied = lockGateSatisfied,
                            onStepChange = { currentStep = it },
                            onGrantAllRuntime = onGrantAllRuntime,
                            onActionPermission = onActionPermission,
                            onRequestDefaultLauncher = onRequestDefaultLauncher,
                            onOpenHomeSettingsFallback = onOpenHomeSettingsFallback,
                            onActivateScreenPinning = onActivateScreenPinning,
                            onOpenPinningSecuritySettings = onOpenPinningSecuritySettings,
                            onRefreshStatus = onRefreshStatus,
                            onFinishSetup = onFinishSetup,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                } else {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        OobeHeaderCompact(
                            currentStep = currentStep,
                            onSelectStep = { currentStep = it },
                            onShutdownClick = onShutdownClick
                        )
                        HorizontalDivider(color = GlassBorder)
                        OobeStepContent(
                            currentStep = currentStep,
                            runtimeItems = runtimeItems,
                            storageItems = storageAndSystemItems,
                            telemetry = telemetry,
                            requireMandatoryLockGate = requireMandatoryLockGate,
                            lockGateSatisfied = lockGateSatisfied,
                            onStepChange = { currentStep = it },
                            onGrantAllRuntime = onGrantAllRuntime,
                            onActionPermission = onActionPermission,
                            onRequestDefaultLauncher = onRequestDefaultLauncher,
                            onOpenHomeSettingsFallback = onOpenHomeSettingsFallback,
                            onActivateScreenPinning = onActivateScreenPinning,
                            onOpenPinningSecuritySettings = onOpenPinningSecuritySettings,
                            onRefreshStatus = onRefreshStatus,
                            onFinishSetup = onFinishSetup,
                            modifier = Modifier.fillMaxWidth().height(420.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OobeSidebar(
    currentStep: Int,
    allRuntimeGranted: Boolean,
    allStorageGranted: Boolean,
    lockGateSatisfied: Boolean,
    onSelectStep: (Int) -> Unit,
    onShutdownClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .background(WinSubtleFill)
            .padding(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Win11StartLogo(modifier = Modifier.size(26.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("Windows 11 Pro", style = MaterialTheme.typography.titleMedium, color = IceWhite)
                    Text("Initial PC Setup", style = MaterialTheme.typography.labelSmall, color = CyanAccent)
                }
            }

            HorizontalDivider(color = GlassBorder)

            OobeStepNavRow(
                stepNum = 1,
                title = "Device Permissions",
                subtitle = "Camera, Mic, Media, Wi-Fi",
                isDone = allRuntimeGranted,
                isActive = currentStep == 0,
                onClick = { onSelectStep(0) }
            )
            OobeStepNavRow(
                stepNum = 2,
                title = "PC Storage & Display",
                subtitle = "All Files & System Access",
                isDone = allStorageGranted,
                isActive = currentStep == 1,
                onClick = { onSelectStep(1) }
            )
            OobeStepNavRow(
                stepNum = 3,
                title = "Home & Lock Guard",
                subtitle = "Default Home & Pinning",
                isDone = lockGateSatisfied,
                isActive = currentStep == 2,
                onClick = { onSelectStep(2) }
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .background(ShutdownRed.copy(alpha = 0.22f))
                .border(1.dp, ShutdownRed.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                .clickable(onClick = onShutdownClick)
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .testTag("oobe_shutdown_button")
        ) {
            Icon(Icons.Rounded.PowerSettingsNew, contentDescription = "Shut Down", tint = IceWhite, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Shut Down PC", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = IceWhite)
        }
    }
}

@Composable
private fun OobeHeaderCompact(
    currentStep: Int,
    onSelectStep: (Int) -> Unit,
    onShutdownClick: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(WinSubtleFill)
            .padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Win11StartLogo(modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Windows 11 Pro Setup", style = MaterialTheme.typography.titleMedium, color = IceWhite)
            }
            Text(
                text = "Shut Down",
                style = MaterialTheme.typography.labelSmall,
                color = ShutdownRed,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(ShutdownRed.copy(alpha = 0.16f))
                    .clickable(onClick = onShutdownClick)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Win11PivotTab(selected = currentStep == 0, label = "1. Permissions", onClick = { onSelectStep(0) })
            Win11PivotTab(selected = currentStep == 1, label = "2. Storage", onClick = { onSelectStep(1) })
            Win11PivotTab(selected = currentStep == 2, label = "3. PC Lock", onClick = { onSelectStep(2) })
        }
    }
}

@Composable
private fun OobeStepNavRow(
    stepNum: Int,
    title: String,
    subtitle: String,
    isDone: Boolean,
    isActive: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(if (isActive) WinBlue.copy(alpha = 0.25f) else Color.Transparent)
            .border(1.dp, if (isActive) CyanAccent.copy(alpha = 0.45f) else Color.Transparent, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        Icon(
            imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (isDone) EmeraldSuccess else if (isActive) CyanAccent else CoolGray,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text("$stepNum. $title", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = IceWhite)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = CoolGray)
        }
    }
}

@Composable
private fun OobeStepContent(
    currentStep: Int,
    runtimeItems: List<PermissionStatusItem>,
    storageItems: List<PermissionStatusItem>,
    telemetry: SystemTelemetry,
    requireMandatoryLockGate: Boolean,
    lockGateSatisfied: Boolean,
    onStepChange: (Int) -> Unit,
    onGrantAllRuntime: () -> Unit,
    onActionPermission: (PermissionStatusItem) -> Unit,
    onRequestDefaultLauncher: () -> Unit,
    onOpenHomeSettingsFallback: () -> Unit,
    onActivateScreenPinning: () -> Unit,
    onOpenPinningSecuritySettings: () -> Unit,
    onRefreshStatus: () -> Unit,
    onFinishSetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = modifier.padding(18.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())
        ) {
            when (currentStep) {
                0 -> {
                    Text("Allow Windows 11 Hardware & App Permissions", style = MaterialTheme.typography.headlineSmall, color = IceWhite)
                    Text(
                        "Permissions are requested right at startup so Camera, Microphone, Media, Location, and Notifications work everywhere without visiting Settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoolGray
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Win11FluentButton(
                        text = "Allow All Device Permissions",
                        onClick = onGrantAllRuntime,
                        icon = Icons.Rounded.Security,
                        testTag = "oobe_grant_all_runtime",
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    runtimeItems.forEach { item ->
                        OobePermissionRow(
                            title = item.title,
                            subtitle = item.subtitle,
                            isGranted = item.isGranted,
                            actionLabel = if (item.isGranted) "Allowed" else "Allow",
                            onAction = { onActionPermission(item) }
                        )
                    }
                }

                1 -> {
                    Text("Full PC Memory & System Access", style = MaterialTheme.typography.headlineSmall, color = IceWhite)
                    Text(
                        "Grant All Files Access so 'This PC' File Explorer can read and manage every folder in your device storage.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoolGray
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    storageItems.forEach { item ->
                        OobePermissionRow(
                            title = item.title,
                            subtitle = item.subtitle,
                            isGranted = item.isGranted,
                            actionLabel = if (item.isGranted) "Granted" else "Grant Now",
                            onAction = { onActionPermission(item) }
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(WinControlFill)
                            .border(1.dp, GlassBorder, RoundedCornerShape(4.dp))
                            .padding(10.dp)
                    ) {
                        Icon(Icons.Rounded.Storage, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "After toggling 'Allow access to manage all files', press Back once to return to Windows 11 Setup.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CoolGray
                        )
                    }
                }

                else -> {
                    Text("Lock PC Home & Navigation Keys", style = MaterialTheme.typography.headlineSmall, color = IceWhite)
                    Text(
                        "Enable Default Home Launcher and Screen Pinning so Home & Back never exit DeskDroid OS—only Shut Down exits.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoolGray
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    // Step 3A: Default Launcher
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

                    // Step 3B: Screen Pinning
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
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = GlassBorder)
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (currentStep > 0) {
                    Win11FluentButton(
                        text = "Back",
                        isPrimary = false,
                        onClick = { onStepChange(currentStep - 1) }
                    )
                }
                Win11FluentButton(
                    text = "Recheck",
                    isPrimary = false,
                    icon = Icons.Rounded.Refresh,
                    onClick = onRefreshStatus
                )
            }

            if (currentStep < 2) {
                Win11FluentButton(
                    text = "Next",
                    isPrimary = true,
                    onClick = { onStepChange(currentStep + 1) },
                    testTag = "oobe_next_button"
                )
            } else {
                Win11FluentButton(
                    text = if (lockGateSatisfied || !requireMandatoryLockGate) "Enter Windows 11" else "Complete Lock Steps",
                    isPrimary = true,
                    enabled = lockGateSatisfied || !requireMandatoryLockGate,
                    onClick = onFinishSetup,
                    testTag = "oobe_finish_button"
                )
            }
        }
    }
}

@Composable
private fun OobePermissionRow(
    title: String,
    subtitle: String,
    isGranted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(WinControlFill)
            .border(
                1.dp,
                if (isGranted) EmeraldSuccess.copy(alpha = 0.45f) else GlassBorder,
                RoundedCornerShape(4.dp)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Icon(
            imageVector = if (isGranted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (isGranted) EmeraldSuccess else AmberWarning,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = IceWhite)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = CoolGray)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Win11FluentButton(
            text = actionLabel,
            isPrimary = !isGranted,
            onClick = onAction
        )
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
