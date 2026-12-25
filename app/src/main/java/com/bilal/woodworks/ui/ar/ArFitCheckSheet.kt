package com.bilal.woodworks.ui.ar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.domain.ar.ArAxisFit
import com.bilal.woodworks.domain.ar.ArFitCheckResult
import com.bilal.woodworks.domain.ar.ArFitStatus
import com.bilal.woodworks.domain.ar.ArMeasureTab
import com.bilal.woodworks.domain.ar.ArUnits
import com.bilal.woodworks.ui.theme.LightAccent
import com.bilal.woodworks.ui.theme.StatusErrorLight
import com.bilal.woodworks.ui.theme.StatusSuccessLight
import com.bilal.woodworks.ui.theme.StatusWarningLight
import com.bilal.woodworks.ui.viewmodel.EditorViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Screen 32 — Fit Check & Smart Resize Bottom Sheet.
 * Compares measured [ArSpace] against the design size, displays suggested dimensions
 * (leaving 20 mm clearance), real cost delta, and plywood sheet count delta via
 * [EditorViewModel.previewResizeImpact] (backed by the existing SmartResizeEngine).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArFitCheckSheet(
    designTitle: String,
    fitCheck: ArFitCheckResult,
    currencySymbol: String,
    editorViewModel: EditorViewModel,
    onApplyResize: (widthMm: Double, heightMm: Double, depthMm: Double) -> Unit,
    onKeepOriginal: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val impact by produceState<EditorViewModel.ResizePreviewImpact?>(
        initialValue = null,
        fitCheck.suggestedWidthMm,
        fitCheck.suggestedHeightMm,
        fitCheck.suggestedDepthMm
    ) {
        value = withContext(Dispatchers.Default) {
            editorViewModel.previewResizeImpact(
                widthMm = fitCheck.suggestedWidthMm,
                heightMm = fitCheck.suggestedHeightMm,
                depthMm = fitCheck.suggestedDepthMm
            )
        }
    }

    val isFitsAll = fitCheck.status == ArFitStatus.FITS

    ModalBottomSheet(
        onDismissRequest = onKeepOriginal,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("ar_fit_check_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Status header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val badgeColor = if (isFitsAll) StatusSuccessLight else StatusWarningLight
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(badgeColor.copy(alpha = 0.14f))
                ) {
                    Icon(
                        imageVector = if (isFitsAll) Icons.Default.CheckCircle else Icons.Default.Warning,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(
                            if (isFitsAll) R.string.ar_fit_header_fits else R.string.ar_fit_header_resize_needed
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = designTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Per-axis comparison cards
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                fitCheck.axes.forEach { axis ->
                    ArAxisFitRow(axisFit = axis)
                }
            }

            // Suggested resize + cost & plywood sheet impact card
            if (fitCheck.hasAnyResizeSuggestion) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.AspectRatio,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.ar_fit_suggested_title, fitCheck.clearanceMm.roundToInt()),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "W ${ArUnits.formatMm(fitCheck.suggestedWidthMm)}  ×  " +
                                "H ${ArUnits.formatMm(fitCheck.suggestedHeightMm)}  ×  " +
                                "D ${ArUnits.formatMm(fitCheck.suggestedDepthMm)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        val preview = impact
                        if (preview == null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                Text(
                                    text = stringResource(R.string.ar_fit_calculating_cost),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else if (preview.isBlocked) {
                            Text(
                                text = stringResource(R.string.ar_fit_resize_blocked),
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusErrorLight
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                val sign = if (preview.costDelta >= 0) "+" else "−"
                                ArImpactMetric(
                                    label = stringResource(R.string.ar_fit_cost_diff_label),
                                    value = "$sign$currencySymbol ${abs(preview.costDelta).roundToInt()}",
                                    tint = if (preview.costDelta <= 0) StatusSuccessLight else StatusWarningLight
                                )
                                val sheetSign = if (preview.sheetDelta > 0) "+" else ""
                                ArImpactMetric(
                                    label = stringResource(R.string.ar_fit_sheets_label),
                                    value = "${preview.currentSheets} → ${preview.newSheets} ($sheetSign${preview.sheetDelta})",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        onApplyResize(
                            fitCheck.suggestedWidthMm,
                            fitCheck.suggestedHeightMm,
                            fitCheck.suggestedDepthMm
                        )
                    },
                    enabled = impact?.isBlocked != true,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("ar_apply_resize_btn")
                ) {
                    Text(
                        text = stringResource(R.string.ar_fit_apply_update_cost),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            OutlinedButton(
                onClick = onKeepOriginal,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("ar_keep_original_btn")
            ) {
                Text(text = stringResource(R.string.ar_fit_keep_original))
            }
        }
    }
}

@Composable
private fun ArAxisFitRow(axisFit: ArAxisFit) {
    val labelRes = when (axisFit.axis) {
        ArMeasureTab.WIDTH -> R.string.dim_width
        ArMeasureTab.HEIGHT -> R.string.dim_height
        ArMeasureTab.DEPTH -> R.string.dim_depth
    }
    val statusColor = when {
        axisFit.roomMm == null -> MaterialTheme.colorScheme.outline
        axisFit.fits -> StatusSuccessLight
        else -> StatusErrorLight
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(labelRes),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(
                        R.string.ar_fit_design_vs_room,
                        ArUnits.formatMm(axisFit.designMm),
                        axisFit.roomMm?.let { ArUnits.formatMm(it) } ?: "—"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            val diff = axisFit.diffMm
            if (diff != null) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = statusColor.copy(alpha = 0.14f)
                ) {
                    val sign = if (diff >= 0) "+" else "−"
                    Text(
                        text = "$sign${abs(diff).roundToInt()} mm",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ArImpactMetric(label: String, value: String, tint: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = tint
        )
    }
}
