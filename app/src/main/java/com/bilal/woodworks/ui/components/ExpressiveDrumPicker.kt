package com.bilal.woodworks.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bilal.woodworks.R
import com.bilal.woodworks.domain.units.UnitConverter
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure math helper for cylindrical drum perspective transforms.
 * Returns normalized distance from the viewport center in item-height units.
 */
internal object DrumWheelMath {
    fun signedItemOffset(
        itemOffsetPx: Int,
        itemSizePx: Int,
        viewportStartOffsetPx: Int,
        viewportEndOffsetPx: Int
    ): Float {
        if (itemSizePx <= 0) return 0f
        val viewportCenter = (viewportStartOffsetPx + viewportEndOffsetPx) / 2f
        val itemCenter = itemOffsetPx + itemSizePx / 2f
        return (itemCenter - viewportCenter) / itemSizePx.toFloat()
    }

    fun rotationXDeg(signedOffset: Float): Float =
        (-signedOffset * 30f).coerceIn(-68f, 68f)

    fun scaleFactor(signedOffset: Float): Float =
        (1f - abs(signedOffset) * 0.16f).coerceIn(0.74f, 1f)

    fun alphaFactor(signedOffset: Float): Float =
        (1f - abs(signedOffset) * 0.52f).coerceIn(0.22f, 1f)

    fun indexForValue(
        value: Double,
        minValue: Double,
        step: Double,
        maxIndex: Int
    ): Int {
        if (step <= 0.0 || maxIndex <= 0) return 0
        return ((value - minValue) / step).roundToInt().coerceIn(0, maxIndex)
    }

    fun valueForIndex(
        index: Int,
        minValue: Double,
        step: Double
    ): Double = minValue + index * step
}

/**
 * Material 3 Expressive cylindrical scroll field (Wheel / Number / Drum Picker).
 *
 * Features:
 * - Real 3D barrel perspective via `graphicsLayer` with zero per-pixel recomposition.
 * - Snapping physics (`rememberSnapFlingBehavior`) with crisp haptic tick per row.
 * - Expressive animated center selection pill lens with edge indicator ticks.
 * - Top and bottom soft cylinder fade gradients.
 * - Tap adjacent row to smoothly roll into focus; tap center row to type an exact value.
 */
