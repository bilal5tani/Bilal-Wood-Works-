package com.bilal.woodworks.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.ai.FirebaseAiRoomRenderService
import com.bilal.woodworks.ai.RoomRenderPreset
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.units.UnitSystem
import com.bilal.woodworks.ui.theme.LocalGlassStyle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class RenderStudioTab {
    OFFLINE_STUDIO,
    AI_ROOM
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ClientRenderStudioDialog(
    rawBitmap: Bitmap,
    design: DesignModel,
    activeUnit: UnitSystem,
    shopName: String,
    shopPhone: String,
    currencySymbol: String,
    estimatedTotal: Double?,
    onSave: (Bitmap) -> Unit,
    onShowMessage: (String) -> Unit,
    onRetake: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val glass = LocalGlassStyle.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val chooserTitle = stringResource(R.string.snapshot_share_chooser)
    val shareFailedMsg = stringResource(R.string.snapshot_share_failed)
    val aiRenderService = remember { FirebaseAiRoomRenderService() }

    var activeTab by remember { mutableStateOf(RenderStudioTab.AI_ROOM) }

    // Offline studio options
    var backdropPreset by remember { mutableStateOf(StudioBackdropPreset.WARM_GALLERY) }
    var enhanceLighting by remember { mutableStateOf(true) }
    var sharpenClarity by remember { mutableStateOf(true) }
    var studioBitmap by remember(rawBitmap) { mutableStateOf(rawBitmap) }
    var isProcessingStudio by remember { mutableStateOf(false) }

    // AI realistic room render options & state
    var roomPreset by remember { mutableStateOf(RoomRenderPreset.MODERN_BEDROOM) }
    var customStyleNote by remember { mutableStateOf("") }
    var aiBitmap by remember(rawBitmap) { mutableStateOf<Bitmap?>(null) }
    var isGeneratingAi by remember { mutableStateOf(false) }
    var aiElapsedSeconds by remember { mutableStateOf(0) }
    var aiErrorMessage by remember { mutableStateOf<String?>(null) }
    var showOriginalCompare by remember { mutableStateOf(false) }

    // Client presentation card frame options (off by default so pure realistic render fills frame)
    var includeCardFrame by remember { mutableStateOf(false) }
    var includeDims by remember { mutableStateOf(true) }
    var includeBranding by remember { mutableStateOf(shopName.isNotBlank()) }
    var includePrice by remember { mutableStateOf(false) }

    LaunchedEffect(rawBitmap, backdropPreset, enhanceLighting, sharpenClarity) {
        isProcessingStudio = true
        studioBitmap = withContext(Dispatchers.Default) {
            runCatching {
                OfflineStudioPostProcessor.render(
                    source = rawBitmap,
                    preset = backdropPreset,
                    enhanceLighting = enhanceLighting,
                    sharpenClarity = sharpenClarity
                )
            }.getOrDefault(rawBitmap)
        }
        isProcessingStudio = false
    }

    LaunchedEffect(isGeneratingAi) {
        if (isGeneratingAi) {
            aiElapsedSeconds = 0
            while (true) {
                delay(1_000L)
                aiElapsedSeconds++
            }
        }
    }

    val activeBaseBitmap: Bitmap = when {
        activeTab == RenderStudioTab.AI_ROOM && aiBitmap != null && !showOriginalCompare -> aiBitmap!!
        else -> studioBitmap
    }

    val finalExportBitmap: Bitmap = remember(
        activeBaseBitmap,
        design,
        activeUnit,
        shopName,
        shopPhone,
        currencySymbol,
        estimatedTotal,
        includeCardFrame,
        includeDims,
        includeBranding,
        includePrice
    ) {
        if (!includeCardFrame) {
            activeBaseBitmap
        } else {
            SnapshotComposer.composePresentationBitmap(
                rawRender = activeBaseBitmap,
                design = design,
                activeUnit = activeUnit,
                shopName = shopName,
                shopPhone = shopPhone,
                currencySymbol = currencySymbol,
                estimatedTotal = estimatedTotal,
                options = SnapshotOverlayOptions(
                    includeDimensions = includeDims,
                    includeShopBranding = includeBranding,
                    includePrice = includePrice
                )
            )
        }
    }

    fun triggerAiRender() {
        if (isGeneratingAi) return
        scope.launch {
            isGeneratingAi = true
            aiErrorMessage = null
            showOriginalCompare = false
            try {
                val rendered = aiRenderService.renderRealisticScene(
                    cleanViewportBitmap = rawBitmap,
                    design = design,
                    activeUnit = activeUnit,
                    preset = roomPreset,
                    customStyleNote = customStyleNote
                )
                aiBitmap = rendered
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                aiErrorMessage = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: context.getString(R.string.render_ai_failed_generic)
            } finally {
                isGeneratingAi = false
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = glass.sheetColor,
        scrimColor = glass.scrimColor,
        modifier = Modifier.testTag("snapshot_share_dialog")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.render_studio_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.render_studio_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (onRetake != null) {
                    TextButton(
                        onClick = onRetake,
                        enabled = !isGeneratingAi,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("render_studio_reframe_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoCamera,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.snapshot_setup_reframe_btn),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("render_studio_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.action_close)
                    )
                }
            }

            // Mode Switcher: Offline Studio vs AI Realistic Room
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    RenderModeTabButton(
                        label = stringResource(R.string.render_tab_ai_room),
                        icon = Icons.Default.AutoAwesome,
                        selected = activeTab == RenderStudioTab.AI_ROOM,
                        onClick = { activeTab = RenderStudioTab.AI_ROOM },
                        testTag = "render_tab_ai_btn",
                        modifier = Modifier.weight(1f)
                    )
                    RenderModeTabButton(
                        label = stringResource(R.string.render_tab_studio),
                        icon = Icons.Default.PhotoCamera,
                        selected = activeTab == RenderStudioTab.OFFLINE_STUDIO,
                        onClick = { activeTab = RenderStudioTab.OFFLINE_STUDIO },
                        testTag = "render_tab_studio_btn",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Preview Card (adapts cleanly to captured snapshot aspect ratio)
            val previewRatio = remember(finalExportBitmap) {
                if (finalExportBitmap.height > 0) {
                    (finalExportBitmap.width.toFloat() / finalExportBitmap.height.toFloat()).coerceIn(0.60f, 1.85f)
                } else {
                    4f / 3f
                }
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 340.dp)
                    .aspectRatio(previewRatio)
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    AnimatedContent(
                        targetState = finalExportBitmap,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "render_preview_fade"
                    ) { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = design.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Status badge (top-start)
                    val badgeText = when {
                        activeTab == RenderStudioTab.AI_ROOM && aiBitmap != null && !showOriginalCompare ->
                            stringResource(R.string.render_badge_ai)
                        activeTab == RenderStudioTab.AI_ROOM ->
                            stringResource(R.string.render_badge_reference)
                        else ->
                            stringResource(R.string.render_badge_studio_offline)
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.68f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    // Before/After compare chip (only when AI render exists)
                    if (activeTab == RenderStudioTab.AI_ROOM && aiBitmap != null && !isGeneratingAi) {
                        Surface(
                            onClick = { showOriginalCompare = !showOriginalCompare },
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("render_compare_toggle_btn")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Compare,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = stringResource(
                                        if (showOriginalCompare) R.string.render_view_ai else R.string.render_view_original
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // Subtle studio processing indicator
                    if (isProcessingStudio && activeTab == RenderStudioTab.OFFLINE_STUDIO) {
                        CircularProgressIndicator(
                            strokeWidth = 2.5.dp,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp)
                                .size(20.dp)
                        )
                    }

                    // AI generation loading overlay
                    if (isGeneratingAi) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.62f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp)
                                ) {
                                    CircularProgressIndicator(
                                        strokeWidth = 3.dp,
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.render_ai_generating, aiElapsedSeconds),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(R.string.render_ai_eta_hint),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Tab-specific controls
            if (activeTab == RenderStudioTab.OFFLINE_STUDIO) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.render_backdrop_section),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudioBackdropPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = backdropPreset == preset,
                                onClick = { backdropPreset = preset },
                                label = {
                                    Text(
                                        text = stringResource(preset.labelRes),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                leadingIcon = if (backdropPreset == preset) {
                                    {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("render_backdrop_${preset.name.lowercase()}")
                            )
                        }
                        FilterChip(
                            selected = enhanceLighting,
                            onClick = { enhanceLighting = !enhanceLighting },
                            label = {
                                Text(
                                    text = stringResource(R.string.render_enhance_lighting),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.LightMode,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("render_enhance_lighting_chip")
                        )
                        FilterChip(
                            selected = sharpenClarity,
                            onClick = { sharpenClarity = !sharpenClarity },
                            label = {
                                Text(
                                    text = stringResource(R.string.render_sharpen_clarity),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            leadingIcon = if (sharpenClarity) {
                                {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("render_sharpen_clarity_chip")
                        )
                    }
                    Text(
                        text = stringResource(R.string.render_offline_gpu_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.render_room_section),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RoomRenderPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = roomPreset == preset,
                                onClick = { roomPreset = preset },
                                label = {
                                    Text(
                                        text = stringResource(preset.labelRes),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                leadingIcon = if (roomPreset == preset) {
                                    {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("render_room_${preset.name.lowercase()}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = customStyleNote,
                        onValueChange = { customStyleNote = it },
                        label = { Text(stringResource(R.string.render_custom_note_label)) },
                        placeholder = { Text(stringResource(R.string.render_custom_note_hint)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("render_custom_note_input")
                    )

                    aiErrorMessage?.let { err ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { triggerAiRender() }) {
                                    Text(stringResource(R.string.action_retry))
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { triggerAiRender() },
                        enabled = !isGeneratingAi,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("render_generate_ai_btn")
                    ) {
                        Icon(
                            imageVector = if (aiBitmap == null) Icons.Default.AutoAwesome else Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(
                                if (aiBitmap == null) R.string.render_generate_ai else R.string.render_regenerate_ai
                            ),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Client Presentation Card Overlays
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.render_card_options_section),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = includeCardFrame,
                        onClick = { includeCardFrame = !includeCardFrame },
                        label = {
                            Text(
                                text = stringResource(R.string.render_card_frame_toggle),
                                maxLines = 1,
                                softWrap = false
                            )
                        },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("render_toggle_card_frame")
                    )
                    if (includeCardFrame) {
                        FilterChip(
                            selected = includeDims,
                            onClick = { includeDims = !includeDims },
                            label = {
                                Text(
                                    text = stringResource(R.string.snapshot_include_dims),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("snapshot_toggle_dims")
                        )
                        if (shopName.isNotBlank()) {
                            FilterChip(
                                selected = includeBranding,
                                onClick = { includeBranding = !includeBranding },
                                label = {
                                    Text(
                                        text = stringResource(R.string.snapshot_include_branding),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("snapshot_toggle_branding")
                            )
                        }
                        if (estimatedTotal != null && estimatedTotal > 0.0) {
                            FilterChip(
                                selected = includePrice,
                                onClick = { includePrice = !includePrice },
                                label = {
                                    Text(
                                        text = stringResource(R.string.snapshot_include_price),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("snapshot_toggle_price")
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(2.dp))

            // Footer Actions: Save + Share with Client
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onSave(finalExportBitmap)
                        onDismiss()
                    },
                    enabled = !isGeneratingAi,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("snapshot_save_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.render_action_save), maxLines = 1)
                }

                Button(
                    onClick = {
                        scope.launch {
                            val uriResult = withContext(Dispatchers.IO) {
                                runCatching {
                                    SnapshotComposer.writeShareFile(
                                        context,
                                        finalExportBitmap,
                                        design.title
                                    )
                                }
                            }
                            uriResult.fold(
                                onSuccess = { uri ->
                                    SnapshotComposer.launchShareIntent(
                                        context = context,
                                        uri = uri,
                                        title = design.title.ifBlank { "WoodCraft 3D Design" },
                                        chooserTitle = chooserTitle
                                    )
                                },
                                onFailure = {
                                    onShowMessage(shareFailedMsg)
                                }
                            )
                        }
                    },
                    enabled = !isGeneratingAi,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.35f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("snapshot_share_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.render_action_share_client),
                        maxLines = 1,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun RenderModeTabButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        tonalElevation = if (selected) 1.dp else 0.dp,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
