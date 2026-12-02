package com.example.system.terminal

import java.io.File

data class RedirectionSpec(
    val command: String,
    val stdoutFile: String? = null,
    val stdoutAppend: Boolean = false,
    val stderrFile: String? = null,
    val stderrAppend: Boolean = false,
    val stderrToStdout: Boolean = false,
    val stdinFile: String? = null
)

object ShellCommandParser {

    fun looksLikeCompoundBashScript(input: String): Boolean {
        val t = input.trim()
        if (t.contains('\n')) return true
        if (t.contains("$(") || t.contains('`') || t.contains("<<")) return true
        val lower = t.lowercase()
        return lower.startsWith("if ") ||
            lower.startsWith("for ") ||
            lower.startsWith("while ") ||
            lower.startsWith("case ") ||
            lower.startsWith("function ") ||
            lower.startsWith("source ") ||
            lower.startsWith(". ")
    }

    fun expandAliasesAndEnv(
        raw: String,
        envVars: Map<String, String>,
        aliases: Map<String, String>
    ): String {
        val trimmed = raw.trimStart()
        val firstWord = trimmed.substringBefore(' ')
        var expanded = if (firstWord in aliases && !trimmed.startsWith("alias ") && !trimmed.startsWith("unalias ")) {
            aliases[firstWord] + trimmed.removePrefix(firstWord)
        } else {
            raw
        }
        // Sort keys by length descending so $FOO_BAR matches before $FOO
        envVars.entries.sortedByDescending { it.key.length }.forEach { (k, v) ->
            expanded = expanded.replace("\${$k}", v).replace("\$$k", v)
        }
        return expanded
    }

