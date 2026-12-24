package com.bilal.woodworks.ui.components

import androidx.compose.ui.graphics.Color
import com.bilal.woodworks.ui.theme.GlassVariant
import com.bilal.woodworks.ui.theme.glassLiveBackdrop

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.data.local.prefs.LightingPreset
import com.bilal.woodworks.ui.theme.LocalGlassStyle
import kotlin.math.roundToInt

/**
 * Compact floating Lighting & Shadow popover overlaid on the live 3D viewport so users
 * see sun direction, shadow length, shadow strength, and lighting presets update in real time.
 */
@Composable
fun LightingShadowFloatingPanel(
    visible: Boolean,
    preset: LightingPreset,
    brightness: Float,
    shadowsEnabled: Boolean,
    azimuthDeg: Float,
    elevationDeg: Float,
    shadowIntensity: Float,
    onSelectPreset: (LightingPreset) -> Unit,
    onSetBrightness: (Float) -> Unit,
    onSetShadowsEnabled: (Boolean) -> Unit,
    onSetAzimuthDeg: (Float) -> Unit,
    onSetElevationDeg: (Float) -> Unit,
    onSetShadowIntensity: (Float) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
        exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom),
        modifier = modifier
    ) {
        val panelShape = RoundedCornerShape(16.dp)
        Surface(
            shape = panelShape,
            color = Color.Transparent,
            border = null,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .glassLiveBackdrop(shape = panelShape, variant = GlassVariant.OVERLAY)
                .testTag("lighting_shadow_panel")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.WbSunny,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.lighting_panel_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onReset,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("lighting_reset_btn")
                    ) {
                        Text(
                            text = stringResource(R.string.vs_reset_short),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("lighting_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Lighting preset chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LightingPreset.entries.forEach { item ->
                        val selected = item == preset
                        val label = when (item) {
                            LightingPreset.STUDIO -> stringResource(R.string.vs_light_studio)
                            LightingPreset.DAYLIGHT -> stringResource(R.string.vs_light_daylight)
                            LightingPreset.WORKSHOP -> stringResource(R.string.vs_light_workshop)
                            LightingPreset.SOFT -> stringResource(R.string.vs_light_soft)
                            LightingPreset.DRAMATIC -> stringResource(R.string.vs_light_dramatic)
                        }
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectPreset(item) },
                            label = { Text(label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("lighting_preset_${item.name.lowercase()}")
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                // Shadows toggle row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.vs_shadows),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Switch(
                        checked = shadowsEnabled,
                        onCheckedChange = onSetShadowsEnabled,
                        modifier = Modifier.testTag("lighting_shadows_switch")
                    )
                }

                CompactLightingSlider(
                    label = stringResource(R.string.vs_brightness),
                    valueText = "${(brightness * 100f).roundToInt()}%",
                    value = brightness,
                    valueRange = 0.6f..1.5f,
                    onValueChange = onSetBrightness,
                    testTag = "lighting_brightness_slider"
                )
                CompactLightingSlider(
                    label = stringResource(R.string.vs_sun_angle),
                    valueText = "${azimuthDeg.roundToInt()}°",
                    value = azimuthDeg,
                    valueRange = 0f..360f,
                    onValueChange = onSetAzimuthDeg,
                    testTag = "lighting_azimuth_slider"
                )
                CompactLightingSlider(
                    label = stringResource(R.string.vs_sun_height),
                    valueText = "${elevationDeg.roundToInt()}°",
                    value = elevationDeg,
                    valueRange = 15f..85f,
                    onValueChange = onSetElevationDeg,
                    testTag = "lighting_elevation_slider"
                )
                if (shadowsEnabled) {
                    CompactLightingSlider(
                        label = stringResource(R.string.vs_shadow_strength),
                        valueText = "${(shadowIntensity * 100f).roundToInt()}%",
                        value = shadowIntensity,
                        valueRange = 0.15f..1.0f,
                        onValueChange = onSetShadowIntensity,
                        testTag = "lighting_shadow_strength_slider"
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactLightingSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    testTag: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .testTag(testTag)
        )
    }
}
