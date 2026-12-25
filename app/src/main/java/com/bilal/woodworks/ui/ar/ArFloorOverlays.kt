package com.bilal.woodworks.ui.ar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.AlignVerticalBottom
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoorFront
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.SquareFoot
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.domain.ar.ArFitCheckResult
import com.bilal.woodworks.domain.ar.ArFitStatus
import com.bilal.woodworks.domain.ar.ArUnits
import com.bilal.woodworks.domain.model.MaterialFinishCatalog
import com.bilal.woodworks.domain.model.MaterialFinishSpec
import com.bilal.woodworks.ui.components.MaterialTextureGenerator
import com.bilal.woodworks.ui.theme.LightAccent
import com.bilal.woodworks.ui.theme.LightPrimary
import com.bilal.woodworks.ui.theme.StatusErrorDark
import com.bilal.woodworks.ui.theme.StatusSuccessDark
import com.bilal.woodworks.ui.theme.StatusWarningDark

/** Screen 29 — Floor Scan instruction card with live plane/progress feedback. */
@Composable
fun ArFloorScanCard(
    scanProgress: Float,
    hasFloorPlane: Boolean,
    hasWallPlane: Boolean,
    onPlaceHere: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF1F1610).copy(alpha = 0.88f),
        border = BorderStroke(1.dp, LightAccent.copy(alpha = 0.35f)),
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .navigationBarsPadding()
            .padding(bottom = 14.dp)
            .testTag("ar_floor_scan_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (hasFloorPlane) StatusSuccessDark.copy(alpha = 0.22f)
                            else LightAccent.copy(alpha = 0.20f)
                        )
                ) {
                    Icon(
                        imageVector = if (hasFloorPlane) Icons.Default.CheckCircle else Icons.Default.ViewInAr,
                        contentDescription = null,
                        tint = if (hasFloorPlane) StatusSuccessDark else LightAccent,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(
                            if (hasFloorPlane) R.string.ar_scan_ready_title else R.string.ar_scan_title
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = stringResource(
                            if (hasFloorPlane) R.string.ar_scan_ready_hint else R.string.ar_scan_hint
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { if (hasFloorPlane) 1f else scanProgress.coerceIn(0.08f, 0.92f) },
                color = if (hasFloorPlane) StatusSuccessDark else LightAccent,
                trackColor = Color.White.copy(alpha = 0.16f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ArPlaneChip(
                    label = stringResource(R.string.ar_plane_floor_chip),
                    detected = hasFloorPlane
                )
                ArPlaneChip(
                    label = stringResource(R.string.ar_plane_wall_chip),
                    detected = hasWallPlane
                )
            }

            Button(
                onClick = onPlaceHere,
                enabled = hasFloorPlane,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LightAccent,
                    contentColor = Color(0xFF231508),
                    disabledContainerColor = Color.White.copy(alpha = 0.14f),
                    disabledContentColor = Color.White.copy(alpha = 0.45f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("ar_place_here_btn")
            ) {
                Icon(Icons.Default.ViewInAr, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.ar_place_design_here),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ArPlaneChip(label: String, detected: Boolean) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (detected) StatusSuccessDark.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.10f),
        border = BorderStroke(
            1.dp,
            if (detected) StatusSuccessDark.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.20f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (detected) StatusSuccessDark else Color.White.copy(alpha = 0.4f))
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (detected) Color.White else Color.White.copy(alpha = 0.65f)
            )
        }
    }
}

/** High-contrast dimension + fit-check chip row overlaid during Screen 30 placement. */
@Composable
fun ArDimensionFitStrip(
    widthMm: Double,
    heightMm: Double,
    fitCheck: ArFitCheckResult?,
    onFitChipClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ArContrastPill(text = ArUnits.formatChip("W", widthMm))
        ArContrastPill(text = ArUnits.formatChip("H", heightMm))
        when (fitCheck?.status) {
            ArFitStatus.FITS -> ArContrastPill(
                text = stringResource(R.string.ar_fit_chip_fits),
                dotColor = StatusSuccessDark,
                onClick = onFitChipClick
            )
            ArFitStatus.TOO_LARGE -> ArContrastPill(
                text = stringResource(R.string.ar_fit_chip_too_large),
                dotColor = StatusErrorDark,
                onClick = onFitChipClick
            )
            else -> Unit
        }
    }
}

