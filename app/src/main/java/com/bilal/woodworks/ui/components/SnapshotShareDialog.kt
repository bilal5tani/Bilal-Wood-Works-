package com.bilal.woodworks.ui.components

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.units.UnitSystem

/**
 * Thin wrapper delegating directly to [ClientRenderStudioDialog] (offline studio polish + AI room render).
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
    onRetake: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    ClientRenderStudioDialog(
        rawBitmap = rawBitmap,
        design = design,
        activeUnit = activeUnit,
        shopName = shopName,
        shopPhone = shopPhone,
        currencySymbol = currencySymbol,
        estimatedTotal = estimatedTotal,
        onSave = onSave,
        onShowMessage = onShowMessage,
        onRetake = onRetake,
        onDismiss = onDismiss
    )
}
