package com.example.ui.apps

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.OsInWindowDialog
import com.example.ui.components.Win11FluentButton
import com.example.ui.components.Win11PivotTab
import com.example.ui.components.Win11TextBox
import com.example.ui.theme.CoolGray
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IceWhite
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ShutdownRed
import com.example.ui.theme.WinControlAlt
import com.example.ui.theme.WinControlFill
import com.example.ui.theme.WinSubtleFill

@Composable
fun NotepadWindow(
    text: String,
    currentFilePath: String,
    onTextChange: (String) -> Unit,
    onNewNote: () -> Unit,
    onSave: (String?) -> Unit
) {
    var showSaveAsDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianSurface)
    ) {
        // Win11 Notepad Top Tab + Menu Strip
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1C1C1C))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(WinSubtleFill)
                    .border(1.dp, GlassBorder, RoundedCornerShape(4.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (currentFilePath.isBlank()) "Untitled.txt" else currentFilePath.substringAfterLast('/'),
                    style = MaterialTheme.typography.bodySmall,
                    color = IceWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Win11FluentButton(
                    text = "New",
                    isPrimary = false,
                    icon = Icons.Rounded.Add,
                    onClick = onNewNote
                )
                Win11FluentButton(
                    text = "Save",
                    isPrimary = true,
                    icon = Icons.Rounded.Save,
                    onClick = {
                        if (currentFilePath.isBlank()) showSaveAsDialog = true else onSave(null)
                    },
                    testTag = "notepad_save_button"
                )
            }
        }

        HorizontalDivider(color = GlassBorder)

        // Win11 Dark Notepad Text Surface (#272727)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(WinSubtleFill)
                .padding(14.dp)
        ) {
            BasicTextField(
                value = text,
                onValueChange = onTextChange,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    color = IceWhite,
                    lineHeight = 20.sp
                ),
                cursorBrush = SolidColor(CyanAccent),
                modifier = Modifier.fillMaxSize().testTag("notepad_editor")
            )
        }

        HorizontalDivider(color = GlassBorder)

        // Win11 Notepad Status Footer
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1C1C1C))
                .padding(horizontal = 12.dp, vertical = 5.dp)
        ) {
            Text(
                text = "Ln ${text.lines().size}, Col ${text.substringAfterLast('\n').length + 1}   |   ${text.length} chars",
                style = MaterialTheme.typography.labelSmall,
                color = CoolGray
            )
            Text(
                text = "Windows (CRLF)   •   UTF-8",
                style = MaterialTheme.typography.labelSmall,
                color = CoolGray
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
            .background(ObsidianSurface)
            .padding(10.dp)
    ) {
        // Win11 Standard Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
        ) {
            Icon(Icons.Rounded.Menu, contentDescription = null, tint = IceWhite, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Standard", style = MaterialTheme.typography.titleMedium, color = IceWhite)
        }

        // Win11 Display Panel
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
                        color = CoolGray
                    )
                }
                Text(
                    text = display,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = if (display.length > 12) 22.sp else 32.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = IceWhite,
                    maxLines = 1
                )
            }
        }

        // Win11 Standard 4x5 Fluent Keypad (#323232 ops, #3B3B3B digits, #4CC2FF =)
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
                            isEquals -> CyanAccent
                            isFuncOrOp -> Color(0xFF323232)
                            else -> WinControlAlt
                        }
                        val fg = if (isEquals) Color.Black else IceWhite
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(4.dp))
                                .background(bg)
                                .border(0.5.dp, GlassBorder, RoundedCornerShape(4.dp))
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
