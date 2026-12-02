package com.example.system.terminal

import java.io.File

class BashScriptEvaluator(
    private val resolvePath: (String) -> File,
    private val envProvider: () -> MutableMap<String, String>,
    private val aliasProvider: () -> MutableMap<String, String>,
    private val executePipeline: suspend (commandLine: String, stdinOverride: String?) -> Pair<Int, List<String>>
) {
    private val functions = linkedMapOf<String, List<String>>()

    suspend fun evaluateScript(
        scriptText: String,
        scriptArgs: List<String> = emptyList(),
        initialStdin: String? = null
    ): Pair<Int, List<String>> {
        val env = envProvider()
        val prevArgs = mapOf(
            "@" to env["@"],
            "#" to env["#"],
            "1" to env["1"],
            "2" to env["2"],
            "3" to env["3"],
            "4" to env["4"]
        )
        env["@"] = scriptArgs.joinToString(" ")
        env["#"] = scriptArgs.size.toString()
        scriptArgs.forEachIndexed { idx, a -> env[(idx + 1).toString()] = a }

        return try {
            val logicalLines = splitBashLogicalLines(scriptText)
            execStatementList(logicalLines, initialStdin)
        } finally {
            prevArgs.forEach { (k, v) -> if (v == null) env.remove(k) else env[k] = v }
        }
    }

    suspend fun execStatementList(
        lines: List<String>,
        stdinOverride: String? = null
    ): Pair<Int, List<String>> {
        val output = mutableListOf<String>()
        var lastExit = 0
        var i = 0
        while (i < lines.size) {
            val raw = lines[i].trim()
            if (raw.isEmpty() || raw.startsWith("#")) {
                i++
                continue
            }

            // Heredoc: cmd << EOF ... EOF
            val heredocMatch = Regex("^(.*?)<<-?\\s*'?([A-Za-z0-9_]+)'?\\s*$").matchEntire(raw)
            if (heredocMatch != null) {
                val cmdPart = heredocMatch.groupValues[1].trim()
                val marker = heredocMatch.groupValues[2]
                val body = mutableListOf<String>()
                var j = i + 1
                while (j < lines.size && lines[j].trim() != marker) {
                    body.add(lines[j])
                    j++
                }
                val (code, res) = executePipeline(cmdPart, body.joinToString("\n"))
                lastExit = code
                envProvider()["?"] = code.toString()
                output.addAll(res)
                i = (j + 1).coerceAtMost(lines.size)
                continue
            }

            // Function definition: foo() { ... } or function foo { ... }
            val fnMatch = Regex("^(?:function\\s+)?([A-Za-z_][A-Za-z0-9_]*)\\s*(?:\\(\\))?\\s*\\{\\s*$").matchEntire(raw)
            if (fnMatch != null) {
                val fnName = fnMatch.groupValues[1]
                val (fnBody, nextIdx) = collectBraceBlock(lines, i + 1)
                functions[fnName] = fnBody
                i = nextIdx
                continue
            }

            // if ... then ... [elif ... then ...] [else ...] fi
            if (raw.startsWith("if ") || raw == "if") {
                val (code, res, nextIdx) = handleIfBlock(lines, i)
                lastExit = code
                envProvider()["?"] = code.toString()
                output.addAll(res)
                i = nextIdx
                continue
            }

            // for var in items; do ... done
            if (raw.startsWith("for ") && (raw.contains(" in ") || raw.contains(";"))) {
                val (code, res, nextIdx) = handleForBlock(lines, i)
                lastExit = code
                envProvider()["?"] = code.toString()
                output.addAll(res)
                i = nextIdx
                continue
            }

            // while cond; do ... done
            if (raw.startsWith("while ")) {
                val (code, res, nextIdx) = handleWhileBlock(lines, i)
                lastExit = code
                envProvider()["?"] = code.toString()
                output.addAll(res)
                i = nextIdx
                continue
            }

            // case expr in ... esac
            if (raw.startsWith("case ") && raw.contains(" in")) {
                val (code, res, nextIdx) = handleCaseBlock(lines, i)
                lastExit = code
                envProvider()["?"] = code.toString()
                output.addAll(res)
                i = nextIdx
                continue
            }

            // source / . <script>
            if (raw.startsWith("source ") || raw.startsWith(". ")) {
                val targetPath = raw.substringAfter(' ').trim().trim('"', '\'')
                val file = resolvePath(targetPath)
                if (file.exists() && file.isFile) {
                    val (code, res) = evaluateScript(file.readText())
                    lastExit = code
                    envProvider()["?"] = code.toString()
                    output.addAll(res)
                } else {
                    lastExit = 1
                    output.add(AnsiParser.red("bash: $targetPath: No such file or directory"))
                }
                i++
                continue
            }

            // Function invocation check
            val firstTok = raw.substringBefore(' ')
            val fnBody = functions[firstTok]
            if (fnBody != null) {
                val argExpr = expandCommandSubstitutions(raw.removePrefix(firstTok).trim()).let { expandEnvOnly(it) }
                val fnArgs = tokenizeSimple(argExpr)
                val (code, res) = evaluateScript(fnBody.joinToString("\n"), fnArgs, stdinOverride)
                lastExit = code
                envProvider()["?"] = code.toString()
                output.addAll(res)
                i++
                continue
            }

            // Assignment: VAR=value (without spaces around =)
            val assignMatch = Regex("^([A-Za-z_][A-Za-z0-9_]*)=(.*)$").matchEntire(raw)
            if (assignMatch != null && !raw.startsWith("export ")) {
                val key = assignMatch.groupValues[1]
                val valRaw = assignMatch.groupValues[2].trim()
                val expanded = expandCommandSubstitutions(valRaw.trim('"', '\''))
                envProvider()[key] = expanded
                lastExit = 0
                envProvider()["?"] = "0"
                i++
                continue
            }

            // Normal chained command (&&, ||, ;)
            val substituted = expandCommandSubstitutions(raw)
            val chains = splitChained(substituted)
            for ((op, seg) in chains) {
                if (op == "&&" && lastExit != 0) continue
                if (op == "||" && lastExit == 0) continue
                val (code, res) = executePipeline(seg, stdinOverride)
                lastExit = code
                envProvider()["?"] = code.toString()
                output.addAll(res)
            }
            i++
        }
        return lastExit to output
    }

    private suspend fun handleIfBlock(lines: List<String>, startIdx: Int): Triple<Int, List<String>, Int> {
        val branches = mutableListOf<Pair<String?, MutableList<String>>>()
        var i = startIdx
        var currentCond: String? = extractCondition(lines[i], "if ")
        var currentBody = mutableListOf<String>()
        var depth = 0
        i++
        while (i < lines.size) {
            val t = lines[i].trim()
            if (t.startsWith("if ") || t == "if") {
                depth++
                currentBody.add(t)
            } else if (depth > 0 && t == "fi") {
                depth--
                currentBody.add(t)
            } else if (depth == 0 && t == "then") {
                // Skip standalone 'then'
            } else if (depth == 0 && t.startsWith("elif ")) {
                branches.add(currentCond to currentBody)
                currentCond = extractCondition(t, "elif ")
                currentBody = mutableListOf()
            } else if (depth == 0 && t == "else") {
                branches.add(currentCond to currentBody)
                currentCond = null
                currentBody = mutableListOf()
            } else if (depth == 0 && t == "fi") {
                branches.add(currentCond to currentBody)
                i++
                break
            } else {
                currentBody.add(t)
            }
            i++
        }
        for ((cond, body) in branches) {
            val matched = if (cond == null) true else evalCondition(cond) == 0
            if (matched) {
                val (code, res) = execStatementList(body)
                return Triple(code, res, i)
            }
        }
        return Triple(0, emptyList(), i)
    }

    private suspend fun handleForBlock(lines: List<String>, startIdx: Int): Triple<Int, List<String>, Int> {
        val header = lines[startIdx].trim()
        val afterFor = header.removePrefix("for ").trim()
        val varName = afterFor.substringBefore(" in ").trim()
        val itemsPart = afterFor.substringAfter(" in ", "")
            .substringBefore("; do").substringBefore(";").trim()
        val (body, nextIdx) = collectDoDoneBlock(lines, startIdx + 1)
        val expandedItems = expandCommandSubstitutions(itemsPart)
            .split(Regex("\\s+")).filter { it.isNotEmpty() }
            .flatMap { expandGlobs(it) }
        val out = mutableListOf<String>()
        var lastExit = 0
        for (item in expandedItems) {
            envProvider()[varName] = item
            val (code, res) = execStatementList(body)
            lastExit = code
            out.addAll(res)
        }
        return Triple(lastExit, out, nextIdx)
    }

    private suspend fun handleWhileBlock(lines: List<String>, startIdx: Int): Triple<Int, List<String>, Int> {
        val cond = lines[startIdx].trim().removePrefix("while ").substringBefore("; do").substringBefore(";").trim()
        val (body, nextIdx) = collectDoDoneBlock(lines, startIdx + 1)
        val out = mutableListOf<String>()
        var lastExit = 0
        var guard = 0
        while (guard++ < 500 && evalCondition(cond) == 0) {
            val (code, res) = execStatementList(body)
            lastExit = code
            out.addAll(res)
        }
        return Triple(lastExit, out, nextIdx)
    }

    private suspend fun handleCaseBlock(lines: List<String>, startIdx: Int): Triple<Int, List<String>, Int> {
        val header = lines[startIdx].trim()
        val rawWord = header.removePrefix("case ").substringBefore(" in").trim()
        val word = expandCommandSubstitutions(rawWord).let { expandEnvOnly(it) }.trim('"', '\'')
        val out = mutableListOf<String>()
        var lastExit = 0
        var i = startIdx + 1
        var matchedDone = false
        while (i < lines.size) {
            val t = lines[i].trim()
            if (t == "esac") { i++; break }
            if (!matchedDone && t.contains(')')) {
                val pattern = t.substringBefore(')').trim()
                val rest = t.substringAfter(')').trim()
                val armLines = mutableListOf<String>()
                if (rest.isNotEmpty() && rest != ";;") armLines.add(rest.removeSuffix(";;").trim())
                if (!t.endsWith(";;")) {
                    i++
                    while (i < lines.size && lines[i].trim() != "esac" && !lines[i].trim().endsWith(";;")) {
                        armLines.add(lines[i].trim())
                        i++
                    }
                    if (i < lines.size && lines[i].trim().endsWith(";;")) {
                        val last = lines[i].trim().removeSuffix(";;").trim()
                        if (last.isNotEmpty()) armLines.add(last)
                    }
                }
                val patOptions = pattern.split('|').map { it.trim().trim('"', '\'') }
                val hits = patOptions.any { pat ->
                    if (pat == "*") true
                    else Regex("^" + Regex.escape(pat).replace("\\*", ".*").replace("\\?", ".") + "$").matches(word)
                }
                if (hits) {
                    val (c, r) = execStatementList(armLines)
                    lastExit = c
                    out.addAll(r)
                    matchedDone = true
                }
            }
            i++
        }
        return Triple(lastExit, out, i)
    }

    private suspend fun evalCondition(condRaw: String): Int {
        val cond = expandCommandSubstitutions(condRaw.trim().removeSuffix("; then").removeSuffix("; do").trim())
        if (cond == "true" || cond == ":") return 0
        if (cond == "false") return 1
        if ((cond.startsWith("[") && cond.endsWith("]")) || cond.startsWith("test ")) {
            val inner = when {
                cond.startsWith("[[") && cond.endsWith("]]") -> cond.removePrefix("[[").removeSuffix("]]").trim()
                cond.startsWith("[") && cond.endsWith("]") -> cond.removePrefix("[").removeSuffix("]").trim()
                else -> cond.removePrefix("test ").trim()
            }
            return if (evalTestExpression(inner)) 0 else 1
        }
        val (code, _) = executePipeline(cond, null)
        return code
    }

    fun evalTestExpression(raw: String): Boolean {
        val expanded = expandEnvOnly(raw).trim()
        if (expanded.startsWith("! ")) return !evalTestExpression(expanded.removePrefix("! "))
        val parts = tokenizeSimple(expanded)
        return when (parts.size) {
            0 -> false
            1 -> parts[0].isNotEmpty()
            2 -> when (parts[0]) {
                "-f" -> resolvePath(parts[1]).isFile
                "-d" -> resolvePath(parts[1]).isDirectory
                "-e" -> resolvePath(parts[1]).exists()
                "-s" -> resolvePath(parts[1]).let { it.exists() && it.length() > 0 }
                "-z" -> parts[1].isEmpty()
                "-n" -> parts[1].isNotEmpty()
                else -> parts[1].isNotEmpty()
            }
            3 -> {
                val a = parts[0]; val op = parts[1]; val b = parts[2]
                when (op) {
                    "=", "==" -> a == b
                    "!=" -> a != b
                    "-eq" -> (a.toLongOrNull() ?: 0L) == (b.toLongOrNull() ?: 0L)
                    "-ne" -> (a.toLongOrNull() ?: 0L) != (b.toLongOrNull() ?: 0L)
                    "-gt" -> (a.toLongOrNull() ?: 0L) > (b.toLongOrNull() ?: 0L)
                    "-ge" -> (a.toLongOrNull() ?: 0L) >= (b.toLongOrNull() ?: 0L)
                    "-lt" -> (a.toLongOrNull() ?: 0L) < (b.toLongOrNull() ?: 0L)
                    "-le" -> (a.toLongOrNull() ?: 0L) <= (b.toLongOrNull() ?: 0L)
                    else -> false
                }
            }
            else -> false
        }
    }

    private fun tokenizeSimple(input: String): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var q: Char? = null
        for (c in input) {
            if (q != null) {
                if (c == q) q = null else cur.append(c)
            } else if (c == '"' || c == '\'') {
                q = c
            } else if (c.isWhitespace()) {
                if (cur.isNotEmpty()) { out.add(cur.toString()); cur.clear() }
            } else {
                cur.append(c)
            }
        }
        if (cur.isNotEmpty()) out.add(cur.toString())
        return out
    }

    private suspend fun expandCommandSubstitutions(input: String): String {
        var result = input
        // Handle $(...) and `...` iteratively (innermost first)
        var guard = 0
        while (guard++ < 15) {
            val dollarIdx = result.indexOf("$(")
            if (dollarIdx >= 0) {
                var depth = 0
                var endIdx = -1
                for (i in dollarIdx + 2 until result.length) {
                    if (result[i] == '(') depth++
                    else if (result[i] == ')') {
                        if (depth == 0) { endIdx = i; break }
                        depth--
                    }
                }
                if (endIdx > dollarIdx) {
                    val inner = result.substring(dollarIdx + 2, endIdx)
                    val (_, lines) = executePipeline(inner, null)
                    val replacement = lines.joinToString("\n").trimEnd('\n')
                    result = result.substring(0, dollarIdx) + replacement + result.substring(endIdx + 1)
                    continue
                }
            }
            val backtickStart = result.indexOf('`')
            if (backtickStart >= 0) {
                val backtickEnd = result.indexOf('`', backtickStart + 1)
                if (backtickEnd > backtickStart) {
                    val inner = result.substring(backtickStart + 1, backtickEnd)
                    val (_, lines) = executePipeline(inner, null)
                    val replacement = lines.joinToString("\n").trimEnd('\n')
                    result = result.substring(0, backtickStart) + replacement + result.substring(backtickEnd + 1)
                    continue
                }
            }
            break
        }
        return result
    }

    private fun expandEnvOnly(input: String): String {
        var out = input
        envProvider().entries.sortedByDescending { it.key.length }.forEach { (k, v) ->
            out = out.replace("\${$k}", v).replace("\$$k", v)
        }
        return out
    }

    fun expandGlobs(token: String): List<String> {
        if (!token.contains('*') && !token.contains('?')) return listOf(token)
        val hasDir = token.contains('/')
        val dirPath = if (hasDir) token.substringBeforeLast('/') else "."
        val pattern = if (hasDir) token.substringAfterLast('/') else token
        val dir = resolvePath(dirPath)
        val regex = Regex("^" + Regex.escape(pattern).replace("\\*", ".*").replace("\\?", ".") + "$")
        val matches = dir.listFiles()
            ?.filter { regex.matches(it.name) }
            ?.sortedBy { it.name }
            ?.map { if (hasDir) "$dirPath/${it.name}" else it.name }
            .orEmpty()
        return matches.ifEmpty { listOf(token) }
    }

    private fun extractCondition(line: String, prefix: String): String =
        line.trim().removePrefix(prefix).substringBefore("; then").substringBefore(";").trim()

    private fun collectDoDoneBlock(lines: List<String>, startIdx: Int): Pair<List<String>, Int> {
        val body = mutableListOf<String>()
        var i = startIdx
        var depth = 0
        while (i < lines.size) {
            val t = lines[i].trim()
            if (t == "do" && depth == 0 && body.isEmpty()) {
                i++
                continue
            }
            if (t.startsWith("for ") || t.startsWith("while ")) {
                depth++
                body.add(t)
            } else if (t == "done") {
                if (depth == 0) {
                    i++
                    break
                }
                depth--
                body.add(t)
            } else {
                body.add(t)
            }
            i++
        }
        return body to i
    }

    private fun collectBraceBlock(lines: List<String>, startIdx: Int): Pair<List<String>, Int> {
        val body = mutableListOf<String>()
        var i = startIdx
        var depth = 0
        while (i < lines.size) {
            val t = lines[i].trim()
            if (t.endsWith("{")) depth++
            if (t == "}") {
                if (depth == 0) { i++; break }
                depth--
            }
            body.add(t)
            i++
        }
        return body to i
    }

    private fun splitBashLogicalLines(script: String): List<String> {
        val out = mutableListOf<String>()
        script.replace("\r\n", "\n").lines().forEach { rawLine ->
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) return@forEach
            if (trimmed.startsWith("if ") || trimmed.startsWith("elif ") || trimmed.startsWith("for ") || trimmed.startsWith("while ")) {
                out.add(trimmed)
            } else {
                out.add(trimmed)
            }
        }
        return out
    }

    private fun splitChained(input: String): List<Pair<String, String>> {
        val result = mutableListOf<Pair<String, String>>()
        val buf = StringBuilder()
        var quote: Char? = null
        var nextOp = ""
        var i = 0
        while (i < input.length) {
            val c = input[i]
            if (quote != null) {
                if (c == quote) quote = null
                buf.append(c); i++; continue
            }
            if (c == '\'' || c == '"') { quote = c; buf.append(c); i++; continue }
            if (c == ';') {
                val seg = buf.toString().trim()
                if (seg.isNotEmpty()) result.add(nextOp to seg)
                buf.clear(); nextOp = ";"; i++; continue
            }
            if (i + 1 < input.length && ((c == '&' && input[i + 1] == '&') || (c == '|' && input[i + 1] == '|'))) {
                val op = input.substring(i, i + 2)
                val seg = buf.toString().trim()
                if (seg.isNotEmpty()) result.add(nextOp to seg)
                buf.clear(); nextOp = op; i += 2; continue
            }
            buf.append(c); i++
        }
        val tail = buf.toString().trim()
        if (tail.isNotEmpty()) result.add(nextOp to tail)
        return result
    }
}
