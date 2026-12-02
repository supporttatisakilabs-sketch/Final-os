package com.example.system.terminal

import okhttp3.Request
import java.io.ByteArrayInputStream
import java.io.File
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipInputStream

class GitLiteClient(private val pkgManager: TermuxPackageManager) {

    fun execute(
        args: List<String>,
        cwd: File,
        resolvePath: (String) -> File
    ): ToolOutput {
        val sub = args.firstOrNull()?.lowercase().orEmpty()
        if (sub.isEmpty() || sub == "--help" || sub == "-h") {
            return ToolOutput(
                listOf(
                    "usage: git <command> [<args>]",
                    "  init                 Create an empty Git repository",
                    "  clone <https-url>    Clone public HTTPS repository (GitHub zipball)",
                    "  status               Show working tree status",
                    "  add <file|.>         Add file contents to staging index",
                    "  commit -m <msg>      Record changes to the repository",
                    "  log [-n N]           Show commit logs",
                    "  branch [name]        List or create branches",
                    "  checkout [-b] <ref>  Switch branches",
                    "  diff                 Show changes between working tree and index"
                )
            )
        }
        return when (sub) {
            "--version" -> ToolOutput(listOf("git version 2.45.2 (DeskDroid Userspace)"))
            "init" -> gitInit(args.drop(1), cwd, resolvePath)
            "clone" -> gitClone(args.drop(1), cwd, resolvePath)
            "status" -> gitStatus(cwd)
            "add" -> gitAdd(args.drop(1), cwd, resolvePath)
            "commit" -> gitCommit(args.drop(1), cwd)
            "log" -> gitLog(args.drop(1), cwd)
            "branch" -> gitBranch(args.drop(1), cwd)
            "checkout" -> gitCheckout(args.drop(1), cwd)
            "diff" -> gitDiff(cwd)
            "remote" -> gitRemote(args.drop(1), cwd)
            else -> ToolOutput(listOf(AnsiParser.red("git: '$sub' is not a git command. See 'git --help'.")), 1)
        }
    }

    private fun findGitRoot(start: File): File? {
        var cur: File? = start
        while (cur != null) {
            if (File(cur, ".git").isDirectory) return cur
            cur = cur.parentFile
        }
        return null
    }

    private fun gitInit(args: List<String>, cwd: File, resolvePath: (String) -> File): ToolOutput {
        val target = args.firstOrNull { !it.startsWith("-") }?.let { resolvePath(it) } ?: cwd
        target.mkdirs()
        val gitDir = File(target, ".git")
        val existed = gitDir.exists()
        File(gitDir, "objects").mkdirs()
        File(gitDir, "refs/heads").mkdirs()
        File(gitDir, "HEAD").writeText("ref: refs/heads/main\n")
        if (!File(gitDir, "config").exists()) {
            File(gitDir, "config").writeText("[core]\n\trepositoryformatversion = 0\n\tbare = false\n")
        }
        if (!File(gitDir, "index").exists()) File(gitDir, "index").writeText("")
        return ToolOutput(
            listOf(
                if (existed) "Reinitialized existing Git repository in ${gitDir.absolutePath}/"
                else AnsiParser.green("Initialized empty Git repository in ${gitDir.absolutePath}/")
            )
        )
    }

