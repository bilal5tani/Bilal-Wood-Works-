package com.bilal.woodworks.ui.components.viewport

import com.bilal.woodworks.domain.calc.ViewCubeBasis
import com.bilal.woodworks.domain.calc.ViewCubeCameraPose
import com.bilal.woodworks.domain.calc.ViewCubeMath
import com.bilal.woodworks.domain.model.Vector3Mm
import com.bilal.woodworks.domain.templates.FreeDesignEngine
import com.bilal.woodworks.ui.viewmodel.CameraPreset
import com.google.android.filament.Camera
import dev.romainguy.kotlin.math.Float3
import dev.romainguy.kotlin.math.Mat4
import dev.romainguy.kotlin.math.lookAt
import io.github.sceneview.gesture.CameraGestureDetector
import io.github.sceneview.node.CameraNode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

internal class WoodCraftCameraManipulator(
    initialCenterY: Float,
    initialMaxDimM: Float
) : CameraGestureDetector.CameraManipulator {

    var target = Float3(0f, initialCenterY, 0f)
    var distance = (initialMaxDimM * 1.85f).coerceIn(0.35f, 16f)
    var yawRad = ViewCubeMath.HOME_YAW_RAD
    var pitchRad = ViewCubeMath.HOME_PITCH_RAD
    var rollRad = ViewCubeMath.HOME_ROLL_RAD
    var minDist = 0.20f
    var maxDist = 80f
    var sensitivity = 1.0f
    var forcePanMode = false

    private var viewportW = 1
    private var viewportH = 1
    private var lastGrabX = 0
    private var lastGrabY = 0
    private var isStrafe = false
    private var isGrabbing = false
    private var lastScrollDelta = 0f

    fun resetToPreset(preset: CameraPreset, maxDimM: Float, centerTarget: Float3, use2dOrtho: Boolean = false) {
        target = centerTarget
        maxDist = (maxDimM * 45f).coerceAtLeast(80f)
        distance = when {
            use2dOrtho -> (maxDimM * 5.8f).coerceIn(1.2f, maxDist)
            preset == CameraPreset.PERSPECTIVE -> (maxDimM * 2.15f).coerceIn(0.35f, maxDist)
            else -> (maxDimM * 3.85f).coerceIn(0.45f, maxDist)
        }
        rollRad = 0f
        when (preset) {
            CameraPreset.ISOMETRIC -> {
                yawRad = ViewCubeMath.HOME_YAW_RAD
                pitchRad = ViewCubeMath.HOME_PITCH_RAD
            }
            CameraPreset.PERSPECTIVE -> {
                yawRad = 0.72f
                pitchRad = 0.24f
            }
            CameraPreset.TOP -> {
                yawRad = 0f
                pitchRad = ViewCubeMath.TOP_PITCH_RAD
            }
            CameraPreset.LEFT -> {
                yawRad = (-PI / 2.0).toFloat()
                pitchRad = 0f
            }
            CameraPreset.RIGHT -> {
                yawRad = (PI / 2.0).toFloat()
                pitchRad = 0f
            }
            CameraPreset.BOTTOM -> {
                yawRad = 0f
                pitchRad = ViewCubeMath.BOTTOM_PITCH_RAD
            }
            CameraPreset.FRONT -> {
                yawRad = 0f
                pitchRad = 0f
            }
            CameraPreset.BACK -> {
                yawRad = PI.toFloat()
                pitchRad = 0f
            }
        }
    }

    fun basis(): ViewCubeBasis = ViewCubeMath.computeCameraBasis(yawRad, pitchRad, rollRad)

    fun currentPose(): ViewCubeCameraPose = ViewCubeCameraPose(yawRad, pitchRad, rollRad)

    fun focusOnBox(center: Float3, partMaxDimM: Float) {
        target = center
        distance = (partMaxDimM * 1.85f).coerceIn(0.28f, maxDist)
    }

    fun eyeWorldPos(): Float3 = currentEye()

    private fun currentEye(): Float3 {
        val cosP = cos(pitchRad)
        return Float3(
            target.x + distance * cosP * sin(yawRad),
            target.y + distance * sin(pitchRad),
            target.z + distance * cosP * cos(yawRad)
        )
    }

    var orthoHalfHeightM: Float = 0f

    fun panByScreenDelta(dxPx: Float, dyPx: Float) {
        val b = basis()
        val right = Float3(b.right.x, b.right.y, b.right.z)
        val camUp = Float3(b.up.x, b.up.y, b.up.z)
        val h = viewportH.coerceAtLeast(240).toFloat()
        val metersPerPx = if (orthoHalfHeightM > 0f) {
            (orthoHalfHeightM * 2f) / h
        } else {
            ((distance * 0.95f) / h) * sensitivity
        }
        target = Float3(
            target.x - right.x * dxPx * metersPerPx + camUp.x * dyPx * metersPerPx,
            (target.y - right.y * dxPx * metersPerPx + camUp.y * dyPx * metersPerPx).coerceIn(-2f, 5f),
            target.z - right.z * dxPx * metersPerPx + camUp.z * dyPx * metersPerPx
        )
    }

    private fun rotateAroundAxis(v: Float3, axisUnit: Float3, angleRad: Float): Float3 {
        val c = cos(angleRad)
        val s = sin(angleRad)
        val d = axisUnit.x * v.x + axisUnit.y * v.y + axisUnit.z * v.z
        val cx = axisUnit.y * v.z - axisUnit.z * v.y
        val cy = axisUnit.z * v.x - axisUnit.x * v.z
        val cz = axisUnit.x * v.y - axisUnit.y * v.x
        return Float3(
            v.x * c + cx * s + axisUnit.x * d * (1f - c),
            v.y * c + cy * s + axisUnit.y * d * (1f - c),
            v.z * c + cz * s + axisUnit.z * d * (1f - c)
        )
    }

    fun orbitByScreenDelta(dxPx: Float, dyPx: Float) {
        val step = 0.0065f * sensitivity
        yawRad = ViewCubeMath.wrapAnglePi(yawRad - dxPx * step)
        pitchRad = (pitchRad + dyPx * step).coerceIn(ViewCubeMath.BOTTOM_PITCH_RAD, ViewCubeMath.TOP_PITCH_RAD)
    }

    fun orbitAroundPivot(dxPx: Float, dyPx: Float, pivot: Float3) {
        val step = 0.0065f * sensitivity
        val dYaw = -dxPx * step
        val nextPitch = (pitchRad + dyPx * step).coerceIn(ViewCubeMath.BOTTOM_PITCH_RAD, ViewCubeMath.TOP_PITCH_RAD)
        val dPitch = nextPitch - pitchRad

        val eye = currentEye()
        val pe = eye - pivot
        val pt = target - pivot

        val cosY = cos(dYaw)
        val sinY = sin(dYaw)
        val peYaw = Float3(
            pe.x * cosY + pe.z * sinY,
            pe.y,
            -pe.x * sinY + pe.z * cosY
        )
        val ptYaw = Float3(
            pt.x * cosY + pt.z * sinY,
            pt.y,
            -pt.x * sinY + pt.z * cosY
        )

        val newYaw = ViewCubeMath.wrapAnglePi(yawRad + dYaw)
        val rightAxis = Float3(cos(newYaw), 0f, -sin(newYaw))
        val peFinal = rotateAroundAxis(peYaw, rightAxis, -dPitch)
        val ptFinal = rotateAroundAxis(ptYaw, rightAxis, -dPitch)

        val newEye = pivot + peFinal
        val newTarget = pivot + ptFinal
        val offset = newEye - newTarget
        target = newTarget
        distance = sqrt(offset.x * offset.x + offset.y * offset.y + offset.z * offset.z)
            .coerceIn(minDist, maxDist)
        yawRad = newYaw
        pitchRad = nextPitch
    }

    fun zoomByScaleFactor(factor: Float) {
        if (factor > 0.01f) {
            distance = (distance / factor).coerceIn(minDist, maxDist)
        }
    }

    override fun setViewport(width: Int, height: Int) {
        viewportW = width.coerceAtLeast(1)
        viewportH = height.coerceAtLeast(1)
    }

    override fun getTransform(): Mat4 {
        val b = basis()
        return lookAt(currentEye(), target, Float3(b.up.x, b.up.y, b.up.z))
    }

    override fun grabBegin(x: Int, y: Int, strafe: Boolean) = Unit

    override fun grabUpdate(x: Int, y: Int) = Unit

    override fun grabEnd() = Unit

    override fun scrollBegin(x: Int, y: Int, scrollDelta: Float) = Unit

    override fun scrollUpdate(x: Int, y: Int, scrollDelta: Float, prevScrollDelta: Float) = Unit

    override fun scrollEnd() = Unit

    override fun update(deltaTime: Float) = Unit
}

