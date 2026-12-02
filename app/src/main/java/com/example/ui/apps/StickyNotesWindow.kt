package com.example.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.StickyNoteColor
import com.example.model.StickyNoteItem
import com.example.ui.components.Win11FluentButton
import com.example.ui.components.Win11TextBox
import com.example.ui.theme.LocalWin11Palette
import com.example.ui.theme.ShutdownRed

private data class StickyNotePalette(
    val header: Color,
    val body: Color,
    val text: Color,
    val border: Color
)

private fun paletteForStickyColor(color: StickyNoteColor, isDark: Boolean): StickyNotePalette =
    if (isDark) {
        when (color) {
            StickyNoteColor.YELLOW -> StickyNotePalette(Color(0xFF8A7214), Color(0xFF332D16), Color(0xFFFFF8DC), Color(0xFFD6B639))
            StickyNoteColor.CYAN -> StickyNotePalette(Color(0xFF0E6F88), Color(0xFF142D35), Color(0xFFE8FAFF), Color(0xFF38BDF8))
            StickyNoteColor.ROSE -> StickyNotePalette(Color(0xFF8E2B4E), Color(0xFF341824), Color(0xFFFFEDF4), Color(0xFFF472B6))
            StickyNoteColor.MINT -> StickyNotePalette(Color(0xFF167252), Color(0xFF142F25), Color(0xFFECFDF5), Color(0xFF34D399))
        }
    } else {
        when (color) {
            StickyNoteColor.YELLOW -> StickyNotePalette(Color(0xFFFFE66D), Color(0xFFFFF7C2), Color(0xFF2B2400), Color(0xFFE5C100))
            StickyNoteColor.CYAN -> StickyNotePalette(Color(0xFFA5F3FC), Color(0xFFE0F9FF), Color(0xFF083344), Color(0xFF22D3EE))
            StickyNoteColor.ROSE -> StickyNotePalette(Color(0xFFFBCFE8), Color(0xFFFFEEF7), Color(0xFF4C0519), Color(0xFFF472B6))
            StickyNoteColor.MINT -> StickyNotePalette(Color(0xFFA7F3D0), Color(0xFFECFDF5), Color(0xFF064E3B), Color(0xFF34D399))
        }
    }

