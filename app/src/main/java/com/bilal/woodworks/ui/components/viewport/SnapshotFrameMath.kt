package com.bilal.woodworks.ui.components.viewport

import android.graphics.Bitmap
import com.bilal.woodworks.domain.calc.ViewCubeCameraPose
import com.bilal.woodworks.domain.calc.ViewCubeMath
import com.bilal.woodworks.ui.viewmodel.CameraPreset
import dev.romainguy.kotlin.math.Float3
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.tan

/**
 * Aspect ratios available in the live Snapshot Setup viewfinder.
 */
enum class SnapshotAspectRatio(val label: String, val ratioWtoH: Float?) {
    RATIO_4_3("4:3", 4f / 3f),
    RATIO_1_1("1:1", 1f),
    RATIO_16_9("16:9", 16f / 9f),
    RATIO_9_16("9:16", 9f / 16f),
    FULL("Full", null)
}

/**
 * Quick framing angles inside Snapshot Setup mode.
 */
enum class SnapshotAnglePreset(val cameraPreset: CameraPreset, val isOrtho2d: Boolean) {
    HERO_3_4(CameraPreset.PERSPECTIVE, false),
    ISO(CameraPreset.ISOMETRIC, false),
    FRONT(CameraPreset.FRONT, true),
    RIGHT(CameraPreset.RIGHT, true),
    BACK(CameraPreset.BACK, true),
    LEFT(CameraPreset.LEFT, true),
    TOP(CameraPreset.TOP, true)
}

/**
 * Live configuration for the Snapshot Setup viewfinder overlay and framing math.
 */
data class SnapshotFrameConfig(
    val aspectRatio: SnapshotAspectRatio = SnapshotAspectRatio.RATIO_4_3,
    val fillFraction: Float = 0.78f,
    val showRuleOfThirds: Boolean = true,
    val showFloorGrid: Boolean = false,
    val showDimensions: Boolean = false,
    val insetTopPx: Float = 0f,
    val insetBottomPx: Float = 0f,
    val insetSidePx: Float = 0f
)

data class CropRectNorm(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val widthFrac: Float get() = (right - left).coerceIn(0.05f, 1f)
    val heightFrac: Float get() = (bottom - top).coerceIn(0.05f, 1f)
}

data class SnapshotFrameRectPx(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = (right - left).coerceAtLeast(1f)
    val height: Float get() = (bottom - top).coerceAtLeast(1f)
    val centerX: Float get() = (left + right) * 0.5f
    val centerY: Float get() = (top + bottom) * 0.5f

    fun toNormalized(vpW: Float, vpH: Float): CropRectNorm {
        val safeW = vpW.coerceAtLeast(1f)
        val safeH = vpH.coerceAtLeast(1f)
        return CropRectNorm(
            left = (left / safeW).coerceIn(0f, 0.98f),
            top = (top / safeH).coerceIn(0f, 0.98f),
            right = (right / safeW).coerceIn(0.02f, 1f),
            bottom = (bottom / safeH).coerceIn(0.02f, 1f)
        )
    }
}

/**
 * Computes the viewfinder frame rectangle centered inside the unobstructed viewport area
 * bounded by [insetTopPx], [insetBottomPx], and [insetSidePx].
 */
fun computeSnapshotFrameRect(
    vpW: Float,
    vpH: Float,
    aspectRatio: SnapshotAspectRatio,
    insetTopPx: Float = 0f,
    insetBottomPx: Float = 0f,
    insetSidePx: Float = 0f
): SnapshotFrameRectPx {
    val safeW = vpW.coerceAtLeast(2f)
    val safeH = vpH.coerceAtLeast(2f)
    val padSide = insetSidePx.coerceIn(0f, safeW * 0.3f)
    val padTop = insetTopPx.coerceIn(0f, safeH * 0.45f)
    val padBottom = insetBottomPx.coerceIn(0f, safeH * 0.6f)

    val availL = padSide
    val availR = (safeW - padSide).coerceAtLeast(availL + 1f)
    val availT = padTop
    val availB = (safeH - padBottom).coerceAtLeast(availT + 1f)
    val availW = availR - availL
    val availH = availB - availT

    val targetRatio = aspectRatio.ratioWtoH ?: return SnapshotFrameRectPx(
        left = availL,
        top = availT,
        right = availR,
        bottom = availB
    )

    val availRatio = availW / availH
    val frameW: Float
    val frameH: Float
    if (availRatio > targetRatio) {
        frameH = availH
        frameW = frameH * targetRatio
    } else {
        frameW = availW
        frameH = frameW / targetRatio
    }

    val cx = availL + availW * 0.5f
    val cy = availT + availH * 0.5f
    return SnapshotFrameRectPx(
        left = cx - frameW * 0.5f,
        top = cy - frameH * 0.5f,
        right = cx + frameW * 0.5f,
        bottom = cy + frameH * 0.5f
    )
}

