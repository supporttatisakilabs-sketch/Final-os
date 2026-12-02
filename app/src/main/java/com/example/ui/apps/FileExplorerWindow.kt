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
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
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
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Preview
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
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
import com.example.model.ExplorerViewMode
import com.example.model.FileItemNode
import com.example.model.FileMimeCategory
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
import com.example.ui.theme.LocalWin11Palette
import com.example.ui.theme.ShutdownRed
import com.example.viewmodel.DeskDroidViewModel
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun FileExplorerWindow(
    currentPath: String,
    files: List<FileItemNode>,
    telemetry: SystemTelemetry,
    hasAllFilesPermission: Boolean,
    clipboardPath: String?,
    statusMessage: String?,
    explorerTabs: List<ExplorerTabState> = listOf(ExplorerTabState("tab_default", "This PC", currentPath, true)),
    activeTabId: String = explorerTabs.firstOrNull()?.id.orEmpty(),
    viewMode: ExplorerViewMode = ExplorerViewMode.DETAILS,
    showHiddenFiles: Boolean = false,
    workspaceRootPath: String = "",
    externalRootPath: String = "",
    desktopRootPath: String = "",
    selectedPaths: Set<String> = emptySet(),
    onSelectedPathsChange: (Set<String>) -> Unit = {},
    onChangeViewMode: (ExplorerViewMode) -> Unit = {},
    onToggleShowHidden: (Boolean) -> Unit = {},
    pickerRequest: Pair<Boolean, List<String>>? = null,
    onRequestPicker: (isMove: Boolean, paths: List<String>) -> Unit = { _, _ -> },
    onDismissPicker: () -> Unit = {},
    onMoveItemsToFolder: (List<String>, String) -> Unit = { _, _ -> },
    onCopyItemsToFolder: (List<String>, String) -> Unit = { _, _ -> },
    onListPickerDirs: suspend (String) -> List<FileItemNode> = { emptyList() },
    onCreateFolderInPicker: (String, String, (String?) -> Unit) -> Unit = { _, _, cb -> cb(null) },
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
    val showThisPcHome = activeTab?.showThisPcHome ?: true
    var isEditingAddressBar by remember { mutableStateOf(false) }
    var addressDraft by remember(currentPath) { mutableStateOf(currentPath) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<FileItemNode?>(null) }

    var showNewMenu by remember { mutableStateOf(false) }
    var newBtnBounds by remember { mutableStateOf(Rect.Zero) }
    var showViewMenu by remember { mutableStateOf(false) }
    var viewBtnBounds by remember { mutableStateOf(Rect.Zero) }

    var selectionMode by remember { mutableStateOf(false) }
    var showPreviewPane by remember { mutableStateOf(false) }
    var showCompactSidebarDrawer by remember { mutableStateOf(false) }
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

    LaunchedEffect(showNewFolderDialog, showNewFileDialog, renameTarget, pickerRequest, showCompactSidebarDrawer, mouseController) {
        mouseController?.explorerHasModalOpen =
            showNewFolderDialog || showNewFileDialog || renameTarget != null || pickerRequest != null || showCompactSidebarDrawer
    }

    DisposableEffect(currentPath, showThisPcHome, viewMode, mouseController) {
        onDispose {
            mouseController?.clearFileExplorerItemRegions()
            mouseController?.unregisterTextInputRegion("explorer_search")
            mouseController?.explorerContentBounds = Rect.Zero
            mouseController?.explorerMarqueeRect = null
            mouseController?.isExplorerBoxSelectArmed = false
            mouseController?.explorerHasModalOpen = false
            itemBoundsMap.clear()
        }
    }

    val marqueeRect = mouseController?.explorerMarqueeRect
    LaunchedEffect(marqueeRect) {
        if (marqueeRect != null) {
            val hitting = itemBoundsMap.filterValues { it.overlaps(marqueeRect) }.keys
            if (!wasMarqueeActive) {
                wasMarqueeActive = true
                marqueeScrolledOnce = false
                onSelectedPathsChange(hitting)
            } else if (!marqueeScrolledOnce) {
                onSelectedPathsChange(hitting)
            } else {
                val offscreenKeep = selectedPaths.filter { it !in itemBoundsMap }.toSet()
                onSelectedPathsChange(offscreenKeep + hitting)
            }
        } else {
            wasMarqueeActive = false
            marqueeScrolledOnce = false
        }
    }

    val autoScrollDelta = mouseController?.explorerAutoScrollDelta ?: 0f
    LaunchedEffect(autoScrollDelta, viewMode, showThisPcHome) {
        if (autoScrollDelta != 0f && !showThisPcHome) {
            marqueeScrolledOnce = true
            while (true) {
                if (viewMode == ExplorerViewMode.DETAILS) {
                    listState.scrollBy(autoScrollDelta)
                } else {
                    gridState.scrollBy(autoScrollDelta)
                }
                mouseController?.explorerMarqueeRect?.let { rect ->
                    val hitting = itemBoundsMap.filterValues { it.overlaps(rect) }.keys
                    val offscreenKeep = selectedPaths.filter { it !in itemBoundsMap }.toSet()
                    onSelectedPathsChange(offscreenKeep + hitting)
                }
                delay(16L)
            }
        }
    }

    fun togglePathSelection(path: String) {
        val updated = if (path in selectedPaths) selectedPaths - path else selectedPaths + path
        onSelectedPathsChange(updated)
    }

    fun handleItemClick(item: FileItemNode) {
        val now = System.currentTimeMillis()
        if (selectionMode) {
            togglePathSelection(item.path)
            return
        }
        if (lastTapPath == item.path && (now - lastTapMs) <= 460L) {
            lastTapMs = 0L
            onSelectedPathsChange(setOf(item.path))
            onOpenItem(item)
        } else {
            onSelectedPathsChange(setOf(item.path))
            lastTapPath = item.path
            lastTapMs = now
        }
    }

    val sidebarItems = remember { buildExplorerSidebarItems() }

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
    val showCheckboxesAlways = selectionMode || selectedPaths.isNotEmpty()

    fun dragPayloadForItem(item: FileItemNode): DragPayload {
        return if (item.path in selectedPaths && selectedNodes.size > 1) {
            DragPayload.MultipleFiles(selectedNodes, fromDesktop = false)
        } else {
            DragPayload.FileOrFolder(item, fromDesktop = false)
        }
    }

    fun selectNavLocation(key: String) {
        showCompactSidebarDrawer = false
        when (key) {
            "THIS_PC" -> onSetThisPcHome(true)
            "RECYCLE" -> onOpenRecycleBin()
            else -> {
                onSetThisPcHome(false)
                onQuickLocation(key)
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(pal.windowSurface)) {
        val isCompactWindow = maxWidth < 540.dp
        val isCompactPreviewOverlay = maxWidth < 620.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Win11 Browser-Style Multi-Tab Strip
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
                            imageVector = if (tab.showThisPcHome) Icons.Rounded.Computer else Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = if (tab.showThisPcHome) CyanAccent else if (active) pal.accent else AmberWarning,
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

            // 2. Win11 Streamlined Command Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(pal.subtleFill)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                // + New Dropdown (Folder / File)
                Box {
                    RibbonActionChip(
                        icon = Icons.Rounded.Add,
                        label = "New",
                        tint = EmeraldSuccess,
                        trailingIcon = Icons.Rounded.ArrowDropDown,
                        testTag = "files_new_menu_button",
                        onClick = {
                            if (showThisPcHome) {
                                onSetThisPcHome(false)
                            }
                            showNewMenu = true
                        },
                        modifier = Modifier.onGloballyPositioned { newBtnBounds = it.boundsInRoot() }
                    )
                    OsInWindowDropdownMenu(
                        expanded = showNewMenu,
                        onDismissRequest = { showNewMenu = false },
                        anchorBoundsInRoot = newBtnBounds
                    ) {
                        OsMenuItem(
                            text = { Text("New Folder") },
                            leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, tint = AmberWarning) },
                            modifier = Modifier.testTag("files_new_folder_button"),
                            onClick = {
                                showNewMenu = false
                                showNewFolderDialog = true
                            }
                        )
                        OsMenuItem(
                            text = { Text("Text Document (.txt)") },
                            leadingIcon = { Icon(Icons.Rounded.NoteAdd, contentDescription = null, tint = CyanAccent) },
                            modifier = Modifier.testTag("files_new_file_button"),
                            onClick = {
                                showNewMenu = false
                                showNewFileDialog = true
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
                    RibbonActionChip(
                        icon = Icons.Rounded.DriveFileMove,
                        label = "Move to$countSuffix",
                        tint = AmberWarning,
                        testTag = "files_move_to_button",
                        onClick = { onRequestPicker(true, selectedNodes.map { it.path }) }
                    )
                    RibbonActionChip(
                        icon = Icons.Rounded.FolderCopy,
                        label = "Copy to$countSuffix",
                        tint = CyanAccent,
                        testTag = "files_copy_to_button",
                        onClick = { onRequestPicker(false, selectedNodes.map { it.path }) }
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
                        icon = Icons.Rounded.Delete,
                        label = "Delete$countSuffix",
                        tint = ShutdownRed,
                        testTag = "files_delete_button",
                        onClick = {
                            onDeleteItems(selectedNodes)
                            onSelectedPathsChange(emptySet())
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
                            label = "Extract",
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
                        onClick = {
                            if (showThisPcHome) onSetThisPcHome(false)
                            onPasteHere()
                        }
                    )
                }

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
                                onSelectedPathsChange(if (allSelected) emptySet() else sortedFiles.map { it.path }.toSet())
                            }
                        )
                    }
                }

                // Win11 View & Sort Dropdown
                Box {
                    val viewIcon = when (viewMode) {
                        ExplorerViewMode.DETAILS -> Icons.Rounded.ViewList
                        ExplorerViewMode.TILES -> Icons.Rounded.ViewAgenda
                        ExplorerViewMode.LARGE_ICONS -> Icons.Rounded.GridView
                    }
                    RibbonActionChip(
                        icon = viewIcon,
                        label = "View",
                        tint = pal.textPrimary,
                        trailingIcon = Icons.Rounded.ArrowDropDown,
                        testTag = "files_view_menu_button",
                        onClick = { showViewMenu = true },
                        modifier = Modifier.onGloballyPositioned { viewBtnBounds = it.boundsInRoot() }
                    )
                    OsInWindowDropdownMenu(
                        expanded = showViewMenu,
                        onDismissRequest = { showViewMenu = false },
                        anchorBoundsInRoot = viewBtnBounds
                    ) {
                        ExplorerViewMode.entries.forEach { mode ->
                            OsMenuItem(
                                text = { Text(mode.label) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = when (mode) {
                                            ExplorerViewMode.DETAILS -> Icons.Rounded.ViewList
                                            ExplorerViewMode.TILES -> Icons.Rounded.ViewAgenda
                                            ExplorerViewMode.LARGE_ICONS -> Icons.Rounded.GridView
                                        },
                                        contentDescription = null,
                                        tint = if (viewMode == mode) pal.accent else pal.textSecondary
                                    )
                                },
                                trailingContent = {
                                    if (viewMode == mode) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = pal.accent, modifier = Modifier.size(14.dp))
                                    }
                                },
                                onClick = {
                                    showViewMenu = false
                                    onChangeViewMode(mode)
                                }
                            )
                        }
                        HorizontalDivider(color = pal.glassBorder)
                        listOf(
                            ExplorerSortField.NAME to "Sort: Name",
                            ExplorerSortField.DATE_MODIFIED to "Sort: Date modified",
                            ExplorerSortField.TYPE to "Sort: Type",
                            ExplorerSortField.SIZE to "Sort: Size"
                        ).forEach { (field, title) ->
                            val activeSort = sortField == field
                            OsMenuItem(
                                text = { Text(title) },
                                trailingContent = {
                                    if (activeSort) {
                                        Icon(
                                            imageVector = if (sortAscending) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                                            contentDescription = null,
                                            tint = pal.accent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                },
                                onClick = {
                                    showViewMenu = false
                                    if (sortField == field) {
                                        sortAscending = !sortAscending
                                    } else {
                                        sortField = field
                                        sortAscending = field == ExplorerSortField.NAME || field == ExplorerSortField.TYPE
                                    }
                                }
                            )
                        }
                        HorizontalDivider(color = pal.glassBorder)
                        OsMenuItem(
                            text = { Text("Show hidden items") },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (showHiddenFiles) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                    contentDescription = null,
                                    tint = if (showHiddenFiles) pal.accent else pal.textSecondary
                                )
                            },
                            trailingContent = {
                                if (showHiddenFiles) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = pal.accent, modifier = Modifier.size(14.dp))
                                }
                            },
                            modifier = Modifier.testTag("files_toggle_hidden_item"),
                            onClick = {
                                showViewMenu = false
                                onToggleShowHidden(!showHiddenFiles)
                            }
                        )
                        OsMenuItem(
                            text = { Text("Preview pane") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Preview,
                                    contentDescription = null,
                                    tint = if (showPreviewPane) pal.accent else pal.textSecondary
                                )
                            },
                            trailingContent = {
                                if (showPreviewPane) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = pal.accent, modifier = Modifier.size(14.dp))
                                }
                            },
                            modifier = Modifier.testTag("files_preview_pane_toggle"),
                            onClick = {
                                showViewMenu = false
                                showPreviewPane = !showPreviewPane
                            }
                        )
                    }
                }

                if (!showThisPcHome) {
                    RibbonActionChip(
                        icon = Icons.Rounded.Terminal,
                        label = "Terminal",
                        tint = pal.accent,
                        testTag = "files_open_terminal_button",
                        onClick = { onOpenFolderInTerminal(currentPath) }
                    )
                }

                RibbonActionChip(
                    icon = Icons.Rounded.Refresh,
                    label = "Refresh",
                    tint = pal.textSecondary,
                    testTag = "files_refresh_button",
                    onClick = onRefresh
                )
            }

            HorizontalDivider(color = pal.glassBorder)

            // 3. Navigation Controls + Address Breadcrumb + Search
            val canGoBack = activeTab?.backStack?.isNotEmpty() == true
            val canGoForward = activeTab?.forwardStack?.isNotEmpty() == true
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(pal.glassSurface)
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                if (isCompactWindow) {
                    IconButton(
                        onClick = { showCompactSidebarDrawer = !showCompactSidebarDrawer },
                        modifier = Modifier.size(30.dp).testTag("files_sidebar_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = "Toggle Navigation Sidebar",
                            tint = if (showCompactSidebarDrawer) pal.accent else pal.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onNavigateBack,
                    enabled = canGoBack,
                    modifier = Modifier.size(28.dp).testTag("files_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = if (canGoBack) pal.textPrimary else pal.textSecondary.copy(alpha = 0.4f),
                        modifier = Modifier.size(15.dp)
                    )
                }
                IconButton(
                    onClick = onNavigateForward,
                    enabled = canGoForward,
                    modifier = Modifier.size(28.dp).testTag("files_forward_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Forward",
                        tint = if (canGoForward) pal.textPrimary else pal.textSecondary.copy(alpha = 0.4f),
                        modifier = Modifier.size(15.dp)
                    )
                }
                IconButton(
                    onClick = {
                        if (showThisPcHome) onSetThisPcHome(false)
                        onNavigateUp()
                    },
                    modifier = Modifier.size(28.dp).testTag("files_up_button")
                ) {
                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Up", tint = pal.textPrimary, modifier = Modifier.size(15.dp))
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
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cancel path edit", tint = pal.textSecondary, modifier = Modifier.size(14.dp))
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
                        Text(
                            text = "This PC",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (showThisPcHome) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (showThisPcHome) pal.accent else pal.textSecondary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .clickable { onSetThisPcHome(true) }
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                                .testTag("files_breadcrumb_this_pc")
                        )
                        if (!showThisPcHome) {
                            val friendlySegments = remember(currentPath, workspaceRootPath, externalRootPath) {
                                buildFriendlyBreadcrumbs(currentPath, workspaceRootPath, externalRootPath)
                            }
                            friendlySegments.forEach { (label, targetPath) ->
                                Text(" > ", style = MaterialTheme.typography.labelSmall, color = pal.textSecondary)
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (targetPath == currentPath) FontWeight.SemiBold else FontWeight.Normal
                                    ),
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
                                .size(13.dp)
                                .clickable {
                                    addressDraft = currentPath
                                    isEditingAddressBar = true
                                }
                                .testTag("files_edit_path_button")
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
                        .width(if (isCompactWindow) 108.dp else 148.dp)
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
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Allow Full Storage to browse Internal Storage (D:)",
                            style = MaterialTheme.typography.labelSmall,
                            color = pal.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Win11FluentButton(
                            text = "Allow",
                            isPrimary = false,
                            onClick = onRequestStoragePermission
                        )
                        IconButton(
                            onClick = { storageBannerDismissed = true },
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Dismiss storage banner", tint = pal.textSecondary, modifier = Modifier.size(14.dp))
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
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = pal.accent,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Win11FluentButton(
                        text = "OK",
                        isPrimary = false,
                        onClick = onClearStatus
                    )
                }
            }

            // 4. Body: Auto-Collapsing Sidebar + File Content Area + Optional Preview Pane
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (!isCompactWindow) {
                        ExplorerNavigationSidebar(
                            items = sidebarItems,
                            showThisPcHome = showThisPcHome,
                            currentPath = currentPath,
                            workspaceRoot = workspaceRootPath,
                            externalRoot = externalRootPath,
                            onSelectNav = ::selectNavLocation,
                            modifier = Modifier.width(154.dp).fillMaxHeight()
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(pal.glassBorder)
                        )
                    }

                    // Main Content Pane + Marquee Overlay Container
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clipToBounds()
                            .onGloballyPositioned { coords ->
                                val bounds = coords.boundsInRoot()
                                contentBounds = bounds
                                mouseController?.explorerContentBounds = if (!showThisPcHome) bounds else Rect.Zero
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
                                                        onSelectedPathsChange(itemBoundsMap.filterValues { it.overlaps(rect) }.keys)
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
                    ) {
                        val contentPaneWidth = maxWidth
                        val isWideTable = contentPaneWidth >= 560.dp

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp)
                        ) {
                            when {
                                showThisPcHome -> ThisPcHomeView(
                                    sidebarItems = sidebarItems,
                                    telemetry = telemetry,
                                    hasAllFilesPermission = hasAllFilesPermission,
                                    onOpenQuickLocation = ::selectNavLocation,
                                    onRequestStoragePermission = onRequestStoragePermission
                                )

                                sortedFiles.isEmpty() -> {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(Icons.Rounded.Folder, contentDescription = null, tint = pal.textSecondary.copy(alpha = 0.45f), modifier = Modifier.size(44.dp))
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = if (searchQuery.isNotBlank()) "No items match '$searchQuery'." else "This folder is empty.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = pal.textSecondary
                                            )
                                        }
                                    }
                                }

                                viewMode == ExplorerViewMode.TILES -> {
                                    LazyVerticalGrid(
                                        state = gridState,
                                        columns = GridCells.Adaptive(minSize = 196.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxSize().testTag("explorer_tiles_grid")
                                    ) {
                                        items(sortedFiles, key = { it.path }) { item ->
                                            ExplorerTileItem(
                                                item = item,
                                                isSelected = item.path in selectedPaths,
                                                isHovered = mouseController?.hoveredFileExplorerPath == item.path,
                                                showCheckbox = showCheckboxesAlways || mouseController?.hoveredFileExplorerPath == item.path,
                                                isSelectionMode = selectionMode,
                                                selectedPaths = selectedPaths,
                                                mouseController = mouseController,
                                                dragPayloadProvider = { dragPayloadForItem(item) },
                                                onToggleSelect = { togglePathSelection(item.path) },
                                                onClick = { handleItemClick(item) },
                                                onBoundsUpdated = { b ->
                                                    itemBoundsMap[item.path] = b
                                                    mouseController?.registerFileExplorerItemRegion(b, item)
                                                },
                                                onBoundsDisposed = {
                                                    mouseController?.unregisterFileExplorerItemRegion(item.path)
                                                    itemBoundsMap.remove(item.path)
                                                },
                                                menuContent = { dismiss ->
                                                    ExplorerItemActionMenuItems(
                                                        item = item,
                                                        selectedPaths = selectedPaths,
                                                        selectedNodes = selectedNodes,
                                                        onOpenItem = onOpenItem,
                                                        onOpenInCodeEditor = onOpenInCodeEditor,
                                                        onOpenFolderInTerminal = onOpenFolderInTerminal,
                                                        onCopyItems = onCopyItems,
                                                        onCutItems = onCutItems,
                                                        onRequestPicker = onRequestPicker,
                                                        onCopyItemsToDesktop = onCopyItemsToDesktop,
                                                        onMoveItemsToDesktop = onMoveItemsToDesktop,
                                                        onCreateDesktopShortcuts = onCreateDesktopShortcuts,
                                                        onCompressItemsZip = onCompressItemsZip,
                                                        onExtractZip = onExtractZip,
                                                        onRename = { renameTarget = it },
                                                        onDeleteItems = { targets, clearSel ->
                                                            onDeleteItems(targets)
                                                            if (clearSel) onSelectedPathsChange(emptySet())
                                                        },
                                                        onDismissMenu = dismiss
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }

                                viewMode == ExplorerViewMode.LARGE_ICONS -> {
                                    LazyVerticalGrid(
                                        state = gridState,
                                        columns = GridCells.Adaptive(minSize = 104.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxSize().testTag("explorer_large_icons_grid")
                                    ) {
                                        items(sortedFiles, key = { it.path }) { item ->
                                            ExplorerLargeIconItem(
                                                item = item,
                                                isSelected = item.path in selectedPaths,
                                                isHovered = mouseController?.hoveredFileExplorerPath == item.path,
                                                showCheckbox = showCheckboxesAlways || mouseController?.hoveredFileExplorerPath == item.path,
                                                isSelectionMode = selectionMode,
                                                selectedPaths = selectedPaths,
                                                mouseController = mouseController,
                                                dragPayloadProvider = { dragPayloadForItem(item) },
                                                onToggleSelect = { togglePathSelection(item.path) },
                                                onClick = { handleItemClick(item) },
                                                onBoundsUpdated = { b ->
                                                    itemBoundsMap[item.path] = b
                                                    mouseController?.registerFileExplorerItemRegion(b, item)
                                                },
                                                onBoundsDisposed = {
                                                    mouseController?.unregisterFileExplorerItemRegion(item.path)
                                                    itemBoundsMap.remove(item.path)
                                                },
                                                menuContent = { dismiss ->
                                                    ExplorerItemActionMenuItems(
                                                        item = item,
                                                        selectedPaths = selectedPaths,
                                                        selectedNodes = selectedNodes,
                                                        onOpenItem = onOpenItem,
                                                        onOpenInCodeEditor = onOpenInCodeEditor,
                                                        onOpenFolderInTerminal = onOpenFolderInTerminal,
                                                        onCopyItems = onCopyItems,
                                                        onCutItems = onCutItems,
                                                        onRequestPicker = onRequestPicker,
                                                        onCopyItemsToDesktop = onCopyItemsToDesktop,
                                                        onMoveItemsToDesktop = onMoveItemsToDesktop,
                                                        onCreateDesktopShortcuts = onCreateDesktopShortcuts,
                                                        onCompressItemsZip = onCompressItemsZip,
                                                        onExtractZip = onExtractZip,
                                                        onRename = { renameTarget = it },
                                                        onDeleteItems = { targets, clearSel ->
                                                            onDeleteItems(targets)
                                                            if (clearSel) onSelectedPathsChange(emptySet())
                                                        },
                                                        onDismissMenu = dismiss
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }

                                else -> {
                                    // DETAILS VIEW (Adaptive: Wide 4-column Win11 Table OR Compact PC 2-line Full-Name List)
                                    Column(modifier = Modifier.fillMaxSize().testTag("explorer_details_list")) {
                                        if (isWideTable) {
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
                                                    modifier = Modifier.width(106.dp)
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
                                                    modifier = Modifier.width(62.dp)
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
                                                    modifier = Modifier.width(68.dp)
                                                )
                                                Spacer(modifier = Modifier.width(34.dp))
                                            }
                                        } else {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState())
                                                    .padding(horizontal = 4.dp, vertical = 3.dp)
                                            ) {
                                                listOf(
                                                    ExplorerSortField.NAME to "Name",
                                                    ExplorerSortField.DATE_MODIFIED to "Date",
                                                    ExplorerSortField.TYPE to "Type",
                                                    ExplorerSortField.SIZE to "Size"
                                                ).forEach { (field, label) ->
                                                    SortableHeaderCell(
                                                        label = label,
                                                        field = field,
                                                        activeField = sortField,
                                                        ascending = sortAscending,
                                                        onClick = {
                                                            if (sortField == field) sortAscending = !sortAscending
                                                            else {
                                                                sortField = field
                                                                sortAscending = field == ExplorerSortField.NAME || field == ExplorerSortField.TYPE
                                                            }
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                        HorizontalDivider(color = pal.glassBorder)

                                        LazyColumn(
                                            state = listState,
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                            contentPadding = PaddingValues(top = 4.dp),
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            items(sortedFiles, key = { it.path }) { item ->
                                                ExplorerDetailsRowItem(
                                                    item = item,
                                                    isWideTable = isWideTable,
                                                    dateFormatter = dateFormatter,
                                                    isSelected = item.path in selectedPaths,
                                                    isHovered = mouseController?.hoveredFileExplorerPath == item.path,
                                                    showCheckbox = showCheckboxesAlways || mouseController?.hoveredFileExplorerPath == item.path,
                                                    isSelectionMode = selectionMode,
                                                    selectedPaths = selectedPaths,
                                                    mouseController = mouseController,
                                                    dragPayloadProvider = { dragPayloadForItem(item) },
                                                    onToggleSelect = { togglePathSelection(item.path) },
                                                    onClick = { handleItemClick(item) },
                                                    onBoundsUpdated = { b ->
                                                        itemBoundsMap[item.path] = b
                                                        mouseController?.registerFileExplorerItemRegion(b, item)
                                                    },
                                                    onBoundsDisposed = {
                                                        mouseController?.unregisterFileExplorerItemRegion(item.path)
                                                        itemBoundsMap.remove(item.path)
                                                    },
                                                    menuContent = { dismiss ->
                                                        ExplorerItemActionMenuItems(
                                                            item = item,
                                                            selectedPaths = selectedPaths,
                                                            selectedNodes = selectedNodes,
                                                            onOpenItem = onOpenItem,
                                                            onOpenInCodeEditor = onOpenInCodeEditor,
                                                            onOpenFolderInTerminal = onOpenFolderInTerminal,
                                                            onCopyItems = onCopyItems,
                                                            onCutItems = onCutItems,
                                                            onRequestPicker = onRequestPicker,
                                                            onCopyItemsToDesktop = onCopyItemsToDesktop,
                                                            onMoveItemsToDesktop = onMoveItemsToDesktop,
                                                            onCreateDesktopShortcuts = onCreateDesktopShortcuts,
                                                            onCompressItemsZip = onCompressItemsZip,
                                                            onExtractZip = onExtractZip,
                                                            onRename = { renameTarget = it },
                                                            onDeleteItems = { targets, clearSel ->
                                                                onDeleteItems(targets)
                                                                if (clearSel) onSelectedPathsChange(emptySet())
                                                            },
                                                            onDismissMenu = dismiss
                                                        )
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Exact Marquee Selection Box Overlay aligned to contentBounds
                        if (marqueeRect != null && contentBounds != Rect.Zero) {
                            val leftPx = (marqueeRect.left - contentBounds.left).coerceAtLeast(0f)
                            val topPx = (marqueeRect.top - contentBounds.top).coerceAtLeast(0f)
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

                    // Docked Preview Pane on wide windows
                    if (showPreviewPane && !showThisPcHome && !isCompactPreviewOverlay) {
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
                            modifier = Modifier.width(196.dp).fillMaxHeight()
                        )
                    }
                }

                // Compact Window Navigation Drawer Overlay
                if (isCompactWindow && showCompactSidebarDrawer) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.35f))
                            .clickable { showCompactSidebarDrawer = false }
                    ) {
                        Row(modifier = Modifier.fillMaxHeight()) {
                            ExplorerNavigationSidebar(
                                items = sidebarItems,
                                showThisPcHome = showThisPcHome,
                                currentPath = currentPath,
                                workspaceRoot = workspaceRootPath,
                                externalRoot = externalRootPath,
                                onSelectNav = ::selectNavLocation,
                                modifier = Modifier
                                    .width(184.dp)
                                    .fillMaxHeight()
                                    .clickable(enabled = false) {}
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .fillMaxHeight()
                                    .background(pal.glassBorder)
                            )
                        }
                    }
                }

                // Compact Window Preview Pane Overlay
                if (showPreviewPane && !showThisPcHome && isCompactPreviewOverlay) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.32f))
                            .clickable { showPreviewPane = false }
                    ) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .fillMaxHeight()
                        ) {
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
                                    .clickable(enabled = false) {}
                            )
                        }
                    }
                }
            }

            // 5. Windows 11 Details Status Bar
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
                    showThisPcHome -> "Folders (6) • 2 drives • This PC"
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
                    color = pal.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = buildString {
                        append(viewMode.label)
                        if (showHiddenFiles) append(" • Hidden")
                        if (showPreviewPane && !showThisPcHome) append(" • Preview")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = pal.textSecondary
                )
            }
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
        var newName by remember(target.path) { mutableStateOf(target.name) }
        OsInWindowDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename '${target.name}'") },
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
                    text = "Rename",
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

    pickerRequest?.let { (isMove, sourcePaths) ->
        ExplorerDestinationPickerDialog(
            isMove = isMove,
            sourcePaths = sourcePaths,
            initialPath = currentPath,
            workspaceRoot = workspaceRootPath,
            externalRoot = externalRootPath,
            desktopRoot = desktopRootPath,
            hasAllFilesPermission = hasAllFilesPermission,
            onListDirs = onListPickerDirs,
            onCreateFolder = onCreateFolderInPicker,
            onConfirm = { dest ->
                onDismissPicker()
                if (isMove) onMoveItemsToFolder(sourcePaths, dest)
                else onCopyItemsToFolder(sourcePaths, dest)
            },
            onDismiss = onDismissPicker
        )
    }
}

@Composable
private fun ExplorerDetailsRowItem(
    item: FileItemNode,
    isWideTable: Boolean,
    dateFormatter: SimpleDateFormat,
    isSelected: Boolean,
    isHovered: Boolean,
    showCheckbox: Boolean,
    isSelectionMode: Boolean,
    selectedPaths: Set<String>,
    mouseController: VirtualMouseController?,
    dragPayloadProvider: () -> DragPayload,
    onToggleSelect: () -> Unit,
    onClick: () -> Unit,
    onBoundsUpdated: (Rect) -> Unit,
    onBoundsDisposed: () -> Unit,
    menuContent: @Composable (dismiss: () -> Unit) -> Unit
) {
    val pal = LocalWin11Palette.current
    val (icon, tint) = iconAndColorForFile(item, pal.textSecondary)
    var menuExpanded by remember { mutableStateOf(false) }
    var moreBtnBounds by remember { mutableStateOf(Rect.Zero) }
    var itemCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    DisposableEffect(item.path) {
        onDispose { onBoundsDisposed() }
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
                onBoundsUpdated(coords.boundsInRoot())
            }
            .pointerInput(item.path, selectedPaths, mouseController, isSelectionMode) {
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
                                    mouseController.startPayloadDrag(dragPayloadProvider())
                                    change.consume()
                                } else if (!isMouseDragMode && !isSelectionMode && dist > 20f && abs(totalDx) > abs(totalDy) * 1.25f) {
                                    startedAnyDrag = true
                                    startedFingerDrag = true
                                    mouseController.startPayloadDrag(dragPayloadProvider())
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
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = if (isWideTable) 6.dp else 8.dp)
            .testTag("explorer_item_${item.name}")
    ) {
        if (showCheckbox) {
            Icon(
                imageVector = if (isSelected) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                contentDescription = if (isSelected) "Selected" else "Select ${item.name}",
                tint = if (isSelected) pal.accent else pal.textSecondary,
                modifier = Modifier
                    .size(20.dp)
                    .clickable(onClick = onToggleSelect)
                    .padding(2.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }

        if (item.category == FileMimeCategory.IMAGE && !item.isDirectory) {
            AsyncImage(
                model = File(item.path),
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(if (isWideTable) 22.dp else 28.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(pal.subtleFill)
            )
        } else {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(if (isWideTable) 20.dp else 26.dp))
        }
        Spacer(modifier = Modifier.width(8.dp))

        if (isWideTable) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodySmall,
                color = pal.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (item.lastModified > 0L) dateFormatter.format(Date(item.lastModified)) else "-",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = pal.textSecondary,
                maxLines = 1,
                modifier = Modifier.width(106.dp)
            )
            Text(
                text = if (item.isDirectory) "Folder" else item.extension.uppercase().ifBlank { "File" },
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = pal.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.width(62.dp)
            )
            Text(
                text = if (item.isDirectory) "${item.childCount} items" else DeskDroidViewModel.formatBytes(item.sizeBytes),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = pal.textSecondary,
                textAlign = TextAlign.End,
                maxLines = 1,
                modifier = Modifier.width(68.dp)
            )
        } else {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
                    color = pal.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val metaLine = buildString {
                    if (item.isDirectory) {
                        append("Folder • ${item.childCount} items")
                    } else {
                        append(item.extension.uppercase().ifBlank { "File" })
                        append(" • ")
                        append(DeskDroidViewModel.formatBytes(item.sizeBytes))
                    }
                    if (item.lastModified > 0L) {
                        append(" • ")
                        append(dateFormatter.format(Date(item.lastModified)))
                    }
                }
                Text(
                    text = metaLine,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = pal.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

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
                menuContent { menuExpanded = false }
            }
        }
    }
}

@Composable
private fun ExplorerTileItem(
    item: FileItemNode,
    isSelected: Boolean,
    isHovered: Boolean,
    showCheckbox: Boolean,
    isSelectionMode: Boolean,
    selectedPaths: Set<String>,
    mouseController: VirtualMouseController?,
    dragPayloadProvider: () -> DragPayload,
    onToggleSelect: () -> Unit,
    onClick: () -> Unit,
    onBoundsUpdated: (Rect) -> Unit,
    onBoundsDisposed: () -> Unit,
    menuContent: @Composable (dismiss: () -> Unit) -> Unit
) {
    val pal = LocalWin11Palette.current
    val (icon, tint) = iconAndColorForFile(item, pal.textSecondary)
    var menuExpanded by remember { mutableStateOf(false) }
    var moreBtnBounds by remember { mutableStateOf(Rect.Zero) }
    var itemCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    DisposableEffect(item.path) {
        onDispose { onBoundsDisposed() }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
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
                    else -> pal.glassBorder
                },
                shape = RoundedCornerShape(8.dp)
            )
            .onGloballyPositioned { coords ->
                itemCoords = coords
                onBoundsUpdated(coords.boundsInRoot())
            }
            .pointerInput(item.path, selectedPaths, mouseController, isSelectionMode) {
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
                                    mouseController.startPayloadDrag(dragPayloadProvider())
                                    change.consume()
                                } else if (!isMouseDragMode && !isSelectionMode && dist > 20f && abs(totalDx) > abs(totalDy) * 1.25f) {
                                    startedAnyDrag = true
                                    startedFingerDrag = true
                                    mouseController.startPayloadDrag(dragPayloadProvider())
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
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        if (showCheckbox) {
            Icon(
                imageVector = if (isSelected) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                contentDescription = if (isSelected) "Selected" else "Select ${item.name}",
                tint = if (isSelected) pal.accent else pal.textSecondary,
                modifier = Modifier
                    .size(18.dp)
                    .clickable(onClick = onToggleSelect)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        if (item.category == FileMimeCategory.IMAGE && !item.isDirectory) {
            AsyncImage(
                model = File(item.path),
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(pal.subtleFill)
            )
        } else {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(34.dp))
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = pal.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (item.isDirectory) "Folder • ${item.childCount} items" else "${item.extension.uppercase().ifBlank { "File" }} • ${DeskDroidViewModel.formatBytes(item.sizeBytes)}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = pal.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box {
            IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier
                    .size(28.dp)
                    .onGloballyPositioned { moreBtnBounds = it.boundsInRoot() }
            ) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "File options", tint = pal.textSecondary, modifier = Modifier.size(15.dp))
            }
            OsInWindowDropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                anchorBoundsInRoot = moreBtnBounds
            ) {
                menuContent { menuExpanded = false }
            }
        }
    }
}

