package com.example.system.terminal

import android.database.sqlite.SQLiteDatabase
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.ByteArrayInputStream
import java.io.File
import java.security.MessageDigest
import java.util.Locale
import java.util.zip.ZipInputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt

class PythonMiniRuntime(private val pkgManager: TermuxPackageManager) {

    private class ReturnSignal(val value: Any?) : Throwable()
    private object BreakSignal : Throwable()
    private object ContinueSignal : Throwable()

    private data class PyFunc(
        val name: String,
        val params: List<Pair<String, String?>>,
        val body: List<Pair<Int, String>>
    )

    private data class PyFileHandle(val file: File, val mode: String) {
        fun read(): String = if (file.exists()) file.readText() else ""
        fun write(text: String): Int {
            file.parentFile?.mkdirs()
            if ('a' in mode) file.appendText(text) else file.writeText(text)
            return text.length
        }
    }

    fun runPython(
        args: List<String>,
        cwd: File,
        stdinText: String?,
        resolvePath: (String) -> File
    ): ToolOutput {
        if (args.isEmpty()) {
            return ToolOutput(
                listOf(
                    "Python 3.12 (DeskDroid Userspace AST Runtime)",
                    "Modules: sys, os, json, math, time, re, random, hashlib, sqlite3",
                    "Usage: python3 -c \"<code>\"  or  python3 script.py [args...]"
                )
            )
        }
        val (scriptText, scriptArgs) = when {
            args[0] == "-c" -> (args.drop(1).joinToString(" ")) to listOf("-c")
            args[0] == "--version" || args[0] == "-V" -> return ToolOutput(listOf("Python 3.12.4 (DeskDroid Userspace)"))
            else -> {
                val f = resolvePath(args[0])
                if (!f.exists() || f.isDirectory) {
                    return ToolOutput(listOf(AnsiParser.red("python3: can't open file '${args[0]}': [Errno 2] No such file")), 2)
                }
                f.readText() to args
            }
        }

        val stdout = mutableListOf<String>()
        val globals = linkedMapOf<String, Any?>(
            "__name__" to "__main__",
            "sys_argv" to scriptArgs.toMutableList()
        )
        val functions = linkedMapOf<String, PyFunc>()
        val imports = linkedSetOf<String>()

        return runCatching {
            val block = parseIndentedLines(scriptText)
            execBlock(block, globals, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs)
            ToolOutput(stdout, 0)
        }.getOrElse { err ->
            stdout.add(AnsiParser.red("Traceback (most recent call last):"))
            stdout.add(AnsiParser.red("  ${err.message ?: err.javaClass.simpleName}"))
            ToolOutput(stdout, 1)
        }
    }

    fun runPip(args: List<String>): ToolOutput {
        val sitePkgs = File(pkgManager.prefixDir, "lib/python3/site-packages").apply { mkdirs() }
        val sub = args.firstOrNull()?.lowercase().orEmpty()
        return when (sub) {
            "", "list" -> {
                val installed = sitePkgs.listFiles()?.filter { it.isDirectory }?.map { it.name }.orEmpty()
                val out = mutableListOf("Package              Version", "-------------------- ---------", "pip                  24.1")
                installed.forEach { out.add(String.format(Locale.US, "%-20s installed", it)) }
                ToolOutput(out)
            }
            "show" -> {
                val name = args.getOrNull(1).orEmpty()
                val dir = File(sitePkgs, name)
                if (!dir.exists()) ToolOutput(listOf(AnsiParser.yellow("WARNING: Package(s) not found: $name")), 1)
                else ToolOutput(listOf("Name: $name", "Location: ${dir.absolutePath}"))
            }
            "install" -> {
                val pkgName = args.drop(1).firstOrNull { !it.startsWith("-") }
                    ?: return ToolOutput(listOf("Usage: pip install <pure-python-package>"), 1)
                installPurePythonWheel(pkgName, sitePkgs)
            }
            else -> ToolOutput(listOf("Usage: pip [list | show <pkg> | install <pkg>]"), 1)
        }
    }

