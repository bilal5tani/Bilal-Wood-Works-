package com.bilal.woodworks.domain

import com.bilal.woodworks.domain.calc.ViewCubeCameraPose
import com.bilal.woodworks.domain.calc.ViewCubeFace
import com.bilal.woodworks.domain.calc.ViewCubeHotspot
import com.bilal.woodworks.domain.calc.ViewCubeMath
import com.bilal.woodworks.domain.calc.ViewCubeStepArrow
import com.bilal.woodworks.domain.calc.ViewCubeVec2
import kotlin.math.PI
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ViewCubeMathTest {

    @Test
    fun `detectAlignedFace recognizes all six orthographic face poses`() {
        for (face in ViewCubeFace.entries) {
            val pose = ViewCubeMath.poseForFace(face)
            assertEquals("Expected $face to align", face, ViewCubeMath.detectAlignedFace(pose))
        }
    }

    @Test
    fun `home pose is not ortho-aligned and isHomePose returns true`() {
        val home = ViewCubeCameraPose(
            yawRad = ViewCubeMath.HOME_YAW_RAD,
            pitchRad = ViewCubeMath.HOME_PITCH_RAD,
            rollRad = ViewCubeMath.HOME_ROLL_RAD
        )
        assertTrue(ViewCubeMath.isHomePose(home))
        assertNull(ViewCubeMath.detectAlignedFace(home))
    }

    @Test
    fun `isometric home view projects TOP FRONT RIGHT faces and hit-tests center of FRONT`() {
        val home = ViewCubeCameraPose(0.65f, 0.34f, 0f)
        val center = ViewCubeVec2(100f, 100f)
        val cubeSize = 100f
        val faces = ViewCubeMath.projectVisibleFaces(home, center, cubeSize)

        val visibleTypes = faces.map { it.face }.toSet()
        assertEquals(setOf(ViewCubeFace.TOP, ViewCubeFace.FRONT, ViewCubeFace.RIGHT), visibleTypes)

        val frontProj = faces.first { it.face == ViewCubeFace.FRONT }
        val hit = ViewCubeMath.hitTestHotspot(frontProj.centerPx, home, center, cubeSize)
        assertNotNull(hit)
        assertTrue(hit!!.isFace)
        assertEquals(ViewCubeFace.FRONT, hit.matchedFace())
    }

    @Test
    fun `tapping face center or edge or corner produces valid 26-region hotspots`() {
        val pose = ViewCubeMath.poseForFace(ViewCubeFace.FRONT)
        val center = ViewCubeVec2(100f, 100f)
        val cubeSize = 100f
        val front = ViewCubeMath.projectVisibleFaces(pose, center, cubeSize).single()

        // Inner center -> FRONT face (0,0,1)
        val centerHit = ViewCubeMath.hitTestHotspot(front.centerPx, pose, center, cubeSize)
        assertEquals(ViewCubeHotspot(0, 0, 1), centerHit)

        // Top-right corner inside quad slightly inward from outer vertex -> (+1,+1,+1) corner
        val tl = front.cornersPx[0]
        val tr = front.cornersPx[1]
        val br = front.cornersPx[2]
        val cornerTap = ViewCubeVec2(
            tr.x * 0.88f + front.centerPx.x * 0.12f,
            tr.y * 0.88f + front.centerPx.y * 0.12f
        )
        val cornerHit = ViewCubeMath.hitTestHotspot(cornerTap, pose, center, cubeSize)
        assertEquals(ViewCubeHotspot(1, 1, 1), cornerHit)
        assertTrue(cornerHit!!.isCorner)
        val isoCornerPose = ViewCubeMath.poseForHotspot(cornerHit)
        assertEquals((PI / 4.0).toFloat(), isoCornerPose.yawRad, 0.01f)
        assertTrue(isoCornerPose.pitchRad > 0.5f)

        // Right edge midpoint -> (+1, 0, +1) edge
        val edgeMid = ViewCubeVec2(
            (tr.x + br.x) * 0.5f * 0.90f + front.centerPx.x * 0.10f,
            (tr.y + br.y) * 0.5f * 0.90f + front.centerPx.y * 0.10f
        )
        val edgeHit = ViewCubeMath.hitTestHotspot(edgeMid, pose, center, cubeSize)
        assertEquals(ViewCubeHotspot(1, 0, 1), edgeHit)
        assertTrue(edgeHit!!.isEdge)
    }

    @Test
    fun `adjacent face arrows transition smoothly around cube and keep carpentry side views upright`() {
        val front = ViewCubeMath.poseForFace(ViewCubeFace.FRONT)
        val right = ViewCubeMath.stepAdjacentFace(front, ViewCubeStepArrow.RIGHT)
        assertEquals(ViewCubeFace.RIGHT, ViewCubeMath.detectAlignedFace(right))
        assertEquals(0f, right.rollRad, 1e-4f)

        val back = ViewCubeMath.stepAdjacentFace(right, ViewCubeStepArrow.RIGHT)
        assertEquals(ViewCubeFace.BACK, ViewCubeMath.detectAlignedFace(back))

        val topFromFront = ViewCubeMath.stepAdjacentFace(front, ViewCubeStepArrow.UP)
        assertEquals(ViewCubeFace.TOP, ViewCubeMath.detectAlignedFace(topFromFront))

        val backFromTop = ViewCubeMath.stepAdjacentFace(topFromFront, ViewCubeStepArrow.UP)
        assertEquals(ViewCubeFace.BACK, ViewCubeMath.detectAlignedFace(backFromTop))
        assertEquals(0f, backFromTop.rollRad, 1e-4f)
    }

    @Test
    fun `rollOrtho90 rotates side faces 90 degrees and folds TOP roll into yaw`() {
        val right = ViewCubeMath.poseForFace(ViewCubeFace.RIGHT)
        val rolledCw = ViewCubeMath.rollOrtho90(right, clockwise = true)
        assertEquals(ViewCubeFace.RIGHT, ViewCubeMath.detectAlignedFace(rolledCw))
        assertEquals((PI / 2.0).toFloat(), rolledCw.rollRad, 1e-4f)

        // When rolled 90 deg CW on RIGHT, UP points toward -X world-left? Wait: UP is -R0 = +Z (FRONT)!
        val stepRightWhenRolled = ViewCubeMath.stepAdjacentFace(rolledCw, ViewCubeStepArrow.RIGHT)
        assertEquals(ViewCubeFace.TOP, ViewCubeMath.detectAlignedFace(stepRightWhenRolled))

        val top = ViewCubeMath.poseForFace(ViewCubeFace.TOP)
        val topRolledCw = ViewCubeMath.rollOrtho90(top, clockwise = true)
        assertEquals(ViewCubeFace.TOP, ViewCubeMath.detectAlignedFace(topRolledCw))
        assertEquals(0f, topRolledCw.rollRad, 1e-4f)
        assertEquals((PI / 2.0).toFloat(), topRolledCw.yawRad, 1e-4f)
    }

    @Test
    fun `shortestAngleDelta wraps across pi boundary`() {
        val nearPosPi = (PI - 0.1).toFloat()
        val nearNegPi = (-PI + 0.1).toFloat()
        val delta = ViewCubeMath.shortestAngleDelta(nearPosPi, nearNegPi)
        assertEquals(0.2f, delta, 0.01f)
        assertTrue(abs(delta) < 0.3f)
    }
}
