package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EnhancedEncryption
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DesktopAppType
import com.example.model.MouseCursorShape
import com.example.system.VirtualMouseController
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.LocalWin11Palette
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.WinBlue
import kotlin.math.roundToInt

fun appIconForType(type: DesktopAppType): ImageVector = when (type) {
    DesktopAppType.FILE_EXPLORER -> Icons.Rounded.FolderOpen
    DesktopAppType.RECYCLE_BIN -> Icons.Rounded.DeleteOutline
    DesktopAppType.BROWSER -> Icons.Rounded.Language
    DesktopAppType.APP_DRAWER -> Icons.Rounded.Apps
    DesktopAppType.TASK_MANAGER -> Icons.Rounded.QueryStats
    DesktopAppType.PAINT -> Icons.Rounded.Brush
    DesktopAppType.NOTEPAD -> Icons.Rounded.Description
    DesktopAppType.SYSTEM_MONITOR -> Icons.Rounded.Memory
    DesktopAppType.PERMISSIONS_HUB -> Icons.Rounded.Security
    DesktopAppType.MEDIA_VIEWER -> Icons.Rounded.PermMedia
    DesktopAppType.GALLERY -> Icons.Rounded.PhotoLibrary
    DesktopAppType.CAMERA -> Icons.Rounded.PhotoCamera
    DesktopAppType.CALCULATOR -> Icons.Rounded.Calculate
    DesktopAppType.CLOCK -> Icons.Rounded.AccessTime
    DesktopAppType.CALENDAR -> Icons.Rounded.CalendarMonth
    DesktopAppType.CLIPBOARD -> Icons.Rounded.ContentPaste
    DesktopAppType.TERMINAL -> Icons.Rounded.Terminal
    DesktopAppType.SETTINGS -> Icons.Rounded.Settings
    DesktopAppType.SNIPPING_TOOL -> Icons.Rounded.ContentCut
    DesktopAppType.BITLOCKER_VAULT -> Icons.Rounded.EnhancedEncryption
    DesktopAppType.GROUP_POLICY -> Icons.Rounded.Policy
    DesktopAppType.CODE_EDITOR -> Icons.Rounded.Code
    DesktopAppType.STICKY_NOTES -> Icons.Rounded.StickyNote2
}

fun appColorForType(type: DesktopAppType): Color = when (type) {
    DesktopAppType.FILE_EXPLORER -> AmberWarning
    DesktopAppType.RECYCLE_BIN -> Color(0xFF94A3B8)
    DesktopAppType.BROWSER -> CyanAccent
    DesktopAppType.APP_DRAWER -> IndigoAccent
    DesktopAppType.TASK_MANAGER -> Color(0xFF38BDF8)
    DesktopAppType.PAINT -> Color(0xFFF472B6)
    DesktopAppType.NOTEPAD -> Color(0xFF60A5FA)
    DesktopAppType.SYSTEM_MONITOR -> EmeraldSuccess
    DesktopAppType.PERMISSIONS_HUB -> Color(0xFFFB923C)
    DesktopAppType.MEDIA_VIEWER -> Color(0xFFA78BFA)
    DesktopAppType.GALLERY -> Color(0xFF38BDF8)
    DesktopAppType.CAMERA -> Color(0xFFFB7185)
    DesktopAppType.CALCULATOR -> Color(0xFF2DD4BF)
    DesktopAppType.CLOCK -> Color(0xFFFBBF24)
    DesktopAppType.CALENDAR -> Color(0xFF60CDFF)
    DesktopAppType.CLIPBOARD -> Color(0xFF34D399)
    DesktopAppType.TERMINAL -> Color(0xFFCBD5E1)
    DesktopAppType.SETTINGS -> Color(0xFF60CDFF)
    DesktopAppType.SNIPPING_TOOL -> Color(0xFFF472B6)
    DesktopAppType.BITLOCKER_VAULT -> Color(0xFF34D399)
    DesktopAppType.GROUP_POLICY -> Color(0xFF60CDFF)
    DesktopAppType.CODE_EDITOR -> Color(0xFF38BDF8)
    DesktopAppType.STICKY_NOTES -> Color(0xFFFBBF24)
}

