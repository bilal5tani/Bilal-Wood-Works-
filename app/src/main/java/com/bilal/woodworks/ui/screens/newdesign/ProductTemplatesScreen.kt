package com.bilal.woodworks.ui.screens.newdesign

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DesignServices
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.data.local.db.DesignEntity
import com.bilal.woodworks.domain.ar.ArUnits
import com.bilal.woodworks.domain.model.CustomStarterMode
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.ProductType
import com.bilal.woodworks.domain.units.UnitSystem
import com.bilal.woodworks.ui.components.UnitDimensionInput
import com.bilal.woodworks.ui.components.UnitSelectorRow
import com.bilal.woodworks.ui.theme.LightAccent
import com.bilal.woodworks.ui.theme.LightPrimary
import com.bilal.woodworks.ui.theme.LocalGlassStyle
import com.bilal.woodworks.ui.theme.glassAmbientBackground
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Product Template Gallery opened after tapping any product category in "Start New Design".
 * Displays all reusable custom designs saved from Scratch Studio for that product type,
 * plus the standard built-in preset, letting the carpenter open either directly inside
 * **Simple Client Studio** (or Full 3D Editor).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductTemplatesScreen(
    productType: ProductType,
    defaultUnit: UnitSystem,
    savedTemplates: List<Pair<DesignEntity, DesignModel>>,
    onBack: () -> Unit,
    onSelectCustomTemplate: (DesignEntity) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onCreateStandardInSimpleStudio: (
        title: String,
        widthMm: Double,
        heightMm: Double,
        depthMm: Double,
        thicknessMm: Double,
        starterMode: CustomStarterMode
    ) -> Unit,
    onCreateStandardInFullEditor: (
        title: String,
        widthMm: Double,
        heightMm: Double,
        depthMm: Double,
        thicknessMm: Double,
        starterMode: CustomStarterMode
    ) -> Unit,
    onOpenNewScratchStudio: () -> Unit
) {
    val glass = LocalGlassStyle.current
    val defaults = remember(productType) { defaultDimensionsFor(productType) }
    var unitSystem by remember(defaultUnit) { mutableStateOf(defaultUnit) }
    var widthMm by remember(productType) { mutableDoubleStateOf(defaults.widthMm) }
    var heightMm by remember(productType) { mutableDoubleStateOf(defaults.heightMm) }
    var depthMm by remember(productType) { mutableDoubleStateOf(defaults.depthMm) }
    var thicknessMm by remember(productType) { mutableDoubleStateOf(defaults.thicknessMm) }
    var showStandardInputs by remember { mutableStateOf(false) }
    var templateToDelete by remember { mutableStateOf<DesignEntity?>(null) }

    val productLabel = productTypeDisplayName(productType)

    Scaffold(
        modifier = Modifier
            .glassAmbientBackground()
            .testTag("product_templates_screen"),
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = glass.barColor,
                    scrolledContainerColor = glass.barColor
                ),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("templates_back_btn")) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = productLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.templates_subtitle_count, savedTemplates.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Warm-wood hero CTA to create a reusable template in Scratch Studio
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Transparent,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(LightPrimary, Color(0xFF5A3317))
                                )
                            )
                            .clickable(onClick = onOpenNewScratchStudio)
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(LightAccent.copy(alpha = 0.25f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.DesignServices,
                                contentDescription = null,
                                tint = LightAccent,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.templates_create_scratch_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = stringResource(R.string.templates_create_scratch_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.templates_create_scratch_title),
                            tint = LightAccent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            // Saved Custom Designs Section (from Scratch Studio)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Bookmark,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.templates_custom_section_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (savedTemplates.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = glass.cardColor),
                        border = glass.borderStroke(1.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = stringResource(R.string.templates_empty_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.templates_empty_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(savedTemplates, key = { it.first.id }) { (entity, model) ->
                    SavedTemplateCard(
                        entity = entity,
                        model = model,
                        onOpenSimpleStudio = { onSelectCustomTemplate(entity) },
                        onDelete = { templateToDelete = entity }
                    )
                }
            }

            // Built-in Standard Preset Section
            item {
                Spacer(Modifier.height(4.dp))
                HorizontalDivider()
                Spacer(Modifier.height(8.dp))
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = glass.cardColor),
                    border = glass.borderStroke(1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.templates_standard_title, productLabel),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${ArUnits.formatMm(widthMm)} × ${ArUnits.formatMm(heightMm)} × ${ArUnits.formatMm(depthMm)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            OutlinedButton(
                                onClick = { showStandardInputs = !showStandardInputs },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.templates_size_btn))
                            }
                        }

                        if (showStandardInputs) {
                            UnitSelectorRow(
                                selectedUnit = unitSystem,
                                onSelectUnit = { unitSystem = it },
                                compactPills = true
                            )
                            UnitDimensionInput(
                                label = stringResource(R.string.dim_width),
                                valueMm = widthMm,
                                unitSystem = unitSystem,
                                onValueMmChange = { widthMm = it },
                                testTagPrefix = "tpl_width"
                            )
                            UnitDimensionInput(
                                label = stringResource(R.string.dim_height),
                                valueMm = heightMm,
                                unitSystem = unitSystem,
                                onValueMmChange = { heightMm = it },
                                testTagPrefix = "tpl_height"
                            )
                            UnitDimensionInput(
                                label = stringResource(R.string.dim_depth),
                                valueMm = depthMm,
                                unitSystem = unitSystem,
                                onValueMmChange = { depthMm = it },
                                testTagPrefix = "tpl_depth"
                            )
                            UnitDimensionInput(
                                label = stringResource(R.string.dim_thickness),
                                valueMm = thicknessMm,
                                unitSystem = unitSystem,
                                onValueMmChange = { thicknessMm = it },
                                testTagPrefix = "tpl_thickness"
                            )
                        }

                        Button(
                            onClick = {
                                onCreateStandardInSimpleStudio(
                                    defaults.defaultTitle,
                                    widthMm,
                                    heightMm,
                                    depthMm,
                                    thicknessMm,
                                    CustomStarterMode.BOX_FRAME
                                )
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("templates_open_simple_btn")
                        ) {
                            Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.templates_open_simple_studio),
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                onCreateStandardInFullEditor(
                                    defaults.defaultTitle,
                                    widthMm,
                                    heightMm,
                                    depthMm,
                                    thicknessMm,
                                    CustomStarterMode.BOX_FRAME
                                )
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("templates_open_full_3d_btn")
                        ) {
                            Icon(Icons.Default.ViewInAr, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.templates_open_full_editor))
                        }
                    }
                }
            }
        }
    }

    templateToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { templateToDelete = null },
            title = {
                com.bilal.woodworks.ui.theme.RegisterDialogBackdropBlur()
                Text(stringResource(R.string.templates_delete_title))
            },
            text = { Text(stringResource(R.string.templates_delete_body, target.name)) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTemplate(target.id)
                        templateToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { templateToDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun SavedTemplateCard(
    entity: DesignEntity,
    model: DesignModel,
    onOpenSimpleStudio: () -> Unit,
    onDelete: () -> Unit
) {
    val glass = LocalGlassStyle.current
    val thumb by produceState<ImageBitmap?>(initialValue = null, entity.previewImagePath) {
        value = entity.previewImagePath?.let { path ->
            withContext(Dispatchers.IO) {
                runCatching {
                    val f = File(path)
                    if (f.exists()) BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() else null
                }.getOrNull()
            }
        }
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = glass.cardColor),
        border = glass.accentBorderStroke(LightAccent, 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenSimpleStudio)
            .testTag("saved_template_card_${entity.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f))
            ) {
                val bmp = thumb
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = entity.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.DesignServices,
                        contentDescription = entity.name,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = LightAccent.copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = stringResource(R.string.templates_custom_badge),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = LightPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = entity.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${ArUnits.formatFeetInches(model.spec.overallWidthMm)} × ${ArUnits.formatFeetInches(model.spec.overallHeightMm)} × ${ArUnits.formatFeetInches(model.spec.overallDepthMm)} · ${model.parts.size} parts",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_template_${entity.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(R.string.action_delete),
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
                )
            }
        }
    }
}

