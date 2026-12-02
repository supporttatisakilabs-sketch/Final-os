package com.example.ui.apps

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Preview
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.FileItemNode
import com.example.model.FileMimeCategory
import com.example.model.RecycleBinEntry
import com.example.model.SystemTelemetry
import com.example.ui.components.OsInWindowDialog
import com.example.ui.components.Win11FluentButton
import com.example.ui.components.Win11TextBox
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalWin11Palette
import com.example.ui.theme.ShutdownRed
import com.example.viewmodel.DeskDroidViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal data class ExplorerSidebarItem(
    val key: String,
    val label: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val section: String
)

internal fun buildExplorerSidebarItems(): List<ExplorerSidebarItem> = listOf(
    ExplorerSidebarItem("THIS_PC", "This PC", "Drives & folders", Icons.Rounded.Computer, CyanAccent, "PC"),
    ExplorerSidebarItem("DESKTOP", "Desktop", "Desktop items", Icons.Rounded.DesktopWindows, Color(0xFF60A5FA), "QUICK"),
    ExplorerSidebarItem("DOWNLOADS", "Downloads", "Saved downloads", Icons.Rounded.Download, EmeraldSuccess, "QUICK"),
    ExplorerSidebarItem("DOCUMENTS", "Documents", "Notes & files", Icons.Rounded.Description, Color(0xFF38BDF8), "QUICK"),
    ExplorerSidebarItem("PICTURES", "Pictures", "Photos & images", Icons.Rounded.Image, Color(0xFFA78BFA), "QUICK"),
    ExplorerSidebarItem("MUSIC", "Music", "Audio tracks", Icons.Rounded.MusicNote, Color(0xFFF472B6), "QUICK"),
    ExplorerSidebarItem("MOVIES", "Videos", "Video clips", Icons.Rounded.VideoFile, Color(0xFFFB7185), "QUICK"),
    ExplorerSidebarItem("C_DRIVE", "Local Disk (C:)", "System workspace", Icons.Rounded.Storage, AmberWarning, "DRIVES"),
    ExplorerSidebarItem("D_DRIVE", "Internal Storage (D:)", "Phone storage", Icons.Rounded.Storage, CyanAccent, "DRIVES"),
    ExplorerSidebarItem("RECYCLE", "Recycle Bin", "Deleted files", Icons.Rounded.DeleteOutline, Color(0xFF94A3B8), "OTHER")
)