@Composable
private fun ExplorerLargeIconItem(
    item: FileItemNode,
    isSelected: Boolean,
    isHovered: Boolean,
    showCheckbox: Boolean,
    isSelectionMode: Boolean,
    selectedPaths: Set<String>,
    mouseController: VirtualMouseController?,
    dragPayloadProvider: () -> DragPayload,
    onToggleSelect: () -> Unit,
    onClick: () -> Unit,
    onBoundsUpdated: (Rect) -> Unit,
    onBoundsDisposed: () -> Unit,
    menuContent: @Composable (dismiss: () -> Unit) -> Unit
) {
    val pal = LocalWin11Palette.current
    val (icon, tint) = iconAndColorForFile(item, pal.textSecondary)
    var menuExpanded by remember { mutableStateOf(false) }
    var moreBtnBounds by remember { mutableStateOf(Rect.Zero) }
    var itemCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    DisposableEffect(item.path) {
        onDispose { onBoundsDisposed() }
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
                    else -> pal.glassBorder
                },
                shape = RoundedCornerShape(8.dp)
            )
            .onGloballyPositioned { coords ->
                itemCoords = coords
                onBoundsUpdated(coords.boundsInRoot())
            }
            .pointerInput(item.path, selectedPaths, mouseController, isSelectionMode) {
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
                                    mouseController.startPayloadDrag(dragPayloadProvider())
                                    change.consume()
                                } else if (!isMouseDragMode && !isSelectionMode && dist > 20f && abs(totalDx) > abs(totalDy) * 1.25f) {
                                    startedAnyDrag = true
                                    startedFingerDrag = true
                                    mouseController.startPayloadDrag(dragPayloadProvider())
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
            .clickable(onClick = onClick)
            .padding(10.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
        ) {
            if (item.category == FileMimeCategory.IMAGE && !item.isDirectory) {
                AsyncImage(
                    model = File(item.path),
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(pal.subtleFill)
                )
            } else {
                Icon(icon, contentDescription = item.name, tint = tint, modifier = Modifier.size(44.dp))
            }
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

        if (showCheckbox) {
            Icon(
                imageVector = if (isSelected) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                contentDescription = if (isSelected) "Selected" else "Select ${item.name}",
                tint = if (isSelected) pal.accent else pal.textSecondary.copy(alpha = 0.75f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .size(18.dp)
                    .clickable(onClick = onToggleSelect)
            )
        }

        Box(modifier = Modifier.align(Alignment.TopEnd)) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "File options",
                tint = pal.textSecondary,
                modifier = Modifier
                    .size(18.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .onGloballyPositioned { moreBtnBounds = it.boundsInRoot() }
                    .clickable { menuExpanded = true }
            )
            OsInWindowDropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                anchorBoundsInRoot = moreBtnBounds
            ) {
                menuContent { menuExpanded = false }
            }
        }
    }
}

