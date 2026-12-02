package com.example.data

import android.app.ActivityManager
import android.bluetooth.BluetoothManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import com.example.model.FileItemNode
import com.example.model.FileMimeCategory
import com.example.model.InstalledAppInfo
import com.example.model.RecycleBinEntry
import com.example.model.SystemTelemetry
import com.example.model.VaultEntry
import com.example.system.ArchiveAndVaultOperations
import com.example.system.LiveNotificationBridge
import com.example.system.SystemLockController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.UUID
import kotlin.math.roundToInt

class SystemRepository(private val context: Context) {

    private var prevCpuTotal = 0L
    private var prevCpuIdle = 0L

    fun getWorkspaceFallbackRoot(): File {
        val dir = File(context.filesDir, "DeskDroidWorkspace")
        if (!dir.exists()) {
            dir.mkdirs()
            File(dir, "Desktop").mkdirs()
            File(dir, "Documents").mkdirs()
            File(dir, "Notes").mkdirs()
            File(dir, "Downloads").mkdirs()
            File(dir, "Pictures").mkdirs()
            File(dir, "Music").mkdirs()
            File(dir, "Videos").mkdirs()
            val readme = File(dir, "Documents/Welcome_Windows11_PC.txt")
            if (!readme.exists()) {
                readme.writeText(
                    "DeskDroid OS — Windows 11 Pro Workspace\n" +
                        "--------------------------------------\n" +
                        "This is your Local Disk (C:) workspace.\n" +
                        "Grant 'All Files Storage Access' in Windows Security to browse full Internal Storage (D:).\n"
                )
            }
        }
        return dir
    }

    fun getDesktopDir(): File {
        val dir = File(getWorkspaceFallbackRoot(), "Desktop")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getPrimaryStorageRoot(): File {
        val ext = Environment.getExternalStorageDirectory()
        return if (ext != null && ext.exists() && ext.canRead()) {
            ext
        } else {
            getWorkspaceFallbackRoot()
        }
    }

    fun getScreenshotsDir(): File {
        val extPictures = File(getPrimaryStorageRoot(), "Pictures/Screenshots")
        if (extPictures.exists() || extPictures.mkdirs()) return extPictures
        val fallback = File(getWorkspaceFallbackRoot(), "Screenshots")
        fallback.mkdirs()
        return fallback
    }

    fun getVaultDir(): File {
        val dir = File(context.filesDir, "DeskDroidVault")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun getRecycleBinDir(): File {
        val dir = File(context.filesDir, "DeskDroidRecycleBin")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun getRecycleIndexFile(): File {
        return File(getRecycleBinDir(), ".recycle_index")
    }

    suspend fun loadInstalledApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        val seen = HashSet<String>()
        resolveInfos.mapNotNull { info ->
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            if (pkg == context.packageName || !seen.add(pkg)) return@mapNotNull null
            val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg)
            val icon = runCatching { info.loadIcon(pm) }.getOrNull()
            val isSys = (info.activityInfo.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            InstalledAppInfo(
                packageName = pkg,
                label = label,
                isSystemApp = isSys,
                icon = icon
            )
        }.sortedBy { it.label.lowercase() }
    }

    fun launchInstalledApp(packageName: String): Boolean {
        val pm = context.packageManager
        val launchIntent = pm.getLaunchIntentForPackage(packageName)
            ?: pm.getLeanbackLaunchIntentForPackage(packageName)
            ?: run {
                val query = Intent(Intent.ACTION_MAIN).setPackage(packageName)
                val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.queryIntentActivities(query, PackageManager.ResolveInfoFlags.of(0L)).firstOrNull()
                } else {
                    @Suppress("DEPRECATION")
                    pm.queryIntentActivities(query, 0).firstOrNull()
                }
                val activityInfo = info?.activityInfo
                if (activityInfo != null) {
                    Intent(Intent.ACTION_MAIN).apply {
                        component = ComponentName(activityInfo.packageName, activityInfo.name)
                    }
                } else {
                    null
                }
            } ?: return false

        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return runCatching {
            context.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }

    fun getMediaVolumeFraction(): Float {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 0.7f
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val current = am.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, max)
        return (current.toFloat() / max.toFloat()).coerceIn(0f, 1f)
    }

    fun setMediaVolumeFraction(fraction: Float, showUi: Boolean = false): Float {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return fraction
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = (fraction.coerceIn(0f, 1f) * max).roundToInt().coerceIn(0, max)
        val flags = if (showUi) AudioManager.FLAG_SHOW_UI else 0
        runCatching {
            am.setStreamVolume(AudioManager.STREAM_MUSIC, target, flags)
        }
        return getMediaVolumeFraction()
    }

    fun stepMediaVolume(deltaSteps: Int, showUi: Boolean = false): Float {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 0.7f
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val current = am.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, max)
        val next = (current + deltaSteps).coerceIn(0, max)
        val flags = if (showUi) AudioManager.FLAG_SHOW_UI else 0
        runCatching {
            am.setStreamVolume(AudioManager.STREAM_MUSIC, next, flags)
        }
        return getMediaVolumeFraction()
    }

