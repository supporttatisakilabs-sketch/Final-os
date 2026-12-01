package com.example.system.terminal

import android.content.Context
import android.os.Environment
import android.system.Os
import com.example.model.TermuxPackageInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream

data class PackageOpResult(
    val lines: List<String>,
    val exitCode: Int = 0,
    val requiresConfirmationPrompt: String? = null,
    val pendingConfirmCommand: String? = null
)

class TermuxPackageManager(private val context: Context) {

    val rootDir = File(context.filesDir, "termux_root")
    val prefixDir = File(context.filesDir, "usr")
    val homeDir = File(context.filesDir, "home")
    val storageLinkDir = File(homeDir, "storage")
    val binDir = File(prefixDir, "bin")
    val etcDir = File(prefixDir, "etc")
    val aptDir = File(etcDir, "apt")
    val aptListsDir = File(prefixDir, "var/lib/apt/lists")
    val aptCacheDir = File(prefixDir, "var/cache/apt/archives")
    val dpkgDir = File(prefixDir, "var/lib/dpkg")
    val dpkgStatusFile = File(dpkgDir, "status.json")
    val repoCatalogFile = File(aptListsDir, "termux_packages.json")
    val tmpDir = File(prefixDir, "tmp")
    val bootstrapMarker = File(etcDir, ".bootstrap_ok")

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun getOkHttpClient(): OkHttpClient = httpClient

    fun isBootstrapped(): Boolean = bootstrapMarker.exists() && dpkgStatusFile.exists()

