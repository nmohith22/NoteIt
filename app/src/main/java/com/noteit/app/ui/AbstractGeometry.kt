package com.noteit.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.noteit.app.data.CheckboxStyle
import com.noteit.app.data.NoteTheme
import com.noteit.app.ui.theme.LocalCheckboxStyle
import com.noteit.app.ui.theme.LocalReduceMotion
import kotlinx.coroutines.delay
import kotlin.math.abs

fun <T> noteItBounceSpring(reduceMotion: Boolean): androidx.compose.animation.core.FiniteAnimationSpec<T> =
    if (reduceMotion) snap() else spring(dampingRatio = 0.62f, stiffness = 380f)

fun Modifier.bouncySlideIn(
    delayMillis: Int = 0,
    offsetY: Float = 56f,
    offsetX: Float = 0f,
): Modifier = composed {
    val reduceMotion = LocalReduceMotion.current
    var visible by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(Unit) {
        if (!reduceMotion) {
            if (delayMillis > 0) delay(delayMillis.toLong())
            visible = true
        }
    }
    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.62f, stiffness = 340f),
        label = "bouncySlideProgress",
    )
    this.graphicsLayer {
        val inv = 1f - progress
        translationY = offsetY * inv
        translationX = offsetX * inv
        val s = 0.92f + 0.08f * progress
        scaleX = s
        scaleY = s
        alpha = progress.coerceIn(0f, 1f)
    }
}

fun Modifier.bouncyPress(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.93f,
): Modifier = composed {
    val reduceMotion = LocalReduceMotion.current
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.45f, stiffness = 520f),
        label = "bouncyPress",
    )
    this.scale(scale)
}

fun sculpturalShape(seed: Long, compact: Boolean = false): RoundedCornerShape {
    val variant = abs(seed % 3L).toInt()
    val big = if (compact) 24.dp else 30.dp
    val small = 6.dp
    val mid = if (compact) 14.dp else 18.dp
    return when (variant) {
        0 -> RoundedCornerShape(topStart = big, topEnd = small, bottomEnd = big, bottomStart = mid)
        1 -> RoundedCornerShape(topStart = small, topEnd = big, bottomEnd = mid, bottomStart = big)
        else -> RoundedCornerShape(topStart = big, topEnd = mid, bottomEnd = small, bottomStart = big)
    }
}

@Composable
fun NoteGeometryBackdrop(
    seed: Long,
    accent: Color,
    ink: Color,
    theme: NoteTheme = NoteTheme.NONE,
    modifier: Modifier = Modifier,
) {
    if (theme != NoteTheme.NONE) {
        ThemedGraphicBackdrop(theme = theme, accent = accent, ink = ink, modifier = modifier)
        return
    }
    val variant = abs(seed % 4L).toInt()
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val base = minOf(w, h)
        when (variant) {
            0 -> {
                drawCircle(
                    color = accent.copy(alpha = 0.24f),
                    radius = base * 0.48f,
                    center = Offset(w * 0.92f, h * 0.14f),
                )
                drawCircle(
                    color = ink.copy(alpha = 0.10f),
                    radius = base * 0.26f,
                    center = Offset(w * 0.78f, h * 0.08f),
                    style = Stroke(width = 3f),
                )
                drawRoundRect(
                    color = accent.copy(alpha = 0.14f),
                    topLeft = Offset(w * 0.62f, h * 0.80f),
                    size = Size(base * 0.56f, base * 0.16f),
                    cornerRadius = CornerRadius(base * 0.08f, base * 0.08f),
                )
            }
            1 -> {
                rotate(degrees = -18f, pivot = Offset(w * 0.88f, h * 0.24f)) {
                    drawRoundRect(
                        color = accent.copy(alpha = 0.20f),
                        topLeft = Offset(w * 0.64f, h * 0.06f),
                        size = Size(base * 0.62f, base * 0.24f),
                        cornerRadius = CornerRadius(base * 0.12f, base * 0.12f),
                    )
                }
                drawArc(
                    color = ink.copy(alpha = 0.11f),
                    startAngle = 90f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.74f, h * 0.54f),
                    size = Size(base * 0.52f, base * 0.52f),
                    style = Stroke(width = 3.5f),
                )
            }
            2 -> {
                drawCircle(
                    color = accent.copy(alpha = 0.18f),
                    radius = base * 0.42f,
                    center = Offset(w * 0.90f, h * 0.86f),
                )
                drawCircle(
                    color = ink.copy(alpha = 0.09f),
                    radius = base * 0.14f,
                    center = Offset(w * 0.78f, h * 0.16f),
                )
                drawLine(
                    color = ink.copy(alpha = 0.10f),
                    start = Offset(w * 0.66f, 0f),
                    end = Offset(w * 1.0f, h * 0.34f),
                    strokeWidth = 3f,
                )
            }
            else -> {
                drawArc(
                    color = accent.copy(alpha = 0.22f),
                    startAngle = 0f,
                    sweepAngle = 220f,
                    useCenter = true,
                    topLeft = Offset(w * 0.70f, -base * 0.22f),
                    size = Size(base * 0.72f, base * 0.72f),
                )
                drawRoundRect(
                    color = ink.copy(alpha = 0.09f),
                    topLeft = Offset(w * 0.78f, h * 0.68f),
                    size = Size(base * 0.28f, base * 0.28f),
                    cornerRadius = CornerRadius(base * 0.06f, base * 0.06f),
                )
            }
        }
    }
}

