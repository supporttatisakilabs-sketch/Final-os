package com.example.system.terminal

import android.content.Context
import android.os.Environment
import android.system.Os
import com.example.data.db.TermuxDatabaseStore
import com.example.model.TermuxExecutionKind
import com.example.model.TermuxPackageInfo
import com.example.model.TermuxRepoInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.tukaani.xz.XZInputStream
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.security.MessageDigest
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

class TermuxPackageManager(
    private val context: Context,
    val dbStore: TermuxDatabaseStore = TermuxDatabaseStore(context)
) {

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
    val tmpDir = File(prefixDir, "tmp")
    val bootstrapMarker = File(etcDir, ".bootstrap_ok")

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun getOkHttpClient(): OkHttpClient = httpClient

    fun isBootstrapped(): Boolean = bootstrapMarker.exists() && dbStore.getInstalledPackagesBlocking().isNotEmpty()

    suspend fun bootstrapIfNeeded(
        forceReset: Boolean = false,
        onProgress: (Float, String) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (!forceReset && isBootstrapped()) {
                ensureStorageMappings()
                dbStore.seedDefaultCatalogAndReposIfEmpty(defaultCatalog(), defaultRepos())
                onProgress(1f, "Termux prefix ready")
                return@runCatching
            }

            onProgress(0.15f, "Creating Linux \$PREFIX directory tree...")
            listOf(
                rootDir, prefixDir, binDir, etcDir, aptDir, aptListsDir,
                aptCacheDir, dpkgDir, File(dpkgDir, "info"), tmpDir,
                File(prefixDir, "share/doc"), homeDir, File(homeDir, "projects"), storageLinkDir
            ).forEach { it.mkdirs() }

            onProgress(0.35f, "Writing shell config (.bashrc, .profile, sources.list)...")
            val sourcesList = File(aptDir, "sources.list")
            sourcesList.writeText(
                "# DeskDroid Termux Repository\n" +
                    "deb https://packages.termux.org/apt/termux-main stable main\n"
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

            File(etcDir, "motd").writeText(
                "Welcome to Termux inside DeskDroid Windows Terminal!\n" +
                    "Home:    ~/home   Storage: ~/storage/shared -> /sdcard\n" +
                    "Help:    pkg update | pkg search <name> | pkg install <name>\n"
            )

            onProgress(0.55f, "Linking ~/storage to Android /sdcard...")
            ensureStorageMappings()

            onProgress(0.75f, "Seeding Room Database Termux package catalog & core tools...")
            val coreSeed = defaultCatalog().map { pkg ->
                if (pkg.isCore) {
                    val files = writePackageShims(pkg)
                    pkg.copy(isInstalled = true, installedVersion = pkg.version, installedFiles = files)
                } else {
                    pkg
                }
            }
            dbStore.seedDefaultCatalogAndReposIfEmpty(coreSeed, defaultRepos())
            if (forceReset) {
                dbStore.upsertPackages(coreSeed.filter { it.isCore })
            }

            onProgress(0.95f, "Finalizing Room-backed bootstrap...")
            bootstrapMarker.writeText("version=0.118.0-deskdroid-room\ncreated=${System.currentTimeMillis()}\n")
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
            trimmed.startsWith("/data/data/com.termux/files/home/") ->
                File(homeDir, trimmed.removePrefix("/data/data/com.termux/files/home/")).absolutePath
            trimmed == "/data/data/com.termux/files/home" -> homeDir.absolutePath
            trimmed.startsWith("/data/data/com.termux/files/usr/") ->
                File(prefixDir, trimmed.removePrefix("/data/data/com.termux/files/usr/")).absolutePath
            trimmed.startsWith("/") -> trimmed
            else -> File(currentCwd, trimmed).absolutePath
        }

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

    suspend fun getLastSyncedLabel(): String {
        val repos = dbStore.getRepos()
        val lastTs = repos.maxOfOrNull { it.lastSyncedAt } ?: 0L
        if (lastTs <= 0L) return "Cached catalog (Room)"
        return SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(lastTs))
    }

    fun getLastSyncedLabelBlocking(): String {
        val stamp = File(aptListsDir, ".last_sync")
        if (!stamp.exists()) return "Cached catalog (Room)"
        val ts = stamp.readText().trim().toLongOrNull() ?: return "Cached catalog (Room)"
        return SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(ts))
    }

    fun loadCatalog(): List<TermuxPackageInfo> = dbStore.getAllPackagesBlocking()

    fun isCommandAvailable(cmd: String): Boolean {
        val installed = dbStore.getInstalledPackagesBlocking()
        return installed.any { cmd == it.name || cmd in it.provides } ||
            File(binDir, cmd).exists()
    }

    suspend fun handlePkgOrAptCommand(
        tool: String,
        args: List<String>,
        assumeYesFlag: Boolean = false,
        nativeRootfsActive: Boolean = false
    ): PackageOpResult = withContext(Dispatchers.IO) {
        if (args.isEmpty()) {
            return@withContext PackageOpResult(
                lines = listOf(
                    AnsiParser.bold("Usage: $tool <command> [options] [package...]"),
                    "  update                  Sync live Termux package index into Room DB",
                    "  upgrade                 Upgrade all installed packages",
                    "  install <pkg...>        Install packages into \$PREFIX (Room + .deb)",
                    "  reinstall <pkg...>      Reinstall existing packages",
                    "  uninstall|remove <pkg>  Remove installed package",
                    "  search <query>          Search Room package catalog",
                    "  show <pkg>              Display package metadata & compatibility",
                    "  list-installed          List installed packages",
                    "  list-all                List catalog packages (Room)",
                    "  clean | autoclean       Clear downloaded .deb cache"
                )
            )
        }

        val sub = args[0].lowercase()
        val yes = assumeYesFlag || args.any { it == "-y" || it == "--yes" }
        val filteredArgs = args.drop(1).filterNot { it == "-y" || it == "--yes" || it == "-q" }

        when (sub) {
            "update" -> syncRepositories()
            "upgrade", "full-upgrade", "dist-upgrade" -> upgradeAll(yes, nativeRootfsActive)
            "search" -> searchPackages(filteredArgs.joinToString(" "))
            "show", "info" -> showPackage(filteredArgs.firstOrNull().orEmpty())
            "install", "add" -> {
                if (filteredArgs.isEmpty()) {
                    PackageOpResult(listOf(AnsiParser.red("E: Must specify at least one package to install.")), 1)
                } else if (filteredArgs.first().endsWith(".deb")) {
                    installDebArchive(filteredArgs.first(), nativeRootfsActive)
                } else {
                    installPackages(filteredArgs, yes, forceReinstall = false, nativeRootfsActive = nativeRootfsActive)
                }
            }
            "reinstall" -> installPackages(filteredArgs, yes = true, forceReinstall = true, nativeRootfsActive = nativeRootfsActive)
            "uninstall", "remove", "purge", "delete" -> {
                if (filteredArgs.isEmpty()) {
                    PackageOpResult(listOf(AnsiParser.red("E: Must specify package name to remove.")), 1)
                } else {
                    removePackages(filteredArgs)
                }
            }
            "list-installed" -> {
                val installed = dbStore.getInstalledPackages()
                val out = mutableListOf(AnsiParser.dim("Listing from Room DB... Done (${installed.size} installed)"))
                installed.forEach {
                    val modeTag = "[${it.executionKind.badgeLabel}]"
                    out.add("${AnsiParser.green(it.name)}/stable,now ${it.installedVersion ?: it.version} $modeTag [installed]")
                }
                PackageOpResult(out)
            }
            "list-all", "list" -> {
                val all = dbStore.getAllPackages()
                val shown = all.take(250)
                val out = mutableListOf(AnsiParser.dim("Listing from Room DB... (${all.size} total packages; showing ${shown.size})"))
                shown.forEach {
                    val tag = if (it.isInstalled) AnsiParser.green("[installed]") else AnsiParser.dim("[${it.executionKind.badgeLabel}]")
                    out.add("${AnsiParser.cyan(it.name)}/stable ${it.version} $tag - ${it.description}")
                }
                if (all.size > shown.size) {
                    out.add(AnsiParser.dim("... ${all.size - shown.size} more packages in Room DB. Use 'pkg search <keyword>' to filter."))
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

    suspend fun handleDpkgCommand(
        args: List<String>,
        resolvePath: (String) -> File,
        nativeRootfsActive: Boolean = false
    ): PackageOpResult = withContext(Dispatchers.IO) {
        if (args.isEmpty()) {
            return@withContext PackageOpResult(
                listOf("Usage: dpkg -l | -L <pkg> | -s <pkg> | -i <file.deb> | -r <pkg>")
            )
        }
        when (args[0]) {
            "-l", "--list" -> {
                val installed = dbStore.getInstalledPackages()
                val out = mutableListOf(
                    "Desired=Unknown/Install/Remove/Purge/Hold",
                    "| Status=Not/Inst/Conf-files/Unpacked/halF-conf/Half-inst",
                    "||/ Name                 Version          Mode             Description",
                    "+++-====================-================-================-==============================="
                )
                installed.forEach {
                    out.add(
                        String.format(
                            Locale.US,
                            "ii  %-20s %-16s %-16s %s",
                            it.name.take(20),
                            (it.installedVersion ?: it.version).take(16),
                            it.executionKind.badgeLabel.take(16),
                            it.description.take(36)
                        )
                    )
                }
                PackageOpResult(out)
            }
            "-L", "--listfiles" -> {
                val name = args.getOrNull(1).orEmpty()
                val pkg = dbStore.getPackage(name)?.takeIf { it.isInstalled }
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
                    installDebArchive(file.absolutePath, nativeRootfsActive)
                }
            }
            "-r", "--remove" -> removePackages(args.drop(1))
            else -> PackageOpResult(listOf(AnsiParser.red("dpkg: unknown option '${args[0]}'")), 1)
        }
    }

    suspend fun syncRepositories(): PackageOpResult = withContext(Dispatchers.IO) {
        val out = mutableListOf<String>()
        val arch = termuxArch()
        val mirrors = listOf(
            "https://packages.termux.org/apt/termux-main",
            "https://packages.termux.dev/apt/termux-main"
        )
        var syncedCount = 0
        var activeMirror = mirrors.first()
        var syncError: String? = null

        for (mirror in mirrors) {
            val releaseUrl = "$mirror/dists/stable/Release"
            out.add("${AnsiParser.cyan("Get:1")} $releaseUrl")
            val releaseOk = runCatching {
                val req = Request.Builder().url(releaseUrl).header("User-Agent", "DeskDroid-Termux-APT/2.0").build()
                httpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val txt = resp.body?.string().orEmpty()
                        if (txt.isNotBlank()) {
                            File(aptListsDir, "termux-main_dists_stable_Release").writeText(txt)
                        }
                        true
                    } else {
                        false
                    }
                }
            }.getOrDefault(false)

            if (!releaseOk) continue

            val indexCandidates = listOf(
                "$mirror/dists/stable/main/binary-$arch/Packages.gz" to "gz",
                "$mirror/dists/stable/main/binary-$arch/Packages.xz" to "xz",
                "$mirror/dists/stable/main/binary-all/Packages.gz" to "gz"
            )
            val parsedPackages = linkedMapOf<String, TermuxPackageInfo>()
            for ((idxUrl, fmt) in indexCandidates) {
                out.add("${AnsiParser.cyan("Get")} $idxUrl")
                val fetched = runCatching {
                    val req = Request.Builder().url(idxUrl).header("User-Agent", "DeskDroid-Termux-APT/2.0").build()
                    httpClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) return@use emptyList<TermuxPackageInfo>()
                        val rawStream = resp.body?.byteStream() ?: return@use emptyList<TermuxPackageInfo>()
                        val decompressed: InputStream = when (fmt) {
                            "gz" -> GZIPInputStream(rawStream)
                            "xz" -> XZInputStream(rawStream)
                            else -> rawStream
                        }
                        decompressed.use { parsePackagesIndexStream(it, mirror) }
                    }
                }.onFailure { err ->
                    syncError = err.message
                }.getOrDefault(emptyList())

                if (fetched.isNotEmpty()) {
                    fetched.forEach { parsedPackages[it.name] = it }
                    if (idxUrl.contains("binary-$arch")) break
                }
            }

            if (parsedPackages.isNotEmpty()) {
                activeMirror = mirror
                val now = System.currentTimeMillis()
                dbStore.syncCatalogPreservingInstalled(
                    remotePackages = parsedPackages.values.toList(),
                    fallbackDefaults = defaultCatalog(),
                    repoInfo = TermuxRepoInfo(
                        id = "termux-main",
                        url = mirror,
                        distribution = "stable",
                        component = "main",
                        enabled = true,
                        lastSyncedAt = now,
                        packageCount = parsedPackages.size
                    )
                )
                File(aptListsDir, ".last_sync").writeText(now.toString())
                syncedCount = parsedPackages.size
                break
            }
        }

        if (syncedCount > 0) {
            out.add("${AnsiParser.green("Hit:")} $activeMirror stable/main ($arch) — indexed $syncedCount live packages into Room DB")
        } else {
            dbStore.seedDefaultCatalogAndReposIfEmpty(defaultCatalog(), defaultRepos())
            out.add(
                AnsiParser.yellow(
                    "Network mirror unreachable (${syncError ?: "offline"}) — using Room DB cached catalog (${dbStore.getAllPackages().size} packages)."
                )
            )
        }
        out.add("Reading package lists... Done")
        out.add("Building dependency tree... Done")
        val all = dbStore.getAllPackages()
        val upgradeable = all.count { it.isInstalled && it.installedVersion != it.version }
        out.add(
            if (upgradeable > 0) "$upgradeable package(s) can be upgraded. Run 'pkg upgrade' to see them."
            else "All packages are up to date (${all.size} packages indexed in Room)."
        )
        PackageOpResult(out)
    }

    private suspend fun upgradeAll(yes: Boolean, nativeRootfsActive: Boolean): PackageOpResult {
        val outdated = dbStore.getInstalledPackages().filter { it.installedVersion != it.version }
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
        return installPackages(outdated.map { it.name }, yes, forceReinstall = true, nativeRootfsActive = nativeRootfsActive)
    }

    private suspend fun searchPackages(query: String): PackageOpResult {
        val matches = dbStore.searchPackages(query, limit = 120)
        if (matches.isEmpty()) {
            return PackageOpResult(listOf("Sorting... Done", "Full Text Search... Done", "(no matching packages for '$query')"))
        }
        val out = mutableListOf(AnsiParser.dim("Sorting (Room DB)... Done"), AnsiParser.dim("Showing ${matches.size} match(es)"))
        matches.forEach { pkg ->
            val inst = if (pkg.isInstalled) AnsiParser.green(" [installed]") else ""
            val kind = AnsiParser.dim(" [${pkg.executionKind.badgeLabel}]")
            out.add("${AnsiParser.green(pkg.name)}/stable ${pkg.version}$inst$kind")
            out.add("  ${pkg.description}")
        }
        return PackageOpResult(out)
    }

    private suspend fun showPackage(name: String): PackageOpResult {
        val pkg = dbStore.getPackage(name)
            ?: return PackageOpResult(listOf(AnsiParser.red("N: Unable to locate package '$name'")), 1)
        return PackageOpResult(
            listOf(
                "Package: ${AnsiParser.bold(pkg.name)}",
                "Version: ${pkg.version}",
                "Section: ${pkg.section}",
                "Execution Mode: ${pkg.executionKind.badgeLabel}",
                "Download-Size: ${pkg.sizeKb} kB",
                "Installed-Size: ${pkg.installedSizeKb} kB",
                "Depends: ${pkg.dependencies.ifEmpty { listOf("none") }.joinToString(", ")}",
                "Provides: ${pkg.provides.ifEmpty { listOf(pkg.name) }.joinToString(", ")}",
                "Filename: ${pkg.filenameUrl.ifBlank { "built-in" }}",
                "Homepage: ${pkg.homepage}",
                "Status: ${if (pkg.isInstalled) AnsiParser.green("install ok installed") else "not-installed"}",
                "Description: ${pkg.description}"
            )
        )
    }

    private suspend fun installPackages(
        requested: List<String>,
        yes: Boolean,
        forceReinstall: Boolean = false,
        nativeRootfsActive: Boolean = false
    ): PackageOpResult {
        val catalog = dbStore.getAllPackages().associateBy { it.name }
        val missing = requested.filter { it !in catalog }
        if (missing.isNotEmpty()) {
            return PackageOpResult(
                lines = listOf(
                    "Reading package lists... Done",
                    "Building dependency tree... Done",
                    AnsiParser.red("E: Unable to locate package ${missing.joinToString(", ")}"),
                    AnsiParser.dim("Tip: run 'pkg update' to fetch 2,500+ live packages into Room DB, or 'pkg search <keyword>'.")
                ),
                exitCode = 1
            )
        }

        val toInstallOrder = linkedSetOf<TermuxPackageInfo>()
        val visited = mutableSetOf<String>()
        fun collect(name: String) {
            if (!visited.add(name)) return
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
                "Need to get $totalKb kB of archives."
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

        val repoBase = dbStore.getRepos().firstOrNull { it.enabled }?.url?.trimEnd('/') ?: "https://packages.termux.org/apt/termux-main"
        val installedEntities = mutableListOf<TermuxPackageInfo>()
        var needsNativeRootfsWarning = false

        toInstallOrder.forEachIndexed { idx, pkg ->
            val files = mutableListOf<String>()
            var resolvedKind = pkg.executionKind

            if (pkg.filenameUrl.isNotBlank()) {
                val debUrl = "$repoBase/${pkg.filenameUrl.trimStart('/')}"
                val debName = pkg.filenameUrl.substringAfterLast('/')
                val cacheFile = File(aptCacheDir, debName)
                out.add("${AnsiParser.cyan("Get:${idx + 1}")} $debUrl [${pkg.sizeKb} kB]")
                val downloadOk = runCatching {
                    val req = Request.Builder().url(debUrl).header("User-Agent", "DeskDroid-Termux-APT/2.0").build()
                    httpClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) return@runCatching false
                        val bytes = resp.body?.bytes() ?: return@runCatching false
                        if (pkg.sha256.isNotBlank()) {
                            val digest = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
                            if (!digest.equals(pkg.sha256, ignoreCase = true)) {
                                error("SHA-256 mismatch for ${pkg.name}")
                            }
                        }
                        cacheFile.parentFile?.mkdirs()
                        cacheFile.writeBytes(bytes)
                        val destUsr = if (nativeRootfsActive) File(rootDir, "usr") else prefixDir
                        val (extracted, hasElf) = TermuxNativeRuntime.extractDebIntoUsr(bytes, destUsr)
                        files.addAll(extracted)
                        if (hasElf && !nativeRootfsActive && pkg.executionKind != TermuxExecutionKind.BUILTIN_ENGINE && pkg.executionKind != TermuxExecutionKind.HYBRID) {
                            resolvedKind = TermuxExecutionKind.ELF_REQUIRES_PROOT
                            needsNativeRootfsWarning = true
                        } else if (nativeRootfsActive && hasElf) {
                            resolvedKind = if (pkg.executionKind == TermuxExecutionKind.BUILTIN_ENGINE) TermuxExecutionKind.HYBRID else TermuxExecutionKind.NATIVE_PROOT
                        }
                        true
                    }
                }.getOrElse { err ->
                    out.add(AnsiParser.yellow("  Warning: could not fetch remote .deb (${err.message}); using built-in/shim fallback if available."))
                    false
                }
                if (!downloadOk && pkg.name in defaultCatalog().map { it.name }) {
                    files.addAll(writePackageShims(pkg))
                }
            } else {
                out.add("${AnsiParser.cyan("Get:${idx + 1}")} deskdroid-engine/stable ${pkg.name} ${pkg.version} [${pkg.sizeKb} kB]")
                files.addAll(writePackageShims(pkg))
            }

            if (files.isEmpty() && pkg.name in defaultCatalog().map { it.name }) {
                files.addAll(writePackageShims(pkg))
            }

            installedEntities.add(
                pkg.copy(
                    isInstalled = true,
                    installedVersion = pkg.version,
                    executionKind = resolvedKind,
                    installedFiles = files
                )
            )
            out.add("Setting up ${AnsiParser.green(pkg.name)} (${pkg.version}) [${resolvedKind.badgeLabel}] ...")
        }

        dbStore.upsertPackages(installedEntities)
        if (needsNativeRootfsWarning) {
            out.add(
                AnsiParser.yellow(
                    "Note: Native ARM64 ELF binaries were unpacked, but Native PRoot Rootfs is not enabled yet. Tap 'Enable Native PRoot' in the Packages drawer to run raw ELF tools."
                )
            )
        }
        out.add(AnsiParser.green("Done! Installed ${installedEntities.size} package(s) into Room DB & \$PREFIX."))
        return PackageOpResult(out)
    }

    private suspend fun removePackages(names: List<String>): PackageOpResult {
        val out = mutableListOf("Reading package lists... Done")
        var removedCount = 0
        val updated = mutableListOf<TermuxPackageInfo>()
        names.forEach { name ->
            val pkg = dbStore.getPackage(name)
            if (pkg == null || !pkg.isInstalled) {
                out.add(AnsiParser.yellow("Package '$name' is not installed, so not removed."))
            } else if (pkg.isCore) {
                out.add(AnsiParser.red("E: Refusing to remove essential core package '$name'."))
            } else {
                pkg.installedFiles.forEach { path -> runCatching { File(path).delete() } }
                pkg.provides.forEach { cmd -> runCatching { File(binDir, cmd).delete() } }
                updated.add(pkg.copy(isInstalled = false, installedVersion = null, installedFiles = emptyList()))
                removedCount++
                out.add("Removing ${AnsiParser.yellow(name)} (${pkg.installedVersion ?: pkg.version}) ...")
            }
        }
        if (updated.isNotEmpty()) dbStore.upsertPackages(updated)
        if (removedCount > 0) out.add(AnsiParser.green("Removed $removedCount package(s) and updated Room DB."))
        return PackageOpResult(out)
    }

    private suspend fun installDebArchive(debPath: String, nativeRootfsActive: Boolean = false): PackageOpResult {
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
            val destUsr = if (nativeRootfsActive) File(rootDir, "usr") else prefixDir
            val (extractedEntries, detectedElf) = TermuxNativeRuntime.extractDebIntoUsr(bytes, destUsr)
            val pkgName = file.nameWithoutExtension.substringBefore('_').ifBlank { "local-deb" }
            val kind = when {
                detectedElf && nativeRootfsActive -> TermuxExecutionKind.NATIVE_PROOT
                detectedElf -> TermuxExecutionKind.ELF_REQUIRES_PROOT
                else -> TermuxExecutionKind.BUILTIN_ENGINE
            }
            val existing = dbStore.getPackage(pkgName)
            dbStore.upsertPackage(
                (existing ?: TermuxPackageInfo(
                    name = pkgName,
                    version = "local",
                    section = "local",
                    description = "Installed from ${file.name}",
                    sizeKb = (bytes.size / 1024).coerceAtLeast(1)
                )).copy(
                    isInstalled = true,
                    installedVersion = "local",
                    executionKind = kind,
                    installedFiles = extractedEntries
                )
            )
            val out = mutableListOf(
                "Selecting previously unselected package $pkgName.",
                "Unpacking $pkgName from ${file.name} (${extractedEntries.size} entries)..."
            )
            if (detectedElf && !nativeRootfsActive) {
                out.add(
                    AnsiParser.yellow(
                        "Archive contains native ELF binaries. Enable 'Native PRoot Rootfs' in Packages Drawer to execute them via proot."
                    )
                )
            }
            out.add(AnsiParser.green("Processed ${file.name} into \$PREFIX & Room DB."))
            PackageOpResult(out)
        }.getOrElse { err ->
            PackageOpResult(listOf(AnsiParser.red("dpkg: failed reading '${file.name}': ${err.message}")), 1)
        }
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

    fun parsePackagesIndexStream(input: InputStream, repoBaseUrl: String): List<TermuxPackageInfo> {
        val list = mutableListOf<TermuxPackageInfo>()
        val reader = BufferedReader(InputStreamReader(input, Charsets.UTF_8))
        val sb = StringBuilder()
        while (true) {
            val line = reader.readLine()
            if (line == null || line.isBlank()) {
                if (sb.isNotEmpty()) {
                    stanzaToPackage(sb.toString(), repoBaseUrl)?.let { list.add(it) }
                    sb.clear()
                }
                if (line == null) break
            } else {
                sb.appendLine(line)
            }
        }
        return list
    }

    private fun stanzaToPackage(stanza: String, repoBaseUrl: String): TermuxPackageInfo? {
        val fields = TermuxNativeRuntime.parseDebianStanza(stanza)
        val name = fields["Package"]?.takeIf { it.isNotBlank() } ?: return null
        val version = fields["Version"] ?: "1.0"
        val section = fields["Section"] ?: "misc"
        val desc = fields["Description"]?.lines()?.firstOrNull().orEmpty()
        val sizeKb = ((fields["Size"]?.toLongOrNull() ?: 65536L) / 1024L).toInt().coerceAtLeast(1)
        val instSizeKb = fields["Installed-Size"]?.toIntOrNull() ?: (sizeKb * 2)
        val deps = fields["Depends"]
            ?.split(',')
            ?.map { it.trim().substringBefore(' ').substringBefore('|').trim() }
            ?.filter { it.isNotBlank() }
            .orEmpty()
        val provides = fields["Provides"]
            ?.split(',')
            ?.map { it.trim().substringBefore(' ') }
            ?.filter { it.isNotBlank() }
            .orEmpty()
        val filename = fields["Filename"].orEmpty()
        val sha256 = fields["SHA256"].orEmpty()
        val homepage = fields["Homepage"] ?: repoBaseUrl
        val archField = fields["Architecture"].orEmpty()
        val execKind = if (archField == "all") TermuxExecutionKind.NATIVE_PROOT else TermuxExecutionKind.ELF_REQUIRES_PROOT

        return TermuxPackageInfo(
            name = name,
            version = version,
            section = section,
            description = desc,
            sizeKb = sizeKb,
            installedSizeKb = instSizeKb,
            dependencies = deps,
            provides = provides,
            filenameUrl = filename,
            sha256 = sha256,
            homepage = homepage,
            executionKind = execKind
        )
    }

    private fun termuxArch(): String {
        val abi = android.os.Build.SUPPORTED_ABIS.firstOrNull().orEmpty()
        return when {
            abi.contains("arm64") || abi.contains("aarch64") -> "aarch64"
            abi.contains("armeabi") -> "arm"
            abi.contains("x86_64") -> "x86_64"
            abi.contains("x86") -> "i686"
            else -> "aarch64"
        }
    }

    fun defaultRepos(): List<TermuxRepoInfo> = listOf(
        TermuxRepoInfo(
            id = "termux-main",
            url = "https://packages.termux.org/apt/termux-main",
            distribution = "stable",
            component = "main",
            enabled = true,
            lastSyncedAt = 0L,
            packageCount = defaultCatalog().size
        )
    )

    fun defaultCatalog(): List<TermuxPackageInfo> = listOf(
        TermuxPackageInfo("bash", "5.2.26", "shells", "GNU Bourne Again SHell compatible driver", 640, isCore = true, provides = listOf("bash", "sh"), executionKind = TermuxExecutionKind.HYBRID),
        TermuxPackageInfo("coreutils", "9.5", "utils", "GNU core file, shell and text utilities", 1420, isCore = true, provides = listOf("ls", "cat", "cp", "mv", "rm", "mkdir", "touch", "head", "tail", "wc", "sort", "uniq", "echo", "pwd", "env", "uname", "cut", "tr", "printf", "stat", "du", "df", "sleep"), executionKind = TermuxExecutionKind.HYBRID),
        TermuxPackageInfo("apt", "2.7.14", "admin", "Front-end package manager for Termux (Room + live APT)", 980, isCore = true, provides = listOf("apt", "apt-get", "pkg"), executionKind = TermuxExecutionKind.HYBRID),
        TermuxPackageInfo("dpkg", "1.22.6", "admin", "Debian package maintenance system (.deb xz/gz)", 540, isCore = true, provides = listOf("dpkg", "dpkg-deb"), executionKind = TermuxExecutionKind.HYBRID),
        TermuxPackageInfo("termux-tools", "1.42.0", "utils", "Termux environment setup & DeskDroid bridge scripts", 112, isCore = true, provides = listOf("termux-setup-storage", "termux-info", "termux-open", "termux-open-url"), executionKind = TermuxExecutionKind.BUILTIN_ENGINE),
        TermuxPackageInfo("termux-api", "0.59", "utils", "Hardware & OS bridge (battery, clipboard, toast, vibrate, location, camera, tts, wifi, volume)", 180, dependencies = listOf("termux-tools"), provides = listOf("termux-clipboard-get", "termux-clipboard-set", "termux-toast", "termux-battery-status", "termux-vibrate", "termux-notification", "termux-location", "termux-camera-info", "termux-wifi-connectioninfo", "termux-tts-speak", "termux-volume"), executionKind = TermuxExecutionKind.BUILTIN_ENGINE),
        TermuxPackageInfo("nano", "7.2", "editors", "Small, friendly interactive terminal text editor", 265, provides = listOf("nano"), executionKind = TermuxExecutionKind.HYBRID),
        TermuxPackageInfo("curl", "8.7.1", "net", "Command line tool for transferring data with URLs", 410, provides = listOf("curl"), executionKind = TermuxExecutionKind.HYBRID),
        TermuxPackageInfo("wget", "1.24.5", "net", "Non-interactive HTTP/HTTPS file downloader", 385, provides = listOf("wget"), executionKind = TermuxExecutionKind.HYBRID),
        TermuxPackageInfo("jq", "1.7.1", "utils", "Lightweight and flexible command-line JSON processor", 290, provides = listOf("jq"), executionKind = TermuxExecutionKind.HYBRID),
        TermuxPackageInfo("sqlite", "3.45.2", "database", "Real Android SQLite3 interactive database CLI", 510, provides = listOf("sqlite3"), executionKind = TermuxExecutionKind.HYBRID),
        TermuxPackageInfo("python", "3.12.4", "interpreters", "Python 3 interpreter & pip (AST engine + PRoot CPython)", 780, dependencies = listOf("coreutils"), provides = listOf("python", "python3", "pip"), executionKind = TermuxExecutionKind.HYBRID),
        TermuxPackageInfo("nodejs", "20.15.0", "interpreters", "JavaScript V8 runtime & script runner", 620, provides = listOf("node", "js"), executionKind = TermuxExecutionKind.HYBRID),
        TermuxPackageInfo("git", "2.45.2", "vcs", "Distributed version control system (HTTPS clone/commit/log/diff)", 920, provides = listOf("git"), executionKind = TermuxExecutionKind.HYBRID),
        TermuxPackageInfo("sed", "4.9", "text", "GNU stream editor for filtering and transforming text", 145, provides = listOf("sed"), executionKind = TermuxExecutionKind.HYBRID),
        TermuxPackageInfo("gawk", "5.3.0", "text", "Pattern scanning and text processing language (awk)", 310, provides = listOf("awk", "gawk"), executionKind = TermuxExecutionKind.HYBRID),
        TermuxPackageInfo("findutils", "4.9.0", "utils", "Search directory hierarchies (find, xargs)", 220, provides = listOf("find", "xargs"), executionKind = TermuxExecutionKind.HYBRID),
        TermuxPackageInfo("neofetch", "7.1.0", "utils", "CLI system information tool with ASCII logo", 68, dependencies = listOf("bash"), provides = listOf("neofetch", "screenfetch"), executionKind = TermuxExecutionKind.BUILTIN_ENGINE),
        TermuxPackageInfo("htop", "3.3.0", "admin", "System CPU & memory telemetry summary", 195, provides = listOf("htop", "top"), executionKind = TermuxExecutionKind.HYBRID),
        TermuxPackageInfo("tree", "2.1.1", "utils", "Recursive directory listing in colored tree format", 74, provides = listOf("tree"), executionKind = TermuxExecutionKind.HYBRID),
        TermuxPackageInfo("zip", "3.0", "utils", "Compress files into ZIP archives", 140, provides = listOf("zip"), executionKind = TermuxExecutionKind.HYBRID),
        TermuxPackageInfo("unzip", "6.0", "utils", "Decompress and inspect ZIP archives", 155, provides = listOf("unzip"), executionKind = TermuxExecutionKind.HYBRID),
        TermuxPackageInfo("tar", "1.35", "utils", "GNU tape archive utility (tar / tar.gz / tar.xz)", 340, provides = listOf("tar", "gzip", "gunzip"), executionKind = TermuxExecutionKind.HYBRID),
        TermuxPackageInfo("openssl-tool", "3.2.1", "security", "Cryptographic hashes, base64 & digest tools", 310, provides = listOf("sha256sum", "md5sum", "sha1sum", "base64"), executionKind = TermuxExecutionKind.HYBRID),
        TermuxPackageInfo("bc", "1.07.1", "math", "Arbitrary precision numeric processing language", 120, provides = listOf("bc", "expr"), executionKind = TermuxExecutionKind.HYBRID),
        TermuxPackageInfo("net-tools", "2.10", "net", "Network configuration & ping diagnostics", 210, provides = listOf("ip", "ifconfig", "ping", "netstat"), executionKind = TermuxExecutionKind.HYBRID),
        TermuxPackageInfo("grep", "3.11", "text", "GNU regular expression pattern matcher", 180, provides = listOf("grep", "egrep"), executionKind = TermuxExecutionKind.HYBRID),
        TermuxPackageInfo("cowsay", "3.04", "games", "Configurable talking ASCII cow", 32, provides = listOf("cowsay"), executionKind = TermuxExecutionKind.BUILTIN_ENGINE),
        TermuxPackageInfo("figlet", "2.2.5", "text", "Display large ASCII text banners", 95, provides = listOf("figlet"), executionKind = TermuxExecutionKind.BUILTIN_ENGINE)
    )
}
