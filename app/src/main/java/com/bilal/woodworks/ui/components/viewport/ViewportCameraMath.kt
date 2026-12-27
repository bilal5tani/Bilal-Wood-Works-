package com.bilal.woodworks.ui.components.viewport

import io.github.sceneview.node.CameraNode
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

internal fun extractColumnMajorVpMatrix(
    cameraNode: CameraNode,
    outVp: FloatArray
): Boolean {
    return try {
        val vp = cameraNode.cullingProjectionTransform * cameraNode.viewTransform
        val c0 = vp.x
        val c1 = vp.y
        val c2 = vp.z
        val c3 = vp.w
        outVp[0] = c0.x; outVp[1] = c0.y; outVp[2] = c0.z; outVp[3] = c0.w
        outVp[4] = c1.x; outVp[5] = c1.y; outVp[6] = c1.z; outVp[7] = c1.w
        outVp[8] = c2.x; outVp[9] = c2.y; outVp[10] = c2.z; outVp[11] = c2.w
        outVp[12] = c3.x; outVp[13] = c3.y; outVp[14] = c3.z; outVp[15] = c3.w
        outVp[0].isFinite() && outVp[5].isFinite() && outVp[10].isFinite() && outVp[15].isFinite()
    } catch (_: Throwable) {
        false
    }
}

internal fun intersectRayBox(
    ox: Float, oy: Float, oz: Float,
    dx: Float, dy: Float, dz: Float,
    hx: Float, hy: Float, hz: Float
): Float? {
    var tMin = 0.0f
    var tMax = Float.MAX_VALUE

    fun slab(origin: Float, dir: Float, half: Float): Boolean {
        if (abs(dir) < 1e-6f) {
            return origin >= -half && origin <= half
        }
        var t1 = (-half - origin) / dir
        var t2 = (half - origin) / dir
        if (t1 > t2) {
            val tmp = t1
            t1 = t2
            t2 = tmp
        }
        tMin = max(tMin, t1)
        tMax = min(tMax, t2)
        return tMin <= tMax
    }

    if (!slab(ox, dx, hx) || !slab(oy, dy, hy) || !slab(oz, dz, hz)) return null
    return tMin
}