    fun openAppDetails(packageName: String) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:$packageName")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    suspend fun listDirectory(path: String, includeHidden: Boolean = false): List<FileItemNode> = withContext(Dispatchers.IO) {
        val dir = File(path)
        if (!dir.exists() || !dir.isDirectory) return@withContext emptyList()
        val children = dir.listFiles() ?: return@withContext emptyList()
        children
            .filter { file ->
                includeHidden || (!file.name.startsWith(".") && !file.isHidden)
            }
            .map { file ->
                val ext = if (file.isDirectory) "" else file.extension.lowercase()
                val visibleChildCount = if (file.isDirectory) {
                    file.listFiles()?.count { child ->
                        includeHidden || (!child.name.startsWith(".") && !child.isHidden)
                    } ?: 0
                } else 0
                FileItemNode(
                    name = file.name,
                    path = file.absolutePath,
                    isDirectory = file.isDirectory,
                    sizeBytes = if (file.isDirectory) 0L else file.length(),
                    lastModified = file.lastModified(),
                    extension = ext,
                    category = classifyExtension(file.isDirectory, ext),
                    childCount = visibleChildCount
                )
            }
            .sortedWith(
                compareByDescending<FileItemNode> { it.isDirectory }
                    .thenBy { it.name.lowercase() }
            )
    }

    suspend fun listDirectoriesOnly(path: String, includeHidden: Boolean = false): List<FileItemNode> = withContext(Dispatchers.IO) {
        listDirectory(path, includeHidden).filter { it.isDirectory }
    }

    suspend fun createFolder(parentPath: String, name: String): Boolean = withContext(Dispatchers.IO) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return@withContext false
        val target = File(parentPath, cleanName)
        !target.exists() && target.mkdirs()
    }

    suspend fun createTextFile(parentPath: String, name: String): File? = withContext(Dispatchers.IO) {
        val clean = name.trim().ifEmpty { "New Text Document.txt" }
        val finalName = if (clean.contains(".")) clean else "$clean.txt"
        val target = File(parentPath, finalName)
        if (target.exists()) return@withContext null
        runCatching {
            target.parentFile?.mkdirs()
            target.writeText("")
            target
        }.getOrNull()
    }

    suspend fun renameFileOrFolder(path: String, newName: String): Boolean = withContext(Dispatchers.IO) {
        val cleanName = newName.trim()
        if (cleanName.isEmpty()) return@withContext false
        val source = File(path)
        val dest = File(source.parentFile ?: return@withContext false, cleanName)
        source.exists() && !dest.exists() && source.renameTo(dest)
    }

    suspend fun moveToRecycleBin(path: String): Boolean = withContext(Dispatchers.IO) {
        val src = File(path)
        if (!src.exists()) return@withContext false
        val id = UUID.randomUUID().toString()
        val binTarget = File(getRecycleBinDir(), "${id}_${src.name}")
        val copied = runCatching {
            if (src.isDirectory) {
                src.copyRecursively(binTarget, overwrite = true) && src.deleteRecursively()
            } else {
                src.copyTo(binTarget, overwrite = true)
                src.delete()
            }
        }.getOrDefault(false)
        if (!copied) return@withContext false

        val size = if (binTarget.isDirectory) computeDirSize(binTarget) else binTarget.length()
        val line = listOf(
            id,
            src.name.replace("||", "_"),
            src.absolutePath.replace("||", "_"),
            binTarget.absolutePath,
            src.isDirectory.toString(),
            size.toString(),
            System.currentTimeMillis().toString()
        ).joinToString("||")
        val indexFile = getRecycleIndexFile()
        indexFile.appendText(line + "\n")
        true
    }

    suspend fun listRecycleBin(): List<RecycleBinEntry> = withContext(Dispatchers.IO) {
        val indexFile = getRecycleIndexFile()
        if (!indexFile.exists()) return@withContext emptyList()
        indexFile.readLines().mapNotNull { line ->
            val p = line.split("||")
            if (p.size == 7 && File(p[3]).exists()) {
                RecycleBinEntry(
                    id = p[0],
                    name = p[1],
                    originalPath = p[2],
                    binPath = p[3],
                    isDirectory = p[4].toBoolean(),
                    sizeBytes = p[5].toLongOrNull() ?: 0L,
                    deletedAt = p[6].toLongOrNull() ?: 0L
                )
            } else null
        }.sortedByDescending { it.deletedAt }
    }

    suspend fun restoreFromRecycleBin(entry: RecycleBinEntry): Boolean = withContext(Dispatchers.IO) {
        val binFile = File(entry.binPath)
        if (!binFile.exists()) return@withContext false
        val dest = File(entry.originalPath)
        dest.parentFile?.mkdirs()
        val finalDest = if (dest.exists()) {
            File(dest.parentFile, "restored_${entry.name}")
        } else dest

        val ok = runCatching {
            if (binFile.isDirectory) {
                binFile.copyRecursively(finalDest, overwrite = true) && binFile.deleteRecursively()
            } else {
                binFile.copyTo(finalDest, overwrite = true)
                binFile.delete()
            }
        }.getOrDefault(false)

        if (ok) removeIndexEntry(entry.id)
        ok
    }

    suspend fun permanentlyDeleteFromBin(entry: RecycleBinEntry): Boolean = withContext(Dispatchers.IO) {
        val binFile = File(entry.binPath)
        val ok = if (binFile.exists()) {
            if (binFile.isDirectory) binFile.deleteRecursively() else binFile.delete()
        } else true
        removeIndexEntry(entry.id)
        ok
    }

    suspend fun emptyRecycleBin(): Boolean = withContext(Dispatchers.IO) {
        val dir = getRecycleBinDir()
        dir.listFiles()?.forEach { f ->
            if (f.isDirectory) f.deleteRecursively() else f.delete()
        }
        true
    }

    private fun removeIndexEntry(id: String) {
        val indexFile = getRecycleIndexFile()
        if (!indexFile.exists()) return
        val remaining = indexFile.readLines().filterNot { it.startsWith("$id||") }
        indexFile.writeText(if (remaining.isEmpty()) "" else remaining.joinToString("\n") + "\n")
    }

    private fun computeDirSize(dir: File): Long {
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    suspend fun copyFile(sourcePath: String, destDirPath: String): Boolean = withContext(Dispatchers.IO) {
        val src = File(sourcePath)
        val destDir = File(destDirPath)
        if (!src.exists() || !destDir.isDirectory) return@withContext false
        if (src.isDirectory && (destDir.absolutePath == src.absolutePath ||
                destDir.absolutePath.startsWith(src.absolutePath + File.separator))
        ) {
            return@withContext false
        }
        val dest = File(destDir, src.name)
        val finalDest = if (dest.exists()) {
            File(destDir, "copy_${System.currentTimeMillis()}_${src.name}")
        } else {
            dest
        }
        runCatching {
            if (src.isDirectory) {
                src.copyRecursively(finalDest, overwrite = false)
            } else {
                src.copyTo(finalDest, overwrite = false)
                true
            }
        }.getOrDefault(false)
    }

    suspend fun moveFile(sourcePath: String, destDirPath: String): Boolean = withContext(Dispatchers.IO) {
        val src = File(sourcePath)
        val destDir = File(destDirPath)
        if (!src.exists() || !destDir.isDirectory) return@withContext false
        if (src.parentFile?.absolutePath == destDir.absolutePath) return@withContext true
        if (src.isDirectory && (destDir.absolutePath == src.absolutePath ||
                destDir.absolutePath.startsWith(src.absolutePath + File.separator))
        ) {
            return@withContext false
        }
        val directDest = File(destDir, src.name)
        if (!directDest.exists() && runCatching { src.renameTo(directDest) }.getOrDefault(false)) {
            return@withContext true
        }
        val copied = copyFile(sourcePath, destDirPath)
        if (!copied) return@withContext false
        if (src.isDirectory) src.deleteRecursively() else src.delete()
    }

    suspend fun readTextFile(path: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(path)
            if (!file.exists() || file.isDirectory) error("Invalid file")
            if (file.length() > 512 * 1024) {
                file.bufferedReader().use { reader ->
                    val buf = CharArray(64 * 1024)
                    val read = reader.read(buf)
                    if (read > 0) String(buf, 0, read) + "\n\n... [Truncated large file]" else ""
                }
            } else {
                file.readText()
            }
        }
    }

    suspend fun writeTextFile(path: String, content: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(path)
            file.parentFile?.mkdirs()
            file.writeText(content)
            file.absolutePath
        }
    }

    suspend fun collectTelemetry(activeWindowCount: Int = 0): SystemTelemetry = withContext(Dispatchers.IO) {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) (level * 100 / scale) else 100
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalMb = memInfo.totalMem / (1024L * 1024L)
        val availMb = memInfo.availMem / (1024L * 1024L)
        val usedMb = (totalMb - availMb).coerceAtLeast(0L)

        val statPath = runCatching { Environment.getExternalStorageDirectory().path }
            .getOrDefault(context.filesDir.path)
        val statFs = runCatching { StatFs(statPath) }.getOrNull()
        val totalBytes = statFs?.totalBytes ?: 0L
        val availBytes = statFs?.availableBytes ?: 0L
        val totalGb = totalBytes / (1024f * 1024f * 1024f)
        val usedGb = (totalBytes - availBytes).coerceAtLeast(0L) / (1024f * 1024f * 1024f)

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val isCell = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        val isEth = caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
        val netLabel = when {
            isWifi -> "Wi-Fi"
            isEth -> "Ethernet"
            isCell -> "Cellular"
            else -> "Offline"
        }

        val cpuPct = readCpuUsagePercent(usedMb, totalMb, activeWindowCount)

        val btEnabled = runCatching {
            val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            bm?.adapter?.isEnabled == true
        }.getOrDefault(false)

        SystemTelemetry(
            batteryPercent = pct,
            isCharging = isCharging,
            cpuPercent = cpuPct,
            ramUsedMb = usedMb,
            ramTotalMb = totalMb,
            storageUsedGb = usedGb,
            storageTotalGb = totalGb,
            networkLabel = netLabel,
            isWifiConnected = isWifi,
            isBluetoothEnabled = btEnabled,
            ipAddress = resolveLocalIpAddress(),
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            deviceModel = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}",
            isDefaultLauncher = SystemLockController.isDefaultHomeLauncher(context),
            isInLockTaskMode = SystemLockController.isInLockTaskMode(context),
            isDeviceOwner = SystemLockController.isDeviceOwner(context),
            isNotificationListenerEnabled = LiveNotificationBridge.isEnabled(context),
            isAccessibilityServiceEnabled = SystemLockController.isAccessibilityServiceEnabled(context)
        )
    }

    private fun readCpuUsagePercent(usedMb: Long, totalMb: Long, activeWindowCount: Int): Float {
        val procRead = runCatching {
            val line = File("/proc/stat").bufferedReader().readLine()
            val parts = line.trim().split(Regex("\\s+")).drop(1).mapNotNull { it.toLongOrNull() }
            if (parts.size >= 4) {
                val idle = parts[3] + (parts.getOrNull(4) ?: 0L)
                val total = parts.sum()
                val diffTotal = total - prevCpuTotal
                val diffIdle = idle - prevCpuIdle
                prevCpuTotal = total
                prevCpuIdle = idle
                if (diffTotal > 0L) {
                    ((diffTotal - diffIdle).toFloat() / diffTotal.toFloat() * 100f).coerceIn(2f, 99f)
                } else null
            } else null
        }.getOrNull()

        if (procRead != null) return procRead
        val ramFactor = if (totalMb > 0L) (usedMb.toFloat() / totalMb.toFloat()) * 22f else 10f
        return (6f + activeWindowCount * 4.5f + ramFactor).coerceIn(4f, 92f)
    }

    private fun resolveLocalIpAddress(): String {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (!addr.isLoopbackAddress && addr is Inet4Address) {
                        return addr.hostAddress ?: "0.0.0.0"
                    }
                }
            }
            "127.0.0.1"
        }.getOrDefault("0.0.0.0")
    }

    private fun classifyExtension(isDir: Boolean, ext: String): FileMimeCategory {
        if (isDir) return FileMimeCategory.FOLDER
        return when (ext) {
            "jpg", "jpeg", "png", "webp", "gif", "bmp", "heic" -> FileMimeCategory.IMAGE
            "mp4", "mkv", "avi", "mov", "webm", "3gp" -> FileMimeCategory.VIDEO
            "mp3", "wav", "ogg", "m4a", "flac", "aac" -> FileMimeCategory.AUDIO
            "txt", "md", "json", "xml", "kt", "java", "py", "html", "css", "js", "log", "csv", "ini" ->
                FileMimeCategory.TEXT
            "apk" -> FileMimeCategory.APK
            "zip", "rar", "7z", "tar", "gz" -> FileMimeCategory.ARCHIVE
            else -> FileMimeCategory.OTHER
        }
    }

    suspend fun scanGalleryMedia(): List<com.example.model.GalleryMediaItem> = withContext(Dispatchers.IO) {
        val roots = buildList {
            val ext = Environment.getExternalStorageDirectory()
            if (ext != null && ext.exists()) {
                add(File(ext, "DCIM"))
                add(File(ext, "Pictures"))
                add(File(ext, "Movies"))
                add(File(ext, "Music"))
                add(File(ext, "Download"))
            }
            add(getWorkspaceFallbackRoot())
        }
        val mediaCategories = setOf(
            FileMimeCategory.IMAGE,
            FileMimeCategory.VIDEO,
            FileMimeCategory.AUDIO
        )
        val collected = mutableListOf<com.example.model.GalleryMediaItem>()
        val seenPaths = HashSet<String>()

        fun walk(dir: File, depth: Int) {
            if (depth > 3 || !dir.exists() || !dir.isDirectory) return
            val files = dir.listFiles() ?: return
            for (file in files) {
                if (collected.size >= 300) return
                if (file.name.startsWith(".")) continue
                if (file.isDirectory) {
                    walk(file, depth + 1)
                } else {
                    val cat = classifyExtension(false, file.extension.lowercase())
                    if (cat in mediaCategories && seenPaths.add(file.absolutePath)) {
                        collected.add(
                            com.example.model.GalleryMediaItem(
                                path = file.absolutePath,
                                name = file.name,
                                category = cat,
                                sizeBytes = file.length(),
                                lastModified = file.lastModified()
                            )
                        )
                    }
                }
            }
        }

        roots.forEach { walk(it, 0) }
        collected.sortedByDescending { it.lastModified }
    }

    suspend fun compressToZip(sourcePath: String): Result<File> = withContext(Dispatchers.IO) {
        val src = File(sourcePath)
        val outZip = File(src.parentFile ?: getWorkspaceFallbackRoot(), "${src.nameWithoutExtension.ifBlank { src.name }}.zip")
        ArchiveAndVaultOperations.compressToZip(src, outZip)
    }

    suspend fun compressMultipleToZip(sourcePaths: List<String>, targetDirPath: String? = null): Result<File> = withContext(Dispatchers.IO) {
        val sources = sourcePaths.distinct().map { File(it) }.filter { it.exists() }
        if (sources.isEmpty()) return@withContext Result.failure(IllegalArgumentException("No files selected"))
        val parent = targetDirPath?.let { File(it) }?.takeIf { it.isDirectory }
            ?: sources.first().parentFile
            ?: getWorkspaceFallbackRoot()
        val archiveName = if (sources.size == 1) {
            "${sources.first().nameWithoutExtension.ifBlank { sources.first().name }}.zip"
        } else {
            "Archive_${sources.size}_items.zip"
        }
        ArchiveAndVaultOperations.compressMultipleToZip(sources, File(parent, archiveName))
    }

    suspend fun copyFilesBatch(sourcePaths: List<String>, destDirPath: String): Int {
        var okCount = 0
        sourcePaths.distinct().forEach { path ->
            if (copyFile(path, destDirPath)) okCount++
        }
        return okCount
    }

    suspend fun moveFilesBatch(sourcePaths: List<String>, destDirPath: String): Int {
        var okCount = 0
        sourcePaths.distinct().forEach { path ->
            if (moveFile(path, destDirPath)) okCount++
        }
        return okCount
    }

    suspend fun moveBatchToRecycleBin(sourcePaths: List<String>): Int {
        var okCount = 0
        sourcePaths.distinct().forEach { path ->
            if (moveToRecycleBin(path)) okCount++
        }
        return okCount
    }

    suspend fun extractZipArchive(zipPath: String): Result<File> = withContext(Dispatchers.IO) {
        val zipFile = File(zipPath)
        val destDir = zipFile.parentFile ?: getWorkspaceFallbackRoot()
        ArchiveAndVaultOperations.extractZipArchive(zipFile, destDir)
    }

    suspend fun lockFileToVault(sourcePath: String, pin: String): Result<VaultEntry> = withContext(Dispatchers.IO) {
        ArchiveAndVaultOperations.lockFileToVault(File(sourcePath), getVaultDir(), pin)
    }

    suspend fun unlockFileFromVault(entry: VaultEntry, pin: String): Result<File> = withContext(Dispatchers.IO) {
        val fallback = File(getWorkspaceFallbackRoot(), "Documents")
        ArchiveAndVaultOperations.unlockFileFromVault(entry, getVaultDir(), pin, fallback)
    }

    suspend fun listVaultEntries(): List<VaultEntry> = withContext(Dispatchers.IO) {
        ArchiveAndVaultOperations.listVaultEntries(getVaultDir())
    }

    suspend fun deleteVaultEntry(entry: VaultEntry): Boolean = withContext(Dispatchers.IO) {
        ArchiveAndVaultOperations.deleteVaultEntry(entry, getVaultDir())
    }

    suspend fun searchWorkspaceFiles(query: String, limit: Int = 18): List<FileItemNode> = withContext(Dispatchers.IO) {
        val clean = query.trim().lowercase()
        if (clean.length < 2) return@withContext emptyList()
        val roots = buildList {
            add(getWorkspaceFallbackRoot())
            val ext = Environment.getExternalStorageDirectory()
            if (ext != null && ext.exists() && ext.canRead()) {
                add(File(ext, Environment.DIRECTORY_DOWNLOADS))
                add(File(ext, Environment.DIRECTORY_DOCUMENTS))
                add(File(ext, Environment.DIRECTORY_PICTURES))
            }
        }
        val results = mutableListOf<FileItemNode>()
        val seen = HashSet<String>()

        fun scan(dir: File, depth: Int) {
            if (results.size >= limit || depth > 3 || !dir.exists() || !dir.isDirectory) return
            val children = dir.listFiles() ?: return
            for (f in children) {
                if (results.size >= limit) return
                if (f.name.startsWith(".")) continue
                if (f.name.lowercase().contains(clean) && seen.add(f.absolutePath)) {
                    val ext = if (f.isDirectory) "" else f.extension.lowercase()
                    results.add(
                        FileItemNode(
                            name = f.name,
                            path = f.absolutePath,
                            isDirectory = f.isDirectory,
                            sizeBytes = if (f.isDirectory) 0L else f.length(),
                            lastModified = f.lastModified(),
                            extension = ext,
                            category = classifyExtension(f.isDirectory, ext),
                            childCount = if (f.isDirectory) (f.list()?.size ?: 0) else 0
                        )
                    )
                }
                if (f.isDirectory) scan(f, depth + 1)
            }
        }
        roots.forEach { scan(it, 0) }
        results
    }
}
