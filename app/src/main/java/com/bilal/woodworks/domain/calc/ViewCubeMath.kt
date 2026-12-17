package com.bilal.woodworks.domain.calc

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class ViewCubeVec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: ViewCubeVec3) = ViewCubeVec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: ViewCubeVec3) = ViewCubeVec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = ViewCubeVec3(x * s, y * s, z * s)

    fun dot(o: ViewCubeVec3): Float = x * o.x + y * o.y + z * o.z

    fun cross(o: ViewCubeVec3): ViewCubeVec3 = ViewCubeVec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x
    )

    fun normalized(): ViewCubeVec3 {
        val len = sqrt(x * x + y * y + z * z)
        return if (len > 1e-6f) ViewCubeVec3(x / len, y / len, z / len) else this
    }
}

data class ViewCubeVec2(val x: Float, val y: Float)

enum class ViewCubeFace(
    val normal: ViewCubeVec3,
    val uAxis: ViewCubeVec3,
    val vAxis: ViewCubeVec3
) {
    FRONT(
        normal = ViewCubeVec3(0f, 0f, 1f),
        uAxis = ViewCubeVec3(1f, 0f, 0f),
        vAxis = ViewCubeVec3(0f, 1f, 0f)
    ),
    BACK(
        normal = ViewCubeVec3(0f, 0f, -1f),
        uAxis = ViewCubeVec3(-1f, 0f, 0f),
        vAxis = ViewCubeVec3(0f, 1f, 0f)
    ),
    RIGHT(
        normal = ViewCubeVec3(1f, 0f, 0f),
        uAxis = ViewCubeVec3(0f, 0f, -1f),
        vAxis = ViewCubeVec3(0f, 1f, 0f)
    ),
    LEFT(
        normal = ViewCubeVec3(-1f, 0f, 0f),
        uAxis = ViewCubeVec3(0f, 0f, 1f),
        vAxis = ViewCubeVec3(0f, 1f, 0f)
    ),
    TOP(
        normal = ViewCubeVec3(0f, 1f, 0f),
        uAxis = ViewCubeVec3(1f, 0f, 0f),
        vAxis = ViewCubeVec3(0f, 0f, -1f)
    ),
    BOTTOM(
        normal = ViewCubeVec3(0f, -1f, 0f),
        uAxis = ViewCubeVec3(1f, 0f, 0f),
        vAxis = ViewCubeVec3(0f, 0f, 1f)
    )
}

enum class ViewCubeStepArrow {
    UP,
    DOWN,
    LEFT,
    RIGHT
}

data class ViewCubeCameraPose(
    val yawRad: Float,
    val pitchRad: Float,
    val rollRad: Float
)

data class ViewCubeBasis(
    val right: ViewCubeVec3,
    val up: ViewCubeVec3,
    val forwardToEye: ViewCubeVec3
)

data class ViewCubeHotspot(
    val hx: Int,
    val hy: Int,
    val hz: Int
) {
    val nonZeroCount: Int get() = abs(hx) + abs(hy) + abs(hz)
    val isFace: Boolean get() = nonZeroCount == 1
    val isEdge: Boolean get() = nonZeroCount == 2
    val isCorner: Boolean get() = nonZeroCount == 3

    fun matchedFace(): ViewCubeFace? = when {
        hx == 0 && hy == 1 && hz == 0 -> ViewCubeFace.TOP
        hx == 0 && hy == -1 && hz == 0 -> ViewCubeFace.BOTTOM
        hx == 0 && hy == 0 && hz == 1 -> ViewCubeFace.FRONT
        hx == 0 && hy == 0 && hz == -1 -> ViewCubeFace.BACK
        hx == -1 && hy == 0 && hz == 0 -> ViewCubeFace.LEFT
        hx == 1 && hy == 0 && hz == 0 -> ViewCubeFace.RIGHT
        else -> null
    }
}

data class ProjectedViewCubeFace(
    val face: ViewCubeFace,
    val cornersPx: List<ViewCubeVec2>, // TL, TR, BR, BL in face UV
    val innerCornersPx: List<ViewCubeVec2>,
    val centerPx: ViewCubeVec2,
    val uTipPx: ViewCubeVec2, // center + uAxis * 0.5f
    val vTipPx: ViewCubeVec2, // center - vAxis * 0.5f (screen Y-down direction for label)
    val centerDepth: Float,
    val facingCos: Float
)

data class ViewCubeCompassPoint(
    val label: String,
    val posPx: ViewCubeVec2,
    val depth: Float
)

