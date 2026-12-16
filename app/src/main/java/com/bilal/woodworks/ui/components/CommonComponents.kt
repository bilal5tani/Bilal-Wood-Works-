package com.bilal.woodworks.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.domain.model.ResizeBlockedReason
import com.bilal.woodworks.domain.model.ShopRuleSuggestion
import com.bilal.woodworks.domain.model.SuggestionType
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
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(if (compactPills) 6.dp else 8.dp)
    ) {
        val chipMinHeight = if (compactPills) 48.dp else 48.dp
        FilterChip(
            selected = selectedUnit == UnitSystem.FEET_INCHES_SUTAR,
            onClick = { onSelectUnit(UnitSystem.FEET_INCHES_SUTAR) },
            label = {
                Text(
                    text = stringResource(if (compactPills) R.string.unit_pill_ft else R.string.unit_ft_in_sutar),
                    maxLines = 1,
                    softWrap = false
                )
            },
            modifier = Modifier
                .defaultMinSize(minHeight = chipMinHeight)
                .testTag("unit_chip_ft_in_sutar")
        )
        FilterChip(
            selected = selectedUnit == UnitSystem.INCHES_SUTAR,
            onClick = { onSelectUnit(UnitSystem.INCHES_SUTAR) },
            label = {
                Text(
                    text = stringResource(if (compactPills) R.string.unit_pill_in else R.string.unit_in_sutar),
                    maxLines = 1,
                    softWrap = false
                )
            },
            modifier = Modifier
                .defaultMinSize(minHeight = chipMinHeight)
                .testTag("unit_chip_in_sutar")
        )
        FilterChip(
            selected = selectedUnit == UnitSystem.MM,
            onClick = { onSelectUnit(UnitSystem.MM) },
            label = {
                Text(
                    text = stringResource(if (compactPills) R.string.unit_pill_mm else R.string.unit_mm),
                    maxLines = 1,
                    softWrap = false
                )
            },
            modifier = Modifier
                .defaultMinSize(minHeight = chipMinHeight)
                .testTag("unit_chip_mm")
        )
        FilterChip(
            selected = selectedUnit == UnitSystem.CM,
            onClick = { onSelectUnit(UnitSystem.CM) },
            label = {
                Text(
                    text = stringResource(if (compactPills) R.string.unit_pill_cm else R.string.unit_cm),
                    maxLines = 1,
                    softWrap = false
                )
            },
            modifier = Modifier
                .defaultMinSize(minHeight = chipMinHeight)
                .testTag("unit_chip_cm")
        )
    }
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
    var ftText by remember(valueMm, unitSystem) {
        mutableStateOf(UnitConverter.fromMmToFeetInchSutar(valueMm).feet.toString())
    }
    var inText by remember(valueMm, unitSystem) {
        val inc = if (unitSystem == UnitSystem.FEET_INCHES_SUTAR) {
            UnitConverter.fromMmToFeetInchSutar(valueMm).inches
        } else {
            UnitConverter.fromMmToInchesSutar(valueMm).first
        }
        mutableStateOf(inc.toString())
    }
    var sutText by remember(valueMm, unitSystem) {
        val sut = if (unitSystem == UnitSystem.FEET_INCHES_SUTAR) {
            UnitConverter.fromMmToFeetInchSutar(valueMm).sutar
        } else {
            UnitConverter.fromMmToInchesSutar(valueMm).second
        }
        val clean = if (abs(sut - sut.roundToInt()) < 0.05) sut.roundToInt().toString()
        else String.format("%.1f", sut)
        mutableStateOf(clean)
    }
    var mmText by remember(valueMm, unitSystem) {
        mutableStateOf(valueMm.roundToInt().toString())
    }
    var cmText by remember(valueMm, unitSystem) {
        val cm = UnitConverter.mmToCm(valueMm)
        val roundedTenth = (cm * 10.0).roundToInt() / 10.0
        val clean = if (abs(roundedTenth - roundedTenth.roundToInt()) < 0.05) {
            roundedTenth.roundToInt().toString()
        } else {
            String.format("%.1f", roundedTenth)
        }
        mutableStateOf(clean)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
            Text(
                text = UnitConverter.format(valueMm, unitSystem),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.height(6.dp))
        when (unitSystem) {
            UnitSystem.FEET_INCHES_SUTAR -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = ftText,
                        onValueChange = {
                            ftText = it
                            val ft = it.toDoubleOrNull() ?: 0.0
                            val inc = inText.toDoubleOrNull() ?: 0.0
                            val sut = sutText.toDoubleOrNull() ?: 0.0
                            onValueMmChange(UnitConverter.toMm(ft, inc, sut))
                        },
                        label = { Text(stringResource(R.string.unit_feet_short)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("${testTagPrefix}_ft")
                    )
                    OutlinedTextField(
                        value = inText,
                        onValueChange = {
                            inText = it
                            val ft = ftText.toDoubleOrNull() ?: 0.0
                            val inc = it.toDoubleOrNull() ?: 0.0
                            val sut = sutText.toDoubleOrNull() ?: 0.0
                            onValueMmChange(UnitConverter.toMm(ft, inc, sut))
                        },
                        label = { Text(stringResource(R.string.unit_inch_short)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("${testTagPrefix}_in")
                    )
                    OutlinedTextField(
                        value = sutText,
                        onValueChange = {
                            sutText = it
                            val ft = ftText.toDoubleOrNull() ?: 0.0
                            val inc = inText.toDoubleOrNull() ?: 0.0
                            val sut = it.toDoubleOrNull() ?: 0.0
                            onValueMmChange(UnitConverter.toMm(ft, inc, sut))
                        },
                        label = { Text(stringResource(R.string.unit_sutar_short)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("${testTagPrefix}_sutar")
                    )
                }
            }
            UnitSystem.INCHES_SUTAR -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = inText,
                        onValueChange = {
                            inText = it
                            val inc = it.toDoubleOrNull() ?: 0.0
                            val sut = sutText.toDoubleOrNull() ?: 0.0
                            onValueMmChange(UnitConverter.toMm(0.0, inc, sut))
                        },
                        label = { Text(stringResource(R.string.unit_inch_short)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("${testTagPrefix}_in")
                    )
                    OutlinedTextField(
                        value = sutText,
                        onValueChange = {
                            sutText = it
                            val inc = inText.toDoubleOrNull() ?: 0.0
                            val sut = it.toDoubleOrNull() ?: 0.0
                            onValueMmChange(UnitConverter.toMm(0.0, inc, sut))
                        },
                        label = { Text(stringResource(R.string.unit_sutar_short)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("${testTagPrefix}_sutar")
                    )
                }
            }
            UnitSystem.MM -> {
                OutlinedTextField(
                    value = mmText,
                    onValueChange = {
                        mmText = it
                        it.toDoubleOrNull()?.let { mm -> onValueMmChange(mm) }
                    },
                    label = { Text(stringResource(R.string.unit_mm_short)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${testTagPrefix}_mm")
                )
            }
            UnitSystem.CM -> {
                OutlinedTextField(
                    value = cmText,
                    onValueChange = {
                        cmText = it
                        it.toDoubleOrNull()?.let { cm -> onValueMmChange(UnitConverter.toMmFromCm(cm)) }
                    },
                    label = { Text(stringResource(R.string.unit_cm_short)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${testTagPrefix}_cm")
                )
            }
        }
    }
}

@Composable
fun BlockedReasonBanner(
    reason: ResizeBlockedReason,
    unitSystem: UnitSystem,
    onDismiss: () -> Unit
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
                .padding(12.dp),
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
        SuggestionType.PART_EXCEEDS_SHEET ->
            "${suggestion.targetLabel} (${UnitConverter.format(suggestion.actualMm, unitSystem)}) exceeds standard sheet limit (${UnitConverter.format(suggestion.limitMm, unitSystem)})."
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
