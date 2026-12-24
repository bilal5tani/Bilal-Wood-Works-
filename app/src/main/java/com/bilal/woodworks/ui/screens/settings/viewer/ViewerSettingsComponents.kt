package com.bilal.woodworks.ui.screens.settings.viewer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.bilal.woodworks.R
import com.bilal.woodworks.data.local.prefs.ViewportTheme
import com.bilal.woodworks.ui.components.ExpressiveMotion
import com.bilal.woodworks.ui.theme.GlassVariant
import com.bilal.woodworks.ui.theme.LocalGlassStyle
import com.bilal.woodworks.ui.theme.glassSurface

private const val ANIM_DURATION_MS = 200

/**
 * Reusable flat search field (38dp visual box, 10dp radius, 48dp clear touch target).
 */
@Composable
fun SettingsSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    testTag: String = "viewer_settings_search_input"
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = ViewerSettingsDimens.sidePadding)
            .height(ViewerSettingsDimens.searchHeight)
            .glassSurface(
                shape = RoundedCornerShape(ViewerSettingsDimens.searchRadius),
                variant = GlassVariant.CARD,
                borderWidth = ViewerSettingsDimens.borderWidth
            )
            .padding(start = ViewerSettingsDimens.grid + ViewerSettingsDimens.halfGrid),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            tint = ViewerSettingsColors.textSecondary,
            modifier = Modifier.size(ViewerSettingsDimens.smallIconSize)
        )
        Spacer(Modifier.width(ViewerSettingsDimens.grid))
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    color = ViewerSettingsColors.textSecondary,
                    fontSize = ViewerSettingsDimens.titleSize,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = ViewerSettingsColors.textPrimary,
                    fontSize = ViewerSettingsDimens.titleSize,
                    fontWeight = FontWeight.Normal
                ),
                cursorBrush = SolidColor(ViewerSettingsColors.accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTag)
            )
        }
        if (query.isNotEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(ViewerSettingsDimens.searchHeight)
                    .clickable(
                        role = Role.Button,
                        onClick = { onQueryChange("") }
                    )
                    .testTag("viewer_settings_search_clear")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.vs_search_clear_cd),
                    tint = ViewerSettingsColors.textSecondary,
                    modifier = Modifier.size(ViewerSettingsDimens.smallIconSize)
                )
            }
        } else {
            Spacer(Modifier.width(ViewerSettingsDimens.grid))
        }
    }
}

/**
 * Live 124dp Canvas preview strip showing a 3D box, perspective floor grid, and XYZ axes.
 * Reacts live to viewport theme, grid toggle, grid step chip, axes toggle, and brightness.
 */