/**
 * Pure Kotlin geometric engine for the 3D ViewCube HUD:
 * - Synchronizes projection strictly with WoodCraftCameraManipulator's (yaw, pitch, roll)
 * - Projects beveled 6 faces & N/E/S/W compass ring
 * - Hit-tests 26 hotspots (6 faces + 12 edge chamfers + 8 corners)
 * - Computes adjacent-face 90-degree step arrows and 90-degree roll steps
 */
object ViewCubeMath {

    const val HOME_YAW_RAD = 0.65f
    const val HOME_PITCH_RAD = 0.34f
    const val HOME_ROLL_RAD = 0f

    // Just shy of PI/2 avoids zeroing horizontal projections while looking top-down/bottom-up
    const val TOP_PITCH_RAD = 1.568f
    const val BOTTOM_PITCH_RAD = -1.568f

    private const val CUBE_PERSP_CAM_DIST = 5.4f
    private const val FACE_INNER_HALF = 0.295f
    private const val FACE_VISIBILITY_COS = 0.04f

    fun wrapAnglePi(angleRad: Float): Float {
        var a = angleRad
        val twoPi = (2.0 * PI).toFloat()
        val pi = PI.toFloat()
        while (a > pi) a -= twoPi
        while (a <= -pi) a += twoPi
        return a
    }

    fun shortestAngleDelta(fromRad: Float, toRad: Float): Float {
        return wrapAnglePi(toRad - fromRad)
    }

    fun lerpAngle(fromRad: Float, toRad: Float, t: Float): Float {
        return fromRad + shortestAngleDelta(fromRad, toRad) * t
    }

    fun computeCameraBasis(yawRad: Float, pitchRad: Float, rollRad: Float = 0f): ViewCubeBasis {
        val cosP = cos(pitchRad)
        val sinP = sin(pitchRad)
        val cosY = cos(yawRad)
        val sinY = sin(yawRad)

        val forwardToEye = ViewCubeVec3(cosP * sinY, sinP, cosP * cosY).normalized()
        val r0 = ViewCubeVec3(cosY, 0f, -sinY).normalized()
        val u0 = forwardToEye.cross(r0).normalized()

        val cosR = cos(rollRad)
        val sinR = sin(rollRad)
        val right = (r0 * cosR + u0 * sinR).normalized()
        val up = (u0 * cosR - r0 * sinR).normalized()
        return ViewCubeBasis(right = right, up = up, forwardToEye = forwardToEye)
    }

    fun projectPoint(
        point3D: ViewCubeVec3,
        basis: ViewCubeBasis,
        centerPx: ViewCubeVec2,
        scalePx: Float
    ): Pair<ViewCubeVec2, Float> {
        val rx = point3D.dot(basis.right)
        val uy = point3D.dot(basis.up)
        val depth = point3D.dot(basis.forwardToEye)
        val persp = (CUBE_PERSP_CAM_DIST - 0.5f) / (CUBE_PERSP_CAM_DIST - depth).coerceAtLeast(1.0f)
        val sx = centerPx.x + rx * scalePx * persp
        val sy = centerPx.y - uy * scalePx * persp
        return ViewCubeVec2(sx, sy) to depth
    }

    fun projectVisibleFaces(
        pose: ViewCubeCameraPose,
        centerPx: ViewCubeVec2,
        cubeSizePx: Float
    ): List<ProjectedViewCubeFace> {
        val basis = computeCameraBasis(pose.yawRad, pose.pitchRad, pose.rollRad)
        val scalePx = cubeSizePx * 0.72f
        val list = ArrayList<ProjectedViewCubeFace>(6)

        for (face in ViewCubeFace.entries) {
            val facingCos = face.normal.dot(basis.forwardToEye)
            if (facingCos <= FACE_VISIBILITY_COS) continue

            val c3 = face.normal * 0.5f
            val uHalf = face.uAxis * 0.5f
            val vHalf = face.vAxis * 0.5f
            val uInner = face.uAxis * FACE_INNER_HALF
            val vInner = face.vAxis * FACE_INNER_HALF

            val outer3D = listOf(
                c3 - uHalf + vHalf,
                c3 + uHalf + vHalf,
                c3 + uHalf - vHalf,
                c3 - uHalf - vHalf
            )
            val inner3D = listOf(
                c3 - uInner + vInner,
                c3 + uInner + vInner,
                c3 + uInner - vInner,
                c3 - uInner - vInner
            )

            val cornersPx = outer3D.map { projectPoint(it, basis, centerPx, scalePx).first }
            val innerPx = inner3D.map { projectPoint(it, basis, centerPx, scalePx).first }
            val (centerProjected, centerDepth) = projectPoint(c3, basis, centerPx, scalePx)
            val uTip = projectPoint(c3 + face.uAxis * 0.5f, basis, centerPx, scalePx).first
            // Screen Y points down along -face.vAxis when upright
            val vTip = projectPoint(c3 - face.vAxis * 0.5f, basis, centerPx, scalePx).first

            list.add(
                ProjectedViewCubeFace(
                    face = face,
                    cornersPx = cornersPx,
                    innerCornersPx = innerPx,
                    centerPx = centerProjected,
                    uTipPx = uTip,
                    vTipPx = vTip,
                    centerDepth = centerDepth,
                    facingCos = facingCos
                )
            )
        }
        // Painter sort: farthest first
        list.sortBy { it.centerDepth }
        return list
    }