@Composable
fun Win11StartLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val gap = 1.6.dp.toPx()
        val halfW = (size.width - gap) / 2f
        val halfH = (size.height - gap) / 2f
        val rad = CornerRadius(1.2.dp.toPx(), 1.2.dp.toPx())
        drawRoundRect(CyanAccent, Offset(0f, 0f), Size(halfW, halfH), rad)
        drawRoundRect(Color(0xFF38BDF8), Offset(halfW + gap, 0f), Size(halfW, halfH), rad)
        drawRoundRect(Color(0xFF0284C7), Offset(0f, halfH + gap), Size(halfW, halfH), rad)
        drawRoundRect(WinBlue, Offset(halfW + gap, halfH + gap), Size(halfW, halfH), rad)
    }
}

@Composable
fun DesktopWallpaper(
    variant: Int,
    modifier: Modifier = Modifier
) {
    val pal = LocalWin11Palette.current
    Box(modifier = modifier.fillMaxSize().background(pal.deepBackdrop)) {
        when (variant) {
            0 -> {
                Image(
                    painter = painterResource(id = R.drawable.img_win11_bloom),
                    contentDescription = "Windows 11 Bloom Wallpaper",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (!pal.isDark) {
                    Box(modifier = Modifier.fillMaxSize().background(Color(0x66DCEBFA)))
                }
            }
            1 -> {
                Image(
                    painter = painterResource(id = R.drawable.img_desktop_wallpaper),
                    contentDescription = "Aurora Obsidian Wallpaper",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (!pal.isDark) {
                    Box(modifier = Modifier.fillMaxSize().background(Color(0x55E5EFFA)))
                }
            }
            else -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val colors = if (pal.isDark) {
                        listOf(Color(0xFF13263E), ObsidianBg, ObsidianDeep)
                    } else {
                        listOf(Color(0xFFD6E9FA), Color(0xFFEEF4FB), Color(0xFFE3EDF8))
                    }
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = colors,
                            center = Offset(size.width * 0.4f, size.height * 0.35f),
                            radius = size.maxDimension * 0.85f
                        )
                    )
                    val lineColor = if (pal.isDark) Color(0x1460CDFF) else Color(0x200067C0)
                    val step = 44.dp.toPx()
                    var x = 0f
                    while (x < size.width) {
                        drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), 1f)
                        x += step
                    }
                    var y = 0f
                    while (y < size.height) {
                        drawLine(lineColor, Offset(0f, y), Offset(size.width, y), 1f)
                        y += step
                    }
                }
            }
        }
    }
}

@Composable
fun DrawableAppIcon(
    drawable: Drawable?,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val imageBitmap: ImageBitmap? = remember(drawable) {
        drawable?.let { d ->
            runCatching {
                if (d is BitmapDrawable && d.bitmap != null) {
                    d.bitmap.asImageBitmap()
                } else {
                    val w = d.intrinsicWidth.coerceIn(48, 128)
                    val h = d.intrinsicHeight.coerceIn(48, 128)
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bmp)
                    d.setBounds(0, 0, canvas.width, canvas.height)
                    d.draw(canvas)
                    bmp.asImageBitmap()
                }
            }.getOrNull()
        }
    }
    if (imageBitmap != null) {
        Image(
            bitmap = imageBitmap,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = ContentScale.Fit
        )
    } else {
        androidx.compose.material3.Icon(
            imageVector = Icons.Rounded.Apps,
            contentDescription = contentDescription,
            tint = CyanAccent,
            modifier = modifier
        )
    }
}

