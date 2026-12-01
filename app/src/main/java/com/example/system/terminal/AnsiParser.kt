package com.example.system.terminal

import com.example.model.AnsiSpan
import com.example.model.AnsiTerminalLine
import java.util.UUID
import kotlin.math.roundToLong

object AnsiParser {

    private val ansiRegex = Regex("\u001B\\[([0-9;]*)([A-Za-z])")
    private val urlRegex = Regex("https?://[\\w\\-._~:/?#\\[\\]@!$&'()*+,;=%]+")

    // Classic xterm / Windows Terminal Campbell + Termux vibrant 16 colors (ARGB)
    private val base16 = longArrayOf(
        0xFF0C0C0C, // 0 Black
        0xFFC50F1F, // 1 Red
        0xFF13A10E, // 2 Green
        0xFFC19C00, // 3 Yellow
        0xFF0037DA, // 4 Blue
        0xFF881798, // 5 Magenta
        0xFF3A96DD, // 6 Cyan
        0xFFCCCCCC, // 7 White
        0xFF767676, // 8 Bright Black
        0xFFE74856, // 9 Bright Red
        0xFF16C60C, // 10 Bright Green
        0xFFF9F1A5, // 11 Bright Yellow
        0xFF3B78FF, // 12 Bright Blue
        0xFFB4009E, // 13 Bright Magenta
        0xFF61D6D6, // 14 Bright Cyan
        0xFFF2F2F2  // 15 Bright White
    )

    private data class StyleState(
        val fg: Long? = null,
        val bg: Long? = null,
        val bold: Boolean = false,
        val dim: Boolean = false,
        val italic: Boolean = false,
        val underline: Boolean = false,
        val inverse: Boolean = false
    )

    fun color256(code: Int): Long {
        if (code in 0..15) return base16[code]
        if (code in 16..231) {
            val idx = code - 16
            val r = idx / 36
            val g = (idx % 36) / 6
            val b = idx % 6
            val steps = intArrayOf(0, 95, 135, 175, 215, 255)
            return (0xFFL shl 24) or (steps[r].toLong() shl 16) or (steps[g].toLong() shl 8) or steps[b].toLong()
        }
        val gray = ((code - 232).coerceIn(0, 23) * 10 + 8).toLong()
        return (0xFFL shl 24) or (gray shl 16) or (gray shl 8) or gray
    }

    fun rgbColor(r: Int, g: Int, b: Int): Long {
        return (0xFFL shl 24) or
            (r.coerceIn(0, 255).toLong() shl 16) or
            (g.coerceIn(0, 255).toLong() shl 8) or
            b.coerceIn(0, 255).toLong()
    }

    fun parseLine(rawLine: String): AnsiTerminalLine {
        // Handle carriage return overwrites (common in curl / progress bars)
        val normalized = if ('\r' in rawLine) {
            rawLine.substringAfterLast('\r')
        } else {
            rawLine
        }

        val spans = mutableListOf<AnsiSpan>()
        val cleanText = StringBuilder()
        var state = StyleState()
        var cursor = 0

        for (match in ansiRegex.findAll(normalized)) {
            if (match.range.first > cursor) {
                val chunk = normalized.substring(cursor, match.range.first)
                cleanText.append(chunk)
                appendChunkWithUrls(spans, chunk, state)
            }
            val command = match.groupValues[2]
            if (command == "m") {
                state = applySgr(state, match.groupValues[1])
            }
            cursor = match.range.last + 1
        }
        if (cursor < normalized.length) {
            val tail = normalized.substring(cursor)
            cleanText.append(tail)
            appendChunkWithUrls(spans, tail, state)
        }

        if (spans.isEmpty()) {
            spans.add(AnsiSpan(text = ""))
        }

        return AnsiTerminalLine(
            id = UUID.randomUUID().toString(),
            spans = spans,
            rawText = cleanText.toString()
        )
    }

    fun parseLines(multilineText: String): List<AnsiTerminalLine> {
        return multilineText.split('\n').map { parseLine(it) }
    }