@Composable
fun ViewerPreviewStrip(
    theme: ViewportTheme,
    showGrid: Boolean,
    gridSpacingMm: Int,
    showAxes: Boolean,
    brightness: Float,
    shadowsEnabled: Boolean = true,
    lightAzimuthDeg: Float = 38f,
    lightElevationDeg: Float = 52f,
    shadowIntensity: Float = 0.65f,
    modifier: Modifier = Modifier
) {
    val brightnessFactor = ((brightness - 0.6f) / 0.9f).coerceIn(0f, 1f)
    val baseTop = when (theme) {
        ViewportTheme.WARM_STUDIO -> ViewerSettingsColors.warmBg
        ViewportTheme.LIGHT_CAD -> ViewerSettingsColors.cadBg
        ViewportTheme.DARK_STUDIO -> ViewerSettingsColors.darkBg
    }
    val baseBottom = when (theme) {
        ViewportTheme.WARM_STUDIO -> ViewerSettingsColors.warmBgBottom
        ViewportTheme.LIGHT_CAD -> ViewerSettingsColors.cadBgBottom
        ViewportTheme.DARK_STUDIO -> ViewerSettingsColors.darkBgBottom
    }
    val gridColor = when (theme) {
        ViewportTheme.WARM_STUDIO -> ViewerSettingsColors.warmGrid
        ViewportTheme.LIGHT_CAD -> ViewerSettingsColors.cadGrid
        ViewportTheme.DARK_STUDIO -> ViewerSettingsColors.darkGrid
    }
    val boxTop = when (theme) {
        ViewportTheme.WARM_STUDIO -> ViewerSettingsColors.warmBoxTop
        ViewportTheme.LIGHT_CAD -> ViewerSettingsColors.cadBoxTop
        ViewportTheme.DARK_STUDIO -> ViewerSettingsColors.darkBoxTop
    }
    val boxLeft = when (theme) {
        ViewportTheme.WARM_STUDIO -> ViewerSettingsColors.warmBoxLeft
        ViewportTheme.LIGHT_CAD -> ViewerSettingsColors.cadBoxLeft
        ViewportTheme.DARK_STUDIO -> ViewerSettingsColors.darkBoxLeft
    }
    val boxRight = when (theme) {
        ViewportTheme.WARM_STUDIO -> ViewerSettingsColors.warmBoxRight
        ViewportTheme.LIGHT_CAD -> ViewerSettingsColors.cadBoxRight
        ViewportTheme.DARK_STUDIO -> ViewerSettingsColors.darkBoxRight
    }
    val boxEdge = when (theme) {
        ViewportTheme.WARM_STUDIO -> ViewerSettingsColors.warmBoxEdge
        ViewportTheme.LIGHT_CAD -> ViewerSettingsColors.cadBoxEdge
        ViewportTheme.DARK_STUDIO -> ViewerSettingsColors.darkBoxEdge
    }

    val topLit = adjustLuminance(baseTop, 0.72f + brightnessFactor * 0.42f)
    val bottomLit = adjustLuminance(baseBottom, 0.70f + brightnessFactor * 0.40f)
    val faceTopLit = adjustLuminance(boxTop, 0.78f + brightnessFactor * 0.36f)
    val faceLeftLit = adjustLuminance(boxLeft, 0.78f + brightnessFactor * 0.34f)
    val faceRightLit = adjustLuminance(boxRight, 0.76f + brightnessFactor * 0.32f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = ViewerSettingsDimens.sidePadding)
            .height(ViewerSettingsDimens.previewHeight)
            .clip(RoundedCornerShape(ViewerSettingsDimens.previewRadius))
            .border(
                width = ViewerSettingsDimens.borderWidth,
                color = ViewerSettingsColors.border,
                shape = RoundedCornerShape(ViewerSettingsDimens.previewRadius)
            )
            .testTag("viewer_settings_preview_strip")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(topLit, bottomLit)
                )
            )

            val horizonY = h * 0.40f
            val cx = w * 0.50f
            val floorBottomY = h

            // Perspective floor grid reacting to gridSpacingMm
            if (showGrid) {
                val cellCount = when {
                    gridSpacingMm <= 60 -> 14
                    gridSpacingMm <= 110 -> 10
                    gridSpacingMm <= 180 -> 8
                    else -> 5
                }
                val hLines = (cellCount * 0.6f).toInt().coerceIn(3, 8)
                for (i in 0..hLines) {
                    val t = i.toFloat() / hLines.toFloat()
                    val curved = t * t * 0.65f + t * 0.35f
                    val y = horizonY + (floorBottomY - horizonY) * curved
                    drawLine(
                        color = gridColor.copy(alpha = 0.25f + t * 0.45f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1f
                    )
                }
                val halfCols = cellCount / 2 + 2
                for (col in -halfCols..halfCols) {
                    val norm = col.toFloat() / halfCols.toFloat()
                    val topX = cx + norm * w * 0.32f
                    val bottomX = cx + norm * w * 0.92f
                    drawLine(
                        color = gridColor.copy(alpha = 0.45f),
                        start = Offset(topX, horizonY),
                        end = Offset(bottomX, floorBottomY),
                        strokeWidth = 1f
                    )
                }
            }

            // Origin XYZ axes
            val origin = Offset(cx - w * 0.14f, h * 0.78f)
            if (showAxes) {
                drawLine(
                    color = ViewerSettingsColors.axisX,
                    start = origin,
                    end = Offset(origin.x + w * 0.28f, origin.y - h * 0.08f),
                    strokeWidth = 2.4f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = ViewerSettingsColors.axisY,
                    start = origin,
                    end = Offset(origin.x, origin.y - h * 0.56f),
                    strokeWidth = 2.4f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = ViewerSettingsColors.axisZ,
                    start = origin,
                    end = Offset(origin.x - w * 0.16f, origin.y + h * 0.14f),
                    strokeWidth = 2.4f,
                    cap = StrokeCap.Round
                )
            }

            // Isometric 3D cabinet box
            val boxCx = cx + w * 0.01f
            val boxBaseY = h * 0.76f
            val halfW = w * 0.095f
            val isoDepthY = h * 0.12f
            val boxH = h * 0.42f

            val bottomCenter = Offset(boxCx, boxBaseY)
            val bottomLeft = Offset(boxCx - halfW, boxBaseY - isoDepthY)
            val bottomRight = Offset(boxCx + halfW, boxBaseY - isoDepthY)
            val topCenter = Offset(boxCx, boxBaseY - boxH)
            val topLeft = Offset(bottomLeft.x, bottomLeft.y - boxH)
            val topRight = Offset(bottomRight.x, bottomRight.y - boxH)
            val topBack = Offset(boxCx, bottomLeft.y - boxH - isoDepthY)

            val leftFace = Path().apply {
                moveTo(bottomCenter.x, bottomCenter.y)
                lineTo(bottomLeft.x, bottomLeft.y)
                lineTo(topLeft.x, topLeft.y)
                lineTo(topCenter.x, topCenter.y)
                close()
            }
            val rightFace = Path().apply {
                moveTo(bottomCenter.x, bottomCenter.y)
                lineTo(bottomRight.x, bottomRight.y)
                lineTo(topRight.x, topRight.y)
                lineTo(topCenter.x, topCenter.y)
                close()
            }
            val topFace = Path().apply {
                moveTo(topCenter.x, topCenter.y)
                lineTo(topLeft.x, topLeft.y)
                lineTo(topBack.x, topBack.y)
                lineTo(topRight.x, topRight.y)
                close()
            }

            if (shadowsEnabled) {
                val azRad = Math.toRadians(lightAzimuthDeg.toDouble())
                val elRad = Math.toRadians(lightElevationDeg.coerceIn(15f, 85f).toDouble())
                val reach = (1.0 / kotlin.math.tan(elRad)).coerceAtMost(2.2).toFloat()
                val shDx = -(kotlin.math.sin(azRad).toFloat()) * boxH * 0.42f * reach
                val shDy = -(kotlin.math.cos(azRad).toFloat()) * boxH * 0.14f * reach
                val shadowAlpha = (shadowIntensity * 0.48f).coerceIn(0.08f, 0.52f)
                val shadowPath = Path().apply {
                    moveTo(bottomCenter.x, bottomCenter.y)
                    lineTo(bottomRight.x, bottomRight.y)
                    lineTo(bottomRight.x + shDx, bottomRight.y + shDy)
                    lineTo(bottomLeft.x + shDx, bottomLeft.y + shDy)
                    lineTo(bottomLeft.x, bottomLeft.y)
                    close()
                }
                drawPath(shadowPath, color = Color.Black.copy(alpha = shadowAlpha))
            }

            drawPath(leftFace, color = faceLeftLit)
            drawPath(rightFace, color = faceRightLit)
            drawPath(topFace, color = faceTopLit)
            drawPath(leftFace, color = boxEdge.copy(alpha = 0.65f), style = Stroke(width = 1.4f))
            drawPath(rightFace, color = boxEdge.copy(alpha = 0.65f), style = Stroke(width = 1.4f))
            drawPath(topFace, color = boxEdge.copy(alpha = 0.8f), style = Stroke(width = 1.4f))
        }

        if (showGrid) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(ViewerSettingsDimens.grid)
                    .clip(RoundedCornerShape(ViewerSettingsDimens.chipRadius))
                    .background(ViewerSettingsColors.previewChipBg)
                    .border(
                        width = ViewerSettingsDimens.previewChipStroke,
                        color = ViewerSettingsColors.border,
                        shape = RoundedCornerShape(ViewerSettingsDimens.chipRadius)
                    )
                    .padding(
                        horizontal = ViewerSettingsDimens.grid,
                        vertical = ViewerSettingsDimens.halfGrid
                    )
            ) {
                Text(
                    text = stringResource(R.string.vs_grid_chip, gridSpacingMm),
                    color = ViewerSettingsColors.previewChipText,
                    fontSize = ViewerSettingsDimens.captionSize,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

private fun adjustLuminance(color: Color, factor: Float): Color = Color(
    red = (color.red * factor).coerceIn(0f, 1f),
    green = (color.green * factor).coerceIn(0f, 1f),
    blue = (color.blue * factor).coerceIn(0f, 1f),
    alpha = color.alpha
)

/**
 * Collapsible flat section header with orange icon, title, collapsed summary (max 2 values), and chevron.
 */
@Composable
fun SettingsSection(
    icon: ImageVector,
    title: String,
    summary: String,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(ANIM_DURATION_MS),
        label = "section_chevron"
    )
    val glass = LocalGlassStyle.current
    val sectionShape = RoundedCornerShape(24.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .then(
                if (glass.enabled) {
                    Modifier.glassSurface(
                        shape = sectionShape,
                        variant = GlassVariant.CARD,
                        borderWidth = ViewerSettingsDimens.borderWidth
                    )
                } else {
                    Modifier
                        .clip(sectionShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .border(
                            width = ViewerSettingsDimens.borderWidth,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                            shape = sectionShape
                        )
                }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 60.dp)
                .clickable(onClick = onToggleExpand)
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
                .padding(
                    horizontal = 14.dp,
                    vertical = 10.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        if (expanded) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
                    )
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(ViewerSettingsDimens.iconSize)
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = title,
                color = ViewerSettingsColors.textPrimary,
                fontSize = ViewerSettingsDimens.titleSize,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (!expanded && summary.isNotBlank()) {
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                ) {
                    Text(
                        text = summary,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontSize = ViewerSettingsDimens.captionSize,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = ViewerSettingsColors.textPrimary,
                    modifier = Modifier
                        .size(ViewerSettingsDimens.chevronSize)
                        .rotate(chevronRotation)
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(animationSpec = tween(ANIM_DURATION_MS)) + fadeIn(tween(ANIM_DURATION_MS)),
            exit = shrinkVertically(animationSpec = tween(ANIM_DURATION_MS)) + fadeOut(tween(ANIM_DURATION_MS))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                content = content
            )
        }
    }
}

/**
 * Material 3 Expressive-style pill switch with check icon badge inside the active thumb.
 */
@Composable
private fun FlatSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) ViewerSettingsColors.accent else MaterialTheme.colorScheme.surfaceContainerHighest,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "switch_track"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) ViewerSettingsColors.accent else MaterialTheme.colorScheme.outline,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "switch_border"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) {
            ViewerSettingsDimens.switchWidth - ViewerSettingsDimens.switchThumbSize - ViewerSettingsDimens.switchThumbPadding
        } else {
            ViewerSettingsDimens.switchThumbPadding
        },
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "switch_thumb"
    )
    val thumbSize by animateDpAsState(
        targetValue = if (checked) ViewerSettingsDimens.switchThumbSize else 18.dp,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "switch_thumb_size"
    )
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .width(ViewerSettingsDimens.switchWidth)
            .height(ViewerSettingsDimens.switchHeight)
            .clip(CircleShape)
            .background(trackColor)
            .border(width = if (checked) 0.dp else 1.5.dp, color = borderColor, shape = CircleShape)
            .clickable(
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onCheckedChange(!checked) }
            )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .offset(x = thumbOffset.coerceAtLeast(0.dp) + if (checked) 0.dp else 2.dp)
                .size(thumbSize.coerceAtLeast(16.dp))
                .clip(CircleShape)
                .background(
                    if (checked) ViewerSettingsColors.switchThumb
                    else MaterialTheme.colorScheme.outline
                )
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = ViewerSettingsColors.accent,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