@Composable
fun RatioBar(
    active: Int,
    checked: Int,
    activeColor: Color,
    checkedColor: Color,
    trackColor: Color,
    height: Dp = 6.dp,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    val total = (active + checked).coerceAtLeast(1)
    val targetActive = active.toFloat() / total.toFloat()
    val targetChecked = checked.toFloat() / total.toFloat()
    val activeFraction by animateFloatAsState(
        targetValue = targetActive,
        animationSpec = noteItBounceSpring(reduceMotion),
        label = "ratioActive",
    )
    val checkedFraction by animateFloatAsState(
        targetValue = targetChecked,
        animationSpec = noteItBounceSpring(reduceMotion),
        label = "ratioChecked",
    )
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape),
    ) {
        drawRoundRect(color = trackColor, cornerRadius = CornerRadius(size.height / 2f))
        if (active + checked == 0) return@Canvas
        val gap = if (active > 0 && checked > 0) 6f else 0f
        val activeW = ((size.width - gap) * activeFraction).coerceAtLeast(if (active > 0) 8f else 0f)
        val checkedW = ((size.width - activeW - gap) * (if (checkedFraction > 0f) 1f else 0f)).coerceAtLeast(0f)
        if (active > 0) {
            drawRoundRect(
                color = activeColor,
                size = Size(activeW, size.height),
                cornerRadius = CornerRadius(size.height / 2f),
            )
        }
        if (checked > 0 && checkedFraction > 0f && checkedW > 0f) {
            drawRoundRect(
                color = checkedColor,
                topLeft = Offset(activeW + gap, 0f),
                size = Size(checkedW, size.height),
                cornerRadius = CornerRadius(size.height / 2f),
            )
        }
    }
}

