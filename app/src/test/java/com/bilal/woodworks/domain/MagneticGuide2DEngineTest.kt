package com.bilal.woodworks.domain

import com.bilal.woodworks.domain.calc.MagneticGuide2DEngine
import com.bilal.woodworks.domain.calc.MagneticGuide2DKind
import com.bilal.woodworks.domain.model.BaySplitAxis
import com.bilal.woodworks.domain.model.ComputedBayRect
import com.bilal.woodworks.domain.model.ComputedSplitEdge
import com.bilal.woodworks.domain.units.UnitSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MagneticGuide2DEngineTest {

    private fun verticalEdge(
        id: String,
        xMm: Double,
        y1Mm: Double = 0.0,
        y2Mm: Double = 1000.0,
        parentStartMm: Double = -600.0,
        parentSpanMm: Double = 1200.0
    ) = ComputedSplitEdge(
        splitNodeId = id,
        axis = BaySplitAxis.VERTICAL,
        x1Mm = xMm,
        y1Mm = y1Mm,
        x2Mm = xMm,
        y2Mm = y2Mm,
        parentStartMm = parentStartMm,
        parentSpanMm = parentSpanMm,
        firstSpanMm = (xMm - parentStartMm - 9.0).coerceAtLeast(0.0),
        secondSpanMm = (parentStartMm + parentSpanMm - xMm - 9.0).coerceAtLeast(0.0),
        minRatio = 0.12,
        maxRatio = 0.88
    )

    @Test
    fun splitEdgeSnapsToParentCenterWithEqualSpans() {
        val edge = verticalEdge("s1", xMm = 12.0)
        val result = MagneticGuide2DEngine.computeSplitEdgeSnap(
            draggedEdge = edge,
            rawPosMm = 14.0,
            allEdges = listOf(edge),
            allLeaves = emptyList(),
            frameBoundsLeftMm = -600.0,
            frameBoundsTopMm = 0.0,
            frameBoundsRightMm = 600.0,
            frameBoundsBottomMm = 1000.0,
            thicknessMm = 18.0,
            snapThresholdMm = 20.0,
            unitSystem = UnitSystem.MM
        )
        assertTrue(result.isSnapped)
        assertEquals(0.0, result.snappedValueMm, 0.01)
        assertTrue(result.lines.any { it.kind == MagneticGuide2DKind.CENTER })
        assertEquals(2, result.spans.size)
    }

    @Test
    fun splitEdgeSnapsToRuleOfThirds() {
        val edge = verticalEdge("s1", xMm = -210.0)
        val result = MagneticGuide2DEngine.computeSplitEdgeSnap(
            draggedEdge = edge,
            rawPosMm = -192.0, // 8mm away from -200 (1/3 of 1200 starting at -600)
            allEdges = listOf(edge),
            allLeaves = emptyList(),
            frameBoundsLeftMm = -600.0,
            frameBoundsTopMm = 0.0,
            frameBoundsRightMm = 600.0,
            frameBoundsBottomMm = 1000.0,
            thicknessMm = 18.0,
            snapThresholdMm = 20.0,
            unitSystem = UnitSystem.MM
        )
        assertTrue(result.isSnapped)
        assertEquals(-200.0, result.snappedValueMm, 0.01)
        assertTrue(result.lines.any { it.kind == MagneticGuide2DKind.THIRDS && it.label == "1/3" })
    }

    @Test
    fun splitEdgeSnapsToSiblingDividerAlignment() {
        val topSplit = verticalEdge("top_split", xMm = -120.0, y1Mm = 0.0, y2Mm = 500.0)
        val bottomSplit = verticalEdge("bottom_split", xMm = -108.0, y1Mm = 518.0, y2Mm = 1000.0)
        val result = MagneticGuide2DEngine.computeSplitEdgeSnap(
            draggedEdge = bottomSplit,
            rawPosMm = -108.0, // 12mm away from -120.0 sibling divider
            allEdges = listOf(topSplit, bottomSplit),
            allLeaves = emptyList(),
            frameBoundsLeftMm = -600.0,
            frameBoundsTopMm = 0.0,
            frameBoundsRightMm = 600.0,
            frameBoundsBottomMm = 1000.0,
            thicknessMm = 18.0,
            snapThresholdMm = 20.0,
            unitSystem = UnitSystem.MM
        )
        assertTrue(result.isSnapped)
        assertEquals(-120.0, result.snappedValueMm, 0.01)
        assertTrue(result.lines.any { it.kind == MagneticGuide2DKind.ALIGN_EDGE && it.label == "Align X" })
    }

    @Test
    fun splitEdgeBreaksFreeOutsideThreshold() {
        val edge = verticalEdge("s1", xMm = 65.0)
        val result = MagneticGuide2DEngine.computeSplitEdgeSnap(
            draggedEdge = edge,
            rawPosMm = 65.0,
            allEdges = listOf(edge),
            allLeaves = emptyList(),
            frameBoundsLeftMm = -600.0,
            frameBoundsTopMm = 0.0,
            frameBoundsRightMm = 600.0,
            frameBoundsBottomMm = 1000.0,
            thicknessMm = 18.0,
            snapThresholdMm = 20.0,
            unitSystem = UnitSystem.MM
        )
        assertFalse(result.isSnapped)
        assertEquals(65.0, result.snappedValueMm, 0.01)
        assertTrue(result.lines.isEmpty())
    }

    @Test
    fun splitEdgeSnapsToEqualBayWidthOfReferenceLeaf() {
        val refLeaf = ComputedBayRect(
            id = "ref",
            leftMm = -600.0,
            topMm = 0.0,
            rightMm = -300.0, // 300mm wide
            bottomMm = 482.0
        )
        val bottomEdge = verticalEdge("bottom_split", xMm = -280.0, y1Mm = 500.0, y2Mm = 1000.0)
        // Matching 300mm first span: parentStart(-600) + 300 + halfT(9) = -291mm
        val result = MagneticGuide2DEngine.computeSplitEdgeSnap(
            draggedEdge = bottomEdge,
            rawPosMm = -285.0,
            allEdges = listOf(bottomEdge),
            allLeaves = listOf(refLeaf),
            frameBoundsLeftMm = -600.0,
            frameBoundsTopMm = 0.0,
            frameBoundsRightMm = 600.0,
            frameBoundsBottomMm = 1000.0,
            thicknessMm = 18.0,
            snapThresholdMm = 20.0,
            unitSystem = UnitSystem.MM
        )
        assertTrue(result.isSnapped)
        assertEquals(-291.0, result.snappedValueMm, 0.01)
        assertEquals(2, result.spans.size)
        assertTrue(result.spans.any { it.isReference })
    }

    @Test
    fun overallDimSnapsToSquareAspectAndMetricStep() {
        val squareSnap = MagneticGuide2DEngine.computeOverallDimSnap(
            rawDimMm = 1012.0,
            otherDimMm = 1000.0,
            minDimMm = 350.0,
            maxDimMm = 4800.0,
            isHorizontalDim = true,
            dimLabel = "W",
            otherLabel = "H",
            snapThresholdMm = 24.0,
            unitSystem = UnitSystem.MM
        )
        assertTrue(squareSnap.isSnapped)
        assertEquals(1000.0, squareSnap.snappedValueMm, 0.01)
        assertTrue(squareSnap.lines.all { it.kind == MagneticGuide2DKind.EQUAL_SIDES })

        val stepSnap = MagneticGuide2DEngine.computeOverallDimSnap(
            rawDimMm = 1244.0,
            otherDimMm = 800.0,
            minDimMm = 350.0,
            maxDimMm = 4800.0,
            isHorizontalDim = true,
            dimLabel = "W",
            otherLabel = "H",
            snapThresholdMm = 24.0,
            unitSystem = UnitSystem.MM
        )
        assertTrue(stepSnap.isSnapped)
        assertEquals(1250.0, stepSnap.snappedValueMm, 0.01)
        assertTrue(stepSnap.lines.all { it.kind == MagneticGuide2DKind.STEP_INCREMENT })
    }
}
