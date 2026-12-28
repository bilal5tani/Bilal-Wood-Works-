package com.bilal.woodworks.ui.components.viewport

import android.graphics.Bitmap
import android.graphics.Rect as AndroidRect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.View
import androidx.compose.ui.graphics.asImageBitmap
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.ui.theme.LiveGlassBackdropState
import com.bilal.woodworks.ui.theme.blurBitmapWithLuma
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

internal fun captureViewportSnapshot(
    rootView: View,
    design: DesignModel,
    rates: Map<String, MaterialRateInfo>,
    onBitmapCaptured: (Bitmap) -> Unit
) {
    val sv = findSurfaceView(rootView)
    if (sv != null && sv.width > 0 && sv.height > 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        val bmp = Bitmap.createBitmap(sv.width, sv.height, Bitmap.Config.ARGB_8888)
        try {
            PixelCopy.request(sv, bmp, { copyResult ->
                if (copyResult == PixelCopy.SUCCESS) {
                    onBitmapCaptured(bmp)
                } else {
                    onBitmapCaptured(renderFallbackIsometricBitmap(design, rates))
                }
            }, Handler(Looper.getMainLooper()))
        } catch (_: Throwable) {
            onBitmapCaptured(renderFallbackIsometricBitmap(design, rates))
        }
    } else {
        onBitmapCaptured(renderFallbackIsometricBitmap(design, rates))
    }
}

internal suspend fun reblurCachedGlassBackdrop(
    liveGlassBackdrop: LiveGlassBackdropState,
    glassEnabled: Boolean,
    blurRadiusDp: Float,
    getCurrentGlassEnabled: () -> Boolean,
    getCurrentBlurRadiusDp: () -> Float
) {
    if (!glassEnabled || blurRadiusDp <= 0.5f) {
        liveGlassBackdrop.blurredBitmap = null
        liveGlassBackdrop.lastBlurredRadiusDp = -1f
        return
    }
    val cachedRaw = liveGlassBackdrop.rawBitmap ?: return
    val kernelRadius = (blurRadiusDp * 0.28f).roundToInt().coerceIn(1, 14)
    val result = withContext(Dispatchers.Default) {
        runCatching { blurBitmapWithLuma(cachedRaw, kernelRadius) }.getOrNull()
    }
    if (result != null && getCurrentGlassEnabled() && getCurrentBlurRadiusDp() == blurRadiusDp) {
        liveGlassBackdrop.lumaGrid = result.lumaGrid
        liveGlassBackdrop.blurredBitmap = result.bitmap.asImageBitmap()
        liveGlassBackdrop.lastBlurredRadiusDp = blurRadiusDp
    }
}

