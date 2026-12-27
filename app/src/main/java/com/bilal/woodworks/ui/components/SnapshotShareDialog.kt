package com.bilal.woodworks.ui.components

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.bilal.woodworks.R
import com.bilal.woodworks.core.ui.ShareDesignSheet
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.units.UnitSystem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Thin wrapper delegating directly to the unified [ShareDesignSheet] under `core/ui`.
 */
@Composable
fun SnapshotShareDialog(
    rawBitmap: Bitmap,
    design: DesignModel,
    activeUnit: UnitSystem,
    shopName: String,
    shopPhone: String,
    currencySymbol: String,
    estimatedTotal: Double?,
    onSave: (Bitmap) -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val chooserTitle = stringResource(R.string.snapshot_share_chooser)
    val shareFailedMsg = stringResource(R.string.snapshot_share_failed)

    var includeDims by remember { mutableStateOf(true) }
    var includeBranding by remember { mutableStateOf(shopName.isNotBlank()) }
    var includePrice by remember { mutableStateOf(false) }

    val composedBitmap = remember(
        rawBitmap,
        design,
        activeUnit,
        shopName,
        shopPhone,
        currencySymbol,
        estimatedTotal,
        includeDims,
        includeBranding,
        includePrice
    ) {
        SnapshotComposer.composePresentationBitmap(
            rawRender = rawBitmap,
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

    ShareDesignSheet(
        title = stringResource(R.string.snapshot_dialog_title),
        designTitle = design.title,
        previewBitmap = composedBitmap,
        showDimensionsWatermark = includeDims,
        onToggleShowDimensions = { includeDims = it },
        showBrandingToggle = shopName.isNotBlank(),
        includeBranding = includeBranding,
        onToggleBranding = { includeBranding = it },
        showPriceToggle = estimatedTotal != null && estimatedTotal > 0.0,
        includePrice = includePrice,
        onTogglePrice = { includePrice = it },
        onSaveToGallery = {
            onSave(composedBitmap)
            onDismiss()
        },
        onShare = { _, _, _ ->
            scope.launch {
                val uriResult = withContext(Dispatchers.IO) {
                    runCatching {
                        SnapshotComposer.writeShareFile(context, composedBitmap, design.title)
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
        onDismiss = onDismiss,
        sheetTestTag = "snapshot_share_dialog",
        saveButtonTestTag = "snapshot_save_btn",
        shareButtonTestTag = "snapshot_share_btn",
        dimsToggleTestTag = "snapshot_toggle_dims"
    )
}