@Composable
fun OrbToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    contentDesc: String,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    uncheckedStroke: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    checkColor: Color = MaterialTheme.colorScheme.onPrimary,
    style: CheckboxStyle = LocalCheckboxStyle.current,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    val haptics = LocalHapticFeedback.current
    val fill by animateColorAsState(
        targetValue = if (checked) activeColor else Color.Transparent,
        animationSpec = tween(if (reduceMotion) 0 else 160),
        label = "orbFill",
    )
    var popBurst by remember { mutableStateOf(false) }
    LaunchedEffect(checked) {
        if (!reduceMotion && checked) {
            popBurst = true
            delay(130)
            popBurst = false
        }
    }
    val scale by animateFloatAsState(
        targetValue = if (popBurst) 1.22f else 1f,
        animationSpec = if (reduceMotion) snap() else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "orbScale",
    )
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .toggleable(
                value = checked,
                role = Role.Checkbox,
                onValueChange = { next ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckedChange(next)
                },
            )
            .semantics { contentDescription = contentDesc },
        contentAlignment = Alignment.Center,
    ) {
        CheckboxGlyph(
            style = style,
            checked = checked,
            fill = fill,
            activeColor = activeColor,
            uncheckedStroke = uncheckedStroke,
            checkColor = checkColor,
            glyphSize = 22.dp,
            modifier = Modifier.scale(scale),
        )
    }
}

@Composable
fun CheckboxGlyph(
    style: CheckboxStyle,
    checked: Boolean,
    fill: Color,
    activeColor: Color,
    uncheckedStroke: Color,
    checkColor: Color,
    glyphSize: Dp = 20.dp,
    modifier: Modifier = Modifier,
) {
    when (style) {
        CheckboxStyle.CIRCLE, CheckboxStyle.SQUARE, CheckboxStyle.DIAMOND -> {
            val shape = when (style) {
                CheckboxStyle.CIRCLE -> CircleShape
                CheckboxStyle.SQUARE -> RoundedCornerShape(glyphSize * 0.28f)
                CheckboxStyle.DIAMOND -> RoundedCornerShape(glyphSize * 0.20f)
            }
            val boxSize = if (style == CheckboxStyle.DIAMOND) glyphSize * 0.80f else glyphSize
            Box(
                modifier = modifier
                    .size(boxSize)
                    .then(if (style == CheckboxStyle.DIAMOND) Modifier.rotate(45f) else Modifier)
                    .clip(shape)
                    .background(fill)
                    .border(
                        width = if (checked) 0.dp else 1.8.dp,
                        color = if (checked) Color.Transparent else uncheckedStroke.copy(alpha = 0.80f),
                        shape = shape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (checked) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = checkColor,
                        modifier = Modifier
                            .size(glyphSize * 0.62f)
                            .then(if (style == CheckboxStyle.DIAMOND) Modifier.rotate(-45f) else Modifier),
                    )
                }
            }
        }
        CheckboxStyle.STAR -> {
            Icon(
                imageVector = if (checked) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                contentDescription = null,
                tint = if (checked) activeColor else uncheckedStroke.copy(alpha = 0.85f),
                modifier = modifier.size(glyphSize + 2.dp),
            )
        }
        CheckboxStyle.HEART -> {
            Icon(
                imageVector = if (checked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = null,
                tint = if (checked) activeColor else uncheckedStroke.copy(alpha = 0.85f),
                modifier = modifier.size(glyphSize + 1.dp),
            )
        }
        CheckboxStyle.ANIMALS -> {
            Box(
                modifier = modifier
                    .size(glyphSize + 2.dp)
                    .clip(CircleShape)
                    .background(if (checked) activeColor else Color.Transparent)
                    .border(
                        width = if (checked) 0.dp else 1.4.dp,
                        color = if (checked) Color.Transparent else uncheckedStroke.copy(alpha = 0.45f),
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (checked) Icons.Rounded.Pets else Icons.Outlined.Pets,
                    contentDescription = null,
                    tint = if (checked) checkColor else uncheckedStroke.copy(alpha = 0.85f),
                    modifier = Modifier.size(glyphSize * 0.66f),
                )
            }
        }
    }
}