@Composable
private fun ArContrastPill(
    text: String,
    dotColor: Color? = null,
    onClick: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.Black.copy(alpha = 0.68f),
        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f)),
        modifier = if (onClick != null) Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onClick) else Modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/** Friendly error / low-light / tracking-lost banner shown over the live AR camera feed. */
@Composable
fun ArSessionStatusBanner(
    error: ArSessionError,
    modifier: Modifier = Modifier
) {
    if (error == ArSessionError.NONE) return
    val textRes = when (error) {
        ArSessionError.CAMERA_IN_USE -> R.string.ar_error_camera_in_use
        ArSessionError.ARCORE_MISSING -> R.string.ar_status_needs_install
        ArSessionError.TRACKING_LOST -> R.string.ar_error_tracking_lost
        ArSessionError.LOW_LIGHT -> R.string.ar_error_low_light
        ArSessionError.SESSION_FAILED -> R.string.ar_error_session_failed
        ArSessionError.NONE -> return
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = StatusWarningDark.copy(alpha = 0.92f),
        modifier = modifier
            .padding(horizontal = 16.dp)
            .testTag("ar_session_error_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFF231508), modifier = Modifier.size(18.dp))
            Text(
                text = stringResource(textRes),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF231508)
            )
        }
    }
}

/**
 * Screen 30 — Placement bottom dock with tools: Rotate, Move, Snap to wall, Open doors, Wood switch,
 * plus secondary triggers for Measure (Part C) and Capture (Part D).
 */
