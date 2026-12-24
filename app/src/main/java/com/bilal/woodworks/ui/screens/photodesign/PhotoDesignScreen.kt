package com.bilal.woodworks.ui.screens.photodesign

import com.bilal.woodworks.ui.components.ExpressiveWavyLinearProgress

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bilal.woodworks.R
import com.bilal.woodworks.data.local.db.ClientEntity
import com.bilal.woodworks.data.local.db.OrderEntity
import com.bilal.woodworks.domain.model.ProductType
import com.bilal.woodworks.domain.units.UnitConverter
import com.bilal.woodworks.ui.components.UnitDimensionInput
import com.bilal.woodworks.ui.components.UnitSelectorRow
import com.bilal.woodworks.ui.theme.LocalGlassStyle
import com.bilal.woodworks.ui.theme.glassAmbientBackground
import com.bilal.woodworks.ui.viewmodel.PhotoAnalysisUiState
import com.bilal.woodworks.ui.viewmodel.PhotoDesignViewModel
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoDesignScreen(
    viewModel: PhotoDesignViewModel,
    isUrdu: Boolean,
    clients: List<ClientEntity>,
    orders: List<OrderEntity>,
    onBack: () -> Unit,
    onDesignReady: (String) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var orderMenuExpanded by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { viewModel.onPhotoSelected(context, it) }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val capturedUri = pendingCameraUri
        if (success && capturedUri != null) {
            viewModel.onPhotoSelected(context, capturedUri)
        }
    }

    val glass = LocalGlassStyle.current

    Scaffold(
        modifier = Modifier.glassAmbientBackground(),
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = glass.barColor,
                    scrolledContainerColor = glass.barColor
                ),
                title = { Text(stringResource(R.string.photo_design_screen_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("ai_back_button")) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Bold Disclaimer Strip (matches Board 01)
            Surface(
                color = if (glass.enabled) glass.accentTintColor else MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(20.dp),
                border = glass.accentBorderStroke(MaterialTheme.colorScheme.primary, 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.ai_estimate_banner_notice),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            // Standalone Clickable Dashed Dropzone (matches Board 01)
            val bmp = state.selectedBitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = stringResource(R.string.ai_photo_preview_desc),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                )
            } else {
                val dashColor = MaterialTheme.colorScheme.outline
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(196.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(glass.cardColor)
                        .drawBehind {
                            drawRoundRect(
                                color = dashColor,
                                cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                                style = Stroke(
                                    width = 1.5.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                                )
                            )
                        }
                        .clickable {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(56.dp)
                                .background(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                    RoundedCornerShape(16.dp)
                                )
                        ) {
                            Icon(
                                Icons.Default.AddAPhoto,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.ai_pick_photo_prompt),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Side-by-side Gallery & Camera Pill Buttons (matches Board 01)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("ai_choose_gallery_btn")
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(R.string.ai_choose_gallery),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = {
                        val uri = createTempPhotoUri(context)
                        pendingCameraUri = uri
                        takePictureLauncher.launch(uri)
                    },
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("ai_take_photo_btn")
                ) {
                    Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(R.string.ai_take_photo),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Carpenter Notes / Known Measurements Input
            OutlinedTextField(
                value = state.carpenterHint,
                onValueChange = viewModel::setHint,
                label = { Text(stringResource(R.string.ai_hint_label)) },
                placeholder = { Text(stringResource(R.string.ai_hint_placeholder)) },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = glass.cardColor,
                    unfocusedContainerColor = glass.subtleColor
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_hint_input")
            )

            // Optional Client / Order Selector
            if (orders.isNotEmpty()) {
                Box {
                    val linkedOrder = orders.firstOrNull { it.id == state.selectedOrderId }
                    val linkedClient = clients.firstOrNull { it.id == linkedOrder?.clientId }
                    OutlinedButton(
                        onClick = { orderMenuExpanded = true },
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            linkedOrder?.let { "${linkedClient?.name ?: ""} — ${it.title}" }
                                ?: stringResource(R.string.select_client_label)
                        )
                    }
                    DropdownMenu(
                        expanded = orderMenuExpanded,
                        onDismissRequest = { orderMenuExpanded = false },
                        containerColor = glass.dropdownColor
                    ) {
                        DropdownMenuItem(
                            text = { Text("None") },
                            onClick = {
                                viewModel.setOrderId(null)
                                orderMenuExpanded = false
                            }
                        )
                        orders.forEach { order ->
                            val cName = clients.firstOrNull { it.id == order.clientId }?.name ?: ""
                            DropdownMenuItem(
                                text = { Text("$cName — ${order.title}") },
                                onClick = {
                                    viewModel.setOrderId(order.id)
                                    orderMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            val isLoading = state.analysisState is PhotoAnalysisUiState.Loading
            Button(
                onClick = { viewModel.analyzeSelectedPhoto(isUrdu = isUrdu) },
                enabled = state.selectedBitmap != null && !isLoading,
                shape = RoundedCornerShape(26.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .testTag("ai_analyze_button")
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    if (isLoading) stringResource(R.string.ai_analyzing_progress)
                    else stringResource(R.string.ai_analyze_btn),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // State-specific UI (Loading, Error, Success)
            when (val ui = state.analysisState) {
                is PhotoAnalysisUiState.Idle -> Unit

                is PhotoAnalysisUiState.Loading -> {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = glass.cardColor),
                        border = glass.borderStroke(1.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ExpressiveWavyLinearProgress(
                                progress = null,
                                modifier = Modifier.fillMaxWidth()
                            )
                            val progressMsg = if (ui.streamedChars > 0) {
                                stringResource(R.string.ai_streaming_chars, ui.streamedChars)
                            } else {
                                stringResource(R.string.ai_analyzing_detail)
                            }
                            Text(
                                text = progressMsg,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                is PhotoAnalysisUiState.Error -> {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    text = stringResource(R.string.ai_error_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                            Text(
                                text = ui.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            OutlinedButton(
                                onClick = { viewModel.analyzeSelectedPhoto(isUrdu = isUrdu) },
                                enabled = state.selectedBitmap != null,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("ai_retry_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.ai_retry_btn))
                            }
                        }
                    }
                }

                is PhotoAnalysisUiState.Success -> {
                    val est = ui.estimate
                    val preview = ui.previewDesign
                    val productLabel = productTypeLabel(est.productType)

                    Card(
                        colors = CardDefaults.cardColors(containerColor = glass.cardColor),
                        border = glass.accentBorderStroke(MaterialTheme.colorScheme.primary, 1.5.dp),
                        shape = RoundedCornerShape(26.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.ai_result_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = "$productLabel • ${est.confidence}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            if (est.assumptionsSummary.isNotBlank()) {
                                Text(
                                    text = est.assumptionsSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Text(
                                text = stringResource(
                                    R.string.ai_parts_hardware_summary,
                                    preview.parts.size,
                                    preview.hardwareItems.size
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )

                            HorizontalDivider()

                            OutlinedTextField(
                                value = state.editableTitle,
                                onValueChange = viewModel::updateEditableTitle,
                                label = { Text(stringResource(R.string.design_name_label)) },
                                singleLine = true,
                                shape = RoundedCornerShape(20.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = glass.cardColor,
                                    unfocusedContainerColor = glass.subtleColor
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text(
                                text = stringResource(R.string.ai_verify_dimensions_label),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )

                            UnitSelectorRow(
                                selectedUnit = state.activeUnit,
                                onSelectUnit = viewModel::setUnit
                            )

                            UnitDimensionInput(
                                label = stringResource(R.string.dim_width),
                                valueMm = state.editableWidthMm,
                                unitSystem = state.activeUnit,
                                onValueMmChange = { viewModel.updateEditableDimensions(widthMm = it) },
                                testTagPrefix = "ai_edit_width"
                            )
                            UnitDimensionInput(
                                label = stringResource(R.string.dim_height),
                                valueMm = state.editableHeightMm,
                                unitSystem = state.activeUnit,
                                onValueMmChange = { viewModel.updateEditableDimensions(heightMm = it) },
                                testTagPrefix = "ai_edit_height"
                            )
                            UnitDimensionInput(
                                label = stringResource(R.string.dim_depth),
                                valueMm = state.editableDepthMm,
                                unitSystem = state.activeUnit,
                                onValueMmChange = { viewModel.updateEditableDimensions(depthMm = it) },
                                testTagPrefix = "ai_edit_depth"
                            )
                            UnitDimensionInput(
                                label = stringResource(R.string.dim_thickness),
                                valueMm = state.editableThicknessMm,
                                unitSystem = state.activeUnit,
                                onValueMmChange = { viewModel.updateEditableDimensions(thicknessMm = it) },
                                testTagPrefix = "ai_edit_thickness"
                            )

                            Text(
                                text = "${UnitConverter.format(state.editableWidthMm, state.activeUnit)} × ${UnitConverter.format(state.editableHeightMm, state.activeUnit)} × ${UnitConverter.format(state.editableDepthMm, state.activeUnit)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Button(
                                onClick = {
                                    scope.launch {
                                        val savedId = viewModel.saveEditedAiDesign()
                                        if (savedId != null) {
                                            onDesignReady(savedId)
                                        }
                                    }
                                },
                                enabled = !state.isSavingDesign,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 52.dp)
                                    .testTag("ai_open_3d_button")
                            ) {
                                Icon(Icons.Default.ViewInAr, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.ai_open_in_3d_btn))
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun createTempPhotoUri(context: Context): Uri {
    val dir = File(context.cacheDir, "ai_photos").apply { mkdirs() }
    val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

@Composable
private fun productTypeLabel(type: ProductType): String = when (type) {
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