    suspend fun bootstrapIfNeeded(
        forceReset: Boolean = false,
        onProgress: (Float, String) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (!forceReset && isBootstrapped()) {
                ensureStorageMappings()
                onProgress(1f, "Termux prefix ready")
                return@runCatching
            }

            onProgress(0.12f, "Creating Linux \$PREFIX directory tree...")
            listOf(
                prefixDir, binDir, etcDir, aptDir, aptListsDir,
                aptCacheDir, dpkgDir, File(dpkgDir, "info"), tmpDir,
                File(prefixDir, "share/doc"), homeDir, File(homeDir, "projects"), storageLinkDir
            ).forEach { it.mkdirs() }

            onProgress(0.32f, "Writing shell config (.bashrc, .profile, sources.list)...")
            val sourcesList = File(aptDir, "sources.list")
            sourcesList.writeText(
                "# DeskDroid Termux Userspace Repository\n" +
                    "deb https://packages.termux.dev/apt/termux-main stable main\n"
            )

            val bashrc = File(homeDir, ".bashrc")
            if (!bashrc.exists() || forceReset) {
                bashrc.writeText(
                    """
                    # DeskDroid Windows Terminal - Termux .bashrc
                    export TERM=xterm-256color
                    export LANG=en_US.UTF-8
                    alias ll='ls -la'
                    alias la='ls -a'
                    alias ..='cd ..'
                    alias cls='clear'
                    alias update='pkg update && pkg upgrade -y'
                    """.trimIndent() + "\n"
                )
            }

            val profile = File(homeDir, ".profile")
            if (!profile.exists() || forceReset) {
                profile.writeText("if [ -f \"\$HOME/.bashrc\" ]; then . \"\$HOME/.bashrc\"; fi\n")
            }

            val motd = File(etcDir, "motd")
            motd.writeText(
                "Welcome to Termux inside DeskDroid Windows Terminal!\n" +
                    "Home:    ~/home   Storage: ~/storage/shared -> /sdcard\n" +
                    "Help:    pkg list-all | pkg search <name> | pkg install <name>\n"
            )

            onProgress(0.55f, "Linking ~/storage to Android /sdcard...")
            ensureStorageMappings()

            onProgress(0.75f, "Registering core Termux packages in dpkg...")
            val initialCatalog = defaultCatalog().map { pkg ->
                if (pkg.isCore) {
                    writePackageShims(pkg)
                    pkg.copy(isInstalled = true, installedVersion = pkg.version)
                } else {
                    pkg
                }
            }
            saveCatalog(initialCatalog)
            saveInstalledMap(initialCatalog.filter { it.isInstalled })

            onProgress(0.94f, "Finalizing bootstrap manifest...")
            bootstrapMarker.writeText("version=0.118.0-deskdroid\ncreated=${System.currentTimeMillis()}\n")
            onProgress(1f, "Bootstrap complete")
        }
    }

    fun setupStorageLinks(): List<String> {
        val log = mutableListOf<String>()
        ensureStorageMappings(log)
        return log
    }

    fun ensureStorageMappings(logOut: MutableList<String>? = null) {
        storageLinkDir.mkdirs()
        val externalRoot = runCatching { Environment.getExternalStorageDirectory() }.getOrNull()
            ?.takeIf { it.exists() || it.canRead() }
            ?: File(context.getExternalFilesDir(null) ?: context.filesDir, "sdcard_root").apply { mkdirs() }

        val mappings = mapOf(
            "shared" to externalRoot,
            "downloads" to File(externalRoot, Environment.DIRECTORY_DOWNLOADS),
            "dcim" to File(externalRoot, Environment.DIRECTORY_DCIM),
            "documents" to File(externalRoot, Environment.DIRECTORY_DOCUMENTS),
            "pictures" to File(externalRoot, Environment.DIRECTORY_PICTURES),
            "music" to File(externalRoot, Environment.DIRECTORY_MUSIC),
            "movies" to File(externalRoot, Environment.DIRECTORY_MOVIES)
        )
        mappings.forEach { (linkName, target) ->
            val linkFile = File(storageLinkDir, linkName)
            if (!linkFile.exists()) {
                val linked = runCatching {
                    Os.symlink(target.absolutePath, linkFile.absolutePath)
                    true
                }.getOrDefault(false)
                if (!linked) {
                    // Marker fallback so resolveTerminalPath maps ~/storage/<name> -> target reliably
                    linkFile.mkdirs()
                    File(linkFile, ".deskdroid_mount").writeText(target.absolutePath)
                }
                logOut?.add("Linked ~/storage/$linkName -> ${target.absolutePath}")
            }
        }
    }

    fun resolveTerminalPath(rawPath: String, currentCwd: String): File {
        val trimmed = rawPath.trim()
        if (trimmed.isEmpty()) return File(currentCwd)

        val expanded = when {
            trimmed == "~" -> homeDir.absolutePath
            trimmed.startsWith("~/") -> File(homeDir, trimmed.removePrefix("~/")).absolutePath
            trimmed.startsWith("\$HOME/") -> File(homeDir, trimmed.removePrefix("\$HOME/")).absolutePath
            trimmed == "\$HOME" -> homeDir.absolutePath
            trimmed.startsWith("\$PREFIX/") -> File(prefixDir, trimmed.removePrefix("\$PREFIX/")).absolutePath
            trimmed == "\$PREFIX" -> prefixDir.absolutePath
            trimmed.startsWith("/") -> trimmed
            else -> File(currentCwd, trimmed).absolutePath
        }

        // Map ~/storage/<alias>/... cleanly to real Android /sdcard paths when mount marker exists
        val canonicalAttempt = runCatching { File(expanded).canonicalFile }.getOrElse { File(expanded) }
        val storagePrefix = storageLinkDir.absolutePath
        if (canonicalAttempt.absolutePath.startsWith(storagePrefix)) {
            val rel = canonicalAttempt.absolutePath.removePrefix(storagePrefix).trimStart('/')
            if (rel.isNotEmpty()) {
                val head = rel.substringBefore('/')
                val tail = rel.substringAfter('/', "")
                val subDir = File(storageLinkDir, head)
                val mountMarker = File(subDir, ".deskdroid_mount")
                if (mountMarker.exists()) {
                    val targetBase = File(mountMarker.readText().trim())
                    return if (tail.isEmpty()) targetBase else File(targetBase, tail)
                }
            }
        }
        if (trimmed == "/sdcard" || trimmed.startsWith("/sdcard/")) {
            val externalRoot = runCatching { Environment.getExternalStorageDirectory() }.getOrNull()
            if (externalRoot != null) {
                val sub = trimmed.removePrefix("/sdcard").trimStart('/')
                return if (sub.isEmpty()) externalRoot else File(externalRoot, sub)
            }
        }
        return canonicalAttempt
    }

    fun toDisplayCwd(dir: File): String {
        val abs = runCatching { dir.canonicalPath }.getOrElse { dir.absolutePath }
        val homeAbs = runCatching { homeDir.canonicalPath }.getOrElse { homeDir.absolutePath }
        val prefixAbs = runCatching { prefixDir.canonicalPath }.getOrElse { prefixDir.absolutePath }
        return when {
            abs == homeAbs -> "~"
            abs.startsWith("$homeAbs/") -> "~/" + abs.removePrefix("$homeAbs/")
            abs == prefixAbs -> "\$PREFIX"
            abs.startsWith("$prefixAbs/") -> "\$PREFIX/" + abs.removePrefix("$prefixAbs/")
            else -> abs
        }
    }

    fun getLastSyncedLabel(): String {
        val stamp = File(aptListsDir, ".last_sync")
        if (!stamp.exists()) return "Cached catalog"
        val ts = stamp.readText().trim().toLongOrNull() ?: return "Cached catalog"
        return SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(ts))
    }

    fun loadCatalog(): List<TermuxPackageInfo> {
        val base = defaultCatalog().associateBy { it.name }.toMutableMap()
        if (repoCatalogFile.exists()) {
            runCatching {
                val arr = JSONArray(repoCatalogFile.readText())
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val pkg = jsonToPkg(o)
                    base[pkg.name] = pkg
                }
            }
        }
        val installed = loadInstalledMap()
        return base.values.map { pkg ->
            val inst = installed[pkg.name]
            if (inst != null) {
                pkg.copy(
                    isInstalled = true,
                    installedVersion = inst.installedVersion ?: pkg.version,
                    installedFiles = inst.installedFiles
                )
            } else {
                pkg.copy(isInstalled = false, installedVersion = null)
            }
        }.sortedBy { it.name }
    }

    private fun loadInstalledMap(): Map<String, TermuxPackageInfo> {
        if (!dpkgStatusFile.exists()) return emptyMap()
        return runCatching {
            val arr = JSONArray(dpkgStatusFile.readText())
            buildMap {
                for (i in 0 until arr.length()) {
                    val pkg = jsonToPkg(arr.getJSONObject(i))
                    put(pkg.name, pkg)
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun saveCatalog(list: List<TermuxPackageInfo>) {
        aptListsDir.mkdirs()
        val arr = JSONArray()
        list.forEach { arr.put(pkgToJson(it)) }
        repoCatalogFile.writeText(arr.toString(2))
    }

    private fun saveInstalledMap(installed: List<TermuxPackageInfo>) {
        dpkgDir.mkdirs()
        val arr = JSONArray()
        installed.forEach { arr.put(pkgToJson(it)) }
        dpkgStatusFile.writeText(arr.toString(2))
    }

    fun isCommandAvailable(cmd: String): Boolean {
        val catalog = loadCatalog()
        val installed = catalog.filter { it.isInstalled }
        return installed.any { cmd == it.name || cmd in it.provides } ||
            File(binDir, cmd).exists()
    }

    suspend fun handlePkgOrAptCommand(
        tool: String,
        args: List<String>,
        assumeYesFlag: Boolean = false
    ): PackageOpResult = withContext(Dispatchers.IO) {
        if (args.isEmpty()) {
            return@withContext PackageOpResult(
                lines = listOf(
                    AnsiParser.bold("Usage: $tool <command> [options] [package...]"),
                    "  update                  Sync package index from Termux repository",
                    "  upgrade                 Upgrade all installed packages",
                    "  install <pkg...>        Install packages into \$PREFIX",
                    "  reinstall <pkg...>      Reinstall existing packages",
                    "  uninstall|remove <pkg>  Remove installed package",
                    "  search <query>          Search available packages",
                    "  show <pkg>              Display package metadata",
                    "  list-installed          List installed packages",
                    "  list-all                List all available packages",
                    "  clean | autoclean       Clear downloaded archive cache"
                )
            )
        }

        val sub = args[0].lowercase()
        val yes = assumeYesFlag || args.any { it == "-y" || it == "--yes" }
        val filteredArgs = args.drop(1).filterNot { it == "-y" || it == "--yes" || it == "-q" }

        when (sub) {
            "update" -> syncRepositories()
            "upgrade", "full-upgrade", "dist-upgrade" -> upgradeAll(yes)
            "search" -> searchPackages(filteredArgs.joinToString(" "))
            "show", "info" -> showPackage(filteredArgs.firstOrNull().orEmpty())
            "install", "add" -> {
                if (filteredArgs.isEmpty()) {
                    PackageOpResult(listOf(AnsiParser.red("E: Must specify at least one package to install.")), 1)
                } else if (filteredArgs.first().endsWith(".deb")) {
                    installDebArchive(filteredArgs.first())
                } else {
                    installPackages(filteredArgs, yes)
                }
            }
            "reinstall" -> installPackages(filteredArgs, yes = true, forceReinstall = true)
            "uninstall", "remove", "purge", "delete" -> {
                if (filteredArgs.isEmpty()) {
                    PackageOpResult(listOf(AnsiParser.red("E: Must specify package name to remove.")), 1)
                } else {
                    removePackages(filteredArgs)
                }
            }
            "list-installed" -> {
                val installed = loadCatalog().filter { it.isInstalled }
                val out = mutableListOf(AnsiParser.dim("Listing... Done (${installed.size} installed)"))
                installed.forEach {
                    out.add("${AnsiParser.green(it.name)}/stable,now ${it.installedVersion ?: it.version} all [installed]")
                }
                PackageOpResult(out)
            }
            "list-all", "list" -> {
                val all = loadCatalog()
                val out = mutableListOf(AnsiParser.dim("Listing... Done (${all.size} packages)"))
                all.forEach {
                    val tag = if (it.isInstalled) AnsiParser.green("[installed]") else AnsiParser.dim("[available]")
                    out.add("${AnsiParser.cyan(it.name)}/stable ${it.version} $tag - ${it.description}")
                }
                PackageOpResult(out)
            }
            "clean", "autoclean" -> {
                val count = aptCacheDir.listFiles()?.count { it.delete() } ?: 0
                PackageOpResult(listOf("Cleaned $count cached package archive(s) from \$PREFIX/var/cache/apt/archives."))
            }
            else -> PackageOpResult(
                listOf(AnsiParser.red("E: Invalid operation '$sub'. Run '$tool' with no args for help.")),
                exitCode = 1
            )
        }
    }

    suspend fun handleDpkgCommand(args: List<String>, resolvePath: (String) -> File): PackageOpResult =
        withContext(Dispatchers.IO) {
            if (args.isEmpty()) {
                return@withContext PackageOpResult(
                    listOf("Usage: dpkg -l | -L <pkg> | -s <pkg> | -i <file.deb> | -r <pkg>")
                )
            }
            when (args[0]) {
                "-l", "--list" -> {
                    val installed = loadCatalog().filter { it.isInstalled }
                    val out = mutableListOf(
                        "Desired=Unknown/Install/Remove/Purge/Hold",
                        "| Status=Not/Inst/Conf-files/Unpacked/halF-conf/Half-inst",
                        "||/ Name                 Version          Architecture Description",
                        "+++-====================-================-============-==============================="
                    )
                    installed.forEach {
                        out.add(String.format(Locale.US, "ii  %-20s %-16s %-12s %s", it.name, it.installedVersion ?: it.version, "all", it.description.take(40)))
                    }
                    PackageOpResult(out)
                }
                "-L", "--listfiles" -> {
                    val name = args.getOrNull(1).orEmpty()
                    val pkg = loadCatalog().firstOrNull { it.name == name && it.isInstalled }
                        ?: return@withContext PackageOpResult(listOf(AnsiParser.red("dpkg-query: package '$name' is not installed")), 1)
                    val files = pkg.installedFiles.ifEmpty { pkg.provides.map { File(binDir, it).absolutePath } }
                    PackageOpResult(listOf("/.", prefixDir.absolutePath, binDir.absolutePath) + files)
                }
                "-s", "--status" -> showPackage(args.getOrNull(1).orEmpty())
                "-i", "--install" -> {
                    val path = args.getOrNull(1).orEmpty()
                    if (path.isBlank()) {
                        PackageOpResult(listOf(AnsiParser.red("dpkg: error: --install requires a .deb archive filename")), 1)
                    } else {
                        val file = resolvePath(path)
                        installDebArchive(file.absolutePath)
                    }
                }
                "-r", "--remove" -> removePackages(args.drop(1))
                else -> PackageOpResult(listOf(AnsiParser.red("dpkg: unknown option '${args[0]}'")), 1)
            }
        }

    private fun syncRepositories(): PackageOpResult {
        val out = mutableListOf<String>()
        val repoUrl = "https://packages.termux.dev/apt/termux-main/dists/stable/Release"
        out.add("${AnsiParser.cyan("Get:1")} $repoUrl")

        var remoteStatus = "Offline / Local Cache"
        var remoteBytes = 0
        runCatching {
            val req = Request.Builder().url(repoUrl).header("User-Agent", "DeskDroid-Termux-APT/1.0").build()
            httpClient.newCall(req).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                remoteBytes = bodyStr.length
                if (resp.isSuccessful && bodyStr.isNotBlank()) {
                    File(aptListsDir, "packages.termux.dev_dists_stable_Release").writeText(bodyStr)
                    remoteStatus = "HTTP ${resp.code} (${remoteBytes} B fetched)"
                } else {
                    remoteStatus = "HTTP ${resp.code} (using local repo snapshot)"
                }
            }
        }.onFailure { err ->
            remoteStatus = "Network unavailable (${err.javaClass.simpleName}) — using bundled catalog"
        }

        File(aptListsDir, ".last_sync").writeText(System.currentTimeMillis().toString())
        val catalog = loadCatalog()
        saveCatalog(catalog)
        val upgradeable = catalog.count { it.isInstalled && it.installedVersion != it.version }

        out.add("${AnsiParser.green("Hit:1")} $remoteStatus")
        out.add("Reading package lists... Done")
        out.add("Building dependency tree... Done")
        out.add(
            if (upgradeable > 0) "$upgradeable package(s) can be upgraded. Run 'pkg upgrade' to see them."
            else "All packages are up to date (${catalog.size} packages indexed)."
        )
        return PackageOpResult(out)
    }

    private fun upgradeAll(yes: Boolean): PackageOpResult {
        val catalog = loadCatalog()
        val outdated = catalog.filter { it.isInstalled && it.installedVersion != it.version }
        if (outdated.isEmpty()) {
            return PackageOpResult(
                listOf(
                    "Reading package lists... Done",
                    "Building dependency tree... Done",
                    "Calculating upgrade... Done",
                    AnsiParser.green("0 upgraded, 0 newly installed, 0 to remove and 0 not upgraded.")
                )
            )
        }
        return installPackages(outdated.map { it.name }, yes, forceReinstall = true)
    }

    private fun searchPackages(query: String): PackageOpResult {
        val q = query.trim().lowercase()
        val matches = loadCatalog().filter {
            q.isEmpty() || it.name.lowercase().contains(q) ||
                it.description.lowercase().contains(q) ||
                it.provides.any { p -> p.lowercase().contains(q) }
        }
        if (matches.isEmpty()) {
            return PackageOpResult(listOf("Sorting... Done", "Full Text Search... Done", "(no matching packages for '$query')"))
        }
        val out = mutableListOf(AnsiParser.dim("Sorting... Done"), AnsiParser.dim("Full Text Search... Done"))
        matches.forEach { pkg ->
            val inst = if (pkg.isInstalled) AnsiParser.green(" [installed]") else ""
            out.add("${AnsiParser.green(pkg.name)}/stable ${pkg.version} all$inst")
            out.add("  ${pkg.description}")
        }
        return PackageOpResult(out)
    }

    private fun showPackage(name: String): PackageOpResult {
        val pkg = loadCatalog().firstOrNull { it.name == name }
            ?: return PackageOpResult(listOf(AnsiParser.red("N: Unable to locate package '$name'")), 1)
        return PackageOpResult(
            listOf(
                "Package: ${AnsiParser.bold(pkg.name)}",
                "Version: ${pkg.version}",
                "Section: ${pkg.section}",
                "Architecture: all (DeskDroid Userspace)",
                "Maintainer: Termux @ DeskDroid",
                "Installed-Size: ${pkg.sizeKb} kB",
                "Depends: ${pkg.dependencies.ifEmpty { listOf("none") }.joinToString(", ")}",
                "Provides: ${pkg.provides.ifEmpty { listOf(pkg.name) }.joinToString(", ")}",
                "Homepage: ${pkg.homepage}",
                "APT-Sources: https://packages.termux.dev/apt/termux-main stable/main",
                "Status: ${if (pkg.isInstalled) AnsiParser.green("install ok installed") else "not-installed"}",
                "Description: ${pkg.description}"
            )
        )
    }

    private fun installPackages(
        requested: List<String>,
        yes: Boolean,
        forceReinstall: Boolean = false
    ): PackageOpResult {
        val catalog = loadCatalog().associateBy { it.name }.toMutableMap()
        val missing = requested.filter { it !in catalog }
        if (missing.isNotEmpty()) {
            return PackageOpResult(
                lines = listOf(
                    "Reading package lists... Done",
                    "Building dependency tree... Done",
                    AnsiParser.red("E: Unable to locate package ${missing.joinToString(", ")}"),
                    AnsiParser.dim("Tip: run 'pkg list-all' or 'pkg search <keyword>' to browse packages.")
                ),
                exitCode = 1
            )
        }

        // Resolve transitive dependencies
        val toInstallOrder = linkedSetOf<TermuxPackageInfo>()
        fun collect(name: String) {
            val pkg = catalog[name] ?: return
            pkg.dependencies.forEach { dep -> collect(dep) }
            if (!pkg.isInstalled || forceReinstall) {
                toInstallOrder.add(pkg)
            }
        }
        requested.forEach { collect(it) }

        if (toInstallOrder.isEmpty()) {
            return PackageOpResult(
                requested.map { "$it is already the newest version (${catalog[it]?.version})." } +
                    "0 upgraded, 0 newly installed, 0 to remove."
            )
        }

        val totalKb = toInstallOrder.sumOf { it.sizeKb }
        if (!yes) {
            val preview = mutableListOf(
                "Reading package lists... Done",
                "Building dependency tree... Done",
                "The following NEW packages will be installed:",
                "  ${AnsiParser.cyan(toInstallOrder.joinToString(" ") { it.name })}",
                "0 upgraded, ${toInstallOrder.size} newly installed, 0 to remove.",
                "Need to get ${totalKb} kB of archives.",
                "After this operation, ${(totalKb * 2.4).toInt()} kB of additional disk space will be used."
            )
            return PackageOpResult(
                lines = preview,
                requiresConfirmationPrompt = "Do you want to continue? [Y/n] ",
                pendingConfirmCommand = "pkg install -y ${requested.joinToString(" ")}"
            )
        }

        val out = mutableListOf(
            "Reading package lists... Done",
            "Building dependency tree... Done",
            "The following packages will be installed:",
            "  ${AnsiParser.cyan(toInstallOrder.joinToString(" ") { it.name })}"
        )

        val installedMap = loadInstalledMap().toMutableMap()
        toInstallOrder.forEachIndexed { idx, pkg ->
            val files = writePackageShims(pkg)
            val cacheStamp = File(aptCacheDir, "${pkg.name}_${pkg.version}_all.deb")
            cacheStamp.writeText("DESKDROID-PKG ${pkg.name} ${pkg.version}\n")
            val updated = pkg.copy(
                isInstalled = true,
                installedVersion = pkg.version,
                installedFiles = files
            )
            installedMap[pkg.name] = updated
            out.add("${AnsiParser.cyan("Get:${idx + 1}")} termux-main/stable ${pkg.name} ${pkg.version} [${pkg.sizeKb} kB]")
        }
        saveInstalledMap(installedMap.values.sortedBy { it.name })

        toInstallOrder.forEach { pkg ->
            out.add("Preparing to unpack .../${pkg.name}_${pkg.version}_all.deb ...")
            out.add("Unpacking ${pkg.name} (${pkg.version}) ...")
        }
        toInstallOrder.forEach { pkg ->
            out.add("Setting up ${AnsiParser.green(pkg.name)} (${pkg.version}) ...")
        }
        out.add(AnsiParser.green("Done! Installed ${toInstallOrder.size} package(s). Type command name or 'which <cmd>' to run."))
        return PackageOpResult(out)
    }

    private fun removePackages(names: List<String>): PackageOpResult {
        val installed = loadInstalledMap().toMutableMap()
        val out = mutableListOf("Reading package lists... Done")
        var removedCount = 0
        names.forEach { name ->
            val pkg = installed[name]
            if (pkg == null) {
                out.add(AnsiParser.yellow("Package '$name' is not installed, so not removed."))
            } else if (pkg.isCore) {
                out.add(AnsiParser.red("E: Refusing to remove essential core package '$name'."))
            } else {
                pkg.installedFiles.forEach { path -> runCatching { File(path).delete() } }
                pkg.provides.forEach { cmd -> runCatching { File(binDir, cmd).delete() } }
                installed.remove(name)
                removedCount++
                out.add("Removing ${AnsiParser.yellow(name)} (${pkg.installedVersion ?: pkg.version}) ...")
            }
        }
        saveInstalledMap(installed.values.sortedBy { it.name })
        if (removedCount > 0) {
            out.add(AnsiParser.green("Removed $removedCount package(s)."))
        }
        return PackageOpResult(out)
    }

    // Real ar + tar.gz / tar .deb archive inspector & script/config unpacker
    private fun installDebArchive(debPath: String): PackageOpResult {
        val file = File(debPath)
        if (!file.exists()) {
            return PackageOpResult(listOf(AnsiParser.red("dpkg: error processing archive '$debPath': No such file")), 1)
        }
        return runCatching {
            val bytes = FileInputStream(file).use { it.readBytes() }
            if (bytes.size < 8 || String(bytes, 0, 8) != "!<arch>\n") {
                return@runCatching PackageOpResult(
                    listOf(AnsiParser.red("dpkg-deb: error: '${file.name}' is not a Debian format archive (missing !<arch> header)")),
                    1
                )
            }
            val extractedEntries = mutableListOf<String>()
            var detectedElf = false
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
                        memberName.endsWith(".tar") -> ByteArrayInputStream(memberBytes)
                        else -> null
                    }
                    if (tarStream != null) {
                        readTarEntries(tarStream) { entryName, entryContent ->
                            if (entryContent.size >= 4 &&
                                entryContent[0] == 0x7F.toByte() &&
                                entryContent[1] == 'E'.code.toByte() &&
                                entryContent[2] == 'L'.code.toByte() &&
                                entryContent[3] == 'F'.code.toByte()
                            ) {
                                detectedElf = true
                            }
                            val cleanRel = entryName.removePrefix("./").removePrefix("data/data/com.termux/files/usr/").trimStart('/')
                            if (cleanRel.isNotEmpty() && !entryName.endsWith("/")) {
                                val dest = File(prefixDir, cleanRel)
                                dest.parentFile?.mkdirs()
                                dest.writeBytes(entryContent)
                                extractedEntries.add(dest.absolutePath)
                            }
                        }
                    } else {
                        extractedEntries.add("archive:$memberName (${memberBytes.size} B, compressed)")
                    }
                }
                pos = dataStart + memberSize + (memberSize % 2)
            }
            val pkgName = file.nameWithoutExtension.substringBefore('_').ifBlank { "local-deb" }
            val out = mutableListOf(
                "Selecting previously unselected package $pkgName.",
                "Unpacking $pkgName from ${file.name} (${extractedEntries.size} entries)..."
            )
            if (detectedElf) {
                out.add(
                    AnsiParser.yellow(
                        "Warning: Archive contains native ELF binaries. On Android targetSdk 36 SELinux blocks direct execve() from app_data_file; scripts/configs remain usable."
                    )
                )
            }
            out.add(AnsiParser.green("Processed ${file.name} into \$PREFIX."))
            PackageOpResult(out)
        }.getOrElse { err ->
            PackageOpResult(listOf(AnsiParser.red("dpkg: failed reading '${file.name}': ${err.message}")), 1)
        }
    }

    private fun readTarEntries(input: InputStream, onEntry: (String, ByteArray) -> Unit) {
        val header = ByteArray(512)
        while (true) {
            val read = readFully(input, header)
            if (read < 512 || header.all { it == 0.toByte() }) break
            val name = String(header, 0, 100).trimEnd('\u0000', ' ')
            val sizeOctal = String(header, 124, 12).trimEnd('\u0000', ' ')
            val size = sizeOctal.toLongOrNull(8)?.toInt() ?: 0
            val content = if (size > 0) {
                ByteArray(size).also { buf -> readFully(input, buf) }
            } else {
                ByteArray(0)
            }
            val pad = (512 - (size % 512)) % 512
            if (pad > 0) readFully(input, ByteArray(pad))
            if (name.isNotBlank()) onEntry(name, content)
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

    private fun writePackageShims(pkg: TermuxPackageInfo): List<String> {
        binDir.mkdirs()
        val created = mutableListOf<String>()
        val cmds = pkg.provides.ifEmpty { listOf(pkg.name) }
        cmds.forEach { cmd ->
            val shim = File(binDir, cmd)
            shim.writeText("#!/data/data/com.termux/files/usr/bin/sh\n# DeskDroid Termux Userspace Tool: $cmd (${pkg.version})\n")
            shim.setExecutable(true)
            created.add(shim.absolutePath)
        }
        val docDir = File(prefixDir, "share/doc/${pkg.name}").apply { mkdirs() }
        val docFile = File(docDir, "README")
        docFile.writeText("${pkg.name} ${pkg.version}\n${pkg.description}\n")
        created.add(docFile.absolutePath)
        return created
    }

    private fun pkgToJson(p: TermuxPackageInfo): JSONObject = JSONObject().apply {
        put("name", p.name)
        put("version", p.version)
        put("section", p.section)
        put("description", p.description)
        put("sizeKb", p.sizeKb)
        put("dependencies", JSONArray(p.dependencies))
        put("provides", JSONArray(p.provides))
        put("homepage", p.homepage)
        put("isCore", p.isCore)
        put("isInstalled", p.isInstalled)
        put("installedVersion", p.installedVersion ?: "")
        put("installedFiles", JSONArray(p.installedFiles))
    }

    private fun jsonToPkg(o: JSONObject): TermuxPackageInfo {
        fun jsonList(key: String): List<String> {
            val arr = o.optJSONArray(key) ?: return emptyList()
            return List(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() }
        }
        return TermuxPackageInfo(
            name = o.optString("name"),
            version = o.optString("version", "1.0"),
            section = o.optString("section", "utils"),
            description = o.optString("description"),
            sizeKb = o.optInt("sizeKb", 64),
            dependencies = jsonList("dependencies"),
            provides = jsonList("provides"),
            homepage = o.optString("homepage", "https://packages.termux.dev"),
            isCore = o.optBoolean("isCore", false),
            isInstalled = o.optBoolean("isInstalled", false),
            installedVersion = o.optString("installedVersion").ifBlank { null },
            installedFiles = jsonList("installedFiles")
        )
    }

    fun defaultCatalog(): List<TermuxPackageInfo> = listOf(
        TermuxPackageInfo("bash", "5.2.26", "shells", "GNU Bourne Again SHell compatible driver", 640, isCore = true, provides = listOf("bash", "sh")),
        TermuxPackageInfo("coreutils", "9.5", "utils", "GNU core file, shell and text utilities", 1420, isCore = true, provides = listOf("ls", "cat", "cp", "mv", "rm", "mkdir", "touch", "head", "tail", "wc", "sort", "uniq", "echo", "pwd", "env", "uname")),
        TermuxPackageInfo("apt", "2.7.14", "admin", "Front-end package manager for Termux", 980, isCore = true, provides = listOf("apt", "apt-get", "pkg")),
        TermuxPackageInfo("dpkg", "1.22.6", "admin", "Debian package maintenance system", 540, isCore = true, provides = listOf("dpkg", "dpkg-deb")),
        TermuxPackageInfo("termux-tools", "1.42.0", "utils", "Termux environment setup & DeskDroid bridge scripts", 112, isCore = true, provides = listOf("termux-setup-storage", "termux-info", "termux-open", "termux-open-url")),
        TermuxPackageInfo("termux-api", "0.59", "utils", "Hardware & OS bridge (clipboard, battery, toast, vibrate)", 180, dependencies = listOf("termux-tools"), provides = listOf("termux-clipboard-get", "termux-clipboard-set", "termux-toast", "termux-battery-status", "termux-vibrate")),
        TermuxPackageInfo("nano", "7.2", "editors", "Small, friendly interactive terminal text editor", 265, provides = listOf("nano")),
        TermuxPackageInfo("curl", "8.7.1", "net", "Command line tool for transferring data with URLs", 410, provides = listOf("curl")),
        TermuxPackageInfo("wget", "1.24.5", "net", "Non-interactive HTTP/HTTPS file downloader", 385, provides = listOf("wget")),
        TermuxPackageInfo("jq", "1.7.1", "utils", "Lightweight and flexible command-line JSON processor", 290, provides = listOf("jq")),
        TermuxPackageInfo("sqlite", "3.45.2", "database", "Real Android SQLite3 interactive database CLI", 510, provides = listOf("sqlite3")),
        TermuxPackageInfo("python", "3.12-mini", "interpreters", "Userspace Python-subset script runner & evaluator", 780, dependencies = listOf("coreutils"), provides = listOf("python", "python3", "pip")),
        TermuxPackageInfo("nodejs-mini", "20.11-mini", "interpreters", "Userspace JS expression & script helper", 620, provides = listOf("node", "js")),
        TermuxPackageInfo("neofetch", "7.1.0", "utils", "CLI system information tool with ASCII logo", 68, dependencies = listOf("bash"), provides = listOf("neofetch", "screenfetch")),
        TermuxPackageInfo("htop", "3.3.0", "admin", "Interactive process, CPU & memory monitor", 195, provides = listOf("htop", "top")),
        TermuxPackageInfo("tree", "2.1.1", "utils", "Recursive directory listing in colored tree format", 74, provides = listOf("tree")),
        TermuxPackageInfo("zip", "3.0", "utils", "Compress files into ZIP archives", 140, provides = listOf("zip")),
        TermuxPackageInfo("unzip", "6.0", "utils", "Decompress and inspect ZIP archives", 155, provides = listOf("unzip")),
        TermuxPackageInfo("tar", "1.35", "utils", "GNU tape archive utility (tar / tar.gz)", 340, provides = listOf("tar", "gzip", "gunzip")),
        TermuxPackageInfo("openssl-tool", "3.2.1", "security", "Cryptographic hashes, base64 & digest tools", 310, provides = listOf("sha256sum", "md5sum", "sha1sum", "base64")),
        TermuxPackageInfo("bc", "1.07.1", "math", "Arbitrary precision numeric processing language", 120, provides = listOf("bc", "expr")),
        TermuxPackageInfo("net-tools", "2.10", "net", "Network configuration & ping diagnostics", 210, provides = listOf("ip", "ifconfig", "ping", "netstat")),
        TermuxPackageInfo("grep", "3.11", "text", "GNU regular expression pattern matcher", 180, provides = listOf("grep", "egrep")),
        TermuxPackageInfo("findutils", "4.9.0", "utils", "Search directory hierarchies for files", 220, provides = listOf("find")),
        TermuxPackageInfo("cowsay", "3.04", "games", "Configurable talking ASCII cow", 32, provides = listOf("cowsay")),
        TermuxPackageInfo("figlet", "2.2.5", "text", "Display large ASCII text banners", 95, provides = listOf("figlet"))
    )
}
