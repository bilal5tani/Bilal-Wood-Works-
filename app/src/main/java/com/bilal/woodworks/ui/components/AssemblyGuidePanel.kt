package com.bilal.woodworks.ui.components

import androidx.compose.ui.graphics.Color
import com.bilal.woodworks.ui.theme.GlassVariant
import com.bilal.woodworks.ui.theme.glassLiveBackdrop

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.domain.calc.AssemblyStep
import com.bilal.woodworks.ui.theme.LocalGlassStyle
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

enum class AssemblyDisplayMode {
    BUILD_UP,
    ISOLATE_STEP,
    SHOW_ALL
}

@Composable
fun AssemblyGuidePanel(
    visible: Boolean,
    steps: List<AssemblyStep>,
    currentStepIndex: Int,
    displayMode: AssemblyDisplayMode,
    isAutoPlaying: Boolean,
    explodedFactor: Float,
    isUrdu: Boolean,
    onStepChange: (Int) -> Unit,
    onDisplayModeChange: (AssemblyDisplayMode) -> Unit,
    onToggleAutoPlay: () -> Unit,
    onExplodedChange: (Float) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(visible, isAutoPlaying, currentStepIndex, steps.size) {
        if (visible && isAutoPlaying && steps.isNotEmpty()) {
            delay(2400L)
            val next = if (currentStepIndex < steps.lastIndex) currentStepIndex + 1 else 0
            onStepChange(next)
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier
    ) {
        val panelShape = RoundedCornerShape(20.dp)
        Surface(
            shape = panelShape,
            color = Color.Transparent,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            border = null,
            modifier = Modifier
                .fillMaxWidth()
                .glassLiveBackdrop(shape = panelShape, variant = GlassVariant.SHEET)
                .testTag("assembly_guide_panel")
        ) {
            if (steps.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.assembly_guide_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.action_close)
                        )
                    }
                }
            } else {
                val safeIdx = currentStepIndex.coerceIn(0, steps.lastIndex)
                val step = steps[safeIdx]
                val progress = step.stepNumber.toFloat() / step.totalSteps.toFloat()
                val stageTitle = if (isUrdu) step.stage.titleUr else step.stage.titleEn
                val stageTip = if (isUrdu) step.stage.tipUr else step.stage.tipEn

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Build,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.assembly_guide_step_fmt, step.stepNumber, step.totalSteps),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "• " + stringResource(R.string.assembly_guide_parts_fmt, step.pieceCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("assembly_guide_close_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.action_close),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    ExpressiveWavyLinearProgress(
                        progress = progress,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = stageTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stageTip,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (step.jointSummary.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = step.jointSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    // Display mode chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = displayMode == AssemblyDisplayMode.BUILD_UP,
                            onClick = { onDisplayModeChange(AssemblyDisplayMode.BUILD_UP) },
                            label = {
                                Text(
                                    text = stringResource(R.string.assembly_guide_mode_build),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            modifier = Modifier.testTag("assembly_mode_build_chip")
                        )
                        FilterChip(
                            selected = displayMode == AssemblyDisplayMode.ISOLATE_STEP,
                            onClick = { onDisplayModeChange(AssemblyDisplayMode.ISOLATE_STEP) },
                            label = {
                                Text(
                                    text = stringResource(R.string.assembly_guide_mode_isolate),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            modifier = Modifier.testTag("assembly_mode_isolate_chip")
                        )
                        FilterChip(
                            selected = displayMode == AssemblyDisplayMode.SHOW_ALL,
                            onClick = { onDisplayModeChange(AssemblyDisplayMode.SHOW_ALL) },
                            label = {
                                Text(
                                    text = stringResource(R.string.assembly_guide_mode_all),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            modifier = Modifier.testTag("assembly_mode_all_chip")
                        )
                    }

                    // Live explode slider + transport controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.assembly_guide_explode_label, (explodedFactor * 100f).roundToInt()),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.width(74.dp)
                        )
                        Slider(
                            value = explodedFactor,
                            onValueChange = onExplodedChange,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("assembly_explode_slider")
                        )
                        FilledTonalIconButton(
                            onClick = { if (safeIdx > 0) onStepChange(safeIdx - 1) },
                            enabled = safeIdx > 0,
                            modifier = Modifier.testTag("assembly_prev_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.NavigateBefore,
                                contentDescription = stringResource(R.string.assembly_guide_prev)
                            )
                        }
                        FilledTonalIconButton(
                            onClick = onToggleAutoPlay,
                            modifier = Modifier.testTag("assembly_play_btn")
                        ) {
                            Icon(
                                imageVector = if (isAutoPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = stringResource(
                                    if (isAutoPlaying) R.string.assembly_guide_pause else R.string.assembly_guide_play
                                )
                            )
                        }
                        FilledTonalIconButton(
                            onClick = { if (safeIdx < steps.lastIndex) onStepChange(safeIdx + 1) },
                            enabled = safeIdx < steps.lastIndex,
                            modifier = Modifier.testTag("assembly_next_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.NavigateNext,
                                contentDescription = stringResource(R.string.assembly_guide_next)
                            )
                        }
                    }
                }
            }
        }
    }
}