@Composable
fun MouseCursorOverlay(
    mouseController: VirtualMouseController,
    showPointerTrails: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (!mouseController.isCursorVisible) return

    val clickTime = mouseController.lastClickTimestamp
    val blockedPulseTime = mouseController.blockedTouchPulseTimestamp
    val shape = mouseController.cursorShape
    val isAutoScrolling = mouseController.isAutoScrollMode
    val rippleAnim = remember { Animatable(0f) }
    val blockedPulseAnim = remember { Animatable(1f) }

    LaunchedEffect(clickTime) {
        if (clickTime > 0L) {
            rippleAnim.snapTo(0f)
            rippleAnim.animateTo(1f, animationSpec = tween(durationMillis = 220))
        }
    }

    LaunchedEffect(blockedPulseTime) {
        if (blockedPulseTime > 0L) {
            blockedPulseAnim.snapTo(0f)
            blockedPulseAnim.animateTo(1f, animationSpec = tween(durationMillis = 320))
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (showPointerTrails && mouseController.cursorTrailPoints.size > 1) {
            val trails = mouseController.cursorTrailPoints.dropLast(1)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val ptrSize = 20.dp.toPx()
                trails.forEachIndexed { idx, pt ->
                    val alpha = ((idx + 1).toFloat() / (trails.size + 1)) * 0.34f
                    val trailPath = Path().apply {
                        moveTo(pt.x, pt.y)
                        lineTo(pt.x, pt.y + ptrSize * 0.78f)
                        lineTo(pt.x + ptrSize * 0.27f, pt.y + ptrSize * 0.58f)
                        lineTo(pt.x + ptrSize * 0.47f, pt.y + ptrSize * 0.92f)
                        lineTo(pt.x + ptrSize * 0.61f, pt.y + ptrSize * 0.84f)
                        lineTo(pt.x + ptrSize * 0.41f, pt.y + ptrSize * 0.50f)
                        lineTo(pt.x + ptrSize * 0.73f, pt.y + ptrSize * 0.48f)
                        close()
                    }
                    drawPath(path = trailPath, color = CyanAccent.copy(alpha = alpha))
                }
            }
        }

        if (isAutoScrolling) {
            val anchor = mouseController.autoScrollAnchor
            Canvas(
                modifier = Modifier
                    .offset { IntOffset(anchor.x.roundToInt(), anchor.y.roundToInt()) }
                    .size(26.dp)
            ) {
                val r = size.minDimension * 0.44f
                val c = Offset(r, r)
                drawCircle(Color(0xD814161A), radius = r, center = c)
                drawCircle(CyanAccent, radius = r, center = c, style = Stroke(1.6.dp.toPx()))
                drawCircle(Color.White, radius = 2.dp.toPx(), center = c)
                drawLine(CyanAccent, Offset(c.x, c.y - r * 0.65f), Offset(c.x, c.y - 3f), 1.6.dp.toPx(), StrokeCap.Round)
                drawLine(CyanAccent, Offset(c.x, c.y + 3f), Offset(c.x, c.y + r * 0.65f), 1.6.dp.toPx(), StrokeCap.Round)
            }
        }

        if (blockedPulseTime > 0L && blockedPulseAnim.value < 0.99f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val p = mouseController.cursorPosition
                val radius = 8.dp.toPx() + 22.dp.toPx() * blockedPulseAnim.value
                drawCircle(
                    color = CyanAccent.copy(alpha = (1f - blockedPulseAnim.value) * 0.75f),
                    radius = radius,
                    center = p,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }

        if (clickTime > 0L && rippleAnim.value < 0.99f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val clickPos = mouseController.lastClickPosition
                val radius = 5.dp.toPx() + 15.dp.toPx() * rippleAnim.value
                drawCircle(
                    color = CyanAccent.copy(alpha = (1f - rippleAnim.value) * 0.65f),
                    radius = radius,
                    center = clickPos,
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }
        }

        // Read cursorPosition ONLY inside layout offset lambda -> zero Compose recomposition per pixel!
        Canvas(
            modifier = Modifier
                .offset {
                    val p = mouseController.cursorPosition
                    IntOffset(p.x.roundToInt(), p.y.roundToInt())
                }
                .size(24.dp)
        ) {
            val w = size.width
            val h = size.height
            when (shape) {
                MouseCursorShape.IBEAM -> {
                    val strokeW = 1.8.dp.toPx()
                    val cx = w * 0.25f
                    drawLine(ObsidianDeep, Offset(cx, 2f), Offset(cx, h * 0.85f), strokeW + 2.4f, StrokeCap.Round)
                    drawLine(ObsidianDeep, Offset(cx - 5f, 2f), Offset(cx + 5f, 2f), strokeW + 2.4f, StrokeCap.Round)
                    drawLine(ObsidianDeep, Offset(cx - 5f, h * 0.85f), Offset(cx + 5f, h * 0.85f), strokeW + 2.4f, StrokeCap.Round)
                    drawLine(Color.White, Offset(cx, 2f), Offset(cx, h * 0.85f), strokeW, StrokeCap.Round)
                    drawLine(Color.White, Offset(cx - 5f, 2f), Offset(cx + 5f, 2f), strokeW, StrokeCap.Round)
                    drawLine(Color.White, Offset(cx - 5f, h * 0.85f), Offset(cx + 5f, h * 0.85f), strokeW, StrokeCap.Round)
                }

                MouseCursorShape.RESIZE -> {
                    val strokeW = 2.dp.toPx()
                    drawLine(ObsidianDeep, Offset(2f, 2f), Offset(w * 0.78f, h * 0.78f), strokeW + 2f, StrokeCap.Round)
                    drawLine(CyanAccent, Offset(2f, 2f), Offset(w * 0.78f, h * 0.78f), strokeW, StrokeCap.Round)
                    drawLine(CyanAccent, Offset(2f, 2f), Offset(w * 0.34f, 2f), strokeW, StrokeCap.Round)
                    drawLine(CyanAccent, Offset(2f, 2f), Offset(2f, h * 0.34f), strokeW, StrokeCap.Round)
                    drawLine(CyanAccent, Offset(w * 0.78f, h * 0.78f), Offset(w * 0.46f, h * 0.78f), strokeW, StrokeCap.Round)
                    drawLine(CyanAccent, Offset(w * 0.78f, h * 0.78f), Offset(w * 0.78f, h * 0.46f), strokeW, StrokeCap.Round)
                }

                MouseCursorShape.HAND -> {
                    val handPath = Path().apply {
                        moveTo(w * 0.18f, 0f)
                        lineTo(w * 0.32f, 0f)
                        lineTo(w * 0.34f, h * 0.34f)
                        lineTo(w * 0.50f, h * 0.32f)
                        lineTo(w * 0.64f, h * 0.36f)
                        lineTo(w * 0.76f, h * 0.42f)
                        lineTo(w * 0.76f, h * 0.72f)
                        lineTo(w * 0.62f, h * 0.90f)
                        lineTo(w * 0.24f, h * 0.90f)
                        lineTo(w * 0.06f, h * 0.56f)
                        lineTo(w * 0.14f, h * 0.44f)
                        lineTo(w * 0.20f, h * 0.52f)
                        close()
                    }
                    drawPath(path = handPath, color = Color.White)
                    drawPath(
                        path = handPath,
                        color = ObsidianDeep,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                    drawCircle(
                        color = CyanAccent,
                        radius = 1.8.dp.toPx(),
                        center = Offset(w * 0.25f, 2.dp.toPx())
                    )
                }

                MouseCursorShape.AUTOSCROLL -> {
                    val c = Offset(w * 0.35f, h * 0.35f)
                    drawCircle(ObsidianDeep, radius = 6.dp.toPx(), center = c)
                    drawCircle(CyanAccent, radius = 5.dp.toPx(), center = c, style = Stroke(1.6.dp.toPx()))
                    drawCircle(Color.White, radius = 1.8.dp.toPx(), center = c)
                }

                else -> {
                    val fillColor = if (shape == MouseCursorShape.GRAB) CyanAccent else Color.White
                    val shadowPath = Path().apply {
                        moveTo(1.5f, 2f)
                        lineTo(1.5f, h * 0.78f + 2f)
                        lineTo(w * 0.27f + 1.5f, h * 0.58f + 2f)
                        lineTo(w * 0.47f + 1.5f, h * 0.92f + 2f)
                        lineTo(w * 0.61f + 1.5f, h * 0.84f + 2f)
                        lineTo(w * 0.41f + 1.5f, h * 0.50f + 2f)
                        lineTo(w * 0.73f + 1.5f, h * 0.48f + 2f)
                        close()
                    }
                    val pointerPath = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(0f, h * 0.78f)
                        lineTo(w * 0.27f, h * 0.58f)
                        lineTo(w * 0.47f, h * 0.92f)
                        lineTo(w * 0.61f, h * 0.84f)
                        lineTo(w * 0.41f, h * 0.50f)
                        lineTo(w * 0.73f, h * 0.48f)
                        close()
                    }
                    drawPath(path = shadowPath, color = Color.Black.copy(alpha = 0.38f))
                    drawPath(path = pointerPath, color = fillColor)
                    drawPath(
                        path = pointerPath,
                        color = ObsidianDeep,
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                }
            }
        }
    }
}