@Composable
fun ExpressiveDrumWheel(
    label: String,
    selectedIndex: Int,
    itemCount: Int,
    itemLabel: (Int) -> String,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    compact: Boolean = false,
    itemHeight: Dp = if (compact) 34.dp else 38.dp,
    showTopLabel: Boolean = true,
    testTag: String = "drum_wheel",
    onCenterTap: (() -> Unit)? = null
) {
    val safeCount = itemCount.coerceAtLeast(1)
    val clampedSelected = selectedIndex.coerceIn(0, safeCount - 1)
    val visibleRows = 3
    val drumHeight = itemHeight * visibleRows
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = clampedSelected)
    val snapBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    val latestOnChange by rememberUpdatedState(onSelectedIndexChange)
    val latestOnCenterTap by rememberUpdatedState(onCenterTap)
    val latestSafeCount by rememberUpdatedState(safeCount)

    var lastEmittedIndex by remember { mutableIntStateOf(clampedSelected) }
    var isSyncingFromOutside by remember { mutableStateOf(false) }

    val centerIndex by remember {
        derivedStateOf {
            val layout = listState.layoutInfo
            val items = layout.visibleItemsInfo
            if (items.isEmpty()) {
                listState.firstVisibleItemIndex.coerceIn(0, latestSafeCount - 1)
            } else {
                val viewportCenter = (layout.viewportStartOffset + layout.viewportEndOffset) / 2f
                items.minByOrNull { abs((it.offset + it.size / 2f) - viewportCenter) }
                    ?.index
                    ?.coerceIn(0, latestSafeCount - 1)
                    ?: listState.firstVisibleItemIndex.coerceIn(0, latestSafeCount - 1)
            }
        }
    }

    // Sync drum smoothly when value changes from outside (part switch, unit change, quick-type, reset)
    LaunchedEffect(clampedSelected, safeCount) {
        if (!listState.isScrollInProgress && clampedSelected != centerIndex) {
            isSyncingFromOutside = true
            try {
                lastEmittedIndex = clampedSelected
                listState.scrollToItem(clampedSelected)
            } finally {
                isSyncingFromOutside = false
            }
        } else if (clampedSelected != lastEmittedIndex && !listState.isScrollInProgress) {
            lastEmittedIndex = clampedSelected
        }
    }

    // Fire tactile haptics and emit updates when the user spins the drum
    LaunchedEffect(listState) {
        var previousIndex = clampedSelected
        snapshotFlow { listState.isScrollInProgress to centerIndex }
            .distinctUntilChanged()
            .collect { (scrolling, idx) ->
                if (isSyncingFromOutside) {
                    previousIndex = idx
                    return@collect
                }
                if (idx != previousIndex && scrolling) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    previousIndex = idx
                }
                if (idx != lastEmittedIndex) {
                    lastEmittedIndex = idx
                    previousIndex = idx
                    latestOnChange(idx)
                }
            }
    }

    val isActive = listState.isScrollInProgress
    val containerBase = MaterialTheme.colorScheme.surfaceContainerLow
    val containerColor by animateColorAsState(
        targetValue = if (isActive) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            containerBase
        },
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "drum_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isActive) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
        },
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "drum_border"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isActive) 1.5.dp else 1.dp,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "drum_border_w"
    )
    val lensAlpha by animateFloatAsState(
        targetValue = if (isActive) 0.72f else 0.42f,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "drum_lens_alpha"
    )
    val lensScale by animateFloatAsState(
        targetValue = if (isActive) 1.03f else 1f,
        animationSpec = ExpressiveMotion.spatialSpring(),
        label = "drum_lens_scale"
    )

    val labelColor by animateColorAsState(
        targetValue = if (isActive) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "drum_label_color"
    )

    Surface(
        shape = RoundedCornerShape(if (compact) 18.dp else 22.dp),
        color = containerColor,
        border = BorderStroke(borderWidth, borderColor),
        modifier = modifier
            .alpha(if (enabled) 1f else 0.5f)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = if (showTopLabel) 6.dp else 2.dp, bottom = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (showTopLabel) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = labelColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    letterSpacing = 0.4.sp,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(drumHeight)
                    .padding(horizontal = if (compact) 4.dp else 6.dp),
                contentAlignment = Alignment.Center
            ) {
                // M3 Expressive centered selection lens pill
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeight)
                        .graphicsLayer {
                            scaleX = lensScale
                            scaleY = lensScale
                        }
                        .clip(RoundedCornerShape(if (compact) 11.dp else 14.dp))
                        .background(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = lensAlpha)
                        )
                ) {
                    // Subtle mechanical indicator ticks on both edges of the center lens
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 3.dp)
                            .width(2.5.dp)
                            .height(12.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = if (isActive) 0.9f else 0.45f))
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 3.dp)
                            .width(2.5.dp)
                            .height(12.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = if (isActive) 0.9f else 0.45f))
                    )
                }

                // Cylindrical snapping drum list
                LazyColumn(
                    state = listState,
                    flingBehavior = snapBehavior,
                    userScrollEnabled = enabled,
                    contentPadding = PaddingValues(vertical = itemHeight),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxSize()
                        .semantics {
                            contentDescription = "$label ${itemLabel(clampedSelected)}"
                        }
                ) {
                    items(
                        count = safeCount,
                        key = { it }
                    ) { index ->
                        val isCenter = index == centerIndex
                        val text = remember(index, itemLabel) { itemLabel(index) }
                        val itemHeightPx = remember(density, itemHeight) {
                            with(density) { itemHeight.toPx() }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(itemHeight)
                                .graphicsLayer {
                                    val layout = listState.layoutInfo
                                    val info = layout.visibleItemsInfo.firstOrNull { it.index == index }
                                    if (info != null) {
                                        val offset = DrumWheelMath.signedItemOffset(
                                            itemOffsetPx = info.offset,
                                            itemSizePx = info.size,
                                            viewportStartOffsetPx = layout.viewportStartOffset,
                                            viewportEndOffsetPx = layout.viewportEndOffset
                                        )
                                        rotationX = DrumWheelMath.rotationXDeg(offset)
                                        val scale = DrumWheelMath.scaleFactor(offset)
                                        scaleX = scale
                                        scaleY = scale
                                        alpha = DrumWheelMath.alphaFactor(offset)
                                        cameraDistance = 12f * density.density
                                    } else {
                                        val roughOffset = (index - listState.firstVisibleItemIndex)
                                            .toFloat()
                                            .coerceIn(-2f, 2f)
                                        rotationX = DrumWheelMath.rotationXDeg(roughOffset)
                                        val scale = DrumWheelMath.scaleFactor(roughOffset)
                                        scaleX = scale
                                        scaleY = scale
                                        alpha = DrumWheelMath.alphaFactor(roughOffset)
                                        cameraDistance = (itemHeightPx / 3f).coerceAtLeast(8f)
                                    }
                                }
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = enabled) {
                                    if (index == centerIndex) {
                                        latestOnCenterTap?.invoke()
                                    } else {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        scope.launch {
                                            listState.animateScrollToItem(index)
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = text,
                                style = if (compact) {
                                    MaterialTheme.typography.titleSmall
                                } else {
                                    MaterialTheme.typography.titleMedium
                                },
                                fontWeight = if (isCenter) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isCenter) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip
                            )
                        }
                    }
                }

                // Top cylinder fade gradient
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(itemHeight * 0.85f)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(containerColor, Color.Transparent)
                            )
                        )
                )

                // Bottom cylinder fade gradient
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(itemHeight * 0.85f)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, containerColor)
                            )
                        )
                )
            }
        }
    }
}