    private fun gitClone(args: List<String>, cwd: File, resolvePath: (String) -> File): ToolOutput {
        val url = args.firstOrNull { !it.startsWith("-") }
            ?: return ToolOutput(listOf("Usage: git clone <https://github.com/owner/repo[.git]> [dir]"), 1)
        val cleanUrl = url.trimEnd('/').removeSuffix(".git")
        val repoName = args.getOrNull(1) ?: cleanUrl.substringAfterLast('/').ifBlank { "repo" }
        val destDir = resolvePath(repoName)
        if (destDir.exists() && destDir.listFiles()?.isNotEmpty() == true) {
            return ToolOutput(listOf(AnsiParser.red("fatal: destination path '$repoName' already exists and is not empty.")), 128)
        }
        val zipUrl = when {
            cleanUrl.contains("github.com") -> "$cleanUrl/archive/HEAD.zip"
            cleanUrl.endsWith(".zip") -> cleanUrl
            else -> "$cleanUrl/archive/HEAD.zip"
        }
        return runCatching {
            val req = Request.Builder().url(zipUrl).header("User-Agent", "git/2.45.2 (DeskDroid)").build()
            pkgManager.getOkHttpClient().newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@runCatching ToolOutput(listOf(AnsiParser.red("fatal: unable to access '$url': HTTP ${resp.code}")), 128)
                }
                val bytes = resp.body?.bytes() ?: error("Empty archive")
                destDir.mkdirs()
                var fileCount = 0
                ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        val stripped = entry.name.substringAfter('/')
                        if (stripped.isNotEmpty() && !stripped.contains("..")) {
                            val outFile = File(destDir, stripped)
                            if (entry.isDirectory) {
                                outFile.mkdirs()
                            } else {
                                outFile.parentFile?.mkdirs()
                                outFile.writeBytes(zis.readBytes())
                                fileCount++
                            }
                        }
                        entry = zis.nextEntry
                    }
                }
                gitInit(listOf(destDir.absolutePath), cwd, resolvePath)
                val gitDir = File(destDir, ".git")
                File(gitDir, "config").appendText("\n[remote \"origin\"]\n\turl = $url\n")
                gitAdd(listOf("."), destDir) { File(destDir, it) }
                gitCommit(listOf("-m", "Cloned from $url"), destDir)
                ToolOutput(
                    listOf(
                        "Cloning into '$repoName'...",
                        "Receiving objects: 100% ($fileCount files), ${bytes.size / 1024} KiB, done.",
                        AnsiParser.green("Checked out repository at ${destDir.absolutePath}")
                    )
                )
            }
        }.getOrElse { err ->
            ToolOutput(listOf(AnsiParser.red("fatal: clone failed: ${err.message}")), 128)
        }
    }

    private fun currentBranch(gitDir: File): String {
        val head = File(gitDir, "HEAD").takeIf { it.exists() }?.readText()?.trim().orEmpty()
        return if (head.startsWith("ref: refs/heads/")) head.removePrefix("ref: refs/heads/") else "HEAD"
    }

    private fun loadIndex(gitDir: File): MutableMap<String, String> {
        val indexFile = File(gitDir, "index")
        if (!indexFile.exists()) return linkedMapOf()
        val map = linkedMapOf<String, String>()
        indexFile.readLines().forEach { line ->
            val sep = line.indexOf(' ')
            if (sep > 0) map[line.substring(sep + 1)] = line.substring(0, sep)
        }
        return map
    }

    private fun saveIndex(gitDir: File, map: Map<String, String>) {
        File(gitDir, "index").writeText(map.entries.joinToString("\n") { "${it.value} ${it.key}" })
    }

    private fun sha1Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-1").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun listWorkingFiles(root: File): Map<String, File> {
        val out = linkedMapOf<String, File>()
        root.walkTopDown()
            .onEnter { it.name != ".git" }
            .filter { it.isFile }
            .forEach { f ->
                val rel = f.relativeTo(root).path.replace(File.separatorChar, '/')
                out[rel] = f
            }
        return out
    }

    private fun gitAdd(args: List<String>, cwd: File, resolvePath: (String) -> File): ToolOutput {
        val root = findGitRoot(cwd) ?: return ToolOutput(listOf(AnsiParser.red("fatal: not a git repository")), 128)
        val gitDir = File(root, ".git")
        val index = loadIndex(gitDir)
        val allFiles = listWorkingFiles(root)
        val targets = if (args.isEmpty() || args.contains(".") || args.contains("-A") || args.contains("--all")) {
            allFiles.keys.toList()
        } else {
            args.mapNotNull { arg ->
                val f = resolvePath(arg)
                if (!f.exists()) null
                else if (f.isDirectory) {
                    val prefix = f.relativeTo(root).path.replace(File.separatorChar, '/').trimEnd('/')
                    allFiles.keys.filter { it == prefix || it.startsWith("$prefix/") }
                } else {
                    listOf(f.relativeTo(root).path.replace(File.separatorChar, '/'))
                }
            }.flatten()
        }
        targets.forEach { rel ->
            val f = allFiles[rel] ?: return@forEach
            val bytes = f.readBytes()
            val hash = sha1Hex(bytes)
            val objFile = File(gitDir, "objects/$hash")
            if (!objFile.exists()) {
                objFile.parentFile?.mkdirs()
                objFile.writeBytes(bytes)
            }
            index[rel] = hash
        }
        saveIndex(gitDir, index)
        return ToolOutput(emptyList(), 0)
    }

    private fun gitStatus(cwd: File): ToolOutput {
        val root = findGitRoot(cwd) ?: return ToolOutput(listOf(AnsiParser.red("fatal: not a git repository")), 128)
        val gitDir = File(root, ".git")
        val branch = currentBranch(gitDir)
        val index = loadIndex(gitDir)
        val committedTree = loadHeadSnapshot(gitDir)
        val working = listWorkingFiles(root)

        val staged = mutableListOf<String>()
        val modified = mutableListOf<String>()
        val untracked = mutableListOf<String>()

        index.forEach { (rel, hash) ->
            if (committedTree[rel] != hash) staged.add("new/modified: $rel")
            val wf = working[rel]
            if (wf == null) modified.add("deleted:      $rel")
            else if (sha1Hex(wf.readBytes()) != hash) modified.add("modified:     $rel")
        }
        working.keys.filter { it !in index }.forEach { untracked.add(it) }

        val out = mutableListOf("On branch ${AnsiParser.cyan(branch)}")
        if (staged.isEmpty() && modified.isEmpty() && untracked.isEmpty()) {
            out.add("nothing to commit, working tree clean")
        } else {
            if (staged.isNotEmpty()) {
                out.add("Changes to be committed:")
                staged.forEach { out.add("  ${AnsiParser.green(it)}") }
            }
            if (modified.isNotEmpty()) {
                out.add("Changes not staged for commit:")
                modified.forEach { out.add("  ${AnsiParser.red(it)}") }
            }
            if (untracked.isNotEmpty()) {
                out.add("Untracked files:")
                untracked.forEach { out.add("  ${AnsiParser.red(it)}") }
            }
        }
        return ToolOutput(out)
    }

    private fun loadHeadSnapshot(gitDir: File): Map<String, String> {
        val branch = currentBranch(gitDir)
        val refFile = File(gitDir, "refs/heads/$branch")
        if (!refFile.exists()) return emptyMap()
        val commitHash = refFile.readText().trim()
        val commitFile = File(gitDir, "objects/$commitHash")
        if (!commitFile.exists()) return emptyMap()
        val snap = linkedMapOf<String, String>()
        commitFile.readLines().forEach { line ->
            if (line.startsWith("file ")) {
                val rest = line.removePrefix("file ")
                val h = rest.substringBefore(' ')
                val p = rest.substringAfter(' ')
                snap[p] = h
            }
        }
        return snap
    }

    private fun gitCommit(args: List<String>, cwd: File): ToolOutput {
        val root = findGitRoot(cwd) ?: return ToolOutput(listOf(AnsiParser.red("fatal: not a git repository")), 128)
        val gitDir = File(root, ".git")
        val mIdx = args.indexOf("-m")
        val msg = if (mIdx >= 0) args.getOrNull(mIdx + 1).orEmpty() else ""
        if (msg.isBlank()) return ToolOutput(listOf(AnsiParser.red("Aborting commit due to empty commit message (-m required).")), 1)
        val index = loadIndex(gitDir)
        val branch = currentBranch(gitDir)
        val refFile = File(gitDir, "refs/heads/$branch")
        val parentHash = if (refFile.exists()) refFile.readText().trim() else ""
        val now = System.currentTimeMillis()
        val commitText = buildString {
            appendLine("branch $branch")
            if (parentHash.isNotEmpty()) appendLine("parent $parentHash")
            appendLine("timestamp $now")
            appendLine("message $msg")
            index.forEach { (p, h) -> appendLine("file $h $p") }
        }
        val commitHash = sha1Hex(commitText.toByteArray())
        val commitFile = File(gitDir, "objects/$commitHash")
        commitFile.parentFile?.mkdirs()
        commitFile.writeText(commitText)
        refFile.parentFile?.mkdirs()
        refFile.writeText(commitHash)
        return ToolOutput(listOf("[${AnsiParser.cyan(branch)} ${commitHash.take(7)}] $msg (${index.size} file(s) tracked)"))
    }

    private fun gitLog(args: List<String>, cwd: File): ToolOutput {
        val root = findGitRoot(cwd) ?: return ToolOutput(listOf(AnsiParser.red("fatal: not a git repository")), 128)
        val gitDir = File(root, ".git")
        val branch = currentBranch(gitDir)
        val refFile = File(gitDir, "refs/heads/$branch")
        if (!refFile.exists()) return ToolOutput(listOf(AnsiParser.red("fatal: your current branch '$branch' does not have any commits yet")), 128)
        val limit = args.indexOf("-n").let { if (it >= 0) args.getOrNull(it + 1)?.toIntOrNull() ?: 20 else 20 }
        val df = SimpleDateFormat("EEE MMM dd HH:mm:ss yyyy", Locale.US)
        val out = mutableListOf<String>()
        var cur: String? = refFile.readText().trim()
        var count = 0
        while (!cur.isNullOrBlank() && count < limit) {
            val f = File(gitDir, "objects/$cur")
            if (!f.exists()) break
            val lines = f.readLines()
            val parent = lines.firstOrNull { it.startsWith("parent ") }?.removePrefix("parent ")?.trim()
            val ts = lines.firstOrNull { it.startsWith("timestamp ") }?.removePrefix("timestamp ")?.toLongOrNull() ?: 0L
            val msg = lines.firstOrNull { it.startsWith("message ") }?.removePrefix("message ").orEmpty()
            out.add(AnsiParser.yellow("commit $cur"))
            out.add("Date:   ${df.format(Date(ts))}")
            out.add("")
            out.add("    $msg")
            out.add("")
            cur = parent
            count++
        }
        return ToolOutput(out)
    }

    private fun gitBranch(args: List<String>, cwd: File): ToolOutput {
        val root = findGitRoot(cwd) ?: return ToolOutput(listOf(AnsiParser.red("fatal: not a git repository")), 128)
        val gitDir = File(root, ".git")
        val cur = currentBranch(gitDir)
        val newBranch = args.firstOrNull { !it.startsWith("-") }
        if (newBranch != null) {
            val src = File(gitDir, "refs/heads/$cur")
            val dst = File(gitDir, "refs/heads/$newBranch")
            if (src.exists()) dst.writeText(src.readText())
            else dst.writeText("")
            return ToolOutput(listOf("Created branch '$newBranch'"))
        }
        val branches = File(gitDir, "refs/heads").listFiles()?.map { it.name }?.sorted().orEmpty().ifEmpty { listOf(cur) }
        return ToolOutput(
            branches.map { b -> if (b == cur) "* ${AnsiParser.green(b)}" else "  $b" }
        )
    }

    private fun gitCheckout(args: List<String>, cwd: File): ToolOutput {
        val root = findGitRoot(cwd) ?: return ToolOutput(listOf(AnsiParser.red("fatal: not a git repository")), 128)
        val gitDir = File(root, ".git")
        val create = args.contains("-b")
        val branch = args.lastOrNull { !it.startsWith("-") }
            ?: return ToolOutput(listOf("Usage: git checkout [-b] <branch>"), 1)
        val ref = File(gitDir, "refs/heads/$branch")
        if (create) {
            val curRef = File(gitDir, "refs/heads/${currentBranch(gitDir)}")
            if (curRef.exists()) ref.writeText(curRef.readText()) else ref.createNewFile()
        } else if (!ref.exists()) {
            return ToolOutput(listOf(AnsiParser.red("error: pathspec '$branch' did not match any branch")), 1)
        }
        File(gitDir, "HEAD").writeText("ref: refs/heads/$branch\n")
        return ToolOutput(listOf("Switched to branch '$branch'"))
    }

    private fun gitDiff(cwd: File): ToolOutput {
        val root = findGitRoot(cwd) ?: return ToolOutput(listOf(AnsiParser.red("fatal: not a git repository")), 128)
        val gitDir = File(root, ".git")
        val index = loadIndex(gitDir)
        val out = mutableListOf<String>()
        index.forEach { (rel, hash) ->
            val wf = File(root, rel)
            val objFile = File(gitDir, "objects/$hash")
            if (wf.exists() && objFile.exists() && sha1Hex(wf.readBytes()) != hash) {
                val oldLines = objFile.readLines()
                val newLines = wf.readLines()
                out.add(AnsiParser.bold("diff --git a/$rel b/$rel"))
                out.add("--- a/$rel")
                out.add("+++ b/$rel")
                oldLines.filter { it !in newLines }.forEach { out.add(AnsiParser.red("- $it")) }
                newLines.filter { it !in oldLines }.forEach { out.add(AnsiParser.green("+ $it")) }
            }
        }
        return ToolOutput(out)
    }

    private fun gitRemote(args: List<String>, cwd: File): ToolOutput {
        val root = findGitRoot(cwd) ?: return ToolOutput(listOf(AnsiParser.red("fatal: not a git repository")), 128)
        val cfg = File(root, ".git/config").takeIf { it.exists() }?.readText().orEmpty()
        val urls = Regex("url = (.+)").findAll(cfg).map { it.groupValues[1].trim() }.toList()
        return ToolOutput(if (urls.isEmpty()) listOf("(no remotes configured)") else urls.map { "origin\t$it" })
    }
}
