package com.example.ui.apps

import android.graphics.Bitmap
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.model.DesktopWindow
import com.example.model.InstalledAppInfo
import com.example.model.SystemTelemetry
import com.example.model.TelemetrySample
import com.example.ui.components.Win11FluentButton
import com.example.ui.components.Win11Slider
import com.example.ui.components.appColorForType
import com.example.ui.components.appIconForType
import com.example.ui.theme.CoolGray
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IceWhite
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ShutdownRed
import com.example.ui.theme.WinBlue
import com.example.ui.theme.WinControlFill
import com.example.ui.theme.WinSubtleFill
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TaskManagerWindow(
    windows: List<DesktopWindow>,
    installedApps: List<InstalledAppInfo>,
    telemetry: SystemTelemetry,
    history: List<TelemetrySample>,
    onFocusWindow: (String) -> Unit,
    onEndTaskWindow: (String) -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) } // 0=Processes, 1=Performance

    Row(modifier = Modifier.fillMaxSize().background(ObsidianSurface).testTag("task_manager_window")) {
        // Win11 Left Sidebar Navigation
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .width(128.dp)
                .fillMaxHeight()
                .background(Color(0xFF1C1C1C))
                .padding(8.dp)
        ) {
            listOf(
                0 to ("Processes" to Icons.Rounded.QueryStats),
                1 to ("Performance" to Icons.Rounded.Memory)
            ).forEach { (idx, pair) ->
                val active = selectedTab == idx
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (active) WinBlue.copy(alpha = 0.35f) else Color.Transparent)
                        .clickable { selectedTab = idx }
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    Icon(pair.second, contentDescription = null, tint = if (active) CyanAccent else CoolGray, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(pair.first, style = MaterialTheme.typography.bodySmall, color = IceWhite)
                }
            }
        }

        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(GlassBorder))

        if (selectedTab == 0) {
            Column(modifier = Modifier.weight(1f).fillMaxHeight().padding(12.dp)) {
                Text("Active Desktop Windows (${windows.size})", style = MaterialTheme.typography.titleSmall, color = IceWhite)
                Spacer(modifier = Modifier.height(6.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(windows, key = { it.id }) { win ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White.copy(alpha = 0.05f))
                                .clickable { onFocusWindow(win.id) }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                imageVector = appIconForType(win.appType),
                                contentDescription = null,
                                tint = appColorForType(win.appType),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(win.title, style = MaterialTheme.typography.bodySmall, color = IceWhite)
                                Text(
                                    text = if (win.isMinimized) "Suspended / Minimized" else "Running • ${win.snapMode.name}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CoolGray
                                )
                            }
                            Win11FluentButton(
                                text = "End Task",
                                isPrimary = false,
                                icon = Icons.Rounded.Close,
                                onClick = { onEndTaskWindow(win.id) }
                            )
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = GlassBorder)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Background Android Packages (${installedApps.size})", style = MaterialTheme.typography.labelMedium, color = CoolGray)
                    }

                    items(installedApps.take(20), key = { it.packageName }) { app ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Text(app.label, style = MaterialTheme.typography.bodySmall, color = IceWhite, modifier = Modifier.weight(1f))
                            Text(if (app.isSystemApp) "System" else "User", style = MaterialTheme.typography.labelSmall, color = CoolGray)
                        }
                    }
                }
            }
        } else {
            val ramPct = if (telemetry.ramTotalMb > 0L) {
                (telemetry.ramUsedMb.toFloat() / telemetry.ramTotalMb.toFloat() * 100f).coerceIn(0f, 100f)
            } else 0f

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp)
            ) {
                LiveMetricGraphCard(
                    title = "CPU Utilization",
                    headline = "${telemetry.cpuPercent.toInt()}%",
                    subtitle = telemetry.deviceModel,
                    values = history.map { it.cpuPercent },
                    accent = CyanAccent
                )
                LiveMetricGraphCard(
                    title = "Memory (RAM)",
                    headline = "${telemetry.ramUsedMb} / ${telemetry.ramTotalMb} MB (${ramPct.toInt()}%)",
                    subtitle = "Active processes: ${windows.size + installedApps.size}",
                    values = history.map { it.ramPercent },
                    accent = IndigoAccent
                )
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.04f))
                        .border(1.dp, GlassBorder, RoundedCornerShape(8.dp))
                        .padding(10.dp)
                ) {
                    Text("Network: ${telemetry.networkLabel}", style = MaterialTheme.typography.bodySmall, color = IceWhite)
                    Text("IP: ${telemetry.ipAddress}", style = MaterialTheme.typography.labelSmall, color = EmeraldSuccess)
                }
            }
        }
    }
}

@Composable
private fun LiveMetricGraphCard(
    title: String,
    headline: String,
    subtitle: String,
    values: List<Float>,
    accent: Color
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(WinControlFill)
            .border(1.dp, GlassBorder, RoundedCornerShape(6.dp))
            .padding(10.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = IceWhite)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = CoolGray)
            }
            Text(headline, style = MaterialTheme.typography.titleMedium, color = accent)
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(ObsidianDeep)
                .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(4.dp))
        ) {
            val cols = 6
            val rows = 4
            for (c in 1 until cols) {
                val x = size.width * c / cols
                drawLine(Color.White.copy(alpha = 0.06f), Offset(x, 0f), Offset(x, size.height), 1f)
            }
            for (r in 1 until rows) {
                val y = size.height * r / rows
                drawLine(Color.White.copy(alpha = 0.06f), Offset(0f, y), Offset(size.width, y), 1f)
            }

            if (values.size >= 2) {
                val path = Path()
                val stepX = size.width / (values.size - 1).coerceAtLeast(1)
                values.forEachIndexed { idx, v ->
                    val x = idx * stepX
                    val y = size.height - (v.coerceIn(0f, 100f) / 100f * size.height)
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path = path, color = accent, style = Stroke(width = 2.5.dp.toPx()))
            }
        }
    }
}