internal fun applyCameraProjectionFov(
    cameraManipulator: WoodCraftCameraManipulator,
    cameraNode: CameraNode,
    fovDeg: Double,
    vpW: Int,
    vpH: Int,
    ortho2d: Boolean
) {
    if (vpW <= 10 || vpH <= 10) return
    val aspect = vpW.toDouble() / vpH.toDouble()
    runCatching {
        if (ortho2d) {
            val halfH = (cameraManipulator.distance.toDouble() * tan(Math.toRadians(fovDeg.coerceIn(2.0, 60.0) * 0.5)))
                .coerceIn(0.08, 120.0)
            val halfW = halfH * aspect
            cameraManipulator.orthoHalfHeightM = halfH.toFloat()
            cameraNode.camera.setProjection(
                Camera.Projection.ORTHO,
                -halfW,
                halfW,
                -halfH,
                halfH,
                0.03,
                300.0
            )
        } else {
            cameraManipulator.orthoHalfHeightM = 0f
            cameraNode.setProjection(
                fovDeg,
                aspect,
                0.03,
                300.0,
                Camera.Fov.VERTICAL
            )
        }
    }
}

internal fun computeViewportProductBoundsM(
    partBindings: List<PartNodeBinding>,
    actualBoundsMm: Pair<Vector3Mm, FreeDesignEngine.BoundingBoxMm>?,
    framingMaxDimM: Float,
    centerTarget: Float3
): Pair<Float3, Float3> {
    if (partBindings.isNotEmpty()) {
        var minX = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        var minZ = Float.POSITIVE_INFINITY
        var maxZ = Float.NEGATIVE_INFINITY
        for (b in partBindings) {
            val ax = FreeDesignEngine.rotateVecByQuat(b.totalQuat, b.boxW * 0.5, 0.0, 0.0)
            val ay = FreeDesignEngine.rotateVecByQuat(b.totalQuat, 0.0, b.boxH * 0.5, 0.0)
            val az = FreeDesignEngine.rotateVecByQuat(b.totalQuat, 0.0, 0.0, b.boxD * 0.5)
            val ex = (abs(ax.x) + abs(ay.x) + abs(az.x)).toFloat()
            val ey = (abs(ax.y) + abs(ay.y) + abs(az.y)).toFloat()
            val ez = (abs(ax.z) + abs(ay.z) + abs(az.z)).toFloat()
            minX = min(minX, b.worldX - ex)
            maxX = max(maxX, b.worldX + ex)
            minY = min(minY, b.worldY - ey)
            maxY = max(maxY, b.worldY + ey)
            minZ = min(minZ, b.worldZ - ez)
            maxZ = max(maxZ, b.worldZ + ez)
        }
        if (minX.isFinite() && maxX.isFinite() && minY.isFinite() && maxY.isFinite() && minZ.isFinite() && maxZ.isFinite()) {
            val c = Float3((minX + maxX) * 0.5f, (minY + maxY) * 0.5f, (minZ + maxZ) * 0.5f)
            val h = Float3(
                ((maxX - minX) * 0.5f).coerceAtLeast(0.08f),
                ((maxY - minY) * 0.5f).coerceAtLeast(0.08f),
                ((maxZ - minZ) * 0.5f).coerceAtLeast(0.08f)
            )
            return c to h
        }
    }
    return if (actualBoundsMm != null) {
        val (c, d) = actualBoundsMm
        Float3((c.x / 1000.0).toFloat(), (c.y / 1000.0).toFloat(), (c.z / 1000.0).toFloat()) to
            Float3(
                (d.widthX / 2000.0).toFloat().coerceAtLeast(0.08f),
                (d.heightY / 2000.0).toFloat().coerceAtLeast(0.08f),
                (d.depthZ / 2000.0).toFloat().coerceAtLeast(0.08f)
            )
    } else {
        val h = (framingMaxDimM * 0.5f).coerceAtLeast(0.14f)
        centerTarget to Float3(h, h, h)
    }
}

