package com.bilal.woodworks.ui.ar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.domain.ar.ArMeasureTab
import com.bilal.woodworks.domain.ar.ArSpace
import com.bilal.woodworks.domain.ar.ArUnits
import com.bilal.woodworks.ui.theme.LightAccent
import com.bilal.woodworks.ui.theme.StatusSuccessDark
import com.bilal.woodworks.ui.theme.StatusWarningDark

/**
 * Screen 31 — AR Measure overlay.
 * Provides center crosshair reticle, Width / Height / Depth tabs, live mm & ft-in readout,
 * low-tracking "hold phone steady" hint, Undo point, accuracy disclaimer, and Check Fit button.
 */
@Composable
fun ArMeasureOverlay(
    activeTab: ArMeasureTab,
    activePointsCount: Int,
    liveDistanceMm: Double?,
    arSpace: ArSpace,
    isLowTrackingQuality: Boolean,
    onSelectTab: (ArMeasureTab) -> Unit,
    onDropPoint: () -> Unit,
    onUndoPoint: () -> Unit,
    onOpenFitCheck: () -> Unit,
    onDoneMeasuring: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        // Center crosshair reticle
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isLowTrackingQuality) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = StatusWarningDark.copy(alpha = 0.92f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = null,
                            tint = Color(0xFF231508),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.ar_measure_hold_steady),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF231508)
                        )
                    }
                }
            }

            if (liveDistanceMm != null) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, LightAccent.copy(alpha = 0.75f))
                ) {
                    Text(
                        text = ArUnits.formatMmAndFtIn(liveDistanceMm),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = LightAccent,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }

            Canvas(modifier = Modifier.size(48.dp)) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val r = size.minDimension * 0.36f
                drawCircle(color = Color.Black.copy(alpha = 0.45f), radius = r + 2f, style = Stroke(width = 5f))
                drawCircle(color = LightAccent, radius = r, style = Stroke(width = 3f))
                drawLine(Color.White, Offset(c.x - 10f, c.y), Offset(c.x + 10f, c.y), strokeWidth = 3f)
                drawLine(Color.White, Offset(c.x, c.y - 10f), Offset(c.x, c.y + 10f), strokeWidth = 3f)
                drawCircle(color = LightAccent, radius = 4f, center = c)
            }
        }

        // Bottom control sheet
        Surface(
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
            color = Color(0xFF1B140E).copy(alpha = 0.94f),
            border = BorderStroke(1.dp, LightAccent.copy(alpha = 0.30f)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .testTag("ar_measure_panel")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Width / Height / Depth tabs with saved value indicators
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        ArMeasureTab.WIDTH to R.string.dim_width,
                        ArMeasureTab.HEIGHT to R.string.dim_height,
                        ArMeasureTab.DEPTH to R.string.dim_depth
                    ).forEach { (tab, labelRes) ->
                        val savedVal = arSpace.valueFor(tab)
                        val selected = tab == activeTab
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectTab(tab) },
                            label = {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = stringResource(labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                    Text(
                                        text = savedVal?.let { ArUnits.formatMm(it) } ?: "—",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) Color(0xFF231508).copy(alpha = 0.8f)
                                        else if (savedVal != null) StatusSuccessDark
                                        else Color.White.copy(alpha = 0.5f)
                                    )
                                }
                            },
                            leadingIcon = if (savedVal != null) {
                                {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = if (selected) Color(0xFF231508) else StatusSuccessDark,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = LightAccent,
                                selectedLabelColor = Color(0xFF231508),
                                containerColor = Color.White.copy(alpha = 0.08f),
                                labelColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("ar_measure_tab_${tab.name.lowercase()}")
                        )
                    }
                }

                // Point status + tap instruction
                Text(
                    text = when (activePointsCount) {
                        0 -> stringResource(R.string.ar_measure_tap_first)
                        1 -> stringResource(R.string.ar_measure_tap_second)
                        else -> arSpace.valueFor(activeTab)?.let {
                            stringResource(R.string.ar_measure_saved_value, ArUnits.formatMmAndFtIn(it))
                        } ?: stringResource(R.string.ar_measure_tap_first)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.86f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                // Drop Point & Undo Point row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onUndoPoint,
                        enabled = activePointsCount > 0 || arSpace.valueFor(activeTab) != null,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier
                            .weight(0.45f)
                            .height(50.dp)
                            .testTag("ar_measure_undo_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.ar_measure_undo))
                    }

                    Button(
                        onClick = onDropPoint,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LightAccent,
                            contentColor = Color(0xFF231508)
                        ),
                        modifier = Modifier
                            .weight(0.55f)
                            .height(50.dp)
                            .testTag("ar_measure_add_point_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(
                                if (activePointsCount == 1) R.string.ar_measure_set_end_point
                                else R.string.ar_measure_set_start_point
                            ),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Accuracy disclaimer (mandatory)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = LightAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.ar_measure_disclaimer),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                }

                // Done / Check Fit row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDoneMeasuring,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier
                            .weight(0.4f)
                            .height(48.dp)
                    ) {
                        Text(stringResource(R.string.action_close))
                    }
                    Button(
                        onClick = onOpenFitCheck,
                        enabled = arSpace.hasAnyMeasurement,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White,
                            disabledContainerColor = Color.White.copy(alpha = 0.14f),
                            disabledContentColor = Color.White.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .weight(0.6f)
                            .height(48.dp)
                            .testTag("ar_open_fit_check_btn")
                    ) {
                        Icon(Icons.Default.Straighten, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.ar_check_fit_btn),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
