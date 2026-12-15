package com.bilal.woodworks.domain

import com.bilal.woodworks.domain.calc.MarqueeFrustum
import com.bilal.woodworks.domain.calc.SpatialBvh
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

class SpatialBvhTest {

    private data class BoxSpec(
        val cx: Float,
        val cy: Float,
        val cz: Float,
        val hx: Float,
        val hy: Float,
        val hz: Float,
        val axX: Float = hx, val axY: Float = 0f, val axZ: Float = 0f,
        val ayX: Float = 0f, val ayY: Float = hy, val ayZ: Float = 0f,
        val azX: Float = 0f, val azY: Float = 0f, val azZ: Float = hz
    )

    private fun buildLookAtPerspectiveVp(
        eyeX: Float, eyeY: Float, eyeZ: Float,
        targetX: Float, targetY: Float, targetZ: Float,
        fovYDeg: Float,
        aspect: Float,
        near: Float,
        far: Float
    ): FloatArray {
        var fx = targetX - eyeX
        var fy = targetY - eyeY
        var fz = targetZ - eyeZ
        val fLen = sqrt(fx * fx + fy * fy + fz * fz)
        fx /= fLen; fy /= fLen; fz /= fLen

        // right = normalize(f x up(0,1,0)) = (-fz, 0, fx)
        var rx = -fz
        var ry = 0f
        var rz = fx
        val rLen = sqrt(rx * rx + rz * rz)
        rx /= rLen; rz /= rLen

        // camUp = r x f
        val ux = ry * fz - rz * fy
        val uy = rz * fx - rx * fz
        val uz = rx * fy - ry * fx

        val view = floatArrayOf(
            rx, ux, -fx, 0f,
            ry, uy, -fy, 0f,
            rz, uz, -fz, 0f,
            -(rx * eyeX + ry * eyeY + rz * eyeZ),
            -(ux * eyeX + uy * eyeY + uz * eyeZ),
            (fx * eyeX + fy * eyeY + fz * eyeZ),
            1f
        )

        val f = 1f / tan((fovYDeg * PI / 180.0) * 0.5).toFloat()
        val nf = 1f / (near - far)
        val proj = floatArrayOf(
            f / aspect, 0f, 0f, 0f,
            0f, f, 0f, 0f,
            0f, 0f, (far + near) * nf, -1f,
            0f, 0f, (2f * far * near) * nf, 0f
        )

        val vp = FloatArray(16)
        for (col in 0 until 4) {
            for (row in 0 until 4) {
                var sum = 0f
                for (k in 0 until 4) {
                    sum += proj[k * 4 + row] * view[col * 4 + k]
                }
                vp[col * 4 + row] = sum
            }
        }
        return vp
    }

    private fun boxOverlapsScreenRect(
        vp: FloatArray,
        vpW: Float,
        vpH: Float,
        l: Float,
        t: Float,
        r: Float,
        b: Float,
        box: BoxSpec
    ): Boolean {
        var minX = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        var any = false
        for (i in 0 until 8) {
            val sx = if ((i and 1) == 0) -1f else 1f
            val sy = if ((i and 2) == 0) -1f else 1f
            val sz = if ((i and 4) == 0) -1f else 1f
            val wx = box.cx + sx * box.axX + sy * box.ayX + sz * box.azX
            val wy = box.cy + sx * box.axY + sy * box.ayY + sz * box.azY
            val wz = box.cz + sx * box.axZ + sy * box.ayZ + sz * box.azZ
            val cw = vp[3] * wx + vp[7] * wy + vp[11] * wz + vp[15]
            if (cw > 1e-4f) {
                val cx = (vp[0] * wx + vp[4] * wy + vp[8] * wz + vp[12]) / cw
                val cy = (vp[1] * wx + vp[5] * wy + vp[9] * wz + vp[13]) / cw
                val px = (cx * 0.5f + 0.5f) * vpW
                val py = (0.5f - cy * 0.5f) * vpH
                any = true
                if (px < minX) minX = px
                if (px > maxX) maxX = px
                if (py < minY) minY = py
                if (py > maxY) maxY = py
            }
        }
        return any && maxX >= l && minX <= r && maxY >= t && minY <= b
    }

    @Test
    fun marqueeQueryMatchesBruteForceAndPrunesOutliers() {
        val boxes = mutableListOf<BoxSpec>()
        for (gx in -4..4) {
            for (gy in 0..4) {
                for (gz in -3..3) {
                    val angle = ((gx + gy + gz) % 4) * (PI / 8.0)
                    val c = cos(angle).toFloat()
                    val s = sin(angle).toFloat()
                    val hx = 0.08f
                    val hy = 0.06f
                    val hz = 0.05f
                    boxes += BoxSpec(
                        cx = gx * 0.5f,
                        cy = gy * 0.45f,
                        cz = gz * 0.5f,
                        hx = hx, hy = hy, hz = hz,
                        axX = hx * c, axY = 0f, axZ = hx * s,
                        ayX = 0f, ayY = hy, ayZ = 0f,
                        azX = -hz * s, azY = 0f, azZ = hz * c
                    )
                }
            }
        }

        val bvh = SpatialBvh(boxes.size)
        boxes.forEachIndexed { idx, box ->
            bvh.setItemObb(
                idx,
                box.cx, box.cy, box.cz,
                box.axX, box.axY, box.axZ,
                box.ayX, box.ayY, box.ayZ,
                box.azX, box.azY, box.azZ
            )
        }
        bvh.build()

        val vpW = 1080f
        val vpH = 1920f
        val vp = buildLookAtPerspectiveVp(
            eyeX = 3.2f, eyeY = 2.1f, eyeZ = 4.4f,
            targetX = 0f, targetY = 0.9f, targetZ = 0f,
            fovYDeg = 50f, aspect = vpW / vpH, near = 0.05f, far = 60f
        )

        val rectL = 320f; val rectT = 680f; val rectR = 760f; val rectB = 1220f
        val frustum = MarqueeFrustum.fromColumnMajorVP(vp, vpW, vpH, rectL, rectT, rectR, rectB)

        val bvhHits = mutableListOf<Int>()
        bvh.queryMarqueeIndices(frustum, bvhHits) { idx ->
            boxOverlapsScreenRect(vp, vpW, vpH, rectL, rectT, rectR, rectB, boxes[idx])
        }

        val expectedHits = boxes.indices.filter { idx ->
            boxOverlapsScreenRect(vp, vpW, vpH, rectL, rectT, rectR, rectB, boxes[idx])
        }.toSet()

        assertTrue("Expected non-empty hits in test scene", expectedHits.isNotEmpty())
        assertTrue("Expected BVH to reject items outside marquee", expectedHits.size < boxes.size)
        assertEquals(expectedHits, bvhHits.toSet())
    }