@Composable
private fun ExplorerItemActionMenuItems(
    item: FileItemNode,
    selectedPaths: Set<String>,
    selectedNodes: List<FileItemNode>,
    onOpenItem: (FileItemNode) -> Unit,
    onOpenInCodeEditor: (FileItemNode) -> Unit,
    onOpenFolderInTerminal: (String) -> Unit,
    onCopyItems: (List<FileItemNode>) -> Unit,
    onCutItems: (List<FileItemNode>) -> Unit,
    onRequestPicker: (Boolean, List<String>) -> Unit,
    onCopyItemsToDesktop: (List<FileItemNode>) -> Unit,
    onMoveItemsToDesktop: (List<FileItemNode>) -> Unit,
    onCreateDesktopShortcuts: (List<FileItemNode>) -> Unit,
    onCompressItemsZip: (List<FileItemNode>) -> Unit,
    onExtractZip: (FileItemNode) -> Unit,
    onRename: (FileItemNode) -> Unit,
    onDeleteItems: (List<FileItemNode>, clearSelection: Boolean) -> Unit,
    onDismissMenu: () -> Unit
) {
    val pal = LocalWin11Palette.current
    val batchMode = item.path in selectedPaths && selectedNodes.size > 1
    val actionTargets = if (batchMode) selectedNodes else listOf(item)
    val batchSuffix = if (batchMode) " (${actionTargets.size})" else ""

    OsMenuItem(
        text = { Text("Open") },
        onClick = {
            onDismissMenu()
            onOpenItem(item)
        }
    )
    if (!item.isDirectory) {
        OsMenuItem(
            text = { Text("Open in DeskCode") },
            leadingIcon = { Icon(Icons.Rounded.Code, contentDescription = null, tint = pal.accent) },
            onClick = {
                onDismissMenu()
                onOpenInCodeEditor(item)
            }
        )
    } else {
        OsMenuItem(
            text = { Text("Open in Terminal") },
            leadingIcon = { Icon(Icons.Rounded.Terminal, contentDescription = null, tint = pal.accent) },
            onClick = {
                onDismissMenu()
                onOpenFolderInTerminal(item.path)
            }
        )
    }
    HorizontalDivider(color = pal.glassBorder)
    OsMenuItem(
        text = { Text("Cut$batchSuffix") },
        leadingIcon = { Icon(Icons.Rounded.ContentCut, contentDescription = null) },
        onClick = {
            onDismissMenu()
            onCutItems(actionTargets)
        }
    )
    OsMenuItem(
        text = { Text("Copy$batchSuffix") },
        leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
        onClick = {
            onDismissMenu()
            onCopyItems(actionTargets)
        }
    )
    OsMenuItem(
        text = { Text("Move to folder...$batchSuffix") },
        leadingIcon = { Icon(Icons.Rounded.DriveFileMove, contentDescription = null, tint = AmberWarning) },
        onClick = {
            onDismissMenu()
            onRequestPicker(true, actionTargets.map { it.path })
        }
    )
    OsMenuItem(
        text = { Text("Copy to folder...$batchSuffix") },
        leadingIcon = { Icon(Icons.Rounded.FileCopy, contentDescription = null, tint = CyanAccent) },
        onClick = {
            onDismissMenu()
            onRequestPicker(false, actionTargets.map { it.path })
        }
    )
    HorizontalDivider(color = pal.glassBorder)
    OsMenuItem(
        text = { Text("Copy to Desktop$batchSuffix") },
        leadingIcon = { Icon(Icons.Rounded.DesktopWindows, contentDescription = null, tint = pal.accent) },
        onClick = {
            onDismissMenu()
            onCopyItemsToDesktop(actionTargets)
        }
    )
    OsMenuItem(
        text = { Text("Move to Desktop$batchSuffix") },
        leadingIcon = { Icon(Icons.Rounded.DesktopWindows, contentDescription = null, tint = AmberWarning) },
        onClick = {
            onDismissMenu()
            onMoveItemsToDesktop(actionTargets)
        }
    )
    OsMenuItem(
        text = { Text("Create Desktop Shortcut$batchSuffix") },
        leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null, tint = EmeraldSuccess) },
        onClick = {
            onDismissMenu()
            onCreateDesktopShortcuts(actionTargets)
        }
    )
    HorizontalDivider(color = pal.glassBorder)
    OsMenuItem(
        text = { Text("Compress to .zip$batchSuffix") },
        leadingIcon = { Icon(Icons.Rounded.FolderZip, contentDescription = null, tint = IndigoAccent) },
        onClick = {
            onDismissMenu()
            onCompressItemsZip(actionTargets)
        }
    )
    if (!item.isDirectory && item.extension == "zip") {
        OsMenuItem(
            text = { Text("Extract Here") },
            leadingIcon = { Icon(Icons.Rounded.Unarchive, contentDescription = null, tint = EmeraldSuccess) },
            onClick = {
                onDismissMenu()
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
                onDismissMenu()
                onRename(item)
            }
        )
    }
    OsMenuItem(
        text = { Text("Move to Recycle Bin$batchSuffix", color = ShutdownRed) },
        leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = ShutdownRed) },
        onClick = {
            onDismissMenu()
            onDeleteItems(actionTargets, batchMode)
        }
    )
}

