package com.bilal.woodworks.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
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

private fun textFieldAtEnd(text: String): TextFieldValue =
    TextFieldValue(text = text, selection = TextRange(text.length))

private fun sanitizeTfv(
    incoming: TextFieldValue,
    allowDecimal: Boolean,
    allowNegative: Boolean = false
): TextFieldValue {
    val sanitized = UnitConverter.sanitizeNumericInput(
        raw = incoming.text,
        allowDecimal = allowDecimal,
        allowNegative = allowNegative
    )
    if (sanitized == incoming.text) return incoming
    val delta = incoming.text.length - sanitized.length
    val newStart = (incoming.selection.start - delta).coerceIn(0, sanitized.length)
    val newEnd = (incoming.selection.end - delta).coerceIn(0, sanitized.length)
    return TextFieldValue(text = sanitized, selection = TextRange(newStart, newEnd))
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
    fun buildTextsFromMm(mm: Double): Array<String> {
        val fis = UnitConverter.fromMmToFeetInchSutar(mm)
        val ins = UnitConverter.fromMmToInchesSutar(mm)
        val ftStr = fis.feet.toString()
        val inStr = if (unitSystem == UnitSystem.FEET_INCHES_SUTAR) {
            fis.inches.toString()
        } else {
            ins.first.toString()
        }
        val sutRaw = if (unitSystem == UnitSystem.FEET_INCHES_SUTAR) fis.sutar else ins.second
        val sutStr = UnitConverter.formatEditableDecimal(sutRaw)
        val mmStr = mm.roundToInt().toString()
        val cmStr = UnitConverter.formatEditableDecimal(UnitConverter.mmToCm(mm))
        return arrayOf(ftStr, inStr, sutStr, mmStr, cmStr)
    }

    var lastInternalMm by remember(unitSystem) { mutableDoubleStateOf(valueMm) }
    val initial = remember(unitSystem) { buildTextsFromMm(valueMm) }
    var ftVal by remember(unitSystem) { mutableStateOf(textFieldAtEnd(initial[0])) }
    var inVal by remember(unitSystem) { mutableStateOf(textFieldAtEnd(initial[1])) }
    var sutVal by remember(unitSystem) { mutableStateOf(textFieldAtEnd(initial[2])) }
    var mmVal by remember(unitSystem) { mutableStateOf(textFieldAtEnd(initial[3])) }
    var cmVal by remember(unitSystem) { mutableStateOf(textFieldAtEnd(initial[4])) }

    var ftFocused by remember(unitSystem) { mutableStateOf(false) }
    var inFocused by remember(unitSystem) { mutableStateOf(false) }
    var sutFocused by remember(unitSystem) { mutableStateOf(false) }
    var mmFocused by remember(unitSystem) { mutableStateOf(false) }
    var cmFocused by remember(unitSystem) { mutableStateOf(false) }

    fun syncTextsFromMm(mm: Double) {
        val texts = buildTextsFromMm(mm)
        ftVal = textFieldAtEnd(texts[0])
        inVal = textFieldAtEnd(texts[1])
        sutVal = textFieldAtEnd(texts[2])
        mmVal = textFieldAtEnd(texts[3])
        cmVal = textFieldAtEnd(texts[4])
    }

    // Re-sync text boxes only when valueMm changes from outside (e.g. selecting a different part, reset, or preset)
    LaunchedEffect(valueMm, unitSystem) {
        if (abs(valueMm - lastInternalMm) > 0.02) {
            lastInternalMm = valueMm
            syncTextsFromMm(valueMm)
        }
    }

    fun emitFeetInchSutarFromText() {
        val ft = ftVal.text.toDoubleOrNull() ?: 0.0
        val inc = inVal.text.toDoubleOrNull() ?: 0.0
        val sut = sutVal.text.toDoubleOrNull() ?: 0.0
        val nextMm = UnitConverter.toMm(
            feet = if (unitSystem == UnitSystem.FEET_INCHES_SUTAR) ft else 0.0,
            inches = inc,
            sutar = sut
        )
        lastInternalMm = nextMm
        onValueMmChange(nextMm)
    }

    fun normalizeOnBlurIfAllUnfocused() {
        if (!ftFocused && !inFocused && !sutFocused && !mmFocused && !cmFocused) {
            syncTextsFromMm(lastInternalMm)
        }
    }

    fun stepSegment(segment: DimensionSegment, deltaSteps: Int) {
        val minMm = if (unitSystem == UnitSystem.MM) 1.0 else if (unitSystem == UnitSystem.CM) 1.0 else 0.0
        val nextMm = UnitConverter.stepDimensionMm(
            currentMm = lastInternalMm,
            unitSystem = unitSystem,
            segment = segment,
            deltaSteps = deltaSteps,
            minMm = minMm
        )
        lastInternalMm = nextMm
        syncTextsFromMm(nextMm)
        onValueMmChange(nextMm)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                Text(
                    text = stringResource(R.string.dim_scrub_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                )
            }
            Text(
                text = UnitConverter.format(valueMm, unitSystem),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.height(6.dp))
        when (unitSystem) {
            UnitSystem.FEET_INCHES_SUTAR -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    UnitSegmentStepperCard(
                        unitLabel = stringResource(R.string.unit_feet_short),
                        value = ftVal,
                        allowDecimal = false,
                        onValueChange = { incoming ->
                            ftVal = sanitizeTfv(incoming, allowDecimal = false)
                            emitFeetInchSutarFromText()
                        },
                        onFocusChange = { focused ->
                            ftFocused = focused
                            if (!focused) normalizeOnBlurIfAllUnfocused()
                        },
                        onStep = { delta -> stepSegment(DimensionSegment.FEET, delta) },
                        testTag = "${testTagPrefix}_ft",
                        modifier = Modifier.weight(1f)
                    )
                    UnitSegmentStepperCard(
                        unitLabel = stringResource(R.string.unit_inch_short),
                        value = inVal,
                        allowDecimal = false,
                        onValueChange = { incoming ->
                            inVal = sanitizeTfv(incoming, allowDecimal = false)
                            emitFeetInchSutarFromText()
                        },
                        onFocusChange = { focused ->
                            inFocused = focused
                            if (!focused) normalizeOnBlurIfAllUnfocused()
                        },
                        onStep = { delta -> stepSegment(DimensionSegment.INCHES, delta) },
                        testTag = "${testTagPrefix}_in",
                        modifier = Modifier.weight(1f)
                    )
                    UnitSegmentStepperCard(
                        unitLabel = stringResource(R.string.unit_sutar_short),
                        value = sutVal,
                        allowDecimal = true,
                        onValueChange = { incoming ->
                            sutVal = sanitizeTfv(incoming, allowDecimal = true)
                            emitFeetInchSutarFromText()
                        },
                        onFocusChange = { focused ->
                            sutFocused = focused
                            if (!focused) normalizeOnBlurIfAllUnfocused()
                        },
                        onStep = { delta -> stepSegment(DimensionSegment.SUTAR, delta) },
                        testTag = "${testTagPrefix}_sutar",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            UnitSystem.INCHES_SUTAR -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UnitSegmentStepperCard(
                        unitLabel = stringResource(R.string.unit_inch_short),
                        value = inVal,
                        allowDecimal = true,
                        onValueChange = { incoming ->
                            inVal = sanitizeTfv(incoming, allowDecimal = true)
                            emitFeetInchSutarFromText()
                        },
                        onFocusChange = { focused ->
                            inFocused = focused
                            if (!focused) normalizeOnBlurIfAllUnfocused()
                        },
                        onStep = { delta -> stepSegment(DimensionSegment.INCHES, delta) },
                        testTag = "${testTagPrefix}_in",
                        modifier = Modifier.weight(1f)
                    )
                    UnitSegmentStepperCard(
                        unitLabel = stringResource(R.string.unit_sutar_short),
                        value = sutVal,
                        allowDecimal = true,
                        onValueChange = { incoming ->
                            sutVal = sanitizeTfv(incoming, allowDecimal = true)
                            emitFeetInchSutarFromText()
                        },
                        onFocusChange = { focused ->
                            sutFocused = focused
                            if (!focused) normalizeOnBlurIfAllUnfocused()
                        },
                        onStep = { delta -> stepSegment(DimensionSegment.SUTAR, delta) },
                        testTag = "${testTagPrefix}_sutar",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            UnitSystem.MM -> {
                UnitSingleStepperBar(
                    unitLabel = stringResource(R.string.unit_mm_short),
                    value = mmVal,
                    allowDecimal = true,
                    onValueChange = { incoming ->
                        val clean = sanitizeTfv(incoming, allowDecimal = true)
                        mmVal = clean
                        val parsed = clean.text.toDoubleOrNull()
                        if (parsed != null) {
                            lastInternalMm = parsed
                            onValueMmChange(parsed)
                        }
                    },
                    onFocusChange = { focused ->
                        mmFocused = focused
                        if (!focused) {
                            if (mmVal.text.isBlank() || mmVal.text == ".") {
                                lastInternalMm = 0.0
                                onValueMmChange(0.0)
                            }
                            normalizeOnBlurIfAllUnfocused()
                        }
                    },
                    onStep = { delta -> stepSegment(DimensionSegment.MM, delta) },
                    testTag = "${testTagPrefix}_mm"
                )
            }
            UnitSystem.CM -> {
                UnitSingleStepperBar(
                    unitLabel = stringResource(R.string.unit_cm_short),
                    value = cmVal,
                    allowDecimal = true,
                    onValueChange = { incoming ->
                        val clean = sanitizeTfv(incoming, allowDecimal = true)
                        cmVal = clean
                        val parsed = clean.text.toDoubleOrNull()
                        if (parsed != null) {
                            val nextMm = UnitConverter.toMmFromCm(parsed)
                            lastInternalMm = nextMm
                            onValueMmChange(nextMm)
                        }
                    },
                    onFocusChange = { focused ->
                        cmFocused = focused
                        if (!focused) {
                            if (cmVal.text.isBlank() || cmVal.text == ".") {
                                lastInternalMm = 0.0
                                onValueMmChange(0.0)
                            }
                            normalizeOnBlurIfAllUnfocused()
                        }
                    },
                    onStep = { delta -> stepSegment(DimensionSegment.CM, delta) },
                    testTag = "${testTagPrefix}_cm"
                )
            }
        }
    }
}

@Composable
private fun UnitSegmentStepperCard(
    unitLabel: String,
    value: TextFieldValue,
    allowDecimal: Boolean,
    onValueChange: (TextFieldValue) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    onStep: (Int) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    allowNegative: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val stepThresholdPx = remember(density) { with(density) { 18.dp.toPx() } }

    var isFocused by remember { mutableStateOf(false) }
    var isScrubbing by remember { mutableStateOf(false) }
    val latestOnStep by rememberUpdatedState(onStep)

    val borderColor = when {
        isScrubbing || isFocused -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    }
    val containerColor = when {
        isScrubbing -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(if (isScrubbing || isFocused) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top section: vertical drag-to-scrub + direct text entry
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .pointerInput(enabled) {
                        if (!enabled) return@pointerInput
                        var dragAccumPx = 0f
                        detectVerticalDragGestures(
                            onDragStart = {
                                isScrubbing = true
                                dragAccumPx = 0f
                            },
                            onDragEnd = {
                                isScrubbing = false
                                dragAccumPx = 0f
                            },
                            onDragCancel = {
                                isScrubbing = false
                                dragAccumPx = 0f
                            },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                dragAccumPx += dragAmount
                                if (abs(dragAccumPx) >= stepThresholdPx) {
                                    // Swipe UP (negative dragAmount) increases value; swipe DOWN decreases value
                                    val steps = (-dragAccumPx / stepThresholdPx).toInt()
                                    if (steps != 0) {
                                        dragAccumPx += steps * stepThresholdPx
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        latestOnStep(steps)
                                    }
                                }
                            }
                        )
                    }
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = unitLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isScrubbing || isFocused) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.Default.UnfoldMore,
                        contentDescription = null,
                        tint = if (isScrubbing) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                        },
                        modifier = Modifier.size(13.dp)
                    )
                }

                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    enabled = enabled,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = MaterialTheme.typography.titleMedium.fontSize,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (allowDecimal || allowNegative) KeyboardType.Decimal else KeyboardType.Number
                    ),
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (value.text.isEmpty()) {
                                Text(
                                    text = "0",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                )
                            }
                            innerTextField()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focusState ->
                            isFocused = focusState.isFocused
                            onFocusChange(focusState.isFocused)
                        }
                        .testTag(testTag)
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

            // Bottom section: 48dp touch-target decrement / increment stepper arrows
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(bottomStart = 12.dp))
                        .clickable(enabled = enabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onStep(-1)
                        }
                        .testTag("${testTag}_down"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.dim_step_decrease, unitLabel),
                        tint = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(22.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(bottomEnd = 12.dp))
                        .clickable(enabled = enabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onStep(1)
                        }
                        .testTag("${testTag}_up"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowUp,
                        contentDescription = stringResource(R.string.dim_step_increase, unitLabel),
                        tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun UnitSingleStepperBar(
    unitLabel: String,
    value: TextFieldValue,
    allowDecimal: Boolean,
    onValueChange: (TextFieldValue) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    onStep: (Int) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    allowNegative: Boolean = false,
    prefixLabel: String? = null
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val stepThresholdPx = remember(density) { with(density) { 18.dp.toPx() } }

    var isFocused by remember { mutableStateOf(false) }
    var isScrubbing by remember { mutableStateOf(false) }
    val latestOnStep by rememberUpdatedState(onStep)

    val borderColor = when {
        isScrubbing || isFocused -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    }
    val containerColor = when {
        isScrubbing -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(if (isScrubbing || isFocused) 1.5.dp else 1.dp, borderColor),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp))
                    .clickable(enabled = enabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onStep(-1)
                    }
                    .testTag("${testTag}_down"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.dim_step_decrease, prefixLabel ?: unitLabel),
                    tint = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                    modifier = Modifier.size(22.dp)
                )
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(28.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            )

            Row(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .pointerInput(enabled) {
                        if (!enabled) return@pointerInput
                        var dragAccumPx = 0f
                        detectVerticalDragGestures(
                            onDragStart = {
                                isScrubbing = true
                                dragAccumPx = 0f
                            },
                            onDragEnd = {
                                isScrubbing = false
                                dragAccumPx = 0f
                            },
                            onDragCancel = {
                                isScrubbing = false
                                dragAccumPx = 0f
                            },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                dragAccumPx += dragAmount
                                if (abs(dragAccumPx) >= stepThresholdPx) {
                                    val steps = (-dragAccumPx / stepThresholdPx).toInt()
                                    if (steps != 0) {
                                        dragAccumPx += steps * stepThresholdPx
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        latestOnStep(steps)
                                    }
                                }
                            }
                        )
                    }
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (prefixLabel != null) {
                    Text(
                        text = prefixLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    enabled = enabled,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = MaterialTheme.typography.titleMedium.fontSize,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (allowDecimal || allowNegative) KeyboardType.Decimal else KeyboardType.Number
                    ),
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            if (value.text.isEmpty()) {
                                Text(
                                    text = "0",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                )
                            }
                            innerTextField()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { focusState ->
                            isFocused = focusState.isFocused
                            onFocusChange(focusState.isFocused)
                        }
                        .testTag(testTag)
                )
                Text(
                    text = unitLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = Icons.Default.UnfoldMore,
                    contentDescription = null,
                    tint = if (isScrubbing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.size(14.dp)
                )
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(28.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            )

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp))
                    .clickable(enabled = enabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onStep(1)
                    }
                    .testTag("${testTag}_up"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = stringResource(R.string.dim_step_increase, prefixLabel ?: unitLabel),
                    tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

/**
 * Single-value numeric field with focus-safe typing (no premature "0" snap when clearing),
 * vertical drag-to-scrub, and 48dp touch-target up/down stepper buttons.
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
    fun formatVal(v: Double): String = if (allowDecimal) {
        UnitConverter.formatEditableDecimal(v)
    } else {
        v.roundToInt().toString()
    }

    var lastInternalVal by remember(resetKey) { mutableDoubleStateOf(value) }
    var textVal by remember(resetKey) { mutableStateOf(textFieldAtEnd(formatVal(value))) }

    LaunchedEffect(value, resetKey) {
        if (abs(value - lastInternalVal) > 0.02) {
            lastInternalVal = value
            textVal = textFieldAtEnd(formatVal(value))
        }
    }

    val badgeLabel = if (unitSuffix.isNotBlank()) "$prefixLabel $unitSuffix" else prefixLabel

    UnitSegmentStepperCard(
        unitLabel = badgeLabel,
        value = textVal,
        allowDecimal = allowDecimal,
        allowNegative = allowNegative,
        enabled = enabled,
        onValueChange = { incoming ->
            val clean = sanitizeTfv(incoming, allowDecimal = allowDecimal, allowNegative = allowNegative)
            textVal = clean
            val parsed = clean.text.toDoubleOrNull()
            if (parsed != null) {
                val clamped = parsed.coerceIn(minValue, maxValue)
                lastInternalVal = clamped
                onValueChange(clamped)
            }
        },
        onFocusChange = { focused ->
            if (!focused) {
                if (textVal.text.isBlank() || textVal.text == "-" || textVal.text == ".") {
                    val zeroClamped = 0.0.coerceIn(minValue, maxValue)
                    lastInternalVal = zeroClamped
                    textVal = textFieldAtEnd(formatVal(zeroClamped))
                    onValueChange(zeroClamped)
                } else {
                    textVal = textFieldAtEnd(formatVal(lastInternalVal))
                }
            }
        },
        onStep = { deltaSteps ->
            val next = (lastInternalVal + deltaSteps * stepAmount).coerceIn(minValue, maxValue)
            lastInternalVal = next
            textVal = textFieldAtEnd(formatVal(next))
            onValueChange(next)
        },
        testTag = testTag,
        modifier = modifier
    )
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
