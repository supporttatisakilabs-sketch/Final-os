package com.example.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Preview
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.DragPayload
import com.example.model.ExplorerSortField
import com.example.model.ExplorerTabState
import com.example.model.FileItemNode
import com.example.model.FileMimeCategory
import com.example.model.RecycleBinEntry
import com.example.model.SystemTelemetry
import com.example.system.VirtualMouseController
import com.example.ui.components.OsInWindowDialog
import com.example.ui.components.OsInWindowDropdownMenu
import com.example.ui.components.OsMenuItem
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private data class ExplorerSidebarItem(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val tint: Color
)

@Composable
fun FileExplorerWindow(
    currentPath: String,
    files: List<FileItemNode>,
    telemetry: SystemTelemetry,
    hasAllFilesPermission: Boolean,
    clipboardPath: String?,
    statusMessage: String?,
    explorerTabs: List<ExplorerTabState> = listOf(ExplorerTabState("tab_default", "This PC", currentPath, false)),
    activeTabId: String = explorerTabs.firstOrNull()?.id.orEmpty(),
    onSelectTab: (String) -> Unit = {},
    onAddTab: () -> Unit = {},
    onCloseTab: (String) -> Unit = {},
    onSetThisPcHome: (Boolean) -> Unit = {},
    onNavigateToPath: (String) -> Unit = {},
    onNavigateBack: () -> Unit = {},
    onNavigateForward: () -> Unit = {},
    onCompressZip: (FileItemNode) -> Unit = {},
    onExtractZip: (FileItemNode) -> Unit = {},
    mouseController: VirtualMouseController? = null,
    onNavigateUp: () -> Unit,
    onRefresh: () -> Unit,
    onQuickLocation: (String) -> Unit,
    onOpenRecycleBin: () -> Unit,
    onOpenItem: (FileItemNode) -> Unit,
    onCreateFolder: (String) -> Unit,
    onCreateTextFile: (String) -> Unit,
    onRenameItem: (FileItemNode, String) -> Unit,
    onDeleteItem: (FileItemNode) -> Unit,
    onCopyItem: (FileItemNode) -> Unit,
    onCutItem: (FileItemNode) -> Unit,
    onPasteHere: () -> Unit,
    onCopyToDesktop: (FileItemNode) -> Unit = {},
    onMoveToDesktop: (FileItemNode) -> Unit = {},
    onCreateDesktopShortcut: (FileItemNode) -> Unit = {},
    onRequestStoragePermission: () -> Unit,
    onClearStatus: () -> Unit,
    clipboardCount: Int = if (clipboardPath != null) 1 else 0,
    onCopyItems: (List<FileItemNode>) -> Unit = { list -> list.firstOrNull()?.let(onCopyItem) },
    onCutItems: (List<FileItemNode>) -> Unit = { list -> list.firstOrNull()?.let(onCutItem) },
    onDeleteItems: (List<FileItemNode>) -> Unit = { list -> list.forEach(onDeleteItem) },
    onCompressItemsZip: (List<FileItemNode>) -> Unit = { list -> list.firstOrNull()?.let(onCompressZip) },
    onCopyItemsToDesktop: (List<FileItemNode>) -> Unit = { list -> list.forEach(onCopyToDesktop) },
    onMoveItemsToDesktop: (List<FileItemNode>) -> Unit = { list -> list.forEach(onMoveToDesktop) },
    onCreateDesktopShortcuts: (List<FileItemNode>) -> Unit = { list -> list.forEach(onCreateDesktopShortcut) },
    onOpenInCodeEditor: (FileItemNode) -> Unit = {},
    onOpenFolderInTerminal: (String) -> Unit = {}
) {
    val pal = LocalWin11Palette.current
    val density = LocalDensity.current

    var searchQuery by remember { mutableStateOf("") }
    val activeTab = explorerTabs.firstOrNull { it.id == activeTabId } ?: explorerTabs.firstOrNull()
    val showThisPcHome = activeTab?.showThisPcHome ?: false
    var isGridView by remember { mutableStateOf(false) }
    var isEditingAddressBar by remember { mutableStateOf(false) }
    var addressDraft by remember(currentPath) { mutableStateOf(currentPath) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<FileItemNode?>(null) }

    var selectedPaths by remember(currentPath, showThisPcHome) { mutableStateOf<Set<String>>(emptySet()) }
    var selectionMode by remember { mutableStateOf(false) }
    var showPreviewPane by remember { mutableStateOf(false) }
    var sortField by remember { mutableStateOf(ExplorerSortField.NAME) }
    var sortAscending by remember { mutableStateOf(true) }
    var storageBannerDismissed by remember { mutableStateOf(false) }

    var lastTapPath by remember { mutableStateOf<String?>(null) }
    var lastTapMs by remember { mutableLongStateOf(0L) }

    var contentBounds by remember { mutableStateOf(Rect.Zero) }
    val itemBoundsMap = remember { mutableStateMapOf<String, Rect>() }
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    var wasMarqueeActive by remember { mutableStateOf(false) }
    var marqueeScrolledOnce by remember { mutableStateOf(false) }

    DisposableEffect(currentPath, showThisPcHome, isGridView, mouseController) {
        onDispose {
            mouseController?.clearFileExplorerItemRegions()
            mouseController?.unregisterTextInputRegion("explorer_search")
            mouseController?.explorerContentBounds = Rect.Zero
            mouseController?.explorerMarqueeRect = null
            mouseController?.isExplorerBoxSelectArmed = false
            itemBoundsMap.clear()
        }
    }

    val marqueeRect = mouseController?.explorerMarqueeRect
    LaunchedEffect(marqueeRect) {
        if (marqueeRect != null) {
            if (!wasMarqueeActive) {
                wasMarqueeActive = true
                marqueeScrolledOnce = false
                selectedPaths = itemBoundsMap.filterValues { it.overlaps(marqueeRect) }.keys
            } else if (!marqueeScrolledOnce) {
                selectedPaths = itemBoundsMap.filterValues { it.overlaps(marqueeRect) }.keys
            } else {
                selectedPaths = selectedPaths + itemBoundsMap.filterValues { it.overlaps(marqueeRect) }.keys
            }
        } else {
            wasMarqueeActive = false
            marqueeScrolledOnce = false
        }
    }

    val autoScrollDelta = mouseController?.explorerAutoScrollDelta ?: 0f
    LaunchedEffect(autoScrollDelta, isGridView, showThisPcHome) {
        if (autoScrollDelta != 0f && !showThisPcHome) {
            marqueeScrolledOnce = true
            while (true) {
                if (isGridView) {
                    gridState.scrollBy(autoScrollDelta)
                } else {
                    listState.scrollBy(autoScrollDelta)
                }
                mouseController?.explorerMarqueeRect?.let { rect ->
                    selectedPaths = selectedPaths + itemBoundsMap.filterValues { it.overlaps(rect) }.keys
                }
                delay(16L)
            }
        }
    }

    fun handleItemClick(item: FileItemNode) {
        val now = System.currentTimeMillis()
        if (selectionMode) {
            selectedPaths = if (item.path in selectedPaths) {
                selectedPaths - item.path
            } else {
                selectedPaths + item.path
            }
            return
        }
        if (lastTapPath == item.path && (now - lastTapMs) <= 460L) {
            lastTapMs = 0L
            selectedPaths = setOf(item.path)
            onOpenItem(item)
        } else {
            selectedPaths = setOf(item.path)
            lastTapPath = item.path
            lastTapMs = now
        }
    }

    val sidebarItems = remember {
        listOf(
            ExplorerSidebarItem("THIS_PC", "This PC", Icons.Rounded.Computer, CyanAccent),
            ExplorerSidebarItem("DESKTOP", "Desktop", Icons.Rounded.DesktopWindows, Color(0xFF60A5FA)),
            ExplorerSidebarItem("DOWNLOADS", "Downloads", Icons.Rounded.Download, EmeraldSuccess),
            ExplorerSidebarItem("DOCUMENTS", "Documents", Icons.Rounded.Description, Color(0xFF38BDF8)),
            ExplorerSidebarItem("PICTURES", "Pictures", Icons.Rounded.Image, Color(0xFFA78BFA)),
            ExplorerSidebarItem("MUSIC", "Music", Icons.Rounded.MusicNote, Color(0xFFF472B6)),
            ExplorerSidebarItem("MOVIES", "Videos", Icons.Rounded.VideoFile, Color(0xFFFB7185)),
            ExplorerSidebarItem("C_DRIVE", "Local Disk (C:)", Icons.Rounded.Storage, AmberWarning),
            ExplorerSidebarItem("D_DRIVE", "Internal (D:)", Icons.Rounded.Storage, CyanAccent),
            ExplorerSidebarItem("RECYCLE", "Recycle Bin", Icons.Rounded.DeleteOutline, Color(0xFF94A3B8))
        )
    }

    val sortedFiles = remember(files, searchQuery, sortField, sortAscending) {
        val filtered = if (searchQuery.isBlank()) files
        else files.filter { it.name.contains(searchQuery, ignoreCase = true) }

        val folders = filtered.filter { it.isDirectory }
        val nonFolders = filtered.filterNot { it.isDirectory }

        val comparator: Comparator<FileItemNode> = when (sortField) {
            ExplorerSortField.NAME -> compareBy { it.name.lowercase() }
            ExplorerSortField.DATE_MODIFIED -> compareBy { it.lastModified }
            ExplorerSortField.TYPE -> compareBy<FileItemNode> { it.extension.lowercase() }.thenBy { it.name.lowercase() }
            ExplorerSortField.SIZE -> compareBy<FileItemNode> { if (it.isDirectory) it.childCount.toLong() else it.sizeBytes }
                .thenBy { it.name.lowercase() }
        }
        val orderedFolders = if (sortAscending) folders.sortedWith(comparator) else folders.sortedWith(comparator.reversed())
        val orderedFiles = if (sortAscending) nonFolders.sortedWith(comparator) else nonFolders.sortedWith(comparator.reversed())
        orderedFolders + orderedFiles
    }

    val dateFormatter = remember { SimpleDateFormat("dd/MM/yy HH:mm", Locale.getDefault()) }

    val selectedNodes = remember(sortedFiles, selectedPaths) {
        sortedFiles.filter { it.path in selectedPaths }
    }
    val singleSelectedNode = if (selectedNodes.size == 1) selectedNodes.first() else null
    val allSelected = sortedFiles.isNotEmpty() && selectedNodes.size == sortedFiles.size
    val isBoxSelectArmed = mouseController?.isExplorerBoxSelectArmed == true

    fun dragPayloadForItem(item: FileItemNode): DragPayload {
        return if (item.path in selectedPaths && selectedNodes.size > 1) {
            DragPayload.MultipleFiles(selectedNodes, fromDesktop = false)
        } else {
            DragPayload.FileOrFolder(item, fromDesktop = false)
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(pal.windowSurface)) {
        // Win11 File Explorer Browser-Style Multi-Tab Strip
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(pal.titleBarFocused)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .testTag("explorer_tab_strip")
        ) {
            explorerTabs.forEach { tab ->
                val active = tab.id == activeTabId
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
                    Icon(
                        Icons.Rounded.Folder,
                        contentDescription = null,
                        tint = if (active) pal.accent else AmberWarning,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = tab.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) pal.textPrimary else pal.textSecondary,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close tab",
                        tint = pal.textSecondary,
                        modifier = Modifier
                            .size(14.dp)
                            .clickable { onCloseTab(tab.id) }
                    )
                }
            }
            IconButton(
                onClick = onAddTab,
                modifier = Modifier.size(26.dp).testTag("explorer_add_tab_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "New Explorer Tab", tint = pal.accent, modifier = Modifier.size(16.dp))
            }
        }

        // Win11 Top Command Ribbon
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(pal.subtleFill)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            RibbonActionChip(
                icon = Icons.Rounded.CreateNewFolder,
                label = "New Folder",
                tint = AmberWarning,
                testTag = "files_new_folder_button",
                onClick = { showNewFolderDialog = true }
            )
            RibbonActionChip(
                icon = Icons.Rounded.NoteAdd,
                label = "New File",
                tint = pal.accent,
                testTag = "files_new_file_button",
                onClick = { showNewFileDialog = true }
            )
            if (!showThisPcHome) {
                RibbonActionChip(
                    icon = if (selectionMode) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                    label = if (selectionMode) "Selecting" else "Select",
                    tint = if (selectionMode) EmeraldSuccess else pal.textPrimary,
                    isActive = selectionMode,
                    testTag = "files_select_mode_toggle",
                    onClick = { selectionMode = !selectionMode }
                )
                RibbonActionChip(
                    icon = Icons.Rounded.SelectAll,
                    label = if (isBoxSelectArmed) "Box Active" else "Box Select",
                    tint = if (isBoxSelectArmed) pal.accent else pal.textPrimary,
                    isActive = isBoxSelectArmed,
                    testTag = "files_box_select_toggle",
                    onClick = {
                        if (mouseController != null) {
                            mouseController.isExplorerBoxSelectArmed = !mouseController.isExplorerBoxSelectArmed
                        } else {
                            selectionMode = !selectionMode
                        }
                    }
                )
                if (sortedFiles.isNotEmpty()) {
                    RibbonActionChip(
                        icon = Icons.Rounded.SelectAll,
                        label = if (allSelected) "Clear" else "Select All",
                        tint = pal.textPrimary,
                        testTag = "files_select_all_button",
                        onClick = {
                            selectedPaths = if (allSelected) emptySet() else sortedFiles.map { it.path }.toSet()
                        }
                    )
                }
            }
            if (selectedNodes.isNotEmpty()) {
                val countSuffix = if (selectedNodes.size > 1) " (${selectedNodes.size})" else ""
                RibbonActionChip(
                    icon = Icons.Rounded.ContentCut,
                    label = "Cut$countSuffix",
                    tint = pal.textPrimary,
                    testTag = "files_cut_button",
                    onClick = { onCutItems(selectedNodes) }
                )
                RibbonActionChip(
                    icon = Icons.Rounded.ContentCopy,
                    label = "Copy$countSuffix",
                    tint = pal.accent,
                    testTag = "files_copy_button",
                    onClick = { onCopyItems(selectedNodes) }
                )
                if (singleSelectedNode != null) {
                    RibbonActionChip(
                        icon = Icons.Rounded.DriveFileRenameOutline,
                        label = "Rename",
                        tint = AmberWarning,
                        testTag = "files_rename_button",
                        onClick = { renameTarget = singleSelectedNode }
                    )
                }
                RibbonActionChip(
                    icon = Icons.Rounded.DesktopWindows,
                    label = "To Desktop$countSuffix",
                    tint = EmeraldSuccess,
                    testTag = "files_to_desktop_button",
                    onClick = { onCopyItemsToDesktop(selectedNodes) }
                )
                RibbonActionChip(
                    icon = Icons.Rounded.Delete,
                    label = "Delete$countSuffix",
                    tint = ShutdownRed,
                    testTag = "files_delete_button",
                    onClick = {
                        onDeleteItems(selectedNodes)
                        selectedPaths = emptySet()
                    }
                )
                RibbonActionChip(
                    icon = Icons.Rounded.FolderZip,
                    label = "ZIP$countSuffix",
                    tint = IndigoAccent,
                    testTag = "files_compress_zip_button",
                    onClick = { onCompressItemsZip(selectedNodes) }
                )
                if (singleSelectedNode != null && !singleSelectedNode.isDirectory && singleSelectedNode.extension == "zip") {
                    RibbonActionChip(
                        icon = Icons.Rounded.Unarchive,
                        label = "Extract Here",
                        tint = EmeraldSuccess,
                        testTag = "files_extract_zip_button",
                        onClick = { onExtractZip(singleSelectedNode) }
                    )
                }
            }
            if (clipboardPath != null || clipboardCount > 0) {
                RibbonActionChip(
                    icon = Icons.Rounded.ContentPaste,
                    label = if (clipboardCount > 1) "Paste ($clipboardCount)" else "Paste",
                    tint = EmeraldSuccess,
                    testTag = "files_paste_button",
                    onClick = onPasteHere
                )
            }
            if (!showThisPcHome) {
                RibbonActionChip(
                    icon = Icons.Rounded.Preview,
                    label = "Preview",
                    tint = if (showPreviewPane) pal.accent else pal.textPrimary,
                    isActive = showPreviewPane,
                    testTag = "files_preview_pane_toggle",
                    onClick = { showPreviewPane = !showPreviewPane }
                )
                RibbonActionChip(
                    icon = Icons.Rounded.Terminal,
                    label = "Terminal",
                    tint = pal.accent,
                    testTag = "files_open_terminal_button",
                    onClick = { onOpenFolderInTerminal(currentPath) }
                )
            }
            RibbonActionChip(
                icon = if (isGridView) Icons.Rounded.ViewList else Icons.Rounded.GridView,
                label = if (isGridView) "Details" else "Grid",
                tint = pal.textPrimary,
                testTag = "files_view_toggle",
                onClick = { isGridView = !isGridView }
            )
            RibbonActionChip(
                icon = Icons.Rounded.Refresh,
                label = "Refresh",
                tint = pal.textSecondary,
                testTag = "files_refresh_button",
                onClick = onRefresh
            )
        }

        HorizontalDivider(color = pal.glassBorder)

        // Clickable Breadcrumb + Editable Path Address Bar + Search Row
        val canGoBack = activeTab?.backStack?.isNotEmpty() == true
        val canGoForward = activeTab?.forwardStack?.isNotEmpty() == true
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(pal.glassSurface)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            IconButton(
                onClick = onNavigateBack,
                enabled = canGoBack,
                modifier = Modifier.size(30.dp).testTag("files_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = if (canGoBack) pal.textPrimary else pal.textSecondary.copy(alpha = 0.4f),
                    modifier = Modifier.size(16.dp)
                )
            }
            IconButton(
                onClick = onNavigateForward,
                enabled = canGoForward,
                modifier = Modifier.size(30.dp).testTag("files_forward_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Forward",
                    tint = if (canGoForward) pal.textPrimary else pal.textSecondary.copy(alpha = 0.4f),
                    modifier = Modifier.size(16.dp)
                )
            }
            IconButton(
                onClick = {
                    if (showThisPcHome) onSetThisPcHome(false)
                    onNavigateUp()
                },
                modifier = Modifier.size(30.dp).testTag("files_up_button")
            ) {
                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Up", tint = pal.textPrimary, modifier = Modifier.size(16.dp))
            }

            if (isEditingAddressBar) {
                Win11TextBox(
                    value = addressDraft,
                    onValueChange = { addressDraft = it },
                    placeholder = "Enter folder path...",
                    onSubmit = {
                        isEditingAddressBar = false
                        if (addressDraft.isNotBlank()) {
                            onSetThisPcHome(false)
                            onNavigateToPath(addressDraft.trim())
                        }
                    },
                    testTag = "files_address_input",
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { isEditingAddressBar = false },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cancel path edit", tint = pal.textSecondary, modifier = Modifier.size(15.dp))
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(4.dp))
                        .background(pal.controlFill)
                        .border(1.dp, pal.glassBorder, RoundedCornerShape(4.dp))
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    if (showThisPcHome) {
                        Text(
                            text = "This PC",
                            style = MaterialTheme.typography.labelSmall,
                            color = pal.accent,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    } else {
                        val segments = remember(currentPath) {
                            buildPathBreadcrumbs(currentPath)
                        }
                        Text(
                            text = "This PC",
                            style = MaterialTheme.typography.labelSmall,
                            color = pal.textSecondary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .clickable { onSetThisPcHome(true) }
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                        segments.forEach { (label, targetPath) ->
                            Text(" > ", style = MaterialTheme.typography.labelSmall, color = pal.textSecondary)
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (targetPath == currentPath) pal.accent else pal.textPrimary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(3.dp))
                                    .clickable { onNavigateToPath(targetPath) }
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit path",
                        tint = pal.textSecondary,
                        modifier = Modifier
                            .size(14.dp)
                            .clickable {
                                addressDraft = currentPath
                                isEditingAddressBar = true
                            }
                    )
                }
            }

            Win11TextBox(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    if (it.isNotBlank()) onSetThisPcHome(false)
                },
                placeholder = "Search",
                leadingIcon = Icons.Rounded.Search,
                testTag = "files_search_input",
                modifier = Modifier
                    .width(142.dp)
                    .onGloballyPositioned { coords ->
                        mouseController?.registerTextInputRegion("explorer_search", coords.boundsInRoot())
                    }
            )
        }

        HorizontalDivider(color = pal.glassBorder)

        if (!hasAllFilesPermission && !storageBannerDismissed) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AmberWarning.copy(alpha = 0.14f))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Workspace mode active. Allow Full Storage to browse Internal Storage (D:)",
                        style = MaterialTheme.typography.bodySmall,
                        color = pal.textPrimary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Win11FluentButton(
                        text = "Allow Storage",
                        isPrimary = false,
                        onClick = onRequestStoragePermission
                    )
                    IconButton(
                        onClick = { storageBannerDismissed = true },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss storage banner",
                            tint = pal.textSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }

        if (!statusMessage.isNullOrBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(pal.accent.copy(alpha = 0.14f))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(statusMessage, style = MaterialTheme.typography.bodySmall, color = pal.accent, modifier = Modifier.weight(1f))
                Win11FluentButton(
                    text = "OK",
                    isPrimary = false,
                    onClick = onClearStatus
                )
            }
        }

        // Body: Win11 Navigation Sidebar + Content Pane + Optional Preview Pane
        Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
            // Left Tree Navigation Sidebar
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .width(138.dp)
                    .fillMaxHeight()
                    .background(pal.subtleFill)
                    .verticalScroll(rememberScrollState())
                    .padding(6.dp)
            ) {
                sidebarItems.forEach { nav ->
                    val isSelected = nav.key == "THIS_PC" && showThisPcHome
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (isSelected) pal.accent.copy(alpha = 0.24f) else Color.Transparent)
                            .clickable {
                                when (nav.key) {
                                    "THIS_PC" -> onSetThisPcHome(true)
                                    "RECYCLE" -> onOpenRecycleBin()
                                    else -> {
                                        onSetThisPcHome(false)
                                        onQuickLocation(nav.key)
                                    }
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 7.dp)
                    ) {
                        Icon(nav.icon, contentDescription = null, tint = nav.tint, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = nav.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = pal.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(pal.glassBorder)
            )

            // Right Main Pane (Supports Marquee Multi-Selection & Auto-Scroll)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .onGloballyPositioned { coords ->
                        val bounds = coords.boundsInRoot()
                        contentBounds = bounds
                        if (!showThisPcHome) {
                            mouseController?.explorerContentBounds = bounds
                        } else {
                            mouseController?.explorerContentBounds = Rect.Zero
                        }
                    }
                    .then(
                        if (!showThisPcHome && (isBoxSelectArmed || selectionMode)) {
                            Modifier.pointerInput(currentPath, isBoxSelectArmed, selectionMode) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val startLocal = down.position
                                    val startRoot = contentBounds.topLeft + startLocal
                                    var didBoxDrag = false
                                    try {
                                        while (true) {
                                            val ev = awaitPointerEvent()
                                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: ev.changes.firstOrNull()
                                            if (ch == null || !ch.pressed) break
                                            val curLocal = ch.position
                                            val dist = hypot(
                                                (curLocal.x - startLocal.x).toDouble(),
                                                (curLocal.y - startLocal.y).toDouble()
                                            ).toFloat()
                                            if (dist > 14f) {
                                                didBoxDrag = true
                                                val curRoot = contentBounds.topLeft + curLocal
                                                val rect = Rect(
                                                    left = min(startRoot.x, curRoot.x).coerceIn(contentBounds.left, contentBounds.right),
                                                    top = min(startRoot.y, curRoot.y).coerceIn(contentBounds.top, contentBounds.bottom),
                                                    right = max(startRoot.x, curRoot.x).coerceIn(contentBounds.left, contentBounds.right),
                                                    bottom = max(startRoot.y, curRoot.y).coerceIn(contentBounds.top, contentBounds.bottom)
                                                )
                                                mouseController?.explorerMarqueeRect = rect
                                                selectedPaths = itemBoundsMap.filterValues { it.overlaps(rect) }.keys
                                                ch.consume()
                                            }
                                        }
                                    } finally {
                                        if (didBoxDrag) {
                                            mouseController?.explorerMarqueeRect = null
                                        }
                                    }
                                }
                            }
                        } else {
                            Modifier
                        }
                    )
                    .padding(10.dp)
            ) {
                if (showThisPcHome) {
                    val ratio = if (telemetry.storageTotalGb > 0f) {
                        (telemetry.storageUsedGb / telemetry.storageTotalGb).coerceIn(0f, 1f)
                    } else 0.35f
                    val freeGb = (telemetry.storageTotalGb - telemetry.storageUsedGb).coerceAtLeast(0f)

                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    ) {
                        Text("Devices and drives (2)", style = MaterialTheme.typography.titleSmall, color = pal.textPrimary)

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            DriveCard(
                                title = "Local Disk (C:)",
                                subtitle = "DeskDroid OS System Workspace",
                                usedText = "Workspace Ready",
                                progress = 0.28f,
                                onClick = {
                                    onSetThisPcHome(false)
                                    onQuickLocation("C_DRIVE")
                                },
                                modifier = Modifier.weight(1f)
                            )
                            DriveCard(
                                title = "Internal Storage (D:)",
                                subtitle = String.format(Locale.US, "%.1f GB free of %.1f GB", freeGb, telemetry.storageTotalGb),
                                usedText = String.format(Locale.US, "%.1f GB used", telemetry.storageUsedGb),
                                progress = ratio,
                                onClick = {
                                    onSetThisPcHome(false)
                                    onQuickLocation("D_DRIVE")
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Text("Folders (6)", style = MaterialTheme.typography.titleSmall, color = pal.textPrimary)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                        ) {
                            sidebarItems.filter { it.key in setOf("DESKTOP", "DOWNLOADS", "DOCUMENTS", "PICTURES", "MUSIC", "MOVIES") }.forEach { f ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(92.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(pal.controlFill)
                                        .border(1.dp, pal.glassBorder, RoundedCornerShape(8.dp))
                                        .clickable {
                                            onSetThisPcHome(false)
                                            onQuickLocation(f.key)
                                        }
                                        .padding(10.dp)
                                ) {
                                    Icon(f.icon, contentDescription = f.label, tint = f.tint, modifier = Modifier.size(28.dp))
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(f.label, style = MaterialTheme.typography.bodySmall, color = pal.textPrimary, maxLines = 1)
                                }
                            }
                        }
                    }
                } else if (sortedFiles.isEmpty()) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.Folder, contentDescription = null, tint = pal.textSecondary.copy(alpha = 0.45f), modifier = Modifier.size(44.dp))
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("This folder is empty.", style = MaterialTheme.typography.bodyMedium, color = pal.textSecondary)
                        }
                    }
                } else if (isGridView) {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Adaptive(minSize = 104.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(sortedFiles, key = { it.path }) { item ->
                            val (icon, tint) = iconAndColorForFile(item, pal.textSecondary)
                            val isSelected = item.path in selectedPaths
                            val isHovered = mouseController?.hoveredFileExplorerPath == item.path
                            var itemCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

                            DisposableEffect(item.path) {
                                onDispose {
                                    mouseController?.unregisterFileExplorerItemRegion(item.path)
                                    itemBoundsMap.remove(item.path)
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        when {
                                            isSelected -> pal.accent.copy(alpha = 0.24f)
                                            isHovered -> pal.controlFillHover
                                            else -> pal.controlFill
                                        }
                                    )
                                    .border(
                                        width = if (isSelected || isHovered) 1.dp else 0.7.dp,
                                        color = when {
                                            isSelected -> pal.accent.copy(alpha = 0.85f)
                                            isHovered -> pal.accent.copy(alpha = 0.35f)
                                            else -> Color.Transparent
                                        },
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .onGloballyPositioned { coords ->
                                        itemCoords = coords
                                        val b = coords.boundsInRoot()
                                        itemBoundsMap[item.path] = b
                                        mouseController?.registerFileExplorerItemRegion(b, item)
                                    }
                                    .pointerInput(item.path, selectedPaths, mouseController) {
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            val isMouseDragMode = mouseController?.isLeftButtonHeld == true || mouseController?.isDragActive == true
                                            var totalDx = 0f
                                            var totalDy = 0f
                                            var startedFingerDrag = false
                                            var startedAnyDrag = false
                                            try {
                                                while (true) {
                                                    val event = awaitPointerEvent()
                                                    val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                                    if (change == null || !change.pressed) break
                                                    val delta = change.positionChange()
                                                    totalDx += delta.x
                                                    totalDy += delta.y
                                                    val dist = hypot(totalDx.toDouble(), totalDy.toDouble()).toFloat()

                                                    if (!startedAnyDrag && mouseController != null && mouseController.activeDragPayload == null && !mouseController.isExplorerBoxSelectArmed) {
                                                        if (isMouseDragMode && dist > 6f) {
                                                            startedAnyDrag = true
                                                            mouseController.startPayloadDrag(dragPayloadForItem(item))
                                                            change.consume()
                                                        } else if (!isMouseDragMode && !selectionMode && dist > 20f && abs(totalDx) > abs(totalDy) * 1.25f) {
                                                            startedAnyDrag = true
                                                            startedFingerDrag = true
                                                            mouseController.startPayloadDrag(dragPayloadForItem(item))
                                                            itemCoords?.let { c ->
                                                                mouseController.updateFingerDragPosition(c.localToRoot(change.position))
                                                            }
                                                            change.consume()
                                                        }
                                                    } else if (startedFingerDrag && delta != Offset.Zero) {
                                                        itemCoords?.let { c ->
                                                            mouseController?.updateFingerDragPosition(c.localToRoot(change.position))
                                                        }
                                                        change.consume()
                                                    }
                                                }
                                            } finally {
                                                if (startedFingerDrag) {
                                                    mouseController?.endFingerDragHold()
                                                }
                                            }
                                        }
                                    }
                                    .clickable { handleItemClick(item) }
                                    .padding(10.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(icon, contentDescription = item.name, tint = tint, modifier = Modifier.size(32.dp))
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = pal.textPrimary,
                                        maxLines = 2,
                                        textAlign = TextAlign.Center,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (selectionMode || selectedNodes.size > 1) {
                                    Icon(
                                        imageVector = if (isSelected) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                        contentDescription = if (isSelected) "Selected" else "Not selected",
                                        tint = if (isSelected) pal.accent else pal.textSecondary.copy(alpha = 0.6f),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Sortable Win11 Details Table Header
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            SortableHeaderCell(
                                label = "Name",
                                field = ExplorerSortField.NAME,
                                activeField = sortField,
                                ascending = sortAscending,
                                onClick = {
                                    if (sortField == ExplorerSortField.NAME) sortAscending = !sortAscending
                                    else {
                                        sortField = ExplorerSortField.NAME
                                        sortAscending = true
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            SortableHeaderCell(
                                label = "Date modified",
                                field = ExplorerSortField.DATE_MODIFIED,
                                activeField = sortField,
                                ascending = sortAscending,
                                onClick = {
                                    if (sortField == ExplorerSortField.DATE_MODIFIED) sortAscending = !sortAscending
                                    else {
                                        sortField = ExplorerSortField.DATE_MODIFIED
                                        sortAscending = false
                                    }
                                },
                                modifier = Modifier.width(96.dp)
                            )
                            SortableHeaderCell(
                                label = "Type",
                                field = ExplorerSortField.TYPE,
                                activeField = sortField,
                                ascending = sortAscending,
                                onClick = {
                                    if (sortField == ExplorerSortField.TYPE) sortAscending = !sortAscending
                                    else {
                                        sortField = ExplorerSortField.TYPE
                                        sortAscending = true
                                    }
                                },
                                modifier = Modifier.width(56.dp)
                            )
                            SortableHeaderCell(
                                label = "Size",
                                field = ExplorerSortField.SIZE,
                                activeField = sortField,
                                ascending = sortAscending,
                                alignEnd = true,
                                onClick = {
                                    if (sortField == ExplorerSortField.SIZE) sortAscending = !sortAscending
                                    else {
                                        sortField = ExplorerSortField.SIZE
                                        sortAscending = false
                                    }
                                },
                                modifier = Modifier.width(64.dp)
                            )
                            Spacer(modifier = Modifier.width(34.dp))
                        }
                        HorizontalDivider(color = pal.glassBorder)

                        LazyColumn(
                            state = listState,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            contentPadding = PaddingValues(top = 4.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(sortedFiles, key = { it.path }) { item ->
                                var menuExpanded by remember { mutableStateOf(false) }
                                val (icon, tint) = iconAndColorForFile(item, pal.textSecondary)
                                val isSelected = item.path in selectedPaths
                                val isHovered = mouseController?.hoveredFileExplorerPath == item.path
                                var itemCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

                                DisposableEffect(item.path) {
                                    onDispose {
                                        mouseController?.unregisterFileExplorerItemRegion(item.path)
                                        itemBoundsMap.remove(item.path)
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            when {
                                                isSelected -> pal.accent.copy(alpha = 0.24f)
                                                isHovered -> pal.controlFillHover
                                                else -> pal.controlFill.copy(alpha = 0.45f)
                                            }
                                        )
                                        .border(
                                            width = if (isSelected || isHovered) 1.dp else 0.dp,
                                            color = when {
                                                isSelected -> pal.accent.copy(alpha = 0.85f)
                                                isHovered -> pal.accent.copy(alpha = 0.35f)
                                                else -> Color.Transparent
                                            },
                                            shape = RoundedCornerShape(6.dp)
                                        )
                                        .onGloballyPositioned { coords ->
                                            itemCoords = coords
                                            val b = coords.boundsInRoot()
                                            itemBoundsMap[item.path] = b
                                            mouseController?.registerFileExplorerItemRegion(b, item)
                                        }
                                        .pointerInput(item.path, selectedPaths, mouseController) {
                                            awaitEachGesture {
                                                val down = awaitFirstDown(requireUnconsumed = false)
                                                val isMouseDragMode = mouseController?.isLeftButtonHeld == true || mouseController?.isDragActive == true
                                                var totalDx = 0f
                                                var totalDy = 0f
                                                var startedFingerDrag = false
                                                var startedAnyDrag = false
                                                try {
                                                    while (true) {
                                                        val event = awaitPointerEvent()
                                                        val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                                        if (change == null || !change.pressed) break
                                                        val delta = change.positionChange()
                                                        totalDx += delta.x
                                                        totalDy += delta.y
                                                        val dist = hypot(totalDx.toDouble(), totalDy.toDouble()).toFloat()

                                                        if (!startedAnyDrag && mouseController != null && mouseController.activeDragPayload == null && !mouseController.isExplorerBoxSelectArmed) {
                                                            if (isMouseDragMode && dist > 6f) {
                                                                startedAnyDrag = true
                                                                mouseController.startPayloadDrag(dragPayloadForItem(item))
                                                                change.consume()
                                                            } else if (!isMouseDragMode && !selectionMode && dist > 20f && abs(totalDx) > abs(totalDy) * 1.25f) {
                                                                startedAnyDrag = true
                                                                startedFingerDrag = true
                                                                mouseController.startPayloadDrag(dragPayloadForItem(item))
                                                                itemCoords?.let { c ->
                                                                    mouseController.updateFingerDragPosition(c.localToRoot(change.position))
                                                                }
                                                                change.consume()
                                                            }
                                                        } else if (startedFingerDrag && delta != Offset.Zero) {
                                                            itemCoords?.let { c ->
                                                                mouseController?.updateFingerDragPosition(c.localToRoot(change.position))
                                                            }
                                                            change.consume()
                                                        }
                                                    }
                                                } finally {
                                                    if (startedFingerDrag) {
                                                        mouseController?.endFingerDragHold()
                                                    }
                                                }
                                            }
                                        }
                                        .clickable { handleItemClick(item) }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        if (selectionMode || selectedNodes.size > 1) {
                                            Icon(
                                                imageVector = if (isSelected) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                                contentDescription = if (isSelected) "Selected" else "Not selected",
                                                tint = if (isSelected) pal.accent else pal.textSecondary,
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clickable {
                                                        selectedPaths = if (item.path in selectedPaths) {
                                                            selectedPaths - item.path
                                                        } else {
                                                            selectedPaths + item.path
                                                        }
                                                    }
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = pal.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = if (item.lastModified > 0L) dateFormatter.format(Date(item.lastModified)) else "-",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = pal.textSecondary,
                                        modifier = Modifier.width(96.dp)
                                    )
                                    Text(
                                        text = if (item.isDirectory) "Folder" else item.extension.uppercase().ifBlank { "File" },
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = pal.textSecondary,
                                        maxLines = 1,
                                        modifier = Modifier.width(56.dp)
                                    )
                                    Text(
                                        text = if (item.isDirectory) "${item.childCount} items" else DeskDroidViewModel.formatBytes(item.sizeBytes),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = pal.textSecondary,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.width(64.dp)
                                    )

                                    var moreBtnBounds by remember { mutableStateOf(Rect.Zero) }
                                    Box {
                                        IconButton(
                                            onClick = { menuExpanded = true },
                                            modifier = Modifier
                                                .size(30.dp)
                                                .onGloballyPositioned { moreBtnBounds = it.boundsInRoot() }
                                        ) {
                                            Icon(Icons.Rounded.MoreVert, contentDescription = "File options", tint = pal.textSecondary, modifier = Modifier.size(16.dp))
                                        }
                                        OsInWindowDropdownMenu(
                                            expanded = menuExpanded,
                                            onDismissRequest = { menuExpanded = false },
                                            anchorBoundsInRoot = moreBtnBounds
                                        ) {
                                            val batchMode = item.path in selectedPaths && selectedNodes.size > 1
                                            val actionTargets = if (batchMode) selectedNodes else listOf(item)
                                            val batchSuffix = if (batchMode) " (${actionTargets.size})" else ""
                                            OsMenuItem(
                                                text = { Text("Open") },
                                                onClick = {
                                                    menuExpanded = false
                                                    onOpenItem(item)
                                                }
                                            )
                                            if (!item.isDirectory) {
                                                OsMenuItem(
                                                    text = { Text("Open in DeskCode") },
                                                    leadingIcon = { Icon(Icons.Rounded.Code, contentDescription = null, tint = pal.accent) },
                                                    onClick = {
                                                        menuExpanded = false
                                                        onOpenInCodeEditor(item)
                                                    }
                                                )
                                            } else {
                                                OsMenuItem(
                                                    text = { Text("Open in Terminal") },
                                                    leadingIcon = { Icon(Icons.Rounded.Terminal, contentDescription = null, tint = pal.accent) },
                                                    onClick = {
                                                        menuExpanded = false
                                                        onOpenFolderInTerminal(item.path)
                                                    }
                                                )
                                            }
                                            OsMenuItem(
                                                text = { Text("Copy$batchSuffix") },
                                                leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                                                onClick = {
                                                    menuExpanded = false
                                                    onCopyItems(actionTargets)
                                                }
                                            )
                                            OsMenuItem(
                                                text = { Text("Cut$batchSuffix") },
                                                leadingIcon = { Icon(Icons.Rounded.ContentCut, contentDescription = null) },
                                                onClick = {
                                                    menuExpanded = false
                                                    onCutItems(actionTargets)
                                                }
                                            )
                                            HorizontalDivider(color = pal.glassBorder)
                                            OsMenuItem(
                                                text = { Text("Copy to Desktop$batchSuffix") },
                                                leadingIcon = { Icon(Icons.Rounded.DesktopWindows, contentDescription = null, tint = pal.accent) },
                                                onClick = {
                                                    menuExpanded = false
                                                    onCopyItemsToDesktop(actionTargets)
                                                }
                                            )
                                            OsMenuItem(
                                                text = { Text("Move to Desktop$batchSuffix") },
                                                leadingIcon = { Icon(Icons.Rounded.DesktopWindows, contentDescription = null, tint = AmberWarning) },
                                                onClick = {
                                                    menuExpanded = false
                                                    onMoveItemsToDesktop(actionTargets)
                                                }
                                            )
                                            OsMenuItem(
                                                text = { Text("Create Desktop Shortcut$batchSuffix") },
                                                leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null, tint = EmeraldSuccess) },
                                                onClick = {
                                                    menuExpanded = false
                                                    onCreateDesktopShortcuts(actionTargets)
                                                }
                                            )
                                            HorizontalDivider(color = pal.glassBorder)
                                            OsMenuItem(
                                                text = { Text("Compress to .zip$batchSuffix") },
                                                leadingIcon = { Icon(Icons.Rounded.FolderZip, contentDescription = null, tint = IndigoAccent) },
                                                onClick = {
                                                    menuExpanded = false
                                                    onCompressItemsZip(actionTargets)
                                                }
                                            )
                                            if (!item.isDirectory && item.extension == "zip") {
                                                OsMenuItem(
                                                    text = { Text("Extract Here") },
                                                    leadingIcon = { Icon(Icons.Rounded.Unarchive, contentDescription = null, tint = EmeraldSuccess) },
                                                    onClick = {
                                                        menuExpanded = false
                                                        onExtractZip(item)
                                                    }
                                                )
                                            }
                                            HorizontalDivider(color = pal.glassBorder)
                                            if (!batchMode) {
                                                OsMenuItem(
                                                    text = { Text("Rename") },
                                                    leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = null) },
                                                    onClick = {
                                                        menuExpanded = false
                                                        renameTarget = item
                                                    }
                                                )
                                            }
                                            OsMenuItem(
                                                text = { Text("Move to Recycle Bin$batchSuffix", color = ShutdownRed) },
                                                leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = ShutdownRed) },
                                                onClick = {
                                                    menuExpanded = false
                                                    onDeleteItems(actionTargets)
                                                    if (batchMode) selectedPaths = emptySet()
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // In-Window Marquee Selection Box Overlay
                if (marqueeRect != null && contentBounds != Rect.Zero) {
                    val leftPx = (marqueeRect.left - contentBounds.left - with(density) { 10.dp.toPx() }).coerceAtLeast(0f)
                    val topPx = (marqueeRect.top - contentBounds.top - with(density) { 10.dp.toPx() }).coerceAtLeast(0f)
                    val wDp = with(density) { marqueeRect.width.coerceAtLeast(2f).toDp() }
                    val hDp = with(density) { marqueeRect.height.coerceAtLeast(2f).toDp() }
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(leftPx.roundToInt(), topPx.roundToInt()) }
                            .width(wDp)
                            .height(hDp)
                            .background(pal.accent.copy(alpha = 0.22f))
                            .border(1.2.dp, pal.accent.copy(alpha = 0.92f))
                    )
                }
            }

            // Toggleable Windows 11 Pro Preview Pane
            if (showPreviewPane && !showThisPcHome) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(pal.glassBorder)
                )
                ExplorerPreviewPane(
                    selectedNodes = selectedNodes,
                    dateFormatter = dateFormatter,
                    onOpenItem = onOpenItem,
                    onOpenInCodeEditor = onOpenInCodeEditor,
                    onOpenFolderInTerminal = onOpenFolderInTerminal,
                    onCopyItemsToDesktop = onCopyItemsToDesktop,
                    onCompressItemsZip = onCompressItemsZip,
                    modifier = Modifier
                        .width(196.dp)
                        .fillMaxHeight()
                )
            }
        }

        // Windows 11 Details Status Bar
        HorizontalDivider(color = pal.glassBorder)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .background(pal.subtleFill)
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            val statusSummary = when {
                showThisPcHome -> "2 drives • This PC"
                selectedNodes.size > 1 -> {
                    val totalSize = selectedNodes.sumOf { if (it.isDirectory) 0L else it.sizeBytes }
                    "${sortedFiles.size} items  |  ${selectedNodes.size} selected (${DeskDroidViewModel.formatBytes(totalSize)})"
                }
                singleSelectedNode != null -> {
                    val sz = if (singleSelectedNode.isDirectory) "${singleSelectedNode.childCount} items" else DeskDroidViewModel.formatBytes(singleSelectedNode.sizeBytes)
                    "${sortedFiles.size} items  |  1 selected ($sz)"
                }
                else -> "${sortedFiles.size} items"
            }
            Text(
                text = statusSummary,
                style = MaterialTheme.typography.labelSmall,
                color = pal.textSecondary
            )
            Text(
                text = buildString {
                    append(if (isGridView) "Large icons" else "Details")
                    if (showPreviewPane && !showThisPcHome) append(" • Preview")
                },
                style = MaterialTheme.typography.labelSmall,
                color = pal.textSecondary
            )
        }
    }

    if (showNewFolderDialog) {
        var folderName by remember { mutableStateOf("") }
        OsInWindowDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text("Create New Folder") },
            text = {
                Win11TextBox(
                    value = folderName,
                    onValueChange = { folderName = it },
                    label = "Folder Name",
                    onSubmit = {
                        onCreateFolder(folderName)
                        showNewFolderDialog = false
                    }
                )
            },
            confirmButton = {
                Win11FluentButton(
                    text = "Create",
                    isPrimary = true,
                    onClick = {
                        onCreateFolder(folderName)
                        showNewFolderDialog = false
                    }
                )
            },
            dismissButton = {
                Win11FluentButton(
                    text = "Cancel",
                    isPrimary = false,
                    onClick = { showNewFolderDialog = false }
                )
            }
        )
    }

    if (showNewFileDialog) {
        var fileName by remember { mutableStateOf("New Document.txt") }
        OsInWindowDialog(
            onDismissRequest = { showNewFileDialog = false },
            title = { Text("Create New Text Document") },
            text = {
                Win11TextBox(
                    value = fileName,
                    onValueChange = { fileName = it },
                    label = "File Name",
                    onSubmit = {
                        onCreateTextFile(fileName)
                        showNewFileDialog = false
                    }
                )
            },
            confirmButton = {
                Win11FluentButton(
                    text = "Create",
                    isPrimary = true,
                    onClick = {
                        onCreateTextFile(fileName)
                        showNewFileDialog = false
                    }
                )
            },
            dismissButton = {
                Win11FluentButton(
                    text = "Cancel",
                    isPrimary = false,
                    onClick = { showNewFileDialog = false }
                )
            }
        )
    }

    renameTarget?.let { target ->
        var newName by remember(target) { mutableStateOf(target.name) }
        OsInWindowDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename") },
            text = {
                Win11TextBox(
                    value = newName,
                    onValueChange = { newName = it },
                    label = "New Name",
                    onSubmit = {
                        onRenameItem(target, newName)
                        renameTarget = null
                    }
                )
            },
            confirmButton = {
                Win11FluentButton(
                    text = "Save",
                    isPrimary = true,
                    onClick = {
                        onRenameItem(target, newName)
                        renameTarget = null
                    }
                )
            },
            dismissButton = {
                Win11FluentButton(
                    text = "Cancel",
                    isPrimary = false,
                    onClick = { renameTarget = null }
                )
            }
        )
    }
}

