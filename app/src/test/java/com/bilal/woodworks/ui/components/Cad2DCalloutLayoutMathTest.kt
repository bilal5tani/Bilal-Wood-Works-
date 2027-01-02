package com.bilal.woodworks.ui.components

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Cad2DCalloutLayoutMathTest {

    @Test
    fun frontViewHidesOccludedInteriorAndBackParts() {
        // Front door fully covers interior shelf and back panel in XY screen space
        val door = ProjectedPart2D(
            id = "door",
            title = "Door",
            dimsText = "600x400x18",
            isSelected = false,
            screenRect = Rect(100f, 100f, 300f, 400f),
            frontDepth = 0.50f,
            backDepth = 0.48f,
            areaScore = 60000f
        )
        val shelf = ProjectedPart2D(
            id = "shelf",
            title = "Interior Shelf",
            dimsText = "560x380x18",
            isSelected = false,
            screenRect = Rect(115f, 240f, 285f, 260f),
            frontDepth = 0.30f,
            backDepth = -0.30f,
            areaScore = 3400f
        )
        val backPanel = ProjectedPart2D(
            id = "back",
            title = "Back Panel",
            dimsText = "600x400x6",
            isSelected = false,
            screenRect = Rect(105f, 105f, 295f, 395f),
            frontDepth = -0.49f,
            backDepth = -0.50f,
            areaScore = 55100f
        )
        val leftSide = ProjectedPart2D(
            id = "left",
            title = "Left Side",
            dimsText = "400x300x18",
            isSelected = false,
            screenRect = Rect(80f, 100f, 100f, 400f),
            frontDepth = 0.48f,
            backDepth = -0.48f,
            areaScore = 6000f
        )

        val visibleIds = Cad2DCalloutLayoutMath.filterVisibleParts(
            listOf(door, shelf, backPanel, leftSide)
        ).map { it.id }.toSet()

        assertTrue("Door should be visible from front", "door" in visibleIds)
        assertTrue("Exposed side panel strip should be visible", "left" in visibleIds)
        assertFalse("Hidden interior shelf behind door should be culled", "shelf" in visibleIds)
        assertFalse("Back panel behind door should be culled", "back" in visibleIds)
    }

    @Test
    fun selectedHiddenPartRemainsVisible() {
        val door = ProjectedPart2D(
            id = "door",
            title = "Door",
            dimsText = "600x400x18",
            isSelected = false,
            screenRect = Rect(100f, 100f, 300f, 400f),
            frontDepth = 0.50f,
            backDepth = 0.48f,
            areaScore = 60000f
        )
        val selectedShelf = ProjectedPart2D(
            id = "shelf",
            title = "Selected Shelf",
            dimsText = "560x380x18",
            isSelected = true,
            screenRect = Rect(115f, 240f, 285f, 260f),
            frontDepth = 0.10f,
            backDepth = -0.10f,
            areaScore = 3400f
        )

        val visibleIds = Cad2DCalloutLayoutMath.filterVisibleParts(
            listOf(door, selectedShelf)
        ).map { it.id }.toSet()

        assertTrue("Explicitly selected part must stay visible", "shelf" in visibleIds)
    }

    @Test
    fun layoutNeverOverlapsProductOrOtherPillsOnWideAndNarrowScreens() {
        val parts = listOf(
            ProjectedPart2D("top", "Top Panel", "1200x400x18", false, Rect(180f, 200f, 520f, 230f), 0.5f, -0.5f, 10200f),
            ProjectedPart2D("bot", "Bottom", "1200x400x18", false, Rect(180f, 470f, 520f, 500f), 0.5f, -0.5f, 10200f),
            ProjectedPart2D("left", "Left Side", "700x400x18", false, Rect(180f, 230f, 205f, 470f), 0.5f, -0.5f, 6000f),
            ProjectedPart2D("right", "Right Side", "700x400x18", false, Rect(495f, 230f, 520f, 470f), 0.5f, -0.5f, 6000f),
            ProjectedPart2D("dl", "Left Door", "680x580x18", false, Rect(205f, 230f, 348f, 470f), 0.52f, 0.50f, 34320f),
            ProjectedPart2D("dr", "Right Door", "680x580x18", false, Rect(352f, 230f, 495f, 470f), 0.52f, 0.50f, 34320f)
        )
        val wideProd = Rect(180f, 200f, 520f, 500f)

        val widePlaced = Cad2DCalloutLayoutMath.layoutAroundProduct(
            visibleParts = parts,
            prodRect = wideProd,
            viewportW = 700f,
            viewportH = 700f,
            topSafePx = 60f,
            bottomSafePx = 60f,
            sidePadPx = 10f,
            outerClearancePx = 36f,
            rowGapPx = 6f,
            colGapPx = 6f
        ) { CalloutPillSize(110f, 34f) }

        assertTrue("Expected all 6 pills placed on wide viewport", widePlaced.size == 6)
        val sidesUsed = widePlaced.map { it.side }.toSet()
        assertTrue("Expected 4 sides used on wide viewport, got $sidesUsed", sidesUsed.size == 4)
        assertNoOverlaps(widePlaced, wideProd)

        // Narrow portrait phone: product occupies most of screen width, side gutters are tight
        val narrowParts = parts.map {
            it.copy(
                screenRect = Rect(
                    left = (it.screenRect.left - 180f) * 0.72f + 58f,
                    top = (it.screenRect.top - 200f) * 0.75f + 270f,
                    right = (it.screenRect.right - 180f) * 0.72f + 58f,
                    bottom = (it.screenRect.bottom - 200f) * 0.75f + 270f
                )
            )
        }
        val narrowProd = Rect(58f, 270f, 303f, 495f)
        val narrowPlaced = Cad2DCalloutLayoutMath.layoutAroundProduct(
            visibleParts = narrowParts,
            prodRect = narrowProd,
            viewportW = 360f,
            viewportH = 780f,
            topSafePx = 70f,
            bottomSafePx = 70f,
            sidePadPx = 8f,
            outerClearancePx = 36f,
            rowGapPx = 6f,
            colGapPx = 6f
        ) { CalloutPillSize(108f, 34f) }

        assertTrue("Expected pills placed cleanly above/below on narrow phone", narrowPlaced.size == 6)
        assertNoOverlaps(narrowPlaced, narrowProd)
    }

    private fun assertNoOverlaps(placed: List<PlacedCallout2D>, prodRect: Rect) {
        for (i in placed.indices) {
            val a = placed[i].badgeRect
            assertFalse("Pill ${placed[i].part.id} overlaps product!", a.overlaps(prodRect))
            for (j in i + 1 until placed.size) {
                val b = placed[j].badgeRect
                assertFalse("Pill ${placed[i].part.id} overlaps ${placed[j].part.id}!", a.overlaps(b))
            }
        }
    }
}
