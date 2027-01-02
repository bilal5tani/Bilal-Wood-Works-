package com.bilal.woodworks.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.Texture
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.domain.model.MaterialFinishCatalog
import com.bilal.woodworks.domain.model.MaterialFinishSpec
import com.bilal.woodworks.ui.viewmodel.CameraPreset

/**
 * Compact floating wood texture selector (Oak, Walnut, Teak, Maple, Mahogany)
 * using real procedural grain swatches from [MaterialTextureGenerator].
 * Allows applying directly to either the selected furniture piece(s) or all wooden parts.
 */
@Composable
fun WoodTextureSelectorPanel(
    visible: Boolean,
    selectedCount: Int,
    activeFinishId: String?,
    onApplyToSelection: (MaterialFinishSpec) -> Unit,
    onApplyToAll: (MaterialFinishSpec) -> Unit,
    onOpenFullLibrary: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var applyAllScope by remember(selectedCount) { mutableStateOf(selectedCount == 0) }
    val finishes = remember { MaterialFinishCatalog.quickWoodFinishes }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
        exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            tonalElevation = 4.dp,
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("wood_texture_panel")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Texture,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.wood_texture_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (onOpenFullLibrary != null) {
                        TextButton(
                            onClick = {
                                onDismiss()
                                onOpenFullLibrary()
                            },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("wood_texture_more_btn")
                        ) {
                            Text(
                                text = stringResource(R.string.wood_texture_more),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("wood_texture_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Scope toggle: Selected vs All parts
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = !applyAllScope && selectedCount > 0,
                        enabled = selectedCount > 0,
                        onClick = { applyAllScope = false },
                        label = {
                            Text(
                                text = stringResource(R.string.wood_scope_selected, selectedCount),
                                maxLines = 1
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("wood_scope_selected")
                    )
                    FilterChip(
                        selected = applyAllScope || selectedCount == 0,
                        onClick = { applyAllScope = true },
                        label = {
                            Text(
                                text = stringResource(R.string.wood_scope_all),
                                maxLines = 1
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("wood_scope_all")
                    )
                }

                Spacer(Modifier.height(6.dp))

                // 5 signature realistic wood grain swatches (Oak, Walnut, Teak, Maple, Mahogany)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    finishes.forEach { (shortName, spec) ->
                        val isActive = spec.id == activeFinishId
                        val localizedLabel = when (shortName) {
                            "Oak" -> stringResource(R.string.wood_oak)
                            "Walnut" -> stringResource(R.string.wood_walnut)
                            "Teak" -> stringResource(R.string.wood_teak)
                            "Maple" -> stringResource(R.string.wood_maple)
                            "Mahogany" -> stringResource(R.string.wood_mahogany)
                            else -> shortName
                        }
                        val swatchBmp = remember(spec.id) {
                            MaterialTextureGenerator.getSwatchImageBitmap(spec)
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(66.dp)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    width = if (isActive) 2.dp else 1.dp,
                                    color = if (isActive) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .background(
                                    if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                )
                                .clickable(role = Role.Button) {
                                    if (applyAllScope || selectedCount == 0) {
                                        onApplyToAll(spec)
                                    } else {
                                        onApplyToSelection(spec)
                                    }
                                }
                                .padding(5.dp)
                                .testTag("wood_swatch_${shortName.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            ) {
                                Image(
                                    bitmap = swatchBmp,
                                    contentDescription = localizedLabel,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (isActive) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(3.dp)
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = localizedLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                color = if (isActive) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface,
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

/**
 * Compact floating 2D view button:
 * - Tap cycles through Front → Back → Top → Bottom → Left → Right → Front.
 * - Long-press expands all 6 views above the button; drag and release to switch directly.
 */
@Composable
fun CameraPresetChipBar(
    activePreset: CameraPreset,
    onSelectPreset: (CameraPreset) -> Unit,
    modifier: Modifier = Modifier
) {
    val cycleOrder = remember {
        listOf(
            CameraPreset.FRONT,
            CameraPreset.BACK,
            CameraPreset.TOP,
            CameraPreset.BOTTOM,
            CameraPreset.LEFT,
            CameraPreset.RIGHT
        )
    }
    val presetRows = remember(cycleOrder) { cycleOrder.chunked(2) }
    val isInCycle = activePreset in cycleOrder
    val labelForPreset: @Composable (CameraPreset) -> String = { preset ->
        when (preset) {
            CameraPreset.FRONT -> stringResource(R.string.cam_preset_front)
            CameraPreset.BACK -> stringResource(R.string.cam_preset_back)
            CameraPreset.TOP -> stringResource(R.string.cam_preset_top)
            CameraPreset.BOTTOM -> stringResource(R.string.cam_preset_bottom)
            CameraPreset.LEFT -> stringResource(R.string.cam_preset_left)
            CameraPreset.RIGHT -> stringResource(R.string.cam_preset_right)
            else -> stringResource(R.string.cam_preset_2d_cycle)
        }
    }
    val currentLabel = labelForPreset(activePreset)
    val displayText = if (isInCycle) "$currentLabel 2D" else currentLabel
    val haptic = LocalHapticFeedback.current

    var isExpanded by remember { mutableStateOf(false) }
    var hoveredPreset by remember { mutableStateOf<CameraPreset?>(null) }
    var anchorOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    val itemBoundsInRoot = remember { mutableStateMapOf<CameraPreset, Rect>() }

    Box(modifier = modifier, contentAlignment = Alignment.BottomStart) {
        AnimatedVisibility(
            visible = isExpanded,
            enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
            exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = 58.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
                modifier = Modifier.testTag("camera_preset_expanded_menu")
            ) {
                Column(
                    modifier = Modifier.padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    presetRows.forEach { rowPresets ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            rowPresets.forEach { preset ->
                                val isHovered = hoveredPreset == preset
                                val isActive = activePreset == preset
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = when {
                                        isHovered -> MaterialTheme.colorScheme.primary
                                        isActive -> MaterialTheme.colorScheme.primaryContainer
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                    },
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 108.dp, minHeight = 44.dp)
                                        .onGloballyPositioned { coords ->
                                            itemBoundsInRoot[preset] = coords.boundsInRoot()
                                        }
                                        .testTag("camera_preset_option_${preset.name.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isActive) Icons.Default.Check else Icons.Default.CropFree,
                                            contentDescription = null,
                                            tint = when {
                                                isHovered -> MaterialTheme.colorScheme.onPrimary
                                                isActive -> MaterialTheme.colorScheme.onPrimaryContainer
                                                else -> MaterialTheme.colorScheme.primary
                                            },
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "${labelForPreset(preset)} 2D",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (isHovered || isActive) FontWeight.Bold else FontWeight.Medium,
                                            color = when {
                                                isHovered -> MaterialTheme.colorScheme.onPrimary
                                                isActive -> MaterialTheme.colorScheme.onPrimaryContainer
                                                else -> MaterialTheme.colorScheme.onSurface
                                            },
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
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (isInCycle || isExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            border = BorderStroke(
                width = 1.dp,
                color = if (isInCycle || isExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
            ),
            tonalElevation = 3.dp,
            shadowElevation = 4.dp,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .defaultMinSize(minHeight = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .onGloballyPositioned { coords ->
                    anchorOriginInRoot = coords.positionInRoot()
                }
                .pointerInput(activePreset) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val longPressMs = viewConfiguration.longPressTimeoutMillis
                        val earlyChange: androidx.compose.ui.input.pointer.PointerInputChange? = withTimeoutOrNull(longPressMs) {
                            while (true) {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull null
                                if (!ch.pressed) return@withTimeoutOrNull ch
                                if ((ch.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                                    return@withTimeoutOrNull ch
                                }
                            }
                            @Suppress("UNREACHABLE_CODE")
                            null
                        }
                        if (earlyChange != null) {
                            val dist = (earlyChange.position - down.position).getDistance()
                            if (!earlyChange.pressed && dist <= viewConfiguration.touchSlop) {
                                earlyChange.consume()
                                val idx = cycleOrder.indexOf(activePreset)
                                val next = if (idx == -1) cycleOrder.first() else cycleOrder[(idx + 1) % cycleOrder.size]
                                onSelectPreset(next)
                            }
                        } else {
                            // Long-press triggered -> expand 2D views menu & track finger drag until release
                            isExpanded = true
                            hoveredPreset = null
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            var latestHovered: CameraPreset? = null
                            try {
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                    ch.consume()
                                    val rootPos = anchorOriginInRoot + ch.position
                                    val hit = cycleOrder.firstOrNull { preset ->
                                        itemBoundsInRoot[preset]?.inflate(14f)?.contains(rootPos) == true
                                    }
                                    if (hit != latestHovered) {
                                        latestHovered = hit
                                        hoveredPreset = hit
                                        if (hit != null) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                    if (!ch.pressed) {
                                        if (latestHovered != null) {
                                            onSelectPreset(latestHovered)
                                        }
                                        break
                                    }
                                }
                            } finally {
                                isExpanded = false
                                hoveredPreset = null
                            }
                        }
                    }
                }
                .testTag("camera_preset_cycle_btn")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.CropFree,
                    contentDescription = stringResource(R.string.cam_preset_2d_cycle),
                    tint = if (isInCycle || isExpanded) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = displayText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isInCycle || isExpanded) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}
