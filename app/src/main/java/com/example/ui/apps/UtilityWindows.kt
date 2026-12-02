package com.example.ui.apps

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WrapText
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.NotepadTabItem
import com.example.ui.components.OsInWindowDialog
import com.example.ui.components.Win11FluentButton
import com.example.ui.components.Win11TextBox
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalWin11Palette

@Composable
fun NotepadWindow(
    text: String,
    currentFilePath: String,
    onTextChange: (String) -> Unit,
    onNewNote: () -> Unit,
    onSave: (String?) -> Unit,
    tabs: List<NotepadTabItem> = listOf(
        NotepadTabItem(
            id = "default_tab",
            title = if (currentFilePath.isBlank()) "Untitled.txt" else currentFilePath.substringAfterLast('/'),
            filePath = currentFilePath,
            content = text
        )
    ),
    activeTabId: String = tabs.firstOrNull()?.id.orEmpty(),
    onSelectTab: (String) -> Unit = {},
    onAddTab: () -> Unit = onNewNote,
    onCloseTab: (String) -> Unit = {}
) {
    val pal = LocalWin11Palette.current
    var showSaveAsDialog by remember { mutableStateOf(false) }
    var showFindBar by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var replaceQuery by remember { mutableStateOf("") }
    var wordWrap by remember { mutableStateOf(true) }
    var markdownPreview by remember { mutableStateOf(false) }
    var fontSizeSp by remember { mutableFloatStateOf(14f) }

    val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.firstOrNull()
    val effectiveText = activeTab?.content ?: text
    val effectivePath = activeTab?.filePath ?: currentFilePath

    val matchCount = remember(effectiveText, findQuery) {
        if (findQuery.isBlank()) 0
        else Regex.escape(findQuery).toRegex(RegexOption.IGNORE_CASE).findAll(effectiveText).count()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(pal.windowSurface)
            .testTag("notepad_window")
    ) {
        // Multi-Tab Strip
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(if (pal.isDark) Color(0xFF181818) else Color(0xFFE5E8ED))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .testTag("notepad_tab_strip")
        ) {
            tabs.forEach { tab ->
                val active = tab.id == activeTab?.id
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                        .background(if (active) pal.subtleFill else Color.Transparent)
                        .border(
                            width = if (active) 1.dp else 0.dp,
                            color = if (active) pal.glassBorder else Color.Transparent,
                            shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 2.dp, bottomEnd = 2.dp)
                        )
                        .clickable { onSelectTab(tab.id) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Rounded.Description, contentDescription = null, tint = if (active) pal.accent else pal.textSecondary, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (tab.isDirty) "${tab.title} *" else tab.title,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (active) pal.textPrimary else pal.textSecondary,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close ${tab.title}",
                        tint = pal.textSecondary,
                        modifier = Modifier
                            .size(13.dp)
                            .clickable { onCloseTab(tab.id) }
                    )
                }
            }
            IconButton(
                onClick = onAddTab,
                modifier = Modifier.size(26.dp).testTag("notepad_add_tab_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "New Tab", tint = pal.accent, modifier = Modifier.size(15.dp))
            }
        }

        // Toolbar Strip
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(pal.subtleFill)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 5.dp)
        ) {
            Win11FluentButton(
                text = "Save",
                isPrimary = true,
                icon = Icons.Rounded.Save,
                onClick = {
                    if (effectivePath.isBlank()) showSaveAsDialog = true else onSave(null)
                },
                testTag = "notepad_save_button"
            )
            Win11FluentButton(
                text = "Save As",
                isPrimary = false,
                onClick = { showSaveAsDialog = true },
                testTag = "notepad_save_as_button"
            )
            IconButton(
                onClick = { showFindBar = !showFindBar },
                modifier = Modifier.size(30.dp).testTag("notepad_find_toggle")
            ) {
                Icon(
                    Icons.Rounded.FindReplace,
                    contentDescription = "Find & Replace",
                    tint = if (showFindBar) pal.accent else pal.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
            IconButton(
                onClick = { wordWrap = !wordWrap },
                modifier = Modifier.size(30.dp).testTag("notepad_wrap_toggle")
            ) {
                Icon(
                    Icons.Rounded.WrapText,
                    contentDescription = "Word Wrap",
                    tint = if (wordWrap) pal.accent else pal.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
            IconButton(
                onClick = { markdownPreview = !markdownPreview },
                modifier = Modifier.size(30.dp).testTag("notepad_preview_toggle")
            ) {
                Icon(
                    Icons.Rounded.Visibility,
                    contentDescription = "Markdown Preview",
                    tint = if (markdownPreview) pal.accent else pal.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
            IconButton(onClick = { fontSizeSp = (fontSizeSp - 1f).coerceAtLeast(10f) }, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.ZoomOut, contentDescription = "Decrease font", tint = pal.textSecondary, modifier = Modifier.size(15.dp))
            }
            IconButton(onClick = { fontSizeSp = (fontSizeSp + 1f).coerceAtMost(26f) }, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.ZoomIn, contentDescription = "Increase font", tint = pal.textSecondary, modifier = Modifier.size(15.dp))
            }
        }

        // Collapsible Find & Replace Bar
        AnimatedVisibility(visible = showFindBar) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(pal.controlFill)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Win11TextBox(
                    value = findQuery,
                    onValueChange = { findQuery = it },
                    placeholder = "Find...",
                    modifier = Modifier.weight(1f),
                    testTag = "notepad_find_input"
                )
                Win11TextBox(
                    value = replaceQuery,
                    onValueChange = { replaceQuery = it },
                    placeholder = "Replace...",
                    modifier = Modifier.weight(1f),
                    testTag = "notepad_replace_input"
                )
                Text(
                    text = "$matchCount hits",
                    style = MaterialTheme.typography.labelSmall,
                    color = pal.textSecondary
                )
                Win11FluentButton(
                    text = "Replace All",
                    isPrimary = false,
                    enabled = findQuery.isNotEmpty() && matchCount > 0,
                    onClick = {
                        val updated = effectiveText.replace(findQuery, replaceQuery, ignoreCase = true)
                        onTextChange(updated)
                    },
                    testTag = "notepad_replace_all_button"
                )
            }
        }

        HorizontalDivider(color = pal.glassBorder)

        // Editor or Markdown Preview Surface
        if (markdownPreview) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(pal.windowSurface)
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp)
            ) {
                effectiveText.lines().forEach { line ->
                    val trimmed = line.trimStart()
                    when {
                        trimmed.startsWith("### ") -> Text(
                            text = trimmed.removePrefix("### "),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = pal.accent
                        )
                        trimmed.startsWith("## ") -> Text(
                            text = trimmed.removePrefix("## "),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = pal.textPrimary
                        )
                        trimmed.startsWith("# ") -> Text(
                            text = trimmed.removePrefix("# "),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = pal.accent
                        )
                        trimmed.startsWith("- ") || trimmed.startsWith("* ") -> Text(
                            text = "•  ${trimmed.drop(2)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = pal.textPrimary
                        )
                        trimmed.startsWith("```") -> Unit
                        else -> Text(
                            text = line.replace("`", ""),
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = fontSizeSp.sp),
                            color = pal.textPrimary
                        )
                    }
                }
            }
        } else {
            val vScroll = rememberScrollState()
            val hScroll = rememberScrollState()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(pal.subtleFill)
                    .verticalScroll(vScroll)
                    .then(if (!wordWrap) Modifier.horizontalScroll(hScroll) else Modifier)
                    .padding(14.dp)
            ) {
                BasicTextField(
                    value = effectiveText,
                    onValueChange = onTextChange,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = fontSizeSp.sp,
                        color = pal.textPrimary,
                        lineHeight = (fontSizeSp + 6f).sp
                    ),
                    cursorBrush = SolidColor(pal.accent),
                    modifier = Modifier.fillMaxSize().testTag("notepad_editor")
                )
            }
        }

        HorizontalDivider(color = pal.glassBorder)

        // Win11 Notepad Status Footer
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .background(if (pal.isDark) Color(0xFF1C1C1C) else Color(0xFFE5E8ED))
                .padding(horizontal = 12.dp, vertical = 5.dp)
        ) {
            Text(
                text = "Ln ${effectiveText.lines().size}, Col ${effectiveText.substringAfterLast('\n').length + 1}   |   ${effectiveText.length} chars",
                style = MaterialTheme.typography.labelSmall,
                color = pal.textSecondary
            )
            Text(
                text = "${if (wordWrap) "Wrap" else "No Wrap"}   •   ${fontSizeSp.toInt()}pt   •   UTF-8",
                style = MaterialTheme.typography.labelSmall,
                color = pal.textSecondary
            )
        }
    }

    if (showSaveAsDialog) {
        var fileName by remember { mutableStateOf("Document.txt") }
        OsInWindowDialog(
            onDismissRequest = { showSaveAsDialog = false },
            title = { Text("Save As") },
            text = {
                Win11TextBox(
                    value = fileName,
                    onValueChange = { fileName = it },
                    singleLine = true,
                    label = "File name",
                    onSubmit = {
                        onSave(fileName)
                        showSaveAsDialog = false
                    }
                )
            },
            confirmButton = {
                Win11FluentButton(
                    text = "Save",
                    isPrimary = true,
                    onClick = {
                        onSave(fileName)
                        showSaveAsDialog = false
                    }
                )
            },
            dismissButton = {
                Win11FluentButton(
                    text = "Cancel",
                    isPrimary = false,
                    onClick = { showSaveAsDialog = false }
                )
            }
        )
    }
}

