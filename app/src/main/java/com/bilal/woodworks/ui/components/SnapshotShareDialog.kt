package com.bilal.woodworks.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bilal.woodworks.R
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.units.UnitSystem
import com.bilal.woodworks.ui.theme.LocalGlassStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val glass = LocalGlassStyle.current
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = glass.dialogColor,
            border = glass.borderStroke(1.dp),
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("snapshot_share_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.snapshot_dialog_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("snapshot_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.action_close)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                ) {
                    Image(
                        bitmap = composedBitmap.asImageBitmap(),
                        contentDescription = stringResource(R.string.snapshot_dialog_title),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.matchParentSize()
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = includeDims,
                        onClick = { includeDims = !includeDims },
                        label = { Text(stringResource(R.string.snapshot_include_dims), maxLines = 1, softWrap = false) },
                        modifier = Modifier.testTag("snapshot_toggle_dims")
                    )
                    if (shopName.isNotBlank()) {
                        FilterChip(
                            selected = includeBranding,
                            onClick = { includeBranding = !includeBranding },
                            label = { Text(stringResource(R.string.snapshot_include_branding), maxLines = 1, softWrap = false) },
                            modifier = Modifier.testTag("snapshot_toggle_branding")
                        )
                    }
                    if (estimatedTotal != null && estimatedTotal > 0.0) {
                        FilterChip(
                            selected = includePrice,
                            onClick = { includePrice = !includePrice },
                            label = { Text(stringResource(R.string.snapshot_include_price), maxLines = 1, softWrap = false) },
                            modifier = Modifier.testTag("snapshot_toggle_price")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onSave(composedBitmap)
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("snapshot_save_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.snapshot_save_btn), maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = {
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
                        modifier = Modifier
                            .weight(1f)
                            .testTag("snapshot_share_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.snapshot_share_btn), maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}
