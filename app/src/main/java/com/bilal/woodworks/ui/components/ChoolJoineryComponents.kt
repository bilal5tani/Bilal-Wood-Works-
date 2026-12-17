package com.bilal.woodworks.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.domain.calc.ChoolJointType
import com.bilal.woodworks.domain.calc.FrameJoineryEngine
import com.bilal.woodworks.domain.calc.TouchJoinCandidate
import com.bilal.woodworks.domain.model.ChoolJointOverrideMode
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.JoineryConnectMode
import com.bilal.woodworks.domain.model.JoineryPresetTemplate
import com.bilal.woodworks.domain.model.WoodPart

@Composable
fun joineryTemplateDisplayName(template: JoineryPresetTemplate): String = when (template) {
    JoineryPresetTemplate.AUTO_SMART -> stringResource(R.string.joinery_template_auto_smart)
    JoineryPresetTemplate.MORTISE_TENON -> stringResource(R.string.joinery_template_mortise_tenon)
    JoineryPresetTemplate.HALF_LAP -> stringResource(R.string.joinery_template_half_lap)
    JoineryPresetTemplate.DOVETAIL -> stringResource(R.string.joinery_template_dovetail)
    JoineryPresetTemplate.DADO_HOUSING -> stringResource(R.string.joinery_template_dado)
}

@Composable
fun joineryTemplateDescription(template: JoineryPresetTemplate): String = when (template) {
    JoineryPresetTemplate.AUTO_SMART -> stringResource(R.string.joinery_template_auto_smart_desc)
    JoineryPresetTemplate.MORTISE_TENON -> stringResource(R.string.joinery_template_mortise_tenon_desc)
    JoineryPresetTemplate.HALF_LAP -> stringResource(R.string.joinery_template_half_lap_desc)
    JoineryPresetTemplate.DOVETAIL -> stringResource(R.string.joinery_template_dovetail_desc)
    JoineryPresetTemplate.DADO_HOUSING -> stringResource(R.string.joinery_template_dado_desc)
}

