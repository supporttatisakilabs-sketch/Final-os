package com.example.system.terminal

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Base64
import com.example.model.SystemTelemetry
import com.example.system.ArchiveAndVaultOperations
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class ToolOutput(
    val lines: List<String>,
    val exitCode: Int = 0
)

class UserspaceCliTools(
    private val context: Context,
    private val pkgManager: TermuxPackageManager
) {

    fun isHandledTool(verb: String): Boolean = verb in setOf(
        "curl", "wget", "jq", "sqlite3", "zip", "unzip", "tar", "gzip", "gunzip",
        "sha256sum", "md5sum", "sha1sum", "base64", "neofetch", "screenfetch",
        "tree", "bc", "expr", "python", "python3", "pip", "node", "js",
        "cowsay", "figlet", "htop", "termux-info", "termux-setup-storage",
        "termux-clipboard-get", "termux-clipboard-set", "termux-battery-status",
        "termux-vibrate"
    )

    suspend fun execute(
        verb: String,
        args: List<String>,
        stdinText: String?,
        cwd: File,
        telemetry: SystemTelemetry,
        resolvePath: (String) -> File
    ): ToolOutput = withContext(Dispatchers.IO) {
        when (verb) {
            "curl" -> runCurl(args, resolvePath)
            "wget" -> runWget(args, cwd, resolvePath)
            "jq" -> runJq(args, stdinText, resolvePath)
            "sqlite3" -> runSqlite3(args, stdinText, resolvePath)
            "zip" -> runZip(args, resolvePath)
            "unzip" -> runUnzip(args, cwd, resolvePath)
            "tar" -> runTar(args, cwd, resolvePath)
            "gzip", "gunzip" -> runGzip(verb == "gunzip", args, resolvePath)
            "sha256sum" -> runDigest("SHA-256", args, stdinText, resolvePath)
            "md5sum" -> runDigest("MD5", args, stdinText, resolvePath)
            "sha1sum" -> runDigest("SHA-1", args, stdinText, resolvePath)
            "base64" -> runBase64(args, stdinText, resolvePath)
            "neofetch", "screenfetch" -> runNeofetch(telemetry)
            "tree" -> runTree(args, cwd, resolvePath)
            "bc", "expr" -> runMath(args, stdinText)
            "python", "python3" -> runPythonMini(args, resolvePath)
            "pip" -> ToolOutput(
                listOf(
                    AnsiParser.cyan("DeskDroid Userspace Python-Mini Runtime"),
                    "Built-in modules available: sys, math, json, os, time.",
                    "Use 'pkg install <package>' for Termux tools."
                )
            )
            "node", "js" -> runJsMini(args)
            "cowsay" -> runCowsay(args, stdinText)
            "figlet" -> runFiglet(args.joinToString(" ").ifBlank { "Termux" })
            "htop" -> runHtop(telemetry)
            "termux-setup-storage" -> {
                val logs = pkgManager.setupStorageLinks()
                ToolOutput(
                    if (logs.isEmpty()) listOf(AnsiParser.green("Storage already linked at ~/storage -> /sdcard."))
                    else logs.map { AnsiParser.green(it) }
                )
            }
            "termux-info" -> ToolOutput(
                listOf(
                    AnsiParser.bold("Termux @ DeskDroid OS Environment Info:"),
                    "Termux-Compatibility:  0.118.0-deskdroid",
                    "Packages installed:    ${pkgManager.loadCatalog().count { it.isInstalled }}",
                    "PREFIX:                ${pkgManager.prefixDir.absolutePath}",
                    "HOME:                  ${pkgManager.homeDir.absolutePath}",
                    "Android version:       ${telemetry.androidVersion} (SDK ${Build.VERSION.SDK_INT})",
                    "Device manufacturer:   ${Build.MANUFACTURER}",
                    "Device model:          ${telemetry.deviceModel}",
                    "CPU ABI:               ${Build.SUPPORTED_ABIS.joinToString(", ")}"
                )
            )
            "termux-clipboard-get" -> {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                val text = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                ToolOutput(if (text.isEmpty()) emptyList() else text.split('\n'))
            }
            "termux-clipboard-set" -> {
                val content = args.joinToString(" ").ifEmpty { stdinText.orEmpty() }
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("Termux", content))
                ToolOutput(listOf(AnsiParser.green("Copied ${content.length} chars to Android clipboard.")))
            }
            "termux-battery-status" -> {
                val json = JSONObject().apply {
                    put("percentage", telemetry.batteryPercent)
                    put("status", if (telemetry.isCharging) "CHARGING" else "DISCHARGING")
                    put("plugged", if (telemetry.isCharging) "PLUGGED_USB" else "UNPLUGGED")
                }
                ToolOutput(json.toString(2).split('\n'))
            }
            "termux-vibrate" -> {
                val ms = args.getOrNull(0)?.toLongOrNull()?.coerceIn(20L, 1500L) ?: 180L
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                        vm.defaultVibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
                    } else {
                        @Suppress("DEPRECATION")
                        val vib = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            vib.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
                        } else {
                            @Suppress("DEPRECATION")
                            vib.vibrate(ms)
                        }
                    }
                }
                ToolOutput(emptyList())
            }
            else -> ToolOutput(listOf(AnsiParser.red("$verb: not implemented")), 1)
        }
    }

    private fun runCurl(args: List<String>, resolvePath: (String) -> File): ToolOutput {
        if (args.isEmpty()) {
            return ToolOutput(listOf("Usage: curl [-I] [-s] [-L] [-X METHOD] [-H 'Key: Val'] [-d DATA] [-o FILE] <url>"), 1)
        }
        var method = "GET"
        var bodyData: String? = null
        var headOnly = false
        var silent = false
        var outFile: File? = null
        val headers = mutableListOf<Pair<String, String>>()
        var targetUrl: String? = null

        var i = 0
        while (i < args.size) {
            when (val a = args[i]) {
                "-I", "--head" -> { headOnly = true; method = "HEAD" }
                "-s", "--silent", "-L", "--location" -> { if (a.startsWith("-s")) silent = true }
                "-X", "--request" -> { method = args.getOrNull(++i)?.uppercase() ?: "GET" }
                "-d", "--data" -> { bodyData = args.getOrNull(++i).orEmpty(); if (method == "GET") method = "POST" }
                "-H", "--header" -> {
                    val rawH = args.getOrNull(++i).orEmpty()
                    val k = rawH.substringBefore(':').trim()
                    val v = rawH.substringAfter(':', "").trim()
                    if (k.isNotEmpty()) headers.add(k to v)
                }
                "-o", "--output" -> {
                    val path = args.getOrNull(++i).orEmpty()
                    if (path.isNotBlank()) outFile = resolvePath(path)
                }
                else -> if (!a.startsWith("-")) targetUrl = a
            }
            i++
        }
        val url = targetUrl ?: return ToolOutput(listOf(AnsiParser.red("curl: no URL specified")), 1)
        val normalizedUrl = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"

        return runCatching {
            val builder = Request.Builder().url(normalizedUrl)
                .header("User-Agent", "curl/8.7.1 (DeskDroid-Termux)")
            headers.forEach { (k, v) -> builder.addHeader(k, v) }
            val reqBody = bodyData?.toRequestBody("application/json; charset=utf-8".toMediaTypeOrNull())
            builder.method(method, if (method in listOf("POST", "PUT", "PATCH")) (reqBody ?: "".toRequestBody(null)) else null)

            pkgManager.getOkHttpClient().newCall(builder.build()).execute().use { resp ->
                val rawBytes = resp.body?.bytes() ?: ByteArray(0)
                if (outFile != null) {
                    outFile!!.parentFile?.mkdirs()
                    outFile!!.writeBytes(rawBytes)
                    val summary = if (silent) emptyList() else listOf(
                        AnsiParser.green("Saved ${rawBytes.size} bytes to ${outFile!!.name} (HTTP ${resp.code})")
                    )
                    return@runCatching ToolOutput(summary)
                }
                val out = mutableListOf<String>()
                if (headOnly) {
                    out.add(AnsiParser.cyan("HTTP/${resp.protocol} ${resp.code} ${resp.message}"))
                    resp.headers.names().forEach { name ->
                        out.add("${AnsiParser.bold(name)}: ${resp.header(name)}")
                    }
                } else {
                    val text = rawBytes.decodeToString()
                    out.addAll(text.split('\n').take(250))
                }
                ToolOutput(out)
            }
        }.getOrElse { err ->
            ToolOutput(listOf(AnsiParser.red("curl: (6) Could not fetch '$normalizedUrl': ${err.message}")), 6)
        }
    }

    private fun runWget(args: List<String>, cwd: File, resolvePath: (String) -> File): ToolOutput {
        val url = args.lastOrNull { !it.startsWith("-") }
            ?: return ToolOutput(listOf("Usage: wget [-O filename] <url>"), 1)
        val outIdx = args.indexOf("-O")
        val targetFile = if (outIdx >= 0 && outIdx + 1 < args.size) {
            resolvePath(args[outIdx + 1])
        } else {
            val name = url.substringAfterLast('/').substringBefore('?').ifBlank { "index.html" }
            File(cwd, name)
        }
        val normalizedUrl = if (url.startsWith("http")) url else "https://$url"
        return runCatching {
            val req = Request.Builder().url(normalizedUrl).build()
            pkgManager.getOkHttpClient().newCall(req).execute().use { resp ->
                val data = resp.body?.bytes() ?: ByteArray(0)
                targetFile.parentFile?.mkdirs()
                targetFile.writeBytes(data)
                ToolOutput(
                    listOf(
                        "--  $normalizedUrl",
                        "HTTP request sent, awaiting response... ${resp.code} ${resp.message}",
                        "Length: ${data.size} bytes",
                        "Saving to: '${targetFile.name}'",
                        AnsiParser.green("'${targetFile.name}' saved [${data.size}/${data.size}]")
                    )
                )
            }
        }.getOrElse { err ->
            ToolOutput(listOf(AnsiParser.red("wget: failed: ${err.message}")), 1)
        }
    }

    private fun runJq(args: List<String>, stdinText: String?, resolvePath: (String) -> File): ToolOutput {
        val rawMode = args.contains("-r") || args.contains("--raw-output")
        val positional = args.filterNot { it.startsWith("-") }
        val filter = positional.getOrNull(0) ?: "."
        val inputStr = if (positional.size >= 2) {
            val f = resolvePath(positional[1])
            if (!f.exists()) return ToolOutput(listOf(AnsiParser.red("jq: error: Could not open file ${f.name}")), 2)
            f.readText()
        } else {
            stdinText ?: return ToolOutput(listOf("Usage: jq [-r] '<filter>' [file.json]"), 1)
        }
        return runCatching {
            var current: Any? = JSONTokener(inputStr.trim()).nextValue()
            val tokens = filter.trim().removePrefix(".").split('.').filter { it.isNotBlank() }
            for (tok in tokens) {
                if (tok == "keys") {
                    current = when (current) {
                        is JSONObject -> JSONArray(current.keys().asSequence().toList().sorted())
                        is JSONArray -> JSONArray((0 until current.length()).toList())
                        else -> null
                    }
                    continue
                }
                if (tok == "length") {
                    current = when (current) {
                        is JSONObject -> current.length()
                        is JSONArray -> current.length()
                        is String -> current.length
                        else -> 0
                    }
                    continue
                }
                val arrIdxMatch = Regex("(.*)\\[(\\d+)]$").matchEntire(tok)
                if (arrIdxMatch != null) {
                    val field = arrIdxMatch.groupValues[1]
                    val idx = arrIdxMatch.groupValues[2].toInt()
                    if (field.isNotEmpty() && current is JSONObject) current = current.opt(field)
                    current = (current as? JSONArray)?.opt(idx)
                } else if (tok == "[]" && current is JSONArray) {
                    val items = (0 until current.length()).map { current.opt(it) }
                    return@runCatching ToolOutput(items.flatMap { formatJsonColored(it, rawMode) })
                } else {
                    current = (current as? JSONObject)?.opt(tok)
                }
            }
            ToolOutput(formatJsonColored(current, rawMode))
        }.getOrElse { err ->
            ToolOutput(listOf(AnsiParser.red("jq: parse error: ${err.message}")), 5)
        }
    }

    private fun formatJsonColored(value: Any?, rawString: Boolean): List<String> = when (value) {
        null, JSONObject.NULL -> listOf(AnsiParser.dim("null"))
        is JSONObject -> value.toString(2).split('\n').map { colorizeJsonLine(it) }
        is JSONArray -> value.toString(2).split('\n').map { colorizeJsonLine(it) }
        is String -> listOf(if (rawString) value else AnsiParser.green("\"$value\""))
        is Number, is Boolean -> listOf(AnsiParser.yellow(value.toString()))
        else -> listOf(value.toString())
    }

    private fun colorizeJsonLine(line: String): String {
        val keyMatch = Regex("^(\\s*)\"([^\"]+)\":(.*)$").matchEntire(line) ?: return line
        val indent = keyMatch.groupValues[1]
        val key = keyMatch.groupValues[2]
        val rest = keyMatch.groupValues[3]
        return "$indent${AnsiParser.cyan("\"$key\"")}:$rest"
    }

    private fun runSqlite3(args: List<String>, stdinText: String?, resolvePath: (String) -> File): ToolOutput {
        if (args.isEmpty()) {
            return ToolOutput(listOf("Usage: sqlite3 <db_file> \"<SQL query | .tables | .schema>\""), 1)
        }
        val dbFile = resolvePath(args[0])
        dbFile.parentFile?.mkdirs()
        val sql = args.drop(1).joinToString(" ").ifBlank { stdinText.orEmpty().trim() }
        if (sql.isBlank()) {
            return ToolOutput(listOf("SQLite database ready at ${dbFile.name}. Pass SQL query as 2nd argument."))
        }
        return runCatching {
            val db = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
            db.use {
                val normalized = sql.trim()
                val effectiveSql = when (normalized.lowercase()) {
                    ".tables" -> "SELECT name FROM sqlite_master WHERE type='table' ORDER BY name;"
                    ".schema" -> "SELECT sql FROM sqlite_master WHERE sql IS NOT NULL;"
                    else -> normalized
                }
                val statements = effectiveSql.split(';').map { it.trim() }.filter { it.isNotBlank() }
                val out = mutableListOf<String>()
                statements.forEach { stmt ->
                    val upper = stmt.uppercase()
                    if (upper.startsWith("SELECT") || upper.startsWith("PRAGMA") || upper.startsWith("WITH")) {
                        it.rawQuery(stmt, null).use { cursor ->
                            val cols = cursor.columnNames
                            out.add(AnsiParser.cyan(cols.joinToString(" | ")))
                            while (cursor.moveToNext()) {
                                val row = (0 until cols.size).joinToString(" | ") { idx -> cursor.getString(idx) ?: "NULL" }
                                out.add(row)
                            }
                        }
                    } else {
                        it.execSQL(stmt)
                        out.add(AnsiParser.green("OK: $stmt"))
                    }
                }
                ToolOutput(out)
            }
        }.getOrElse { err ->
            ToolOutput(listOf(AnsiParser.red("sqlite3 Error: ${err.message}")), 1)
        }
    }

    private fun runZip(args: List<String>, resolvePath: (String) -> File): ToolOutput {
        val clean = args.filterNot { it.startsWith("-") }
        if (clean.isEmpty()) return ToolOutput(listOf("Usage: zip [-r] <archive.zip> <source...>"), 1)
        return if (clean.size == 1) {
            val target = resolvePath(clean[0])
            if (!target.exists()) return ToolOutput(listOf(AnsiParser.red("zip: '${target.name}' not found")), 1)
            val outZip = File(target.parentFile, "${target.nameWithoutExtension}.zip")
            val res = ArchiveAndVaultOperations.compressToZip(target, outZip)
            if (res.isSuccess) ToolOutput(listOf(AnsiParser.green("  adding: ${target.name} -> ${outZip.name}")))
            else ToolOutput(listOf(AnsiParser.red("zip error: ${res.exceptionOrNull()?.message}")), 1)
        } else {
            val outZip = resolvePath(if (clean[0].endsWith(".zip")) clean[0] else "${clean[0]}.zip")
            val sources = clean.drop(1).map { resolvePath(it) }.filter { it.exists() }
            if (sources.isEmpty()) return ToolOutput(listOf(AnsiParser.red("zip error: Nothing to do!")), 1)
            val added = mutableListOf<String>()
            ZipOutputStream(BufferedOutputStream(FileOutputStream(outZip))).use { zos ->
                sources.forEach { src -> zipRecursive(src, src.name, zos, added) }
            }
            ToolOutput(added + AnsiParser.green("Created ${outZip.name} (${outZip.length()} bytes)."))
        }
    }

    private fun zipRecursive(file: File, entryName: String, zos: ZipOutputStream, log: MutableList<String>) {
        if (file.isDirectory) {
            file.listFiles()?.forEach { child -> zipRecursive(child, "$entryName/${child.name}", zos, log) }
        } else {
            zos.putNextEntry(ZipEntry(entryName))
            FileInputStream(file).use { it.copyTo(zos) }
            zos.closeEntry()
            log.add("  adding: $entryName")
        }
    }

    private fun runUnzip(args: List<String>, cwd: File, resolvePath: (String) -> File): ToolOutput {
        val listOnly = args.contains("-l")
        val targetName = args.firstOrNull { !it.startsWith("-") }
            ?: return ToolOutput(listOf("Usage: unzip [-l] <archive.zip>"), 1)
        val zipFile = resolvePath(targetName)
        if (!zipFile.exists()) return ToolOutput(listOf(AnsiParser.red("unzip: cannot find ${zipFile.name}")), 1)
        if (listOnly) {
            val out = mutableListOf("Archive:  ${zipFile.name}", "  Length      Name", "---------  ----")
            ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zis ->
                var e = zis.nextEntry
                while (e != null) {
                    out.add(String.format(Locale.US, "%9d  %s", e.size.coerceAtLeast(0), e.name))
                    e = zis.nextEntry
                }
            }
            return ToolOutput(out)
        }
        val res = ArchiveAndVaultOperations.extractZipArchive(zipFile, cwd)
        return if (res.isSuccess) ToolOutput(listOf(AnsiParser.green("Extracted ${zipFile.name} into ${res.getOrNull()?.name}.")))
        else ToolOutput(listOf(AnsiParser.red("unzip error: ${res.exceptionOrNull()?.message}")), 1)
    }

    private fun runTar(args: List<String>, cwd: File, resolvePath: (String) -> File): ToolOutput {
        val flags = args.firstOrNull().orEmpty()
        val archiveArg = args.getOrNull(1)
        if (archiveArg.isNullOrBlank()) return ToolOutput(listOf("Usage: tar [-tf|-xf|-czf] <archive.tar.gz> [files...]"), 1)
        val archiveFile = resolvePath(archiveArg)
        if (flags.contains('c')) {
            val sources = args.drop(2).map { resolvePath(it) }.filter { it.exists() }
            if (sources.isEmpty()) return ToolOutput(listOf(AnsiParser.red("tar: no input files")), 1)
            val gzipped = flags.contains('z') || archiveFile.name.endsWith(".gz")
            val rawOut = FileOutputStream(archiveFile)
            val stream = if (gzipped) GZIPOutputStream(rawOut) else BufferedOutputStream(rawOut)
            val log = mutableListOf<String>()
            stream.use { out ->
                sources.forEach { writeTarRecursive(it, it.name, out, log) }
                out.write(ByteArray(1024))
            }
            return ToolOutput(log + AnsiParser.green("Created ${archiveFile.name}"))
        }
        if (!archiveFile.exists()) return ToolOutput(listOf(AnsiParser.red("tar: ${archiveFile.name}: No such file")), 1)
        val input = if (archiveFile.name.endsWith(".gz") || archiveFile.name.endsWith(".tgz") || flags.contains('z')) {
            GZIPInputStream(FileInputStream(archiveFile))
        } else {
            FileInputStream(archiveFile)
        }
        val listed = mutableListOf<String>()
        input.use { stream ->
            val hdr = ByteArray(512)
            while (true) {
                if (readStreamFully(stream, hdr) < 512 || hdr.all { it == 0.toByte() }) break
                val name = String(hdr, 0, 100).trimEnd('\u0000', ' ')
                val size = String(hdr, 124, 12).trimEnd('\u0000', ' ').toLongOrNull(8)?.toInt() ?: 0
                val data = if (size > 0) ByteArray(size).also { readStreamFully(stream, it) } else ByteArray(0)
                val pad = (512 - (size % 512)) % 512
                if (pad > 0) readStreamFully(stream, ByteArray(pad))
                if (name.isNotBlank()) {
                    listed.add(name)
                    if (flags.contains('x') && !name.endsWith("/")) {
                        val dest = File(cwd, name)
                        dest.parentFile?.mkdirs()
                        dest.writeBytes(data)
                    }
                }
            }
        }
        return ToolOutput(listed)
    }

    private fun writeTarRecursive(file: File, name: String, out: java.io.OutputStream, log: MutableList<String>) {
        if (file.isDirectory) {
            file.listFiles()?.forEach { writeTarRecursive(it, "$name/${it.name}", out, log) }
            return
        }
        val bytes = file.readBytes()
        val hdr = ByteArray(512)
        val nameBytes = name.take(99).toByteArray()
        nameBytes.copyInto(hdr, 0)
        "0000644\u0000".toByteArray().copyInto(hdr, 100)
        "0001750\u0000".toByteArray().copyInto(hdr, 108)
        "0001750\u0000".toByteArray().copyInto(hdr, 116)
        String.format(Locale.US, "%011o\u0000", bytes.size).toByteArray().copyInto(hdr, 124)
        String.format(Locale.US, "%011o\u0000", System.currentTimeMillis() / 1000L).toByteArray().copyInto(hdr, 136)
        "        ".toByteArray().copyInto(hdr, 148)
        hdr[156] = '0'.code.toByte()
        val sum = hdr.sumOf { (it.toInt() and 0xFF) }
        String.format(Locale.US, "%06o\u0000 ", sum).toByteArray().copyInto(hdr, 148)
        out.write(hdr)
        out.write(bytes)
        val pad = (512 - (bytes.size % 512)) % 512
        if (pad > 0) out.write(ByteArray(pad))
        log.add(name)
    }

    private fun readStreamFully(input: java.io.InputStream, buf: ByteArray): Int {
        var off = 0
        while (off < buf.size) {
            val r = input.read(buf, off, buf.size - off)
            if (r <= 0) break
            off += r
        }
        return off
    }

    private fun runGzip(decompress: Boolean, args: List<String>, resolvePath: (String) -> File): ToolOutput {
        val targetName = args.firstOrNull { !it.startsWith("-") } ?: return ToolOutput(listOf("Usage: gzip/gunzip <file>"), 1)
        val f = resolvePath(targetName)
        if (!f.exists()) return ToolOutput(listOf(AnsiParser.red("${f.name}: No such file")), 1)
        return if (decompress) {
            val out = File(f.parentFile, f.name.removeSuffix(".gz"))
            GZIPInputStream(FileInputStream(f)).use { it.copyTo(FileOutputStream(out)) }
            ToolOutput(listOf("Decompressed -> ${out.name}"))
        } else {
            val out = File(f.parentFile, "${f.name}.gz")
            GZIPOutputStream(FileOutputStream(out)).use { FileInputStream(f).copyTo(it) }
            ToolOutput(listOf("Compressed -> ${out.name}"))
        }
    }

    private fun runDigest(alg: String, args: List<String>, stdinText: String?, resolvePath: (String) -> File): ToolOutput {
        val md = MessageDigest.getInstance(alg)
        val files = args.filterNot { it.startsWith("-") }
        if (files.isEmpty()) {
            val data = (stdinText ?: "").toByteArray()
            val hex = md.digest(data).joinToString("") { "%02x".format(it) }
            return ToolOutput(listOf("$hex  -"))
        }
        val out = files.map { path ->
            val f = resolvePath(path)
            if (!f.exists() || f.isDirectory) AnsiParser.red("$path: cannot read file")
            else {
                val hex = md.digest(f.readBytes()).joinToString("") { "%02x".format(it) }
                "$hex  $path"
            }
        }
        return ToolOutput(out)
    }

    private fun runBase64(args: List<String>, stdinText: String?, resolvePath: (String) -> File): ToolOutput {
        val decode = args.contains("-d") || args.contains("--decode")
        val target = args.firstOrNull { !it.startsWith("-") }
        val bytes = if (target != null) {
            val f = resolvePath(target)
            if (!f.exists()) return ToolOutput(listOf(AnsiParser.red("base64: $target: No such file")), 1)
            f.readBytes()
        } else {
            (stdinText ?: "").toByteArray()
        }
        return if (decode) {
            val decoded = runCatching { Base64.decode(bytes, Base64.DEFAULT).decodeToString() }
                .getOrElse { return ToolOutput(listOf(AnsiParser.red("base64: invalid input")), 1) }
            ToolOutput(decoded.split('\n'))
        } else {
            val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
            ToolOutput(listOf(encoded))
        }
    }

    private fun runNeofetch(telemetry: SystemTelemetry): ToolOutput {
        val installed = pkgManager.loadCatalog().count { it.isInstalled }
        return ToolOutput(
            listOf(
                "${AnsiParser.cyan("      Termux @ DeskDroid OS")}   ${AnsiParser.green("u0_a104")}@${AnsiParser.green(telemetry.deviceModel.replace(" ", "-"))}",
                "${AnsiParser.cyan("        +-------------+")}      ----------------------------------",
                "${AnsiParser.cyan("        |  \$_         |")}      ${AnsiParser.cyan("OS:")} Android ${telemetry.androidVersion} (DeskDroid 11 Pro)",
                "${AnsiParser.cyan("        |  > _        |")}      ${AnsiParser.cyan("Host:")} ${telemetry.deviceModel} (${Build.HARDWARE})",
                "${AnsiParser.cyan("        |             |")}      ${AnsiParser.cyan("Kernel:")} ${System.getProperty("os.version") ?: "Linux-Android"}",
                "${AnsiParser.cyan("        +-------------+")}      ${AnsiParser.cyan("Packages:")} $installed (dpkg / pkg)",
                "${AnsiParser.cyan("        |  [=] [=]    |")}      ${AnsiParser.cyan("Shell:")} bash 5.2.26 (xterm-256color)",
                "${AnsiParser.cyan("        +-------------+")}      ${AnsiParser.cyan("CPU:")} ${Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"} (${telemetry.cpuPercent.toInt()}%)",
                "                               ${AnsiParser.cyan("Memory:")} ${telemetry.ramUsedMb} MiB / ${telemetry.ramTotalMb} MiB",
                "                               ${AnsiParser.cyan("Battery:")} ${telemetry.batteryPercent}% (${if (telemetry.isCharging) "Charging" else "Discharging"})",
                "                               ${AnsiParser.red("███")}${AnsiParser.green("███")}${AnsiParser.yellow("███")}${AnsiParser.blue("███")}${AnsiParser.magenta("███")}${AnsiParser.cyan("███")}"
            )
        )
    }

    private fun runTree(args: List<String>, cwd: File, resolvePath: (String) -> File): ToolOutput {
        var maxDepth = 3
        val depthIdx = args.indexOf("-L")
        if (depthIdx >= 0) maxDepth = args.getOrNull(depthIdx + 1)?.toIntOrNull()?.coerceIn(1, 6) ?: 3
        val rootArg = args.lastOrNull { !it.startsWith("-") && it.toIntOrNull() == null }
        val root = if (rootArg != null) resolvePath(rootArg) else cwd
        if (!root.exists()) return ToolOutput(listOf(AnsiParser.red("${root.name} [error opening dir]")), 1)
        val out = mutableListOf(AnsiParser.blue(root.name))
        var dirs = 0
        var files = 0
        fun walk(dir: File, prefix: String, depth: Int) {
            if (depth > maxDepth || out.size > 180) return
            val children = dir.listFiles()?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() })) ?: return
            children.forEachIndexed { idx, child ->
                val isLast = idx == children.lastIndex
                val branch = if (isLast) "└── " else "├── "
                val label = if (child.isDirectory) AnsiParser.blue(child.name) else child.name
                out.add("$prefix$branch$label")
                if (child.isDirectory) {
                    dirs++
                    walk(child, prefix + if (isLast) "    " else "│   ", depth + 1)
                } else {
                    files++
                }
            }
        }
        walk(root, "", 1)
        out.add("")
        out.add("$dirs directories, $files files")
        return ToolOutput(out)
    }

    private fun runMath(args: List<String>, stdinText: String?): ToolOutput {
        val expr = args.joinToString(" ").ifBlank { stdinText.orEmpty() }.trim()
        if (expr.isBlank()) return ToolOutput(listOf("Usage: bc \"(12 + 8) * 3.5\""), 1)
        return runCatching {
            val result = evalArithmetic(expr)
            val text = if (result % 1.0 == 0.0) result.toLong().toString() else result.toString()
            ToolOutput(listOf(text))
        }.getOrElse {
            ToolOutput(listOf(AnsiParser.red("(standard_in) 1: syntax error")), 1)
        }
    }

    private fun evalArithmetic(expr: String): Double {
        return object : Any() {
            var pos = -1
            var ch = 0
            fun nextChar() { ch = if (++pos < expr.length) expr[pos].code else -1 }
            fun eat(charToEat: Int): Boolean {
                while (ch == ' '.code) nextChar()
                if (ch == charToEat) { nextChar(); return true }
                return false
            }
            fun parse(): Double {
                nextChar()
                val x = parseExpression()
                if (pos < expr.length) throw IllegalArgumentException("Unexpected char")
                return x
            }
            fun parseExpression(): Double {
                var x = parseTerm()
                while (true) {
                    x = when {
                        eat('+'.code) -> x + parseTerm()
                        eat('-'.code) -> x - parseTerm()
                        else -> return x
                    }
                }
            }
            fun parseTerm(): Double {
                var x = parseFactor()
                while (true) {
                    x = when {
                        eat('*'.code) -> x * parseFactor()
                        eat('/'.code) -> x / parseFactor()
                        eat('%'.code) -> x % parseFactor()
                        else -> return x
                    }
                }
            }
            fun parseFactor(): Double {
                if (eat('+'.code)) return parseFactor()
                if (eat('-'.code)) return -parseFactor()
                var x: Double
                val startPos = pos
                if (eat('('.code)) {
                    x = parseExpression()
                    eat(')'.code)
                } else if (ch in '0'.code..'9'.code || ch == '.'.code) {
                    while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
                    x = expr.substring(startPos, pos).toDouble()
                } else {
                    throw IllegalArgumentException("Unexpected")
                }
                if (eat('^'.code)) x = Math.pow(x, parseFactor())
                return x
            }
        }.parse()
    }

    private fun runPythonMini(args: List<String>, resolvePath: (String) -> File): ToolOutput {
        if (args.isEmpty()) {
            return ToolOutput(
                listOf(
                    "Python 3.12-mini (DeskDroid Userspace Interpreter)",
                    "Usage: python3 -c \"print(2 + 2)\"  or  python3 script.py"
                )
            )
        }
        val scriptText = if (args[0] == "-c") {
            args.drop(1).joinToString(" ")
        } else {
            val f = resolvePath(args[0])
            if (!f.exists()) return ToolOutput(listOf(AnsiParser.red("python3: can't open file '${f.name}': No such file")), 2)
            f.readText()
        }
        val out = mutableListOf<String>()
        val vars = mutableMapOf<String, Any?>()
        scriptText.lines().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#")) return@forEach
            when {
                line.startsWith("print(") && line.endsWith(")") -> {
                    val inner = line.removePrefix("print(").removeSuffix(")").trim()
                    out.add(evalPyExpr(inner, vars).toString())
                }
                line.contains("=") && !line.contains("==") -> {
                    val k = line.substringBefore('=').trim()
                    val v = line.substringAfter('=').trim()
                    vars[k] = evalPyExpr(v, vars)
                }
            }
        }
        return ToolOutput(out)
    }

    private fun evalPyExpr(expr: String, vars: Map<String, Any?>): Any {
        val t = expr.trim()
        if ((t.startsWith("\"") && t.endsWith("\"")) || (t.startsWith("'") && t.endsWith("'"))) {
            return t.substring(1, t.length - 1)
        }
        if (t.startsWith("f\"") && t.endsWith("\"")) {
            var body = t.substring(2, t.length - 1)
            vars.forEach { (k, v) -> body = body.replace("{$k}", v.toString()) }
            return body
        }
        if (t in vars) return vars[t].toString()
        var substituted = t
        vars.forEach { (k, v) ->
            if (v is Number) substituted = substituted.replace(Regex("\\b$k\\b"), v.toString())
        }
        return runCatching {
            val r = evalArithmetic(substituted)
            if (r % 1.0 == 0.0) r.toLong() else r
        }.getOrElse { substituted }
    }

    private fun runJsMini(args: List<String>): ToolOutput {
        val code = if (args.firstOrNull() == "-e") args.drop(1).joinToString(" ") else args.joinToString(" ")
        if (code.isBlank()) return ToolOutput(listOf("Node.js v20.11-mini (Userspace): Usage: node -e \"console.log(6*7)\""))
        val match = Regex("console\\.log\\((.*)\\);?").find(code.trim())
        val expr = match?.groupValues?.get(1) ?: code
        val cleaned = expr.trim().trim('"', '\'')
        val mathVal = runCatching { evalArithmetic(cleaned).let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() } }.getOrNull()
        return ToolOutput(listOf(mathVal ?: cleaned))
    }

    private fun runCowsay(args: List<String>, stdinText: String?): ToolOutput {
        val msg = args.joinToString(" ").ifBlank { stdinText?.trim().orEmpty() }.ifBlank { "Moo from Termux!" }
        val border = "-".repeat(msg.length + 2)
        return ToolOutput(
            listOf(
                " $border",
                "< $msg >",
                " $border",
                "        \\   ^__^",
                "         \\  (oo)\\_______",
                "            (__)\\       )\\/\\",
                "                ||----w |",
                "                ||     ||"
            )
        )
    }

    private fun runFiglet(text: String): ToolOutput {
        val clean = text.uppercase().take(16)
        val top = "╔" + "═".repeat(clean.length * 2 + 2) + "╗"
        val mid = "║ " + clean.toCharArray().joinToString(" ") + " ║"
        val bot = "╚" + "═".repeat(clean.length * 2 + 2) + "╝"
        return ToolOutput(listOf(AnsiParser.cyan(top), AnsiParser.bold(AnsiParser.cyan(mid)), AnsiParser.cyan(bot)))
    }

    private fun runHtop(telemetry: SystemTelemetry): ToolOutput {
        val cpuBars = (telemetry.cpuPercent / 5f).toInt().coerceIn(1, 20)
        val memRatio = if (telemetry.ramTotalMb > 0) telemetry.ramUsedMb.toFloat() / telemetry.ramTotalMb else 0.3f
        val memBars = (memRatio * 20f).toInt().coerceIn(1, 20)
        return ToolOutput(
            listOf(
                "  CPU [${AnsiParser.green("|".repeat(cpuBars))}${AnsiParser.dim(" ".repeat(20 - cpuBars))} ${telemetry.cpuPercent.toInt()}%]",
                "  Mem [${AnsiParser.cyan("|".repeat(memBars))}${AnsiParser.dim(" ".repeat(20 - memBars))} ${telemetry.ramUsedMb}/${telemetry.ramTotalMb}MB]",
                AnsiParser.bold("  PID   USER     PRI  NI  VIRT   RES  S  %CPU  Command"),
                "  101   u0_a104   20   0  128M   42M  R   2.1  deskdroid-shell",
                "  104   u0_a104   20   0   96M   31M  S   0.4  termux-pkg-daemon",
                "  109   u0_a104   20   0   64M   18M  S   0.1  /system/bin/sh"
            )
        )
    }
}
