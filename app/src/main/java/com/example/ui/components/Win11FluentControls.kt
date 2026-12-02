package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.IceWhite
import com.example.ui.theme.LocalWin11Palette
import com.example.ui.theme.ShutdownRed
import kotlin.math.roundToInt

@Composable
fun Win11PivotTab(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val accent = MaterialTheme.colorScheme.primary
    val pal = LocalWin11Palette.current
    val baseMod = modifier
        .clip(RoundedCornerShape(4.dp))
        .background(if (selected) pal.controlAlt else pal.controlFill)
        .border(
            1.dp,
            if (selected) accent.copy(alpha = 0.55f) else pal.glassBorder,
            RoundedCornerShape(4.dp)
        )
        .clickable(onClick = onClick)
        .let { if (testTag != null) it.testTag(testTag) else it }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = baseMod.padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) pal.textPrimary else pal.textSecondary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .width(18.dp)
                .height(2.dp)
                .background(if (selected) accent else Color.Transparent)
        )
    }
}

@Composable
fun Win11FluentButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPrimary: Boolean = true,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    testTag: String? = null
) {
    val accent = MaterialTheme.colorScheme.primary
    val pal = LocalWin11Palette.current
    val bg = when {
        !enabled -> pal.subtleFill
        isPrimary -> accent
        else -> pal.controlFill
    }
    val fg = when {
        !enabled -> pal.textMuted
        isPrimary -> pal.onAccent
        else -> pal.textPrimary
    }
    val borderColor = if (isPrimary && enabled) accent else pal.glassBorder

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(4.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp)
            .let { if (testTag != null) it.testTag(testTag) else it }
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun Win11Toggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = MaterialTheme.colorScheme.primary
    val pal = LocalWin11Palette.current
    Box(
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
        modifier = modifier
            .width(42.dp)
            .height(22.dp)
            .clip(CircleShape)
            .background(if (checked) accent else pal.inputBg)
            .border(1.dp, if (checked) accent else pal.textMuted, CircleShape)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(CircleShape)
                .background(if (checked) pal.onAccent else pal.textSecondary)
        )
    }
}

@Composable
fun Win11ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val pal = LocalWin11Palette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(pal.controlFill)
            .border(1.dp, pal.glassBorder, RoundedCornerShape(6.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = pal.textPrimary)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = pal.textSecondary)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Win11Toggle(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun Win11Slider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val accent = MaterialTheme.colorScheme.primary
    val pal = LocalWin11Palette.current
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val density = LocalDensity.current

    BoxWithConstraints(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .height(26.dp)
            .let { if (testTag != null) it.testTag(testTag) else it }
    ) {
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val thumbSizePx = with(density) { 16.dp.toPx() }
        val usablePx = (widthPx - thumbSizePx).coerceAtLeast(1f)
        var currentFraction by remember(fraction) { mutableFloatStateOf(fraction) }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .pointerInput(valueRange) {
                    detectTapGestures { offset ->
                        val nextFrac = ((offset.x - thumbSizePx / 2f) / usablePx).coerceIn(0f, 1f)
                        currentFraction = nextFrac
                        onValueChange(valueRange.start + nextFrac * span)
                    }
                }
                .pointerInput(valueRange) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val nextFrac = ((change.position.x - thumbSizePx / 2f) / usablePx).coerceIn(0f, 1f)
                        currentFraction = nextFrac
                        onValueChange(valueRange.start + nextFrac * span)
                    }
                }
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(pal.trackBg)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxWidth(fraction.coerceAtLeast(0.01f))
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset { IntOffset((fraction * usablePx).roundToInt(), 0) }
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(pal.controlFill)
                    .border(1.5.dp, pal.glassBorder, CircleShape)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
            }
        }
    }
}

@Composable
fun Win11TextBox(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    label: String? = null,
    isPassword: Boolean = false,
    isError: Boolean = false,
    errorText: String? = null,
    singleLine: Boolean = true,
    leadingIcon: ImageVector? = null,
    onSubmit: (() -> Unit)? = null,
    testTag: String? = null
) {
    val accent = MaterialTheme.colorScheme.primary
    val pal = LocalWin11Palette.current
    var isFocused by remember { mutableStateOf(false) }

    Column(modifier = modifier) {
        if (!label.isNullOrBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = pal.textSecondary,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .background(pal.inputBg)
                .border(
                    width = 1.dp,
                    color = when {
                        isError -> ShutdownRed
                        isFocused -> accent.copy(alpha = 0.7f)
                        else -> pal.glassBorder
                    },
                    shape = RoundedCornerShape(4.dp)
                )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                if (leadingIcon != null) {
                    Icon(leadingIcon, contentDescription = null, tint = if (isFocused) accent else pal.textSecondary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty() && placeholder.isNotEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodySmall,
                            color = pal.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = singleLine,
                        visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
                        textStyle = MaterialTheme.typography.bodySmall.copy(color = pal.textPrimary),
                        cursorBrush = SolidColor(accent),
                        keyboardOptions = if (onSubmit != null) KeyboardOptions(imeAction = ImeAction.Done) else KeyboardOptions.Default,
                        keyboardActions = if (onSubmit != null) KeyboardActions(onDone = { onSubmit() }) else KeyboardActions.Default,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { isFocused = it.isFocused }
                            .let { if (testTag != null) it.testTag(testTag) else it }
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isFocused || isError) 2.dp else 1.dp)
                    .background(
                        when {
                            isError -> ShutdownRed
                            isFocused -> accent
                            else -> pal.glassBorder
                        }
                    )
            )
        }
        if (isError && !errorText.isNullOrBlank()) {
            Text(
                text = errorText,
                style = MaterialTheme.typography.labelSmall,
                color = ShutdownRed,
                modifier = Modifier.padding(top = 3.dp)
            )
        }
    }
}

@Composable
fun Win11ExpanderCard(
    title: String,
    subtitle: String,
    icon: ImageVector? = null,
    initiallyExpanded: Boolean = false,
    modifier: Modifier = Modifier,
    headerTrailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val pal = LocalWin11Palette.current
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(pal.controlFill)
            .border(1.dp, pal.glassBorder, RoundedCornerShape(6.dp))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(10.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = pal.textPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = pal.textSecondary)
            }
            if (headerTrailing != null) {
                headerTrailing()
                Spacer(modifier = Modifier.width(8.dp))
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = pal.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(pal.subtleFill)
                    .padding(12.dp),
                content = content
            )
        }
    }
}

data class Win11ContextQuickAction(
    val label: String,
    val icon: ImageVector,
    val tint: Color? = null,
    val enabled: Boolean = true,
    val onClick: () -> Unit
)

@Composable
fun Win11ContextMenuActionRow(
    actions: List<Win11ContextQuickAction>,
    modifier: Modifier = Modifier
) {
    if (actions.isEmpty()) return
    val pal = LocalWin11Palette.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        actions.forEach { act ->
            val resolvedTint = act.tint ?: pal.textPrimary
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (act.enabled) pal.controlFill else Color.Transparent)
                    .clickable(enabled = act.enabled, onClick = act.onClick)
            ) {
                Icon(
                    imageVector = act.icon,
                    contentDescription = act.label,
                    tint = if (act.enabled) resolvedTint else pal.textMuted.copy(alpha = 0.45f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun Win11ShortcutHintText(shortcut: String) {
    if (shortcut.isBlank()) return
    val pal = LocalWin11Palette.current
    Text(
        text = shortcut,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
        color = pal.textMuted
    )
}