private data class PaintStroke(
    val points: List<Offset>,
    val color: Color,
    val widthPx: Float
)

@Composable
fun PaintStudioWindow(
    photosDir: File,
    onSavedPng: (String) -> Unit
) {
    val strokes = remember { mutableStateListOf<PaintStroke>() }
    var currentPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var selectedColor by remember { mutableStateOf(Color(0xFF0078D4)) }
    var isEraser by remember { mutableStateOf(false) }
    var brushSize by remember { mutableFloatStateOf(10f) }
    var canvasSize by remember { mutableStateOf(IntSize(800, 480)) }
    var statusText by remember { mutableStateOf("Draw with touch or virtual mouse, then Save PNG.") }

    val palette = remember {
        listOf(
            Color.Black,
            Color(0xFFE81123),
            Color(0xFF0078D4),
            Color(0xFF10B981),
            Color(0xFFF59E0B),
            Color(0xFFA855F7),
            Color.White
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(ObsidianSurface).testTag("paint_studio_window")) {
        // Ribbon Toolbar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(WinSubtleFill)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            palette.forEach { swatch ->
                val active = !isEraser && selectedColor == swatch
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(swatch)
                        .border(if (active) 2.dp else 1.dp, if (active) CyanAccent else CoolGray, CircleShape)
                        .clickable {
                            isEraser = false
                            selectedColor = swatch
                        }
                )
            }

            IconButton(
                onClick = { isEraser = !isEraser },
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isEraser) CyanAccent.copy(alpha = 0.25f) else Color.Transparent)
                    .size(34.dp)
            ) {
                Icon(Icons.Rounded.CleaningServices, contentDescription = "Eraser", tint = if (isEraser) CyanAccent else IceWhite, modifier = Modifier.size(18.dp))
            }

            IconButton(
                onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", tint = IceWhite, modifier = Modifier.size(18.dp))
            }

            IconButton(
                onClick = { strokes.clear() },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear", tint = ShutdownRed, modifier = Modifier.size(18.dp))
            }

            Icon(Icons.Rounded.Brush, contentDescription = null, tint = CoolGray, modifier = Modifier.size(16.dp))
            Win11Slider(
                value = brushSize,
                onValueChange = { brushSize = it },
                valueRange = 4f..32f,
                modifier = Modifier.width(100.dp)
            )

            Win11FluentButton(
                text = "Save PNG",
                isPrimary = true,
                icon = Icons.Rounded.Save,
                testTag = "paint_save_button",
                onClick = {
                    val w = canvasSize.width.coerceAtLeast(320)
                    val h = canvasSize.height.coerceAtLeast(240)
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    val canvas = android.graphics.Canvas(bmp)
                    canvas.drawColor(android.graphics.Color.WHITE)
                    val paint = Paint().apply {
                        isAntiAlias = true
                        style = Paint.Style.STROKE
                        strokeCap = Paint.Cap.ROUND
                        strokeJoin = Paint.Join.ROUND
                    }
                    strokes.forEach { s ->
                        if (s.points.size >= 2) {
                            paint.color = s.color.toArgb()
                            paint.strokeWidth = s.widthPx
                            val p = android.graphics.Path()
                            p.moveTo(s.points.first().x, s.points.first().y)
                            for (i in 1 until s.points.size) {
                                p.lineTo(s.points[i].x, s.points[i].y)
                            }
                            canvas.drawPath(p, paint)
                        }
                    }
                    photosDir.mkdirs()
                    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                    val out = File(photosDir, "Paint_$stamp.png")
                    val saved = runCatching {
                        FileOutputStream(out).use { fos ->
                            bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
                        }
                        true
                    }.getOrDefault(false)
                    if (saved) {
                        statusText = "Saved: ${out.name}"
                        onSavedPng(out.absolutePath)
                    } else {
                        statusText = "Could not save drawing"
                    }
                }
            )
        }

        // White Drawing Paper Surface
        val activeStrokeColor = if (isEraser) Color.White else selectedColor
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color.White)
                .onSizeChanged { canvasSize = it }
                .pointerInput(activeStrokeColor, brushSize) {
                    detectDragGestures(
                        onDragStart = { start ->
                            currentPoints = listOf(start)
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            currentPoints = currentPoints + change.position
                        },
                        onDragEnd = {
                            if (currentPoints.isNotEmpty()) {
                                strokes.add(PaintStroke(currentPoints, activeStrokeColor, brushSize))
                                currentPoints = emptyList()
                            }
                        },
                        onDragCancel = {
                            currentPoints = emptyList()
                        }
                    )
                }
        ) {
            strokes.forEach { s ->
                drawPaintStroke(s)
            }
            if (currentPoints.isNotEmpty()) {
                drawPaintStroke(PaintStroke(currentPoints, activeStrokeColor, brushSize))
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .background(ObsidianDeep)
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(statusText, style = MaterialTheme.typography.labelSmall, color = CyanAccent)
            Text("${canvasSize.width} x ${canvasSize.height} px", style = MaterialTheme.typography.labelSmall, color = CoolGray)
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPaintStroke(stroke: PaintStroke) {
    if (stroke.points.size == 1) {
        drawCircle(color = stroke.color, radius = stroke.widthPx / 2f, center = stroke.points.first())
        return
    }
    val path = Path().apply {
        moveTo(stroke.points.first().x, stroke.points.first().y)
        for (i in 1 until stroke.points.size) {
            lineTo(stroke.points[i].x, stroke.points[i].y)
        }
    }
    drawPath(
        path = path,
        color = stroke.color,
        style = Stroke(width = stroke.widthPx, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}
