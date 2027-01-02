package com.bilal.woodworks.ui.components.viewport

import dev.romainguy.kotlin.math.Float3
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SnapshotFrameMathTest {

    @Test
    fun frameRect_respectsAllAspectRatiosAndInsets() {
        val vpW = 1080f
        val vpH = 2200f
        val insetTop = 200f
        val insetBottom = 600f
        val insetSide = 32f

        val r43 = computeSnapshotFrameRect(vpW, vpH, SnapshotAspectRatio.RATIO_4_3, insetTop, insetBottom, insetSide)
        assertEquals(4f / 3f, r43.width / r43.height, 0.01f)
        assertTrue(r43.top >= insetTop - 0.1f && r43.bottom <= vpH - insetBottom + 0.1f)
        assertTrue(r43.left >= insetSide - 0.1f && r43.right <= vpW - insetSide + 0.1f)

        val r11 = computeSnapshotFrameRect(vpW, vpH, SnapshotAspectRatio.RATIO_1_1, insetTop, insetBottom, insetSide)
        assertEquals(1f, r11.width / r11.height, 0.01f)

        val r169 = computeSnapshotFrameRect(vpW, vpH, SnapshotAspectRatio.RATIO_16_9, insetTop, insetBottom, insetSide)
        assertEquals(16f / 9f, r169.width / r169.height, 0.01f)

        val r916 = computeSnapshotFrameRect(vpW, vpH, SnapshotAspectRatio.RATIO_9_16, insetTop, insetBottom, insetSide)
        assertEquals(9f / 16f, r916.width / r916.height, 0.01f)

        val rFull = computeSnapshotFrameRect(vpW, vpH, SnapshotAspectRatio.FULL, insetTop, insetBottom, insetSide)
        assertEquals(insetSide, rFull.left, 0.1f)
        assertEquals(insetTop, rFull.top, 0.1f)
        assertEquals(vpW - insetSide, rFull.right, 0.1f)
        assertEquals(vpH - insetBottom, rFull.bottom, 0.1f)
    }

    @Test
    fun frameFit_higherViewfinderShiftsTargetLowerSoProductCentersInFrame() {
        val vpW = 1080f
        val vpH = 2200f
        // Frame sits high in upper portion above bottom dock
        val highFrame = computeSnapshotFrameRect(vpW, vpH, SnapshotAspectRatio.RATIO_4_3, 180f, 700f, 24f)
        assertTrue("Expected viewfinder center above viewport center", highFrame.centerY < vpH * 0.5f)

        val productCenter = Float3(0f, 0.8f, 0f)
        val halfExtents = Float3(0.5f, 0.8f, 0.3f)
        val pose = poseForCameraPreset(com.bilal.woodworks.ui.viewmodel.CameraPreset.FRONT)

        val tightFit = computeSnapshotFrameFit(
            pose = pose,
            productCenterM = productCenter,
            halfExtentsM = halfExtents,
            fovDeg = 8.0,
            isOrtho2d = true,
            vpW = vpW,
            vpH = vpH,
            frameRect = highFrame,
            fillFraction = 0.85f,
            maxDistM = 50f
        )
        val looseFit = computeSnapshotFrameFit(
            pose = pose,
            productCenterM = productCenter,
            halfExtentsM = halfExtents,
            fovDeg = 8.0,
            isOrtho2d = true,
            vpW = vpW,
            vpH = vpH,
            frameRect = highFrame,
            fillFraction = 0.50f,
            maxDistM = 50f
        )
        // Smaller fillFraction means camera pulls further back
        assertTrue("Expected looser fill (${looseFit.distanceM}) > tighter fill (${tightFit.distanceM})", looseFit.distanceM > tightFit.distanceM)
        // Shifting target down lifts the product up into the upper viewfinder
        assertTrue("Expected target Y (${tightFit.targetM.y}) < product center Y (${productCenter.y})", tightFit.targetM.y < productCenter.y)
    }

    @Test
    fun normalizedCrop_clampsInsideUnitRange() {
        val rect = computeSnapshotFrameRect(1080f, 2200f, SnapshotAspectRatio.RATIO_1_1, 180f, 650f, 24f)
        val norm = rect.toNormalized(1080f, 2200f)
        assertTrue(norm.left in 0f..1f && norm.right in 0f..1f && norm.right > norm.left)
        assertTrue(norm.top in 0f..1f && norm.bottom in 0f..1f && norm.bottom > norm.top)
    }
}
