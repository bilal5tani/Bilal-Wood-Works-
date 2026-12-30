package com.bilal.woodworks.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.domain.model.MaterialCategory
import kotlin.math.roundToInt

data class MaterialColorPreset(
    val name: String,
    val colorHex: Long
)

object MaterialColorCatalog {

    val factoryDefaultByMaterialId: Map<String, Long> = mapOf(
        "wood_diyar" to 0xFFC59B6D,
        "wood_sheesham" to 0xFF7B4828,
        "wood_kail" to 0xFFD9B88C,
        "wood_partal" to 0xFFDCC49E,
        "sheet_plywood_19" to 0xFFB8895A,
        "sheet_laminate_19" to 0xFF8C5A34,
        "sheet_mdf_16" to 0xFFA67C52,
        "sheet_lasani_16" to 0xFFC8A67D,
        "sheet_pvc_16" to 0xFFE6ECF0,
        "sheet_mdf_6" to 0xFFD2B48C,
        "edge_pvc_05mm" to 0xFFAA7B51,
        "edge_pvc_1mm" to 0xFF8E5E36,
        "edge_pvc_2mm" to 0xFF7A4A25,
        "pvc_gola_profile" to 0xFFD2D8DE,
        "pvc_trim_patti" to 0xFFE6ECF0,
        "hw_hanger_rod" to 0xFFB0B8C1,
        "glass_clear_6" to 0xFF9ED8E8,
        "mirror_5" to 0xFFBFD7EA,
        "jali_ms_grill" to 0xFF5A5A5A
    )

    fun factoryDefaultHex(materialId: String, category: MaterialCategory): Long {
        return factoryDefaultByMaterialId[materialId] ?: when (category) {
            MaterialCategory.SOLID_WOOD -> 0xFF9C6B3F
            MaterialCategory.SHEET -> 0xFFB8895A
            MaterialCategory.EDGE_BANDING -> 0xFF7A4A25
            MaterialCategory.GLASS -> 0xFF9ED8E8
            MaterialCategory.MIRROR -> 0xFFBFD7EA
            MaterialCategory.JALI -> 0xFF5A5A5A
            MaterialCategory.HARDWARE -> 0xFFB0B8C1
            MaterialCategory.FINISHING -> 0xFF8C5A34
        }
    }

    val solidWoodPresets = listOf(
        MaterialColorPreset("Sheesham", 0xFF7B4828),
        MaterialColorPreset("Diyar", 0xFFC59B6D),
        MaterialColorPreset("Kail", 0xFFD9B88C),
        MaterialColorPreset("Partal", 0xFFDCC49E),
        MaterialColorPreset("Teak", 0xFF9C6234),
        MaterialColorPreset("Dark Walnut", 0xFF4A2C1D),
        MaterialColorPreset("Oak", 0xFFC8A165)
    )

    val sheetAndPlywoodPresets = listOf(
        MaterialColorPreset("Plywood", 0xFFB8895A),
        MaterialColorPreset("UV Walnut", 0xFF8C5A34),
        MaterialColorPreset("MDF Natural", 0xFFA67C52),
        MaterialColorPreset("Lasani Oak", 0xFFC8A67D),
        MaterialColorPreset("PVC White", 0xFFE6ECF0),
        MaterialColorPreset("Off-White", 0xFFF2EDE4),
        MaterialColorPreset("Charcoal", 0xFF333842),
        MaterialColorPreset("Slate Grey", 0xFF6B7280),
        MaterialColorPreset("Sage Wood", 0xFF6B8E78),
        MaterialColorPreset("Navy Sheet", 0xFF284261)
    )

    val specialtyPresets = listOf(
        MaterialColorPreset("Clear Glass", 0xFF9ED8E8),
        MaterialColorPreset("Smoke Glass", 0xFF5D7A8A),
        MaterialColorPreset("Silver Mirror", 0xFFBFD7EA),
        MaterialColorPreset("Black Jali", 0xFF3A3A3A),
        MaterialColorPreset("Bronze Jali", 0xFF6E5742)
    )

