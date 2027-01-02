package com.bilal.woodworks.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.domain.model.ResizeBlockedReason
import com.bilal.woodworks.domain.model.ShopRuleSuggestion
import com.bilal.woodworks.domain.model.SuggestionType
import com.bilal.woodworks.domain.units.DimensionSegment
import com.bilal.woodworks.domain.units.UnitConverter
import com.bilal.woodworks.domain.units.UnitSystem
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun UnitSelectorRow(
    selectedUnit: UnitSystem,
    onSelectUnit: (UnitSystem) -> Unit,
    modifier: Modifier = Modifier,
    compactPills: Boolean = false
) {
    val segments = listOf(
        ExpressiveSegment(
            value = UnitSystem.FEET_INCHES_SUTAR,
            label = stringResource(if (compactPills) R.string.unit_pill_ft else R.string.unit_ft_in_sutar),
            testTag = "unit_chip_ft_in_sutar"
        ),
        ExpressiveSegment(
            value = UnitSystem.INCHES_SUTAR,
            label = stringResource(if (compactPills) R.string.unit_pill_in else R.string.unit_in_sutar),
            testTag = "unit_chip_in_sutar"
        ),
        ExpressiveSegment(
            value = UnitSystem.MM,
            label = stringResource(if (compactPills) R.string.unit_pill_mm else R.string.unit_mm),
            testTag = "unit_chip_mm"
        ),
        ExpressiveSegment(
            value = UnitSystem.CM,
            label = stringResource(if (compactPills) R.string.unit_pill_cm else R.string.unit_cm),
            testTag = "unit_chip_cm"
        )
    )
    ExpressiveConnectedButtonGroup(
        items = segments,
        selectedValue = selectedUnit,
        onSelect = onSelectUnit,
        modifier = modifier
    )
}