@Composable
private fun SortableHeaderCell(
    label: String,
    field: ExplorerSortField,
    activeField: ExplorerSortField,
    ascending: Boolean,
    alignEnd: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalWin11Palette.current
    val isActive = activeField == field
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (alignEnd) Arrangement.End else Arrangement.Start,
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .testTag("explorer_sort_${field.name.lowercase()}")
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
            color = if (isActive) pal.accent else pal.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (isActive) {
            Spacer(modifier = Modifier.width(2.dp))
            Icon(
                imageVector = if (ascending) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                contentDescription = if (ascending) "Ascending" else "Descending",
                tint = pal.accent,
                modifier = Modifier.size(11.dp)
            )
        }
    }
}

@Composable
private fun ExplorerPreviewPane(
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
                            imageVector = if (entry.isDirectory) Icons.Rounded.Folder else Icons.Rounded.InsertDriveFile,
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

@Composable
private fun RibbonActionChip(
    icon: ImageVector,
    label: String,
    tint: Color,
    isActive: Boolean = false,
    testTag: String,
    onClick: () -> Unit
) {
    val pal = LocalWin11Palette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (isActive) pal.accent.copy(alpha = 0.22f) else pal.controlFill)
            .border(1.dp, if (isActive) pal.accent else pal.glassBorder, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp)
            .testTag(testTag)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = pal.textPrimary)
    }
}