/**
 * Flat switch row separated cleanly by 1dp divider, with optional subtitle and sub-row indent.
 */
@Composable
fun SettingsSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    startIndent: Dp = ViewerSettingsDimens.sidePadding,
    showDivider: Boolean = true,
    switchTestTag: String? = null
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = ViewerSettingsDimens.rowMinHeight)
                .clickable { onCheckedChange(!checked) }
                .padding(
                    start = startIndent,
                    end = ViewerSettingsDimens.sidePadding,
                    top = ViewerSettingsDimens.grid,
                    bottom = ViewerSettingsDimens.grid
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(ViewerSettingsDimens.halfGrid / 2)
            ) {
                Text(
                    text = title,
                    color = ViewerSettingsColors.textPrimary,
                    fontSize = ViewerSettingsDimens.titleSize,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = ViewerSettingsColors.textSecondary,
                        fontSize = ViewerSettingsDimens.subtitleSize,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(ViewerSettingsDimens.grid))
            FlatSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = if (switchTestTag != null) Modifier.testTag(switchTestTag) else Modifier
            )
        }
        if (showDivider) {
            HorizontalDivider(
                thickness = ViewerSettingsDimens.dividerThickness,
                color = ViewerSettingsColors.divider,
                modifier = Modifier.padding(start = startIndent)
            )
        }
    }
}