    fun projectCompassPoints(
        pose: ViewCubeCameraPose,
        centerPx: ViewCubeVec2,
        ringRadius3D: Float = 0.86f,
        cubeSizePx: Float
    ): List<ViewCubeCompassPoint> {
        val basis = computeCameraBasis(pose.yawRad, pose.pitchRad, pose.rollRad)
        val scalePx = cubeSizePx * 0.72f
        val yBase = -0.52f
        val cardinals = listOf(
            "N" to ViewCubeVec3(0f, yBase, -ringRadius3D),
            "E" to ViewCubeVec3(ringRadius3D, yBase, 0f),
            "S" to ViewCubeVec3(0f, yBase, ringRadius3D),
            "W" to ViewCubeVec3(-ringRadius3D, yBase, 0f)
        )
        return cardinals.map { (label, p3) ->
            val (pt, depth) = projectPoint(p3, basis, centerPx, scalePx)
            ViewCubeCompassPoint(label = label, posPx = pt, depth = depth)
        }
    }

    /**
     * Hit-tests projected visible faces front-to-back and resolves exact Face / Edge / Corner hotspot.
     */
    fun hitTestHotspot(
        tapPx: ViewCubeVec2,
        pose: ViewCubeCameraPose,
        centerPx: ViewCubeVec2,
        cubeSizePx: Float
    ): ViewCubeHotspot? {
        val faces = projectVisibleFaces(pose, centerPx, cubeSizePx)
        // Check nearest face first
        for (i in faces.lastIndex downTo 0) {
            val proj = faces[i]
            val uv = unprojectPointOnQuad(tapPx, proj.cornersPx) ?: continue
            val u = uv.x
            val v = uv.y
            val sx = if (u < -FACE_INNER_HALF) -1 else if (u > FACE_INNER_HALF) 1 else 0
            val sy = if (v < -FACE_INNER_HALF) -1 else if (v > FACE_INNER_HALF) 1 else 0
            val vec = proj.face.normal + proj.face.uAxis * sx.toFloat() + proj.face.vAxis * sy.toFloat()
            val hx = vec.x.roundToInt().coerceIn(-1, 1)
            val hy = vec.y.roundToInt().coerceIn(-1, 1)
            val hz = vec.z.roundToInt().coerceIn(-1, 1)
            if (hx != 0 || hy != 0 || hz != 0) {
                return ViewCubeHotspot(hx, hy, hz)
            }
        }
        return null
    }

    private fun unprojectPointOnQuad(
        p: ViewCubeVec2,
        cornersPx: List<ViewCubeVec2>
    ): ViewCubeVec2? {
        if (cornersPx.size < 4) return null
        val p0 = cornersPx[0] // (-0.5, +0.5)
        val p1 = cornersPx[1] // (+0.5, +0.5)
        val p2 = cornersPx[2] // (+0.5, -0.5)
        val p3 = cornersPx[3] // (-0.5, -0.5)

        barycentricInTriangle(p, p0, p1, p2)?.let { (w0, w1, w2) ->
            return ViewCubeVec2(
                x = w0 * -0.5f + w1 * 0.5f + w2 * 0.5f,
                y = w0 * 0.5f + w1 * 0.5f + w2 * -0.5f
            )
        }
        barycentricInTriangle(p, p0, p2, p3)?.let { (w0, w2, w3) ->
            return ViewCubeVec2(
                x = w0 * -0.5f + w2 * 0.5f + w3 * -0.5f,
                y = w0 * 0.5f + w2 * -0.5f + w3 * -0.5f
            )
        }
        return null
    }