    @Test
    fun refitUpdatesTreeBoundsAfterPartMovement() {
        val bvh = SpatialBvh(4)
        bvh.setItemObb(0, -1f, 0.5f, 0f, 0.1f, 0f, 0f, 0f, 0.1f, 0f, 0f, 0f, 0.1f)
        bvh.setItemObb(1, 0f, 0.5f, 0f, 0.1f, 0f, 0f, 0f, 0.1f, 0f, 0f, 0f, 0.1f)
        bvh.setItemObb(2, 1f, 0.5f, 0f, 0.1f, 0f, 0f, 0f, 0.1f, 0f, 0f, 0f, 0.1f)
        bvh.setItemObb(3, 2f, 0.5f, 0f, 0.1f, 0f, 0f, 0f, 0.1f, 0f, 0f, 0f, 0.1f)
        bvh.build()

        val vpW = 1000f; val vpH = 1000f
        val vp = buildLookAtPerspectiveVp(
            eyeX = 0f, eyeY = 0.5f, eyeZ = 4f,
            targetX = 0f, targetY = 0.5f, targetZ = 0f,
            fovYDeg = 45f, aspect = 1f, near = 0.05f, far = 40f
        )
        // Center box covering center item (1) only
        val frustum = MarqueeFrustum.fromColumnMajorVP(vp, vpW, vpH, 420f, 420f, 580f, 580f)
        val initialHits = mutableListOf<Int>()
        bvh.queryMarqueeIndices(frustum, initialHits)
        assertEquals(setOf(1), initialHits.toSet())

        // Move item 3 into center and item 1 far off-screen, then refit
        bvh.setItemObb(1, 8f, 0.5f, 0f, 0.1f, 0f, 0f, 0f, 0.1f, 0f, 0f, 0f, 0.1f)
        bvh.setItemObb(3, 0.02f, 0.5f, 0f, 0.1f, 0f, 0f, 0f, 0.1f, 0f, 0f, 0f, 0.1f)
        bvh.refit()

        val refitHits = mutableListOf<Int>()
        bvh.queryMarqueeIndices(frustum, refitHits)
        assertEquals(setOf(3), refitHits.toSet())
    }

    @Test
    fun coincidentCentroidsDoNotOverflowAndRayPickingFindsClosest() {
        val n = 64
        val bvh = SpatialBvh(n)
        for (i in 0 until n) {
            val half = 0.15f + i * 0.01f
            bvh.setItemObb(i, 0f, 0f, -i * 0.05f, half, 0f, 0f, 0f, half, 0f, 0f, 0f, 0.02f)
        }
        bvh.build()

        // Ray along +Z from (0, 0, 2) toward (0, 0, -1): closest plane is i = 0 at z = 0 (dist 1.98)
        val hit = bvh.queryRayFirstHit(0f, 0f, 2f, 0f, 0f, -1f) { idx ->
            val cz = -idx * 0.05f
            SpatialBvh.intersectRayAabb(
                0f, 0f, 2f, 0f, 0f, -1f,
                -0.2f, -0.2f, cz - 0.02f,
                0.2f, 0.2f, cz + 0.02f,
                Float.MAX_VALUE
            )
        }
        assertEquals(0, hit)

        val miss = bvh.queryRayFirstHit(10f, 10f, 2f, 0f, 0f, -1f) { 1f }
        assertNull(miss)
    }

    @Test
    fun largeSceneBvhBuildAndQueryCompletesQuickly() {
        val count = 2000
        val bvh = SpatialBvh(count)
        for (i in 0 until count) {
            val x = ((i % 20) - 10) * 0.35f
            val y = (((i / 20) % 10)) * 0.35f
            val z = ((i / 200) - 5) * 0.35f
            bvh.setItemObb(i, x, y, z, 0.1f, 0f, 0f, 0f, 0.1f, 0f, 0f, 0f, 0.1f)
        }
        bvh.build()
        val vp = buildLookAtPerspectiveVp(0f, 2f, 8f, 0f, 1.5f, 0f, 50f, 0.6f, 0.05f, 60f)
        val frustum = MarqueeFrustum.fromColumnMajorVP(vp, 1080f, 1800f, 400f, 700f, 680f, 1100f)
        val hits = ArrayList<Int>(128)
        bvh.queryMarqueeIndices(frustum, hits)
        assertTrue(hits.isNotEmpty())
        assertTrue(abs(hits.size) < count)
    }
}