@Composable
fun CalculatorWindow() {
    val pal = LocalWin11Palette.current
    var display by remember { mutableStateOf("0") }
    var pendingOp by remember { mutableStateOf<String?>(null) }
    var storedValue by remember { mutableDoubleStateOf(0.0) }
    var resetOnNextDigit by remember { mutableStateOf(false) }

    fun formatResult(v: Double): String {
        return if (v % 1.0 == 0.0 && v in -1e12..1e12) v.toLong().toString() else v.toString()
    }

    fun onKey(key: String) {
        when (key) {
            "C", "CE" -> {
                display = "0"
                if (key == "C") {
                    pendingOp = null
                    storedValue = 0.0
                }
                resetOnNextDigit = false
            }
            "⌫" -> {
                display = if (display.length <= 1) "0" else display.dropLast(1)
            }
            "+", "-", "×", "÷" -> {
                storedValue = display.toDoubleOrNull() ?: 0.0
                pendingOp = key
                resetOnNextDigit = true
            }
            "=" -> {
                val rhs = display.toDoubleOrNull() ?: 0.0
                val res = when (pendingOp) {
                    "+" -> storedValue + rhs
                    "-" -> storedValue - rhs
                    "×" -> storedValue * rhs
                    "÷" -> if (rhs == 0.0) Double.NaN else storedValue / rhs
                    else -> rhs
                }
                display = if (res.isNaN()) "Cannot divide by zero" else formatResult(res)
                pendingOp = null
                resetOnNextDigit = true
            }
            "." -> {
                if (resetOnNextDigit) {
                    display = "0."
                    resetOnNextDigit = false
                } else if (!display.contains(".")) {
                    display += "."
                }
            }
            "±" -> {
                if (display != "0" && !display.startsWith("Cannot")) {
                    display = if (display.startsWith("-")) display.drop(1) else "-$display"
                }
            }
            else -> {
                if (resetOnNextDigit || display == "0" || display.startsWith("Cannot")) {
                    display = key
                    resetOnNextDigit = false
                } else {
                    display += key
                }
            }
        }
    }

    val rows = listOf(
        listOf("CE", "C", "⌫", "÷"),
        listOf("7", "8", "9", "×"),
        listOf("4", "5", "6", "-"),
        listOf("1", "2", "3", "+"),
        listOf("±", "0", ".", "=")
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(pal.windowSurface)
            .padding(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
        ) {
            Icon(Icons.Rounded.Menu, contentDescription = null, tint = pal.textPrimary, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Standard", style = MaterialTheme.typography.titleMedium, color = pal.textPrimary)
        }

        Box(
            contentAlignment = Alignment.BottomEnd,
            modifier = Modifier
                .fillMaxWidth()
                .height(78.dp)
                .padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
            Column(horizontalAlignment = Alignment.End) {
                if (pendingOp != null) {
                    Text(
                        text = "${formatResult(storedValue)} $pendingOp",
                        style = MaterialTheme.typography.bodySmall,
                        color = pal.textSecondary
                    )
                }
                Text(
                    text = display,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = if (display.length > 12) 22.sp else 32.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = pal.textPrimary,
                    maxLines = 1
                )
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.fillMaxWidth().weight(1f)
        ) {
            rows.forEach { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.fillMaxWidth().weight(1f)
                ) {
                    row.forEach { label ->
                        val isEquals = label == "="
                        val isFuncOrOp = label in setOf("CE", "C", "⌫", "÷", "×", "-", "+")
                        val bg = when {
                            isEquals -> pal.accent
                            isFuncOrOp -> pal.subtleFill
                            else -> pal.controlFill
                        }
                        val fg = if (isEquals) Color.Black else pal.textPrimary
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(4.dp))
                                .background(bg)
                                .border(0.5.dp, pal.glassBorder, RoundedCornerShape(4.dp))
                                .clickable { onKey(label) }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = if (isEquals) FontWeight.Bold else FontWeight.Medium,
                                color = fg,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}