@Composable
fun StickyNotesWindow(
    notes: List<StickyNoteItem>,
    onAddNote: (title: String, content: String, color: StickyNoteColor) -> Unit,
    onUpdateNote: (StickyNoteItem) -> Unit,
    onDeleteNote: (String) -> Unit,
    onTogglePin: (String) -> Unit
) {
    val pal = LocalWin11Palette.current
    var search by remember { mutableStateOf("") }
    var selectedNewColor by remember { mutableStateOf(StickyNoteColor.YELLOW) }

    val filtered = remember(notes, search) {
        if (search.isBlank()) notes
        else notes.filter {
            it.title.contains(search, ignoreCase = true) || it.content.contains(search, ignoreCase = true)
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(pal.windowSurface)
            .padding(12.dp)
            .testTag("sticky_notes_window")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.StickyNote2, contentDescription = null, tint = Color(0xFFFACC15), modifier = Modifier.size(22.dp))
            Text("Sticky Notes", style = MaterialTheme.typography.titleMedium, color = pal.textPrimary)
            Spacer(modifier = Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                StickyNoteColor.entries.forEach { c ->
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(Color(c.accentHex))
                            .border(
                                width = if (selectedNewColor == c) 2.dp else 1.dp,
                                color = if (selectedNewColor == c) pal.textPrimary else pal.glassBorder,
                                shape = CircleShape
                            )
                            .clickable { selectedNewColor = c }
                    )
                }
            }
            Win11FluentButton(
                text = "New Note",
                isPrimary = true,
                icon = Icons.Rounded.Add,
                onClick = { onAddNote("Quick Note", "", selectedNewColor) },
                testTag = "sticky_notes_add_button"
            )
        }

        Win11TextBox(
            value = search,
            onValueChange = { search = it },
            placeholder = "Search ${notes.size} sticky notes...",
            leadingIcon = Icons.Rounded.Search,
            testTag = "sticky_notes_search",
            modifier = Modifier.fillMaxWidth()
        )

        HorizontalDivider(color = pal.glassBorder)

        if (filtered.isEmpty()) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Text(
                    text = if (notes.isEmpty()) "Click 'New Note' to jot down reminders or pin them to Desktop." else "No matching notes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = pal.textSecondary
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 190.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.id }) { note ->
                    val notePal = paletteForStickyColor(note.color, pal.isDark)
                    var titleDraft by remember(note.id, note.title) { mutableStateOf(note.title) }
                    var contentDraft by remember(note.id, note.content) { mutableStateOf(note.content) }

                    Column(
                        modifier = Modifier
                            .height(186.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(notePal.body)
                            .border(1.dp, notePal.border.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(notePal.header)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            BasicTextField(
                                value = titleDraft,
                                onValueChange = {
                                    titleDraft = it
                                    onUpdateNote(note.copy(title = it))
                                },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = notePal.text
                                ),
                                cursorBrush = SolidColor(notePal.text),
                                modifier = Modifier.weight(1f)
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                StickyNoteColor.entries.forEach { c ->
                                    Box(
                                        modifier = Modifier
                                            .size(11.dp)
                                            .clip(CircleShape)
                                            .background(Color(c.accentHex))
                                            .border(
                                                width = if (note.color == c) 1.5.dp else 0.5.dp,
                                                color = notePal.text.copy(alpha = 0.7f),
                                                shape = CircleShape
                                            )
                                            .clickable { onUpdateNote(note.copy(color = c)) }
                                    )
                                }
                                IconButton(
                                    onClick = { onTogglePin(note.id) },
                                    modifier = Modifier.size(22.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PushPin,
                                        contentDescription = if (note.isPinnedToDesktop) "Unpin from Desktop" else "Pin to Desktop",
                                        tint = if (note.isPinnedToDesktop) notePal.text else notePal.text.copy(alpha = 0.45f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteNote(note.id) },
                                    modifier = Modifier.size(22.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Delete note",
                                        tint = ShutdownRed,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }

                        BasicTextField(
                            value = contentDraft,
                            onValueChange = {
                                contentDraft = it
                                onUpdateNote(note.copy(content = it))
                            },
                            textStyle = MaterialTheme.typography.bodySmall.copy(
                                color = notePal.text,
                                lineHeight = 17.sp
                            ),
                            cursorBrush = SolidColor(notePal.text),
                            decorationBox = { inner ->
                                Box(modifier = Modifier.fillMaxSize()) {
                                    if (contentDraft.isEmpty()) {
                                        Text(
                                            text = "Take a note...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = notePal.text.copy(alpha = 0.48f)
                                        )
                                    }
                                    inner()
                                }
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DesktopPinnedStickyNoteCard(
    note: StickyNoteItem,
    onUpdateNote: (StickyNoteItem) -> Unit,
    onUnpin: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalWin11Palette.current
    val notePal = paletteForStickyColor(note.color, pal.isDark)
    var contentDraft by remember(note.id, note.content) { mutableStateOf(note.content) }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = notePal.body,
        modifier = modifier
            .width(194.dp)
            .height(144.dp)
            .shadow(10.dp, RoundedCornerShape(8.dp))
            .border(1.dp, notePal.border.copy(alpha = 0.72f), RoundedCornerShape(8.dp))
            .testTag("desktop_sticky_note_${note.id}")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(notePal.header)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = note.title,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = notePal.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onUnpin, modifier = Modifier.size(20.dp)) {
                    Icon(Icons.Rounded.PushPin, contentDescription = "Unpin sticky note", tint = notePal.text, modifier = Modifier.size(12.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(20.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Delete sticky note", tint = ShutdownRed, modifier = Modifier.size(12.dp))
                }
            }
            BasicTextField(
                value = contentDraft,
                onValueChange = {
                    contentDraft = it
                    onUpdateNote(note.copy(content = it))
                },
                textStyle = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = notePal.text
                ),
                cursorBrush = SolidColor(notePal.text),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp)
            )
        }
    }
}
