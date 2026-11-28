@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.apkscode.neonplay.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.apkscode.neonplay.data.MediaEntry
import com.apkscode.neonplay.data.MediaRepository
import com.apkscode.neonplay.ui.theme.LocalCyber
import com.apkscode.neonplay.ui.theme.Neon
import com.apkscode.neonplay.ui.theme.UiAnimation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin

@Composable
private fun interactionFeedback(
    source: MutableInteractionSource,
    animation: UiAnimation,
    durationMs: Int,
): Modifier {
    val pressed by source.collectIsPressedAsState()
    val targetScale = if (!pressed) {
        1f
    } else {
        when (animation) {
            UiAnimation.NONE -> 1f
            UiAnimation.FADE -> 0.985f
            UiAnimation.SLIDE -> 0.97f
            UiAnimation.ZOOM -> 0.92f
            UiAnimation.GLITCH -> 0.94f
        }
    }
    val targetAlpha = if (!pressed) {
        1f
    } else {
        when (animation) {
            UiAnimation.NONE -> 1f
            UiAnimation.FADE -> 0.72f
            UiAnimation.SLIDE -> 0.84f
            UiAnimation.ZOOM -> 0.9f
            UiAnimation.GLITCH -> 0.78f
        }
    }
    val duration = (durationMs.coerceIn(80, 250) * 0.55f).toInt().coerceIn(60, 140)
    val spec = tween<Float>(durationMillis = duration, easing = FastOutSlowInEasing)
    val scale by animateFloatAsState(targetValue = targetScale, animationSpec = spec, label = "pulso")
    val alpha by animateFloatAsState(targetValue = targetAlpha, animationSpec = spec, label = "opacidad")
    return Modifier.graphicsLayer(scaleX = scale, scaleY = scale, alpha = alpha)
}

private fun dialogEnterTransition(animation: UiAnimation, durationMs: Int): EnterTransition {
    val duration = durationMs.coerceIn(80, 250)
    return when (animation) {
        UiAnimation.NONE -> fadeIn(animationSpec = tween(0))
        UiAnimation.FADE -> fadeIn(animationSpec = tween(duration / 2))
        UiAnimation.SLIDE -> fadeIn(animationSpec = tween(duration / 2)) + slideInVertically(
            tween<IntOffset>(durationMillis = duration, easing = FastOutSlowInEasing),
            { it / 8 },
        )
        UiAnimation.ZOOM -> fadeIn(animationSpec = tween(duration / 2)) + scaleIn(
            initialScale = 0.88f,
            animationSpec = tween(duration, easing = FastOutSlowInEasing),
        )
        UiAnimation.GLITCH -> fadeIn(animationSpec = keyframes<Float> {
            durationMillis = duration
            0f at 0
            0.75f at (duration * 0.2f).toInt()
            0.3f at (duration * 0.4f).toInt()
            1f at duration
        }) + scaleIn(initialScale = 0.93f, animationSpec = tween(duration / 2))
    }
}

@Composable
fun CyberBackdrop(
    modifier: Modifier = Modifier,
    showGrid: Boolean = true,
    showScanlines: Boolean = true,
    showGlow: Boolean = true,
) {
    val palette = LocalCyber.current
    val accent = palette.accent
    val accent2 = palette.accent2
    val colors = Neon
    val transition = rememberInfiniteTransition(label = "backdrop")
    val scan by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "scan",
    )
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse",
    )
    androidx.compose.foundation.Canvas(modifier.fillMaxSize()) {
        drawRect(
            Brush.verticalGradient(
                listOf(colors.BgDeep, colors.Bg, colors.Surface, colors.BgDeep),
            ),
        )
        if (showGlow) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(size.width * 0.12f, size.height * 0.08f),
                    radius = size.width * 0.75f,
                ),
                radius = size.width * 0.75f,
                center = Offset(size.width * 0.12f, size.height * 0.08f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent2.copy(alpha = 0.13f), Color.Transparent),
                    center = Offset(size.width * 0.95f, size.height * 0.4f),
                    radius = size.width * 0.7f,
                ),
                radius = size.width * 0.7f,
                center = Offset(size.width * 0.95f, size.height * 0.4f),
            )
        }
        if (showGrid) {
            val horizon = size.height * 0.58f
            val vanish = Offset(size.width / 2f, horizon)
            val gridColor = accent.copy(alpha = 0.10f + pulse * 0.04f)
            for (i in -10..10) {
                val bottomX = size.width / 2f + i * size.width / 9f
                drawLine(
                    color = gridColor,
                    start = vanish,
                    end = Offset(bottomX, size.height),
                    strokeWidth = 1.2f,
                )
            }
            var step = 4f
            var y = horizon
            while (y < size.height) {
                y += step
                step *= 1.32f
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f,
                )
            }
            drawLine(
                color = accent2.copy(alpha = 0.28f),
                start = Offset(0f, horizon),
                end = Offset(size.width, horizon),
                strokeWidth = 1.6f,
            )
        }
        if (showScanlines) {
            val step = 5f
            var y = 0f
            while (y < size.height) {
                drawLine(
                    color = colors.Dim2.copy(alpha = 0.16f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f,
                )
                y += step
            }
            val scanY = size.height * scan
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        accent.copy(alpha = 0.045f),
                        accent.copy(alpha = 0.10f),
                        accent.copy(alpha = 0.045f),
                        Color.Transparent,
                    ),
                    startY = scanY - 120f,
                    endY = scanY + 120f,
                ),
                topLeft = Offset(0f, scanY - 120f),
                size = Size(size.width, 240f),
            )
        }
        val glitchY = size.height * ((scan * 3.7f) % 1f)
        drawRect(
            color = accent2.copy(alpha = 0.10f),
            topLeft = Offset(size.width * 0.1f, glitchY),
            size = Size(size.width * 0.8f, 1.5f),
        )
    }
}

