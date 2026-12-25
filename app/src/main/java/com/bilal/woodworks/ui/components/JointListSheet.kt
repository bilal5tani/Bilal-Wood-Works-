package com.bilal.woodworks.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.domain.calc.FrameChoolJoint
import com.bilal.woodworks.domain.calc.JointExtractionResult
import com.bilal.woodworks.domain.model.JointWarning
import com.bilal.woodworks.domain.model.JointWarningKind
import com.bilal.woodworks.domain.units.UnitConverter
import com.bilal.woodworks.domain.units.UnitSystem
import kotlin.math.roundToInt

/**
 * Compact horizontal warning chip strip for non-standard tilts, gaps > tolerance,
 * weak tenons (< 6 mm), thin mortise walls, and invalid auto pairs.
 */
@Composable
fun JointWarningChipsRow(
    warnings: List<JointWarning>,
    onTapWarning: ((JointWarning) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (warnings.isEmpty()) return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        warnings.take(8).forEachIndexed { idx, warning ->
            val label = when (warning.kind) {
                JointWarningKind.NON_STANDARD_TILT -> stringResource(R.string.joint_warn_tilt)
                JointWarningKind.GAP_EXCEEDS_TOLERANCE -> stringResource(R.string.joint_warn_gap)
                JointWarningKind.TENON_TOO_THIN -> stringResource(R.string.joint_warn_thin_tenon)
                JointWarningKind.MORTISE_WALL_TOO_THIN -> stringResource(R.string.joint_warn_thin_wall)
                JointWarningKind.NO_VALID_AUTO_JOINT -> stringResource(R.string.joint_warn_no_valid)
                JointWarningKind.INVALID_JOINT_GEOMETRY -> stringResource(R.string.joint_warn_invalid_geometry)
            }
            val bgColor = when (warning.kind) {
                JointWarningKind.TENON_TOO_THIN,
                JointWarningKind.MORTISE_WALL_TOO_THIN,
                JointWarningKind.INVALID_JOINT_GEOMETRY -> MaterialTheme.colorScheme.errorContainer
                else -> MaterialTheme.colorScheme.tertiaryContainer
            }
            val fgColor = when (warning.kind) {
                JointWarningKind.TENON_TOO_THIN,
                JointWarningKind.MORTISE_WALL_TOO_THIN,
                JointWarningKind.INVALID_JOINT_GEOMETRY -> MaterialTheme.colorScheme.onErrorContainer
                else -> MaterialTheme.colorScheme.onTertiaryContainer
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = bgColor,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable(enabled = onTapWarning != null) { onTapWarning?.invoke(warning) }
                    .testTag("joint_warning_chip_${warning.kind.name.lowercase()}_$idx")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = fgColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "$label · ${warning.partName}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = fgColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Full Joint List ModalBottomSheet listing every joint in the design (part A -> part B,
 * type, dimensions, "Why this joint?" note), skipped parts, warnings, one-tap
 * "Connect All Touching", Swap Chool/Saal, and tap-to-focus in 3D.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JointListBottomSheet(
    result: JointExtractionResult,
    unitSystem: UnitSystem,
    onDismiss: () -> Unit,
    onFocusJoint: (FrameChoolJoint) -> Unit,
    onSwapJoint: (tenonPartId: String, mortisePartId: String) -> Unit,
    onConnectAllTouching: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val distinctTypes = result.joints.map { it.jointType }.distinct().size

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("joint_list_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.joint_list_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.joint_list_subtitle, result.joints.size, distinctTypes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = onConnectAllTouching,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("joint_list_connect_all_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Link,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(
                        text = stringResource(R.string.joint_connect_all_btn),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (result.warnings.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.joint_list_warnings_header, result.warnings.size),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.error
                )
                JointWarningChipsRow(warnings = result.warnings)
            }

            if (result.skippedParts.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.joint_list_skipped_header, result.skippedParts.size),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        result.skippedParts.forEach { skipped ->
                            Text(
                                text = "• ${skipped.partName}: ${skipped.reason}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (result.joints.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.joint_list_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(result.joints, key = { it.id }) { joint ->
                        val depthStr = UnitConverter.format(joint.tenonDepthMm, unitSystem)
                        val widthStr = UnitConverter.format(joint.tenonWidthMm, unitSystem)
                        val thkStr = "${joint.tenonThicknessMm.roundToInt()}mm"
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onFocusJoint(joint) }
                                .testTag("joint_list_item_${joint.id}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${joint.tenonPartName} → ${joint.mortisePartName}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = woodJointLabel(joint.jointType),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Size: $depthStr × $widthStr × $thkStr  ·  Axis: ${joint.cutAxis.name}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (joint.selectionReason.isNotBlank()) {
                                    Text(
                                        text = "${stringResource(R.string.joint_picker_why_label)} ${joint.selectionReason}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = { onFocusJoint(joint) },
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("joint_focus_btn_${joint.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CenterFocusStrong,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.size(4.dp))
                                        Text(
                                            text = stringResource(R.string.pending_quotes_open_3d),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                    if (joint.jointType.spec.supportsTenonSwap) {
                                        OutlinedButton(
                                            onClick = { onSwapJoint(joint.tenonPartId, joint.mortisePartId) },
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("joint_swap_btn_${joint.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.SwapHoriz,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.size(4.dp))
                                            Text(
                                                text = stringResource(R.string.joint_picker_swap_chool_saal),
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
