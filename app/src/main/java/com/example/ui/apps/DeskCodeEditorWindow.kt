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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CodeEditorTabItem
import com.example.model.FileItemNode
import com.example.ui.components.OsInWindowDialog
import com.example.ui.components.Win11FluentButton
import com.example.ui.components.Win11TextBox
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalWin11Palette
import java.io.File

@Composable
fun DeskCodeEditorWindow(
    workspaceRoot: String,
    workspaceFiles: List<FileItemNode>,
    tabs: List<CodeEditorTabItem>,
    activeTabId: String,
    onSelectWorkspaceRoot: (String) -> Unit,
    onRefreshTree: () -> Unit,
    onOpenFile: (String) -> Unit,
    onSelectTab: (String) -> Unit,
    onAddTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onUpdateTabContent: (String, String) -> Unit,
    onSaveTab: (String, String?) -> Unit,
    onRunInTerminal: (String) -> Unit
) {
    val pal = LocalWin11Palette.current
    val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.firstOrNull()
    var showExplorerSidebar by remember { mutableStateOf(true) }
    var fontSizeSp by remember { mutableFloatStateOf(13f) }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var showSaveAsDialog by remember { mutableStateOf(false) }

    val editorScrollState = rememberScrollState()
    val horizontalScrollState = rememberScrollState()

    var fieldState by remember(activeTab?.id) {
        mutableStateOf(TextFieldValue(activeTab?.content.orEmpty()))
    }
    if (activeTab != null && fieldState.text != activeTab.content) {
        fieldState = fieldState.copy(text = activeTab.content)
    }

    val syntaxTransformation = remember(activeTab?.language, pal.isDark) {
        CodeSyntaxVisualTransformation(
            language = activeTab?.language ?: "text",
            isDark = pal.isDark
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(pal.windowSurface)
            .testTag("deskcode_editor_window")
    ) {
        // Top Toolbar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(pal.subtleFill)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 5.dp)
        ) {
            IconButton(
                onClick = { showExplorerSidebar = !showExplorerSidebar },
                modifier = Modifier.size(30.dp).testTag("code_toggle_tree_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = "Toggle Workspace Explorer",
                    tint = if (showExplorerSidebar) pal.accent else pal.textSecondary,
                    modifier = Modifier.size(17.dp)
                )
            }

            Win11FluentButton(
                text = "New File",
                isPrimary = false,
                icon = Icons.Rounded.Add,
                onClick = { showNewFileDialog = true },
                testTag = "code_new_file_button"
            )
            if (activeTab != null) {
                Win11FluentButton(
                    text = "Save",
                    isPrimary = false,
                    icon = Icons.Rounded.Save,
                    onClick = {
                        if (activeTab.filePath.isBlank()) showSaveAsDialog = true
                        else onSaveTab(activeTab.id, null)
                    },
                    testTag = "code_save_button"
                )
                Win11FluentButton(
                    text = "Run in Terminal",
                    isPrimary = true,
                    icon = Icons.Rounded.PlayArrow,
                    onClick = { onRunInTerminal(activeTab.id) },
                    testTag = "code_run_terminal_button"
                )
            }

            Spacer(modifier = Modifier.width(6.dp))
            IconButton(onClick = { fontSizeSp = (fontSizeSp - 1f).coerceAtLeast(10f) }, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out font", tint = pal.textSecondary, modifier = Modifier.size(15.dp))
            }
            IconButton(onClick = { fontSizeSp = (fontSizeSp + 1f).coerceAtMost(22f) }, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in font", tint = pal.textSecondary, modifier = Modifier.size(15.dp))
            }
        }

        HorizontalDivider(color = pal.glassBorder)

        // Multi-Tab Strip
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(if (pal.isDark) Color(0xFF171717) else Color(0xFFE5E8ED))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .testTag("code_editor_tab_strip")
        ) {
            tabs.forEach { tab ->
                val selected = tab.id == activeTab?.id
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                        .background(if (selected) pal.windowSurface else Color.Transparent)
                        .border(
                            width = if (selected) 1.dp else 0.dp,
                            color = if (selected) pal.glassBorder else Color.Transparent,
                            shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 2.dp, bottomEnd = 2.dp)
                        )
                        .clickable { onSelectTab(tab.id) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Rounded.Code, contentDescription = null, tint = if (selected) pal.accent else pal.textSecondary, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (tab.isDirty) "${tab.title} *" else tab.title,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) pal.textPrimary else pal.textSecondary,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.width(6.dp))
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
                onClick = { onAddTab("script_${tabs.size + 1}.py") },
                modifier = Modifier.size(26.dp).testTag("code_add_tab_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "New Code Tab", tint = pal.accent, modifier = Modifier.size(15.dp))
            }
        }

        HorizontalDivider(color = pal.glassBorder)

        // Body: Workspace Explorer Tree + Line Numbers + Highlighted Code Editor
        Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
            AnimatedVisibility(visible = showExplorerSidebar) {
                Row(modifier = Modifier.fillMaxHeight()) {
                    Column(
                        modifier = Modifier
                            .width(168.dp)
                            .fillMaxHeight()
                            .background(if (pal.isDark) Color(0xFF19191B) else Color(0xFFF0F2F5))
                            .padding(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = File(workspaceRoot).name.ifBlank { "Workspace" },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = pal.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Row {
                                IconButton(
                                    onClick = {
                                        File(workspaceRoot).parentFile?.takeIf { it.canRead() }?.let {
                                            onSelectWorkspaceRoot(it.absolutePath)
                                        }
                                    },
                                    modifier = Modifier.size(22.dp)
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Parent folder", tint = pal.textSecondary, modifier = Modifier.size(14.dp))
                                }
                                IconButton(onClick = onRefreshTree, modifier = Modifier.size(22.dp)) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh workspace", tint = pal.textSecondary, modifier = Modifier.size(14.dp))
                                }
                            }
                        }

                        HorizontalDivider(color = pal.glassBorder, modifier = Modifier.padding(vertical = 4.dp))

                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(workspaceFiles, key = { it.path }) { item ->
                                val isActiveFile = activeTab?.filePath == item.path
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (isActiveFile) pal.accent.copy(alpha = 0.2f) else Color.Transparent)
                                        .clickable {
                                            if (item.isDirectory) onSelectWorkspaceRoot(item.path)
                                            else onOpenFile(item.path)
                                        }
                                        .padding(horizontal = 6.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        imageVector = if (item.isDirectory) Icons.Rounded.Folder else Icons.Rounded.Description,
                                        contentDescription = null,
                                        tint = if (item.isDirectory) AmberWarning else CyanAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isActiveFile) pal.textPrimary else pal.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(pal.glassBorder))
                }
            }

            if (activeTab != null) {
                val lines = remember(fieldState.text) {
                    fieldState.text.split('\n')
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(pal.windowSurface)
                ) {
                    // Synchronized Line Numbers Gutter
                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier
                            .width(42.dp)
                            .fillMaxHeight()
                            .background(if (pal.isDark) Color(0xFF1A1A1D) else Color(0xFFEBEFF5))
                            .verticalScroll(editorScrollState)
                            .padding(vertical = 10.dp, horizontal = 6.dp)
                    ) {
                        for (lineNum in 1..lines.size.coerceAtLeast(1)) {
                            Text(
                                text = lineNum.toString(),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = fontSizeSp.sp,
                                lineHeight = (fontSizeSp + 6f).sp,
                                color = pal.textMuted,
                                textAlign = TextAlign.End
                            )
                        }
                    }

                    Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(pal.glassBorder))

                    // Code Editor Surface
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(editorScrollState)
                            .horizontalScroll(horizontalScrollState)
                            .padding(10.dp)
                    ) {
                        BasicTextField(
                            value = fieldState,
                            onValueChange = { next ->
                                fieldState = next
                                onUpdateTabContent(activeTab.id, next.text)
                            },
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = fontSizeSp.sp,
                                lineHeight = (fontSizeSp + 6f).sp,
                                color = pal.textPrimary
                            ),
                            visualTransformation = syntaxTransformation,
                            cursorBrush = SolidColor(pal.accent),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("code_editor_input")
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = pal.glassBorder)

        // Status Bar
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(pal.subtleFill)
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            val content = activeTab?.content.orEmpty()
            val selPos = fieldState.selection.start.coerceIn(0, content.length)
            val beforeCursor = content.substring(0, selPos)
            val ln = beforeCursor.count { it == '\n' } + 1
            val col = beforeCursor.substringAfterLast('\n').length + 1
            Text(
                text = "Ln $ln, Col $col  •  ${content.lines().size} lines  •  ${activeTab?.filePath?.ifBlank { "Unsaved buffer" } ?: ""}",
                style = MaterialTheme.typography.labelSmall,
                color = pal.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(EmeraldSuccess))
                Text(
                    text = (activeTab?.language ?: "text").uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = pal.accent
                )
            }
        }
    }

    if (showNewFileDialog) {
        var nameDraft by remember { mutableStateOf("main.py") }
        OsInWindowDialog(
            onDismissRequest = { showNewFileDialog = false },
            title = { Text("New Code File") },
            text = {
                Win11TextBox(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    label = "File name (e.g. main.py, app.js, Notes.kt)",
                    onSubmit = {
                        if (nameDraft.isNotBlank()) onAddTab(nameDraft.trim())
                        showNewFileDialog = false
                    }
                )
            },
            confirmButton = {
                Win11FluentButton(
                    text = "Create",
                    isPrimary = true,
                    onClick = {
                        if (nameDraft.isNotBlank()) onAddTab(nameDraft.trim())
                        showNewFileDialog = false
                    }
                )
            },
            dismissButton = {
                Win11FluentButton(text = "Cancel", isPrimary = false, onClick = { showNewFileDialog = false })
            }
        )
    }

    if (showSaveAsDialog && activeTab != null) {
        var saveName by remember(activeTab.id) { mutableStateOf(activeTab.title.ifBlank { "script.py" }) }
        OsInWindowDialog(
            onDismissRequest = { showSaveAsDialog = false },
            title = { Text("Save Code File") },
            text = {
                Win11TextBox(
                    value = saveName,
                    onValueChange = { saveName = it },
                    label = "Save into workspace as",
                    onSubmit = {
                        onSaveTab(activeTab.id, saveName)
                        showSaveAsDialog = false
                    }
                )
            },
            confirmButton = {
                Win11FluentButton(
                    text = "Save",
                    isPrimary = true,
                    onClick = {
                        onSaveTab(activeTab.id, saveName)
                        showSaveAsDialog = false
                    }
                )
            },
            dismissButton = {
                Win11FluentButton(text = "Cancel", isPrimary = false, onClick = { showSaveAsDialog = false })
            }
        )
    }
}

