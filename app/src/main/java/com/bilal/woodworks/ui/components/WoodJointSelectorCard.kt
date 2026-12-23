package com.bilal.woodworks.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.domain.model.MaterialCategory
import com.bilal.woodworks.domain.model.WoodJointType
import com.bilal.woodworks.domain.model.WoodPart

/**
 * Returns true for structural wooden/sheet parts where woodworking joint specs apply.
 */
fun supportsWoodJointType(part: WoodPart): Boolean =
    part.materialCategory == MaterialCategory.SHEET ||
        part.materialCategory == MaterialCategory.SOLID_WOOD

@Composable
fun woodJointLabel(jointType: WoodJointType): String = when (jointType) {
    WoodJointType.NONE -> stringResource(R.string.joint_type_none)
    WoodJointType.DOWEL -> stringResource(R.string.joint_type_dowel)
    WoodJointType.MORTISE_TENON -> stringResource(R.string.joint_type_mortise_tenon)
    WoodJointType.BISCUIT -> stringResource(R.string.joint_type_biscuit)
    WoodJointType.POCKET_HOLE -> stringResource(R.string.joint_type_pocket_hole)
}

@Composable
fun woodJointShortLabel(jointType: WoodJointType): String = when (jointType) {
    WoodJointType.NONE -> stringResource(R.string.joint_type_none)
    WoodJointType.DOWEL -> stringResource(R.string.joint_type_dowel)
    WoodJointType.MORTISE_TENON -> stringResource(R.string.joint_type_mortise_tenon_short)
    WoodJointType.BISCUIT -> stringResource(R.string.joint_type_biscuit)
    WoodJointType.POCKET_HOLE -> stringResource(R.string.joint_type_pocket_hole_short)
}

@Composable
fun woodJointSpecHint(jointType: WoodJointType): String = when (jointType) {
    WoodJointType.NONE -> stringResource(R.string.joint_spec_none)
    WoodJointType.DOWEL -> stringResource(R.string.joint_spec_dowel)
    WoodJointType.MORTISE_TENON -> stringResource(R.string.joint_spec_mortise_tenon)
    WoodJointType.BISCUIT -> stringResource(R.string.joint_spec_biscuit)
    WoodJointType.POCKET_HOLE -> stringResource(R.string.joint_spec_pocket_hole)
}

/**
 * Woodworking joint type specification card (None / Dowel / Mortise & Tenon / Biscuit / Pocket Hole)
 * matching [GrainDirectionToggleCard] aesthetics and feeding directly into cut list displays & workshop PDF.
 */
@Composable
fun WoodJointSelectorCard(
    currentJoint: WoodJointType,
    onSelectJoint: (WoodJointType) -> Unit,
    modifier: Modifier = Modifier,
    selectedPartsCount: Int = 1,
    onApplyToAllSelected: ((WoodJointType) -> Unit)? = null,
    testTagPrefix: String = "joint_selector"
) {
    val activeLabel = woodJointLabel(currentJoint)
    val hintText = woodJointSpecHint(currentJoint)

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
                        imageVector = Icons.Default.Build,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.joint_type_label),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (currentJoint == WoodJointType.NONE) {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    }
                ) {
                    Text(
                        text = activeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (currentJoint == WoodJointType.NONE) {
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WoodJointType.entries.forEach { joint ->
                    val selected = currentJoint == joint
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectJoint(joint) },
                        label = {
                            Text(
                                text = woodJointLabel(joint),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("${testTagPrefix}_${joint.name.lowercase()}")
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
                        onClick = { onApplyToAllSelected(currentJoint) },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("${testTagPrefix}_apply_multi_btn")
                    ) {
                        Text(
                            text = stringResource(R.string.joint_apply_multi_btn, selectedPartsCount),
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
