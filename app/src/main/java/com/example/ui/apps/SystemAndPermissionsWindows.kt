package com.example.ui.apps

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.LaptopWindows
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Wifi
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppRoutePreference
import com.example.model.DesktopIconSize
import com.example.model.DesktopPreferencesState
import com.example.model.InstalledAppInfo
import com.example.model.OrientationPreference
import com.example.model.PermissionActionType
import com.example.model.PermissionStatusItem
import com.example.model.SystemTelemetry
import com.example.model.Win11AccentPreset
import com.example.system.SystemLockController
import com.example.ui.components.DrawableAppIcon
import com.example.ui.components.OsInWindowDialog
import com.example.ui.components.Win11ExpanderCard
import com.example.ui.components.Win11FluentButton
import com.example.ui.components.Win11PivotTab
import com.example.ui.components.Win11Slider
import com.example.ui.components.Win11TextBox
import com.example.ui.components.Win11ToggleRow
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoolGray
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IceWhite
import com.example.ui.theme.LocalWin11Palette
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.WinControlFill
import com.example.ui.theme.WinSubtleFill
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun SystemMonitorWindow(
    telemetry: SystemTelemetry,
    installedAppCount: Int,
    onOpenPermissions: () -> Unit
) {
    val ramRatio = if (telemetry.ramTotalMb > 0) {
        (telemetry.ramUsedMb.toFloat() / telemetry.ramTotalMb.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val storageRatio = if (telemetry.storageTotalGb > 0f) {
        (telemetry.storageUsedGb / telemetry.storageTotalGb).coerceIn(0f, 1f)
    } else 0f

    val pal = LocalWin11Palette.current
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(pal.windowSurface)
            .verticalScroll(rememberScrollState())
            .padding(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Text(telemetry.deviceModel, style = MaterialTheme.typography.titleMedium, color = pal.textPrimary)
                Text(telemetry.androidVersion, style = MaterialTheme.typography.labelSmall, color = pal.accent)
            }
            Win11FluentButton(
                text = "Permissions",
                isPrimary = false,
                icon = Icons.Rounded.Security,
                onClick = onOpenPermissions
            )
        }

        TelemetryCard(
            title = "Memory (RAM)",
            value = "${telemetry.ramUsedMb} MB / ${telemetry.ramTotalMb} MB",
            progress = ramRatio,
            accent = CyanAccent,
            icon = Icons.Rounded.Memory
        )

        TelemetryCard(
            title = "Internal Storage",
            value = String.format(Locale.US, "%.1f GB / %.1f GB", telemetry.storageUsedGb, telemetry.storageTotalGb),
            progress = storageRatio,
            accent = AmberWarning,
            icon = Icons.Rounded.Storage
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(pal.controlFill)
                .border(1.dp, pal.glassBorder, RoundedCornerShape(6.dp))
                .padding(12.dp)
        ) {
            SpecRow("OS Edition", "DeskDroid OS • Windows 11 Pro")
            SpecRow("Battery", "${telemetry.batteryPercent}% (${if (telemetry.isCharging) "Charging" else "On Battery"})")
            SpecRow("CPU Utilization", "${telemetry.cpuPercent.toInt()}%")
            SpecRow("Network", "${telemetry.networkLabel} (${telemetry.ipAddress})")
            SpecRow("Installed Apps", "$installedAppCount packages indexed")
            SpecRow("Default Launcher", if (telemetry.isDefaultLauncher) "Yes (Active)" else "No")
            SpecRow("Screen Lock Mode", if (telemetry.isInLockTaskMode) "Locked (Shutdown Only)" else "Standard")
            SpecRow("Device Owner Kiosk", if (telemetry.isDeviceOwner) "Enabled" else "Not Provisioned")
        }
    }
}

@Composable
private fun TelemetryCard(
    title: String,
    value: String,
    progress: Float,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    val pal = LocalWin11Palette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(pal.controlFill)
            .border(1.dp, pal.glassBorder, RoundedCornerShape(6.dp))
            .padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, color = pal.textPrimary)
            }
            Text(value, style = MaterialTheme.typography.labelSmall, color = accent)
        }
        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { progress },
            color = accent,
            trackColor = pal.subtleFill,
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
        )
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    val pal = LocalWin11Palette.current
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = pal.textSecondary)
        Text(value, style = MaterialTheme.typography.labelSmall, color = pal.textPrimary)
    }
}