internal suspend fun runLiveGlassBackdropLoop(
    liveGlassBackdrop: LiveGlassBackdropState,
    rootView: View,
    design: DesignModel,
    rates: Map<String, MaterialRateInfo>,
    cameraManipulator: WoodCraftCameraManipulator,
    snapScope: CoroutineScope,
    getCurrentGlassEnabled: () -> Boolean,
    getCurrentBlurRadiusDp: () -> Float,
    getCurrentBackdropSceneVersion: () -> Long,
    getLiveOpenProgress: () -> Float
) {
    val mainHandler = Handler(Looper.getMainLooper())
    val copyInFlight = AtomicBoolean(false)
    var lastCopyStartMs = 0L
    var lastCapturedSceneVersion = -1L
    var lastCamX = Float.NaN
    var lastCamY = Float.NaN
    var lastCamZ = Float.NaN
    var lastDist = Float.NaN
    var lastYaw = Float.NaN
    var lastPitch = Float.NaN
    var lastOpen = Float.NaN
    var lastCaptureMs = 0L
    var needsSettleCapture = false
    var consecutiveFailures = 0

    fun publishRawAndBlur(rawBmp: Bitmap) {
        if (!getCurrentGlassEnabled() || getCurrentBlurRadiusDp() <= 0.5f) {
            copyInFlight.set(false)
            return
        }
        val appliedBlurDp = getCurrentBlurRadiusDp()
        val kernelRadius = (appliedBlurDp * 0.28f).roundToInt().coerceIn(1, 14)
        liveGlassBackdrop.rawBitmap = rawBmp
        snapScope.launch {
            val result = withContext(Dispatchers.Default) {
                runCatching { blurBitmapWithLuma(rawBmp, kernelRadius) }.getOrNull()
            }
            if (result != null && getCurrentGlassEnabled() && getCurrentBlurRadiusDp() > 0.5f) {
                liveGlassBackdrop.lumaGrid = result.lumaGrid
                liveGlassBackdrop.blurredBitmap = result.bitmap.asImageBitmap()
                liveGlassBackdrop.lastBlurredRadiusDp = appliedBlurDp
            }
            copyInFlight.set(false)
        }
    }

    fun publishIsometricFallback() {
        consecutiveFailures++
        if (liveGlassBackdrop.blurredBitmap != null && consecutiveFailures < 4) {
            copyInFlight.set(false)
            return
        }
        snapScope.launch {
            val fallback = withContext(Dispatchers.Default) {
                runCatching {
                    val iso = renderFallbackIsometricBitmap(design, rates)
                    val scaled = Bitmap.createScaledBitmap(iso, 144, 96, true)
                    if (scaled !== iso) iso.recycle()
                    scaled
                }.getOrNull()
            }
            if (fallback != null && getCurrentGlassEnabled() && getCurrentBlurRadiusDp() > 0.5f) {
                publishRawAndBlur(fallback)
            } else {
                copyInFlight.set(false)
            }
        }
    }

    fun tryWindowFallback(sv: SurfaceView, targetW: Int, targetH: Int) {
        val hostWindow = findHostWindow(rootView.context)
        if (hostWindow == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            publishIsometricFallback()
            return
        }
        val loc = IntArray(2)
        sv.getLocationInWindow(loc)
        val winRect = AndroidRect(loc[0], loc[1], loc[0] + sv.width, loc[1] + sv.height)
        if (winRect.width() <= 16 || winRect.height() <= 16) {
            publishIsometricFallback()
            return
        }
        val winBmp = try {
            Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        } catch (_: Throwable) {
            publishIsometricFallback()
            return
        }
        try {
            PixelCopy.request(hostWindow, winRect, winBmp, { winRes ->
                if (winRes == PixelCopy.SUCCESS && hasVisibleContent(winBmp)) {
                    consecutiveFailures = 0
                    publishRawAndBlur(winBmp)
                } else {
                    publishIsometricFallback()
                }
            }, mainHandler)
        } catch (_: Throwable) {
            publishIsometricFallback()
        }
    }

    fun requestLiveCopy() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
            if (copyInFlight.compareAndSet(false, true)) {
                lastCopyStartMs = System.currentTimeMillis()
                publishIsometricFallback()
            }
            return
        }
        if (!getCurrentGlassEnabled() || getCurrentBlurRadiusDp() <= 0.5f) return
        val nowMs = System.currentTimeMillis()
        // Watchdog: recover automatically if a platform callback was dropped during pause/resume
        if (copyInFlight.get() && (nowMs - lastCopyStartMs) > 2200L) {
            copyInFlight.set(false)
        }
        if (!copyInFlight.compareAndSet(false, true)) return
        lastCopyStartMs = nowMs

        val sv = findSurfaceView(rootView)
        if (sv == null || !sv.isAttachedToWindow || sv.width <= 16 || sv.height <= 16 || sv.holder.surface?.isValid != true) {
            publishIsometricFallback()
            return
        }
        val maxSide = 144f
        val scale = (maxSide / max(sv.width, sv.height).toFloat()).coerceAtMost(1f)
        val targetW = (sv.width * scale).roundToInt().coerceIn(24, 160)
        val targetH = (sv.height * scale).roundToInt().coerceIn(24, 160)
        val copyBmp = try {
            Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        } catch (_: Throwable) {
            copyInFlight.set(false)
            return
        }
        val srcRect = AndroidRect(0, 0, sv.width, sv.height)
        try {
            PixelCopy.request(sv, srcRect, copyBmp, { result ->
                if (result == PixelCopy.SUCCESS && hasVisibleContent(copyBmp)) {
                    consecutiveFailures = 0
                    publishRawAndBlur(copyBmp)
                } else {
                    // Real-device GPU fallback: retry from host Window compositor buffer
                    tryWindowFallback(sv, targetW, targetH)
                }
            }, mainHandler)
        } catch (_: Throwable) {
            tryWindowFallback(sv, targetW, targetH)
        }
    }

    // Allow Filament's first frame and Window SurfaceSyncGroup transaction to complete before PixelCopy
    delay(650L)
    while (getCurrentGlassEnabled() && getCurrentBlurRadiusDp() > 0.5f) {
        val nowMs = System.currentTimeMillis()
        val curSceneVer = getCurrentBackdropSceneVersion()
        val t = cameraManipulator.target
        val d = cameraManipulator.distance
        val yaw = cameraManipulator.yawRad
        val pitch = cameraManipulator.pitchRad
        val op = getLiveOpenProgress()

        val camMoved = lastCamX != t.x || lastCamY != t.y || lastCamZ != t.z ||
            lastDist != d || lastYaw != yaw || lastPitch != pitch ||
            abs(lastOpen - op) > 0.002f
        val sceneChanged = curSceneVer != lastCapturedSceneVersion
        val heartbeatDue = liveGlassBackdrop.blurredBitmap == null || (nowMs - lastCaptureMs) > 2500L

        if (sceneChanged || camMoved || needsSettleCapture || heartbeatDue) {
            lastCapturedSceneVersion = curSceneVer
            lastCamX = t.x
            lastCamY = t.y
            lastCamZ = t.z
            lastDist = d
            lastYaw = yaw
            lastPitch = pitch
            lastOpen = op
            lastCaptureMs = nowMs
            needsSettleCapture = sceneChanged || camMoved
            requestLiveCopy()
            delay(if (camMoved) 320L else if (consecutiveFailures > 0) 800L else 450L)
        } else {
            delay(400L)
        }
    }
}