/**
 * Compact step selector pill bar (e.g., 1 · 5 · 10 · 50 mm) with 48dp accessible touch targets.
 */
@Composable
fun ExpressiveStepChipRow(
    steps: List<Int>,
    selectedStep: Int,
    unitSuffix: String,
    onSelectStep: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        steps.forEach { step ->
            val selected = step == selectedStep
            val bg by animateColorAsState(
                targetValue = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f)
                },
                animationSpec = ExpressiveMotion.effectsSpring(),
                label = "step_bg_$step"
            )
            val fg by animateColorAsState(
                targetValue = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = ExpressiveMotion.effectsSpring(),
                label = "step_fg_$step"
            )
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .background(bg)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectStep(step)
                    }
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (unitSuffix.isNotEmpty() && selected) "±$step$unitSuffix" else "±$step",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = fg,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/**
 * Reusable single-value Material 3 Expressive Drum Picker field for settings/rules/tenons/gap inputs.
 * Combines a sleek cylindrical scroll drum with tap-to-type exact keyboard entry.
 */
@Composable
fun ExpressiveSingleDrumField(
    label: String,
    value: Double,
    minValue: Double,
    maxValue: Double,
    step: Double,
    unitSuffix: String,
    onValueChange: (Double) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    allowDecimal: Boolean = step < 1.0,
    allowNegative: Boolean = minValue < 0.0,
    compact: Boolean = false,
    testTag: String = "single_drum_field"
) {
    var showTypeDialog by remember { mutableStateOf(false) }

    val effectiveMin = minOf(minValue, value)
    val effectiveMax = maxOf(maxValue, value)
    val itemCount = (((effectiveMax - effectiveMin) / step).roundToInt() + 1).coerceAtLeast(1)
    val selectedIndex = DrumWheelMath.indexForValue(value, effectiveMin, step, itemCount - 1)

    val displayBadge = if (unitSuffix.isNotBlank()) "$label ($unitSuffix)" else label
    val currentValueLabel = if (allowDecimal) {
        UnitConverter.formatEditableDecimal(value)
    } else {
        value.roundToInt().toString()
    }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (unitSuffix.isNotBlank()) "$currentValueLabel $unitSuffix" else currentValueLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                softWrap = false
            )
        }
        Spacer(Modifier.height(2.dp))
        ExpressiveDrumWheel(
            label = unitSuffix.ifBlank { label },
            selectedIndex = selectedIndex,
            itemCount = itemCount,
            itemLabel = { idx ->
                val v = DrumWheelMath.valueForIndex(idx, effectiveMin, step)
                if (allowDecimal) UnitConverter.formatEditableDecimal(v) else v.roundToInt().toString()
            },
            onSelectedIndexChange = { idx ->
                val next = DrumWheelMath.valueForIndex(idx, effectiveMin, step)
                    .coerceIn(effectiveMin, effectiveMax)
                if (abs(next - value) > step * 0.05) {
                    onValueChange(next)
                }
            },
            enabled = enabled,
            compact = compact,
            showTopLabel = false,
            onCenterTap = { if (enabled) showTypeDialog = true },
            testTag = testTag,
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (showTypeDialog) {
        DrumQuickTypeDialog(
            title = displayBadge,
            initialText = currentValueLabel,
            unitSuffix = unitSuffix,
            allowDecimal = allowDecimal,
            allowNegative = allowNegative,
            onConfirm = { raw ->
                val parsed = raw.toDoubleOrNull()
                if (parsed != null) {
                    onValueChange(parsed.coerceIn(minValue, maxOf(maxValue, parsed)))
                }
                showTypeDialog = false
            },
            onDismiss = { showTypeDialog = false }
        )
    }
}