@Composable
fun ThemedGraphicBackdrop(
    theme: NoteTheme,
    accent: Color,
    ink: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val base = minOf(w, h)
        when (theme) {
            NoteTheme.NONE -> Unit
            NoteTheme.GROCERIES -> {
                drawArc(
                    color = accent.copy(alpha = 0.24f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(w * 0.56f, h * 0.62f),
                    size = Size(base * 0.76f, base * 0.76f),
                )
                drawArc(
                    color = ink.copy(alpha = 0.12f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.62f, h * 0.68f),
                    size = Size(base * 0.64f, base * 0.64f),
                    style = Stroke(width = 3f),
                )
                for (i in 0..2) {
                    drawCircle(
                        color = accent.copy(alpha = 0.18f + i * 0.05f),
                        radius = base * (0.10f - i * 0.02f),
                        center = Offset(w * (0.76f + i * 0.08f), h * (0.16f + i * 0.10f)),
                    )
                }
                drawRoundRect(
                    color = ink.copy(alpha = 0.08f),
                    topLeft = Offset(w * 0.68f, h * 0.44f),
                    size = Size(base * 0.40f, base * 0.08f),
                    cornerRadius = CornerRadius(base * 0.04f),
                )
            }
            NoteTheme.TRAVEL -> {
                drawCircle(
                    color = accent.copy(alpha = 0.26f),
                    radius = base * 0.24f,
                    center = Offset(w * 0.80f, h * 0.22f),
                )
                val ridge1 = Path().apply {
                    moveTo(w * 0.28f, h)
                    lineTo(w * 0.58f, h * 0.56f)
                    lineTo(w * 0.84f, h * 0.82f)
                    lineTo(w * 1.0f, h * 0.62f)
                    lineTo(w, h)
                    close()
                }
                drawPath(ridge1, color = accent.copy(alpha = 0.16f))
                val ridge2 = Path().apply {
                    moveTo(w * 0.46f, h)
                    lineTo(w * 0.78f, h * 0.60f)
                    lineTo(w, h * 0.86f)
                    lineTo(w, h)
                    close()
                }
                drawPath(ridge2, color = ink.copy(alpha = 0.09f))
                drawArc(
                    color = ink.copy(alpha = 0.22f),
                    startAngle = 200f,
                    sweepAngle = 115f,
                    useCenter = false,
                    topLeft = Offset(w * 0.18f, h * 0.06f),
                    size = Size(w * 0.72f, h * 0.68f),
                    style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))),
                )
            }
            NoteTheme.MUSIC -> {
                drawCircle(
                    color = ink.copy(alpha = 0.08f),
                    radius = base * 0.46f,
                    center = Offset(w * 0.90f, h * 0.28f),
                )
                drawCircle(
                    color = accent.copy(alpha = 0.20f),
                    radius = base * 0.30f,
                    center = Offset(w * 0.90f, h * 0.28f),
                    style = Stroke(width = 3f),
                )
                drawCircle(
                    color = accent.copy(alpha = 0.30f),
                    radius = base * 0.12f,
                    center = Offset(w * 0.90f, h * 0.28f),
                )
                val barHeights = listOf(0.18f, 0.34f, 0.24f, 0.42f, 0.28f)
                barHeights.forEachIndexed { idx, frac ->
                    val bx = w * (0.60f + idx * 0.075f)
                    val bh = h * frac
                    drawRoundRect(
                        color = accent.copy(alpha = 0.22f),
                        topLeft = Offset(bx, h - bh - 12f),
                        size = Size(14f, bh),
                        cornerRadius = CornerRadius(7f),
                    )
                }
            }
            NoteTheme.PLACES -> {
                val center = Offset(w * 0.80f, h * 0.56f)
                for (i in 1..4) {
                    drawCircle(
                        color = if (i == 1) accent.copy(alpha = 0.24f) else ink.copy(alpha = 0.10f),
                        radius = base * (0.14f * i),
                        center = center,
                        style = if (i == 1) Stroke(width = 0f) else Stroke(width = 2.5f),
                    )
                }
                drawCircle(color = accent.copy(alpha = 0.28f), radius = base * 0.11f, center = center)
                drawLine(color = ink.copy(alpha = 0.09f), start = Offset(w * 0.50f, center.y), end = Offset(w, center.y), strokeWidth = 2f)
                drawLine(color = ink.copy(alpha = 0.09f), start = Offset(center.x, 0f), end = Offset(center.x, h), strokeWidth = 2f)
            }
            NoteTheme.CELEBRATION -> {
                val spots = listOf(
                    Offset(0.70f, 0.18f) to 18f,
                    Offset(0.88f, 0.12f) to 10f,
                    Offset(0.82f, 0.42f) to 24f,
                    Offset(0.68f, 0.72f) to 14f,
                    Offset(0.92f, 0.78f) to 20f,
                )
                spots.forEachIndexed { idx, (rel, r) ->
                    if (idx % 2 == 0) {
                        drawCircle(
                            color = accent.copy(alpha = 0.26f),
                            radius = r,
                            center = Offset(w * rel.x, h * rel.y),
                        )
                    } else {
                        rotate(degrees = 32f, pivot = Offset(w * rel.x, h * rel.y)) {
                            drawRoundRect(
                                color = ink.copy(alpha = 0.14f),
                                topLeft = Offset(w * rel.x - r, h * rel.y - r * 0.45f),
                                size = Size(r * 2f, r * 0.9f),
                                cornerRadius = CornerRadius(r * 0.3f),
                            )
                        }
                    }
                }
                rotate(degrees = -28f, pivot = Offset(w * 0.80f, h * 0.58f)) {
                    drawRoundRect(
                        color = accent.copy(alpha = 0.18f),
                        topLeft = Offset(w * 0.62f, h * 0.52f),
                        size = Size(base * 0.52f, 18f),
                        cornerRadius = CornerRadius(9f),
                    )
                }
            }
            NoteTheme.COOKING -> {
                val plate = Offset(w * 0.86f, h * 0.70f)
                drawCircle(color = accent.copy(alpha = 0.18f), radius = base * 0.44f, center = plate)
                drawCircle(color = ink.copy(alpha = 0.10f), radius = base * 0.31f, center = plate, style = Stroke(width = 3f))
                for (i in 0..2) {
                    val sx = w * (0.68f + i * 0.08f)
                    val steam = Path().apply {
                        moveTo(sx, h * 0.48f)
                        cubicTo(sx - 18f, h * 0.36f, sx + 18f, h * 0.24f, sx, h * 0.12f)
                    }
                    drawPath(steam, color = accent.copy(alpha = 0.24f), style = Stroke(width = 4f))
                }
            }
        }
    }
}