@Composable
fun PermissionsHubWindow(
    permissions: List<PermissionStatusItem>,
    onGrantAllRuntime: () -> Unit,
    onOpenPhoneAppPermissions: () -> Unit,
    onActionPermission: (PermissionStatusItem) -> Unit,
    onRefresh: () -> Unit
) {
    val context = LocalContext.current
    val pal = LocalWin11Palette.current
    var showAdbDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(pal.windowSurface)
            .padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("System Permissions & Lock Control", style = MaterialTheme.typography.titleMedium, color = pal.textPrimary)
                Text(
                    "Releases pinning lock automatically and opens real phone permissions & settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = pal.textSecondary
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Win11FluentButton(
                    text = "Phone Settings",
                    isPrimary = false,
                    onClick = onOpenPhoneAppPermissions,
                    testTag = "perms_open_phone_settings_button"
                )
                Win11FluentButton(
                    text = "Allow Runtime",
                    isPrimary = true,
                    onClick = onGrantAllRuntime,
                    testTag = "perms_grant_all_button"
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth().weight(1f)
        ) {
            items(permissions, key = { it.id }) { item ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(pal.controlFill)
                        .border(
                            1.dp,
                            if (item.isCritical && !item.isGranted) AmberWarning.copy(alpha = 0.5f) else pal.glassBorder,
                            RoundedCornerShape(6.dp)
                        )
                        .padding(10.dp)
                ) {
                    Icon(
                        imageVector = if (item.isGranted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (item.isGranted) EmeraldSuccess else AmberWarning,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.title, style = MaterialTheme.typography.titleSmall, color = pal.textPrimary)
                        Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = pal.textSecondary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Win11FluentButton(
                        text = when {
                            item.actionType == PermissionActionType.DEVICE_OWNER_GUIDE -> "ADB Guide"
                            item.isGranted -> "Settings"
                            else -> "Enable"
                        },
                        isPrimary = !item.isGranted && item.actionType != PermissionActionType.DEVICE_OWNER_GUIDE,
                        onClick = {
                            if (item.actionType == PermissionActionType.DEVICE_OWNER_GUIDE) {
                                showAdbDialog = true
                            } else {
                                onActionPermission(item)
                            }
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Win11FluentButton(
            text = "Refresh Permission Status",
            isPrimary = false,
            onClick = onRefresh,
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (showAdbDialog) {
        val adbCmd = remember { SystemLockController.getDeviceOwnerAdbCommand(context) }
        OsInWindowDialog(
            onDismissRequest = { showAdbDialog = false },
            title = { Text("100% Unbreakable Kiosk Mode (ADB)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Android OS restricts standard apps from blocking the hardware Power button or Screen Pinning exit gesture. To make DeskDroid OS 100% unbreakable so ONLY the Shutdown button exits, run this ADB command once from a PC:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(ObsidianDeep)
                            .border(1.dp, GlassBorder, RoundedCornerShape(4.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            text = adbCmd,
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanAccent,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("ADB Command", adbCmd))
                        }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy ADB Command", tint = IceWhite)
                        }
                    }
                }
            },
            confirmButton = {
                Win11FluentButton(
                    text = "Done",
                    isPrimary = true,
                    onClick = { showAdbDialog = false }
                )
            }
        )
    }
}

private data class SettingsCategoryMeta(
    val index: Int,
    val title: String,
    val subtitle: String,
    val icon: ImageVector
)

@Composable
fun SettingsWindow(
    preferences: DesktopPreferencesState,
    telemetry: SystemTelemetry = SystemTelemetry(),
    installedApps: List<InstalledAppInfo> = emptyList(),
    requestedTab: Int? = null,
    onConsumeRequestedTab: () -> Unit = {},
    onWallpaperChange: (Int) -> Unit,
    onDarkThemeChange: (Boolean) -> Unit = {},
    onAccentPresetChange: (Win11AccentPreset) -> Unit = {},
    onOrientationChange: (OrientationPreference) -> Unit,
    onNightLightChange: (Boolean) -> Unit,
    onIconSizeChange: (DesktopIconSize) -> Unit,
    onPcUserNameChange: (String) -> Unit,
    onFloatingMouseVisibleChange: (Boolean) -> Unit,
    onFloatingMouseLockedChange: (Boolean) -> Unit,
    onFloatingMouseScaleChange: (Float) -> Unit,
    onFloatingMousePresetPosition: (Float, Float) -> Unit,
    onEnterMouseRepositionMode: () -> Unit,
    onScrollInactiveWindowsChange: (Boolean) -> Unit,
    onSwapMouseButtonsChange: (Boolean) -> Unit,
    onEnhancePointerPrecisionChange: (Boolean) -> Unit,
    onStrictMouseOnlyChange: (Boolean) -> Unit,
    onSnapToDefaultButtonChange: (Boolean) -> Unit,
    onPointerTrailsChange: (Boolean) -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onWheelScrollLinesChange: (Int) -> Unit = {},
    onStrictLockToggle: (Boolean) -> Unit,
    onInsideOnlyToggle: (Boolean) -> Unit,
    onMandatoryGateToggle: (Boolean) -> Unit,
    onSaveShutdownPin: (String) -> Unit,
    onShowBatteryPercentageChange: (Boolean) -> Unit = {},
    onTaskbarLeftAlignedChange: (Boolean) -> Unit = {},
    onShowQuickShortcutBarChange: (Boolean) -> Unit = {},
    onShowWidgetsOnTaskbarChange: (Boolean) -> Unit = {},
    onShowTaskViewOnTaskbarChange: (Boolean) -> Unit = {},
    onUse24HourClockChange: (Boolean) -> Unit = {},
    onTopEdgeShadeChange: (Boolean) -> Unit = {},
    onEnableWin11SoundsChange: (Boolean) -> Unit = {},
    onSetPerAppLaunchOverride: (String, AppRoutePreference) -> Unit = { _, _ -> },
    onOpenWifiSettings: () -> Unit = {},
    onOpenBluetoothSettings: () -> Unit = {},
    onOpenNotificationListenerSettings: () -> Unit = {},
    onOpenAccessibilityShadeSettings: () -> Unit = {},
    onOpenGroupPolicy: () -> Unit = {},
    onOpenPermissions: () -> Unit,
    onOpenPhoneAppPermissions: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    var selectedSection by remember { mutableIntStateOf(0) }
    var sectionSearchQuery by remember { mutableStateOf("") }
    var appFilterQuery by remember { mutableStateOf("") }
    var pinDraft by remember(preferences.shutdownPin) { mutableStateOf(preferences.shutdownPin) }
    var userNameDraft by remember(preferences.pcUserName) { mutableStateOf(preferences.pcUserName) }
    var lastUpdateCheckTime by remember { mutableStateOf("Checked today • Up to date") }

    val categories = remember {
        listOf(
            SettingsCategoryMeta(0, "System", "Display, Sound, Storage, About", Icons.Rounded.LaptopWindows),
            SettingsCategoryMeta(1, "Bluetooth & devices", "Mouse, Wheel, Precision, Bluetooth", Icons.Rounded.Mouse),
            SettingsCategoryMeta(2, "Network & internet", "Wi-Fi, IPv4, Android network panel", Icons.Rounded.Wifi),
            SettingsCategoryMeta(3, "Personalization", "Accent colors, Wallpapers, Taskbar", Icons.Rounded.Brush),
            SettingsCategoryMeta(4, "Apps", "Hybrid OS/Native routing per app", Icons.Rounded.Apps),
            SettingsCategoryMeta(5, "Accounts", "PC profile & Windows Hello PIN", Icons.Rounded.Person),
            SettingsCategoryMeta(6, "Time & language", "Clock format, Date & top shade", Icons.Rounded.Schedule),
            SettingsCategoryMeta(7, "Privacy & security", "Kiosk lock, Notifications, Policy", Icons.Rounded.Security),
            SettingsCategoryMeta(8, "Windows Update", "DeskDroid OS 24H2 build 26100", Icons.Rounded.SystemUpdate)
        )
    }

    val visibleCategories = remember(sectionSearchQuery, categories) {
        if (sectionSearchQuery.isBlank()) categories
        else categories.filter {
            it.title.contains(sectionSearchQuery, ignoreCase = true) ||
                it.subtitle.contains(sectionSearchQuery, ignoreCase = true)
        }
    }

    LaunchedEffect(requestedTab) {
        if (requestedTab != null) {
            selectedSection = requestedTab.coerceIn(0, 8)
            onConsumeRequestedTab()
        }
    }

    val pal = LocalWin11Palette.current
    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(pal.windowSurface)
            .testTag("win11_settings_window")
    ) {
        // Left Win11 Settings Navigation Rail
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .width(184.dp)
                .fillMaxHeight()
                .background(pal.subtleFill)
                .padding(8.dp)
        ) {
            // User Header Card
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { selectedSection = 5 }
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(accent)
                ) {
                    Icon(Icons.Rounded.Person, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(preferences.pcUserName, style = MaterialTheme.typography.titleSmall, color = pal.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Local Administrator", style = MaterialTheme.typography.labelSmall, color = pal.textSecondary, maxLines = 1)
                }
            }

            Win11TextBox(
                value = sectionSearchQuery,
                onValueChange = { sectionSearchQuery = it },
                placeholder = "Find a setting",
                leadingIcon = Icons.Rounded.Search,
                testTag = "settings_find_input",
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                visibleCategories.forEach { cat ->
                    val active = selectedSection == cat.index
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (active) pal.controlFill else Color.Transparent)
                            .clickable { selectedSection = cat.index }
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                            .testTag("settings_nav_${cat.index}")
                    ) {
                        if (active) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(16.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Icon(
                            imageVector = cat.icon,
                            contentDescription = null,
                            tint = if (active) accent else pal.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = cat.title,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            color = pal.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(pal.glassBorder))

        // Right Content Pane
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            val activeCategory = categories.firstOrNull { it.index == selectedSection } ?: categories.first()
            Text(activeCategory.title, style = MaterialTheme.typography.titleLarge, color = pal.textPrimary)

            when (selectedSection) {
                // 0: System
                0 -> {
                    Win11ExpanderCard(
                        title = "Display & Orientation",
                        subtitle = "Screen rotation (${preferences.orientationPreference.label}) & Night light",
                        icon = Icons.Rounded.DisplaySettings,
                        initiallyExpanded = true
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            OrientationPreference.entries.forEach { opt ->
                                Win11PivotTab(
                                    selected = preferences.orientationPreference == opt,
                                    label = opt.label,
                                    onClick = { onOrientationChange(opt) }
                                )
                            }
                        }
                        Win11ToggleRow(
                            title = "Night Light (Eye Care)",
                            subtitle = "Reduces blue light on your Windows 11 desktop",
                            checked = preferences.nightLightEnabled,
                            onCheckedChange = onNightLightChange
                        )
                    }

                    Win11ExpanderCard(
                        title = "Storage, Memory & Device Specs",
                        subtitle = "${telemetry.ramUsedMb}/${telemetry.ramTotalMb} MB RAM • ${String.format(Locale.US, "%.1f/%.1f GB", telemetry.storageUsedGb, telemetry.storageTotalGb)}",
                        icon = Icons.Rounded.Storage,
                        initiallyExpanded = false
                    ) {
                        SpecRow("Device Model", telemetry.deviceModel)
                        SpecRow("Edition", "DeskDroid OS • Windows 11 Pro 24H2")
                        SpecRow("Android Kernel Host", telemetry.androidVersion)
                        SpecRow("Battery", "${telemetry.batteryPercent}% (${if (telemetry.isCharging) "Charging" else "On Battery"})")
                        SpecRow("Default Launcher", if (telemetry.isDefaultLauncher) "Active Home" else "Not Default")
                    }

                    Win11FluentButton(
                        text = "Manage Permissions & Default Launcher",
                        isPrimary = false,
                        onClick = onOpenPermissions,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Win11FluentButton(
                        text = "Open Phone App Permissions Settings",
                        isPrimary = true,
                        onClick = onOpenPhoneAppPermissions,
                        testTag = "settings_open_android_perms_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // 1: Bluetooth & devices (Mouse, Wheel & Bluetooth)
                1 -> {
                    Win11ExpanderCard(
                        title = "Bluetooth & Connected Devices",
                        subtitle = if (telemetry.isBluetoothEnabled) "Bluetooth is On • Open Android pairing panel" else "Bluetooth is Off • Manage devices",
                        icon = Icons.Rounded.Bluetooth,
                        initiallyExpanded = false,
                        headerTrailing = {
                            Win11FluentButton(
                                text = "Bluetooth Panel",
                                isPrimary = false,
                                onClick = onOpenBluetoothSettings
                            )
                        }
                    ) {
                        Text(
                            text = "Pair external Bluetooth mice, keyboards, or audio accessories using the Android Bluetooth panel.",
                            style = MaterialTheme.typography.bodySmall,
                            color = pal.textSecondary
                        )
                    }

                    Win11ToggleRow(
                        title = "Strict Mouse-Only Mode",
                        subtitle = "Optional lock that blocks direct finger touches on Desktop Home, Windows & Menus (off by default for hybrid finger + mouse use)",
                        checked = preferences.strictMouseOnlyMode,
                        onCheckedChange = onStrictMouseOnlyChange
                    )

                    Win11ToggleRow(
                        title = "Show Ergonomic PC Mouse",
                        subtitle = "Displays the realistic matte-dark PC mouse controller on Desktop Home",
                        checked = preferences.isFloatingMouseVisible,
                        onCheckedChange = onFloatingMouseVisibleChange
                    )

                    Win11FluentButton(
                        text = "Reposition Mouse on Screen (Live Drag)",
                        isPrimary = true,
                        onClick = onEnterMouseRepositionMode,
                        testTag = "settings_reposition_mouse_button",
                        modifier = Modifier.fillMaxWidth()
                    )

                    Win11ExpanderCard(
                        title = "Mouse Dock Position & Size",
                        subtitle = String.format(
                            Locale.US,
                            "X: %d%% • Y: %d%% • Scale: %.2fx",
                            (preferences.floatingMouseXFraction * 100f).toInt(),
                            (preferences.floatingMouseYFraction * 100f).toInt(),
                            preferences.floatingMouseScale
                        ),
                        icon = Icons.Rounded.Mouse,
                        initiallyExpanded = true
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            Win11FluentButton("Bottom-Right", { onFloatingMousePresetPosition(0.96f, 0.92f) }, isPrimary = false)
                            Win11FluentButton("Bottom-Left", { onFloatingMousePresetPosition(0.04f, 0.92f) }, isPrimary = false)
                            Win11FluentButton("Top-Right", { onFloatingMousePresetPosition(0.96f, 0.08f) }, isPrimary = false)
                            Win11FluentButton("Top-Left", { onFloatingMousePresetPosition(0.04f, 0.08f) }, isPrimary = false)
                            Win11FluentButton("Center", { onFloatingMousePresetPosition(0.50f, 0.50f) }, isPrimary = false)
                        }

                        Text(
                            text = String.format(Locale.US, "Horizontal Position (X): %d%%", (preferences.floatingMouseXFraction * 100f).toInt()),
                            style = MaterialTheme.typography.titleSmall,
                            color = pal.textPrimary
                        )
                        Win11Slider(
                            value = preferences.floatingMouseXFraction,
                            onValueChange = { newX -> onFloatingMousePresetPosition(newX, preferences.floatingMouseYFraction) },
                            valueRange = 0f..1f,
                            testTag = "settings_mouse_x_slider",
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = String.format(Locale.US, "Vertical Position (Y): %d%%", (preferences.floatingMouseYFraction * 100f).toInt()),
                            style = MaterialTheme.typography.titleSmall,
                            color = pal.textPrimary
                        )
                        Win11Slider(
                            value = preferences.floatingMouseYFraction,
                            onValueChange = { newY -> onFloatingMousePresetPosition(preferences.floatingMouseXFraction, newY) },
                            valueRange = 0f..1f,
                            testTag = "settings_mouse_y_slider",
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = String.format(Locale.US, "Mouse Size: %.2fx", preferences.floatingMouseScale),
                            style = MaterialTheme.typography.titleSmall,
                            color = pal.textPrimary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            listOf(0.75f to "Small", 1.0f to "Standard", 1.35f to "Large").forEach { (sc, lbl) ->
                                Win11PivotTab(
                                    selected = kotlin.math.abs(preferences.floatingMouseScale - sc) < 0.08f,
                                    label = lbl,
                                    onClick = { onFloatingMouseScaleChange(sc) }
                                )
                            }
                        }
                        Win11Slider(
                            value = preferences.floatingMouseScale,
                            onValueChange = onFloatingMouseScaleChange,
                            valueRange = 0.65f..1.65f,
                            testTag = "settings_mouse_size_slider",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Text(
                        text = String.format(Locale.US, "Pointer Sensitivity: %.1fx", preferences.trackpadSensitivity),
                        style = MaterialTheme.typography.titleSmall,
                        color = pal.textPrimary
                    )
                    Win11Slider(
                        value = preferences.trackpadSensitivity,
                        onValueChange = onSensitivityChange,
                        valueRange = 0.8f..3.0f,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "Wheel Scroll Speed: ${preferences.wheelScrollLines} lines per notch",
                        style = MaterialTheme.typography.titleSmall,
                        color = pal.textPrimary
                    )
                    Win11Slider(
                        value = preferences.wheelScrollLines.toFloat(),
                        onValueChange = { onWheelScrollLinesChange(it.roundToInt().coerceIn(1, 8)) },
                        valueRange = 1f..8f,
                        testTag = "settings_wheel_lines_slider",
                        modifier = Modifier.fillMaxWidth()
                    )

                    Win11ToggleRow(
                        title = "Scroll Inactive Windows",
                        subtitle = "Scroll any background window directly when hovering over it",
                        checked = preferences.scrollInactiveWindows,
                        onCheckedChange = onScrollInactiveWindowsChange
                    )
                    Win11ToggleRow(
                        title = "Enhance Pointer Precision",
                        subtitle = "Adaptive Windows 11 acceleration curve for fine & fast cursor movement",
                        checked = preferences.enhancePointerPrecision,
                        onCheckedChange = onEnhancePointerPrecisionChange
                    )
                    Win11ToggleRow(
                        title = "Swap Primary & Secondary Buttons",
                        subtitle = "Left-handed mode (swaps left and right paddle actions on the mouse)",
                        checked = preferences.swapMouseButtons,
                        onCheckedChange = onSwapMouseButtonsChange
                    )
                    Win11ToggleRow(
                        title = "Snap To Default Button",
                        subtitle = "Automatically jumps the cursor to the primary button when dialogs open",
                        checked = preferences.snapCursorToDefaultButton,
                        onCheckedChange = onSnapToDefaultButtonChange
                    )
                    Win11ToggleRow(
                        title = "Display Pointer Trails",
                        subtitle = "Shows subtle Windows 11 trailing pointer paths during fast cursor movement",
                        checked = preferences.showPointerTrails,
                        onCheckedChange = onPointerTrailsChange
                    )
                    Win11ToggleRow(
                        title = "Lock Mouse Screen Position",
                        subtitle = "Prevents moving the mouse via its bottom-edge grip (amber LED indicator)",
                        checked = preferences.isFloatingMouseLocked,
                        onCheckedChange = onFloatingMouseLockedChange
                    )
                }

                // 2: Network & internet
                2 -> {
                    Win11ExpanderCard(
                        title = if (telemetry.isWifiConnected) "Wi-Fi Connected (${telemetry.networkLabel})" else "Network Status: ${telemetry.networkLabel}",
                        subtitle = "IPv4 address: ${telemetry.ipAddress}",
                        icon = Icons.Rounded.Wifi,
                        initiallyExpanded = true,
                        headerTrailing = {
                            Win11FluentButton(
                                text = "Open Wi-Fi Panel",
                                isPrimary = true,
                                onClick = onOpenWifiSettings
                            )
                        }
                    ) {
                        SpecRow("Connection State", telemetry.networkLabel)
                        SpecRow("IPv4 Address", telemetry.ipAddress)
                        SpecRow("Wi-Fi Adapter", if (telemetry.isWifiConnected) "Online & Active" else "Disconnected")
                        Text(
                            text = "Opens Android's live Internet / Wi-Fi quick panel to switch SSIDs or mobile data.",
                            style = MaterialTheme.typography.bodySmall,
                            color = pal.textSecondary
                        )
                    }
                }

                // 3: Personalization
                3 -> {
                    Text("Windows 11 Mica Theme Mode", style = MaterialTheme.typography.titleSmall, color = pal.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Win11PivotTab(
                            selected = preferences.isDarkTheme,
                            label = "Dark Mica",
                            onClick = { onDarkThemeChange(true) },
                            testTag = "settings_theme_dark",
                            modifier = Modifier.weight(1f)
                        )
                        Win11PivotTab(
                            selected = !preferences.isDarkTheme,
                            label = "Light Mica",
                            onClick = { onDarkThemeChange(false) },
                            testTag = "settings_theme_light",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text("Accent Color", style = MaterialTheme.typography.titleSmall, color = pal.textPrimary)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        Win11AccentPreset.entries.forEach { preset ->
                            val selected = preferences.accentPreset == preset
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (selected) pal.controlFill else pal.subtleFill)
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) Color(preset.lightHex) else pal.glassBorder,
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .clickable { onAccentPresetChange(preset) }
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                                    .testTag("settings_accent_${preset.name.lowercase()}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(Color(preset.lightHex))
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(preset.label, style = MaterialTheme.typography.labelSmall, color = pal.textPrimary)
                            }
                        }
                    }

                    Text("Windows 11 Wallpaper", style = MaterialTheme.typography.titleSmall, color = pal.textPrimary)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        listOf(0 to "Win11 Bloom", 1 to "Aurora Obsidian", 2 to "Cyber Grid").forEach { (idx, name) ->
                            Win11PivotTab(
                                selected = preferences.wallpaperVariant == idx,
                                label = name,
                                onClick = { onWallpaperChange(idx) }
                            )
                        }
                    }

                    Text("Desktop Icon Size", style = MaterialTheme.typography.titleSmall, color = pal.textPrimary)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        DesktopIconSize.entries.forEach { sz ->
                            Win11PivotTab(
                                selected = preferences.iconSize == sz,
                                label = sz.label,
                                onClick = { onIconSizeChange(sz) }
                            )
                        }
                    }

                    Text("Taskbar Items & Behavior", style = MaterialTheme.typography.titleSmall, color = pal.textPrimary)
                    Win11ToggleRow(
                        title = "Show Widgets on Taskbar",
                        subtitle = "Displays the live CPU & Widgets tile on the left taskbar",
                        checked = preferences.showWidgetsOnTaskbar,
                        onCheckedChange = onShowWidgetsOnTaskbarChange
                    )
                    Win11ToggleRow(
                        title = "Show Task View Button",
                        subtitle = "Shows virtual desktop & window switcher icon beside Search",
                        checked = preferences.showTaskViewOnTaskbar,
                        onCheckedChange = onShowTaskViewOnTaskbarChange
                    )
                    Win11ToggleRow(
                        title = "Show Battery Percentage in Taskbar",
                        subtitle = "Displays color-coded battery % next to the system tray battery icon",
                        checked = preferences.showBatteryPercentage,
                        onCheckedChange = onShowBatteryPercentageChange
                    )
                    Win11ToggleRow(
                        title = "Left-Aligned Taskbar (Classic Start)",
                        subtitle = "Aligns Start, Search & pinned icons to the left side of the taskbar",
                        checked = preferences.taskbarLeftAligned,
                        onCheckedChange = onTaskbarLeftAlignedChange
                    )
                    Win11ToggleRow(
                        title = "Quick Keyboard Shortcut Bar",
                        subtitle = "Shows quick pill buttons for Win+R, Win+Shift+S, Win+V & Ctrl+Alt+Del",
                        checked = preferences.showQuickShortcutBar,
                        onCheckedChange = onShowQuickShortcutBarChange
                    )
                    Win11ToggleRow(
                        title = "Windows 11 Sound Effects",
                        subtitle = "Plays synthesized Windows 11 boot, notification, recycle, and UI sounds",
                        checked = preferences.enableWin11Sounds,
                        onCheckedChange = onEnableWin11SoundsChange
                    )
                }

                // 4: Apps (Hybrid OS vs Native routing)
                4 -> {
                    Win11ToggleRow(
                        title = "Inside-Only Lock Mode",
                        subtitle = "Forces web & supported tools to stay inside DeskDroid windows without exiting Lock Task",
                        checked = preferences.insideOnlyMode,
                        onCheckedChange = onInsideOnlyToggle
                    )

                    Text("Per-App Execution Mode", style = MaterialTheme.typography.titleSmall, color = pal.textPrimary)
                    Text(
                        text = "Choose whether supported installed apps launch inside DeskDroid OS windows or open directly as native Android apps.",
                        style = MaterialTheme.typography.bodySmall,
                        color = pal.textSecondary
                    )

                    Win11TextBox(
                        value = appFilterQuery,
                        onValueChange = { appFilterQuery = it },
                        placeholder = "Filter installed apps...",
                        leadingIcon = Icons.Rounded.Search,
                        modifier = Modifier.fillMaxWidth()
                    )

                    val visibleApps = remember(installedApps, appFilterQuery) {
                        val base = if (appFilterQuery.isBlank()) installedApps else {
                            installedApps.filter {
                                it.label.contains(appFilterQuery, ignoreCase = true) ||
                                    it.packageName.contains(appFilterQuery, ignoreCase = true)
                            }
                        }
                        base.take(36)
                    }

                    if (visibleApps.isEmpty()) {
                        Text("No matching installed apps.", style = MaterialTheme.typography.bodySmall, color = pal.textSecondary)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            visibleApps.forEach { app ->
                                val currentPref = preferences.perAppLaunchOverrides[app.packageName] ?: AppRoutePreference.AUTO
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(pal.controlFill)
                                        .border(1.dp, pal.glassBorder, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    DrawableAppIcon(drawable = app.icon, contentDescription = app.label, modifier = Modifier.size(26.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(app.label, style = MaterialTheme.typography.bodySmall, color = pal.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = pal.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        AppRoutePreference.entries.forEach { opt ->
                                            val shortLabel = when (opt) {
                                                AppRoutePreference.AUTO -> "Auto"
                                                AppRoutePreference.IN_OS -> "OS"
                                                AppRoutePreference.EXTERNAL -> "Phone"
                                            }
                                            Win11PivotTab(
                                                selected = currentPref == opt,
                                                label = shortLabel,
                                                onClick = { onSetPerAppLaunchOverride(app.packageName, opt) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 5: Accounts
                5 -> {
                    Text("PC Account Name", style = MaterialTheme.typography.titleSmall, color = pal.textPrimary)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Win11TextBox(
                            value = userNameDraft,
                            onValueChange = { userNameDraft = it },
                            placeholder = "Account name",
                            leadingIcon = Icons.Rounded.Person,
                            onSubmit = { onPcUserNameChange(userNameDraft) },
                            modifier = Modifier.weight(1f)
                        )
                        Win11FluentButton(
                            text = "Apply",
                            isPrimary = true,
                            onClick = { onPcUserNameChange(userNameDraft) }
                        )
                    }

                    Text("Windows Hello / Sign-In & Shutdown PIN", style = MaterialTheme.typography.titleSmall, color = pal.textPrimary)
                    Text(
                        text = "Required on the Windows 11 Sign-In lock screen and before exiting DeskDroid OS.",
                        style = MaterialTheme.typography.bodySmall,
                        color = pal.textSecondary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Win11TextBox(
                            value = pinDraft,
                            onValueChange = { pinDraft = it },
                            placeholder = "Leave empty for no PIN",
                            isPassword = true,
                            leadingIcon = Icons.Rounded.Lock,
                            onSubmit = { onSaveShutdownPin(pinDraft) },
                            modifier = Modifier.weight(1f)
                        )
                        Win11FluentButton(
                            text = "Save PIN",
                            isPrimary = true,
                            onClick = { onSaveShutdownPin(pinDraft) }
                        )
                    }
                }

                // 6: Time & language
                6 -> {
                    val timeFmt = remember(preferences.use24HourClock) {
                        SimpleDateFormat(if (preferences.use24HourClock) "HH:mm:ss" else "h:mm:ss a", Locale.getDefault())
                    }
                    val dateStr = remember { SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault()).format(Date()) }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(pal.controlFill)
                            .border(1.dp, pal.glassBorder, RoundedCornerShape(6.dp))
                            .padding(14.dp)
                    ) {
                        Text(timeFmt.format(Date()), style = MaterialTheme.typography.headlineMedium, color = accent, fontWeight = FontWeight.Bold)
                        Text(dateStr, style = MaterialTheme.typography.bodySmall, color = pal.textSecondary)
                    }

                    Win11ToggleRow(
                        title = "24-Hour Clock Format",
                        subtitle = "Displays taskbar & lock screen time in 24-hour (HH:mm) format instead of 12-hour AM/PM",
                        checked = preferences.use24HourClock,
                        onCheckedChange = onUse24HourClockChange
                    )

                    Win11ToggleRow(
                        title = "Top-Edge Phone Notification Shade Pull",
                        subtitle = "Drag down or tap the top edge bar with the PC mouse to pull down the real Android status shade",
                        checked = preferences.topEdgeSystemShadeEnabled,
                        onCheckedChange = onTopEdgeShadeChange
                    )
                }

                // 7: Privacy & security
                7 -> {
                    Text("Live Android Integration Bridges", style = MaterialTheme.typography.titleSmall, color = pal.textPrimary)

                    Win11ExpanderCard(
                        title = "Live Notification Mirroring",
                        subtitle = if (telemetry.isNotificationListenerEnabled) "Active • Mirroring phone notifications to Action Center" else "Not enabled • Tap Enable to connect",
                        icon = Icons.Rounded.NotificationsActive,
                        initiallyExpanded = true,
                        headerTrailing = {
                            Win11FluentButton(
                                text = if (telemetry.isNotificationListenerEnabled) "Settings" else "Enable",
                                isPrimary = !telemetry.isNotificationListenerEnabled,
                                onClick = onOpenNotificationListenerSettings
                            )
                        }
                    ) {
                        Text(
                            text = "Streams real Android app notifications into the Windows 11 Notification Center and updates the taskbar badge.",
                            style = MaterialTheme.typography.bodySmall,
                            color = pal.textSecondary
                        )
                    }

                    Win11ExpanderCard(
                        title = "Mouse Top-Edge Shade Accessibility Bridge",
                        subtitle = if (telemetry.isAccessibilityServiceEnabled) "Active • Mouse can pull real Android shade" else "Not enabled • Tap Enable to grant",
                        icon = Icons.Rounded.Security,
                        initiallyExpanded = true,
                        headerTrailing = {
                            Win11FluentButton(
                                text = if (telemetry.isAccessibilityServiceEnabled) "Settings" else "Enable",
                                isPrimary = !telemetry.isAccessibilityServiceEnabled,
                                onClick = onOpenAccessibilityShadeSettings
                            )
                        }
                    ) {
                        Text(
                            text = "Allows your DeskDroid mouse cursor and Control Center tiles to expand Android's real notification shade & quick settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = pal.textSecondary
                        )
                    }

                    Text("Kiosk Lock & System Policies", style = MaterialTheme.typography.titleSmall, color = pal.textPrimary)
                    Win11ToggleRow(
                        title = "Mandatory Boot Lock Gate",
                        subtitle = "Requires Default Home Launcher + Screen Pinning before unlocking desktop",
                        checked = preferences.requireMandatoryLockGate,
                        onCheckedChange = onMandatoryGateToggle
                    )
                    Win11ToggleRow(
                        title = "Auto-Lock Screen Pinning on Launch",
                        subtitle = "Automatically engages Lock Task when DeskDroid OS opens",
                        checked = preferences.strictLockOnStart,
                        onCheckedChange = onStrictLockToggle
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Win11FluentButton(
                            text = "Windows Security Hub",
                            isPrimary = false,
                            onClick = onOpenPermissions,
                            modifier = Modifier.weight(1f)
                        )
                        Win11FluentButton(
                            text = "Group Policy (gpedit.msc)",
                            isPrimary = false,
                            onClick = onOpenGroupPolicy,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // 8: Windows Update
                else -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(pal.controlFill)
                            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                            .padding(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(30.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("You're up to date", style = MaterialTheme.typography.titleMedium, color = pal.textPrimary)
                                Text(lastUpdateCheckTime, style = MaterialTheme.typography.bodySmall, color = pal.textSecondary)
                            }
                        }
                        Win11FluentButton(
                            text = "Check for updates",
                            isPrimary = true,
                            icon = Icons.Rounded.Refresh,
                            onClick = {
                                val now = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
                                lastUpdateCheckTime = "Last checked: Today at $now • No updates available"
                            }
                        )
                    }

                    HorizontalDivider(color = pal.glassBorder)
                    Text("OS Build Details", style = MaterialTheme.typography.titleSmall, color = pal.textPrimary)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(pal.controlFill)
                            .border(1.dp, pal.glassBorder, RoundedCornerShape(6.dp))
                            .padding(12.dp)
                    ) {
                        SpecRow("Edition", "Windows 11 Pro (DeskDroid Shell)")
                        SpecRow("Version", "24H2")
                        SpecRow("OS Build", "26100.3194")
                        SpecRow("Experience", "Fluent 2 + Mica Acrylic")
                    }
                }
            }
        }
    }
}