/**
 * Clean Material 3 Expressive modal dialog for instant exact numeric typing
 * when a user taps a drum's center number or the keypad icon.
 */
@Composable
fun DrumQuickTypeDialog(
    title: String,
    initialText: String,
    unitSuffix: String,
    allowDecimal: Boolean,
    allowNegative: Boolean = false,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var tfv by remember {
        mutableStateOf(
            TextFieldValue(
                text = initialText,
                selection = TextRange(0, initialText.length)
            )
        )
    }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            OutlinedTextField(
                value = tfv,
                onValueChange = { incoming ->
                    val cleaned = UnitConverter.sanitizeNumericInput(
                        raw = incoming.text,
                        allowDecimal = allowDecimal,
                        allowNegative = allowNegative
                    )
                    tfv = incoming.copy(
                        text = cleaned,
                        selection = TextRange(
                            incoming.selection.start.coerceIn(0, cleaned.length),
                            incoming.selection.end.coerceIn(0, cleaned.length)
                        )
                    )
                },
                singleLine = true,
                suffix = if (unitSuffix.isNotBlank()) {
                    { Text(unitSuffix, style = MaterialTheme.typography.labelMedium) }
                } else null,
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (allowDecimal || allowNegative) KeyboardType.Decimal else KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { onConfirm(tfv.text.ifBlank { "0" }) }
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .testTag("drum_quick_type_input")
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(tfv.text.ifBlank { "0" }) },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("drum_quick_type_apply")
            ) {
                Text(stringResource(R.string.action_apply))
            }
        },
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

/**
 * Keypad button opening direct typing for any wheel picker. Preserves full 48dp touch target.
 */
@Composable
fun DrumKeypadIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "drum_keypad_btn"
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.testTag(testTag)
    ) {
        Icon(
            imageVector = Icons.Outlined.Dialpad,
            contentDescription = stringResource(R.string.dim_quick_type_cd),
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(19.dp)
        )
    }
}
