package com.example.ui.apps

import android.media.MediaPlayer
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.model.FileMimeCategory
import com.example.model.GalleryMediaItem
import com.example.ui.components.Win11FluentButton
import com.example.ui.components.Win11PivotTab
import com.example.ui.components.Win11Slider
import com.example.ui.theme.CoolGray
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.WinControlFill
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

@Composable
fun GalleryMediaWindow(
    mediaItems: List<GalleryMediaItem>,
    isLoading: Boolean,
    hasStoragePermission: Boolean,
    onRefresh: () -> Unit,
    onRequestStoragePermission: () -> Unit
) {
    val context = LocalContext.current
    var filterTab by remember { mutableIntStateOf(0) } // 0=All, 1=Photos, 2=Videos, 3=Audio
    var selectedItem by remember { mutableStateOf<GalleryMediaItem?>(null) }
    var pickedItems by remember { mutableStateOf<List<GalleryMediaItem>>(emptyList()) }

    val visualMediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 25)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val mapped = uris.map { uri ->
                val mime = context.contentResolver.getType(uri).orEmpty()
                val category = if (mime.startsWith("video/")) FileMimeCategory.VIDEO else FileMimeCategory.IMAGE
                val name = uri.lastPathSegment?.substringAfterLast('/') ?: "Picked Media"
                GalleryMediaItem(
                    path = uri.toString(),
                    name = name,
                    category = category,
                    sizeBytes = 0L,
                    lastModified = System.currentTimeMillis()
                )
            }
            pickedItems = (mapped + pickedItems).distinctBy { it.path }
        }
    }

    val combinedMedia = remember(pickedItems, mediaItems) {
        (pickedItems + mediaItems).distinctBy { it.path }
    }

    val filtered = remember(combinedMedia, filterTab) {
        when (filterTab) {
            1 -> combinedMedia.filter { it.category == FileMimeCategory.IMAGE }
            2 -> combinedMedia.filter { it.category == FileMimeCategory.VIDEO }
            3 -> combinedMedia.filter { it.category == FileMimeCategory.AUDIO }
            else -> combinedMedia
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianSurface)
            .padding(10.dp)
            .testTag("gallery_media_window")
    ) {
        if (selectedItem != null) {
            val active = selectedItem!!
            val currentIdx = filtered.indexOfFirst { it.path == active.path }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(WinControlFill)
                        .clickable { selectedItem = null }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = IceWhite, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Library", style = MaterialTheme.typography.bodySmall, color = IceWhite)
                }

                Text(
                    text = active.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = IceWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(horizontal = 10.dp)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        enabled = currentIdx > 0,
                        onClick = { if (currentIdx > 0) selectedItem = filtered[currentIdx - 1] },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = if (currentIdx > 0) IceWhite else CoolGray)
                    }
                    IconButton(
                        enabled = currentIdx in 0 until filtered.lastIndex,
                        onClick = { if (currentIdx in 0 until filtered.lastIndex) selectedItem = filtered[currentIdx + 1] },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = if (currentIdx in 0 until filtered.lastIndex) IceWhite else CoolGray)
                    }
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(ObsidianDeep)
            ) {
                when (active.category) {
                    FileMimeCategory.IMAGE -> {
                        var zoomScale by remember(active.path) { mutableFloatStateOf(1f) }
                        val imageModel: Any = if (active.path.startsWith("content://")) Uri.parse(active.path) else File(active.path)
                        AsyncImage(
                            model = imageModel,
                            contentDescription = active.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(active.path) {
                                    detectTransformGestures { _, _, zoom, _ ->
                                        zoomScale = (zoomScale * zoom).coerceIn(1f, 4f)
                                    }
                                }
                                .graphicsLayer(scaleX = zoomScale, scaleY = zoomScale)
                        )
                    }
                    FileMimeCategory.VIDEO -> {
                        val videoUri = if (active.path.startsWith("content://")) Uri.parse(active.path) else Uri.fromFile(File(active.path))
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    val mc = MediaController(ctx)
                                    mc.setAnchorView(this)
                                    setMediaController(mc)
                                    setVideoURI(videoUri)
                                    setOnPreparedListener { mp ->
                                        mp.isLooping = false
                                        start()
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    FileMimeCategory.AUDIO -> {
                        InOsAudioPlayerCard(file = File(active.path))
                    }
                    else -> {
                        Text(active.name, color = IceWhite)
                    }
                }
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "All (${combinedMedia.size})",
                        "Photos",
                        "Videos",
                        "Audio"
                    ).forEachIndexed { idx, label ->
                        Win11PivotTab(
                            selected = filterTab == idx,
                            label = label,
                            onClick = { filterTab = idx }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Win11FluentButton(
                        text = "Pick Media",
                        isPrimary = false,
                        onClick = {
                            visualMediaPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                            )
                        }
                    )
                    if (!hasStoragePermission) {
                        Win11FluentButton(
                            text = "Allow Full Storage",
                            isPrimary = true,
                            onClick = onRequestStoragePermission
                        )
                    }
                    IconButton(onClick = onRefresh, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh Media", tint = CyanAccent)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (isLoading) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    CircularProgressIndicator(color = CyanAccent)
                }
            } else if (filtered.isEmpty()) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = CoolGray, modifier = Modifier.size(44.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (hasStoragePermission) "No media files found in storage folders."
                            else "Use 'Pick Media' without permissions, or Allow Full Storage to browse all folders.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CoolGray
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Win11FluentButton(
                            text = "Pick Photos / Videos",
                            isPrimary = true,
                            onClick = {
                                visualMediaPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                )
                            }
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 104.dp),
                    contentPadding = PaddingValues(4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filtered, key = { it.path }) { item ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(WinControlFill)
                                .border(1.dp, GlassBorder, RoundedCornerShape(6.dp))
                                .clickable { selectedItem = item }
                                .padding(6.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(74.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(ObsidianDeep)
                            ) {
                                when (item.category) {
                                    FileMimeCategory.IMAGE -> AsyncImage(
                                        model = if (item.path.startsWith("content://")) Uri.parse(item.path) else File(item.path),
                                        contentDescription = item.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    FileMimeCategory.VIDEO -> Icon(
                                        Icons.Rounded.VideoLibrary,
                                        contentDescription = item.name,
                                        tint = CyanAccent,
                                        modifier = Modifier.size(30.dp)
                                    )
                                    else -> Icon(
                                        Icons.Rounded.AudioFile,
                                        contentDescription = item.name,
                                        tint = EmeraldSuccess,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = IceWhite,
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

@Composable
private fun InOsAudioPlayerCard(file: File) {
    var isPlaying by remember(file.absolutePath) { mutableStateOf(false) }
    var positionMs by remember(file.absolutePath) { mutableIntStateOf(0) }
    var durationMs by remember(file.absolutePath) { mutableIntStateOf(1) }

    val mediaPlayer = remember(file.absolutePath) {
        runCatching {
            MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
            }
        }.getOrNull()
    }

    LaunchedEffect(mediaPlayer) {
        if (mediaPlayer != null) {
            durationMs = mediaPlayer.duration.coerceAtLeast(1)
            while (true) {
                isPlaying = runCatching { mediaPlayer.isPlaying }.getOrDefault(false)
                positionMs = runCatching { mediaPlayer.currentPosition }.getOrDefault(0)
                delay(350L)
            }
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
        modifier = Modifier.padding(20.dp).width(320.dp)
    ) {
        Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(56.dp))
        Spacer(modifier = Modifier.height(10.dp))
        Text(file.name, style = MaterialTheme.typography.titleSmall, color = IceWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(modifier = Modifier.height(12.dp))
        Win11Slider(
            value = (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f),
            onValueChange = { frac ->
                val target = (frac * durationMs).toInt()
                runCatching { mediaPlayer?.seekTo(target) }
                positionMs = target
            },
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(formatAudioMillis(positionMs), style = MaterialTheme.typography.labelSmall, color = CoolGray)
            Text(formatAudioMillis(durationMs), style = MaterialTheme.typography.labelSmall, color = CoolGray)
        }
        Spacer(modifier = Modifier.height(10.dp))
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
                        mp.start()
                        isPlaying = true
                    }
                }
            }
        )
    }
}

private fun formatAudioMillis(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val min = totalSec / 60
    val sec = totalSec % 60
    return String.format(Locale.US, "%d:%02d", min, sec)
}