@Composable
fun GlitchText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.displayLarge,
    color: Color = Neon.Text,
) {
    val palette = LocalCyber.current
    Box(modifier) {
        Text(
            text = text,
            style = style,
            color = palette.accent2.copy(alpha = 0.55f),
            modifier = Modifier.padding(start = 1.5.dp),
        )
        Text(
            text = text,
            style = style,
            color = palette.accent.copy(alpha = 0.55f),
            modifier = Modifier.padding(end = 1.5.dp),
        )
        Text(text = text, style = style, color = color)
    }
}

@Composable
fun NeonPanel(
    modifier: Modifier = Modifier,
    accent: Color = LocalCyber.current.accent,
    corner: Dp = 16.dp,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(corner)
    val accent2 = LocalCyber.current.accent2
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        Neon.Surface.copy(alpha = 0.92f),
                        Neon.Surface2.copy(alpha = 0.82f),
                        Neon.Surface.copy(alpha = 0.92f),
                    ),
                ),
            )
            .drawBehind {
                val radius = corner.toPx()
                drawRoundRect(
                    color = accent.copy(alpha = 0.10f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius),
                    style = Stroke(width = 7f),
                )
                drawRoundRect(
                    brush = Brush.linearGradient(
                        listOf(
                            accent.copy(alpha = 0.65f),
                            accent.copy(alpha = 0.10f),
                            accent2.copy(alpha = 0.45f),
                        ),
                    ),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius),
                    style = Stroke(width = 1.4f),
                )
            },
    ) {
        content()
    }
}

@Composable
fun NeonButton(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accent: Color = LocalCyber.current.accent,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val palette = LocalCyber.current
    val interaction = remember { MutableInteractionSource() }
    val feedback = interactionFeedback(interaction, palette.animation, palette.animDurationMs)
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .then(feedback)
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        accent.copy(alpha = if (enabled) 0.20f else 0.05f),
                        palette.accent2.copy(alpha = if (enabled) 0.18f else 0.05f),
                    ),
                ),
            )
            .border(
                1.2.dp,
                Brush.horizontalGradient(
                    listOf(
                        accent.copy(alpha = if (enabled) 0.9f else 0.25f),
                        palette.accent2.copy(alpha = if (enabled) 0.8f else 0.25f),
                    ),
                ),
                shape,
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            )
            .padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (enabled) accent else Neon.Dim2,
                modifier = Modifier.size(17.dp),
            )
            Spacer(Modifier.width(9.dp))
        }
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) Neon.Text else Neon.Dim2,
        )
    }
}

@Composable
fun NeonIconButton(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    tint: Color = LocalCyber.current.accent,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    val palette = LocalCyber.current
    val interaction = remember { MutableInteractionSource() }
    val feedback = interactionFeedback(interaction, palette.animation, palette.animDurationMs)
    Box(
        modifier = modifier
            .then(feedback)
            .size(size)
            .clip(CircleShape)
            .background(if (selected) tint.copy(alpha = 0.18f) else Neon.Surface2.copy(alpha = 0.65f))
            .border(1.dp, tint.copy(alpha = if (selected) 0.95f else 0.35f), CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(size * 0.48f))
    }
}

@Composable
fun CyberChip(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    accent: Color = LocalCyber.current.accent,
    leading: ImageVector? = null,
    onClick: () -> Unit,
) {
    val palette = LocalCyber.current
    val interaction = remember { MutableInteractionSource() }
    val feedback = interactionFeedback(interaction, palette.animation, palette.animDurationMs)
    Row(
        modifier = modifier
            .then(feedback)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) accent.copy(alpha = 0.18f) else Neon.Surface.copy(alpha = 0.55f))
            .border(
                1.dp,
                if (selected) accent else Neon.Dim2.copy(alpha = 0.45f),
                RoundedCornerShape(9.dp),
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 11.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            Icon(
                leading,
                contentDescription = null,
                tint = if (selected) accent else Neon.Dim,
                modifier = Modifier.size(13.dp),
            )
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) accent else Neon.Dim,
        )
    }
}