/**
 * Result of computing camera distance and target so the product sits centered and scaled
 * cleanly inside the active viewfinder frame rectangle.
 */
data class SnapshotFrameFitResult(
    val distanceM: Float,
    val targetM: Float3
)

fun computeSnapshotFrameFit(
    pose: ViewCubeCameraPose,
    productCenterM: Float3,
    halfExtentsM: Float3,
    fovDeg: Double,
    isOrtho2d: Boolean,
    vpW: Float,
    vpH: Float,
    frameRect: SnapshotFrameRectPx,
    fillFraction: Float,
    maxDistM: Float
): SnapshotFrameFitResult {
    val basis = ViewCubeMath.computeCameraBasis(pose.yawRad, pose.pitchRad, pose.rollRad)
    val projHalfW = abs(basis.right.x) * halfExtentsM.x +
        abs(basis.right.y) * halfExtentsM.y +
        abs(basis.right.z) * halfExtentsM.z
    val projHalfH = abs(basis.up.x) * halfExtentsM.x +
        abs(basis.up.y) * halfExtentsM.y +
        abs(basis.up.z) * halfExtentsM.z
    val projHalfD = abs(basis.forwardToEye.x) * halfExtentsM.x +
        abs(basis.forwardToEye.y) * halfExtentsM.y +
        abs(basis.forwardToEye.z) * halfExtentsM.z

    val safeW = vpW.coerceAtLeast(10f)
    val safeH = vpH.coerceAtLeast(10f)
    val aspect = (safeW / safeH).coerceIn(0.35f, 3.0f)
    val tanHalfV = tan(Math.toRadians(fovDeg.coerceIn(2.0, 90.0) * 0.5)).toFloat().coerceAtLeast(1e-3f)
    val tanHalfH = tanHalfV * aspect

    val fill = fillFraction.coerceIn(0.30f, 0.94f)
    val frameWFrac = (frameRect.width / safeW).coerceIn(0.15f, 1.0f)
    val frameHFrac = (frameRect.height / safeH).coerceIn(0.15f, 1.0f)

    val rawDist = if (isOrtho2d) {
        val neededHalfH = max(
            projHalfH / (fill * frameHFrac),
            projHalfW / (aspect * fill * frameWFrac)
        )
        neededHalfH / tanHalfV
    } else {
        val distV = projHalfH / (tanHalfV * fill * frameHFrac) + projHalfD
        val distH = projHalfW / (tanHalfH * fill * frameWFrac) + projHalfD
        max(distV, distH)
    }

    val safeDist = rawDist.coerceIn(0.28f, max(maxDistM, rawDist * 1.25f))
    val worldVisibleH = 2f * safeDist * tanHalfV
    val worldVisibleW = worldVisibleH * aspect

    // Shift camera target opposite to screen offset so product appears centered in frameRect
    val shiftUpM = ((safeH * 0.5f - frameRect.centerY) / safeH) * worldVisibleH
    val shiftRightM = ((safeW * 0.5f - frameRect.centerX) / safeW) * worldVisibleW
    val shiftedTarget = Float3(
        x = productCenterM.x - basis.up.x * shiftUpM + basis.right.x * shiftRightM,
        y = productCenterM.y - basis.up.y * shiftUpM + basis.right.y * shiftRightM,
        z = productCenterM.z - basis.up.z * shiftUpM + basis.right.z * shiftRightM
    )
    return SnapshotFrameFitResult(distanceM = safeDist, targetM = shiftedTarget)
}

/**
 * Crops [source] to the normalized viewfinder rectangle [crop], returning [source] if nearly full-frame.
 */
fun cropBitmapToNormalizedRect(source: Bitmap, crop: CropRectNorm?): Bitmap {
    if (crop == null) return source
    if (crop.left <= 0.004f && crop.top <= 0.004f && crop.right >= 0.996f && crop.bottom >= 0.996f) {
        return source
    }
    val w = source.width
    val h = source.height
    if (w < 8 || h < 8) return source
    val x = (crop.left * w).roundToInt().coerceIn(0, w - 2)
    val y = (crop.top * h).roundToInt().coerceIn(0, h - 2)
    val cw = ((crop.right - crop.left) * w).roundToInt().coerceIn(2, w - x)
    val ch = ((crop.bottom - crop.top) * h).roundToInt().coerceIn(2, h - y)
    return runCatching {
        Bitmap.createBitmap(source, x, y, cw, ch)
    }.getOrDefault(source)
}