    private fun barycentricInTriangle(
        p: ViewCubeVec2,
        a: ViewCubeVec2,
        b: ViewCubeVec2,
        c: ViewCubeVec2
    ): Triple<Float, Float, Float>? {
        val v0x = c.x - a.x
        val v0y = c.y - a.y
        val v1x = b.x - a.x
        val v1y = b.y - a.y
        val v2x = p.x - a.x
        val v2y = p.y - a.y

        val dot00 = v0x * v0x + v0y * v0y
        val dot01 = v0x * v1x + v0y * v1y
        val dot02 = v0x * v2x + v0y * v2y
        val dot11 = v1x * v1x + v1y * v1y
        val dot12 = v1x * v2x + v1y * v2y

        val denom = dot00 * dot11 - dot01 * dot01
        if (abs(denom) < 1e-4f) return null
        val inv = 1f / denom
        val u = (dot11 * dot02 - dot01 * dot12) * inv
        val v = (dot00 * dot12 - dot01 * dot02) * inv
        val eps = -0.02f
        if (u >= eps && v >= eps && (u + v) <= 1.02f) {
            val wC = u.coerceIn(0f, 1f)
            val wB = v.coerceIn(0f, 1f)
            val wA = (1f - wC - wB).coerceIn(0f, 1f)
            return Triple(wA, wB, wC)
        }
        return null
    }

    /**
     * Converts any clicked cube Face / Edge / Corner hotspot into a target camera pose.
     * Preserves natural upright roll=0 except preserving snapped TOP/BOTTOM cardinal orientation when applicable.
     */
    fun poseForHotspot(hotspot: ViewCubeHotspot): ViewCubeCameraPose {
        val face = hotspot.matchedFace()
        if (face != null) {
            return poseForFace(face)
        }
        val yaw = if (hotspot.hx == 0 && hotspot.hz == 0) {
            0f
        } else {
            atan2(hotspot.hx.toFloat(), hotspot.hz.toFloat())
        }
        val pitch = when {
            hotspot.hy == 0 -> 0f
            hotspot.isEdge -> hotspot.hy * (PI / 4.0).toFloat()
            else -> hotspot.hy * 0.61548f // true isometric corner (~35.26 deg)
        }
        return ViewCubeCameraPose(yawRad = yaw, pitchRad = pitch, rollRad = 0f)
    }

    fun poseForFace(face: ViewCubeFace, yawRadOverride: Float = 0f): ViewCubeCameraPose = when (face) {
        ViewCubeFace.FRONT -> ViewCubeCameraPose(0f, 0f, 0f)
        ViewCubeFace.BACK -> ViewCubeCameraPose(PI.toFloat(), 0f, 0f)
        ViewCubeFace.LEFT -> ViewCubeCameraPose((-PI / 2.0).toFloat(), 0f, 0f)
        ViewCubeFace.RIGHT -> ViewCubeCameraPose((PI / 2.0).toFloat(), 0f, 0f)
        ViewCubeFace.TOP -> ViewCubeCameraPose(wrapAnglePi(yawRadOverride), TOP_PITCH_RAD, 0f)
        ViewCubeFace.BOTTOM -> ViewCubeCameraPose(wrapAnglePi(yawRadOverride), BOTTOM_PITCH_RAD, 0f)
    }

    /**
     * Returns the aligned orthographic face when camera forward vector is within ~9 deg of a face normal.
     */
    fun detectAlignedFace(pose: ViewCubeCameraPose): ViewCubeFace? {
        val basis = computeCameraBasis(pose.yawRad, pose.pitchRad, pose.rollRad)
        var bestFace: ViewCubeFace? = null
        var bestDot = 0.985f
        for (face in ViewCubeFace.entries) {
            val d = face.normal.dot(basis.forwardToEye)
            if (d >= bestDot) {
                bestDot = d
                bestFace = face
            }
        }
        return bestFace
    }