    val trimAndGolaPresets = listOf(
        MaterialColorPreset("Silver Gola", 0xFFD2D8DE),
        MaterialColorPreset("PVC White", 0xFFE6ECF0),
        MaterialColorPreset("Champagne", 0xFFD4BE98),
        MaterialColorPreset("Matte Black", 0xFF2B2F36),
        MaterialColorPreset("Rose Bronze", 0xFF9E6B55),
        MaterialColorPreset("Walnut Trim", 0xFF7A4A25)
    )

    fun presetsForCategory(category: MaterialCategory): List<MaterialColorPreset> = when (category) {
        MaterialCategory.SOLID_WOOD -> solidWoodPresets + sheetAndPlywoodPresets.take(3)
        MaterialCategory.EDGE_BANDING -> trimAndGolaPresets
        MaterialCategory.GLASS, MaterialCategory.MIRROR, MaterialCategory.JALI -> specialtyPresets
        else -> sheetAndPlywoodPresets + solidWoodPresets.take(4)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MaterialColorSelectorBlock(
    category: MaterialCategory,
    currentColorHex: Long,
    defaultColorHex: Long,
    isUsingCustomPartOverride: Boolean = false,
    onSelectColorHex: (Long) -> Unit,
    onResetDefault: () -> Unit,
    showApplyToAllMaterialOption: Boolean = false,
    onApplyAsMaterialDefault: ((Long) -> Unit)? = null
) {
    var showCustomPicker by remember { mutableStateOf(false) }
    val presets = remember(category) { MaterialColorCatalog.presetsForCategory(category) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color(currentColorHex))
                        .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                )
                Text(
                    text = stringResource(R.string.material_color_title),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
            TextButton(
                onClick = onResetDefault,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 40.dp)
                    .testTag("reset_default_color_btn")
            ) {
                Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (isUsingCustomPartOverride) stringResource(R.string.use_material_default_color)
                    else stringResource(R.string.reset_default_color),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        // Preset color swatches
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Material Default swatch first
            val isDefaultSelected = currentColorHex == defaultColorHex && !isUsingCustomPartOverride
            ColorSwatchChip(
                color = Color(defaultColorHex),
                label = stringResource(R.string.default_color_badge),
                selected = isDefaultSelected,
                onClick = onResetDefault
            )

            presets.forEach { preset ->
                ColorSwatchChip(
                    color = Color(preset.colorHex),
                    label = preset.name,
                    selected = currentColorHex == preset.colorHex,
                    onClick = { onSelectColorHex(preset.colorHex) }
                )
            }

            // Custom Color Wheel button
            OutlinedButton(
                onClick = { showCustomPicker = true },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 40.dp)
                    .testTag("open_custom_color_picker_btn")
            ) {
                Icon(Icons.Default.ColorLens, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.custom_color_btn), maxLines = 1, softWrap = false)
            }
        }

        if (showApplyToAllMaterialOption && onApplyAsMaterialDefault != null) {
            TextButton(
                onClick = { onApplyAsMaterialDefault(currentColorHex) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = stringResource(R.string.apply_color_to_material_default),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }

    if (showCustomPicker) {
        CustomRgbColorPickerDialog(
            initialColorHex = currentColorHex,
            defaultColorHex = defaultColorHex,
            onDismiss = { showCustomPicker = false },
            onApply = { chosenHex ->
                onSelectColorHex(chosenHex)
                showCustomPicker = false
            }
        )
    }
}

@Composable
private fun ColorSwatchChip(
    color: Color,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        ),
        modifier = Modifier.defaultMinSize(minHeight = 40.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    val lum = color.red * 0.299f + color.green * 0.587f + color.blue * 0.114f
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        tint = if (lum > 0.6f) Color.Black else Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun CustomRgbColorPickerDialog(
    initialColorHex: Long,
    defaultColorHex: Long,
    onDismiss: () -> Unit,
    onApply: (Long) -> Unit
) {
    val initColor = Color(initialColorHex)
    var red by remember(initialColorHex) { mutableFloatStateOf((initColor.red * 255f).roundToInt().toFloat()) }
    var green by remember(initialColorHex) { mutableFloatStateOf((initColor.green * 255f).roundToInt().toFloat()) }
    var blue by remember(initialColorHex) { mutableFloatStateOf((initColor.blue * 255f).roundToInt().toFloat()) }

    val previewColor = Color(
        red = (red.roundToInt().coerceIn(0, 255)) / 255f,
        green = (green.roundToInt().coerceIn(0, 255)) / 255f,
        blue = (blue.roundToInt().coerceIn(0, 255)) / 255f,
        alpha = 1f
    )
    val previewHexLong = (0xFF000000L or (previewColor.toArgb().toLong() and 0x00FFFFFFL))
    val hexString = String.format("#%06X", (previewHexLong and 0xFFFFFFL))

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            com.bilal.woodworks.ui.theme.RegisterDialogBackdropBlur()
            Text(stringResource(R.string.custom_color_dialog_title))
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(previewColor)
                            .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(hexString, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "RGB(${red.roundToInt()}, ${green.roundToInt()}, ${blue.roundToInt()})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = {
                        val dc = Color(defaultColorHex)
                        red = (dc.red * 255f).roundToInt().toFloat()
                        green = (dc.green * 255f).roundToInt().toFloat()
                        blue = (dc.blue * 255f).roundToInt().toFloat()
                    }) {
                        Text(stringResource(R.string.default_color_badge))
                    }
                }

                // Quick Hue strip for rapid color picking
                val quickRainbow = listOf(
                    0xFF7B4828, 0xFFC59B6D, 0xFFD9B88C, 0xFFB8895A, 0xFFE6ECF0,
                    0xFF2E3440, 0xFFB91C1C, 0xFFEA580C, 0xFFCA8A04, 0xFF15803D,
                    0xFF0284C7, 0xFF4338CA, 0xFF7E22CE
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickRainbow.take(7).forEach { hex ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(28.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(hex))
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                .clickable {
                                    val c = Color(hex)
                                    red = (c.red * 255f).roundToInt().toFloat()
                                    green = (c.green * 255f).roundToInt().toFloat()
                                    blue = (c.blue * 255f).roundToInt().toFloat()
                                }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickRainbow.drop(7).forEach { hex ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(28.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(hex))
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                .clickable {
                                    val c = Color(hex)
                                    red = (c.red * 255f).roundToInt().toFloat()
                                    green = (c.green * 255f).roundToInt().toFloat()
                                    blue = (c.blue * 255f).roundToInt().toFloat()
                                }
                        )
                    }
                }

                // RGB Sliders
                Column {
                    Text("Red: ${red.roundToInt()}", style = MaterialTheme.typography.labelMedium, color = Color(0xFFB91C1C))
                    Slider(
                        value = red,
                        onValueChange = { red = it },
                        valueRange = 0f..255f,
                        colors = SliderDefaults.colors(thumbColor = Color(0xFFEF4444), activeTrackColor = Color(0xFFEF4444))
                    )
                    Text("Green: ${green.roundToInt()}", style = MaterialTheme.typography.labelMedium, color = Color(0xFF15803D))
                    Slider(
                        value = green,
                        onValueChange = { green = it },
                        valueRange = 0f..255f,
                        colors = SliderDefaults.colors(thumbColor = Color(0xFF16A34A), activeTrackColor = Color(0xFF16A34A))
                    )
                    Text("Blue: ${blue.roundToInt()}", style = MaterialTheme.typography.labelMedium, color = Color(0xFF1D4ED8))
                    Slider(
                        value = blue,
                        onValueChange = { blue = it },
                        valueRange = 0f..255f,
                        colors = SliderDefaults.colors(thumbColor = Color(0xFF2563EB), activeTrackColor = Color(0xFF2563EB))
                    )
                }

                // Natural gradient tone preview bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF3E2723), previewColor, Color(0xFFF5EFE6))
                            )
                        )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply(previewHexLong) },
                modifier = Modifier.testTag("apply_custom_color_btn")
            ) {
                Text(stringResource(R.string.action_apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