    private fun installPurePythonWheel(pkgName: String, sitePkgs: File): ToolOutput {
        return runCatching {
            val url = "https://pypi.org/pypi/$pkgName/json"
            val req = Request.Builder().url(url).header("User-Agent", "DeskDroid-Pip/1.0").build()
            pkgManager.getOkHttpClient().newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@runCatching ToolOutput(listOf(AnsiParser.red("ERROR: Could not find a version that satisfies requirement $pkgName (HTTP ${resp.code})")), 1)
                }
                val json = JSONObject(resp.body?.string().orEmpty())
                val version = json.optJSONObject("info")?.optString("version") ?: "latest"
                val urls = json.optJSONArray("urls") ?: JSONArray()
                var wheelUrl: String? = null
                for (i in 0 until urls.length()) {
                    val u = urls.getJSONObject(i)
                    val fn = u.optString("filename")
                    if (fn.endsWith("-py3-none-any.whl") || fn.endsWith("-py2.py3-none-any.whl")) {
                        wheelUrl = u.optString("url")
                        break
                    }
                }
                if (wheelUrl == null) {
                    return@runCatching ToolOutput(
                        listOf(AnsiParser.yellow("Package '$pkgName' ($version) requires native C extensions (.so); install 'python' via Native PRoot or use pure-Python wheels.")),
                        1
                    )
                }
                val whlReq = Request.Builder().url(wheelUrl).build()
                pkgManager.getOkHttpClient().newCall(whlReq).execute().use { wResp ->
                    val bytes = wResp.body?.bytes() ?: error("Empty wheel")
                    var count = 0
                    val installedFiles = mutableListOf<String>()
                    ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
                        var entry = zis.nextEntry
                        while (entry != null) {
                            val clean = entry.name.trimStart('/')
                            if (clean.isNotEmpty() && !clean.contains("..")) {
                                val dest = File(sitePkgs, clean)
                                if (entry.isDirectory) dest.mkdirs()
                                else {
                                    dest.parentFile?.mkdirs()
                                    dest.writeBytes(zis.readBytes())
                                    installedFiles.add(dest.absolutePath)
                                    count++
                                }
                            }
                            entry = zis.nextEntry
                        }
                    }
                    kotlinx.coroutines.runBlocking {
                        pkgManager.dbStore.upsertPackage(
                            com.example.model.TermuxPackageInfo(
                                name = "pip-${pkgName.lowercase()}",
                                version = version,
                                installedVersion = version,
                                section = "python-pip",
                                description = "Python pip package: $pkgName",
                                sizeKb = (bytes.size / 1024).coerceAtLeast(1),
                                installedSizeKb = (bytes.size / 512).coerceAtLeast(1),
                                provides = listOf(pkgName),
                                homepage = url,
                                executionKind = com.example.model.TermuxExecutionKind.BUILTIN_ENGINE,
                                isInstalled = true,
                                installedFiles = installedFiles.take(120)
                            )
                        )
                    }
                    ToolOutput(listOf(AnsiParser.green("Successfully installed $pkgName-$version ($count files, saved in Room DB)")))
                }
            }
        }.getOrElse { err ->
            ToolOutput(listOf(AnsiParser.red("pip error: ${err.message}")), 1)
        }
    }

    private fun parseIndentedLines(code: String): List<Pair<Int, String>> {
        val out = mutableListOf<Pair<Int, String>>()
        code.replace("\r\n", "\n").lines().forEach { raw ->
            val trimmed = raw.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) return@forEach
            val indent = raw.indexOfFirst { !it.isWhitespace() }.coerceAtLeast(0)
            out.add(indent to trimmed)
        }
        return out
    }

    private fun collectChildBlock(lines: List<Pair<Int, String>>, startIdx: Int, parentIndent: Int): Pair<List<Pair<Int, String>>, Int> {
        val block = mutableListOf<Pair<Int, String>>()
        var idx = startIdx
        while (idx < lines.size && lines[idx].first > parentIndent) {
            block.add(lines[idx])
            idx++
        }
        return block to idx
    }

    private fun execBlock(
        lines: List<Pair<Int, String>>,
        scope: MutableMap<String, Any?>,
        globals: MutableMap<String, Any?>,
        functions: MutableMap<String, PyFunc>,
        imports: MutableSet<String>,
        stdout: MutableList<String>,
        cwd: File,
        stdinText: String?,
        resolvePath: (String) -> File,
        scriptArgs: List<String>
    ) {
        var idx = 0
        while (idx < lines.size) {
            val (indent, line) = lines[idx]
            when {
                line == "pass" -> idx++
                line == "break" -> throw BreakSignal
                line == "continue" -> throw ContinueSignal
                line.startsWith("return") -> {
                    val expr = line.removePrefix("return").trim()
                    val v = if (expr.isEmpty()) null else evalExpr(expr, scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs)
                    throw ReturnSignal(v)
                }
                line.startsWith("import ") -> {
                    line.removePrefix("import ").split(',').forEach { imports.add(it.trim().substringBefore(" as ")) }
                    idx++
                }
                line.startsWith("from ") && line.contains(" import ") -> {
                    val mod = line.substringAfter("from ").substringBefore(" import ").trim()
                    imports.add(mod)
                    idx++
                }
                line.startsWith("def ") && line.endsWith(":") -> {
                    val sig = line.removePrefix("def ").removeSuffix(":").trim()
                    val fnName = sig.substringBefore('(').trim()
                    val paramsRaw = sig.substringAfter('(', "").substringBeforeLast(')')
                    val params = splitTopLevelArgs(paramsRaw).filter { it.isNotBlank() }.map { p ->
                        if (p.contains('=')) p.substringBefore('=').trim() to p.substringAfter('=').trim()
                        else p.trim() to null
                    }
                    val (body, nextIdx) = collectChildBlock(lines, idx + 1, indent)
                    functions[fnName] = PyFunc(fnName, params, body)
                    idx = nextIdx
                }
                line.startsWith("if ") && line.endsWith(":") -> {
                    val branches = mutableListOf<Pair<String?, List<Pair<Int, String>>>>()
                    val cond0 = line.removePrefix("if ").removeSuffix(":").trim()
                    val (b0, after0) = collectChildBlock(lines, idx + 1, indent)
                    branches.add(cond0 to b0)
                    var curIdx = after0
                    while (curIdx < lines.size && lines[curIdx].first == indent) {
                        val nextLine = lines[curIdx].second
                        if (nextLine.startsWith("elif ") && nextLine.endsWith(":")) {
                            val c = nextLine.removePrefix("elif ").removeSuffix(":").trim()
                            val (b, a) = collectChildBlock(lines, curIdx + 1, indent)
                            branches.add(c to b)
                            curIdx = a
                        } else if (nextLine == "else:") {
                            val (b, a) = collectChildBlock(lines, curIdx + 1, indent)
                            branches.add(null to b)
                            curIdx = a
                            break
                        } else break
                    }
                    for ((cond, body) in branches) {
                        if (cond == null || isTruthy(evalExpr(cond, scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs))) {
                            execBlock(body, scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs)
                            break
                        }
                    }
                    idx = curIdx
                }
                line.startsWith("for ") && line.contains(" in ") && line.endsWith(":") -> {
                    val header = line.removePrefix("for ").removeSuffix(":").trim()
                    val varPart = header.substringBefore(" in ").trim()
                    val iterExpr = header.substringAfter(" in ").trim()
                    val (body, nextIdx) = collectChildBlock(lines, idx + 1, indent)
                    val iterable = toIterable(evalExpr(iterExpr, scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs))
                    for (item in iterable) {
                        if (varPart.contains(',') && item is List<*>) {
                            val names = varPart.split(',').map { it.trim() }
                            names.forEachIndexed { i, n -> scope[n] = item.getOrNull(i) }
                        } else {
                            scope[varPart] = item
                        }
                        try {
                            execBlock(body, scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs)
                        } catch (_: BreakSignal) {
                            break
                        } catch (_: ContinueSignal) {
                            continue
                        }
                    }
                    idx = nextIdx
                }
                line.startsWith("while ") && line.endsWith(":") -> {
                    val condExpr = line.removePrefix("while ").removeSuffix(":").trim()
                    val (body, nextIdx) = collectChildBlock(lines, idx + 1, indent)
                    var guard = 0
                    while (guard++ < 10_000 && isTruthy(evalExpr(condExpr, scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs))) {
                        try {
                            execBlock(body, scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs)
                        } catch (_: BreakSignal) {
                            break
                        } catch (_: ContinueSignal) {
                            continue
                        }
                    }
                    idx = nextIdx
                }
                line == "try:" -> {
                    val (tryBody, afterTry) = collectChildBlock(lines, idx + 1, indent)
                    var curIdx = afterTry
                    var exceptBody: List<Pair<Int, String>>? = null
                    var excVar: String? = null
                    if (curIdx < lines.size && lines[curIdx].first == indent && lines[curIdx].second.startsWith("except") && lines[curIdx].second.endsWith(":")) {
                        val exHeader = lines[curIdx].second
                        if (exHeader.contains(" as ")) {
                            excVar = exHeader.substringAfter(" as ").removeSuffix(":").trim()
                        }
                        val (eb, ae) = collectChildBlock(lines, curIdx + 1, indent)
                        exceptBody = eb
                        curIdx = ae
                    }
                    try {
                        execBlock(tryBody, scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs)
                    } catch (e: ReturnSignal) {
                        throw e
                    } catch (e: BreakSignal) {
                        throw e
                    } catch (e: ContinueSignal) {
                        throw e
                    } catch (err: Throwable) {
                        if (exceptBody != null) {
                            if (excVar != null) scope[excVar] = err.message ?: "Error"
                            execBlock(exceptBody, scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs)
                        }
                    }
                    idx = curIdx
                }
                line.startsWith("with ") && line.endsWith(":") -> {
                    val bodyHeader = line.removePrefix("with ").removeSuffix(":").trim()
                    val expr = bodyHeader.substringBefore(" as ").trim()
                    val alias = bodyHeader.substringAfter(" as ", "").trim()
                    val (body, nextIdx) = collectChildBlock(lines, idx + 1, indent)
                    val res = evalExpr(expr, scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs)
                    if (alias.isNotEmpty()) scope[alias] = res
                    execBlock(body, scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs)
                    idx = nextIdx
                }
                else -> {
                    execSimpleStatement(line, scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs)
                    idx++
                }
            }
        }
    }

    private fun execSimpleStatement(
        line: String,
        scope: MutableMap<String, Any?>,
        globals: MutableMap<String, Any?>,
        functions: MutableMap<String, PyFunc>,
        imports: MutableSet<String>,
        stdout: MutableList<String>,
        cwd: File,
        stdinText: String?,
        resolvePath: (String) -> File,
        scriptArgs: List<String>
    ) {
        for (op in listOf("+=", "-=", "*=", "/=")) {
            val idx = findTopLevelToken(line, op)
            if (idx > 0) {
                val name = line.substring(0, idx).trim()
                val rhs = evalExpr(line.substring(idx + op.length), scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs)
                val cur = scope[name] ?: globals[name]
                scope[name] = applyBinaryOp(op.first().toString(), cur, rhs)
                return
            }
        }
        val eqIdx = findAssignmentEquals(line)
        if (eqIdx > 0) {
            val target = line.substring(0, eqIdx).trim()
            val rhs = evalExpr(line.substring(eqIdx + 1), scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs)
            if (target.contains('[') && target.endsWith(']')) {
                val objName = target.substringBefore('[').trim()
                val keyExpr = target.substringAfter('[').substringBeforeLast(']').trim()
                val key = evalExpr(keyExpr, scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs)
                val container = scope[objName] ?: globals[objName]
                @Suppress("UNCHECKED_CAST")
                if (container is MutableMap<*, *>) {
                    (container as MutableMap<Any?, Any?>)[key.toString()] = rhs
                } else if (container is MutableList<*> && key is Number) {
                    (container as MutableList<Any?>)[key.toInt()] = rhs
                }
            } else {
                scope[target] = rhs
            }
            return
        }
        evalExpr(line, scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs)
    }

    private fun evalExpr(
        rawExpr: String,
        scope: MutableMap<String, Any?>,
        globals: MutableMap<String, Any?>,
        functions: MutableMap<String, PyFunc>,
        imports: MutableSet<String>,
        stdout: MutableList<String>,
        cwd: File,
        stdinText: String?,
        resolvePath: (String) -> File,
        scriptArgs: List<String>
    ): Any? {
        val expr = rawExpr.trim()
        if (expr.isEmpty()) return null
        if (expr == "True") return true
        if (expr == "False") return false
        if (expr == "None") return null

        // String literal or f-string
        if ((expr.startsWith("f\"") && expr.endsWith("\"")) || (expr.startsWith("f'") && expr.endsWith("'"))) {
            val q = expr[1]
            val body = expr.substring(2, expr.length - 1)
            return Regex("\\{([^}]+)\\}").replace(body) { m ->
                formatPyValue(evalExpr(m.groupValues[1], scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs))
            }.replace("\\n", "\n").replace("\\t", "\t")
        }
        if ((expr.startsWith("\"") && expr.endsWith("\"") && isSingleQuotedLiteral(expr, '"')) ||
            (expr.startsWith("'") && expr.endsWith("'") && isSingleQuotedLiteral(expr, '\''))
        ) {
            return expr.substring(1, expr.length - 1).replace("\\n", "\n").replace("\\t", "\t")
        }

        // List literal or list comprehension
        if (expr.startsWith("[") && expr.endsWith("]") && isMatchingPair(expr, '[', ']')) {
            val inner = expr.substring(1, expr.length - 1).trim()
            if (inner.isEmpty()) return mutableListOf<Any?>()
            val compIdx = findTopLevelKeyword(inner, " for ")
            if (compIdx != null && compIdx > 0 && inner.contains(" in ")) {
                val mapExpr = inner.substring(0, compIdx).trim()
                val rest = inner.substring(compIdx + 5).trim()
                val varName = rest.substringBefore(" in ").trim()
                val afterIn = rest.substringAfter(" in ").trim()
                val ifIdx = findTopLevelKeyword(afterIn, " if ")
                val iterExpr = if (ifIdx != null && ifIdx > 0) afterIn.substring(0, ifIdx).trim() else afterIn
                val condExpr = if (ifIdx != null && ifIdx > 0) afterIn.substring(ifIdx + 4).trim() else null
                val outList = mutableListOf<Any?>()
                val localCopy = scope.toMutableMap()
                for (item in toIterable(evalExpr(iterExpr, scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs))) {
                    localCopy[varName] = item
                    if (condExpr == null || isTruthy(evalExpr(condExpr, localCopy, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs))) {
                        outList.add(evalExpr(mapExpr, localCopy, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs))
                    }
                }
                return outList
            }
            return splitTopLevelArgs(inner).map {
                evalExpr(it, scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs)
            }.toMutableList()
        }

        // Dict literal
        if (expr.startsWith("{") && expr.endsWith("}") && isMatchingPair(expr, '{', '}')) {
            val inner = expr.substring(1, expr.length - 1).trim()
            val map = linkedMapOf<String, Any?>()
            if (inner.isNotEmpty()) {
                splitTopLevelArgs(inner).forEach { entry ->
                    val colon = findTopLevelToken(entry, ":")
                    if (colon > 0) {
                        val k = formatPyValue(evalExpr(entry.substring(0, colon), scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs))
                        val v = evalExpr(entry.substring(colon + 1), scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs)
                        map[k] = v
                    }
                }
            }
            return map
        }

        // Parenthesized expression
        if (expr.startsWith("(") && expr.endsWith(")") && isMatchingPair(expr, '(', ')')) {
            val inner = expr.substring(1, expr.length - 1)
            val items = splitTopLevelArgs(inner)
            return if (items.size > 1) items.map { evalExpr(it, scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs) }
            else evalExpr(inner, scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs)
        }

        // Boolean operators: or, and, not
        findTopLevelKeyword(expr, " or ")?.takeIf { it > 0 }?.let { idx ->
            val l = evalExpr(expr.substring(0, idx), scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs)
            return if (isTruthy(l)) l else evalExpr(expr.substring(idx + 4), scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs)
        }
        findTopLevelKeyword(expr, " and ")?.takeIf { it > 0 }?.let { idx ->
            val l = evalExpr(expr.substring(0, idx), scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs)
            return if (!isTruthy(l)) l else evalExpr(expr.substring(idx + 5), scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs)
        }
        if (expr.startsWith("not ")) {
            return !isTruthy(evalExpr(expr.removePrefix("not "), scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs))
        }

        // Comparisons
        for (cmp in listOf("==", "!=", ">=", "<=", " in ", ">", "<")) {
            val idx = if (cmp.startsWith(" ")) findTopLevelKeyword(expr, cmp) else findTopLevelToken(expr, cmp)
            if (idx != null && idx > 0) {
                val l = evalExpr(expr.substring(0, idx), scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs)
                val r = evalExpr(expr.substring(idx + cmp.length), scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs)
                return comparePyValues(cmp.trim(), l, r)
            }
        }

        // Arithmetic (+, -, *, /, //, %, **)
        for (opGroup in listOf(listOf("+", "-"), listOf("//", "*", "/", "%"), listOf("**"))) {
            val match = findRightmostTopLevelOp(expr, opGroup)
            if (match != null) {
                val (idx, op) = match
                if (idx == 0 && (op == "-" || op == "+")) {
                    val v = evalExpr(expr.substring(1), scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs)
                    return if (op == "-" && v is Number) negateNumber(v) else v
                }
                if (idx > 0) {
                    val l = evalExpr(expr.substring(0, idx), scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs)
                    val r = evalExpr(expr.substring(idx + op.length), scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs)
                    return applyBinaryOp(op, l, r)
                }
            }
        }

        // Number literals
        expr.toLongOrNull()?.let { return it }
        expr.toDoubleOrNull()?.let { return it }

        // Attribute/method/index chain: e.g. os.path.exists("x"), json.loads(s), items[0]
        if (expr.endsWith(")") && expr.contains('(')) {
            val openParen = findCallOpenParen(expr)
            if (openParen > 0) {
                val callee = expr.substring(0, openParen).trim()
                val argStr = expr.substring(openParen + 1, expr.length - 1)
                val argVals = splitTopLevelArgs(argStr).filter { it.isNotBlank() }.map {
                    evalExpr(it, scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs)
                }
                return invokeCall(callee, argVals, scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs)
            }
        }

        if (expr.endsWith("]") && expr.contains('[')) {
            val openBr = findIndexOpenBracket(expr)
            if (openBr > 0) {
                val target = evalExpr(expr.substring(0, openBr), scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs)
                val idxStr = expr.substring(openBr + 1, expr.length - 1)
                if (idxStr.contains(':')) {
                    val startS = idxStr.substringBefore(':').trim()
                    val endS = idxStr.substringAfter(':').trim()
                    val s = if (startS.isEmpty()) 0 else (evalExpr(startS, scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs) as? Number)?.toInt() ?: 0
                    val e = if (endS.isEmpty()) null else (evalExpr(endS, scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs) as? Number)?.toInt()
                    return when (target) {
                        is String -> target.substring(s.coerceIn(0, target.length), (e ?: target.length).coerceIn(0, target.length))
                        is List<*> -> target.subList(s.coerceIn(0, target.size), (e ?: target.size).coerceIn(0, target.size)).toMutableList()
                        else -> null
                    }
                }
                val idxVal = evalExpr(idxStr, scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs)
                return when (target) {
                    is Map<*, *> -> target[idxVal?.toString()]
                    is List<*> -> {
                        val i = (idxVal as? Number)?.toInt() ?: 0
                        val norm = if (i < 0) target.size + i else i
                        target.getOrNull(norm)
                    }
                    is String -> {
                        val i = (idxVal as? Number)?.toInt() ?: 0
                        val norm = if (i < 0) target.length + i else i
                        target.getOrNull(norm)?.toString()
                    }
                    else -> null
                }
            }
        }

        if (expr == "math.pi") return PI
        if (expr == "sys.argv") return scriptArgs
        if (expr == "os.name") return "posix"

        if (expr in scope) return scope[expr]
        if (expr in globals) return globals[expr]
        throw IllegalArgumentException("NameError: name '$expr' is not defined")
    }

    private fun invokeCall(
        callee: String,
        args: List<Any?>,
        scope: MutableMap<String, Any?>,
        globals: MutableMap<String, Any?>,
        functions: MutableMap<String, PyFunc>,
        imports: MutableSet<String>,
        stdout: MutableList<String>,
        cwd: File,
        stdinText: String?,
        resolvePath: (String) -> File,
        scriptArgs: List<String>
    ): Any? {
        // User-defined function
        functions[callee]?.let { fn ->
            val localScope = linkedMapOf<String, Any?>()
            fn.params.forEachIndexed { idx, (pName, defaultExpr) ->
                localScope[pName] = if (idx < args.size) args[idx]
                else if (defaultExpr != null) evalExpr(defaultExpr, globals, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs)
                else null
            }
            return try {
                execBlock(fn.body, localScope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs)
                null
            } catch (ret: ReturnSignal) {
                ret.value
            }
        }

        // Builtins
        when (callee) {
            "print" -> {
                stdout.add(args.joinToString(" ") { formatPyValue(it) })
                return null
            }
            "len" -> return when (val a = args.firstOrNull()) {
                is String -> a.length.toLong()
                is Collection<*> -> a.size.toLong()
                is Map<*, *> -> a.size.toLong()
                else -> 0L
            }
            "range" -> {
                val start = if (args.size >= 2) (args[0] as? Number)?.toInt() ?: 0 else 0
                val stop = if (args.size >= 2) (args[1] as? Number)?.toInt() ?: 0 else (args.firstOrNull() as? Number)?.toInt() ?: 0
                val step = if (args.size >= 3) ((args[2] as? Number)?.toInt() ?: 1).takeIf { it != 0 } ?: 1 else 1
                val list = mutableListOf<Long>()
                if (step > 0) {
                    var i = start
                    while (i < stop && list.size < 20_000) { list.add(i.toLong()); i += step }
                } else {
                    var i = start
                    while (i > stop && list.size < 20_000) { list.add(i.toLong()); i += step }
                }
                return list
            }
            "int" -> return when (val a = args.firstOrNull()) {
                is Number -> a.toLong()
                is Boolean -> if (a) 1L else 0L
                else -> a?.toString()?.trim()?.toLongOrNull() ?: 0L
            }
            "float" -> return (args.firstOrNull() as? Number)?.toDouble() ?: args.firstOrNull()?.toString()?.toDoubleOrNull() ?: 0.0
            "str" -> return formatPyValue(args.firstOrNull())
            "bool" -> return isTruthy(args.firstOrNull())
            "abs" -> return (args.firstOrNull() as? Number)?.let { if (it is Double) abs(it) else abs(it.toLong()) } ?: 0
            "round" -> return (args.firstOrNull() as? Number)?.toDouble()?.roundToLong() ?: 0L
            "sum" -> return toIterable(args.firstOrNull()).sumOf { (it as? Number)?.toDouble() ?: 0.0 }.let {
                if (it % 1.0 == 0.0) it.toLong() else it
            }
            "min" -> return toIterable(args.firstOrNull()).mapNotNull { (it as? Number)?.toDouble() }.minOrNull()?.let {
                if (it % 1.0 == 0.0) it.toLong() else it
            }
            "max" -> return toIterable(args.firstOrNull()).mapNotNull { (it as? Number)?.toDouble() }.maxOrNull()?.let {
                if (it % 1.0 == 0.0) it.toLong() else it
            }
            "sorted" -> return toIterable(args.firstOrNull()).sortedBy { it?.toString() ?: "" }.toMutableList()
            "enumerate" -> return toIterable(args.firstOrNull()).mapIndexed { i, v -> listOf(i.toLong(), v) }
            "type" -> return "<class '${args.firstOrNull()?.javaClass?.simpleName?.lowercase() ?: "NoneType"}'>"
            "input" -> return stdinText?.lines()?.firstOrNull().orEmpty()
            "open" -> {
                val path = args.getOrNull(0)?.toString().orEmpty()
                val mode = args.getOrNull(1)?.toString() ?: "r"
                return PyFileHandle(resolvePath(path), mode)
            }
        }

        // Standard module calls (json, math, os, time, re, random, hashlib, sqlite3)
        when (callee) {
            "json.dumps" -> return toJsonElement(args.firstOrNull()).toString()
            "json.loads" -> return fromJsonElement(JSONTokener(args.firstOrNull()?.toString().orEmpty()).nextValue())
            "math.sqrt" -> return sqrt((args.firstOrNull() as? Number)?.toDouble() ?: 0.0)
            "math.sin" -> return sin((args.firstOrNull() as? Number)?.toDouble() ?: 0.0)
            "math.cos" -> return cos((args.firstOrNull() as? Number)?.toDouble() ?: 0.0)
            "math.floor" -> return floor((args.firstOrNull() as? Number)?.toDouble() ?: 0.0).toLong()
            "math.pow" -> return ((args.getOrNull(0) as? Number)?.toDouble() ?: 0.0).pow((args.getOrNull(1) as? Number)?.toDouble() ?: 1.0)
            "time.time" -> return System.currentTimeMillis() / 1000.0
            "time.sleep" -> {
                val sec = (args.firstOrNull() as? Number)?.toDouble()?.coerceIn(0.0, 5.0) ?: 0.0
                Thread.sleep((sec * 1000).toLong())
                return null
            }
            "os.getcwd" -> return cwd.absolutePath
            "os.listdir" -> {
                val target = args.firstOrNull()?.toString()?.let { resolvePath(it) } ?: cwd
                return target.listFiles()?.map { it.name }?.sorted()?.toMutableList() ?: mutableListOf<String>()
            }
            "os.path.exists" -> return resolvePath(args.firstOrNull()?.toString().orEmpty()).exists()
            "os.path.isfile" -> return resolvePath(args.firstOrNull()?.toString().orEmpty()).isFile
            "os.path.isdir" -> return resolvePath(args.firstOrNull()?.toString().orEmpty()).isDirectory
            "os.makedirs" -> { resolvePath(args.firstOrNull()?.toString().orEmpty()).mkdirs(); return null }
            "os.remove" -> { resolvePath(args.firstOrNull()?.toString().orEmpty()).delete(); return null }
            "random.randint" -> {
                val a = (args.getOrNull(0) as? Number)?.toLong() ?: 0L
                val b = (args.getOrNull(1) as? Number)?.toLong() ?: 10L
                return (a..b).random()
            }
            "random.choice" -> return toIterable(args.firstOrNull()).randomOrNull()
            "re.findall" -> {
                val pat = args.getOrNull(0)?.toString().orEmpty()
                val text = args.getOrNull(1)?.toString().orEmpty()
                return Regex(pat).findAll(text).map { it.value }.toMutableList()
            }
            "hashlib.sha256" -> {
                val text = args.firstOrNull()?.toString().orEmpty()
                return MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }
            }
            "sqlite3.connect" -> {
                val dbFile = resolvePath(args.firstOrNull()?.toString() ?: "py.db")
                dbFile.parentFile?.mkdirs()
                return SQLiteDatabase.openOrCreateDatabase(dbFile, null)
            }
        }

        // Method call on receiver object: obj.method(args...)
        val lastDot = callee.lastIndexOf('.')
        if (lastDot > 0) {
            val recvExpr = callee.substring(0, lastDot)
            val method = callee.substring(lastDot + 1)
            val recv = evalExpr(recvExpr, scope, globals, functions, imports, stdout, cwd, stdinText, resolvePath, scriptArgs)
            return invokeMethod(recv, method, args)
        }
        throw IllegalArgumentException("NameError: function '$callee' is not defined")
    }

    private fun invokeMethod(recv: Any?, method: String, args: List<Any?>): Any? = when (recv) {
        is PyFileHandle -> when (method) {
            "read" -> recv.read()
            "readlines" -> recv.read().lines().toMutableList()
            "write" -> recv.write(args.firstOrNull()?.toString().orEmpty())
            "close" -> null
            else -> null
        }
        is SQLiteDatabase -> when (method) {
            "execute" -> {
                val sql = args.firstOrNull()?.toString().orEmpty().trim()
                if (sql.uppercase().startsWith("SELECT") || sql.uppercase().startsWith("PRAGMA")) {
                    val rows = mutableListOf<List<String>>()
                    recv.rawQuery(sql, null).use { c ->
                        while (c.moveToNext()) {
                            rows.add(List(c.columnCount) { i -> c.getString(i) ?: "" })
                        }
                    }
                    rows
                } else {
                    recv.execSQL(sql)
                    emptyList<Any?>()
                }
            }
            "commit", "close" -> { if (method == "close") recv.close(); null }
            else -> null
        }
        is String -> when (method) {
            "upper" -> recv.uppercase()
            "lower" -> recv.lowercase()
            "strip" -> recv.trim()
            "split" -> {
                val sep = args.firstOrNull()?.toString()
                (if (sep == null) recv.trim().split(Regex("\\s+")) else recv.split(sep)).toMutableList()
            }
            "join" -> toIterable(args.firstOrNull()).joinToString(recv) { formatPyValue(it) }
            "replace" -> recv.replace(args.getOrNull(0)?.toString().orEmpty(), args.getOrNull(1)?.toString().orEmpty())
            "startswith" -> recv.startsWith(args.firstOrNull()?.toString().orEmpty())
            "endswith" -> recv.endsWith(args.firstOrNull()?.toString().orEmpty())
            else -> null
        }
        is MutableList<*> -> {
            @Suppress("UNCHECKED_CAST")
            val m = recv as MutableList<Any?>
            when (method) {
                "append" -> { m.add(args.firstOrNull()); null }
                "pop" -> if (m.isNotEmpty()) m.removeAt(m.lastIndex) else null
                "sort" -> { m.sortBy { it?.toString() ?: "" }; null }
                "reverse" -> { m.reverse(); null }
                else -> null
            }
        }
        is Map<*, *> -> when (method) {
            "keys" -> recv.keys.map { it?.toString() }.toMutableList()
            "values" -> recv.values.toMutableList()
            "get" -> recv[args.getOrNull(0)?.toString()] ?: args.getOrNull(1)
            else -> null
        }
        else -> null
    }

    private fun toJsonElement(v: Any?): Any = when (v) {
        null -> JSONObject.NULL
        is Map<*, *> -> JSONObject().apply { v.forEach { (k, value) -> put(k.toString(), toJsonElement(value)) } }
        is List<*> -> JSONArray().apply { v.forEach { put(toJsonElement(it)) } }
        else -> v
    }

    private fun fromJsonElement(v: Any?): Any? = when (v) {
        JSONObject.NULL, null -> null
        is JSONObject -> linkedMapOf<String, Any?>().apply {
            v.keys().forEach { k -> put(k, fromJsonElement(v.opt(k))) }
        }
        is JSONArray -> MutableList(v.length()) { i -> fromJsonElement(v.opt(i)) }
        else -> v
    }

    private fun toIterable(v: Any?): List<Any?> = when (v) {
        is List<*> -> v
        is Map<*, *> -> v.keys.toList()
        is String -> v.map { it.toString() }
        else -> emptyList()
    }

    private fun isTruthy(v: Any?): Boolean = when (v) {
        null -> false
        is Boolean -> v
        is Number -> v.toDouble() != 0.0
        is String -> v.isNotEmpty()
        is Collection<*> -> v.isNotEmpty()
        is Map<*, *> -> v.isNotEmpty()
        else -> true
    }

    private fun formatPyValue(v: Any?): String = when (v) {
        null -> "None"
        true -> "True"
        false -> "False"
        is Double -> if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()
        is List<*> -> "[${v.joinToString(", ") { if (it is String) "'$it'" else formatPyValue(it) }}]"
        is Map<*, *> -> "{${v.entries.joinToString(", ") { "'${it.key}': ${if (it.value is String) "'${it.value}'" else formatPyValue(it.value)}" }}}"
        else -> v.toString()
    }

    private fun negateNumber(n: Number): Number = if (n is Double) -n else -n.toLong()

    private fun applyBinaryOp(op: String, l: Any?, r: Any?): Any? {
        if (op == "+") {
            if (l is String || r is String) return "${formatPyValue(l)}${formatPyValue(r)}"
            if (l is List<*> && r is List<*>) return (l + r).toMutableList()
        }
        if (op == "*" && l is String && r is Number) return l.repeat(r.toInt().coerceIn(0, 1000))
        val ln = (l as? Number)?.toDouble() ?: 0.0
        val rn = (r as? Number)?.toDouble() ?: 0.0
        val res = when (op) {
            "+" -> ln + rn
            "-" -> ln - rn
            "*" -> ln * rn
            "/" -> ln / rn
            "//" -> floor(ln / rn)
            "%" -> ln % rn
            "**" -> ln.pow(rn)
            else -> 0.0
        }
        return if (op != "/" && l is Long && r is Long && res % 1.0 == 0.0) res.toLong()
        else if (res % 1.0 == 0.0 && (op == "//" || (l is Long && r is Long && op != "/"))) res.toLong()
        else res
    }

    private fun comparePyValues(op: String, l: Any?, r: Any?): Boolean = when (op) {
        "in" -> when (r) {
            is String -> r.contains(l?.toString().orEmpty())
            is Collection<*> -> r.contains(l)
            is Map<*, *> -> r.containsKey(l?.toString())
            else -> false
        }
        "==" -> if (l is Number && r is Number) l.toDouble() == r.toDouble() else l == r
        "!=" -> !comparePyValues("==", l, r)
        ">" -> ((l as? Number)?.toDouble() ?: 0.0) > ((r as? Number)?.toDouble() ?: 0.0)
        "<" -> ((l as? Number)?.toDouble() ?: 0.0) < ((r as? Number)?.toDouble() ?: 0.0)
        ">=" -> ((l as? Number)?.toDouble() ?: 0.0) >= ((r as? Number)?.toDouble() ?: 0.0)
        "<=" -> ((l as? Number)?.toDouble() ?: 0.0) <= ((r as? Number)?.toDouble() ?: 0.0)
        else -> false
    }

    private fun isSingleQuotedLiteral(s: String, q: Char): Boolean {
        var esc = false
        for (i in 1 until s.length - 1) {
            val c = s[i]
            if (esc) { esc = false; continue }
            if (c == '\\') { esc = true; continue }
            if (c == q) return false
        }
        return true
    }

    private fun isMatchingPair(s: String, open: Char, close: Char): Boolean {
        var depth = 0
        var q: Char? = null
        var esc = false
        for (i in s.indices) {
            val c = s[i]
            if (esc) { esc = false; continue }
            if (c == '\\' && q != null) { esc = true; continue }
            if (q != null) { if (c == q) q = null; continue }
            if (c == '"' || c == '\'') { q = c; continue }
            if (c == open) depth++
            else if (c == close) {
                depth--
                if (depth == 0 && i < s.lastIndex) return false
            }
        }
        return depth == 0
    }

    private fun splitTopLevelArgs(raw: String): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var paren = 0; var brack = 0; var brace = 0
        var q: Char? = null; var esc = false
        for (c in raw) {
            if (esc) { cur.append(c); esc = false; continue }
            if (c == '\\' && q != null) { cur.append(c); esc = true; continue }
            if (q != null) { if (c == q) q = null; cur.append(c); continue }
            when (c) {
                '"', '\'' -> { q = c; cur.append(c) }
                '(' -> { paren++; cur.append(c) }
                ')' -> { paren--; cur.append(c) }
                '[' -> { brack++; cur.append(c) }
                ']' -> { brack--; cur.append(c) }
                '{' -> { brace++; cur.append(c) }
                '}' -> { brace--; cur.append(c) }
                ',' -> if (paren == 0 && brack == 0 && brace == 0) { out.add(cur.toString().trim()); cur.clear() } else cur.append(c)
                else -> cur.append(c)
            }
        }
        if (cur.isNotBlank()) out.add(cur.toString().trim())
        return out
    }

    private fun findAssignmentEquals(s: String): Int {
        var paren = 0; var brack = 0; var brace = 0
        var q: Char? = null; var esc = false
        for (i in s.indices) {
            val c = s[i]
            if (esc) { esc = false; continue }
            if (c == '\\' && q != null) { esc = true; continue }
            if (q != null) { if (c == q) q = null; continue }
            when (c) {
                '"', '\'' -> q = c
                '(' -> paren++
                ')' -> paren--
                '[' -> brack++
                ']' -> brack--
                '{' -> brace++
                '}' -> brace--
                '=' -> if (paren == 0 && brack == 0 && brace == 0) {
                    val prev = s.getOrNull(i - 1)
                    val next = s.getOrNull(i + 1)
                    if (prev !in listOf('=', '!', '<', '>', '+', '-', '*', '/') && next != '=') return i
                }
            }
        }
        return -1
    }

    private fun findTopLevelToken(s: String, tok: String): Int {
        var paren = 0; var brack = 0; var brace = 0
        var q: Char? = null; var esc = false
        for (i in 0..(s.length - tok.length)) {
            val c = s[i]
            if (esc) { esc = false; continue }
            if (c == '\\' && q != null) { esc = true; continue }
            if (q != null) { if (c == q) q = null; continue }
            when (c) {
                '"', '\'' -> q = c
                '(' -> paren++
                ')' -> paren--
                '[' -> brack++
                ']' -> brack--
                '{' -> brace++
                '}' -> brace--
                else -> if (paren == 0 && brack == 0 && brace == 0 && s.startsWith(tok, i)) return i
            }
        }
        return -1
    }

    private fun findTopLevelKeyword(s: String, kw: String): Int? {
        val idx = findTopLevelToken(s, kw)
        return if (idx >= 0) idx else null
    }

    private fun findRightmostTopLevelOp(s: String, ops: List<String>): Pair<Int, String>? {
        var paren = 0; var brack = 0; var brace = 0
        var q: Char? = null; var esc = false
        var best: Pair<Int, String>? = null
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (esc) { esc = false; i++; continue }
            if (c == '\\' && q != null) { esc = true; i++; continue }
            if (q != null) { if (c == q) q = null; i++; continue }
            when (c) {
                '"', '\'' -> q = c
                '(' -> paren++
                ')' -> paren--
                '[' -> brack++
                ']' -> brack--
                '{' -> brace++
                '}' -> brace--
                else -> if (paren == 0 && brack == 0 && brace == 0) {
                    val matched = ops.firstOrNull { s.startsWith(it, i) }
                    if (matched != null) {
                        best = i to matched
                        i += matched.length
                        continue
                    }
                }
            }
            i++
        }
        return best
    }

    private fun findCallOpenParen(s: String): Int {
        var depth = 0; var q: Char? = null
        for (i in s.lastIndex downTo 0) {
            val c = s[i]
            if (q != null) { if (c == q) q = null; continue }
            if (c == '"' || c == '\'') { q = c; continue }
            if (c == ')') depth++
            else if (c == '(') {
                depth--
                if (depth == 0) return i
            }
        }
        return -1
    }

    private fun findIndexOpenBracket(s: String): Int {
        var depth = 0; var q: Char? = null
        for (i in s.lastIndex downTo 0) {
            val c = s[i]
            if (q != null) { if (c == q) q = null; continue }
            if (c == '"' || c == '\'') { q = c; continue }
            if (c == ']') depth++
            else if (c == '[') {
                depth--
                if (depth == 0) return i
            }
        }
        return -1
    }
}