@Composable
fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    accent: Color = LocalCyber.current.accent,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(width = 3.dp, height = 14.dp)
                .background(accent),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            color = Neon.Dim,
            modifier = Modifier.weight(1f),
        )
        trailing?.invoke()
    }
}

@Composable
fun NeonSeekBar(
    positionMs: Long,
    durationMs: Long,
    bufferedMs: Long,
    modifier: Modifier = Modifier,
    accent: Color = LocalCyber.current.accent,
    accent2: Color = LocalCyber.current.accent2,
    enabled: Boolean = true,
    onSeek: (Long) -> Unit,
) {
    val colors = Neon
    val duration = max(durationMs, 1L)
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    val fraction = if (dragging) dragFraction else (positionMs.toFloat() / duration).coerceIn(0f, 1f)
    val bufferedFraction = (bufferedMs.toFloat() / duration).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .height(38.dp)
            .fillMaxWidth()
            .pointerInput(duration, enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    onSeek((offset.x / size.width.toFloat() * duration).toLong())
                }
            }
            .pointerInput(duration, enabled) {
                if (!enabled) return@pointerInput
                detectDragGestures(
                    onDragStart = { offset ->
                        dragging = true
                        dragFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        dragFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        dragging = false
                        onSeek((dragFraction * duration).toLong())
                    },
                    onDragCancel = { dragging = false },
                )
            },
    ) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val centerY = size.height / 2f
            val trackLeft = 6f
            val trackRight = size.width - 6f
            val trackWidth = trackRight - trackLeft
            drawLine(
                color = colors.Surface3,
                start = Offset(trackLeft, centerY),
                end = Offset(trackRight, centerY),
                strokeWidth = 6f,
                cap = StrokeCap.Round,
            )
            if (bufferedFraction > 0f) {
                drawLine(
                    color = colors.Dim2.copy(alpha = 0.85f),
                    start = Offset(trackLeft, centerY),
                    end = Offset(trackLeft + trackWidth * bufferedFraction, centerY),
                    strokeWidth = 6f,
                    cap = StrokeCap.Round,
                )
            }
            val x = trackLeft + trackWidth * fraction
            drawLine(
                brush = Brush.horizontalGradient(listOf(accent, accent2)),
                start = Offset(trackLeft, centerY),
                end = Offset(x.coerceAtLeast(trackLeft + 1f), centerY),
                strokeWidth = 6f,
                cap = StrokeCap.Round,
            )
            drawCircle(accent.copy(alpha = 0.18f), radius = 15f, center = Offset(x, centerY))
            drawCircle(accent.copy(alpha = 0.28f), radius = 10f, center = Offset(x, centerY))
            drawCircle(colors.Text, radius = 5.5f, center = Offset(x, centerY))
            drawCircle(accent2, radius = 2.5f, center = Offset(x, centerY))
        }
    }
}

@Composable
fun CyberSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    accent: Color = LocalCyber.current.accent,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    Slider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        valueRange = valueRange,
        steps = steps,
        onValueChangeFinished = onValueChangeFinished,
        colors = SliderDefaults.colors(
            thumbColor = accent,
            activeTrackColor = accent,
            inactiveTrackColor = Neon.Surface3,
            activeTickColor = accent.copy(alpha = 0.4f),
            inactiveTickColor = Neon.Dim2,
        ),
    )
}