/**
 * Flat picker trigger row showing "value ›" on the right.
 */
@Composable
fun SettingsValueRow(
    title: String,
    valueText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    startIndent: Dp = ViewerSettingsDimens.sidePadding,
    showDivider: Boolean = true,
    testTag: String? = null
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = ViewerSettingsDimens.rowMinHeight)
                .clickable(onClick = onClick)
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
                .padding(
                    start = startIndent,
                    end = ViewerSettingsDimens.sidePadding,
                    top = ViewerSettingsDimens.grid,
                    bottom = ViewerSettingsDimens.grid
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(ViewerSettingsDimens.halfGrid / 2)
            ) {
                Text(
                    text = title,
                    color = ViewerSettingsColors.textPrimary,
                    fontSize = ViewerSettingsDimens.titleSize,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = ViewerSettingsColors.textSecondary,
                        fontSize = ViewerSettingsDimens.subtitleSize,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(ViewerSettingsDimens.grid))
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
            ) {
                Text(
                    text = valueText,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontSize = ViewerSettingsDimens.captionSize,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = ViewerSettingsColors.textSecondary,
                modifier = Modifier.size(ViewerSettingsDimens.chevronSize)
            )
        }
        if (showDivider) {
            HorizontalDivider(
                thickness = ViewerSettingsDimens.dividerThickness,
                color = ViewerSettingsColors.divider,
                modifier = Modifier.padding(start = startIndent)
            )
        }
    }
}