internal fun computeViewportFitDistance(
    cameraManipulator: WoodCraftCameraManipulator,
    pose: ViewCubeCameraPose,
    halfExtents: Float3,
    fovDeg: Double,
    isOrtho2d: Boolean,
    vpWidth: Int,
    vpHeight: Int,
    fillFraction: Float = 0.68f
): Float {
    val basis = ViewCubeMath.computeCameraBasis(pose.yawRad, pose.pitchRad, pose.rollRad)
    val projHalfW = abs(basis.right.x) * halfExtents.x + abs(basis.right.y) * halfExtents.y + abs(basis.right.z) * halfExtents.z
    val projHalfH = abs(basis.up.x) * halfExtents.x + abs(basis.up.y) * halfExtents.y + abs(basis.up.z) * halfExtents.z
    val projHalfD = abs(basis.forwardToEye.x) * halfExtents.x + abs(basis.forwardToEye.y) * halfExtents.y + abs(basis.forwardToEye.z) * halfExtents.z
    val vpW = vpWidth.toFloat()
    val vpH = vpHeight.toFloat()
    val aspect = if (vpW > 10f && vpH > 10f) (vpW / vpH).coerceIn(0.35f, 3.0f) else 1.0f
    val tanHalfV = tan(Math.toRadians(fovDeg.coerceIn(2.0, 90.0) * 0.5)).toFloat().coerceAtLeast(1e-3f)
    val tanHalfH = tanHalfV * aspect
    val fill = fillFraction.coerceIn(0.35f, 0.90f)
    val rawDist = if (isOrtho2d) {
        val neededHalfH = max(projHalfH / fill, projHalfW / (aspect * fill))
        neededHalfH / tanHalfV
    } else {
        val distV = projHalfH / (tanHalfV * fill) + projHalfD
        val distH = projHalfW / (tanHalfH * fill) + projHalfD
        max(distV, distH)
    }
    val maxAllowed = max(cameraManipulator.maxDist, rawDist * 1.25f)
    cameraManipulator.maxDist = maxAllowed
    return rawDist.coerceIn(0.28f, maxAllowed)
}

