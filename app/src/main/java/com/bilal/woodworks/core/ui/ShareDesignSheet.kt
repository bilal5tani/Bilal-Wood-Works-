package com.bilal.woodworks.core.ui

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.data.local.db.ClientEntity
import com.bilal.woodworks.ui.theme.LocalGlassStyle
import java.io.File

/**
 * Single unified share/export bottom sheet replacing both `SnapshotShareDialog` and
 * `ArCaptureShareSheet`:
 * - Image or recorded video preview
 * - Optional watermark / dimensions / branding / price toggles
 * - Optional client picker + attach quotation PDF + save to client orders toggles
 * - Save to Gallery + Android Share Sheet + optional 15s video & retake controls
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ShareDesignSheet(
    title: String,
    designTitle: String,
    previewBitmap: Bitmap?,
    recordedVideoFile: File? = null,
    recordedSeconds: Int = 0,
    showDimensionsWatermark: Boolean = true,
    onToggleShowDimensions: ((Boolean) -> Unit)? = null,
    showBrandingToggle: Boolean = false,
    includeBranding: Boolean = false,
    onToggleBranding: ((Boolean) -> Unit)? = null,
    showPriceToggle: Boolean = false,
    includePrice: Boolean = false,
    onTogglePrice: ((Boolean) -> Unit)? = null,
    clients: List<ClientEntity> = emptyList(),
    showAttachPdfOption: Boolean = false,
    defaultAttachPdf: Boolean = true,
    isProcessing: Boolean = false,
    onStartVideoRecord: (() -> Unit)? = null,
    onSaveToGallery: () -> Unit,
    onShare: (selectedClient: ClientEntity?, attachPdf: Boolean, saveOrder: Boolean) -> Unit,
    onRetake: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    sheetTestTag: String = "share_design_sheet",
    saveButtonTestTag: String = "share_design_save_btn",
    shareButtonTestTag: String = "share_design_share_btn",
    dimsToggleTestTag: String = "share_design_dims_toggle"
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val glass = LocalGlassStyle.current

    var selectedClient by remember(clients) { mutableStateOf(clients.firstOrNull()) }
    var attachQuotationPdf by remember(defaultAttachPdf) { mutableStateOf(defaultAttachPdf) }
    var saveToClientOrders by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = glass.sheetColor,
        scrimColor = glass.scrimColor,
        modifier = Modifier.testTag(sheetTestTag)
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("share_design_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.action_close)
                    )
                }
            }

            // Preview card (image or recorded video badge)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    when {
                        recordedVideoFile != null -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Videocam,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.ar_capture_video_ready, recordedSeconds),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = designTitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        previewBitmap != null -> {
                            Image(
                                bitmap = previewBitmap.asImageBitmap(),
                                contentDescription = designTitle,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }

            // Watermark / Overlay toggles (for photo mode)
            if (recordedVideoFile == null && (onToggleShowDimensions != null || (showBrandingToggle && onToggleBranding != null) || (showPriceToggle && onTogglePrice != null))) {
                if (showBrandingToggle || showPriceToggle) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (onToggleShowDimensions != null) {
                            FilterChip(
                                selected = showDimensionsWatermark,
                                onClick = { onToggleShowDimensions(!showDimensionsWatermark) },
                                label = { Text(stringResource(R.string.snapshot_include_dims), maxLines = 1, softWrap = false) },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag(dimsToggleTestTag)
                            )
                        }
                        if (showBrandingToggle && onToggleBranding != null) {
                            FilterChip(
                                selected = includeBranding,
                                onClick = { onToggleBranding(!includeBranding) },
                                label = { Text(stringResource(R.string.snapshot_include_branding), maxLines = 1, softWrap = false) },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("snapshot_toggle_branding")
                            )
                        }
                        if (showPriceToggle && onTogglePrice != null) {
                            FilterChip(
                                selected = includePrice,
                                onClick = { onTogglePrice(!includePrice) },
                                label = { Text(stringResource(R.string.snapshot_include_price), maxLines = 1, softWrap = false) },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("snapshot_toggle_price")
                            )
                        }
                    }
                } else if (onToggleShowDimensions != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.ar_capture_show_dims_toggle),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Switch(
                            checked = showDimensionsWatermark,
                            onCheckedChange = onToggleShowDimensions,
                            modifier = Modifier.testTag(dimsToggleTestTag)
                        )
                    }
                }
            }

            // Optional Client picker
            if (clients.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.ar_capture_pick_client),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    clients.forEach { client ->
                        val isSelected = selectedClient?.id == client.id
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedClient = if (isSelected) null else client },
                            leadingIcon = {
                                Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text(client.name, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }
            }

            // Optional Attach Quotation PDF toggle
            if (showAttachPdfOption) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { attachQuotationPdf = !attachQuotationPdf }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.ar_capture_attach_pdf),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Switch(
                            checked = attachQuotationPdf,
                            onCheckedChange = { attachQuotationPdf = it }
                        )
                    }
                }
            }

            // Optional Save to Client's Orders toggle
            if (showAttachPdfOption && selectedClient != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { saveToClientOrders = !saveToClientOrders }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.ar_capture_save_order, selectedClient!!.name),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = saveToClientOrders,
                            onCheckedChange = { saveToClientOrders = it }
                        )
                    }
                }
            }

            // Primary Share CTA
            Button(
                onClick = { onShare(selectedClient, attachQuotationPdf, saveToClientOrders) },
                enabled = !isProcessing,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag(shareButtonTestTag)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.snapshot_share_btn),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            // Secondary row: Save to Gallery + optional Record 15s Video
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onSaveToGallery,
                    enabled = !isProcessing,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag(saveButtonTestTag)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (onStartVideoRecord != null) {
                            stringResource(R.string.ar_capture_save_gallery)
                        } else {
                            stringResource(R.string.snapshot_save_btn)
                        },
                        maxLines = 1
                    )
                }

                if (onStartVideoRecord != null) {
                    OutlinedButton(
                        onClick = onStartVideoRecord,
                        enabled = !isProcessing,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("ar_record_video_btn")
                    ) {
                        Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.ar_capture_record_15s), maxLines = 1)
                    }
                }
            }

            if (onRetake != null) {
                OutlinedButton(
                    onClick = onRetake,
                    enabled = !isProcessing,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.ar_capture_retake))
                }
            }
        }
    }
}
