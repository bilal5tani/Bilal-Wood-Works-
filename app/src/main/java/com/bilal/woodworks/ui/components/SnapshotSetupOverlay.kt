package com.bilal.woodworks.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.ui.components.viewport.SnapshotAnglePreset
import com.bilal.woodworks.ui.components.viewport.SnapshotAspectRatio
import com.bilal.woodworks.ui.components.viewport.SnapshotFrameConfig
import com.bilal.woodworks.ui.components.viewport.computeSnapshotFrameRect
import com.bilal.woodworks.ui.theme.LocalGlassStyle
import kotlin.math.roundToInt

/**
 * Full-viewport live viewfinder overlay used before capturing a 3D snapshot.
 * Leaves the central 3D area completely unobstructed for orbit/pan/pinch-zoom gestures.
 */
@Composable
fun SnapshotSetupOverlay(
    config: SnapshotFrameConfig,
    isCapturing: Boolean,
    activeAnglePreset: SnapshotAnglePreset?,
    onConfigChange: (SnapshotFrameConfig) -> Unit,
    onFitFrame: () -> Unit,
    onSelectAngle: (SnapshotAnglePreset) -> Unit,
    onFillChange: (Float) -> Unit,
    onCapture: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = !isCapturing) { onCancel() }

    val density = LocalDensity.current
    val glass = LocalGlassStyle.current
    val primaryColor = MaterialTheme.colorScheme.primary

    var topBarHeightPx by remember { mutableFloatStateOf(with(density) { 82.dp.toPx() }) }
    var bottomPanelHeightPx by remember { mutableFloatStateOf(with(density) { 268.dp.toPx() }) }
    val frameMarginPx = with(density) { 14.dp.toPx() }

    fun publishInsets(topPx: Float, bottomPx: Float) {
        onConfigChange(
            config.copy(
                insetTopPx = topPx + frameMarginPx,
                insetBottomPx = bottomPx + frameMarginPx,
                insetSidePx = frameMarginPx
            )
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("snapshot_setup_overlay")
    ) {
        val vpW = constraints.maxWidth.toFloat()
        val vpH = constraints.maxHeight.toFloat()
        val frameRect = remember(vpW, vpH, config.aspectRatio, topBarHeightPx, bottomPanelHeightPx, frameMarginPx) {
            computeSnapshotFrameRect(
                vpW = vpW,
                vpH = vpH,
                aspectRatio = config.aspectRatio,
                insetTopPx = topBarHeightPx + frameMarginPx,
                insetBottomPx = bottomPanelHeightPx + frameMarginPx,
                insetSidePx = frameMarginPx
            )
        }

        // Non-interactive viewfinder scrim + corner brackets + Rule of Thirds guide
        Canvas(modifier = Modifier.fillMaxSize()) {
            val scrim = Color.Black.copy(alpha = 0.56f)
            // Outer darkened letterbox bars (leaves viewfinder window completely clear)
            if (frameRect.top > 0f) {
                drawRect(scrim, Offset.Zero, Size(size.width, frameRect.top))
            }
            if (frameRect.bottom < size.height) {
                drawRect(scrim, Offset(0f, frameRect.bottom), Size(size.width, size.height - frameRect.bottom))
            }
            if (frameRect.left > 0f) {
                drawRect(scrim, Offset(0f, frameRect.top), Size(frameRect.left, frameRect.height))
            }
            if (frameRect.right < size.width) {
                drawRect(
                    scrim,
                    Offset(frameRect.right, frameRect.top),
                    Size(size.width - frameRect.right, frameRect.height)
                )
            }

            // Crisp hairline border
            drawRect(
                color = Color.White.copy(alpha = 0.65f),
                topLeft = Offset(frameRect.left, frameRect.top),
                size = Size(frameRect.width, frameRect.height),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
            )

            // Optional Rule of Thirds grid lines
            if (config.showRuleOfThirds) {
                val guideColor = Color.White.copy(alpha = 0.30f)
                val stroke = 1.dp.toPx()
                for (i in 1..2) {
                    val gx = frameRect.left + frameRect.width * (i / 3f)
                    val gy = frameRect.top + frameRect.height * (i / 3f)
                    drawLine(guideColor, Offset(gx, frameRect.top), Offset(gx, frameRect.bottom), strokeWidth = stroke)
                    drawLine(guideColor, Offset(frameRect.left, gy), Offset(frameRect.right, gy), strokeWidth = stroke)
                }
            }

            // Bold corner brackets for camera-viewfinder feel
            val bracketLen = minOf(24.dp.toPx(), frameRect.width * 0.2f, frameRect.height * 0.2f)
            val bracketStroke = 3.5.dp.toPx()
            val l = frameRect.left
            val t = frameRect.top
            val r = frameRect.right
            val b = frameRect.bottom
            // Top-left
            drawLine(primaryColor, Offset(l, t), Offset(l + bracketLen, t), strokeWidth = bracketStroke)
            drawLine(primaryColor, Offset(l, t), Offset(l, t + bracketLen), strokeWidth = bracketStroke)
            // Top-right
            drawLine(primaryColor, Offset(r, t), Offset(r - bracketLen, t), strokeWidth = bracketStroke)
            drawLine(primaryColor, Offset(r, t), Offset(r, t + bracketLen), strokeWidth = bracketStroke)
            // Bottom-left
            drawLine(primaryColor, Offset(l, b), Offset(l + bracketLen, b), strokeWidth = bracketStroke)
            drawLine(primaryColor, Offset(l, b), Offset(l, b - bracketLen), strokeWidth = bracketStroke)
            // Bottom-right
            drawLine(primaryColor, Offset(r, b), Offset(r - bracketLen, b), strokeWidth = bracketStroke)
            drawLine(primaryColor, Offset(r, b), Offset(r, b - bracketLen), strokeWidth = bracketStroke)
        }

        // Top Viewfinder Header Bar
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = glass.sheetColor.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
            shadowElevation = 4.dp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .onSizeChanged { sz ->
                    val newTop = sz.height.toFloat() + with(density) { 16.dp.toPx() }
                    if (kotlin.math.abs(newTop - topBarHeightPx) > 2f) {
                        topBarHeightPx = newTop
                        publishInsets(newTop, bottomPanelHeightPx)
                    }
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onCancel,
                    enabled = !isCapturing,
                    modifier = Modifier.testTag("snapshot_setup_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.action_cancel),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.snapshot_setup_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.snapshot_setup_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${config.aspectRatio.label} • ${(config.fillFraction * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Bottom Frosted Setup Control Dock
        Surface(
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = glass.sheetColor.copy(alpha = 0.95f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
            shadowElevation = 8.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 580.dp)
                .fillMaxWidth()
                .onSizeChanged { sz ->
                    val newBot = sz.height.toFloat()
                    if (kotlin.math.abs(newBot - bottomPanelHeightPx) > 2f) {
                        bottomPanelHeightPx = newBot
                        publishInsets(topBarHeightPx, newBot)
                    }
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Row 1: Aspect Ratio Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SnapshotAspectRatio.entries.forEach { ratio ->
                        val selected = config.aspectRatio == ratio
                        FilterChip(
                            selected = selected,
                            onClick = { onConfigChange(config.copy(aspectRatio = ratio)) },
                            label = {
                                Text(
                                    text = ratio.label,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            leadingIcon = if (selected) {
                                {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("snapshot_ratio_${ratio.name.lowercase()}")
                        )
                    }
                }

                // Row 2: Fit Frame + Quick Angles
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = onFitFrame,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("snapshot_fit_frame_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CenterFocusStrong,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.snapshot_setup_fit_frame),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    SnapshotAnglePreset.entries.forEach { angle ->
                        val label = when (angle) {
                            SnapshotAnglePreset.HERO_3_4 -> stringResource(R.string.snapshot_setup_angle_hero)
                            SnapshotAnglePreset.ISO -> stringResource(R.string.snapshot_setup_angle_iso)
                            SnapshotAnglePreset.FRONT -> stringResource(R.string.cam_preset_front)
                            SnapshotAnglePreset.BACK -> stringResource(R.string.cam_preset_back)
                            SnapshotAnglePreset.RIGHT -> stringResource(R.string.cam_preset_right)
                            SnapshotAnglePreset.LEFT -> stringResource(R.string.cam_preset_left)
                            SnapshotAnglePreset.TOP -> stringResource(R.string.cam_preset_top)
                        }
                        val selected = activeAnglePreset == angle
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectAngle(angle) },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("snapshot_angle_${angle.name.lowercase()}")
                        )
                    }
                }

                // Row 3: Frame Fill / Zoom Slider + Center Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.snapshot_setup_zoom_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Slider(
                        value = config.fillFraction,
                        onValueChange = { onFillChange(it.coerceIn(0.40f, 0.92f)) },
                        valueRange = 0.40f..0.92f,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("snapshot_fill_slider")
                    )
                    Text(
                        text = "${(config.fillFraction * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(
                        onClick = onFitFrame,
                        modifier = Modifier.testTag("snapshot_center_icon_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CropFree,
                            contentDescription = stringResource(R.string.snapshot_setup_center_cd),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Row 4: Guide / Grid / Dimensions toggles
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = config.showRuleOfThirds,
                        onClick = { onConfigChange(config.copy(showRuleOfThirds = !config.showRuleOfThirds)) },
                        label = {
                            Text(
                                text = stringResource(R.string.snapshot_setup_guide_thirds),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                softWrap = false
                            )
                        },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("snapshot_toggle_thirds")
                    )
                    FilterChip(
                        selected = config.showFloorGrid,
                        onClick = { onConfigChange(config.copy(showFloorGrid = !config.showFloorGrid)) },
                        label = {
                            Text(
                                text = stringResource(R.string.snapshot_setup_guide_grid),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                softWrap = false
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.GridOn,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("snapshot_toggle_floor_grid")
                    )
                    FilterChip(
                        selected = config.showDimensions,
                        onClick = { onConfigChange(config.copy(showDimensions = !config.showDimensions)) },
                        label = {
                            Text(
                                text = stringResource(R.string.snapshot_setup_guide_dims),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                softWrap = false
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Straighten,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("snapshot_toggle_dims")
                    )
                }

                // Row 5: Cancel + Capture
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onCancel,
                        enabled = !isCapturing,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("snapshot_setup_cancel_btn")
                    ) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Button(
                        onClick = onCapture,
                        enabled = !isCapturing,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.6f)
                            .height(48.dp)
                            .testTag("snapshot_setup_capture_btn")
                    ) {
                        if (isCapturing) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.snapshot_setup_capturing),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.snapshot_setup_capture_btn),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}