@Composable
internal fun ExplorerNavigationSidebar(
    items: List<ExplorerSidebarItem>,
    showThisPcHome: Boolean,
    currentPath: String,
    workspaceRoot: String,
    externalRoot: String,
    onSelectNav: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalWin11Palette.current
    val quickItems = remember(items) { items.filter { it.section == "QUICK" } }
    val pcItem = remember(items) { items.first { it.key == "THIS_PC" } }
    val driveItems = remember(items) { items.filter { it.section == "DRIVES" } }
    val recycleItem = remember(items) { items.first { it.key == "RECYCLE" } }

    fun isNavSelected(key: String): Boolean {
        if (key == "THIS_PC") return showThisPcHome
        if (showThisPcHome) return false
        return when (key) {
            "C_DRIVE" -> currentPath == workspaceRoot
            "D_DRIVE" -> currentPath == externalRoot && externalRoot != workspaceRoot
            "DESKTOP" -> currentPath.endsWith("/Desktop")
            "DOWNLOADS" -> currentPath.endsWith("/Download") || currentPath.endsWith("/Downloads")
            "DOCUMENTS" -> currentPath.endsWith("/Documents")
            "PICTURES" -> currentPath.endsWith("/Pictures")
            "MUSIC" -> currentPath.endsWith("/Music")
            "MOVIES" -> currentPath.endsWith("/Movies") || currentPath.endsWith("/Videos")
            else -> false
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .background(pal.subtleFill)
            .verticalScroll(rememberScrollState())
            .padding(8.dp)
            .testTag("explorer_navigation_sidebar")
    ) {
        Text(
            text = "Quick access",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
            color = pal.textSecondary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
        quickItems.forEach { nav ->
            SidebarNavRow(
                nav = nav,
                selected = isNavSelected(nav.key),
                onClick = { onSelectNav(nav.key) }
            )
        }

        HorizontalDivider(
            color = pal.glassBorder,
            modifier = Modifier.padding(vertical = 6.dp)
        )

        SidebarNavRow(
            nav = pcItem,
            selected = isNavSelected(pcItem.key),
            onClick = { onSelectNav(pcItem.key) }
        )
        driveItems.forEach { nav ->
            SidebarNavRow(
                nav = nav,
                selected = isNavSelected(nav.key),
                indent = true,
                onClick = { onSelectNav(nav.key) }
            )
        }

        HorizontalDivider(
            color = pal.glassBorder,
            modifier = Modifier.padding(vertical = 6.dp)
        )

        SidebarNavRow(
            nav = recycleItem,
            selected = false,
            onClick = { onSelectNav(recycleItem.key) }
        )
    }
}

@Composable
private fun SidebarNavRow(
    nav: ExplorerSidebarItem,
    selected: Boolean,
    indent: Boolean = false,
    onClick: () -> Unit
) {
    val pal = LocalWin11Palette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(5.dp))
            .background(if (selected) pal.accent.copy(alpha = 0.18f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(start = if (indent) 16.dp else 8.dp, end = 8.dp, top = 7.dp, bottom = 7.dp)
            .testTag("explorer_nav_${nav.key.lowercase()}")
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(14.dp)
                    .clip(CircleShape)
                    .background(pal.accent)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Icon(nav.icon, contentDescription = null, tint = nav.tint, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = nav.label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = pal.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun ThisPcHomeView(
    sidebarItems: List<ExplorerSidebarItem>,
    telemetry: SystemTelemetry,
    hasAllFilesPermission: Boolean,
    onOpenQuickLocation: (String) -> Unit,
    onRequestStoragePermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalWin11Palette.current
    var foldersExpanded by remember { mutableStateOf(true) }
    var drivesExpanded by remember { mutableStateOf(true) }

    val folders = remember(sidebarItems) {
        sidebarItems.filter { it.section == "QUICK" }
    }
    val ratio = if (telemetry.storageTotalGb > 0f) {
        (telemetry.storageUsedGb / telemetry.storageTotalGb).coerceIn(0f, 1f)
    } else 0.35f
    val freeGb = (telemetry.storageTotalGb - telemetry.storageUsedGb).coerceAtLeast(0f)

    BoxWithConstraints(modifier = modifier.fillMaxSize().testTag("this_pc_home_view")) {
        val driveColumns = if (maxWidth >= 460.dp) 2 else 1
        val folderColumns = when {
            maxWidth >= 620.dp -> 3
            maxWidth >= 330.dp -> 2
            else -> 1
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(maxOf(driveColumns, folderColumns)),
            contentPadding = PaddingValues(4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            val totalSpan = maxOf(driveColumns, folderColumns)

            item(span = { GridItemSpan(totalSpan) }) {
                Win11SectionToggleHeader(
                    title = "Folders (6)",
                    expanded = foldersExpanded,
                    onClick = { foldersExpanded = !foldersExpanded }
                )
            }

            if (foldersExpanded) {
                if (totalSpan == 2 && folderColumns == 2 || totalSpan == 3 && folderColumns == 3 || totalSpan == 1) {
                    items(folders, key = { it.key }) { f ->
                        ThisPcFolderTile(
                            item = f,
                            onClick = { onOpenQuickLocation(f.key) }
                        )
                    }
                } else {
                    item(span = { GridItemSpan(totalSpan) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            folders.chunked(folderColumns).forEach { rowItems ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    rowItems.forEach { f ->
                                        ThisPcFolderTile(
                                            item = f,
                                            onClick = { onOpenQuickLocation(f.key) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat(folderColumns - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(span = { GridItemSpan(totalSpan) }) {
                Spacer(modifier = Modifier.height(4.dp))
                Win11SectionToggleHeader(
                    title = "Devices and drives (2)",
                    expanded = drivesExpanded,
                    onClick = { drivesExpanded = !drivesExpanded }
                )
            }

            if (drivesExpanded) {
                item(span = { GridItemSpan(totalSpan) }) {
                    if (driveColumns == 2) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Win11DriveCard(
                                title = "Local Disk (C:)",
                                subtitle = "DeskDroid OS System Workspace",
                                usedText = "Workspace Ready",
                                progress = 0.24f,
                                accentTint = AmberWarning,
                                actionHint = null,
                                onClick = { onOpenQuickLocation("C_DRIVE") },
                                modifier = Modifier.weight(1f).testTag("drive_card_c")
                            )
                            Win11DriveCard(
                                title = "Internal Storage (D:)",
                                subtitle = if (hasAllFilesPermission) {
                                    String.format(Locale.US, "%.1f GB free of %.1f GB", freeGb, telemetry.storageTotalGb)
                                } else {
                                    "Grant All Files Access to browse phone folders"
                                },
                                usedText = if (hasAllFilesPermission) {
                                    String.format(Locale.US, "%.1f GB used", telemetry.storageUsedGb)
                                } else {
                                    "Access Restricted"
                                },
                                progress = ratio,
                                accentTint = if (hasAllFilesPermission) CyanAccent else AmberWarning,
                                actionHint = if (hasAllFilesPermission) null else "Grant Access",
                                onClick = {
                                    if (hasAllFilesPermission) {
                                        onOpenQuickLocation("D_DRIVE")
                                    } else {
                                        onRequestStoragePermission()
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("drive_card_d")
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Win11DriveCard(
                                title = "Local Disk (C:)",
                                subtitle = "DeskDroid OS System Workspace",
                                usedText = "Workspace Ready",
                                progress = 0.24f,
                                accentTint = AmberWarning,
                                actionHint = null,
                                onClick = { onOpenQuickLocation("C_DRIVE") },
                                modifier = Modifier.fillMaxWidth().testTag("drive_card_c")
                            )
                            Win11DriveCard(
                                title = "Internal Storage (D:)",
                                subtitle = if (hasAllFilesPermission) {
                                    String.format(Locale.US, "%.1f GB free of %.1f GB", freeGb, telemetry.storageTotalGb)
                                } else {
                                    "Grant All Files Access to browse phone folders"
                                },
                                usedText = if (hasAllFilesPermission) {
                                    String.format(Locale.US, "%.1f GB used", telemetry.storageUsedGb)
                                } else {
                                    "Access Restricted"
                                },
                                progress = ratio,
                                accentTint = if (hasAllFilesPermission) CyanAccent else AmberWarning,
                                actionHint = if (hasAllFilesPermission) null else "Grant Access",
                                onClick = {
                                    if (hasAllFilesPermission) {
                                        onOpenQuickLocation("D_DRIVE")
                                    } else {
                                        onRequestStoragePermission()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().testTag("drive_card_d")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Win11SectionToggleHeader(
    title: String,
    expanded: Boolean,
    onClick: () -> Unit
) {
    val pal = LocalWin11Palette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp)
    ) {
        Icon(
            imageVector = if (expanded) Icons.Rounded.ExpandMore else Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = pal.textSecondary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = pal.textPrimary
        )
        Spacer(modifier = Modifier.width(8.dp))
        HorizontalDivider(color = pal.glassBorder, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun ThisPcFolderTile(
    item: ExplorerSidebarItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalWin11Palette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(pal.controlFill)
            .border(1.dp, pal.glassBorder, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag("this_pc_folder_${item.key.lowercase()}")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(item.tint.copy(alpha = 0.14f))
        ) {
            Icon(item.icon, contentDescription = item.label, tint = item.tint, modifier = Modifier.size(22.dp))
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.label,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                color = pal.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = pal.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun Win11DriveCard(
    title: String,
    subtitle: String,
    usedText: String,
    progress: Float,
    accentTint: Color,
    actionHint: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalWin11Palette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(pal.controlFill)
            .border(1.dp, pal.glassBorder, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accentTint.copy(alpha = 0.15f))
            ) {
                Icon(Icons.Rounded.Storage, contentDescription = null, tint = accentTint, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = pal.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = usedText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = pal.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (actionHint != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(AmberWarning.copy(alpha = 0.18f))
                        .border(1.dp, AmberWarning.copy(alpha = 0.65f), RoundedCornerShape(5.dp))
                        .padding(horizontal = 7.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = actionHint,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold),
                        color = AmberWarning
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { progress },
            color = if (progress > 0.85f) ShutdownRed else accentTint,
            trackColor = pal.subtleFill,
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
            color = pal.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun ExplorerDestinationPickerDialog(
    isMove: Boolean,
    sourcePaths: List<String>,
    initialPath: String,
    workspaceRoot: String,
    externalRoot: String,
    desktopRoot: String,
    hasAllFilesPermission: Boolean,
    onListDirs: suspend (String) -> List<FileItemNode>,
    onCreateFolder: (parentPath: String, name: String, onCreated: (String?) -> Unit) -> Unit,
    onConfirm: (destPath: String) -> Unit,
    onDismiss: () -> Unit
) {
    val pal = LocalWin11Palette.current
    var currentDest by remember { mutableStateOf(initialPath.ifBlank { workspaceRoot }) }
    var subDirs by remember { mutableStateOf<List<FileItemNode>>(emptyList()) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    var showNewFolderInline by remember { mutableStateOf(false) }
    var newFolderDraft by remember { mutableStateOf("") }

    val sourceSet = remember(sourcePaths) { sourcePaths.toSet() }
    val isSelfOrChildDest = remember(currentDest, sourceSet) {
        sourceSet.any { src ->
            currentDest == src || currentDest.startsWith("$src${File.separator}")
        }
    }

    LaunchedEffect(currentDest, reloadNonce) {
        subDirs = onListDirs(currentDest)
    }

    val quickChips = remember(workspaceRoot, externalRoot, desktopRoot, hasAllFilesPermission) {
        buildList {
            add("Desktop" to desktopRoot)
            add("Documents" to File(workspaceRoot, "Documents").absolutePath)
            add("Downloads" to if (hasAllFilesPermission && externalRoot != workspaceRoot) File(externalRoot, "Download").absolutePath else File(workspaceRoot, "Downloads").absolutePath)
            add("Pictures" to if (hasAllFilesPermission && externalRoot != workspaceRoot) File(externalRoot, "Pictures").absolutePath else File(workspaceRoot, "Pictures").absolutePath)
            add("Local Disk (C:)" to workspaceRoot)
            if (hasAllFilesPermission && externalRoot != workspaceRoot) {
                add("Internal (D:)" to externalRoot)
            }
        }
    }

    val titleLabel = buildString {
        append(if (isMove) "Move " else "Copy ")
        if (sourcePaths.size == 1) {
            append("'${File(sourcePaths.first()).name}'")
        } else {
            append("${sourcePaths.size} items")
        }
        append(" to...")
    }

    OsInWindowDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.DriveFileMove,
                    contentDescription = null,
                    tint = pal.accent,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(titleLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().testTag("explorer_destination_picker")
            ) {
                // Quick Locations strip
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                ) {
                    quickChips.forEach { (label, path) ->
                        val active = currentDest == path
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (active) pal.accent.copy(alpha = 0.22f) else pal.controlFill)
                                .border(1.dp, if (active) pal.accent else pal.glassBorder, RoundedCornerShape(5.dp))
                                .clickable { currentDest = path }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) pal.accent else pal.textPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Navigation row (Up + Current Path + Inline New Folder)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(
                        onClick = {
                            val parent = File(currentDest).parentFile
                            if (parent != null && parent.canRead()) {
                                currentDest = parent.absolutePath
                            }
                        },
                        modifier = Modifier.size(32.dp).testTag("picker_up_button")
                    ) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Parent folder", tint = pal.textPrimary, modifier = Modifier.size(16.dp))
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(4.dp))
                            .background(pal.controlFill)
                            .border(1.dp, pal.glassBorder, RoundedCornerShape(4.dp))
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = currentDest,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontSize = 10.sp),
                            color = pal.textPrimary,
                            maxLines = 1
                        )
                    }
                    IconButton(
                        onClick = { showNewFolderInline = !showNewFolderInline },
                        modifier = Modifier.size(32.dp).testTag("picker_new_folder_button")
                    ) {
                        Icon(Icons.Rounded.CreateNewFolder, contentDescription = "Create folder here", tint = AmberWarning, modifier = Modifier.size(18.dp))
                    }
                }

                AnimatedVisibility(visible = showNewFolderInline) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Win11TextBox(
                            value = newFolderDraft,
                            onValueChange = { newFolderDraft = it },
                            placeholder = "New folder name...",
                            onSubmit = {
                                if (newFolderDraft.isNotBlank()) {
                                    onCreateFolder(currentDest, newFolderDraft) { created ->
                                        newFolderDraft = ""
                                        showNewFolderInline = false
                                        if (created != null) currentDest = created
                                        else reloadNonce++
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        Win11FluentButton(
                            text = "Create",
                            isPrimary = true,
                            onClick = {
                                if (newFolderDraft.isNotBlank()) {
                                    onCreateFolder(currentDest, newFolderDraft) { created ->
                                        newFolderDraft = ""
                                        showNewFolderInline = false
                                        if (created != null) currentDest = created
                                        else reloadNonce++
                                    }
                                }
                            }
                        )
                    }
                }

                // Subfolders List
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 130.dp, max = 210.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(pal.subtleFill)
                        .border(1.dp, pal.glassBorder, RoundedCornerShape(6.dp))
                ) {
                    if (subDirs.isEmpty()) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(16.dp)) {
                            Text(
                                text = "No subfolders here — tap '${if (isMove) "Move here" else "Copy here"}' to use this folder",
                                style = MaterialTheme.typography.bodySmall,
                                color = pal.textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(subDirs, key = { it.path }) { folder ->
                                val isBlocked = folder.path in sourceSet
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(pal.controlFill)
                                        .clickable(enabled = !isBlocked) {
                                            currentDest = folder.path
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Folder,
                                        contentDescription = null,
                                        tint = if (isBlocked) pal.textSecondary.copy(alpha = 0.45f) else AmberWarning,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = folder.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isBlocked) pal.textSecondary.copy(alpha = 0.5f) else pal.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${folder.childCount} items",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = pal.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                if (isSelfOrChildDest) {
                    Text(
                        text = "Cannot place a folder inside itself.",
                        style = MaterialTheme.typography.labelSmall,
                        color = ShutdownRed
                    )
                }
            }
        },
        confirmButton = {
            Win11FluentButton(
                text = if (isMove) "Move here" else "Copy here",
                isPrimary = true,
                enabled = !isSelfOrChildDest,
                testTag = "picker_confirm_button",
                onClick = { onConfirm(currentDest) }
            )
        },
        dismissButton = {
            Win11FluentButton(
                text = "Cancel",
                isPrimary = false,
                onClick = onDismiss
            )
        }
    )
}

@Composable
internal fun ExplorerPreviewPane(
    selectedNodes: List<FileItemNode>,
    dateFormatter: SimpleDateFormat,
    onOpenItem: (FileItemNode) -> Unit,
    onOpenInCodeEditor: (FileItemNode) -> Unit,
    onOpenFolderInTerminal: (String) -> Unit,
    onCopyItemsToDesktop: (List<FileItemNode>) -> Unit,
    onCompressItemsZip: (List<FileItemNode>) -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalWin11Palette.current
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .background(pal.subtleFill)
            .verticalScroll(rememberScrollState())
            .padding(10.dp)
            .testTag("explorer_preview_pane")
    ) {
        Text("Preview Pane", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = pal.textPrimary)
        HorizontalDivider(color = pal.glassBorder)

        when {
            selectedNodes.isEmpty() -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.Preview, contentDescription = null, tint = pal.textSecondary.copy(alpha = 0.5f), modifier = Modifier.size(36.dp))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Select a file or folder to preview details",
                            style = MaterialTheme.typography.bodySmall,
                            color = pal.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            selectedNodes.size > 1 -> {
                val totalBytes = selectedNodes.sumOf { if (it.isDirectory) 0L else it.sizeBytes }
                val folderCount = selectedNodes.count { it.isDirectory }
                val fileCount = selectedNodes.size - folderCount
                Icon(Icons.Rounded.SelectAll, contentDescription = null, tint = pal.accent, modifier = Modifier.size(34.dp))
                Text(
                    "${selectedNodes.size} items selected",
                    style = MaterialTheme.typography.titleSmall,
                    color = pal.textPrimary
                )
                Text(
                    "$folderCount folder(s), $fileCount file(s)\nTotal: ${DeskDroidViewModel.formatBytes(totalBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = pal.textSecondary
                )
                Win11FluentButton(
                    text = "Copy to Desktop",
                    icon = Icons.Rounded.DesktopWindows,
                    isPrimary = true,
                    onClick = { onCopyItemsToDesktop(selectedNodes) },
                    modifier = Modifier.fillMaxWidth()
                )
                Win11FluentButton(
                    text = "Compress to ZIP",
                    icon = Icons.Rounded.FolderZip,
                    isPrimary = false,
                    onClick = { onCompressItemsZip(selectedNodes) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            else -> {
                val item = selectedNodes.first()
                val (icon, tint) = iconAndColorForFile(item, pal.textSecondary)

                if (item.category == FileMimeCategory.IMAGE && !item.isDirectory) {
                    AsyncImage(
                        model = File(item.path),
                        contentDescription = item.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(128.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(pal.glassSurface)
                            .border(1.dp, pal.glassBorder, RoundedCornerShape(6.dp))
                    )
                } else if (item.category == FileMimeCategory.TEXT && !item.isDirectory) {
                    val snippet by produceState(initialValue = "Loading preview...", key1 = item.path) {
                        value = withContext(Dispatchers.IO) {
                            runCatching {
                                val file = File(item.path)
                                file.bufferedReader().use { reader ->
                                    val buf = CharArray(2500)
                                    val read = reader.read(buf)
                                    if (read <= 0) "(Empty file)" else String(buf, 0, read)
                                }
                            }.getOrElse { "(Cannot preview text)" }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(pal.glassSurface)
                            .border(1.dp, pal.glassBorder, RoundedCornerShape(6.dp))
                            .verticalScroll(rememberScrollState())
                            .padding(8.dp)
                    ) {
                        Text(
                            text = snippet,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                lineHeight = 14.sp
                            ),
                            color = pal.textPrimary
                        )
                    }
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(78.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(pal.glassSurface)
                            .border(1.dp, pal.glassBorder, RoundedCornerShape(6.dp))
                    ) {
                        Icon(icon, contentDescription = item.name, tint = tint, modifier = Modifier.size(40.dp))
                    }
                }

                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = pal.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append(if (item.isDirectory) "Folder • ${item.childCount} items" else "${item.extension.uppercase().ifBlank { "FILE" }} • ${DeskDroidViewModel.formatBytes(item.sizeBytes)}")
                        if (item.lastModified > 0L) {
                            append("\nModified: ${dateFormatter.format(Date(item.lastModified))}")
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = pal.textSecondary
                )

                Win11FluentButton(
                    text = "Open",
                    isPrimary = true,
                    onClick = { onOpenItem(item) },
                    modifier = Modifier.fillMaxWidth()
                )
                if (!item.isDirectory) {
                    Win11FluentButton(
                        text = "Open in DeskCode",
                        icon = Icons.Rounded.Code,
                        isPrimary = false,
                        onClick = { onOpenInCodeEditor(item) },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Win11FluentButton(
                        text = "Open in Terminal",
                        icon = Icons.Rounded.Terminal,
                        isPrimary = false,
                        onClick = { onOpenFolderInTerminal(item.path) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
fun RecycleBinWindow(
    entries: List<RecycleBinEntry>,
    onRestore: (RecycleBinEntry) -> Unit,
    onDeleteForever: (RecycleBinEntry) -> Unit,
    onEmptyBin: () -> Unit,
    onRefresh: () -> Unit
) {
    val pal = LocalWin11Palette.current
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(pal.windowSurface)
            .padding(12.dp)
            .testTag("recycle_bin_window")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = pal.accent, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("Recycle Bin", style = MaterialTheme.typography.titleMedium, color = pal.textPrimary)
                    Text("${entries.size} deleted items", style = MaterialTheme.typography.labelSmall, color = pal.textSecondary)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Win11FluentButton(
                    text = "Refresh",
                    isPrimary = false,
                    onClick = onRefresh
                )
                Win11FluentButton(
                    text = "Empty Recycle Bin",
                    isPrimary = true,
                    enabled = entries.isNotEmpty(),
                    icon = Icons.Rounded.DeleteForever,
                    onClick = onEmptyBin,
                    testTag = "empty_recycle_bin_button"
                )
            }
        }

        HorizontalDivider(color = pal.glassBorder)

        if (entries.isEmpty()) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = pal.textSecondary.copy(alpha = 0.45f), modifier = Modifier.size(52.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Recycle Bin is empty.", style = MaterialTheme.typography.bodyMedium, color = pal.textSecondary)
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(entries, key = { it.id }) { entry ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(pal.controlFill)
                            .border(1.dp, pal.glassBorder, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = if (entry.isDirectory) Icons.Rounded.Folder else Icons.AutoMirrored.Rounded.InsertDriveFile,
                            contentDescription = null,
                            tint = if (entry.isDirectory) AmberWarning else pal.accent,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.name, style = MaterialTheme.typography.bodyMedium, color = pal.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = "Original: ${entry.originalPath} • ${DeskDroidViewModel.formatBytes(entry.sizeBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = pal.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onRestore(entry) }) {
                            Icon(Icons.Rounded.RestoreFromTrash, contentDescription = "Restore", tint = EmeraldSuccess)
                        }
                        IconButton(onClick = { onDeleteForever(entry) }) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = "Delete Permanently", tint = ShutdownRed)
                        }
                    }
                }
            }
        }
    }
}

internal fun buildPathBreadcrumbs(path: String): List<Pair<String, String>> {
    val clean = path.trimEnd('/')
    if (clean.isEmpty()) return listOf("/" to "/")
    val parts = clean.split('/').filter { it.isNotEmpty() }
    val acc = StringBuilder()
    val result = mutableListOf<Pair<String, String>>()
    parts.forEach { part ->
        acc.append('/').append(part)
        result.add(part to acc.toString())
    }
    return result.takeLast(4)
}

internal fun iconAndColorForFile(item: FileItemNode, defaultTint: Color): Pair<ImageVector, Color> = when (item.category) {
    FileMimeCategory.FOLDER -> Icons.Rounded.Folder to AmberWarning
    FileMimeCategory.IMAGE -> Icons.Rounded.Image to Color(0xFFA78BFA)
    FileMimeCategory.VIDEO -> Icons.Rounded.VideoFile to Color(0xFFF472B6)
    FileMimeCategory.AUDIO -> Icons.Rounded.AudioFile to EmeraldSuccess
    FileMimeCategory.TEXT -> Icons.Rounded.Description to CyanAccent
    FileMimeCategory.APK -> Icons.Rounded.Android to Color(0xFF34D399)
    FileMimeCategory.ARCHIVE -> Icons.Rounded.Archive to IndigoAccent
    FileMimeCategory.OTHER -> Icons.AutoMirrored.Rounded.InsertDriveFile to defaultTint
}
