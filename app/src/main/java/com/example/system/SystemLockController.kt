package com.example.system

import android.Manifest
import android.app.Activity
import android.app.ActivityManager
import android.app.admin.DevicePolicyManager
import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.model.OrientationPreference
import com.example.model.PermissionActionType
import com.example.model.PermissionStatusItem
import com.example.model.ShutdownExitMode
import kotlinx.coroutines.delay

object SystemLockController {

    fun applyImmersiveFullscreen(activity: Activity) {
        WindowCompat.setDecorFitsSystemWindows(activity.window, false)
        val controller = WindowInsetsControllerCompat(activity.window, activity.window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false
    }

    fun applyOrientationPreference(activity: Activity, preference: OrientationPreference) {
        activity.requestedOrientation = when (preference) {
            OrientationPreference.AUTO -> ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
            OrientationPreference.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            OrientationPreference.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        }
    }

    fun isInLockTaskMode(context: Context): Boolean {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            am.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE
        } else {
            @Suppress("DEPRECATION")
            am.isInLockTaskMode
        }
    }

    fun isDeviceOwner(context: Context): Boolean {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
            ?: return false
        return dpm.isDeviceOwnerApp(context.packageName)
    }

    fun enableDeviceOwnerLockPoliciesIfPossible(context: Context) {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager ?: return
        if (dpm.isDeviceOwnerApp(context.packageName)) {
            val admin = ComponentName(context, DeskDroidDeviceAdminReceiver::class.java)
            runCatching {
                dpm.setLockTaskPackages(admin, arrayOf(context.packageName))
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    dpm.setLockTaskFeatures(
                        admin,
                        DevicePolicyManager.LOCK_TASK_FEATURE_NONE
                    )
                }
            }
        }
    }

    fun startStrictLockTask(activity: Activity): Boolean {
        return runCatching {
            enableDeviceOwnerLockPoliciesIfPossible(activity)
            if (!isInLockTaskMode(activity)) {
                activity.startLockTask()
            }
            true
        }.getOrDefault(false)
    }

    suspend fun releaseLockTaskAndWait(activity: Activity, maxWaitMs: Long = 520L): Boolean {
        runCatching {
            if (isInLockTaskMode(activity)) {
                activity.stopLockTask()
            }
        }
        val stepMs = 40L
        var elapsed = 0L
        while (elapsed < maxWaitMs && isInLockTaskMode(activity)) {
            delay(stepMs)
            elapsed += stepMs
        }
        return !isInLockTaskMode(activity)
    }

    fun buildLauncherSettingsFallbackIntents(): List<Intent> {
        return listOf(
            Intent(Settings.ACTION_HOME_SETTINGS),
            Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
    }

    fun findExternalHomeLauncherIntent(context: Context): Intent? {
        val homeQuery = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val candidates = runCatching {
            context.packageManager.queryIntentActivities(homeQuery, PackageManager.MATCH_DEFAULT_ONLY)
        }.getOrDefault(emptyList())
            .filter { info ->
                val pkg = info.activityInfo?.packageName
                !pkg.isNullOrBlank() && pkg != context.packageName
            }

        val preferred = candidates.firstOrNull { info ->
            val flags = info.activityInfo?.applicationInfo?.flags ?: 0
            (flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0
        } ?: candidates.firstOrNull() ?: return null

        val activityInfo = preferred.activityInfo ?: return null
        return Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            component = ComponentName(activityInfo.packageName, activityInfo.name)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
    }

    private fun launchLauncherSettingsWithFallback(activity: Activity): Boolean {
        for (baseIntent in buildLauncherSettingsFallbackIntents()) {
            val intent = Intent(baseIntent).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            )
            if (intent.resolveActivity(activity.packageManager) != null) {
                val started = runCatching { activity.startActivity(intent) }.isSuccess
                if (started) return true
            }
        }
        return false
    }

    private fun closeDeskDroidTask(activity: Activity) {
        runCatching { activity.moveTaskToBack(true) }
        runCatching {
            activity.finishAndRemoveTask()
        }.onFailure {
            runCatching { activity.finishAffinity() }
                .onFailure { activity.finish() }
        }
    }

    suspend fun executeReliableShutdownExit(activity: Activity, mode: ShutdownExitMode): Boolean {
        val lockReleased = releaseLockTaskAndWait(activity)
        val isDefaultHome = isDefaultHomeLauncher(activity)

        val launchedExternalTarget = when {
            mode == ShutdownExitMode.SWITCH_HOME_SETTINGS -> {
                val opened = launchLauncherSettingsWithFallback(activity)
                if (opened) delay(120L)
                opened
            }
            mode == ShutdownExitMode.QUICK_EXIT_TO_STOCK_HOME || isDefaultHome -> {
                val stockHomeIntent = findExternalHomeLauncherIntent(activity)
                val launchedStock = stockHomeIntent != null && runCatching {
                    activity.startActivity(stockHomeIntent)
                }.isSuccess
                val launchedAny = if (launchedStock) {
                    true
                } else {
                    launchLauncherSettingsWithFallback(activity)
                }
                if (launchedAny) delay(120L)
                launchedAny
            }
            else -> true
        }

        closeDeskDroidTask(activity)
        return lockReleased && launchedExternalTarget
    }

    fun stopStrictLockTaskAndShutdown(activity: Activity) {
        runCatching {
            if (isInLockTaskMode(activity)) {
                activity.stopLockTask()
            }
        }
        closeDeskDroidTask(activity)
    }

    fun stopLockTaskAndOpenHomePicker(activity: Activity) {
        runCatching {
            if (isInLockTaskMode(activity)) {
                activity.stopLockTask()
            }
        }
        launchLauncherSettingsWithFallback(activity)
        closeDeskDroidTask(activity)
    }

    fun isDefaultHomeLauncher(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                return roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            }
        }
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolveInfo = context.packageManager.resolveActivity(
            intent,
            PackageManager.MATCH_DEFAULT_ONLY
        )
        return resolveInfo?.activityInfo?.packageName == context.packageName
    }

    fun openDefaultLauncherSettings(context: Context): Intent? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null &&
                roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            ) {
                return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        }
        return Intent(Settings.ACTION_HOME_SETTINGS)
    }

    fun openDefaultLauncherIntents(context: Context): List<Intent> {
        return buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = context.getSystemService(RoleManager::class.java)
                if (roleManager != null &&
                    roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                    !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
                ) {
                    add(roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME))
                }
            }
            add(Intent(Settings.ACTION_HOME_SETTINGS))
            add(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
            add(Intent(Settings.ACTION_SETTINGS))
        }
    }

    fun openHomeSettingsFallbackIntent(): Intent {
        return Intent(Settings.ACTION_HOME_SETTINGS)
    }

    fun openPinningSecuritySettingsIntent(): Intent {
        return Intent(Settings.ACTION_SECURITY_SETTINGS)
    }

    fun openSecuritySettingsIntents(): List<Intent> {
        return listOf(
            Intent(Settings.ACTION_SECURITY_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
    }

    fun isNotificationListenerEnabled(context: Context): Boolean {
        return LiveNotificationBridge.isEnabled(context)
    }

    fun openNotificationListenerSettingsIntents(): List<Intent> {
        return listOf(
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
    }

    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        if (DeskDroidAccessibilityService.isServiceConnected.value) return true
        val flat = runCatching {
            Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            )
        }.getOrNull().orEmpty()
        return flat.contains(context.packageName)
    }

    fun openAccessibilitySettingsIntents(): List<Intent> {
        return listOf(
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
    }

    fun openWifiSettingsIntents(): List<Intent> {
        return buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY))
            }
            add(Intent(Settings.ACTION_WIFI_SETTINGS))
            add(Intent(Settings.ACTION_SETTINGS))
        }
    }

    fun openBluetoothSettingsIntents(): List<Intent> {
        return listOf(
            Intent(Settings.ACTION_BLUETOOTH_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
    }

    fun openAppDetailsIntent(context: Context): Intent {
        return Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}")
        )
    }

    fun openAppDetailsIntents(context: Context): List<Intent> {
        return listOf(
            openAppDetailsIntent(context),
            Intent(Settings.ACTION_SETTINGS)
        )
    }

    fun hasAllFilesAccess(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { Environment.isExternalStorageManager() }.getOrDefault(false)
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                ) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun openAllFilesAccessIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(
                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.parse("package:${context.packageName}")
            )
        } else {
            openAppDetailsIntent(context)
        }
    }

    fun openAllFilesAccessIntents(context: Context): List<Intent> {
        return buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(
                    Intent(
                        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                        Uri.parse("package:${context.packageName}")
                    )
                )
                add(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
            }
            add(openAppDetailsIntent(context))
            add(Intent(Settings.ACTION_SETTINGS))
        }
    }

    fun canWriteSystemSettings(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.System.canWrite(context)
        } else {
            true
        }
    }

    fun openWriteSettingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Intent(
                Settings.ACTION_MANAGE_WRITE_SETTINGS,
                Uri.parse("package:${context.packageName}")
            )
        } else {
            Intent(Settings.ACTION_SETTINGS)
        }
    }

    fun openWriteSettingsIntents(context: Context): List<Intent> {
        return buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                add(
                    Intent(
                        Settings.ACTION_MANAGE_WRITE_SETTINGS,
                        Uri.parse("package:${context.packageName}")
                    )
                )
            }
            add(openAppDetailsIntent(context))
            add(Intent(Settings.ACTION_SETTINGS))
        }
    }

    suspend fun launchSettingsWithFallback(
        activity: Activity?,
        context: Context,
        fallbackIntents: List<Intent>,
        launcherCallback: ((Intent) -> Unit)? = null
    ): Boolean {
        if (activity != null && isInLockTaskMode(activity)) {
            releaseLockTaskAndWait(activity)
        }
        val pm = context.packageManager
        for (candidate in fallbackIntents) {
            if (candidate.resolveActivity(pm) == null) continue
            if (launcherCallback != null) {
                val ok = runCatching { launcherCallback(Intent(candidate)) }.isSuccess
                if (ok) return true
            }
            val direct = Intent(candidate).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val okDirect = runCatching { context.startActivity(direct) }.isSuccess
            if (okDirect) return true
        }
        return false
    }

    fun hasPermission(context: Context, permission: String): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            permission
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun buildPermissionList(context: Context): List<PermissionStatusItem> {
        val storageGranted = hasAllFilesAccess(context)
        val mediaPerms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            listOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_AUDIO
            )
        } else {
            listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        val mediaGranted = mediaPerms.all { hasPermission(context, it) } || storageGranted

        val cameraGranted = hasPermission(context, Manifest.permission.CAMERA)
        val micGranted = hasPermission(context, Manifest.permission.RECORD_AUDIO)
        val locationGranted = hasPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ||
            hasPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        val btGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            hasPermission(context, Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            true
        }
        val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            hasPermission(context, Manifest.permission.POST_NOTIFICATIONS)
        } else {
            true
        }

        return listOf(
            PermissionStatusItem(
                id = "default_launcher",
                title = "Default Home Launcher",
                subtitle = "Keeps Home key inside DeskDroid OS instead of stock Android",
                isGranted = isDefaultHomeLauncher(context),
                isCritical = true,
                actionType = PermissionActionType.DEFAULT_LAUNCHER
            ),
            PermissionStatusItem(
                id = "screen_pinning",
                title = "Strict Lock Task (Screen Pinning)",
                subtitle = "Locks Back & Recents until Shutdown button is pressed",
                isGranted = isInLockTaskMode(context),
                isCritical = true,
                actionType = PermissionActionType.SCREEN_PINNING_LOCK
            ),
            PermissionStatusItem(
                id = "all_files",
                title = "All Files Storage Access",
                subtitle = "Full File Explorer read/write access to phone memory",
                isGranted = storageGranted,
                isCritical = true,
                actionType = PermissionActionType.ALL_FILES_ACCESS
            ),
            PermissionStatusItem(
                id = "media_access",
                title = "Photos, Video & Audio Library",
                subtitle = "View & play device media inside DeskDroid windows",
                isGranted = mediaGranted,
                isCritical = false,
                actionType = PermissionActionType.RUNTIME_PERMISSION,
                manifestPermissions = mediaPerms
            ),
            PermissionStatusItem(
                id = "camera",
                title = "Camera Access",
                subtitle = "Used by browser video calls & quick media capture",
                isGranted = cameraGranted,
                isCritical = false,
                actionType = PermissionActionType.RUNTIME_PERMISSION,
                manifestPermissions = listOf(Manifest.permission.CAMERA)
            ),
            PermissionStatusItem(
                id = "microphone",
                title = "Microphone Access",
                subtitle = "Voice & audio recording permissions for desktop web apps",
                isGranted = micGranted,
                isCritical = false,
                actionType = PermissionActionType.RUNTIME_PERMISSION,
                manifestPermissions = listOf(Manifest.permission.RECORD_AUDIO)
            ),
            PermissionStatusItem(
                id = "location",
                title = "Location & Wi-Fi Info",
                subtitle = "Allows Wi-Fi SSID telemetry and browser location requests",
                isGranted = locationGranted,
                isCritical = false,
                actionType = PermissionActionType.RUNTIME_PERMISSION,
                manifestPermissions = listOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            ),
            PermissionStatusItem(
                id = "bluetooth",
                title = "Bluetooth Devices",
                subtitle = "Manage paired external keyboards & mice",
                isGranted = btGranted,
                isCritical = false,
                actionType = PermissionActionType.RUNTIME_PERMISSION,
                manifestPermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    listOf(Manifest.permission.BLUETOOTH_CONNECT)
                } else {
                    emptyList()
                }
            ),
            PermissionStatusItem(
                id = "notifications",
                title = "System Notifications",
                subtitle = "Desktop download & system alert notifications",
                isGranted = notifGranted,
                isCritical = false,
                actionType = PermissionActionType.RUNTIME_PERMISSION,
                manifestPermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    listOf(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    emptyList()
                }
            ),
            PermissionStatusItem(
                id = "write_settings",
                title = "Modify System Settings",
                subtitle = "Adjust screen brightness & orientation policies",
                isGranted = canWriteSystemSettings(context),
                isCritical = false,
                actionType = PermissionActionType.WRITE_SETTINGS
            ),
            PermissionStatusItem(
                id = "notification_listener",
                title = "Live Phone Notification Bridge",
                subtitle = "Sync real Android notifications into Windows 11 Notification Center",
                isGranted = isNotificationListenerEnabled(context),
                isCritical = false,
                actionType = PermissionActionType.NOTIFICATION_LISTENER
            ),
            PermissionStatusItem(
                id = "accessibility_shade",
                title = "System Shade Mouse Pull-Down",
                subtitle = "Pull down phone Notification & Quick Settings bars via mouse top-edge drag",
                isGranted = isAccessibilityServiceEnabled(context),
                isCritical = false,
                actionType = PermissionActionType.ACCESSIBILITY_SHADE
            ),
            PermissionStatusItem(
                id = "device_owner",
                title = "Unbreakable Kiosk (ADB Device Owner)",
                subtitle = "Optional ADB setup to also lock Power Menu & unpin gestures",
                isGranted = isDeviceOwner(context),
                isCritical = false,
                actionType = PermissionActionType.DEVICE_OWNER_GUIDE
            )
        )
    }

    fun getDeviceOwnerAdbCommand(context: Context): String {
        return "adb shell dpm set-device-owner ${context.packageName}/${DeskDroidDeviceAdminReceiver::class.java.name}"
    }
}