/**
 * Flat slider row with a reserved non-jumping "Reset" text button (11sp orange, Medium, no icon, 48dp target)
 * placed immediately left of the value readout, visible only when value differs from default.
 */
@Composable
fun SettingsSliderRow(
    title: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    isModified: Boolean,
    onValueChange: (Float) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
    showDivider: Boolean = true,
    sliderTestTag: String? = null,
    resetTestTag: String? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = ViewerSettingsDimens.halfGrid)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = ViewerSettingsDimens.rowMinHeight)
                .padding(horizontal = ViewerSettingsDimens.sidePadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = ViewerSettingsColors.textPrimary,
                fontSize = ViewerSettingsDimens.titleSize,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            // Always reserved touch slot so layout never jumps when Reset appears/disappears
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .defaultMinSize(
                        minWidth = ViewerSettingsDimens.resetSlotMinWidth,
                        minHeight = ViewerSettingsDimens.touchTarget
                    )
                    .alpha(if (isModified) 1f else 0f)
                    .then(
                        if (isModified) {
                            Modifier.clickable(
                                role = Role.Button,
                                onClick = onReset
                            )
                        } else Modifier
                    )
                    .then(if (resetTestTag != null) Modifier.testTag(resetTestTag) else Modifier)
                    .padding(horizontal = ViewerSettingsDimens.grid)
            ) {
                Text(
                    text = stringResource(R.string.vs_reset_short),
                    color = ViewerSettingsColors.accent,
                    fontSize = ViewerSettingsDimens.captionSize,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Text(
                text = valueText,
                color = ViewerSettingsColors.textValue,
                fontSize = ViewerSettingsDimens.valueSize,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                softWrap = false
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = ViewerSettingsColors.accent,
                activeTrackColor = ViewerSettingsColors.accent,
                inactiveTrackColor = ViewerSettingsColors.switchOff,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ViewerSettingsDimens.sidePadding)
                .padding(bottom = ViewerSettingsDimens.halfGrid)
                .then(if (sliderTestTag != null) Modifier.testTag(sliderTestTag) else Modifier)
        )
        if (showDivider) {
            HorizontalDivider(
                thickness = ViewerSettingsDimens.dividerThickness,
                color = ViewerSettingsColors.divider,
                modifier = Modifier.padding(start = ViewerSettingsDimens.sidePadding)
            )
        }
    }
}