    /**
     * Steps 90 degrees to the adjacent face in screen space relative to current ortho orientation.
     * - Side -> Side keeps upright carpentry orientation (roll = 0).
     * - Side -> Top/Bottom orients Top/Bottom smoothly with the originating side edge facing bottom/top.
     * - Top/Bottom -> Side stands upright (roll = 0) facing that side.
     */
    fun stepAdjacentFace(currentPose: ViewCubeCameraPose, arrow: ViewCubeStepArrow): ViewCubeCameraPose {
        val basis = computeCameraBasis(currentPose.yawRad, currentPose.pitchRad, currentPose.rollRad)
        val desiredDir = when (arrow) {
            ViewCubeStepArrow.RIGHT -> basis.right
            ViewCubeStepArrow.LEFT -> basis.right * -1f
            ViewCubeStepArrow.UP -> basis.up
            ViewCubeStepArrow.DOWN -> basis.up * -1f
        }
        val targetFace = ViewCubeFace.entries.maxByOrNull { it.normal.dot(desiredDir) } ?: ViewCubeFace.FRONT
        val currentFace = detectAlignedFace(currentPose)

        return when (targetFace) {
            ViewCubeFace.TOP -> {
                // Keep the face we came from at the bottom (screen -up => -desiredTopUp)
                // If coming from BACK, TOP's upHint should point toward FRONT; generalize using atan2 of originating normal:
                val nextUp3D = (basis.forwardToEye * -1f) // coming from side face: face becomes bottom, opposite becomes top
                val topYaw = if (currentFace == ViewCubeFace.TOP || currentFace == ViewCubeFace.BOTTOM) {
                    currentPose.yawRad
                } else {
                    // For TOP at (yaw, TOP_PITCH, roll=0): up = (-sinY, 0, -cosY).
                    // Set (-sinY, 0, -cosY) == nextUp3D => sinY = -nextUp3D.x, cosY = -nextUp3D.z => atan2(-nextUp3D.x, -nextUp3D.z)
                    atan2(-nextUp3D.x, -nextUp3D.z)
                }
                ViewCubeCameraPose(yawRad = wrapAnglePi(topYaw), pitchRad = TOP_PITCH_RAD, rollRad = 0f)
            }
            ViewCubeFace.BOTTOM -> {
                val nextUp3D = basis.forwardToEye // originating side edge sits at top of BOTTOM screen
                val botYaw = if (currentFace == ViewCubeFace.TOP || currentFace == ViewCubeFace.BOTTOM) {
                    currentPose.yawRad
                } else {
                    // For BOTTOM at (yaw, BOTTOM_PITCH, roll=0): up = (+sinY, 0, +cosY).
                    atan2(nextUp3D.x, nextUp3D.z)
                }
                ViewCubeCameraPose(yawRad = wrapAnglePi(botYaw), pitchRad = BOTTOM_PITCH_RAD, rollRad = 0f)
            }
            else -> {
                // Any side face stands cleanly upright for woodworking inspection
                poseForFace(targetFace)
            }
        }
    }

    /**
     * Rolls an orthographic view 90 degrees Clockwise (+1) or Counter-Clockwise (-1).
     * When on TOP or BOTTOM, folds roll directly into yaw so subsequent 3D dragging stays horizon-level!
     */
    fun rollOrtho90(currentPose: ViewCubeCameraPose, clockwise: Boolean): ViewCubeCameraPose {
        val aligned = detectAlignedFace(currentPose)
        val delta = (if (clockwise) 1f else -1f) * (PI / 2.0).toFloat()
        return when (aligned) {
            ViewCubeFace.TOP -> {
                // At TOP, increasing yaw turns screen scene + compass CW
                ViewCubeCameraPose(
                    yawRad = wrapAnglePi(currentPose.yawRad + delta),
                    pitchRad = TOP_PITCH_RAD,
                    rollRad = 0f
                )
            }
            ViewCubeFace.BOTTOM -> {
                // At BOTTOM, view normal is -Y so CW screen roll decreases yaw
                ViewCubeCameraPose(
                    yawRad = wrapAnglePi(currentPose.yawRad - delta),
                    pitchRad = BOTTOM_PITCH_RAD,
                    rollRad = 0f
                )
            }
            else -> {
                ViewCubeCameraPose(
                    yawRad = currentPose.yawRad,
                    pitchRad = currentPose.pitchRad,
                    rollRad = wrapAnglePi(currentPose.rollRad + delta)
                )
            }
        }
    }

    fun isHomePose(pose: ViewCubeCameraPose): Boolean {
        val yawDiff = abs(shortestAngleDelta(pose.yawRad, HOME_YAW_RAD))
        val pitchDiff = abs(pose.pitchRad - HOME_PITCH_RAD)
        val rollDiff = abs(wrapAnglePi(pose.rollRad))
        return yawDiff < 0.05f && pitchDiff < 0.05f && rollDiff < 0.05f
    }

    fun hitDistancePx(a: ViewCubeVec2, b: ViewCubeVec2): Float = hypot(a.x - b.x, a.y - b.y)
}