@Composable
fun choolJointTypeDisplayName(jointType: ChoolJointType): String = when (jointType) {
    ChoolJointType.MORTISE_TENON -> stringResource(R.string.joinery_template_mortise_tenon)
    ChoolJointType.HALF_LAP -> stringResource(R.string.joinery_template_half_lap)
    ChoolJointType.DOVETAIL -> stringResource(R.string.joinery_template_dovetail)
    ChoolJointType.DADO_HOUSING -> stringResource(R.string.joinery_template_dado)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JoineryPresetTemplateChips(
    selectedTemplate: JoineryPresetTemplate,
    onSelectTemplate: (JoineryPresetTemplate) -> Unit,
    testTagPrefix: String = "joinery_template",
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = stringResource(R.string.joinery_preset_template_label),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = joineryTemplateDescription(selectedTemplate),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            JoineryPresetTemplate.entries.forEach { preset ->
                FilterChip(
                    selected = selectedTemplate == preset,
                    onClick = { onSelectTemplate(preset) },
                    label = {
                        Text(
                            text = joineryTemplateDisplayName(preset),
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("${testTagPrefix}_${preset.name.lowercase()}")
                )
            }
        }
    }
}

@Composable
fun ChoolJoinAssignmentDialog(
    candidate: TouchJoinCandidate,
    defaultTemplate: JoineryPresetTemplate = JoineryPresetTemplate.AUTO_SMART,
    onAssignTenonMortise: (tenonPartId: String, mortisePartId: String, template: JoineryPresetTemplate) -> Unit,
    onSetPlainButt: (partIdA: String, partIdB: String) -> Unit,
    onDismiss: () -> Unit
) {
    val firstIsA = candidate.suggestedTenonPartId == candidate.partA.id
    val primaryTenon = if (firstIsA) candidate.partA else candidate.partB
    val primaryMortise = if (firstIsA) candidate.partB else candidate.partA
    var selectedTemplate by remember(
        candidate.partA.id,
        candidate.partB.id,
        candidate.existingAssignment,
        defaultTemplate
    ) {
        mutableStateOf(
            candidate.existingAssignment?.template?.takeIf { it != JoineryPresetTemplate.AUTO_SMART }
                ?: defaultTemplate
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Build,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = stringResource(R.string.chool_setup_dialog_title),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.chool_setup_dialog_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                JoineryPresetTemplateChips(
                    selectedTemplate = selectedTemplate,
                    onSelectTemplate = { selectedTemplate = it },
                    testTagPrefix = "chool_dialog_template"
                )

                Button(
                    onClick = { onAssignTenonMortise(primaryTenon.id, primaryMortise.id, selectedTemplate) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("chool_dialog_option_primary")
                ) {
                    Text(
                        text = stringResource(
                            R.string.chool_option_tenon_on_to_hole_in,
                            primaryTenon.name,
                            primaryMortise.name
                        ),
                        maxLines = 2
                    )
                }

                FilledTonalButton(
                    onClick = { onAssignTenonMortise(primaryMortise.id, primaryTenon.id, selectedTemplate) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("chool_dialog_option_swapped")
                ) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            R.string.chool_option_tenon_on_to_hole_in,
                            primaryMortise.name,
                            primaryTenon.name
                        ),
                        maxLines = 2
                    )
                }

                OutlinedButton(
                    onClick = { onSetPlainButt(candidate.partA.id, candidate.partB.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("chool_dialog_option_plain_butt")
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.chool_option_plain_butt), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JoineryConnectModeSelector(
    selectedMode: JoineryConnectMode,
    onSelectMode: (JoineryConnectMode) -> Unit,
    selectedTemplate: JoineryPresetTemplate = JoineryPresetTemplate.AUTO_SMART,
    onSelectTemplate: (JoineryPresetTemplate) -> Unit = {},
    onAutoConnectAllTouching: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.joinery_connect_mode_label),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = stringResource(
                if (selectedMode == JoineryConnectMode.AUTO_SMART) {
                    R.string.joinery_mode_auto_smart_desc
                } else {
                    R.string.joinery_mode_manual_desc
                }
            ),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = selectedMode == JoineryConnectMode.AUTO_SMART,
                onClick = { onSelectMode(JoineryConnectMode.AUTO_SMART) },
                label = { Text(stringResource(R.string.joinery_mode_auto_smart), maxLines = 1, softWrap = false) },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("joinery_mode_auto_chip")
            )
            FilterChip(
                selected = selectedMode == JoineryConnectMode.MANUAL,
                onClick = { onSelectMode(JoineryConnectMode.MANUAL) },
                label = { Text(stringResource(R.string.joinery_mode_manual), maxLines = 1, softWrap = false) },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("joinery_mode_manual_chip")
            )
        }

        JoineryPresetTemplateChips(
            selectedTemplate = selectedTemplate,
            onSelectTemplate = onSelectTemplate,
            testTagPrefix = "joinery_preset_chip"
        )

        if (onAutoConnectAllTouching != null) {
            OutlinedButton(
                onClick = onAutoConnectAllTouching,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("joinery_auto_connect_all_btn")
            ) {
                Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.joinery_auto_connect_all_btn), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun SelectedPartChoolJoineryCard(
    design: DesignModel,
    selectedPart: WoodPart,
    joineryConnectMode: JoineryConnectMode,
    defaultJoineryTemplate: JoineryPresetTemplate = JoineryPresetTemplate.AUTO_SMART,
    isPeekActive: Boolean,
    onTogglePeek: () -> Unit,
    onSwapJoint: (tenonPartId: String, mortisePartId: String) -> Unit,
    onSetPlainButt: (partIdA: String, partIdB: String) -> Unit,
    onOpenSetupDialog: (TouchJoinCandidate) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeJoints = remember(design, selectedPart.id, joineryConnectMode, defaultJoineryTemplate) {
        FrameJoineryEngine.extractFrameJoints(design, joineryConnectMode, defaultJoineryTemplate)
            .filter { it.tenonPartId == selectedPart.id || it.mortisePartId == selectedPart.id }
    }
    val touchingCandidates = remember(design, selectedPart.id) {
        FrameJoineryEngine.findAttachedJoinCandidates(design, focusPartId = selectedPart.id)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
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
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.chool_inspector_section_title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FilledTonalButton(
                    onClick = onTogglePeek,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("chool_peek_btn")
                ) {
                    Icon(
                        imageVector = if (isPeekActive) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(
                            if (isPeekActive) R.string.chool_peek_close_btn else R.string.chool_peek_open_btn
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            if (activeJoints.isEmpty() && touchingCandidates.isEmpty()) {
                Text(
                    text = stringResource(R.string.chool_no_touching_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val activePairKeys = activeJoints.map {
                    FrameJoineryEngine.canonicalPairKey(it.tenonPartId, it.mortisePartId)
                }.toSet()

                activeJoints.forEach { joint ->
                    val otherId = if (joint.tenonPartId == selectedPart.id) joint.mortisePartId else joint.tenonPartId
                    val candidate = touchingCandidates.firstOrNull {
                        FrameJoineryEngine.canonicalPairKey(it.partA.id, it.partB.id) ==
                            FrameJoineryEngine.canonicalPairKey(joint.tenonPartId, joint.mortisePartId)
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.chool_pair_active_badge,
                                    choolJointTypeDisplayName(joint.jointType),
                                    joint.tenonPartName,
                                    joint.mortisePartName
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = { onSwapJoint(joint.tenonPartId, joint.mortisePartId) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("chool_swap_${otherId}")
                                ) {
                                    Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.chool_swap_btn), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                }
                                if (candidate != null) {
                                    OutlinedButton(
                                        onClick = { onOpenSetupDialog(candidate) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("chool_setup_${otherId}")
                                    ) {
                                        Text(stringResource(R.string.chool_setup_btn), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { onSetPlainButt(joint.tenonPartId, joint.mortisePartId) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("chool_butt_${otherId}")
                                    ) {
                                        Text(stringResource(R.string.chool_option_plain_butt), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }

                touchingCandidates
                    .filter { cand ->
                        FrameJoineryEngine.canonicalPairKey(cand.partA.id, cand.partB.id) !in activePairKeys
                    }
                    .forEach { cand ->
                        val other = if (cand.partA.id == selectedPart.id) cand.partB else cand.partA
                        val isPlainButt = cand.existingAssignment?.mode == ChoolJointOverrideMode.PLAIN_BUTT
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(
                                        if (isPlainButt) R.string.chool_pair_butt_badge else R.string.chool_pair_unassigned_badge,
                                        selectedPart.name,
                                        other.name
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = { onOpenSetupDialog(cand) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("chool_assign_${other.id}")
                                ) {
                                    Text(stringResource(R.string.chool_setup_btn), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                }
                            }
                        }
                    }
            }
        }
    }
}