@Composable
private fun RibbonActionChip(
    icon: ImageVector,
    label: String,
    tint: Color,
    isActive: Boolean = false,
    trailingIcon: ImageVector? = null,
    testTag: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalWin11Palette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (isActive) pal.accent.copy(alpha = 0.22f) else pal.controlFill)
            .border(1.dp, if (isActive) pal.accent else pal.glassBorder, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp)
            .let { if (testTag != null) it.testTag(testTag) else it }
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = pal.textPrimary, maxLines = 1)
        if (trailingIcon != null) {
            Spacer(modifier = Modifier.width(2.dp))
            Icon(trailingIcon, contentDescription = null, tint = pal.textSecondary, modifier = Modifier.size(13.dp))
        }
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
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isActive) pal.accent else pal.textSecondary,
            maxLines = 1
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

private fun buildFriendlyBreadcrumbs(
    currentPath: String,
    workspaceRoot: String,
    externalRoot: String
): List<Pair<String, String>> {
    val cleanCurrent = currentPath.trimEnd('/')
    val cleanWs = workspaceRoot.trimEnd('/')
    val cleanExt = externalRoot.trimEnd('/')

    if (cleanWs.isNotBlank() && (cleanCurrent == cleanWs || cleanCurrent.startsWith("$cleanWs/"))) {
        val tail = cleanCurrent.removePrefix(cleanWs).trimStart('/')
        val segments = mutableListOf("Local Disk (C:)" to cleanWs)
        if (tail.isNotEmpty()) {
            val acc = StringBuilder(cleanWs)
            tail.split('/').filter { it.isNotEmpty() }.forEach { part ->
                acc.append('/').append(part)
                segments.add(part to acc.toString())
            }
        }
        return segments.takeLast(4)
    }

    if (cleanExt.isNotBlank() && (cleanCurrent == cleanExt || cleanCurrent.startsWith("$cleanExt/"))) {
        val tail = cleanCurrent.removePrefix(cleanExt).trimStart('/')
        val segments = mutableListOf("Internal Storage (D:)" to cleanExt)
        if (tail.isNotEmpty()) {
            val acc = StringBuilder(cleanExt)
            tail.split('/').filter { it.isNotEmpty() }.forEach { part ->
                acc.append('/').append(part)
                segments.add(part to acc.toString())
            }
        }
        return segments.takeLast(4)
    }

    return buildPathBreadcrumbs(currentPath)
}
