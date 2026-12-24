package com.bilal.woodworks.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlignHorizontalCenter
import androidx.compose.material.icons.filled.AlignHorizontalLeft
import androidx.compose.material.icons.filled.AlignHorizontalRight
import androidx.compose.material.icons.filled.AlignVerticalBottom
import androidx.compose.material.icons.filled.AlignVerticalCenter
import androidx.compose.material.icons.filled.AlignVerticalTop
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HorizontalDistribute
import androidx.compose.material.icons.filled.VerticalAlignBottom
import androidx.compose.material.icons.filled.VerticalAlignCenter
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material.icons.filled.VerticalDistribute
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.domain.calc.PartAlignAction
import com.bilal.woodworks.domain.calc.PartDistributeAxis
import com.bilal.woodworks.ui.theme.LocalGlassStyle

private val AlignAxisXColor = Color(0xFFEF4444)
private val AlignAxisYColor = Color(0xFF22C55E)
private val AlignAxisZColor = Color(0xFF3B82F6)

/**
 * Compact toolbar button + anchored multi-action popover for aligning 2+ selected parts
 * along X/Y/Z and evenly distributing 3+ selected parts by clear gap or center spacing.
 * Stays open after tapping an action so carpenters can chain alignments (e.g., Bottom + Left + Space X).
 */
@Composable
internal fun AlignDistributeToolbarButton(
    selectedCount: Int,
    onAlign: (PartAlignAction) -> Unit,
    onDistribute: (PartDistributeAxis, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    if (selectedCount < 2) return
    val haptics = LocalHapticFeedback.current
    var expanded by remember { mutableStateOf(false) }
    var equalCentersMode by remember { mutableStateOf(false) }
    val canDistribute = selectedCount >= 3

    Box(modifier = modifier) {
        val glass = LocalGlassStyle.current
        Surface(
            onClick = { expanded = true },
            color = if (expanded) MaterialTheme.colorScheme.primary else glass.accentTintColor,
            contentColor = if (expanded) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onPrimaryContainer,
            border = if (expanded) null else glass.accentBorderStroke(MaterialTheme.colorScheme.primary, 1.dp),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .height(32.dp)
                .testTag("viewer_align_distribute_btn")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AlignHorizontalLeft,
                    contentDescription = stringResource(R.string.tooltip_align_distribute),
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = stringResource(R.string.tool_align_distribute),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = LocalGlassStyle.current.dropdownColor,
            modifier = Modifier
                .width(292.dp)
                .testTag("align_distribute_menu")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.align_section_title, selectedCount),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { expanded = false },
                        modifier = Modifier.testTag("align_menu_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.action_cancel),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Horizontal (X)
                AlignAxisRow(
                    axisTitle = stringResource(R.string.align_axis_x),
                    axisColor = AlignAxisXColor
                ) {
                    AlignOptionButton(
                        icon = Icons.Default.AlignHorizontalLeft,
                        label = stringResource(R.string.align_left),
                        testTag = "align_left_btn",
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAlign(PartAlignAction.LEFT)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    AlignOptionButton(
                        icon = Icons.Default.AlignHorizontalCenter,
                        label = stringResource(R.string.align_center_x),
                        testTag = "align_center_x_btn",
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAlign(PartAlignAction.CENTER_X)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    AlignOptionButton(
                        icon = Icons.Default.AlignHorizontalRight,
                        label = stringResource(R.string.align_right),
                        testTag = "align_right_btn",
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAlign(PartAlignAction.RIGHT)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Vertical (Y)
                AlignAxisRow(
                    axisTitle = stringResource(R.string.align_axis_y),
                    axisColor = AlignAxisYColor
                ) {
                    AlignOptionButton(
                        icon = Icons.Default.AlignVerticalBottom,
                        label = stringResource(R.string.align_bottom),
                        testTag = "align_bottom_btn",
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAlign(PartAlignAction.BOTTOM)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    AlignOptionButton(
                        icon = Icons.Default.AlignVerticalCenter,
                        label = stringResource(R.string.align_center_y),
                        testTag = "align_center_y_btn",
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAlign(PartAlignAction.CENTER_Y)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    AlignOptionButton(
                        icon = Icons.Default.AlignVerticalTop,
                        label = stringResource(R.string.align_top),
                        testTag = "align_top_btn",
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAlign(PartAlignAction.TOP)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Depth (Z)
                AlignAxisRow(
                    axisTitle = stringResource(R.string.align_axis_z),
                    axisColor = AlignAxisZColor
                ) {
                    AlignOptionButton(
                        icon = Icons.Default.VerticalAlignTop,
                        label = stringResource(R.string.align_back),
                        testTag = "align_back_btn",
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAlign(PartAlignAction.BACK)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    AlignOptionButton(
                        icon = Icons.Default.VerticalAlignCenter,
                        label = stringResource(R.string.align_center_z),
                        testTag = "align_center_z_btn",
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAlign(PartAlignAction.CENTER_Z)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    AlignOptionButton(
                        icon = Icons.Default.VerticalAlignBottom,
                        label = stringResource(R.string.align_front),
                        testTag = "align_front_btn",
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAlign(PartAlignAction.FRONT)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                // Equal Distribution section
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.distribute_section_title),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (!canDistribute) {
                        Text(
                            text = stringResource(R.string.distribute_need_three),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = !equalCentersMode,
                            enabled = canDistribute,
                            onClick = { equalCentersMode = false },
                            label = {
                                Text(
                                    text = stringResource(R.string.distribute_mode_gap),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("distribute_mode_gap_chip")
                        )
                        FilterChip(
                            selected = equalCentersMode,
                            enabled = canDistribute,
                            onClick = { equalCentersMode = true },
                            label = {
                                Text(
                                    text = stringResource(R.string.distribute_mode_centers),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("distribute_mode_centers_chip")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DistributeOptionButton(
                            icon = Icons.Default.HorizontalDistribute,
                            label = stringResource(R.string.distribute_x),
                            accent = AlignAxisXColor,
                            enabled = canDistribute,
                            testTag = "distribute_x_btn",
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDistribute(PartDistributeAxis.X, equalCentersMode)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        DistributeOptionButton(
                            icon = Icons.Default.VerticalDistribute,
                            label = stringResource(R.string.distribute_y),
                            accent = AlignAxisYColor,
                            enabled = canDistribute,
                            testTag = "distribute_y_btn",
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDistribute(PartDistributeAxis.Y, equalCentersMode)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        DistributeOptionButton(
                            icon = Icons.Default.VerticalDistribute,
                            label = stringResource(R.string.distribute_z),
                            accent = AlignAxisZColor,
                            enabled = canDistribute,
                            testTag = "distribute_z_btn",
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDistribute(PartDistributeAxis.Z, equalCentersMode)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AlignAxisRow(
    axisTitle: String,
    axisColor: Color,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = axisTitle,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = axisColor
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            content = content
        )
    }
}

@Composable
private fun AlignOptionButton(
    icon: ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(PaddingValues(horizontal = 6.dp, vertical = 6.dp)),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DistributeOptionButton(
    icon: ImageVector,
    label: String,
    accent: Color,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        color = if (enabled) accent.copy(alpha = 0.12f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            width = 0.9.dp,
            color = if (enabled) accent.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
        ),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(PaddingValues(horizontal = 6.dp, vertical = 6.dp)),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