internal fun computeViewportConstantGizmoArmM(
    cameraManipulator: WoodCraftCameraManipulator,
    gizmoOrigin: Float3,
    vpW: Int,
    vpH: Int,
    sizeScale: Float,
    targetFraction: Float = 0.29f,
    fovDeg: Double
): Float {
    val h = vpH.coerceAtLeast(1).toFloat()
    val w = vpW.coerceAtLeast(1).toFloat()
    val refScreenPx = min(w, h)
    val orthoHalfH = cameraManipulator.orthoHalfHeightM
    val visibleSpanAtRefM = if (orthoHalfH > 0f) {
        (2f * orthoHalfH) * (refScreenPx / h)
    } else {
        val eye = cameraManipulator.eyeWorldPos()
        val b = cameraManipulator.basis()
        val fwdX = -b.forwardToEye.x
        val fwdY = -b.forwardToEye.y
        val fwdZ = -b.forwardToEye.z
        val depthM = (
            (gizmoOrigin.x - eye.x) * fwdX +
                (gizmoOrigin.y - eye.y) * fwdY +
                (gizmoOrigin.z - eye.z) * fwdZ
            ).coerceAtLeast(0.05f)
        val halfTanV = tan(Math.toRadians(fovDeg.coerceIn(2.0, 90.0) * 0.5))
            .toFloat()
            .coerceAtLeast(1e-3f)
        (2f * depthM * halfTanV) * (refScreenPx / h)
    }
    return (visibleSpanAtRefM * targetFraction * sizeScale).coerceIn(0.004f, 150f)
}

internal fun poseForCameraPreset(preset: CameraPreset): ViewCubeCameraPose = when (preset) {
    CameraPreset.ISOMETRIC -> ViewCubeCameraPose(ViewCubeMath.HOME_YAW_RAD, ViewCubeMath.HOME_PITCH_RAD, 0f)
    CameraPreset.PERSPECTIVE -> ViewCubeCameraPose(0.72f, 0.24f, 0f)
    CameraPreset.TOP -> ViewCubeCameraPose(0f, ViewCubeMath.TOP_PITCH_RAD, 0f)
    CameraPreset.LEFT -> ViewCubeCameraPose((-PI / 2.0).toFloat(), 0f, 0f)
    CameraPreset.RIGHT -> ViewCubeCameraPose((PI / 2.0).toFloat(), 0f, 0f)
    CameraPreset.BOTTOM -> ViewCubeCameraPose(0f, ViewCubeMath.BOTTOM_PITCH_RAD, 0f)
    CameraPreset.FRONT -> ViewCubeCameraPose(0f, 0f, 0f)
    CameraPreset.BACK -> ViewCubeCameraPose(PI.toFloat(), 0f, 0f)
}