@Composable
private fun DriveCard(
    title: String,
    subtitle: String,
    usedText: String,
    progress: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalWin11Palette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(pal.controlFill)
            .border(1.dp, pal.glassBorder, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Storage, contentDescription = null, tint = pal.accent, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = pal.textPrimary, fontWeight = FontWeight.SemiBold)
                Text(usedText, style = MaterialTheme.typography.labelSmall, color = pal.textSecondary)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { progress },
            color = if (progress > 0.85f) ShutdownRed else pal.accent,
            trackColor = pal.subtleFill,
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = pal.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun buildPathBreadcrumbs(path: String): List<Pair<String, String>> {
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

private fun iconAndColorForFile(item: FileItemNode, defaultTint: Color): Pair<ImageVector, Color> = when (item.category) {
    FileMimeCategory.FOLDER -> Icons.Rounded.Folder to AmberWarning
    FileMimeCategory.IMAGE -> Icons.Rounded.Image to Color(0xFFA78BFA)
    FileMimeCategory.VIDEO -> Icons.Rounded.VideoFile to Color(0xFFF472B6)
    FileMimeCategory.AUDIO -> Icons.Rounded.AudioFile to EmeraldSuccess
    FileMimeCategory.TEXT -> Icons.Rounded.Description to CyanAccent
    FileMimeCategory.APK -> Icons.Rounded.Android to Color(0xFF34D399)
    FileMimeCategory.ARCHIVE -> Icons.Rounded.Archive to IndigoAccent
    FileMimeCategory.OTHER -> Icons.Rounded.InsertDriveFile to defaultTint
}
