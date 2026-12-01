package com.example.ui.apps

import android.media.MediaPlayer
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.model.DragPayload
import com.example.model.InstalledAppInfo
import com.example.system.VirtualMouseController
import com.example.ui.components.DrawableAppIcon
import com.example.ui.components.Win11FluentButton
import com.example.ui.components.Win11PivotTab
import com.example.ui.components.Win11TextBox
import com.example.ui.theme.CoolGray
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.WinControlFill
import java.io.File
import kotlin.math.abs
import kotlin.math.hypot

@Composable
fun AppDrawerWindow(
    apps: List<InstalledAppInfo>,
    isLoading: Boolean,
    insideOnlyMode: Boolean,
    pinnedPackages: Set<String>,
    mouseController: VirtualMouseController? = null,
    onRefresh: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onOpenAppInfo: (String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var filterMode by remember { mutableIntStateOf(0) } // 0=All, 1=User, 2=System

    val filtered = remember(apps, search, filterMode) {
        apps.filter { app ->
            val matchesFilter = when (filterMode) {
                1 -> !app.isSystemApp
                2 -> app.isSystemApp
                else -> true
            }
            val matchesQuery = search.isBlank() ||
                app.label.contains(search, ignoreCase = true) ||
                app.packageName.contains(search, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianSurface)
            .padding(10.dp)
    ) {
        if (insideOnlyMode) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(WinControlFill)
                    .border(1.dp, EmeraldSuccess.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Inside-Only Mode: Supported apps open inside DeskDroid windows. Leaving DeskDroid OS is blocked until Shut Down.",
                    style = MaterialTheme.typography.bodySmall,
                    color = IceWhite
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Win11TextBox(
                value = search,
                onValueChange = { search = it },
                singleLine = true,
                placeholder = "Search ${apps.size} programs...",
                leadingIcon = Icons.Rounded.Search,
                modifier = Modifier.weight(1f),
                testTag = "app_drawer_search"
            )
            IconButton(onClick = onRefresh) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh Apps", tint = CyanAccent)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("All (${apps.size})", "Downloaded", "System").forEachIndexed { idx, label ->
                Win11PivotTab(
                    selected = filterMode == idx,
                    label = label,
                    onClick = { filterMode = idx }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (isLoading) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                CircularProgressIndicator(color = CyanAccent)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 98.dp),
                contentPadding = PaddingValues(4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.packageName }) { app ->
                    val isPinned = app.packageName in pinnedPackages
                    var cardCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(WinControlFill)
                            .border(1.dp, GlassBorder, RoundedCornerShape(4.dp))
                            .onGloballyPositioned { cardCoords = it }
                            .pointerInput(app.packageName, mouseController) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val isMouseDrag = mouseController?.isLeftButtonHeld == true || mouseController?.isDragActive == true
                                    var dx = 0f
                                    var dy = 0f
                                    var startedFinger = false
                                    var startedAny = false
                                    try {
                                        while (true) {
                                            val ev = awaitPointerEvent()
                                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: ev.changes.firstOrNull()
                                            if (ch == null || !ch.pressed) break
                                            val d = ch.positionChange()
                                            dx += d.x
                                            dy += d.y
                                            val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
                                            if (!startedAny && mouseController != null && mouseController.activeDragPayload == null) {
                                                if ((isMouseDrag && dist > 8f) || (!isMouseDrag && dist > 20f && abs(dx) > abs(dy) * 1.25f)) {
                                                    startedAny = true
                                                    if (!isMouseDrag) startedFinger = true
                                                    mouseController.startPayloadDrag(DragPayload.InstalledApp(app.packageName, app.label))
                                                    if (startedFinger) {
                                                        cardCoords?.let { c -> mouseController.updateFingerDragPosition(c.localToRoot(ch.position)) }
                                                    }
                                                    ch.consume()
                                                }
                                            } else if (startedFinger && d != Offset.Zero) {
                                                cardCoords?.let { c -> mouseController?.updateFingerDragPosition(c.localToRoot(ch.position)) }
                                                ch.consume()
                                            }
                                        }
                                    } finally {
                                        if (startedFinger) mouseController?.endFingerDragHold()
                                    }
                                }
                            }
                            .clickable { onLaunchApp(app.packageName) }
                            .padding(8.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = "Pin",
                                tint = if (isPinned) CyanAccent else CoolGray.copy(alpha = 0.35f),
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable { onTogglePin(app.packageName) }
                            )
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = "App Info",
                                tint = CoolGray.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable { onOpenAppInfo(app.packageName) }
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        DrawableAppIcon(
                            drawable = app.icon,
                            contentDescription = app.label,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = IceWhite,
                            maxLines = 2,
                            textAlign = TextAlign.Center,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MediaViewerWindow(
    filePath: String?
) {
    val file = remember(filePath) { filePath?.let { File(it) } }
    val ext = file?.extension?.lowercase().orEmpty()
    val isImage = ext in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic")
    val isAudio = ext in setOf("mp3", "wav", "ogg", "m4a", "flac", "aac")
    val isVideo = ext in setOf("mp4", "mkv", "avi", "mov", "webm", "3gp")

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianDeep)
            .padding(12.dp)
    ) {
        if (file == null || !file.exists()) {
            Text("No media file selected", style = MaterialTheme.typography.bodyMedium, color = CoolGray)
        } else if (isImage) {
            AsyncImage(
                model = file,
                contentDescription = file.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        } else if (isVideo) {
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        val mc = MediaController(ctx)
                        mc.setAnchorView(this)
                        setMediaController(mc)
                        setVideoURI(Uri.fromFile(file))
                        setOnPreparedListener { mp ->
                            mp.isLooping = false
                            start()
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else if (isAudio) {
            var isPlaying by remember { mutableStateOf(false) }
            val mediaPlayer = remember(file.absolutePath) {
                runCatching {
                    MediaPlayer().apply {
                        setDataSource(file.absolutePath)
                        prepare()
                    }
                }.getOrNull()
            }

            DisposableEffect(mediaPlayer) {
                onDispose {
                    runCatching {
                        if (mediaPlayer?.isPlaying == true) mediaPlayer.stop()
                        mediaPlayer?.release()
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Rounded.AudioFile,
                    contentDescription = null,
                    tint = EmeraldSuccess,
                    modifier = Modifier.size(56.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(file.name, style = MaterialTheme.typography.titleMedium, color = IceWhite)
                Spacer(modifier = Modifier.height(12.dp))
                Win11FluentButton(
                    text = if (isPlaying) "Pause Audio" else "Play Audio",
                    isPrimary = true,
                    icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    onClick = {
                        mediaPlayer?.let { mp ->
                            if (mp.isPlaying) {
                                mp.pause()
                                isPlaying = false
                            } else {
                                mp.start()
                                isPlaying = true
                            }
                        }
                    }
                )
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(file.name, style = MaterialTheme.typography.titleMedium, color = IceWhite)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "File path: ${file.absolutePath}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CoolGray
                )
            }
        }
    }
}