    private fun appendChunkWithUrls(
        out: MutableList<AnsiSpan>,
        chunk: String,
        state: StyleState
    ) {
        if (chunk.isEmpty()) return
        val effFg = if (state.inverse) (state.bg ?: 0xFF0C0C0CL) else state.fg
        val effBg = if (state.inverse) (state.fg ?: 0xFFF2F2F2L) else state.bg
        var pos = 0
        for (urlMatch in urlRegex.findAll(chunk)) {
            if (urlMatch.range.first > pos) {
                out.add(
                    AnsiSpan(
                        text = chunk.substring(pos, urlMatch.range.first),
                        fgColorArgb = effFg,
                        bgColorArgb = effBg,
                        isBold = state.bold,
                        isItalic = state.italic,
                        isUnderline = state.underline,
                        isDim = state.dim
                    )
                )
            }
            out.add(
                AnsiSpan(
                    text = urlMatch.value,
                    fgColorArgb = effFg ?: 0xFF4CC2FFL,
                    bgColorArgb = effBg,
                    isBold = state.bold,
                    isItalic = state.italic,
                    isUnderline = true,
                    isDim = state.dim,
                    linkUrl = urlMatch.value
                )
            )
            pos = urlMatch.range.last + 1
        }
        if (pos < chunk.length) {
            out.add(
                AnsiSpan(
                    text = chunk.substring(pos),
                    fgColorArgb = effFg,
                    bgColorArgb = effBg,
                    isBold = state.bold,
                    isItalic = state.italic,
                    isUnderline = state.underline,
                    isDim = state.dim
                )
            )
        }
    }

    private fun applySgr(initial: StyleState, rawParams: String): StyleState {
        if (rawParams.isEmpty()) return StyleState()
        val codes = rawParams.split(';').mapNotNull { it.toIntOrNull() }
        if (codes.isEmpty()) return StyleState()

        var s = initial
        var i = 0
        while (i < codes.size) {
            when (val c = codes[i]) {
                0 -> s = StyleState()
                1 -> s = s.copy(bold = true)
                2 -> s = s.copy(dim = true)
                3 -> s = s.copy(italic = true)
                4 -> s = s.copy(underline = true)
                7 -> s = s.copy(inverse = true)
                22 -> s = s.copy(bold = false, dim = false)
                23 -> s = s.copy(italic = false)
                24 -> s = s.copy(underline = false)
                27 -> s = s.copy(inverse = false)
                in 30..37 -> s = s.copy(fg = base16[c - 30])
                39 -> s = s.copy(fg = null)
                in 40..47 -> s = s.copy(bg = base16[c - 40])
                49 -> s = s.copy(bg = null)
                in 90..97 -> s = s.copy(fg = base16[(c - 90) + 8])
                in 100..107 -> s = s.copy(bg = base16[(c - 100) + 8])
                38 -> {
                    if (i + 2 < codes.size && codes[i + 1] == 5) {
                        s = s.copy(fg = color256(codes[i + 2]))
                        i += 2
                    } else if (i + 4 < codes.size && codes[i + 1] == 2) {
                        s = s.copy(fg = rgbColor(codes[i + 2], codes[i + 3], codes[i + 4]))
                        i += 4
                    }
                }
                48 -> {
                    if (i + 2 < codes.size && codes[i + 1] == 5) {
                        s = s.copy(bg = color256(codes[i + 2]))
                        i += 2
                    } else if (i + 4 < codes.size && codes[i + 1] == 2) {
                        s = s.copy(bg = rgbColor(codes[i + 2], codes[i + 3], codes[i + 4]))
                        i += 4
                    }
                }
            }
            i++
        }
        return s
    }

    fun containsClearScreen(text: String): Boolean =
        text.contains("\u001B[2J") || text.contains("\u001B[H\u001B[2J") || text.contains("\u001Bc")

    fun green(text: String): String = "\u001B[92m$text\u001B[0m"
    fun cyan(text: String): String = "\u001B[96m$text\u001B[0m"
    fun yellow(text: String): String = "\u001B[93m$text\u001B[0m"
    fun red(text: String): String = "\u001B[91m$text\u001B[0m"
    fun blue(text: String): String = "\u001B[94m$text\u001B[0m"
    fun magenta(text: String): String = "\u001B[95m$text\u001B[0m"
    fun dim(text: String): String = "\u001B[90m$text\u001B[0m"
    fun bold(text: String): String = "\u001B[1m$text\u001B[0m"
}