@Composable
fun MediaThumb(
    entry: MediaEntry,
    modifier: Modifier = Modifier,
    accent: Color = LocalCyber.current.accent,
    contentScale: androidx.compose.ui.layout.ContentScale = androidx.compose.ui.layout.ContentScale.Crop,
    showFrame: Boolean = true,
    corner: Dp = 10.dp,
    overlay: Boolean = true,
    showPlayBadge: Boolean = false,
) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = null, entry.key) {
        value = withContext(Dispatchers.IO) {
            MediaRepository.loadThumbnail(context, entry, 512)
        }
    }
    val shape = RoundedCornerShape(corner)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(Neon.Surface2, Neon.Surface3, Neon.Surface),
                ),
            )
            .then(
                if (showFrame) {
                    Modifier.border(
                        1.dp,
                        Brush.linearGradient(
                            listOf(accent.copy(alpha = 0.55f), accent.copy(alpha = 0.08f)),
                        ),
                        shape,
                    )
                } else Modifier,
            ),
        contentAlignment = Alignment.Center,
    ) {
        val image = bitmap
        if (image != null) {
            Image(
                bitmap = image.asImageBitmap(),
                contentDescription = entry.title,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = if (entry.isVideo) Icons.Rounded.Movie else Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = accent.copy(alpha = 0.5f),
                modifier = Modifier.size(32.dp),
            )
        }
        if (overlay) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.55f)),
                        ),
                    ),
            )
        }
        if (entry.isVideo && showPlayBadge && image != null) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .border(1.dp, accent.copy(alpha = 0.75f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}

@Composable
fun NeonVisualizer(
    active: Boolean,
    modifier: Modifier = Modifier,
    bars: Int = 44,
    accent: Color = LocalCyber.current.accent,
    accent2: Color = LocalCyber.current.accent2,
) {
    val transition = rememberInfiniteTransition(label = "viz")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
        label = "phase",
    )
    androidx.compose.foundation.Canvas(modifier) {
        val gap = size.width / bars
        val barWidth = gap * 0.55f
        for (i in 0 until bars) {
            val center = bars / 2f
            val dist = abs(i - center) / center
            val wobble = sin(phase * (1.1f + i * 0.07f) + i * 0.55f)
            val wobble2 = sin(phase * 2.3f - i * 0.31f)
            val level = ((wobble * 0.5f + 0.5f) * 0.65f + (wobble2 * 0.5f + 0.5f) * 0.35f)
            val envelope = (1f - dist * 0.65f).coerceIn(0.15f, 1f)
            val h = size.height * (0.06f + level * envelope * (if (active) 0.94f else 0.18f))
            val x = i * gap + (gap - barWidth) / 2f
            val color = if (i % 2 == 0) accent else accent2
            drawRoundRect(
                color = color.copy(alpha = 0.18f),
                topLeft = Offset(x - 2f, size.height - h - 2f),
                size = Size(barWidth + 4f, h + 4f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth / 2f),
            )
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(color, color.copy(alpha = 0.35f)),
                    startY = size.height - h,
                    endY = size.height,
                ),
                topLeft = Offset(x, size.height - h),
                size = Size(barWidth, h),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth / 2f),
            )
        }
    }
}

@Composable
fun CyberDialog(
    title: String,
    onDismiss: () -> Unit,
    accent: Color = LocalCyber.current.accent,
    content: @Composable () -> Unit,
) {
    val palette = LocalCyber.current
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.66f))
                .clickable(onClick = onDismiss)
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedVisibility(
                visible = visible,
                modifier = Modifier.fillMaxWidth(),
                enter = dialogEnterTransition(palette.animation, palette.animDurationMs),
                exit = fadeOut(animationSpec = tween(80)),
            ) {
                NeonPanel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = false, onClick = {}),
                    accent = accent,
                ) {
                    Column(Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(width = 3.dp, height = 18.dp)
                                    .background(accent),
                            )
                            Spacer(Modifier.width(9.dp))
                            Text(
                                text = title.uppercase(),
                                style = MaterialTheme.typography.titleLarge,
                                color = Neon.Text,
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        content()
                    }
                }
            }
        }
    }
}

@Composable
fun MiniProgressBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    accent: Color = LocalCyber.current.accent,
    accent2: Color = LocalCyber.current.accent2,
) {
    Box(
        modifier = modifier
            .height(2.dp)
            .fillMaxWidth()
            .background(Neon.Surface3),
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .background(Brush.horizontalGradient(listOf(accent, accent2))),
        )
    }
}

@Composable
fun CyberTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    accent: Color = LocalCyber.current.accent,
    actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            NeonIconButton(
                icon = Icons.Rounded.ArrowBack,
                contentDescription = "Atrás",
                tint = accent,
                size = 38.dp,
                onClick = onBack,
            )
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.titleLarge,
                color = Neon.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        actions()
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    accent: Color = LocalCyber.current.accent,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 44.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.08f))
                .border(1.dp, accent.copy(alpha = 0.35f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(36.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.titleMedium,
            color = Neon.Text,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = Neon.Dim,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun CyberBadge(
    text: String,
    modifier: Modifier = Modifier,
    accent: Color = LocalCyber.current.accent,
) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = accent,
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(Neon.Surface2.copy(alpha = 0.85f))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(5.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp),
    )
}

@Composable
fun WarningBanner(text: String, modifier: Modifier = Modifier, onDismiss: (() -> Unit)? = null) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Neon.Danger.copy(alpha = 0.12f))
            .border(1.dp, Neon.Danger.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = Neon.Danger,
            modifier = Modifier.weight(1f),
        )
        if (onDismiss != null) {
            Text(
                text = "OK",
                style = MaterialTheme.typography.labelMedium,
                color = Neon.Danger,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
    }
}