    fun tokenizeShellArgs(input: String): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var quote: Char? = null
        var escaped = false
        for (c in input) {
            when {
                escaped -> {
                    cur.append(c)
                    escaped = false
                }
                c == '\\' && quote != '\'' -> escaped = true
                quote != null -> if (c == quote) quote = null else cur.append(c)
                c == '\'' || c == '"' -> quote = c
                c.isWhitespace() -> if (cur.isNotEmpty()) {
                    out.add(cur.toString())
                    cur.clear()
                }
                else -> cur.append(c)
            }
        }
        if (cur.isNotEmpty()) out.add(cur.toString())
        return out
    }

    fun expandTokenGlobs(tokens: List<String>, resolvePath: (String) -> File): List<String> {
        if (tokens.isEmpty()) return tokens
        val out = mutableListOf(tokens.first())
        tokens.drop(1).forEach { tok ->
            if (!tok.contains('*') && !tok.contains('?')) {
                out.add(tok)
            } else {
                val hasDir = tok.contains('/')
                val dirPart = if (hasDir) tok.substringBeforeLast('/').ifEmpty { "/" } else "."
                val pat = if (hasDir) tok.substringAfterLast('/') else tok
                val dir = resolvePath(dirPart)
                val regex = Regex("^" + Regex.escape(pat).replace("\\*", ".*").replace("\\?", ".") + "$")
                val matches = dir.listFiles()
                    ?.filter { regex.matches(it.name) }
                    ?.sortedBy { it.name }
                    ?.map { if (hasDir) "$dirPart/${it.name}".replace("//", "/") else it.name }
                    .orEmpty()
                if (matches.isEmpty()) out.add(tok) else out.addAll(matches)
            }
        }
        return out
    }

    fun splitChainedCommands(input: String): List<Pair<String, String>> {
        val result = mutableListOf<Pair<String, String>>()
        val buf = StringBuilder()
        var quote: Char? = null
        var nextOp = ""
        var i = 0
        while (i < input.length) {
            val c = input[i]
            if (quote != null) {
                if (c == quote) quote = null
                buf.append(c)
                i++
                continue
            }
            if (c == '\'' || c == '"') {
                quote = c
                buf.append(c)
                i++
                continue
            }
            if (c == ';') {
                val seg = buf.toString().trim()
                if (seg.isNotEmpty()) result.add(nextOp to seg)
                buf.clear()
                nextOp = ";"
                i++
                continue
            }
            if (i + 1 < input.length && ((c == '&' && input[i + 1] == '&') || (c == '|' && input[i + 1] == '|'))) {
                val op = input.substring(i, i + 2)
                val seg = buf.toString().trim()
                if (seg.isNotEmpty()) result.add(nextOp to seg)
                buf.clear()
                nextOp = op
                i += 2
                continue
            }
            buf.append(c)
            i++
        }
        val tail = buf.toString().trim()
        if (tail.isNotEmpty()) result.add(nextOp to tail)
        return result
    }

    fun splitByPipeOutsideQuotes(input: String): List<String> {
        val parts = mutableListOf<String>()
        val buf = StringBuilder()
        var quote: Char? = null
        for (c in input) {
            if (quote != null) {
                if (c == quote) quote = null
                buf.append(c)
            } else if (c == '\'' || c == '"') {
                quote = c
                buf.append(c)
            } else if (c == '|') {
                parts.add(buf.toString())
                buf.clear()
            } else {
                buf.append(c)
            }
        }
        if (buf.isNotEmpty()) parts.add(buf.toString())
        return parts
    }

    fun extractRedirections(input: String): RedirectionSpec {
        var working = input.trim()
        var stdoutFile: String? = null
        var stdoutAppend = false
        var stderrFile: String? = null
        var stderrAppend = false
        var stderrToStdout = false
        var stdinFile: String? = null

        // Check 2>&1
        if (working.contains("2>&1")) {
            stderrToStdout = true
            working = working.replace("2>&1", " ").trim()
        }

        // Token-aware redirection extraction
        val tokens = mutableListOf<String>()
        val cur = StringBuilder()
        var quote: Char? = null
        for (c in working) {
            if (quote != null) {
                cur.append(c)
                if (c == quote) quote = null
            } else if (c == '\'' || c == '"') {
                quote = c
                cur.append(c)
            } else if (c.isWhitespace()) {
                if (cur.isNotEmpty()) {
                    tokens.add(cur.toString())
                    cur.clear()
                }
            } else {
                cur.append(c)
            }
        }
        if (cur.isNotEmpty()) tokens.add(cur.toString())

        val cleanTokens = mutableListOf<String>()
        var idx = 0
        while (idx < tokens.size) {
            val t = tokens[idx]
            when {
                (t == ">>" || t == ">" || t == "1>" || t == "1>>") && idx + 1 < tokens.size -> {
                    stdoutAppend = t.endsWith(">>")
                    stdoutFile = tokens[++idx].trim('"', '\'')
                }
                (t == "2>" || t == "2>>") && idx + 1 < tokens.size -> {
                    stderrAppend = t.endsWith(">>")
                    stderrFile = tokens[++idx].trim('"', '\'')
                }
                (t == "&>" || t == "&>>") && idx + 1 < tokens.size -> {
                    stdoutAppend = t.endsWith(">>")
                    val target = tokens[++idx].trim('"', '\'')
                    stdoutFile = target
                    stderrToStdout = true
                }
                t == "<" && idx + 1 < tokens.size -> {
                    stdinFile = tokens[++idx].trim('"', '\'')
                }
                t.startsWith(">>") && t.length > 2 -> {
                    stdoutAppend = true
                    stdoutFile = t.removePrefix(">>").trim('"', '\'')
                }
                t.startsWith(">") && t.length > 1 -> {
                    stdoutAppend = false
                    stdoutFile = t.removePrefix(">").trim('"', '\'')
                }
                t.startsWith("2>>") && t.length > 3 -> {
                    stderrAppend = true
                    stderrFile = t.removePrefix("2>>").trim('"', '\'')
                }
                t.startsWith("2>") && t.length > 2 -> {
                    stderrAppend = false
                    stderrFile = t.removePrefix("2>").trim('"', '\'')
                }
                t.startsWith("<") && t.length > 1 -> {
                    stdinFile = t.removePrefix("<").trim('"', '\'')
                }
                else -> cleanTokens.add(t)
            }
            idx++
        }

        return RedirectionSpec(
            command = cleanTokens.joinToString(" "),
            stdoutFile = stdoutFile,
            stdoutAppend = stdoutAppend,
            stderrFile = stderrFile,
            stderrAppend = stderrAppend,
            stderrToStdout = stderrToStdout,
            stdinFile = stdinFile
        )
    }
}
