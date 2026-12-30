package com.bilal.woodworks.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.ui.theme.GlassVariant
import com.bilal.woodworks.ui.theme.LocalGlassStyle
import com.bilal.woodworks.ui.theme.glassSurface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Shared spring specs embodying Material 3 Expressive motion physics:
 * energetic bounce for spatial morphs and crisp damped settling for color/alpha.
 */
object ExpressiveMotion {
    fun <T> spatialSpring() = spring<T>(
        dampingRatio = 0.68f,
        stiffness = Spring.StiffnessMediumLow
    )

    fun <T> effectsSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )
}

/**
 * Material 3 Expressive-style morphing polygon/blob loading indicator.
 * Smoothly rotates and morphs between soft rounded scalloped lobes inside a tonal container pill.
 */
@Composable
fun ExpressiveLoadingIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    contained: Boolean = false,
    color: Color = MaterialTheme.colorScheme.primary,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
) {
    val infinite = rememberInfiniteTransition(label = "expressive_loader")
    val rotationDeg by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "loader_rot"
    )
    val morphPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "loader_morph"
    )

    val boxModifier = if (contained) {
        modifier
            .size(size)
            .clip(RoundedCornerShape(50))
            .background(containerColor)
    } else {
        modifier.size(size)
    }

    Box(contentAlignment = Alignment.Center, modifier = boxModifier) {
        Canvas(modifier = Modifier.size(if (contained) size * 0.68f else size)) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val baseR = minOf(cx, cy) * 0.74f
            val lobes = 7
            val amp = baseR * (0.14f + 0.08f * sin(morphPhase))
            val steps = 72
            val path = Path()
            for (i in 0..steps) {
                val theta = (i.toFloat() / steps) * (2f * PI.toFloat())
                val r = baseR + amp * cos(lobes * theta + morphPhase * 0.5f)
                val x = cx + r * cos(theta)
                val y = cy + r * sin(theta)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            rotate(degrees = rotationDeg, pivot = Offset(cx, cy)) {
                drawPath(path = path, color = color)
            }
        }
    }
}

/**
 * Material 3 Expressive-style wavy linear progress indicator.
 * Works both deterministically (smooth animated progress) and indeterminately (flowing wave).
 */
