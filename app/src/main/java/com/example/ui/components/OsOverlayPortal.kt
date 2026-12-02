package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.system.VirtualMouseController
import com.example.ui.theme.LocalWin11Palette
import kotlin.math.roundToInt

@Stable
class OsOverlayHostState {
    internal val dialogs = mutableStateMapOf<String, @Composable () -> Unit>()
    internal val menus = mutableStateMapOf<String, OsMenuPayload>()

    fun showDialog(key: String, content: @Composable () -> Unit) {
        dialogs[key] = content
    }

    fun dismissDialog(key: String) {
        dialogs.remove(key)
    }

    fun showMenu(key: String, payload: OsMenuPayload) {
        menus[key] = payload
    }

    fun dismissMenu(key: String) {
        menus.remove(key)
    }

    fun dismissAll() {
        menus.clear()
        dialogs.clear()
    }
}

data class OsMenuPayload(
    val anchorBoundsInRoot: Rect,
    val onDismiss: () -> Unit,
    val content: @Composable ColumnScope.() -> Unit
)

val LocalOsOverlayHost = compositionLocalOf<OsOverlayHostState?> { null }
val LocalOsMouseController = compositionLocalOf<VirtualMouseController?> { null }
val LocalSnapToDefaultButton = compositionLocalOf { true }

@Composable
fun OsOverlayPortalHost(
    state: OsOverlayHostState,
    modifier: Modifier = Modifier
) {
    if (state.menus.isEmpty() && state.dialogs.isEmpty()) return

    val pal = LocalWin11Palette.current
    val density = LocalDensity.current
    var hostBoundsInRoot by remember { mutableStateOf(Rect.Zero) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                hostBoundsInRoot = coords.boundsInRoot()
            }
    ) {
        val hostWpx = with(density) { maxWidth.toPx() }
        val hostHpx = with(density) { maxHeight.toPx() }
        val portalMaxHeight = maxHeight

        // Render active In-Window Menus
        state.menus.entries.forEach { (key, menu) ->
            var menuSize by remember(key) { mutableStateOf(IntSize.Zero) }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = menu.onDismiss
                    )
            ) {
                val anchorLocalX = (menu.anchorBoundsInRoot.left - hostBoundsInRoot.left)
                    .coerceAtLeast(8f)
                val anchorLocalBottom = (menu.anchorBoundsInRoot.bottom - hostBoundsInRoot.top)
                    .coerceAtLeast(8f)
                val anchorLocalTop = (menu.anchorBoundsInRoot.top - hostBoundsInRoot.top)
                    .coerceAtLeast(8f)

                val menuW = if (menuSize.width > 0) menuSize.width.toFloat() else with(density) { 210.dp.toPx() }
                val menuH = if (menuSize.height > 0) menuSize.height.toFloat() else with(density) { 180.dp.toPx() }

                val finalX = anchorLocalX.coerceIn(8f, (hostWpx - menuW - 8f).coerceAtLeast(8f))
                val fitsBelow = anchorLocalBottom + menuH + 8f <= hostHpx
                val finalY = if (fitsBelow) {
                    anchorLocalBottom.coerceIn(8f, (hostHpx - menuH - 8f).coerceAtLeast(8f))
                } else {
                    (anchorLocalTop - menuH).coerceIn(8f, (hostHpx - menuH - 8f).coerceAtLeast(8f))
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = pal.glassElevated,
                    modifier = Modifier
                        .offset { IntOffset(finalX.roundToInt(), finalY.roundToInt()) }
                        .widthIn(min = 180.dp, max = 260.dp)
                        .heightIn(max = (portalMaxHeight * 0.72f))
                        .shadow(16.dp, RoundedCornerShape(8.dp))
                        .border(1.dp, pal.glassBorder, RoundedCornerShape(8.dp))
                        .onSizeChanged { menuSize = it }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 4.dp),
                        content = menu.content
                    )
                }
            }
        }

        // Render active In-Window Modal Dialogs
        state.dialogs.entries.forEach { (_, dialogContent) ->
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x9E06080C))
            ) {
                dialogContent()
            }
        }
    }
}

/**
 * In-window dialog replacement for Material AlertDialog so the Floating PC Mouse
 * and Virtual Cursor always stay rendered ON TOP of every modal dialog.
 */