private data class DefaultDims(
    val defaultTitle: String,
    val widthMm: Double,
    val heightMm: Double,
    val depthMm: Double,
    val thicknessMm: Double
)

private fun defaultDimensionsFor(type: ProductType): DefaultDims = when (type) {
    ProductType.ALMARI -> DefaultDims("3-Door Almari", 1828.8, 2133.6, 609.6, 19.0)
    ProductType.TABLE -> DefaultDims("Custom Wood Table", 1524.0, 762.0, 914.4, 25.4)
    ProductType.DOOR_CHOWKHAT -> DefaultDims("Door with Chowkhat", 1066.8, 2133.6, 127.0, 38.1)
    ProductType.CHAIR -> DefaultDims("Dining / Study Chair", 457.2, 914.4, 457.2, 25.4)
    ProductType.STOOL -> DefaultDims("Workshop / Bar Stool", 381.0, 609.6, 381.0, 25.4)
    ProductType.BED -> DefaultDims("King Size Bed", 1828.8, 1066.8, 2032.0, 25.4)
    ProductType.WINDOW_FRAME -> DefaultDims("Window with Chowkhat", 1524.0, 1219.2, 101.6, 31.75)
    ProductType.KITCHEN_CABINET -> DefaultDims("Base Kitchen Cabinet", 2438.4, 863.6, 609.6, 19.0)
    ProductType.SHELF_RACK -> DefaultDims("Multi-Tier Shelf Rack", 1219.2, 1828.8, 355.6, 19.0)
    ProductType.CUSTOM -> DefaultDims("Custom Woodwork", 1219.2, 1828.8, 457.2, 19.0)
}

@Composable
internal fun productTypeDisplayName(type: ProductType): String = when (type) {
    ProductType.ALMARI -> stringResource(R.string.product_almari)
    ProductType.TABLE -> stringResource(R.string.product_table)
    ProductType.DOOR_CHOWKHAT -> stringResource(R.string.product_door)
    ProductType.CHAIR -> stringResource(R.string.product_chair)
    ProductType.STOOL -> stringResource(R.string.product_stool)
    ProductType.BED -> stringResource(R.string.product_bed)
    ProductType.WINDOW_FRAME -> stringResource(R.string.product_window)
    ProductType.KITCHEN_CABINET -> stringResource(R.string.product_kitchen)
    ProductType.SHELF_RACK -> stringResource(R.string.product_rack)
    ProductType.CUSTOM -> stringResource(R.string.product_free_design)
}