@Composable
fun ArPlacementToolsDock(
    activeTool: ArPlacementTool,
    doorsOpen: Boolean,
    hasVerticalWallPlane: Boolean,
    wallGapMm: Double,
    activeFinishId: String?,
    onSelectTool: (ArPlacementTool) -> Unit,
    onRotateDelta: (Float) -> Unit,
    onSnapToWall: () -> Unit,
    onChangeWallGap: (Double) -> Unit,
    onApplyWoodFinish: (MaterialFinishSpec) -> Unit,
    onOpenMeasure: () -> Unit,
    onOpenCapture: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Contextual sub-panel for Rotate, Snap to Wall, or Wood material quick switch
        AnimatedVisibility(
            visible = activeTool == ArPlacementTool.ROTATE,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 }
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF1F1610).copy(alpha = 0.90f),
                border = BorderStroke(1.dp, LightAccent.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ArRotateStepButton(label = "-45°", icon = Icons.AutoMirrored.Filled.RotateLeft) { onRotateDelta(-45f) }
                    ArRotateStepButton(label = "-15°", icon = Icons.AutoMirrored.Filled.RotateLeft) { onRotateDelta(-15f) }
                    ArRotateStepButton(label = "+15°", icon = Icons.AutoMirrored.Filled.RotateRight) { onRotateDelta(15f) }
                    ArRotateStepButton(label = "+45°", icon = Icons.AutoMirrored.Filled.RotateRight) { onRotateDelta(45f) }
                }
            }
        }

        AnimatedVisibility(
            visible = activeTool == ArPlacementTool.SNAP_WALL,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 }
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF1F1610).copy(alpha = 0.90f),
                border = BorderStroke(1.dp, LightAccent.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(
                                if (hasVerticalWallPlane) R.string.ar_wall_snap_ready else R.string.ar_wall_snap_searching
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                        Button(
                            onClick = onSnapToWall,
                            enabled = hasVerticalWallPlane,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LightAccent,
                                contentColor = Color(0xFF231508)
                            ),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(stringResource(R.string.ar_tool_snap_wall))
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.ar_wall_gap_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                        listOf(0.0, 20.0, 50.0).forEach { gap ->
                            FilterChip(
                                selected = kotlin.math.abs(wallGapMm - gap) < 1.0,
                                onClick = { onChangeWallGap(gap) },
                                label = { Text("${gap.toInt()} mm") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = LightAccent,
                                    selectedLabelColor = Color(0xFF231508),
                                    labelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = activeTool == ArPlacementTool.WOOD,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 }
        ) {
            ArQuickWoodStrip(
                activeFinishId = activeFinishId,
                onSelectFinish = onApplyWoodFinish,
                onClose = { onSelectTool(ArPlacementTool.MOVE) }
            )
        }

        // Main placement tool bar (48dp+ touch targets)
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF1A130D).copy(alpha = 0.90f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ar_placement_tools_bar")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ArToolChip(
                    icon = Icons.Default.OpenWith,
                    label = stringResource(R.string.ar_tool_move),
                    selected = activeTool == ArPlacementTool.MOVE,
                    onClick = { onSelectTool(ArPlacementTool.MOVE) },
                    testTag = "ar_tool_move"
                )
                ArToolChip(
                    icon = Icons.Default.RotateRight,
                    label = stringResource(R.string.ar_tool_rotate),
                    selected = activeTool == ArPlacementTool.ROTATE,
                    onClick = { onSelectTool(ArPlacementTool.ROTATE) },
                    testTag = "ar_tool_rotate"
                )
                ArToolChip(
                    icon = Icons.Default.AlignVerticalBottom,
                    label = stringResource(R.string.ar_tool_snap_wall),
                    selected = activeTool == ArPlacementTool.SNAP_WALL,
                    onClick = { onSelectTool(ArPlacementTool.SNAP_WALL) },
                    testTag = "ar_tool_snap_wall"
                )
                ArToolChip(
                    icon = Icons.Default.DoorFront,
                    label = stringResource(
                        if (doorsOpen) R.string.toggle_doors_close else R.string.ar_tool_doors
                    ),
                    selected = doorsOpen,
                    onClick = { onSelectTool(ArPlacementTool.DOORS) },
                    testTag = "ar_tool_doors"
                )
                ArToolChip(
                    icon = Icons.Default.Palette,
                    label = stringResource(R.string.ar_tool_wood),
                    selected = activeTool == ArPlacementTool.WOOD,
                    onClick = { onSelectTool(ArPlacementTool.WOOD) },
                    testTag = "ar_tool_wood"
                )
                ArToolChip(
                    icon = Icons.Default.SquareFoot,
                    label = stringResource(R.string.ar_tool_measure),
                    selected = false,
                    onClick = onOpenMeasure,
                    testTag = "ar_tool_measure"
                )
                ArToolChip(
                    icon = Icons.Default.CameraAlt,
                    label = stringResource(R.string.ar_tool_capture),
                    selected = false,
                    accent = true,
                    onClick = onOpenCapture,
                    testTag = "ar_tool_capture"
                )
            }
        }
    }
}

@Composable
private fun ArToolChip(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    accent: Boolean = false
) {
    val bgColor = when {
        selected -> LightAccent
        accent -> LightPrimary
        else -> Color.Transparent
    }
    val fgColor = when {
        selected -> Color(0xFF231508)
        else -> Color.White
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .size(width = 60.dp, height = 50.dp)
            .testTag(testTag)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = fgColor, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fgColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontWeight = if (selected || accent) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun ArRotateStepButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.12f),
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = label, tint = LightAccent, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}

@Composable
private fun ArQuickWoodStrip(
    activeFinishId: String?,
    onSelectFinish: (MaterialFinishSpec) -> Unit,
    onClose: () -> Unit
) {
    val finishes = remember { MaterialFinishCatalog.quickWoodFinishes }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF1F1610).copy(alpha = 0.92f),
        border = BorderStroke(1.dp, LightAccent.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ar_wood_switcher")
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.ar_wood_switch_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.action_close), tint = Color.White)
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                finishes.forEach { (label, spec) ->
                    val swatch = remember(spec.id) { MaterialTextureGenerator.getSwatchImageBitmap(spec) }
                    val isSelected = spec.id == activeFinishId
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectFinish(spec) }
                            .padding(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) LightAccent else Color.White.copy(alpha = 0.3f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                        ) {
                            Image(
                                bitmap = swatch,
                                contentDescription = label,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) LightAccent else Color.White.copy(alpha = 0.85f),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