@Composable
fun ExpressiveWavyLinearProgress(
    progress: Float? = null,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
    strokeWidth: Dp = 4.dp,
    waveAmplitude: Dp = 2.6.dp,
    wavelength: Dp = 22.dp
) {
    val infinite = rememberInfiniteTransition(label = "expressive_wave")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val smoothProgress by animateFloatAsState(
        targetValue = (progress ?: 0f).coerceIn(0f, 1f),
        animationSpec = ExpressiveMotion.spatialSpring(),
        label = "wave_progress"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(waveAmplitude * 2 + strokeWidth + 2.dp)
    ) {
        val w = size.width
        val cy = size.height / 2f
        val strokePx = strokeWidth.toPx()
        val ampPx = waveAmplitude.toPx()
        val wlPx = wavelength.toPx().coerceAtLeast(8f)
        val halfStroke = strokePx / 2f
        val usableStart = halfStroke
        val usableEnd = (w - halfStroke).coerceAtLeast(usableStart)
        val usableLen = usableEnd - usableStart
        if (usableLen <= 1f) return@Canvas

        // Flat rounded track behind or after active wavy segment
        val activeStart: Float
        val activeEnd: Float
        if (progress == null) {
            val sweep = ((sin(phase * 0.5f) * 0.16f) + 0.42f).coerceIn(0.24f, 0.58f)
            val normPos = (phase / (2f * PI.toFloat()))
            val center = usableStart + usableLen * normPos
            activeStart = (center - usableLen * sweep * 0.5f).coerceIn(usableStart, usableEnd)
            activeEnd = (center + usableLen * sweep * 0.5f).coerceIn(activeStart, usableEnd)
            drawLine(
                color = trackColor,
                start = Offset(usableStart, cy),
                end = Offset(usableEnd, cy),
                strokeWidth = strokePx * 0.85f,
                cap = StrokeCap.Round
            )
        } else {
            activeStart = usableStart
            activeEnd = usableStart + usableLen * smoothProgress
            if (activeEnd < usableEnd - 1f) {
                drawLine(
                    color = trackColor,
                    start = Offset((activeEnd + strokePx).coerceAtMost(usableEnd), cy),
                    end = Offset(usableEnd, cy),
                    strokeWidth = strokePx * 0.85f,
                    cap = StrokeCap.Round
                )
            }
        }

        if (activeEnd - activeStart > 2f) {
            val path = Path()
            val stepPx = 3f
            var x = activeStart
            var first = true
            while (x <= activeEnd) {
                val y = cy + ampPx * sin(((x - usableStart) / wlPx) * (2f * PI.toFloat()) - phase * 2f)
                if (first) {
                    path.moveTo(x, y)
                    first = false
                } else {
                    path.lineTo(x, y)
                }
                x += stepPx
            }
            val endY = cy + ampPx * sin(((activeEnd - usableStart) / wlPx) * (2f * PI.toFloat()) - phase * 2f)
            path.lineTo(activeEnd, endY)

            drawPath(
                path = path,
                color = color,
                style = Stroke(
                    width = strokePx,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}

/**
 * Material 3 Expressive connected button group with spring-animated corner morphing:
 * unselected segments use tighter inner corners while the active segment morphs into a bold pill.
 */
data class ExpressiveSegment<T>(
    val value: T,
    val label: String,
    val testTag: String? = null
)

@Composable
fun <T> ExpressiveConnectedButtonGroup(
    items: List<ExpressiveSegment<T>>,
    selectedValue: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    minHeight: Dp = 48.dp
) {
    val containerShape = RoundedCornerShape(24.dp)
    androidx.compose.material3.Surface(
        shape = containerShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)),
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = minHeight.coerceAtLeast(48.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, item ->
                androidx.compose.runtime.key(item.value) {
                    val selected = item.value == selectedValue
                    val isFirst = index == 0
                    val isLast = index == items.lastIndex

                    val bgColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                        },
                        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                        label = "seg_bg_$index"
                    )
                    val textColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                        label = "seg_fg_$index"
                    )
                    val borderColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        },
                        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                        label = "seg_border_$index"
                    )

                    val segShape = RoundedCornerShape(
                        topStart = if (isFirst || selected) 20.dp else 10.dp,
                        bottomStart = if (isFirst || selected) 20.dp else 10.dp,
                        topEnd = if (isLast || selected) 20.dp else 10.dp,
                        bottomEnd = if (isLast || selected) 20.dp else 10.dp
                    )

                    androidx.compose.material3.Surface(
                        onClick = { onSelect(item.value) },
                        shape = segShape,
                        color = bgColor,
                        contentColor = textColor,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .then(if (item.testTag != null) Modifier.testTag(item.testTag) else Modifier)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                color = textColor,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Material 3 Expressive pill button with tactile spring scale-down and corner-morph press physics.
 */
@Composable
fun ExpressiveMorphButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    restingCorner: Dp = 24.dp,
    pressedCorner: Dp = 12.dp,
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = if (pressed) pressedCorner else restingCorner,
        animationSpec = ExpressiveMotion.spatialSpring(),
        label = "exp_btn_corner"
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.955f else 1f,
        animationSpec = ExpressiveMotion.spatialSpring(),
        label = "exp_btn_scale"
    )
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(corner),
        colors = colors,
        border = border,
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
        contentPadding = contentPadding,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        content = content
    )
}

/**
 * Expressive bouncy pulse wrapper for selected navigation icons and toolbar highlights.
 */
@Composable
fun ExpressiveIconBounce(
    selected: Boolean,
    content: @Composable () -> Unit
) {
    val scaleAnim = remember { Animatable(1f) }
    LaunchedEffect(selected) {
        if (selected) {
            scaleAnim.snapTo(0.82f)
            scaleAnim.animateTo(
                targetValue = 1.0f,
                animationSpec = spring(
                    dampingRatio = 0.45f,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }
    Box(
        modifier = Modifier.graphicsLayer {
            scaleX = scaleAnim.value
            scaleY = scaleAnim.value
        }
    ) {
        content()
    }
}