@Composable
fun UnitDimensionInput(
    label: String,
    valueMm: Double,
    unitSystem: UnitSystem,
    onValueMmChange: (Double) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "dim"
) {
    val safeMm = valueMm.coerceAtLeast(0.0)
    val fis = remember(safeMm) { UnitConverter.fromMmToFeetInchSutar(safeMm) }
    val ins = remember(safeMm) { UnitConverter.fromMmToInchesSutar(safeMm) }

    var mmStep by remember { mutableIntStateOf(1) }
    var quickTypeTarget by remember { mutableStateOf<DimensionSegment?>(null) }

    val ftLabel = stringResource(R.string.unit_feet_short)
    val inLabel = stringResource(R.string.unit_inch_short)
    val sutarLabel = stringResource(R.string.unit_sutar_short)
    val mmLabel = stringResource(R.string.unit_mm_short)
    val cmLabel = stringResource(R.string.unit_cm_short)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Text(
                    text = stringResource(R.string.dim_scrub_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                    maxLines = 1
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f)
                ) {
                    Text(
                        text = UnitConverter.format(safeMm, unitSystem),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                DrumKeypadIconButton(
                    onClick = {
                        quickTypeTarget = when (unitSystem) {
                            UnitSystem.FEET_INCHES_SUTAR -> DimensionSegment.FEET
                            UnitSystem.INCHES_SUTAR -> DimensionSegment.INCHES
                            UnitSystem.MM -> DimensionSegment.MM
                            UnitSystem.CM -> DimensionSegment.CM
                        }
                    },
                    testTag = "${testTagPrefix}_keypad"
                )
            }
        }

        when (unitSystem) {
            UnitSystem.FEET_INCHES_SUTAR -> {
                val maxFeet = maxOf(40, fis.feet + 5)
                val sutarHalfIdx = ((fis.sutar * 2.0).roundToInt()).coerceIn(0, 15)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExpressiveDrumWheel(
                        label = ftLabel,
                        selectedIndex = fis.feet.coerceIn(0, maxFeet),
                        itemCount = maxFeet + 1,
                        itemLabel = { "$it'" },
                        onSelectedIndexChange = { newFt ->
                            val nextMm = UnitConverter.toMm(
                                feet = newFt.toDouble(),
                                inches = fis.inches.toDouble(),
                                sutar = fis.sutar
                            )
                            if (abs(nextMm - safeMm) > 0.05) onValueMmChange(nextMm)
                        },
                        compact = true,
                        onCenterTap = { quickTypeTarget = DimensionSegment.FEET },
                        testTag = "${testTagPrefix}_ft",
                        modifier = Modifier.weight(1f)
                    )
                    ExpressiveDrumWheel(
                        label = inLabel,
                        selectedIndex = fis.inches.coerceIn(0, 11),
                        itemCount = 12,
                        itemLabel = { "$it\"" },
                        onSelectedIndexChange = { newIn ->
                            val nextMm = UnitConverter.toMm(
                                feet = fis.feet.toDouble(),
                                inches = newIn.toDouble(),
                                sutar = fis.sutar
                            )
                            if (abs(nextMm - safeMm) > 0.05) onValueMmChange(nextMm)
                        },
                        compact = true,
                        onCenterTap = { quickTypeTarget = DimensionSegment.INCHES },
                        testTag = "${testTagPrefix}_in",
                        modifier = Modifier.weight(1f)
                    )
                    ExpressiveDrumWheel(
                        label = sutarLabel,
                        selectedIndex = sutarHalfIdx,
                        itemCount = 16,
                        itemLabel = { idx ->
                            val s = idx * 0.5
                            UnitConverter.formatEditableDecimal(s)
                        },
                        onSelectedIndexChange = { idx ->
                            val newSutar = idx * 0.5
                            val nextMm = UnitConverter.toMm(
                                feet = fis.feet.toDouble(),
                                inches = fis.inches.toDouble(),
                                sutar = newSutar
                            )
                            if (abs(nextMm - safeMm) > 0.05) onValueMmChange(nextMm)
                        },
                        compact = true,
                        onCenterTap = { quickTypeTarget = DimensionSegment.SUTAR },
                        testTag = "${testTagPrefix}_sutar",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            UnitSystem.INCHES_SUTAR -> {
                val maxInches = maxOf(240, ins.first + 24)
                val sutarHalfIdx = ((ins.second * 2.0).roundToInt()).coerceIn(0, 15)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExpressiveDrumWheel(
                        label = inLabel,
                        selectedIndex = ins.first.coerceIn(0, maxInches),
                        itemCount = maxInches + 1,
                        itemLabel = { "$it\"" },
                        onSelectedIndexChange = { newIn ->
                            val nextMm = UnitConverter.toMm(
                                feet = 0.0,
                                inches = newIn.toDouble(),
                                sutar = ins.second
                            )
                            if (abs(nextMm - safeMm) > 0.05) onValueMmChange(nextMm)
                        },
                        onCenterTap = { quickTypeTarget = DimensionSegment.INCHES },
                        testTag = "${testTagPrefix}_in",
                        modifier = Modifier.weight(1.2f)
                    )
                    ExpressiveDrumWheel(
                        label = sutarLabel,
                        selectedIndex = sutarHalfIdx,
                        itemCount = 16,
                        itemLabel = { idx ->
                            UnitConverter.formatEditableDecimal(idx * 0.5)
                        },
                        onSelectedIndexChange = { idx ->
                            val nextMm = UnitConverter.toMm(
                                feet = 0.0,
                                inches = ins.first.toDouble(),
                                sutar = idx * 0.5
                            )
                            if (abs(nextMm - safeMm) > 0.05) onValueMmChange(nextMm)
                        },
                        onCenterTap = { quickTypeTarget = DimensionSegment.SUTAR },
                        testTag = "${testTagPrefix}_sutar",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            UnitSystem.MM -> {
                val maxMm = maxOf(5000, ((safeMm / 500.0).toInt() + 2) * 500)
                val stepDouble = mmStep.toDouble()
                val itemCount = (maxMm / mmStep) + 1
                val selectedIdx = DrumWheelMath.indexForValue(safeMm, 0.0, stepDouble, itemCount - 1)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ExpressiveStepChipRow(
                        steps = listOf(1, 5, 10, 50),
                        selectedStep = mmStep,
                        unitSuffix = mmLabel,
                        onSelectStep = { mmStep = it },
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    )
                    ExpressiveDrumWheel(
                        label = mmLabel,
                        selectedIndex = selectedIdx,
                        itemCount = itemCount,
                        itemLabel = { idx -> "${idx * mmStep} $mmLabel" },
                        onSelectedIndexChange = { idx ->
                            val nextMm = (idx * mmStep).toDouble().coerceAtLeast(0.0)
                            if (abs(nextMm - safeMm) > 0.05) onValueMmChange(nextMm)
                        },
                        onCenterTap = { quickTypeTarget = DimensionSegment.MM },
                        testTag = "${testTagPrefix}_mm",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            UnitSystem.CM -> {
                val totalTenths = (UnitConverter.mmToCm(safeMm) * 10.0).roundToInt().coerceAtLeast(0)
                val wholeCm = totalTenths / 10
                val tenthCm = totalTenths % 10
                val maxCm = maxOf(500, wholeCm + 50)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExpressiveDrumWheel(
                        label = cmLabel,
                        selectedIndex = wholeCm.coerceIn(0, maxCm),
                        itemCount = maxCm + 1,
                        itemLabel = { "$it $cmLabel" },
                        onSelectedIndexChange = { newWhole ->
                            val nextCm = newWhole + tenthCm / 10.0
                            val nextMm = UnitConverter.toMmFromCm(nextCm)
                            if (abs(nextMm - safeMm) > 0.05) onValueMmChange(nextMm)
                        },
                        onCenterTap = { quickTypeTarget = DimensionSegment.CM },
                        testTag = "${testTagPrefix}_cm",
                        modifier = Modifier.weight(1.35f)
                    )
                    ExpressiveDrumWheel(
                        label = ".mm",
                        selectedIndex = tenthCm.coerceIn(0, 9),
                        itemCount = 10,
                        itemLabel = { ".$it" },
                        onSelectedIndexChange = { newTenth ->
                            val nextCm = wholeCm + newTenth / 10.0
                            val nextMm = UnitConverter.toMmFromCm(nextCm)
                            if (abs(nextMm - safeMm) > 0.05) onValueMmChange(nextMm)
                        },
                        compact = true,
                        onCenterTap = { quickTypeTarget = DimensionSegment.CM },
                        testTag = "${testTagPrefix}_cm_dec",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    val activeTarget = quickTypeTarget
    if (activeTarget != null) {
        val (title, initialText, suffix, allowDec) = when (activeTarget) {
            DimensionSegment.FEET -> Quad("$label ($ftLabel)", fis.feet.toString(), ftLabel, false)
            DimensionSegment.INCHES -> {
                val cur = if (unitSystem == UnitSystem.FEET_INCHES_SUTAR) fis.inches else ins.first
                Quad("$label ($inLabel)", cur.toString(), inLabel, false)
            }
            DimensionSegment.SUTAR -> {
                val cur = if (unitSystem == UnitSystem.FEET_INCHES_SUTAR) fis.sutar else ins.second
                Quad("$label ($sutarLabel)", UnitConverter.formatEditableDecimal(cur), sutarLabel, true)
            }
            DimensionSegment.MM -> Quad(
                "$label ($mmLabel)",
                UnitConverter.formatEditableDecimal(safeMm),
                mmLabel,
                true
            )
            DimensionSegment.CM -> Quad(
                "$label ($cmLabel)",
                UnitConverter.formatEditableDecimal(UnitConverter.mmToCm(safeMm)),
                cmLabel,
                true
            )
        }
        DrumQuickTypeDialog(
            title = title,
            initialText = initialText,
            unitSuffix = suffix,
            allowDecimal = allowDec,
            onConfirm = { raw ->
                val parsed = raw.toDoubleOrNull()?.coerceAtLeast(0.0)
                if (parsed != null) {
                    val nextMm = when (activeTarget) {
                        DimensionSegment.FEET -> UnitConverter.toMm(
                            feet = parsed,
                            inches = fis.inches.toDouble(),
                            sutar = fis.sutar
                        )
                        DimensionSegment.INCHES -> UnitConverter.toMm(
                            feet = if (unitSystem == UnitSystem.FEET_INCHES_SUTAR) fis.feet.toDouble() else 0.0,
                            inches = parsed,
                            sutar = if (unitSystem == UnitSystem.FEET_INCHES_SUTAR) fis.sutar else ins.second
                        )
                        DimensionSegment.SUTAR -> UnitConverter.toMm(
                            feet = if (unitSystem == UnitSystem.FEET_INCHES_SUTAR) fis.feet.toDouble() else 0.0,
                            inches = if (unitSystem == UnitSystem.FEET_INCHES_SUTAR) fis.inches.toDouble() else ins.first.toDouble(),
                            sutar = parsed
                        )
                        DimensionSegment.MM -> parsed
                        DimensionSegment.CM -> UnitConverter.toMmFromCm(parsed)
                    }
                    onValueMmChange(nextMm)
                }
                quickTypeTarget = null
            },
            onDismiss = { quickTypeTarget = null }
        )
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

/**
 * Single-value Material 3 Expressive Drum Picker for signed/unsigned coordinates (e.g., X, Y, Z in mm).
 * Uses a responsive sliding window around the current value for silky scrolling with tap-to-type exact entry.
 */
@Composable
fun NumericStepperField(
    prefixLabel: String,
    value: Double,
    onValueChange: (Double) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    stepAmount: Double = 5.0,
    allowDecimal: Boolean = false,
    allowNegative: Boolean = true,
    minValue: Double = -100_000.0,
    maxValue: Double = 100_000.0,
    unitSuffix: String = "mm",
    resetKey: Any? = Unit,
    testTag: String = "num_stepper"
) {
    var showTypeDialog by remember { mutableStateOf(false) }

    val effectiveStep = stepAmount.coerceAtLeast(0.1)
    // Keep a fast, ergonomic ±200-step window anchored cleanly near resetKey/value
    val anchor by remember(resetKey) { mutableDoubleStateOf(value) }
    val snappedAnchor = remember(anchor, effectiveStep) {
        (anchor / effectiveStep).roundToInt() * effectiveStep
    }
    val span = 200.0 * effectiveStep
    val windowMin = maxOf(minValue, minOf(snappedAnchor - span, value - effectiveStep * 4))
    val windowMax = minOf(maxValue, maxOf(snappedAnchor + span, value + effectiveStep * 4))
    val itemCount = (((windowMax - windowMin) / effectiveStep).roundToInt() + 1).coerceAtLeast(1)
    val selectedIndex = DrumWheelMath.indexForValue(value, windowMin, effectiveStep, itemCount - 1)

    val badgeLabel = if (unitSuffix.isNotBlank()) "$prefixLabel $unitSuffix" else prefixLabel

    ExpressiveDrumWheel(
        label = badgeLabel,
        selectedIndex = selectedIndex,
        itemCount = itemCount,
        itemLabel = { idx ->
            val v = DrumWheelMath.valueForIndex(idx, windowMin, effectiveStep)
            if (allowDecimal) UnitConverter.formatEditableDecimal(v) else v.roundToInt().toString()
        },
        onSelectedIndexChange = { idx ->
            val next = DrumWheelMath.valueForIndex(idx, windowMin, effectiveStep)
                .coerceIn(minValue, maxValue)
            if (abs(next - value) > effectiveStep * 0.05) {
                onValueChange(next)
            }
        },
        enabled = enabled,
        compact = true,
        onCenterTap = { if (enabled) showTypeDialog = true },
        testTag = testTag,
        modifier = modifier
    )

    if (showTypeDialog) {
        val currentText = if (allowDecimal) {
            UnitConverter.formatEditableDecimal(value)
        } else {
            value.roundToInt().toString()
        }
        DrumQuickTypeDialog(
            title = badgeLabel,
            initialText = currentText,
            unitSuffix = unitSuffix,
            allowDecimal = allowDecimal,
            allowNegative = allowNegative,
            onConfirm = { raw ->
                val parsed = raw.toDoubleOrNull()
                if (parsed != null) {
                    onValueChange(parsed.coerceIn(minValue, maxValue))
                }
                showTypeDialog = false
            },
            onDismiss = { showTypeDialog = false }
        )
    }
}

@Composable
fun BlockedReasonBanner(
    reason: ResizeBlockedReason,
    unitSystem: UnitSystem,
    onDismiss: () -> Unit,
    onUnlock: (() -> Unit)? = null
) {
    val message = when (reason) {
        is ResizeBlockedReason.NoUnlockedCompartment ->
            "No unlocked compartment left to absorb size change. Unlock at least one khana."
        is ResizeBlockedReason.BelowMinimumWidth ->
            "${reason.label} cannot go below minimum width (${UnitConverter.format(reason.minWidthMm, unitSystem)})."
        is ResizeBlockedReason.OverallSizeTooSmall ->
            "Overall size cannot go below ${UnitConverter.format(reason.minRequiredMm, unitSystem)} with current locked parts."
        is ResizeBlockedReason.CannotRemoveLastCompartment ->
            "At least one compartment is required."
        is ResizeBlockedReason.NoUnlockedPanel ->
            "No unlocked door panel left. Unlock a panel first."
        is ResizeBlockedReason.BelowMinimumPanelHeight ->
            "Panel ${reason.panelNumber} cannot go below ${UnitConverter.format(reason.minHeightMm, unitSystem)}."
        is ResizeBlockedReason.InvalidDimension ->
            "Invalid dimension entered."
        is ResizeBlockedReason.PartIsLocked ->
            "${reason.partName} is locked. Unlock it first to move, resize, or delete."
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            Spacer(Modifier.width(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f)
            )
            if (reason is ResizeBlockedReason.PartIsLocked && onUnlock != null) {
                TextButton(
                    onClick = onUnlock,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LockOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.unlock_part),
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.action_close))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShopSuggestionBanner(
    suggestion: ShopRuleSuggestion,
    unitSystem: UnitSystem,
    onAccept: () -> Unit,
    onDismiss: () -> Unit
) {
    val msg = when (suggestion.type) {
        SuggestionType.DOOR_TOO_WIDE ->
            "${suggestion.targetLabel} width (${UnitConverter.format(suggestion.actualMm, unitSystem)}) exceeds limit (${UnitConverter.format(suggestion.limitMm, unitSystem)}). Add another door?"
        SuggestionType.SHELF_SPAN_TOO_LONG ->
            "${suggestion.targetLabel} span (${UnitConverter.format(suggestion.actualMm, unitSystem)}) exceeds limit (${UnitConverter.format(suggestion.limitMm, unitSystem)}). Add vertical partition?"
        SuggestionType.PART_EXCEEDS_SHEET -> {
            val axis = suggestion.dimensionLabel?.let { "$it " } ?: ""
            "${suggestion.targetLabel} (${UnitConverter.format(suggestion.actualMm, unitSystem)}) exceeds standard sheet ${axis}limit (${UnitConverter.format(suggestion.limitMm, unitSystem)})."
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Lightbulb, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.shop_suggestion_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (suggestion.type != SuggestionType.PART_EXCEEDS_SHEET) {
                    Button(
                        onClick = onAccept,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(
                            if (suggestion.type == SuggestionType.DOOR_TOO_WIDE)
                                stringResource(R.string.add_door_suggestion)
                            else
                                stringResource(R.string.add_partition_suggestion),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                OutlinedButton(
                    onClick = onDismiss,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(stringResource(R.string.dismiss_suggestion), maxLines = 1, softWrap = false)
                }
            }
        }
    }
}