@Composable
fun OsInWindowDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: (@Composable () -> Unit)? = null,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null
) {
    val host = LocalOsOverlayHost.current
    val mouseController = LocalOsMouseController.current
    val snapToDefault = LocalSnapToDefaultButton.current
    val key = remember { "dlg_${System.nanoTime()}" }
    val latestDismiss by rememberUpdatedState(onDismissRequest)
    val latestTitle by rememberUpdatedState(title)
    val latestText by rememberUpdatedState(text)
    val latestConfirm by rememberUpdatedState(confirmButton)
    val latestDismissBtn by rememberUpdatedState(dismissButton)
    var version by remember { mutableIntStateOf(0) }

    LaunchedEffect(snapToDefault) {
        // Trigger initial composition registration
        version++
    }

    val dialogBody: @Composable () -> Unit = {
        val dlgPal = LocalWin11Palette.current
        var snappedOnce by remember(key) { mutableStateOf(false) }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { latestDismiss() }
                )
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = dlgPal.glassElevated,
                modifier = Modifier
                    .padding(24.dp)
                    .widthIn(min = 280.dp, max = 420.dp)
                    .fillMaxWidth()
                    .shadow(24.dp, RoundedCornerShape(12.dp))
                    .border(1.dp, dlgPal.glassBorder, RoundedCornerShape(12.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(20.dp)
                ) {
                    ProvideTextStyle(
                        MaterialTheme.typography.titleMedium.copy(color = dlgPal.textPrimary)
                    ) {
                        CompositionLocalProvider(LocalContentColor provides dlgPal.textPrimary) {
                            latestTitle()
                        }
                    }

                    latestText?.let { body ->
                        Box(modifier = Modifier.fillMaxWidth()) {
                            CompositionLocalProvider(LocalContentColor provides dlgPal.textPrimary) {
                                body()
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        latestDismissBtn?.let { dismiss ->
                            dismiss()
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Box(
                            modifier = Modifier.onGloballyPositioned { coords ->
                                if (snapToDefault && !snappedOnce && mouseController != null) {
                                    val r = coords.boundsInRoot()
                                    if (r.width > 4f && r.height > 4f) {
                                        snappedOnce = true
                                        mouseController.snapCursorTo(
                                            Offset((r.left + r.right) / 2f, (r.top + r.bottom) / 2f)
                                        )
                                    }
                                }
                            }
                        ) {
                            latestConfirm()
                        }
                    }
                }
            }
        }
    }

    if (host != null) {
        LaunchedEffect(version, title, text, confirmButton, dismissButton) {
            host.showDialog(key, dialogBody)
        }
        DisposableEffect(key) {
            host.showDialog(key, dialogBody)
            onDispose { host.dismissDialog(key) }
        }
    } else {
        dialogBody()
    }
}

/**
 * In-window menu replacement for Material DropdownMenu so the Floating PC Mouse
 * and Virtual Cursor always stay ON TOP of every menu.
 */
@Composable
fun OsInWindowDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    anchorBoundsInRoot: Rect,
    content: @Composable ColumnScope.() -> Unit
) {
    val host = LocalOsOverlayHost.current ?: return
    val key = remember { "menu_${System.nanoTime()}" }
    val latestDismiss by rememberUpdatedState(onDismissRequest)

    LaunchedEffect(expanded, anchorBoundsInRoot, content) {
        if (expanded) {
            host.showMenu(
                key = key,
                payload = OsMenuPayload(
                    anchorBoundsInRoot = anchorBoundsInRoot,
                    onDismiss = { latestDismiss() },
                    content = content
                )
            )
        } else {
            host.dismissMenu(key)
        }
    }

    DisposableEffect(key) {
        onDispose { host.dismissMenu(key) }
    }
}

@Composable
fun OsMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val pal = LocalWin11Palette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        if (leadingIcon != null) {
            Box(modifier = Modifier.size(18.dp), contentAlignment = Alignment.Center) {
                CompositionLocalProvider(LocalContentColor provides pal.textPrimary) {
                    leadingIcon()
                }
            }
        }
        Box(modifier = Modifier.weight(1f)) {
            ProvideTextStyle(MaterialTheme.typography.bodySmall.copy(color = pal.textPrimary)) {
                text()
            }
        }
        if (trailingContent != null) {
            trailingContent()
        }
    }
}
