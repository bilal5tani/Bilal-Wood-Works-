package com.bilal.woodworks.ui.ar

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.bilal.woodworks.R
import com.bilal.woodworks.core.ui.ShareDesignSheet
import com.bilal.woodworks.data.local.db.ClientEntity
import java.io.File

/**
 * Thin wrapper delegating directly to the unified [ShareDesignSheet] under `core/ui`.
 * Keeps AR capture flow, video recording, quotation attachment, and order saving intact.
 */
@Composable
fun ArCaptureShareSheet(
    watermarkedPhoto: Bitmap?,
    recordedVideoFile: File?,
    recordedSeconds: Int,
    designTitle: String,
    showDimensionsWatermark: Boolean,
    clients: List<ClientEntity>,
    isProcessing: Boolean = false,
    onToggleShowDimensions: (Boolean) -> Unit,
    onStartVideoRecord: () -> Unit,
    onSaveToGallery: () -> Unit,
    onShare: (selectedClient: ClientEntity?, attachPdf: Boolean, saveOrder: Boolean) -> Unit,
    onRetake: () -> Unit
) {
    ShareDesignSheet(
        title = stringResource(R.string.ar_capture_sheet_title),
        designTitle = designTitle,
        previewBitmap = watermarkedPhoto,
        recordedVideoFile = recordedVideoFile,
        recordedSeconds = recordedSeconds,
        showDimensionsWatermark = showDimensionsWatermark,
        onToggleShowDimensions = onToggleShowDimensions,
        clients = clients,
        showAttachPdfOption = true,
        defaultAttachPdf = true,
        isProcessing = isProcessing,
        onStartVideoRecord = onStartVideoRecord,
        onSaveToGallery = onSaveToGallery,
        onShare = onShare,
        onRetake = onRetake,
        onDismiss = onRetake,
        sheetTestTag = "ar_capture_sheet",
        saveButtonTestTag = "ar_save_gallery_btn",
        shareButtonTestTag = "ar_share_btn",
        dimsToggleTestTag = "ar_watermark_dims_toggle"
    )
}