@Composable
fun MastheadSculpture(
    primary: Color,
    secondary: Color,
    tertiary: Color,
    ink: Color,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    val drift = if (reduceMotion) {
        0f
    } else {
        val infinite = rememberInfiniteTransition(label = "mastheadDrift")
        val value by infinite.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "driftValue",
        )
        value
    }
    Canvas(modifier = modifier.size(width = 72.dp, height = 46.dp)) {
        drawCircle(
            color = primary,
            radius = 16.dp.toPx(),
            center = Offset(52.dp.toPx() + drift * 2.5.dp.toPx(), 18.dp.toPx() - drift * 2.dp.toPx()),
        )
        drawRoundRect(
            color = secondary,
            topLeft = Offset(10.dp.toPx() - drift * 2.dp.toPx(), 18.dp.toPx() + drift * 1.5.dp.toPx()),
            size = Size(38.dp.toPx(), 18.dp.toPx()),
            cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx()),
        )
        drawCircle(
            color = ink,
            radius = 6.dp.toPx(),
            center = Offset(14.dp.toPx() + drift * 1.5.dp.toPx(), 12.dp.toPx() - drift * 2.5.dp.toPx()),
        )
        drawArc(
            color = tertiary,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(38.dp.toPx() + drift * 1.5.dp.toPx(), 24.dp.toPx()),
            size = Size(24.dp.toPx(), 24.dp.toPx()),
        )
    }
}
