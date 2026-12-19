package com.bilal.woodworks.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Texture
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.domain.model.GrainDirection
import com.bilal.woodworks.domain.model.MaterialCategory
import com.bilal.woodworks.domain.model.WoodPart

/**
 * Returns true when a part is cut from sheet or solid wood stock where grain direction matters.
 */
fun supportsGrainDirection(part: WoodPart): Boolean =
    part.materialCategory == MaterialCategory.SHEET ||
        part.materialCategory == MaterialCategory.SOLID_WOOD

/**
 * Clean segmented Wood Grain Direction selector (Horizontal / Vertical / Auto)
 * that updates both 3D wood grain rendering and CuttingOptimizer grain locks.
 *
 * Mapping matches CuttingOptimizer & CuttingLayoutScreen:
 * - [GrainDirection.ALONG_WIDTH]  -> Horizontal (locked rotated 90° across sheet grain)
 * - [GrainDirection.ALONG_LENGTH] -> Vertical   (locked along sheet length grain)
 * - [GrainDirection.NONE]         -> Auto       (free 90° rotation for max sheet yield)
 */
@Composable
fun GrainDirectionToggleCard(
    currentGrain: GrainDirection,
    onSelectGrain: (GrainDirection) -> Unit,
    modifier: Modifier = Modifier,
    selectedPartsCount: Int = 1,
    onApplyToAllSelected: ((GrainDirection) -> Unit)? = null,
    testTagPrefix: String = "grain_toggle"
) {
    val statusLabel = when (currentGrain) {
        GrainDirection.ALONG_WIDTH -> stringResource(R.string.cut_grain_horizontal)
        GrainDirection.ALONG_LENGTH -> stringResource(R.string.cut_grain_vertical)
        GrainDirection.NONE -> stringResource(R.string.cut_grain_auto)
    }
    val hintText = if (currentGrain == GrainDirection.NONE) {
        stringResource(R.string.grain_auto_hint)
    } else {
        stringResource(R.string.grain_direction_cut_hint)
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Texture,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.grain_direction_label),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (currentGrain == GrainDirection.NONE) {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    }
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (currentGrain == GrainDirection.NONE) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // Segmented Horizontal / Vertical / Auto Toggle
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GrainToggleSegment(
                        label = stringResource(R.string.cut_grain_horizontal),
                        selected = currentGrain == GrainDirection.ALONG_WIDTH,
                        iconContent = { tint -> GrainLinesIcon(vertical = false, color = tint) },
                        onClick = { onSelectGrain(GrainDirection.ALONG_WIDTH) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("${testTagPrefix}_horizontal")
                    )
                    GrainToggleSegment(
                        label = stringResource(R.string.cut_grain_vertical),
                        selected = currentGrain == GrainDirection.ALONG_LENGTH,
                        iconContent = { tint -> GrainLinesIcon(vertical = true, color = tint) },
                        onClick = { onSelectGrain(GrainDirection.ALONG_LENGTH) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("${testTagPrefix}_vertical")
                    )
                    GrainToggleSegment(
                        label = stringResource(R.string.cut_grain_auto),
                        selected = currentGrain == GrainDirection.NONE,
                        iconContent = { tint ->
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        onClick = { onSelectGrain(GrainDirection.NONE) },
                        modifier = Modifier
                            .weight(0.78f)
                            .testTag("${testTagPrefix}_auto")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = hintText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                if (selectedPartsCount > 1 && onApplyToAllSelected != null) {
                    TextButton(
                        onClick = { onApplyToAllSelected(currentGrain) },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("${testTagPrefix}_apply_multi_btn")
                    ) {
                        Text(
                            text = stringResource(R.string.grain_apply_multi_btn, selectedPartsCount),
                            style = MaterialTheme.typography.labelSmall,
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

@Composable
private fun GrainToggleSegment(
    label: String,
    selected: Boolean,
    iconContent: @Composable (Color) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
    val fgColor = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            iconContent(fgColor)
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = fgColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GrainLinesIcon(
    vertical: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(14.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 1.6.dp.toPx()
        if (vertical) {
            drawLine(color, Offset(w * 0.22f, h * 0.14f), Offset(w * 0.22f, h * 0.86f), stroke, StrokeCap.Round)
            drawLine(color, Offset(w * 0.50f, h * 0.08f), Offset(w * 0.50f, h * 0.92f), stroke, StrokeCap.Round)
            drawLine(color, Offset(w * 0.78f, h * 0.14f), Offset(w * 0.78f, h * 0.86f), stroke, StrokeCap.Round)
        } else {
            drawLine(color, Offset(w * 0.14f, h * 0.22f), Offset(w * 0.86f, h * 0.22f), stroke, StrokeCap.Round)
            drawLine(color, Offset(w * 0.08f, h * 0.50f), Offset(w * 0.92f, h * 0.50f), stroke, StrokeCap.Round)
            drawLine(color, Offset(w * 0.14f, h * 0.78f), Offset(w * 0.86f, h * 0.78f), stroke, StrokeCap.Round)
        }
    }
}
