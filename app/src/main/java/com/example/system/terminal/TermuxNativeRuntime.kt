package com.example.system.terminal

import android.content.Context
import android.os.Build
import android.system.Os
import com.example.data.db.TermuxDatabaseStore
import com.example.model.TermuxExecutionKind
import com.example.model.TermuxPackageInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.tukaani.xz.XZInputStream
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.util.zip.GZIPInputStream
import java.util.zip.ZipInputStream

class TermuxNativeRuntime(
    private val context: Context,
    private val httpClient: OkHttpClient,
    private val dbStore: TermuxDatabaseStore,
    private val apiBridge: TermuxApiBridge
) {
    val rootDir = File(context.filesDir, "termux_root")
    val usrDir = File(rootDir, "usr")
    val homeDir = File(context.filesDir, "home")
    val binDir = File(usrDir, "bin")
    val libDir = File(usrDir, "lib")
    val tmpDir = File(usrDir, "tmp")
    val dpkgStatusFile = File(usrDir, "var/lib/dpkg/status")
    val prootBin = File(binDir, "proot")
    val bootstrapDoneMarker = File(usrDir, "etc/.deskdroid_native_ok")

    fun termuxArch(): String {
        val abi = Build.SUPPORTED_ABIS.firstOrNull().orEmpty()
        return when {
            abi.contains("arm64") || abi.contains("aarch64") -> "aarch64"
            abi.contains("armeabi") -> "arm"
            abi.contains("x86_64") -> "x86_64"
            abi.contains("x86") -> "i686"
            else -> "aarch64"
        }
    }

    fun isNativeRootfsReady(): Boolean =
        bootstrapDoneMarker.exists() && File(binDir, "bash").exists() && prootBin.exists()

    fun verifyPRootExecWorks(): Boolean {
        if (!isNativeRootfsReady()) return false
        return runCatching {
            val out = runPRootCommandSync(
                command = "echo __DESKDROID_PROOT_OK__",
                cwd = homeDir,
                envVars = emptyMap(),
                aliases = emptyMap()
            )
            out.first == 0 && out.second.any { it.contains("__DESKDROID_PROOT_OK__") }
        }.getOrDefault(false)
    }

    suspend fun installNativeBootstrap(
        onProgress: (Float, String) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val arch = termuxArch()
            val bootstrapUrl = "https://github.com/termux/termux-packages/releases/latest/download/bootstrap-$arch.zip"
            onProgress(0.05f, "Downloading official Termux bootstrap-$arch.zip...")

            rootDir.mkdirs()
            usrDir.mkdirs()
            homeDir.mkdirs()
            tmpDir.mkdirs()

            val zipFile = File(tmpDir, "bootstrap-$arch.zip")
            val req = Request.Builder().url(bootstrapUrl)
                .header("User-Agent", "DeskDroid-Termux/1.0")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    error("HTTP ${resp.code} downloading $bootstrapUrl")
                }
                val body = resp.body ?: error("Empty bootstrap response")
                val total = body.contentLength().coerceAtLeast(1L)
                body.byteStream().use { input ->
                    FileOutputStream(zipFile).use { output ->
                        val buf = ByteArray(16384)
                        var copied = 0L
                        while (true) {
                            val r = input.read(buf)
                            if (r <= 0) break
                            output.write(buf, 0, r)
                            copied += r
                            val frac = (copied.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                            onProgress(0.05f + frac * 0.45f, "Downloading bootstrap-$arch.zip (${copied / 1024} KB)...")
                        }
                    }
                }
            }

            onProgress(0.55f, "Extracting Termux rootfs into private prefix...")
            ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zis ->
                val buf = ByteArray(16384)
                var entry = zis.nextEntry
                while (entry != null) {
                    val cleanName = entry.name.trimStart('/')
                    if (cleanName.isNotEmpty() && !cleanName.contains("..")) {
                        val dest = File(usrDir, cleanName)
                        if (entry.isDirectory) {
                            dest.mkdirs()
                        } else {
                            dest.parentFile?.mkdirs()
                            FileOutputStream(dest).use { fos ->
                                while (true) {
                                    val r = zis.read(buf)
                                    if (r <= 0) break
                                    fos.write(buf, 0, r)
                                }
                            }
                            if (cleanName.startsWith("bin/") || cleanName.startsWith("libexec/") || cleanName.endsWith(".so") || cleanName.contains(".so.")) {
                                dest.setExecutable(true, false)
                            }
                        }
                    }
                    entry = zis.nextEntry
                }
            }

            onProgress(0.72f, "Applying POSIX symlinks from SYMLINKS.txt...")
            val symlinksFile = File(usrDir, "SYMLINKS.txt")
            if (symlinksFile.exists()) {
                symlinksFile.readLines().forEach { line ->
                    val sep = line.indexOf('←')
                    if (sep > 0) {
                        val target = line.substring(0, sep)
                        val linkRel = line.substring(sep + 1).removePrefix("./")
                        val linkFile = File(usrDir, linkRel)
                        linkFile.parentFile?.mkdirs()
                        if (linkFile.exists()) linkFile.delete()
                        runCatching { Os.symlink(target, linkFile.absolutePath) }
                    }
                }
            }

            onProgress(0.82f, "Installing PRoot & libtalloc for /data/data/com.termux binding...")
            installProotAndTalloc(arch)

            onProgress(0.92f, "Writing DeskDroid Termux-API bridge wrappers...")
            apiBridge.writePRootBridgeScripts(binDir)
            bootstrapDoneMarker.writeText("arch=$arch\ntime=${System.currentTimeMillis()}\n")
            zipFile.delete()

            val verified = verifyPRootExecWorks()
            syncDpkgStatusIntoRoom()
            onProgress(1f, if (verified) "Native PRoot Termux ready ($arch)" else "Extracted, but kernel blocked execve(); using Built-in Engine")
            if (verified) "Native PRoot Termux active ($arch)" else "Bootstrap extracted, but this ROM blocks app-data execve(); Built-in Engine remains active."
        }
    }

    private fun installProotAndTalloc(arch: String) {
        if (prootBin.exists() && File(libDir, "libtalloc.so.2").exists()) return
        val catalog = dbStore.getAllPackagesBlocking().associateBy { it.name }
        listOf("libtalloc", "proot").forEach { pkgName ->
            val pkg = catalog[pkgName] ?: return@forEach
            if (pkg.filenameUrl.isBlank()) return@forEach
            val baseUrl = "https://packages.termux.org/apt/termux-main/"
            val debUrl = baseUrl + pkg.filenameUrl.trimStart('/')
            val req = Request.Builder().url(debUrl).header("User-Agent", "DeskDroid-Termux/1.0").build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use
                val bytes = resp.body?.bytes() ?: return@use
                extractDebIntoUsr(bytes, usrDir)
            }
        }
        // Fallback: if repo wasn't synced yet, try fetching Packages.gz for proot & libtalloc directly
        if (!prootBin.exists()) {
            runCatching {
                val pkgIndexUrl = "https://packages.termux.org/apt/termux-main/dists/stable/main/binary-$arch/Packages.gz"
                val req = Request.Builder().url(pkgIndexUrl).build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use
                    val raw = GZIPInputStream(resp.body!!.byteStream()).bufferedReader().readText()
                    val needed = Regex("Package:\\s*(libtalloc|proot)[\\s\\S]*?Filename:\\s*(\\S+)")
                        .findAll(raw)
                        .map { it.groupValues[2] }
                        .toList()
                    needed.forEach { rel ->
                        val debReq = Request.Builder().url("https://packages.termux.org/apt/termux-main/${rel.trimStart('/')}").build()
                        httpClient.newCall(debReq).execute().use { debResp ->
                            if (debResp.isSuccessful) {
                                debResp.body?.bytes()?.let { extractDebIntoUsr(it, usrDir) }
                            }
                        }
                    }
                }
            }
        }
        prootBin.setExecutable(true, false)
    }

    fun runPRootCommandSync(
        command: String,
        cwd: File,
        envVars: Map<String, String>,
        aliases: Map<String, String>,
        stdinText: String? = null,
        onStreamLine: ((String) -> Unit)? = null,
        onProcessStarted: ((Process) -> Unit)? = null
    ): Pair<Int, List<String>> {
        val aliasPrelude = aliases.entries.joinToString("\n") { (k, v) ->
            "alias $k='${v.replace("'", "'\"'\"'")}'"
        }
        val fullScript = buildString {
            append("export HOME=/data/data/com.termux/files/home\n")
            append("export PREFIX=/data/data/com.termux/files/usr\n")
            append("export PATH=/data/data/com.termux/files/usr/bin:/system/bin:/system/xbin\n")
            append("export TMPDIR=/data/data/com.termux/files/usr/tmp\n")
            if (apiBridge.bridgeUrl.isNotBlank()) {
                append("export DESKDROID_API_URL='${apiBridge.bridgeUrl}'\n")
                append("export DESKDROID_API_TOKEN='${apiBridge.apiToken}'\n")
            }
            if (aliasPrelude.isNotBlank()) append("$aliasPrelude\n")
            append(command)
        }

        val guestCwd = mapHostCwdToGuest(cwd)
        val cmdArgs = mutableListOf(
            prootBin.absolutePath,
            "--link2symlink",
            "-0",
            "-b", "${rootDir.absolutePath}:/data/data/com.termux/files",
            "-b", "${homeDir.apply { mkdirs() }.absolutePath}:/data/data/com.termux/files/home",
            "-b", "/dev",
            "-b", "/proc",
            "-b", "/sys",
            "-w", guestCwd,
            "/data/data/com.termux/files/usr/bin/bash",
            "-c",
            fullScript
        )

        val pb = ProcessBuilder(cmdArgs)
        pb.directory(if (cwd.exists()) cwd else homeDir)
        pb.redirectErrorStream(true)
        val env = pb.environment()
        env.remove("LD_PRELOAD")
        env["LD_LIBRARY_PATH"] = libDir.absolutePath
        env["PROOT_TMP_DIR"] = tmpDir.apply { mkdirs() }.absolutePath
        envVars.forEach { (k, v) ->
            if (k !in setOf("LD_PRELOAD", "LD_LIBRARY_PATH", "PREFIX", "HOME")) {
                env[k] = v
            }
        }

        val proc = pb.start()
        onProcessStarted?.invoke(proc)
        if (stdinText != null) {
            proc.outputStream.bufferedWriter().use { w ->
                w.write(stdinText)
                w.flush()
            }
        } else {
            runCatching { proc.outputStream.close() }
        }
        val lines = mutableListOf<String>()
        BufferedReader(InputStreamReader(proc.inputStream)).use { reader ->
            while (true) {
                val line = reader.readLine() ?: break
                lines.add(line)
                onStreamLine?.invoke(line)
            }
        }
        val code = proc.waitFor()
        if (command.contains("apt ") || command.contains("pkg ") || command.contains("dpkg ")) {
            runCatching { syncDpkgStatusIntoRoomBlocking() }
        }
        return code to lines
    }

    suspend fun syncDpkgStatusIntoRoom() = withContext(Dispatchers.IO) {
        syncDpkgStatusIntoRoomBlocking()
    }

    private fun syncDpkgStatusIntoRoomBlocking() {
        if (!dpkgStatusFile.exists()) return
        val existing = dbStore.getAllPackagesBlocking().associateBy { it.name }.toMutableMap()
        val text = runCatching { dpkgStatusFile.readText() }.getOrNull() ?: return
        val stanzas = text.split(Regex("\\r?\\n\\r?\\n"))
        val updatedList = mutableListOf<TermuxPackageInfo>()
        stanzas.forEach { stanza ->
            if (stanza.isBlank()) return@forEach
            val fields = parseDebianStanza(stanza)
            val name = fields["Package"] ?: return@forEach
            val status = fields["Status"].orEmpty()
            if (!status.contains("installed")) return@forEach
            val version = fields["Version"] ?: "1.0"
            val old = existing[name]
            val pkg = (old ?: TermuxPackageInfo(
                name = name,
                version = version,
                section = fields["Section"] ?: "utils",
                description = fields["Description"]?.lines()?.firstOrNull().orEmpty(),
                sizeKb = fields["Installed-Size"]?.toIntOrNull() ?: 128,
                executionKind = TermuxExecutionKind.NATIVE_PROOT
            )).copy(
                isInstalled = true,
                installedVersion = version,
                executionKind = if (old?.executionKind == TermuxExecutionKind.BUILTIN_ENGINE) TermuxExecutionKind.HYBRID else TermuxExecutionKind.NATIVE_PROOT
            )
            updatedList.add(pkg)
        }
        if (updatedList.isNotEmpty()) {
            kotlinx.coroutines.runBlocking { dbStore.upsertPackages(updatedList) }
        }
    }

    private fun mapHostCwdToGuest(cwd: File): String {
        val abs = runCatching { cwd.canonicalPath }.getOrElse { cwd.absolutePath }
        val homeAbs = runCatching { homeDir.canonicalPath }.getOrElse { homeDir.absolutePath }
        val rootAbs = runCatching { rootDir.canonicalPath }.getOrElse { rootDir.absolutePath }
        return when {
            abs == homeAbs -> "/data/data/com.termux/files/home"
            abs.startsWith("$homeAbs/") -> "/data/data/com.termux/files/home" + abs.removePrefix(homeAbs)
            abs == rootAbs || abs.startsWith("$rootAbs/") -> "/data/data/com.termux/files" + abs.removePrefix(rootAbs)
            else -> abs
        }
    }

    companion object {
        fun parseDebianStanza(stanza: String): Map<String, String> {
            val map = linkedMapOf<String, String>()
            var lastKey: String? = null
            stanza.lines().forEach { line ->
                if (line.startsWith(" ") || line.startsWith("\t")) {
                    val k = lastKey ?: return@forEach
                    val prev = map[k].orEmpty()
                    map[k] = if (prev.isEmpty()) line.trim() else "$prev\n${line.trim()}"
                } else {
                    val idx = line.indexOf(':')
                    if (idx > 0) {
                        val k = line.substring(0, idx).trim()
                        val v = line.substring(idx + 1).trim()
                        map[k] = v
                        lastKey = k
                    }
                }
            }
            return map
        }

        fun extractDebIntoUsr(bytes: ByteArray, usrDest: File): Pair<List<String>, Boolean> {
            if (bytes.size < 8 || String(bytes, 0, 8) != "!<arch>\n") {
                return emptyList<String>() to false
            }
            val extracted = mutableListOf<String>()
            var hasElf = false
            var pos = 8
            while (pos + 60 <= bytes.size) {
                val memberName = String(bytes, pos, 16).trim().trimEnd('/')
                val sizeStr = String(bytes, pos + 48, 10).trim()
                val memberSize = sizeStr.toIntOrNull() ?: break
                val dataStart = pos + 60
                val dataEnd = (dataStart + memberSize).coerceAtMost(bytes.size)
                val memberBytes = bytes.copyOfRange(dataStart, dataEnd)

                if (memberName.startsWith("data.tar")) {
                    val tarStream: InputStream? = when {
                        memberName.endsWith(".gz") -> GZIPInputStream(ByteArrayInputStream(memberBytes))
                        memberName.endsWith(".xz") -> XZInputStream(ByteArrayInputStream(memberBytes))
                        memberName.endsWith(".tar") -> ByteArrayInputStream(memberBytes)
                        else -> null
                    }
                    if (tarStream != null) {
                        tarStream.use { stream ->
                            readTarStream(stream) { entryName, linkTarget, isSymlink, content ->
                                if (content.size >= 4 &&
                                    content[0] == 0x7F.toByte() &&
                                    content[1] == 'E'.code.toByte() &&
                                    content[2] == 'L'.code.toByte() &&
                                    content[3] == 'F'.code.toByte()
                                ) {
                                    hasElf = true
                                }
                                val rel = entryName
                                    .removePrefix("./")
                                    .removePrefix("data/data/com.termux/files/usr/")
                                    .trimStart('/')
                                if (rel.isNotEmpty() && !entryName.endsWith("/")) {
                                    val dest = File(usrDest, rel)
                                    dest.parentFile?.mkdirs()
                                    if (isSymlink && linkTarget.isNotBlank()) {
                                        if (dest.exists()) dest.delete()
                                        runCatching { Os.symlink(linkTarget, dest.absolutePath) }
                                    } else {
                                        dest.writeBytes(content)
                                        if (rel.startsWith("bin/") || rel.startsWith("libexec/") || rel.endsWith(".so") || rel.contains(".so.")) {
                                            dest.setExecutable(true, false)
                                        }
                                    }
                                    extracted.add(dest.absolutePath)
                                }
                            }
                        }
                    } else {
                        extracted.add("unsupported-compression:$memberName")
                    }
                }
                pos = dataStart + memberSize + (memberSize % 2)
            }
            return extracted to hasElf
        }

        private fun readTarStream(
            input: InputStream,
            onEntry: (name: String, linkTarget: String, isSymlink: Boolean, content: ByteArray) -> Unit
        ) {
            val header = ByteArray(512)
            var longNameOverride: String? = null
            var longLinkOverride: String? = null
            while (true) {
                val read = readFully(input, header)
                if (read < 512 || header.all { it == 0.toByte() }) break
                val rawName = String(header, 0, 100).trimEnd('\u0000', ' ')
                val prefix = String(header, 345, 155).trimEnd('\u0000', ' ')
                val typeFlag = header[156].toInt().toChar()
                val sizeOctal = String(header, 124, 12).trimEnd('\u0000', ' ')
                val size = sizeOctal.toLongOrNull(8)?.toInt() ?: 0
                val linkName = String(header, 157, 100).trimEnd('\u0000', ' ')
                val content = if (size > 0) {
                    ByteArray(size).also { readFully(input, it) }
                } else {
                    ByteArray(0)
                }
                val pad = (512 - (size % 512)) % 512
                if (pad > 0) readFully(input, ByteArray(pad))

                when (typeFlag) {
                    'L' -> {
                        longNameOverride = content.decodeToString().trimEnd('\u0000')
                    }
                    'K' -> {
                        longLinkOverride = content.decodeToString().trimEnd('\u0000')
                    }
                    else -> {
                        val effectiveName = longNameOverride ?: if (prefix.isNotEmpty()) "$prefix/$rawName" else rawName
                        val effectiveLink = longLinkOverride ?: linkName
                        longNameOverride = null
                        longLinkOverride = null
                        if (effectiveName.isNotBlank()) {
                            onEntry(effectiveName, effectiveLink, typeFlag == '2', content)
                        }
                    }
                }
            }
        }

        private fun readFully(input: InputStream, target: ByteArray): Int {
            var total = 0
            while (total < target.size) {
                val n = input.read(target, total, target.size - total)
                if (n <= 0) break
                total += n
            }
            return total
        }
    }
}
