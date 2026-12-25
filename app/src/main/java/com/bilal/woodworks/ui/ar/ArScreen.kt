package com.bilal.woodworks.ui.ar

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bilal.woodworks.R
import com.bilal.woodworks.data.local.db.ClientEntity
import com.bilal.woodworks.data.local.db.OrderStatus
import com.bilal.woodworks.data.local.prefs.AppSettings
import com.bilal.woodworks.data.pdf.PdfQuotationGenerator
import com.bilal.woodworks.data.pdf.QuotationPdfType
import com.bilal.woodworks.domain.ar.ArUnits
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.ui.theme.LightAccent
import com.bilal.woodworks.ui.viewmodel.EditorUiState
import com.bilal.woodworks.ui.viewmodel.EditorViewModel
import com.bilal.woodworks.ui.viewmodel.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Host screen for `AppRoute.ArView(designId)`.
 * Hosts the live [ArSceneViewport] together with:
 * - Screen 28 [ArEntryBottomSheet]
 * - Screen 29 [ArFloorScanCard]
 * - Screen 30 [ArPlacementToolsDock] & [ArDimensionFitStrip]
 * - Screen 31 [ArMeasureOverlay]
 * - Screen 32 [ArFitCheckSheet]
 * - Screen 33 [ArCaptureShareSheet] (photo watermark, 15s video, Gallery export, PDF + client share)
 */