/**
 * Custom flat segmented control built with Row + Box (bg #241C13, radius 8dp, selected = orange + onAccent).
 * Every segment reserves a 48dp minimum touch height.
 */
@Composable
fun <T> SettingsSegmented(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTagPrefix: String? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ViewerSettingsDimens.segmentedRadius))
            .background(ViewerSettingsColors.surface)
            .border(
                width = ViewerSettingsDimens.borderWidth,
                color = ViewerSettingsColors.border,
                shape = RoundedCornerShape(ViewerSettingsDimens.segmentedRadius)
            )
            .padding(ViewerSettingsDimens.segmentedPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { idx, (value, label) ->
            val isSelected = value == selected
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = ViewerSettingsDimens.touchTarget)
                    .clickable(enabled = enabled, role = Role.Tab) { onSelect(value) }
                    .then(
                        if (testTagPrefix != null) Modifier.testTag("${testTagPrefix}_$idx")
                        else Modifier
                    )
            ) {
                val segBg by animateColorAsState(
                    targetValue = if (isSelected) ViewerSettingsColors.accent else Color.Transparent,
                    animationSpec = ExpressiveMotion.effectsSpring(),
                    label = "seg_bg"
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(ViewerSettingsDimens.segmentedHeight)
                        .clip(RoundedCornerShape(ViewerSettingsDimens.segmentedInnerRadius))
                        .background(segBg)
                        .padding(horizontal = ViewerSettingsDimens.halfGrid)
                ) {
                    Text(
                        text = label,
                        color = when {
                            !enabled -> ViewerSettingsColors.textSecondary.copy(alpha = 0.45f)
                            isSelected -> ViewerSettingsColors.onAccent
                            else -> ViewerSettingsColors.textValue
                        },
                        fontSize = ViewerSettingsDimens.valueSize,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Flat theme tile swatch with orange border when selected.
 */
@Composable
fun ThemeTile(
    label: String,
    selected: Boolean,
    bgColor: Color,
    gridColor: Color,
    wireColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = ViewerSettingsDimens.touchTarget)
            .clip(RoundedCornerShape(ViewerSettingsDimens.tileRadius))
            .background(ViewerSettingsColors.surface)
            .border(
                width = if (selected) ViewerSettingsDimens.selectedBorderWidth else ViewerSettingsDimens.borderWidth,
                color = if (selected) ViewerSettingsColors.accent else ViewerSettingsColors.border,
                shape = RoundedCornerShape(ViewerSettingsDimens.tileRadius)
            )
            .clickable(onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .padding(ViewerSettingsDimens.grid),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ViewerSettingsDimens.halfGrid + ViewerSettingsDimens.halfGrid / 2)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(ViewerSettingsDimens.tileSwatchHeight)
                .clip(RoundedCornerShape(ViewerSettingsDimens.tileSwatchRadius))
                .background(bgColor)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawLine(gridColor, Offset(0f, h * 0.65f), Offset(w, h * 0.65f), strokeWidth = 1f)
                drawLine(gridColor, Offset(0f, h * 0.85f), Offset(w, h * 0.85f), strokeWidth = 1f)
                drawLine(gridColor, Offset(w * 0.25f, h * 0.50f), Offset(w * 0.08f, h), strokeWidth = 1f)
                drawLine(gridColor, Offset(w * 0.75f, h * 0.50f), Offset(w * 0.92f, h), strokeWidth = 1f)
                val bx = w * 0.26f
                val by = h * 0.20f
                val bw = w * 0.48f
                val bh = h * 0.52f
                drawRect(
                    color = wireColor.copy(alpha = 0.14f),
                    topLeft = Offset(bx, by),
                    size = Size(bw, bh)
                )
                drawRect(
                    color = wireColor,
                    topLeft = Offset(bx, by),
                    size = Size(bw, bh),
                    style = Stroke(width = 1.4f)
                )
            }
            if (selected) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(ViewerSettingsDimens.halfGrid)
                        .size(ViewerSettingsDimens.tileCheckBadgeSize)
                        .clip(CircleShape)
                        .background(ViewerSettingsColors.accent)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = ViewerSettingsColors.onAccent,
                        modifier = Modifier.size(ViewerSettingsDimens.tileCheckIconSize)
                    )
                }
            }
        }
        Text(
            text = label,
            color = if (selected) ViewerSettingsColors.accent else ViewerSettingsColors.textPrimary,
            fontSize = ViewerSettingsDimens.captionSize,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Material 3 ModalBottomSheet picker (#241C13, top radius 14dp, radio rows, orange selected check).
 * Tap selects immediately and dismisses.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> PickerBottomSheet(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val glass = LocalGlassStyle.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = glass.sheetColor,
        scrimColor = glass.scrimColor,
        shape = RoundedCornerShape(
            topStart = ViewerSettingsDimens.sheetTopRadius,
            topEnd = ViewerSettingsDimens.sheetTopRadius
        ),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = ViewerSettingsDimens.grid + ViewerSettingsDimens.halfGrid)
                    .size(
                        width = ViewerSettingsDimens.sheetHandleWidth,
                        height = ViewerSettingsDimens.sheetHandleHeight
                    )
                    .clip(RoundedCornerShape(ViewerSettingsDimens.sheetHandleRadius))
                    .background(ViewerSettingsColors.border)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = ViewerSettingsDimens.sheetMaxBottomPadding)
        ) {
            Text(
                text = title,
                color = ViewerSettingsColors.textSecondary,
                fontSize = ViewerSettingsDimens.subtitleSize,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(
                    horizontal = ViewerSettingsDimens.sidePadding,
                    vertical = ViewerSettingsDimens.grid
                )
            )
            HorizontalDivider(
                thickness = ViewerSettingsDimens.dividerThickness,
                color = ViewerSettingsColors.divider
            )
            options.forEachIndexed { idx, (value, label) ->
                val isSelected = value == selected
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 3.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
                            else Color.Transparent
                        )
                        .clickable {
                            onSelect(value)
                            onDismiss()
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else ViewerSettingsColors.textPrimary,
                            fontSize = ViewerSettingsDimens.titleSize,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        if (isSelected) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(ViewerSettingsColors.accent)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = ViewerSettingsColors.onAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