private class CodeSyntaxVisualTransformation(
    private val language: String,
    private val isDark: Boolean
) : VisualTransformation {
    private val keywordColor = if (isDark) Color(0xFFC586C0) else Color(0xFF7C3AED)
    private val typeColor = if (isDark) Color(0xFF4EC9B0) else Color(0xFF0D9488)
    private val stringColor = if (isDark) Color(0xFFCE9178) else Color(0xFFB45309)
    private val commentColor = if (isDark) Color(0xFF6A9955) else Color(0xFF15803D)
    private val numberColor = if (isDark) Color(0xFFB5CEA8) else Color(0xFF0369A1)

    private val keywordRegex = Regex(
        "\\b(fun|val|var|class|object|interface|data|sealed|enum|when|if|else|for|while|return|import|package|def|lambda|yield|async|await|try|except|finally|with|as|from|in|not|and|or|true|false|null|None|True|False|const|let|function|export|default|public|private|static|void|int|float|double|boolean|String|List|Map)\\b"
    )
    private val stringRegex = Regex("(\"([^\"\\\\]|\\\\.)*\"|'([^'\\\\]|\\\\.)*')")
    private val numberRegex = Regex("\\b\\d+(\\.\\d+)?\\b")
    private val commentRegex = when (language) {
        "python", "bash" -> Regex("#[^\\n]*")
        "html", "xml" -> Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL)
        else -> Regex("//[^\\n]*|/\\*.*?\\*/", RegexOption.DOT_MATCHES_ALL)
    }

    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val builder = AnnotatedString.Builder(raw)

        keywordRegex.findAll(raw).forEach { m ->
            val style = if (m.value.firstOrNull()?.isUpperCase() == true) {
                SpanStyle(color = typeColor, fontWeight = FontWeight.SemiBold)
            } else {
                SpanStyle(color = keywordColor, fontWeight = FontWeight.SemiBold)
            }
            builder.addStyle(style, m.range.first, m.range.last + 1)
        }
        numberRegex.findAll(raw).forEach { m ->
            builder.addStyle(SpanStyle(color = numberColor), m.range.first, m.range.last + 1)
        }
        stringRegex.findAll(raw).forEach { m ->
            builder.addStyle(SpanStyle(color = stringColor), m.range.first, m.range.last + 1)
        }
        commentRegex.findAll(raw).forEach { m ->
            builder.addStyle(
                SpanStyle(color = commentColor, fontStyle = FontStyle.Italic),
                m.range.first,
                m.range.last + 1
            )
        }

        return TransformedText(builder.toAnnotatedString(), OffsetMapping.Identity)
    }
}