@Composable
fun ArScreen(
    designId: String,
    editorUiState: EditorUiState,
    ratesMap: Map<String, MaterialRateInfo>,
    editorViewModel: EditorViewModel,
    arViewModel: ArViewModel,
    settings: AppSettings,
    clients: List<ClientEntity>,
    mainViewModel: MainViewModel,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val rootView = LocalView.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val arState by arViewModel.state.collectAsStateWithLifecycle()
    val arController = rememberArSceneController()
    val design = editorUiState.design

    val placeFailedMsg = stringResource(R.string.ar_place_failed_hint)
    val snapNoWallMsg = stringResource(R.string.ar_wall_snap_not_found)
    val snapDoneMsg = stringResource(R.string.ar_wall_snap_done, arState.wallGapMm.toInt())
    val woodUpdatedMsg = stringResource(R.string.ar_wood_updated_toast)
    val measureNoHitMsg = stringResource(R.string.ar_measure_no_surface)
    val resizeAppliedMsg = stringResource(R.string.ar_fit_resize_applied)
    val captureFailedMsg = stringResource(R.string.ar_capture_failed)
    val savedGalleryMsg = stringResource(R.string.ar_capture_saved_gallery)
    val galleryFailedMsg = stringResource(R.string.ar_capture_gallery_failed)
    val videoFailedMsg = stringResource(R.string.ar_capture_video_failed)

    // Part D capture state
    var rawCapturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var watermarkedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var recordedVideoFile by remember { mutableStateOf<File?>(null) }
    var recordedSeconds by remember { mutableIntStateOf(0) }
    var stopVideoRequested by remember { mutableStateOf(false) }
    var videoRecordingJob by remember { mutableStateOf<Job?>(null) }
    var isProcessingShare by remember { mutableStateOf(false) }

    val totalLabel = remember(settings.currencySymbol, editorUiState.costBreakdown?.finalTotal) {
        val total = editorUiState.costBreakdown?.finalTotal
        if (total != null && total > 0.0) {
            "${settings.currencySymbol} ${NumberFormat.getIntegerInstance(Locale.US).format(total.roundToInt())}"
        } else {
            settings.currencySymbol
        }
    }

    val dimensionsLabel = remember(design?.spec) {
        val spec = design?.spec
        if (spec != null) {
            "W ${ArUnits.formatMm(spec.overallWidthMm)} × H ${ArUnits.formatMm(spec.overallHeightMm)} × " +
                "D ${ArUnits.formatMm(spec.overallDepthMm)} (${ArUnits.formatFeetInches(spec.overallWidthMm)} × " +
                "${ArUnits.formatFeetInches(spec.overallHeightMm)})"
        } else {
            ""
        }
    }

    // Re-apply branded watermark whenever user toggles "Show dimensions on photo"
    LaunchedEffect(
        rawCapturedBitmap,
        arState.showDimensionsWatermark,
        settings.shopName,
        design?.title,
        totalLabel,
        dimensionsLabel
    ) {
        val raw = rawCapturedBitmap
        val currentDesign = design
        if (raw != null && !raw.isRecycled && currentDesign != null) {
            watermarkedBitmap = withContext(Dispatchers.Default) {
                ArCaptureHelper.applyBrandWatermark(
                    rawBitmap = raw,
                    shopName = settings.shopName,
                    designTitle = currentDesign.title,
                    totalLabel = totalLabel,
                    dimensionsLabel = dimensionsLabel,
                    showDimensions = arState.showDimensionsWatermark
                )
            }
        }
    }

    LaunchedEffect(designId) {
        if (editorUiState.designEntity?.id != designId && !editorUiState.isLoading) {
            editorViewModel.loadDesign(designId)
        }
        val status = ArCoreSupportChecker.checkAvailability(context)
        arViewModel.setAvailability(status)
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        arViewModel.setCameraPermissionState(
            if (granted) ArCameraPermissionState.GRANTED else ArCameraPermissionState.NOT_REQUESTED
        )
        if (granted && status == ArAvailabilityStatus.SUPPORTED_INSTALLED && arState.step == ArStep.Entry) {
            arViewModel.startScanningAfterReady()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            stopVideoRequested = true
            videoRecordingJob?.cancel()
            videoRecordingJob = null
            val wm = watermarkedBitmap
            val raw = rawCapturedBitmap
            watermarkedBitmap = null
            rawCapturedBitmap = null
            if (wm != null && !wm.isRecycled) wm.recycle()
            if (raw != null && !raw.isRecycled) raw.recycle()
            arViewModel.resetSession()
        }
    }

    BackHandler {
        if (arState.isRecordingVideo) {
            stopVideoRequested = true
            return@BackHandler
        }
        if (!arViewModel.onBackPressed()) {
            arViewModel.resetSession()
            onClose()
        }
    }

    val fitCheck = remember(design, arState.arSpace) {
        arViewModel.computeFitCheck(design)
    }

    val activeWoodFinishId = remember(design?.parts) {
        design?.parts?.mapNotNull { it.surfaceFinishId }?.distinct()?.singleOrNull()
    }

    fun startVideoCapture() {
        if (arState.isRecordingVideo) return
        stopVideoRequested = false
        recordedSeconds = 0
        recordedVideoFile = null
        arViewModel.moveToStep(ArStep.Placing)
        arViewModel.setRecordingVideo(true)
        videoRecordingJob = scope.launch {
            val file = ArCaptureHelper.recordArVideo(
                context = context,
                rootView = rootView,
                shouldContinue = { !stopVideoRequested },
                onTickSecond = { sec -> recordedSeconds = sec.coerceAtMost(ArCaptureHelper.MAX_VIDEO_SECONDS) }
            )
            arViewModel.setRecordingVideo(false)
            videoRecordingJob = null
            if (file != null) {
                recordedVideoFile = file
                arViewModel.moveToStep(ArStep.Capture)
            } else {
                snackbarHostState.showSnackbar(videoFailedMsg)
            }
        }
    }

    fun capturePhotoAndOpenSheet() {
        if (design == null || arState.isRecordingVideo) return
        scope.launch {
            val raw = ArCaptureHelper.captureSurfaceBitmap(rootView)
            if (raw == null) {
                snackbarHostState.showSnackbar(captureFailedMsg)
                return@launch
            }
            val branded = withContext(Dispatchers.Default) {
                ArCaptureHelper.applyBrandWatermark(
                    rawBitmap = raw,
                    shopName = settings.shopName,
                    designTitle = design.title,
                    totalLabel = totalLabel,
                    dimensionsLabel = dimensionsLabel,
                    showDimensions = arState.showDimensionsWatermark
                )
            }
            recordedVideoFile = null
            recordedSeconds = 0
            rawCapturedBitmap = raw
            watermarkedBitmap = branded
            arViewModel.moveToStep(ArStep.Capture)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF16110C))
            .testTag("ar_screen_root")
    ) {
        // Live ARCamera + SceneView viewport (starts once permission & ARCore are ready)
        if (design != null &&
            arState.cameraPermission == ArCameraPermissionState.GRANTED &&
            arState.availability == ArAvailabilityStatus.SUPPORTED_INSTALLED &&
            arState.step != ArStep.Entry
        ) {
            ArSceneViewport(
                design = design,
                ratesMap = ratesMap,
                arState = arState,
                controller = arController,
                onScanUpdated = { progress, hasFloor, hasWall ->
                    arViewModel.updateScanProgress(progress, hasFloor, hasWall)
                },
                onTrackingError = { err ->
                    arViewModel.setSessionError(err)
                },
                onModelPlaced = {
                    arViewModel.onModelPlaced(true)
                },
                onToggleModelSelected = {
                    arViewModel.setModelSelected(!arState.isModelSelected)
                },
                onMeasurePointTapped = { pt ->
                    arViewModel.addMeasurePoint(pt)
                },
                onLiveDistancePreview = { mm ->
                    arViewModel.updateLiveDistancePreview(mm)
                },
                onStatusToast = { msg ->
                    if (!msg.isNullOrBlank()) {
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else if (design == null) {
            CircularProgressIndicator(
                color = LightAccent,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Top high-contrast bar + live W/H & fit-check chips + tracking warning banner
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.68f)
                ) {
                    IconButton(
                        onClick = {
                            if (arState.isRecordingVideo) {
                                stopVideoRequested = true
                            } else {
                                arViewModel.resetSession()
                                onClose()
                            }
                        },
                        modifier = Modifier.testTag("ar_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                if (arState.isRecordingVideo) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFB71C1C).copy(alpha = 0.92f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                            Text(
                                text = stringResource(R.string.ar_capture_recording_badge, recordedSeconds),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.68f)
                    ) {
                        Text(
                            text = stringResource(R.string.ar_real_size_locked),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = LightAccent,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            if (design != null && arState.isModelPlaced && !arState.isRecordingVideo) {
                ArDimensionFitStrip(
                    widthMm = design.spec.overallWidthMm,
                    heightMm = design.spec.overallHeightMm,
                    fitCheck = fitCheck,
                    onFitChipClick = {
                        arViewModel.moveToStep(ArStep.FitCheck)
                    }
                )
            }

            ArSessionStatusBanner(error = arState.sessionError)
        }

        // Video recording stop control overlay
        if (arState.isRecordingVideo) {
            Button(
                onClick = { stopVideoRequested = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFB71C1C),
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 32.dp)
                    .height(52.dp)
                    .testTag("ar_stop_video_btn")
            ) {
                Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.ar_capture_stop),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        } else {
            // Bottom overlay switched cleanly by sealed ArStep
            when (arState.step) {
                ArStep.Scanning -> {
                    ArFloorScanCard(
                        scanProgress = arState.scanProgress,
                        hasFloorPlane = arState.hasValidFloorPlane,
                        hasWallPlane = arState.hasVerticalWallPlane,
                        onPlaceHere = {
                            val placed = arController.placeAtCenter()
                            if (!placed) {
                                scope.launch { snackbarHostState.showSnackbar(placeFailedMsg) }
                            }
                        },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }

                ArStep.Placing -> {
                    ArPlacementToolsDock(
                        activeTool = arState.activeTool,
                        doorsOpen = arState.doorsOpenInAr,
                        hasVerticalWallPlane = arState.hasVerticalWallPlane,
                        wallGapMm = arState.wallGapMm,
                        activeFinishId = activeWoodFinishId,
                        onSelectTool = { arViewModel.selectTool(it) },
                        onRotateDelta = { delta -> arController.rotateByDelta(delta) },
                        onSnapToWall = {
                            val ok = arController.snapToNearestWall(arState.wallGapMm)
                            scope.launch {
                                snackbarHostState.showSnackbar(if (ok) snapDoneMsg else snapNoWallMsg)
                            }
                        },
                        onChangeWallGap = { gap -> arViewModel.setWallGapMm(gap) },
                        onApplyWoodFinish = { spec ->
                            editorViewModel.applyMaterialFinishToAllParts(
                                finishSpec = spec,
                                applyLinkedCostMaterial = true
                            )
                            scope.launch { snackbarHostState.showSnackbar(woodUpdatedMsg) }
                        },
                        onOpenMeasure = {
                            arViewModel.moveToStep(ArStep.Measuring)
                        },
                        onOpenCapture = {
                            capturePhotoAndOpenSheet()
                        },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }

                ArStep.Entry -> {
                    ArEntryBottomSheet(
                        designTitle = design?.title,
                        availability = arState.availability,
                        onAvailabilityChanged = { arViewModel.setAvailability(it) },
                        onPermissionReady = { arViewModel.startScanningAfterReady() },
                        onDismiss = {
                            arViewModel.resetSession()
                            onClose()
                        }
                    )
                }

                ArStep.Measuring -> {
                    ArMeasureOverlay(
                        activeTab = arState.activeMeasureTab,
                        activePointsCount = arState.activeMeasurePoints.size,
                        liveDistanceMm = arState.liveDistanceMm,
                        arSpace = arState.arSpace,
                        isLowTrackingQuality = arState.isLowTrackingQuality,
                        onSelectTab = { arViewModel.selectMeasureTab(it) },
                        onDropPoint = {
                            val pt = arController.hitTestCenterPoint()
                            if (pt != null) {
                                arViewModel.addMeasurePoint(pt)
                            } else {
                                scope.launch { snackbarHostState.showSnackbar(measureNoHitMsg) }
                            }
                        },
                        onUndoPoint = { arViewModel.undoLastMeasurePoint() },
                        onOpenFitCheck = { arViewModel.moveToStep(ArStep.FitCheck) },
                        onDoneMeasuring = {
                            arViewModel.moveToStep(if (arState.isModelPlaced) ArStep.Placing else ArStep.Scanning)
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                ArStep.FitCheck -> {
                    if (design != null && fitCheck != null) {
                        ArFitCheckSheet(
                            designTitle = design.title,
                            fitCheck = fitCheck,
                            currencySymbol = settings.currencySymbol,
                            editorViewModel = editorViewModel,
                            onApplyResize = { w, h, d ->
                                val applied = editorViewModel.applyArSuggestedResize(w, h, d)
                                if (applied) {
                                    scope.launch { snackbarHostState.showSnackbar(resizeAppliedMsg) }
                                    arViewModel.moveToStep(if (arState.isModelPlaced) ArStep.Placing else ArStep.Scanning)
                                }
                            },
                            onKeepOriginal = {
                                arViewModel.moveToStep(if (arState.isModelPlaced) ArStep.Placing else ArStep.Scanning)
                            }
                        )
                    }
                }

                ArStep.Capture -> {
                    if (design != null) {
                        ArCaptureShareSheet(
                            watermarkedPhoto = watermarkedBitmap,
                            recordedVideoFile = recordedVideoFile,
                            recordedSeconds = recordedSeconds,
                            designTitle = design.title,
                            showDimensionsWatermark = arState.showDimensionsWatermark,
                            clients = clients,
                            isProcessing = isProcessingShare,
                            onToggleShowDimensions = { arViewModel.setShowDimensionsWatermark(it) },
                            onStartVideoRecord = { startVideoCapture() },
                            onSaveToGallery = {
                                if (isProcessingShare) return@ArCaptureShareSheet
                                isProcessingShare = true
                                scope.launch {
                                    val savedUri = try {
                                        val vid = recordedVideoFile
                                        val bmp = watermarkedBitmap
                                        when {
                                            vid != null -> ArCaptureHelper.saveVideoToGallery(context, vid, design.title)
                                            bmp != null && !bmp.isRecycled -> ArCaptureHelper.savePhotoToGallery(context, bmp, design.title)
                                            else -> null
                                        }
                                    } finally {
                                        isProcessingShare = false
                                    }
                                    snackbarHostState.showSnackbar(
                                        if (savedUri != null) savedGalleryMsg else galleryFailedMsg
                                    )
                                }
                            },
                            onShare = { selectedClient, attachPdf, saveOrder ->
                                if (isProcessingShare) return@ArCaptureShareSheet
                                isProcessingShare = true
                                scope.launch {
                                    try {
                                        val vid = recordedVideoFile
                                        val bmp = watermarkedBitmap
                                        val snapshotFile = if (bmp != null && !bmp.isRecycled) {
                                            ArCaptureHelper.writeCacheSnapshot(context, bmp)
                                        } else {
                                            null
                                        }
                                        val mediaFile = vid ?: snapshotFile ?: run {
                                            snackbarHostState.showSnackbar(captureFailedMsg)
                                            return@launch
                                        }
                                        val mimeType = if (vid != null) "video/mp4" else "image/jpeg"

                                        val breakdown = editorUiState.costBreakdown
                                        val pdfFile = if (attachPdf && breakdown != null) {
                                            withContext(Dispatchers.IO) {
                                                runCatching {
                                                    PdfQuotationGenerator.generatePdf(
                                                        context = context,
                                                        pdfType = QuotationPdfType.CLIENT,
                                                        settings = settings,
                                                        design = design,
                                                        breakdown = breakdown,
                                                        cuttingResult = editorUiState.cuttingResult,
                                                        unitSystem = editorUiState.activeUnit,
                                                        client = selectedClient,
                                                        order = null,
                                                        advancePaid = 0.0,
                                                        previewImagePath = snapshotFile?.absolutePath,
                                                        terms = settings.defaultTerms
                                                    )
                                                }.getOrNull()
                                            }
                                        } else {
                                            null
                                        }

                                        if (saveOrder && selectedClient != null) {
                                            mainViewModel.saveOrder(
                                                clientId = selectedClient.id,
                                                title = "${design.title} (AR Quote)",
                                                status = OrderStatus.QUOTATION
                                            )
                                            snackbarHostState.showSnackbar(
                                                context.getString(R.string.ar_capture_order_saved, selectedClient.name)
                                            )
                                        }

                                        val shareText = context.getString(
                                            R.string.ar_capture_share_text,
                                            settings.shopName.ifBlank { "WoodCraft 3D" },
                                            design.title,
                                            totalLabel,
                                            dimensionsLabel
                                        )
                                        ArCaptureHelper.shareArBundle(
                                            context = context,
                                            mediaFile = mediaFile,
                                            mediaMimeType = mimeType,
                                            pdfFile = pdfFile,
                                            shareText = shareText
                                        )
                                    } finally {
                                        isProcessingShare = false
                                    }
                                }
                            },
                            onRetake = {
                                recordedVideoFile = null
                                recordedSeconds = 0
                                rawCapturedBitmap = null
                                watermarkedBitmap = null
                                arViewModel.moveToStep(if (arState.isModelPlaced) ArStep.Placing else ArStep.Scanning)
                            }
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp, start = 16.dp, end = 16.dp)
        )
    }
}
