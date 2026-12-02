package com.example.ui.apps

import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import android.os.Build
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.model.DragPayload
import com.example.model.FileItemNode
import com.example.model.InstalledAppInfo
import com.example.system.VirtualMouseController
import com.example.ui.components.DrawableAppIcon
import com.example.ui.components.Win11FluentButton
import com.example.ui.components.Win11PivotTab
import com.example.ui.components.Win11Slider
import com.example.ui.components.Win11TextBox
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalWin11Palette
import com.example.viewmodel.DeskDroidViewModel
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random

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
    val pal = LocalWin11Palette.current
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
            .background(pal.windowSurface)
            .padding(10.dp)
    ) {
        if (insideOnlyMode) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(pal.controlFill)
                    .border(1.dp, EmeraldSuccess.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Inside-Only Mode: Supported apps open inside DeskDroid windows. Leaving DeskDroid OS is blocked until Shut Down.",
                    style = MaterialTheme.typography.bodySmall,
                    color = pal.textPrimary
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
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh Apps", tint = pal.accent)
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
                CircularProgressIndicator(color = pal.accent)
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
                            .background(pal.controlFill)
                            .border(1.dp, pal.glassBorder, RoundedCornerShape(4.dp))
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
                                tint = if (isPinned) pal.accent else pal.textSecondary.copy(alpha = 0.4f),
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable { onTogglePin(app.packageName) }
                            )
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = "App Info",
                                tint = pal.textSecondary.copy(alpha = 0.6f),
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
                            color = pal.textPrimary,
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

private val IMAGE_EXTS = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic")
private val AUDIO_EXTS = setOf("mp3", "wav", "ogg", "m4a", "flac", "aac")
private val VIDEO_EXTS = setOf("mp4", "mkv", "avi", "mov", "webm", "3gp")
private val ALL_MEDIA_EXTS = IMAGE_EXTS + AUDIO_EXTS + VIDEO_EXTS

@Composable
fun MediaViewerWindow(
    filePath: String?,
    folderFiles: List<FileItemNode> = emptyList(),
    onSelectMediaPath: (String) -> Unit = {}
) {
    val pal = LocalWin11Palette.current
    var activePath by remember(filePath) { mutableStateOf(filePath) }
    var showQueueDrawer by remember { mutableStateOf(false) }
    var isLoopEnabled by remember { mutableStateOf(false) }
    var isShuffleEnabled by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var volumeLevel by remember { mutableFloatStateOf(0.85f) }

    val file = remember(activePath) { activePath?.let { File(it) } }
    val playlist = remember(activePath, folderFiles) {
        val currentParent = file?.parentFile?.absolutePath
        val fromFolder = folderFiles
            .filter { !it.isDirectory && it.extension.lowercase() in ALL_MEDIA_EXTS && (currentParent == null || File(it.path).parent == currentParent) }
            .map { File(it.path) }
        val scanned = if (fromFolder.isNotEmpty()) fromFolder else {
            file?.parentFile?.listFiles()
                ?.filter { it.isFile && it.extension.lowercase() in ALL_MEDIA_EXTS }
                ?.sortedBy { it.name.lowercase() }
                ?: emptyList()
        }
        if (file != null && file.exists() && scanned.none { it.absolutePath == file.absolutePath }) {
            listOf(file) + scanned
        } else {
            scanned
        }
    }

    val currentIndex = remember(playlist, activePath) {
        playlist.indexOfFirst { it.absolutePath == activePath }.coerceAtLeast(0)
    }

    fun selectTrackByOffset(offset: Int) {
        if (playlist.isEmpty()) return
        val nextIdx = if (isShuffleEnabled && playlist.size > 1) {
            var candidate = Random.nextInt(playlist.size)
            if (candidate == currentIndex) candidate = (currentIndex + 1) % playlist.size
            candidate
        } else {
            (currentIndex + offset + playlist.size) % playlist.size
        }
        val nextFile = playlist[nextIdx]
        activePath = nextFile.absolutePath
        onSelectMediaPath(nextFile.absolutePath)
    }

    val ext = file?.extension?.lowercase().orEmpty()
    val isImage = ext in IMAGE_EXTS
    val isAudio = ext in AUDIO_EXTS
    val isVideo = ext in VIDEO_EXTS

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(pal.windowSurface)
            .testTag("media_player_window")
    ) {
        // Top Media Controls & Playlist Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .background(pal.subtleFill)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                val headerIcon = when {
                    isAudio -> Icons.Rounded.AudioFile
                    isVideo -> Icons.Rounded.VideoFile
                    else -> Icons.Rounded.Image
                }
                Icon(headerIcon, contentDescription = null, tint = pal.accent, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = file?.name ?: "Media Player",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = pal.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (file != null && file.exists()) {
                        Text(
                            text = "${DeskDroidViewModel.formatBytes(file.length())} • ${if (playlist.isNotEmpty()) "${currentIndex + 1}/${playlist.size}" else "1/1"}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = pal.textSecondary
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(
                    onClick = { selectTrackByOffset(-1) },
                    enabled = playlist.size > 1,
                    modifier = Modifier.size(30.dp).testTag("media_prev_button")
                ) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = pal.textPrimary, modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = { selectTrackByOffset(1) },
                    enabled = playlist.size > 1,
                    modifier = Modifier.size(30.dp).testTag("media_next_button")
                ) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = pal.textPrimary, modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = { isShuffleEnabled = !isShuffleEnabled },
                    modifier = Modifier.size(30.dp).testTag("media_shuffle_button")
                ) {
                    Icon(
                        Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (isShuffleEnabled) pal.accent else pal.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(
                    onClick = { isLoopEnabled = !isLoopEnabled },
                    modifier = Modifier.size(30.dp).testTag("media_loop_button")
                ) {
                    Icon(
                        Icons.Rounded.Repeat,
                        contentDescription = "Loop",
                        tint = if (isLoopEnabled) pal.accent else pal.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(
                    onClick = { showQueueDrawer = !showQueueDrawer },
                    modifier = Modifier.size(30.dp).testTag("media_queue_toggle")
                ) {
                    Icon(
                        Icons.Rounded.QueueMusic,
                        contentDescription = "Playlist Queue",
                        tint = if (showQueueDrawer) pal.accent else pal.textSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }

        HorizontalDivider(color = pal.glassBorder)

        Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(pal.glassSurface)
                    .padding(12.dp)
            ) {
                if (file == null || !file.exists()) {
                    Text("No media file selected", style = MaterialTheme.typography.bodyMedium, color = pal.textSecondary)
                } else if (isImage) {
                    AsyncImage(
                        model = file,
                        contentDescription = file.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (isVideo) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        var videoPlayerRef by remember(file.absolutePath) { mutableStateOf<MediaPlayer?>(null) }

                        LaunchedEffect(videoPlayerRef, playbackSpeed, isLoopEnabled, volumeLevel) {
                            videoPlayerRef?.let { mp ->
                                runCatching {
                                    mp.isLooping = isLoopEnabled
                                    mp.setVolume(volumeLevel, volumeLevel)
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                        mp.playbackParams = PlaybackParams().setSpeed(playbackSpeed)
                                    }
                                }
                            }
                        }

                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    val mc = MediaController(ctx)
                                    mc.setAnchorView(this)
                                    setMediaController(mc)
                                    setVideoURI(Uri.fromFile(file))
                                    setOnPreparedListener { mp ->
                                        videoPlayerRef = mp
                                        mp.isLooping = isLoopEnabled
                                        mp.setVolume(volumeLevel, volumeLevel)
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                            runCatching { mp.playbackParams = PlaybackParams().setSpeed(playbackSpeed) }
                                        }
                                        start()
                                    }
                                    setOnCompletionListener {
                                        if (!isLoopEnabled && playlist.size > 1) {
                                            selectTrackByOffset(1)
                                        }
                                    }
                                }
                            },
                            update = { vv ->
                                if (vv.tag != file.absolutePath) {
                                    vv.tag = file.absolutePath
                                    vv.setVideoURI(Uri.fromFile(file))
                                    vv.start()
                                }
                            },
                            modifier = Modifier.fillMaxWidth().weight(1f)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        SpeedSelectorRow(
                            speed = playbackSpeed,
                            onSelectSpeed = { playbackSpeed = it }
                        )
                    }
                } else if (isAudio) {
                    var isPlaying by remember(file.absolutePath) { mutableStateOf(false) }
                    var positionMs by remember(file.absolutePath) { mutableIntStateOf(0) }
                    var durationMs by remember(file.absolutePath) { mutableIntStateOf(0) }

                    val mediaPlayer = remember(file.absolutePath) {
                        runCatching {
                            MediaPlayer().apply {
                                setDataSource(file.absolutePath)
                                prepare()
                            }
                        }.getOrNull()
                    }

                    LaunchedEffect(mediaPlayer) {
                        mediaPlayer?.let { mp ->
                            durationMs = mp.duration.coerceAtLeast(0)
                            mp.setVolume(volumeLevel, volumeLevel)
                            mp.isLooping = isLoopEnabled
                            mp.setOnCompletionListener {
                                if (isLoopEnabled) {
                                    mp.seekTo(0)
                                    mp.start()
                                    isPlaying = true
                                } else if (playlist.size > 1) {
                                    selectTrackByOffset(1)
                                } else {
                                    isPlaying = false
                                    positionMs = 0
                                }
                            }
                        }
                    }

                    LaunchedEffect(mediaPlayer, isLoopEnabled, volumeLevel, playbackSpeed) {
                        mediaPlayer?.let { mp ->
                            runCatching {
                                mp.isLooping = isLoopEnabled
                                mp.setVolume(volumeLevel, volumeLevel)
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && mp.isPlaying) {
                                    mp.playbackParams = PlaybackParams().setSpeed(playbackSpeed)
                                }
                            }
                        }
                    }

                    LaunchedEffect(mediaPlayer, isPlaying) {
                        while (isPlaying && mediaPlayer != null) {
                            runCatching {
                                positionMs = mediaPlayer.currentPosition
                                durationMs = mediaPlayer.duration.coerceAtLeast(durationMs)
                            }
                            delay(250L)
                        }
                    }

                    DisposableEffect(mediaPlayer) {
                        onDispose {
                            runCatching {
                                if (mediaPlayer?.isPlaying == true) mediaPlayer.stop()
                                mediaPlayer?.release()
                            }
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AudioFile,
                            contentDescription = null,
                            tint = EmeraldSuccess,
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = file.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = pal.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        val safeDur = durationMs.coerceAtLeast(1)
                        val progress = (positionMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = formatMediaDuration(positionMs),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = pal.textSecondary
                            )
                            Win11Slider(
                                value = progress,
                                onValueChange = { frac ->
                                    val target = (frac * safeDur).toInt().coerceIn(0, safeDur)
                                    positionMs = target
                                    runCatching { mediaPlayer?.seekTo(target) }
                                },
                                valueRange = 0f..1f,
                                testTag = "media_seek_slider",
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = formatMediaDuration(durationMs),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = pal.textSecondary
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Win11FluentButton(
                                text = "Prev",
                                isPrimary = false,
                                icon = Icons.Rounded.SkipPrevious,
                                enabled = playlist.size > 1,
                                onClick = { selectTrackByOffset(-1) }
                            )
                            Win11FluentButton(
                                text = if (isPlaying) "Pause" else "Play",
                                isPrimary = true,
                                icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                onClick = {
                                    mediaPlayer?.let { mp ->
                                        if (mp.isPlaying) {
                                            mp.pause()
                                            isPlaying = false
                                        } else {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                                runCatching { mp.playbackParams = PlaybackParams().setSpeed(playbackSpeed) }
                                            }
                                            mp.start()
                                            isPlaying = true
                                        }
                                    }
                                },
                                testTag = "media_play_pause_button"
                            )
                            Win11FluentButton(
                                text = "Next",
                                isPrimary = false,
                                icon = Icons.Rounded.SkipNext,
                                enabled = playlist.size > 1,
                                onClick = { selectTrackByOffset(1) }
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.VolumeUp, contentDescription = "Volume", tint = pal.accent, modifier = Modifier.size(16.dp))
                            Win11Slider(
                                value = volumeLevel,
                                onValueChange = { volumeLevel = it },
                                valueRange = 0f..1f,
                                testTag = "media_volume_slider",
                                modifier = Modifier.width(110.dp)
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            SpeedSelectorRow(
                                speed = playbackSpeed,
                                onSelectSpeed = { playbackSpeed = it }
                            )
                        }
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(file.name, style = MaterialTheme.typography.titleMedium, color = pal.textPrimary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "File path: ${file.absolutePath}",
                            style = MaterialTheme.typography.labelSmall,
                            color = pal.textSecondary
                        )
                    }
                }
            }

            // Toggleable Playlist Queue Drawer
            AnimatedVisibility(visible = showQueueDrawer) {
                Row(modifier = Modifier.fillMaxHeight()) {
                    Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(pal.glassBorder))
                    Column(
                        modifier = Modifier
                            .width(184.dp)
                            .fillMaxHeight()
                            .background(pal.subtleFill)
                            .padding(8.dp)
                            .testTag("media_playlist_drawer")
                    ) {
                        Text(
                            text = "Up Next (${playlist.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = pal.textPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        HorizontalDivider(color = pal.glassBorder)
                        Spacer(modifier = Modifier.height(6.dp))
                        if (playlist.isEmpty()) {
                            Text("No sibling media files.", style = MaterialTheme.typography.labelSmall, color = pal.textSecondary)
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                items(playlist, key = { it.absolutePath }) { itemFile ->
                                    val isCurrent = itemFile.absolutePath == file?.absolutePath
                                    val itemExt = itemFile.extension.lowercase()
                                    val rowIcon = when (itemExt) {
                                        in AUDIO_EXTS -> Icons.Rounded.AudioFile
                                        in VIDEO_EXTS -> Icons.Rounded.VideoFile
                                        else -> Icons.Rounded.Image
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(if (isCurrent) pal.accent.copy(alpha = 0.22f) else pal.controlFill)
                                            .border(
                                                1.dp,
                                                if (isCurrent) pal.accent else Color.Transparent,
                                                RoundedCornerShape(5.dp)
                                            )
                                            .clickable {
                                                activePath = itemFile.absolutePath
                                                onSelectMediaPath(itemFile.absolutePath)
                                            }
                                            .padding(horizontal = 7.dp, vertical = 6.dp)
                                    ) {
                                        Icon(rowIcon, contentDescription = null, tint = if (isCurrent) pal.accent else pal.textSecondary, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = itemFile.name,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isCurrent) pal.accent else pal.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeedSelectorRow(
    speed: Float,
    onSelectSpeed: (Float) -> Unit
) {
    val pal = LocalWin11Palette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.horizontalScroll(rememberScrollState())
    ) {
        Text("Speed:", style = MaterialTheme.typography.labelSmall, color = pal.textSecondary)
        listOf(0.5f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { s ->
            val selected = abs(speed - s) < 0.05f
            Text(
                text = if (s == 1.0f) "1x" else "${s}x",
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) pal.accent else pal.textPrimary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (selected) pal.accent.copy(alpha = 0.2f) else pal.controlFill)
                    .border(1.dp, if (selected) pal.accent else pal.glassBorder, RoundedCornerShape(4.dp))
                    .clickable { onSelectSpeed(s) }
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            )
        }
    }
}

private fun formatMediaDuration(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val mins = totalSec / 60
    val secs = totalSec % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
