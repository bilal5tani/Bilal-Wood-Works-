package com.bilal.woodworks.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bilal.woodworks.R
import com.bilal.woodworks.core.joinery.JointFilterLogic
import com.bilal.woodworks.domain.calc.FrameChoolJoint
import com.bilal.woodworks.domain.calc.FrameJoineryEngine
import com.bilal.woodworks.domain.calc.JointRuleEngine
import com.bilal.woodworks.domain.calc.TouchJoinCandidate
import com.bilal.woodworks.domain.model.ChoolJointOverrideMode
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.JointCatalog
import com.bilal.woodworks.domain.model.JointGeometryKind
import com.bilal.woodworks.domain.model.JointGroup
import com.bilal.woodworks.domain.model.JointType
import com.bilal.woodworks.domain.model.JoineryConnectMode
import com.bilal.woodworks.domain.model.MaterialCategory
import com.bilal.woodworks.domain.model.ProductSpec
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.units.UnitConverter
import com.bilal.woodworks.domain.units.UnitSystem
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import java.util.Locale

@Composable
fun joineryTemplateDisplayName(jointType: JointType?): String =
    if (jointType == null) stringResource(R.string.joint_picker_auto) else woodJointLabel(jointType)

@Composable
fun joineryTemplateDescription(jointType: JointType?): String =
    if (jointType == null) stringResource(R.string.joinery_template_auto_smart_desc) else woodJointSpecHint(jointType)

@Composable
fun choolJointTypeDisplayName(jointType: JointType): String = woodJointLabel(jointType)

@Composable
fun JoineryPresetTemplateChips(
    selectedJointType: JointType?,
    onSelectJointType: (JointType?) -> Unit,
    testTagPrefix: String = "joinery_template",
    presetChoices: List<JointType?> = JointFilterLogic.quickPresetChoices,
    modifier: Modifier = Modifier
) {
    com.bilal.woodworks.core.joinery.JointPicker(
        currentJoint = selectedJointType ?: JointType.BUTT,
        onSelectJoint = { joint -> onSelectJointType(joint) },
        mode = com.bilal.woodworks.core.joinery.JointPickerMode.PRESET_CHIPS,
        autoModeSelected = selectedJointType == null,
        onSelectAutoMode = { onSelectJointType(null) },
        presetChoices = presetChoices,
        onSelectNullableJoint = onSelectJointType,
        testTagPrefix = testTagPrefix,
        modifier = modifier
    )
}

private enum class JointDirectionChoice {
    PRIMARY,
    SWAPPED,
    PLAIN_BUTT
}

private fun mmToUnitInputValue(mm: Double, unitSystem: UnitSystem): Double = when (unitSystem) {
    UnitSystem.MM -> mm
    UnitSystem.CM -> mm / 10.0
    UnitSystem.INCHES_SUTAR, UnitSystem.FEET_INCHES_SUTAR -> mm / 25.4
}

private fun unitInputValueToMm(value: Double, unitSystem: UnitSystem): Double = when (unitSystem) {
    UnitSystem.MM -> value
    UnitSystem.CM -> value * 10.0
    UnitSystem.INCHES_SUTAR, UnitSystem.FEET_INCHES_SUTAR -> value * 25.4
}

private fun tenonInputSuffix(unitSystem: UnitSystem): String = when (unitSystem) {
    UnitSystem.MM -> "mm"
    UnitSystem.CM -> "cm"
    UnitSystem.INCHES_SUTAR, UnitSystem.FEET_INCHES_SUTAR -> "in"
}

private fun formatTenonInputText(mm: Double, unitSystem: UnitSystem): String {
    val v = mmToUnitInputValue(mm, unitSystem)
    return when (unitSystem) {
        UnitSystem.MM -> String.format(Locale.ENGLISH, "%.1f", v).removeSuffix(".0")
        UnitSystem.CM -> String.format(Locale.ENGLISH, "%.2f", v).trimEnd('0').trimEnd('.')
        UnitSystem.INCHES_SUTAR, UnitSystem.FEET_INCHES_SUTAR ->
            String.format(Locale.ENGLISH, "%.2f", v).trimEnd('0').trimEnd('.')
    }
}

@Composable
fun ChoolJoinAssignmentDialog(
    candidate: TouchJoinCandidate,
    defaultJointType: JointType? = null,
    activeUnit: UnitSystem = UnitSystem.FEET_INCHES_SUTAR,
    contactToleranceMm: Double = FrameJoineryEngine.DEFAULT_CONTACT_TOLERANCE_MM,
    onAssignTenonMortise: (
        tenonPartId: String,
        mortisePartId: String,
        jointType: JointType?,
        customTenonDepthMm: Double?,
        customTenonWidthMm: Double?,
        customTenonThicknessMm: Double?
    ) -> Unit,
    onSetPlainButt: (partIdA: String, partIdB: String) -> Unit,
    onDismiss: () -> Unit
) {
    val firstIsA = candidate.suggestedTenonPartId == candidate.partA.id
    val primaryTenon = if (firstIsA) candidate.partA else candidate.partB
    val primaryMortise = if (firstIsA) candidate.partB else candidate.partA
    val existing = candidate.existingAssignment
    val involvesSheet = candidate.partA.materialCategory == MaterialCategory.SHEET ||
        candidate.partB.materialCategory == MaterialCategory.SHEET

    var selectedJointType by remember(
        candidate.partA.id,
        candidate.partB.id,
        existing,
        defaultJointType,
        involvesSheet
    ) {
        val raw = existing?.resolvedJointType?.takeIf { it != JointType.BUTT }
            ?: defaultJointType
        val sanitized = if (involvesSheet && raw != null && raw.spec.requiresSolidWood) {
            JointCatalog.defaultSheetFastener(candidate.partA, candidate.partB)
        } else {
            raw
        }
        mutableStateOf(sanitized)
    }

    var directionChoice by remember(candidate.partA.id, candidate.partB.id, existing) {
        mutableStateOf(
            when {
                existing == null -> JointDirectionChoice.PRIMARY
                existing.mode == ChoolJointOverrideMode.PLAIN_BUTT -> JointDirectionChoice.PLAIN_BUTT
                existing.tenonPartId == primaryMortise.id -> JointDirectionChoice.SWAPPED
                else -> JointDirectionChoice.PRIMARY
            }
        )
    }

    val activeTenonPart = if (directionChoice == JointDirectionChoice.SWAPPED) primaryMortise else primaryTenon
    val activeMortisePart = if (directionChoice == JointDirectionChoice.SWAPPED) primaryTenon else primaryMortise

    val autoPreview = remember(
        candidate.partA,
        candidate.partB,
        activeTenonPart.id,
        activeMortisePart.id,
        selectedJointType,
        contactToleranceMm
    ) {
        FrameJoineryEngine.computeDefaultJointPreview(
            partA = candidate.partA,
            partB = candidate.partB,
            tenonPartId = activeTenonPart.id,
            mortisePartId = activeMortisePart.id,
            requestedType = selectedJointType,
            contactToleranceMm = contactToleranceMm
        )
    }

    val (maxDepthMm, maxWidthMm, maxThicknessMm) = remember(
        candidate.partA,
        candidate.partB,
        activeTenonPart.id,
        activeMortisePart.id,
        selectedJointType,
        contactToleranceMm
    ) {
        FrameJoineryEngine.computeEditableTenonLimits(
            partA = candidate.partA,
            partB = candidate.partB,
            tenonPartId = activeTenonPart.id,
            mortisePartId = activeMortisePart.id,
            requestedType = selectedJointType,
            contactToleranceMm = contactToleranceMm
        )
    }

    val autoDepthMm = (autoPreview?.tenonDepthMm ?: 25.0).coerceIn(4.0, maxDepthMm)
    val autoWidthMm = (autoPreview?.tenonWidthMm ?: 30.0).coerceIn(4.0, maxWidthMm)
    val autoThicknessMm = (autoPreview?.tenonThicknessMm ?: 12.0).coerceIn(3.0, maxThicknessMm)

    var useCustomDims by remember(candidate.partA.id, candidate.partB.id, existing) {
        mutableStateOf(
            existing?.customTenonDepthMm != null ||
                existing?.customTenonWidthMm != null ||
                existing?.customTenonThicknessMm != null
        )
    }

    var depthText by remember(candidate.partA.id, candidate.partB.id, activeUnit) {
        mutableStateOf(formatTenonInputText(existing?.customTenonDepthMm ?: autoDepthMm, activeUnit))
    }
    var widthText by remember(candidate.partA.id, candidate.partB.id, activeUnit) {
        mutableStateOf(formatTenonInputText(existing?.customTenonWidthMm ?: autoWidthMm, activeUnit))
    }
    var thicknessText by remember(candidate.partA.id, candidate.partB.id, activeUnit) {
        mutableStateOf(formatTenonInputText(existing?.customTenonThicknessMm ?: autoThicknessMm, activeUnit))
    }

    // Keep text fields synced to auto dimensions when switching template/direction while not customized
    LaunchedEffect(autoDepthMm, autoWidthMm, autoThicknessMm, useCustomDims, activeUnit) {
        if (!useCustomDims) {
            depthText = formatTenonInputText(autoDepthMm, activeUnit)
            widthText = formatTenonInputText(autoWidthMm, activeUnit)
            thicknessText = formatTenonInputText(autoThicknessMm, activeUnit)
        }
    }

    val parsedDepthMm = depthText.toDoubleOrNull()?.let { unitInputValueToMm(it, activeUnit) } ?: autoDepthMm
    val parsedWidthMm = widthText.toDoubleOrNull()?.let { unitInputValueToMm(it, activeUnit) } ?: autoWidthMm
    val parsedThicknessMm = thicknessText.toDoubleOrNull()?.let { unitInputValueToMm(it, activeUnit) } ?: autoThicknessMm

    val previewDepthMm = parsedDepthMm.coerceIn(4.0, maxDepthMm)
    val previewWidthMm = parsedWidthMm.coerceIn(4.0, maxWidthMm)
    val previewThicknessMm = parsedThicknessMm.coerceIn(3.0, maxThicknessMm)

    val unitSuffix = tenonInputSuffix(activeUnit)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        com.bilal.woodworks.ui.theme.RegisterDialogBackdropBlur()
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = 520.dp),
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 16.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Build,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.chool_setup_dialog_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.chool_setup_dialog_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.action_cancel),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Section 1: Joint Template
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.chool_dialog_section_template),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            JoineryPresetTemplateChips(
                                selectedJointType = selectedJointType,
                                onSelectJointType = { selectedJointType = it },
                                presetChoices = if (involvesSheet) {
                                    JointFilterLogic.sheetQuickPresetChoices
                                } else {
                                    JointFilterLogic.quickPresetChoices
                                },
                                testTagPrefix = "chool_dialog_template"
                            )
                            if (involvesSheet) {
                                Text(
                                    text = stringResource(R.string.sheet_joint_note),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Section 2: Joint Direction (Radio-style cards)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.chool_dialog_section_direction),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            JointDirectionCard(
                                selected = directionChoice == JointDirectionChoice.PRIMARY,
                                tenonName = primaryTenon.name,
                                mortiseName = primaryMortise.name,
                                isSwapped = false,
                                isPlainButt = false,
                                onClick = { directionChoice = JointDirectionChoice.PRIMARY },
                                testTag = "chool_dialog_option_primary"
                            )

                            JointDirectionCard(
                                selected = directionChoice == JointDirectionChoice.SWAPPED,
                                tenonName = primaryMortise.name,
                                mortiseName = primaryTenon.name,
                                isSwapped = true,
                                isPlainButt = false,
                                onClick = { directionChoice = JointDirectionChoice.SWAPPED },
                                testTag = "chool_dialog_option_swapped"
                            )

                            JointDirectionCard(
                                selected = directionChoice == JointDirectionChoice.PLAIN_BUTT,
                                tenonName = candidate.partA.name,
                                mortiseName = candidate.partB.name,
                                isSwapped = false,
                                isPlainButt = true,
                                onClick = { directionChoice = JointDirectionChoice.PLAIN_BUTT },
                                testTag = "chool_dialog_option_plain_butt"
                            )
                        }
                    }

                    // Section 3: Editable Tenon Dimensions (or Nail/Screw Fastener Spec Card for sheet/fastener joints)
                    val effectiveDialogJoint = selectedJointType
                        ?: autoPreview?.jointType
                        ?: if (involvesSheet) JointCatalog.defaultSheetFastener(activeTenonPart, activeMortisePart) else null
                    val isFastenerOrHardware = effectiveDialogJoint?.spec?.geometryKind == JointGeometryKind.FASTENER_PIN ||
                        effectiveDialogJoint?.spec?.geometryKind == JointGeometryKind.HARDWARE_BRACKET
                    AnimatedVisibility(visible = directionChoice != JointDirectionChoice.PLAIN_BUTT && isFastenerOrHardware) {
                        val fastenerType = effectiveDialogJoint ?: JointType.SCREW_AND_GLUE
                        val fastenerParams = remember(
                            fastenerType,
                            activeTenonPart.thicknessMm,
                            activeTenonPart.widthMm,
                            activeMortisePart.thicknessMm,
                            autoPreview?.tenonWidthMm
                        ) {
                            val contactLen = max(autoPreview?.tenonWidthMm ?: activeTenonPart.widthMm, 40.0)
                            JointRuleEngine.computeProportionParams(
                                type = fastenerType,
                                tenonThicknessMm = activeTenonPart.thicknessMm,
                                tenonWidthMm = activeTenonPart.widthMm,
                                mortiseThicknessMm = activeMortisePart.thicknessMm,
                                contactLengthMm = contactLen
                            )
                        }
                        val spec = fastenerType.spec
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chool_dialog_fastener_spec_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.fastener_spec_section_title),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = fastenerParams.summarySpecText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${stringResource(R.string.joint_picker_tools_label)} ${spec.toolSummary}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = spec.tipRomanUrdu,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    AnimatedVisibility(visible = directionChoice != JointDirectionChoice.PLAIN_BUTT && !isFastenerOrHardware) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.chool_dialog_section_tenon_dims),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (useCustomDims) {
                                                MaterialTheme.colorScheme.tertiaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.secondaryContainer
                                            }
                                        ) {
                                            Text(
                                                text = stringResource(
                                                    if (useCustomDims) R.string.chool_custom_dims_badge
                                                    else R.string.chool_auto_dims_badge
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (useCustomDims) {
                                                    MaterialTheme.colorScheme.onTertiaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSecondaryContainer
                                                },
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (useCustomDims) {
                                        TextButton(
                                            onClick = {
                                                useCustomDims = false
                                                depthText = formatTenonInputText(autoDepthMm, activeUnit)
                                                widthText = formatTenonInputText(autoWidthMm, activeUnit)
                                                thicknessText = formatTenonInputText(autoThicknessMm, activeUnit)
                                            },
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("chool_dialog_reset_dims_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = stringResource(R.string.chool_reset_auto_dims),
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                    }
                                }

                                // Live mini tenon/mortise cross-section preview
                                TenonMiniSchematic(
                                    depthMm = previewDepthMm,
                                    widthMm = previewWidthMm,
                                    thicknessMm = previewThicknessMm,
                                    maxDepthMm = maxDepthMm,
                                    activeUnit = activeUnit
                                )

                                Text(
                                    text = stringResource(R.string.chool_tenon_dims_hint),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TenonDimField(
                                        label = stringResource(R.string.chool_tenon_depth),
                                        value = depthText,
                                        unitSuffix = unitSuffix,
                                        formattedPreview = UnitConverter.format(previewDepthMm, activeUnit),
                                        rangeHint = stringResource(
                                            R.string.chool_edit_dims_hint,
                                            formatTenonInputText(4.0, activeUnit),
                                            "${formatTenonInputText(maxDepthMm, activeUnit)} $unitSuffix"
                                        ),
                                        onValueChange = { incoming ->
                                            val cleaned = incoming.filter { it.isDigit() || it == '.' }
                                            if (cleaned.count { it == '.' } <= 1) {
                                                depthText = cleaned
                                                useCustomDims = true
                                            }
                                        },
                                        testTag = "chool_tenon_depth_input",
                                        modifier = Modifier.weight(1f)
                                    )
                                    TenonDimField(
                                        label = stringResource(R.string.chool_tenon_width),
                                        value = widthText,
                                        unitSuffix = unitSuffix,
                                        formattedPreview = UnitConverter.format(previewWidthMm, activeUnit),
                                        rangeHint = stringResource(
                                            R.string.chool_edit_dims_hint,
                                            formatTenonInputText(4.0, activeUnit),
                                            "${formatTenonInputText(maxWidthMm, activeUnit)} $unitSuffix"
                                        ),
                                        onValueChange = { incoming ->
                                            val cleaned = incoming.filter { it.isDigit() || it == '.' }
                                            if (cleaned.count { it == '.' } <= 1) {
                                                widthText = cleaned
                                                useCustomDims = true
                                            }
                                        },
                                        testTag = "chool_tenon_width_input",
                                        modifier = Modifier.weight(1f)
                                    )
                                    TenonDimField(
                                        label = stringResource(R.string.chool_tenon_thickness),
                                        value = thicknessText,
                                        unitSuffix = unitSuffix,
                                        formattedPreview = UnitConverter.format(previewThicknessMm, activeUnit),
                                        rangeHint = stringResource(
                                            R.string.chool_edit_dims_hint,
                                            formatTenonInputText(3.0, activeUnit),
                                            "${formatTenonInputText(maxThicknessMm, activeUnit)} $unitSuffix"
                                        ),
                                        onValueChange = { incoming ->
                                            val cleaned = incoming.filter { it.isDigit() || it == '.' }
                                            if (cleaned.count { it == '.' } <= 1) {
                                                thicknessText = cleaned
                                                useCustomDims = true
                                            }
                                        },
                                        testTag = "chool_tenon_thickness_input",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Footer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("chool_dialog_cancel_btn")
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    Button(
                        onClick = {
                            if (directionChoice == JointDirectionChoice.PLAIN_BUTT) {
                                onSetPlainButt(candidate.partA.id, candidate.partB.id)
                            } else {
                                val depthChanged = useCustomDims && abs(previewDepthMm - autoDepthMm) > 0.25
                                val widthChanged = useCustomDims && abs(previewWidthMm - autoWidthMm) > 0.25
                                val thkChanged = useCustomDims && abs(previewThicknessMm - autoThicknessMm) > 0.25
                                onAssignTenonMortise(
                                    activeTenonPart.id,
                                    activeMortisePart.id,
                                    selectedJointType,
                                    if (depthChanged) previewDepthMm else null,
                                    if (widthChanged) previewWidthMm else null,
                                    if (thkChanged) previewThicknessMm else null
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("chool_dialog_apply_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.chool_apply_joint_btn),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun JointDirectionCard(
    selected: Boolean,
    tenonName: String,
    mortiseName: String,
    isSwapped: Boolean,
    isPlainButt: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RadioButton(
                selected = selected,
                onClick = null
            )
            if (isPlainButt) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.chool_option_plain_butt),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.chool_dialog_plain_butt_desc),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
                }
            } else {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = tenonName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = if (isSwapped) Icons.Default.SwapHoriz else Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = mortiseName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    Text(
                        text = "${stringResource(R.string.chool_dialog_role_tenon)}: $tenonName  •  ${stringResource(R.string.chool_dialog_role_mortise)}: $mortiseName",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
                }
            }
        }
    }
}

@Composable
private fun TenonDimField(
    label: String,
    value: String,
    unitSuffix: String,
    formattedPreview: String,
    rangeHint: String,
    onValueChange: (String) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    var showTypeDialog by remember { mutableStateOf(false) }
    val step = when (unitSuffix.lowercase()) {
        "mm" -> 1.0
        "cm" -> 0.1
        "in" -> 0.1
        else -> 0.1
    }
    val numericVal = value.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val maxVal = when (unitSuffix.lowercase()) {
        "mm" -> maxOf(150.0, numericVal + 20.0)
        "cm" -> maxOf(15.0, numericVal + 2.0)
        else -> maxOf(6.0, numericVal + 1.0)
    }
    val itemCount = (((maxVal / step).roundToInt()) + 1).coerceAtLeast(1)
    val selectedIdx = DrumWheelMath.indexForValue(numericVal, 0.0, step, itemCount - 1)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        ExpressiveDrumWheel(
            label = "$label ($unitSuffix)",
            selectedIndex = selectedIdx,
            itemCount = itemCount,
            itemLabel = { idx ->
                val v = idx * step
                if (step >= 1.0) v.roundToInt().toString() else UnitConverter.formatEditableDecimal(v)
            },
            onSelectedIndexChange = { idx ->
                val v = idx * step
                val formatted = if (step >= 1.0) v.roundToInt().toString() else UnitConverter.formatEditableDecimal(v)
                onValueChange(formatted)
            },
            compact = true,
            onCenterTap = { showTypeDialog = true },
            testTag = testTag,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = formattedPreview,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = rangeHint,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }

    if (showTypeDialog) {
        DrumQuickTypeDialog(
            title = "$label ($unitSuffix)",
            initialText = value,
            unitSuffix = unitSuffix,
            allowDecimal = true,
            onConfirm = { raw ->
                onValueChange(raw)
                showTypeDialog = false
            },
            onDismiss = { showTypeDialog = false }
        )
    }
}

@Composable
private fun TenonMiniSchematic(
    depthMm: Double,
    widthMm: Double,
    thicknessMm: Double,
    maxDepthMm: Double,
    activeUnit: UnitSystem
) {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline
    val surfaceVar = MaterialTheme.colorScheme.surfaceContainerHighest

    val depthRatio = (depthMm / maxDepthMm.coerceAtLeast(10.0)).toFloat().coerceIn(0.2f, 0.92f)
    val thicknessRatio = (thicknessMm / widthMm.coerceAtLeast(thicknessMm).coerceAtLeast(1.0))
        .toFloat().coerceIn(0.28f, 0.85f)

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = surfaceVar.copy(alpha = 0.55f),
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                val h = size.height
                val w = size.width
                val mortiseW = w * 0.42f
                val mortiseX = w - mortiseW - 4f
                val railH = h * 0.72f
                val railY = (h - railH) * 0.5f
                val tenonH = (railH * thicknessRatio).coerceIn(h * 0.22f, railH * 0.82f)
                val tenonY = (h - tenonH) * 0.5f
                val tenonW = (mortiseW * depthRatio).coerceIn(10f, mortiseW - 4f)

                // Receiving Mortise post
                drawRoundRect(
                    color = outline.copy(alpha = 0.22f),
                    topLeft = Offset(mortiseX, 2f),
                    size = Size(mortiseW, h - 4f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawRoundRect(
                    color = outline.copy(alpha = 0.65f),
                    topLeft = Offset(mortiseX, 2f),
                    size = Size(mortiseW, h - 4f),
                    cornerRadius = CornerRadius(4f, 4f),
                    style = Stroke(width = 1.6f)
                )

                // Male Rail body
                drawRoundRect(
                    color = primary.copy(alpha = 0.24f),
                    topLeft = Offset(4f, railY),
                    size = Size((mortiseX - 4f).coerceAtLeast(10f), railH),
                    cornerRadius = CornerRadius(3f, 3f)
                )
                drawRoundRect(
                    color = primary,
                    topLeft = Offset(4f, railY),
                    size = Size((mortiseX - 4f).coerceAtLeast(10f), railH),
                    cornerRadius = CornerRadius(3f, 3f),
                    style = Stroke(width = 1.8f)
                )

                // Protruding Tenon (Chool) inside pocket
                drawRoundRect(
                    color = tertiary.copy(alpha = 0.55f),
                    topLeft = Offset(mortiseX, tenonY),
                    size = Size(tenonW, tenonH),
                    cornerRadius = CornerRadius(2f, 2f)
                )
                drawRoundRect(
                    color = tertiary,
                    topLeft = Offset(mortiseX, tenonY),
                    size = Size(tenonW, tenonH),
                    cornerRadius = CornerRadius(2f, 2f),
                    style = Stroke(width = 1.8f)
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "L: ${UnitConverter.format(depthMm, activeUnit)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = tertiary
                )
                Text(
                    text = "W: ${UnitConverter.format(widthMm, activeUnit)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "T: ${UnitConverter.format(thicknessMm, activeUnit)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JoineryConnectModeSelector(
    selectedMode: JoineryConnectMode,
    onSelectMode: (JoineryConnectMode) -> Unit,
    selectedJointType: JointType? = null,
    onSelectJointType: (JointType?) -> Unit = {},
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
            selectedJointType = selectedJointType,
            onSelectJointType = onSelectJointType,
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
    defaultJointType: JointType? = null,
    contactToleranceMm: Double = FrameJoineryEngine.DEFAULT_CONTACT_TOLERANCE_MM,
    isPeekActive: Boolean,
    onTogglePeek: () -> Unit,
    onSwapJoint: (tenonPartId: String, mortisePartId: String) -> Unit,
    onSetPlainButt: (partIdA: String, partIdB: String) -> Unit,
    onOpenSetupDialog: (TouchJoinCandidate) -> Unit,
    modifier: Modifier = Modifier
) {
    val isCustomSpec = design.spec is ProductSpec.CustomSpec
    val activeJoints = remember(
        design.parts,
        design.choolJointAssignments,
        isCustomSpec,
        selectedPart.id,
        joineryConnectMode,
        defaultJointType,
        contactToleranceMm
    ) {
        FrameJoineryEngine.extractFrameJoints(design, joineryConnectMode, defaultJointType, contactToleranceMm)
            .filter { it.tenonPartId == selectedPart.id || it.mortisePartId == selectedPart.id }
    }
    val touchingCandidates = remember(
        design.parts,
        design.choolJointAssignments,
        selectedPart.id,
        contactToleranceMm
    ) {
        FrameJoineryEngine.findAttachedJoinCandidates(design, focusPartId = selectedPart.id, contactToleranceMm = contactToleranceMm)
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
                                    text = if (isPlainButt) {
                                        stringResource(R.string.chool_pair_butt_badge, selectedPart.name, other.name)
                                    } else {
                                        stringResource(R.string.chool_pair_unassigned_badge, other.name)
                                    },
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

@Composable
fun MultiSelectPairJoineryCard(
    design: DesignModel,
    partA: WoodPart,
    partB: WoodPart,
    joineryConnectMode: JoineryConnectMode,
    defaultJointType: JointType? = null,
    contactToleranceMm: Double = FrameJoineryEngine.DEFAULT_CONTACT_TOLERANCE_MM,
    isPeekActive: Boolean,
    onTogglePeek: () -> Unit,
    onSwapJoint: (tenonPartId: String, mortisePartId: String) -> Unit,
    onSetPlainButt: (partIdA: String, partIdB: String) -> Unit,
    onOpenSetupDialog: (TouchJoinCandidate) -> Unit,
    modifier: Modifier = Modifier
) {
    val pairKey = remember(partA.id, partB.id) {
        FrameJoineryEngine.canonicalPairKey(partA.id, partB.id)
    }
    val isCustomSpec = design.spec is ProductSpec.CustomSpec
    val activeJoint = remember(
        design.parts,
        design.choolJointAssignments,
        isCustomSpec,
        pairKey,
        joineryConnectMode,
        defaultJointType,
        contactToleranceMm
    ) {
        FrameJoineryEngine.extractFrameJoints(design, joineryConnectMode, defaultJointType, contactToleranceMm)
            .firstOrNull { FrameJoineryEngine.canonicalPairKey(it.tenonPartId, it.mortisePartId) == pairKey }
    }
    val candidate = remember(
        design.parts,
        design.choolJointAssignments,
        partA.id,
        pairKey,
        contactToleranceMm
    ) {
        FrameJoineryEngine.findAttachedJoinCandidates(design, focusPartId = partA.id, contactToleranceMm = contactToleranceMm)
            .firstOrNull { FrameJoineryEngine.canonicalPairKey(it.partA.id, it.partB.id) == pairKey }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("chool_multi_pair_card")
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
                        text = stringResource(R.string.chool_pair_multi_title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (activeJoint != null) {
                    FilledTonalButton(
                        onClick = onTogglePeek,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("chool_pair_peek_btn")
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
            }

            when {
                activeJoint != null -> {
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
                                    choolJointTypeDisplayName(activeJoint.jointType),
                                    activeJoint.tenonPartName,
                                    activeJoint.mortisePartName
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
                                    onClick = { onSwapJoint(activeJoint.tenonPartId, activeJoint.mortisePartId) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("chool_pair_swap_btn")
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
                                            .testTag("chool_pair_setup_btn")
                                    ) {
                                        Text(stringResource(R.string.chool_setup_btn), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { onSetPlainButt(activeJoint.tenonPartId, activeJoint.mortisePartId) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("chool_pair_butt_btn")
                                    ) {
                                        Text(stringResource(R.string.chool_option_plain_butt), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
                candidate != null -> {
                    val isPlainButt = candidate.existingAssignment?.mode == ChoolJointOverrideMode.PLAIN_BUTT
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (isPlainButt) {
                                stringResource(R.string.chool_pair_butt_badge, partA.name, partB.name)
                            } else {
                                stringResource(R.string.chool_pair_unassigned_badge, partB.name)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { onOpenSetupDialog(candidate) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("chool_pair_assign_btn")
                        ) {
                            Text(stringResource(R.string.chool_setup_btn), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }
                else -> {
                    Text(
                        text = stringResource(R.string.chool_pair_not_touching, partA.name, partB.name),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun JoinerySetupPopupDialog(
    design: DesignModel,
    selectedPart: WoodPart,
    selectedPartIds: Set<String> = setOf(selectedPart.id),
    activeUnit: UnitSystem = UnitSystem.MM,
    joineryConnectMode: JoineryConnectMode,
    defaultJointType: JointType? = null,
    contactToleranceMm: Double = FrameJoineryEngine.DEFAULT_CONTACT_TOLERANCE_MM,
    isPeekActive: Boolean,
    onTogglePeek: () -> Unit,
    onSwapJoint: (tenonPartId: String, mortisePartId: String) -> Unit,
    onSetPlainButt: (partIdA: String, partIdB: String) -> Unit,
    onOpenSetupDialog: (TouchJoinCandidate) -> Unit,
    onEditJoint: (FrameChoolJoint) -> Unit = {},
    onOpenFullWorkbench: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val isCustomSpec = design.spec is ProductSpec.CustomSpec
    val effectiveSelectedIds = remember(selectedPartIds, selectedPart.id) {
        if (selectedPartIds.isNotEmpty()) selectedPartIds else setOf(selectedPart.id)
    }
    val relevantJoints = remember(
        design.parts,
        design.choolJointAssignments,
        isCustomSpec,
        effectiveSelectedIds,
        joineryConnectMode,
        defaultJointType,
        contactToleranceMm
    ) {
        FrameJoineryEngine.extractFrameJoints(design, joineryConnectMode, defaultJointType, contactToleranceMm)
            .filter { it.tenonPartId in effectiveSelectedIds || it.mortisePartId in effectiveSelectedIds }
    }
    val visiblePartIds = remember(effectiveSelectedIds, relevantJoints) {
        buildSet {
            addAll(effectiveSelectedIds)
            relevantJoints.forEach {
                add(it.tenonPartId)
                add(it.mortisePartId)
            }
        }
    }
    val visibleParts = remember(design.parts, visiblePartIds) {
        design.parts.filter { it.id in visiblePartIds }
    }

    com.bilal.woodworks.ui.theme.RegisterDialogBackdropBlur()
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = 500.dp)
                .testTag("joinery_setup_popup_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.chool_inspector_section_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (effectiveSelectedIds.size > 1) {
                                stringResource(R.string.multi_selected_count, effectiveSelectedIds.size)
                            } else {
                                selectedPart.name
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenFullWorkbench,
                            modifier = Modifier.testTag("joinery_setup_expand_workbench_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.OpenInFull,
                                contentDescription = stringResource(R.string.joinery_open_full_editor),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("joinery_setup_popup_close_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.action_close)
                            )
                        }
                    }
                }

                // Interactive 2D Blueprint of selected item(s) + connected neighbors + joint dimensions
                JoineryBlueprint2D(
                    parts = visibleParts,
                    selectedPartIds = effectiveSelectedIds,
                    joints = relevantJoints,
                    activeUnit = activeUnit,
                    onJointTap = onEditJoint,
                    enableZoomPan = false,
                    canvasHeight = 185.dp
                )

                // Prominent jump to Full-Screen Joints Workbench when more than 2 parts are involved
                if (visibleParts.size > 2) {
                    FilledTonalButton(
                        onClick = onOpenFullWorkbench,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("joinery_open_full_editor_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.OpenInFull,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.joinery_open_full_editor),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = stringResource(R.string.joinery_open_full_editor_hint, visibleParts.size),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                SelectedPartChoolJoineryCard(
                    design = design,
                    selectedPart = selectedPart,
                    joineryConnectMode = joineryConnectMode,
                    defaultJointType = defaultJointType,
                    contactToleranceMm = contactToleranceMm,
                    isPeekActive = isPeekActive,
                    onTogglePeek = onTogglePeek,
                    onSwapJoint = onSwapJoint,
                    onSetPlainButt = onSetPlainButt,
                    onOpenSetupDialog = onOpenSetupDialog
                )
            }
        }
    }
}

