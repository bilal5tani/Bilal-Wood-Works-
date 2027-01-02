package com.bilal.woodworks.domain

import com.bilal.woodworks.domain.calc.JointRuleEngine
import com.bilal.woodworks.domain.model.JointCatalog
import com.bilal.woodworks.domain.model.JointContactKind
import com.bilal.woodworks.domain.model.JointGroup
import com.bilal.woodworks.domain.model.JointType
import com.bilal.woodworks.domain.model.MaterialCategory
import com.bilal.woodworks.domain.model.PartRole
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.model.WorkshopTool
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Comprehensive unit test suite for all 33 woodworking joints across all 7 groups:
 * At least 3 tests per group (valid, invalid+reason, cut-list/param effect), plus
 * hardware quantity scaling, suggestJoint() + "My Tools" filtering, and legacy migration.
 */
class Joint33CatalogAndRulesTest {

    private fun part(
        id: String,
        role: PartRole,
        category: MaterialCategory = MaterialCategory.SOLID_WOOD,
        lengthMm: Double = 600.0,
        widthMm: Double = 100.0,
        thicknessMm: Double = 25.0
    ) = WoodPart(
        id = id,
        name = id,
        role = role,
        materialId = if (category == MaterialCategory.SHEET) "mdf_18" else "wood_deodar",
        materialCategory = category,
        lengthMm = lengthMm,
        widthMm = widthMm,
        thicknessMm = thicknessMm,
        positionMm = com.bilal.woodworks.domain.model.Vector3Mm(0.0, 0.0, 0.0)
    )

    // ==================== GROUP 1: BASIC (3 tests) ====================

    @Test
    fun basic_dado_validForShelfIntoSide() {
        val shelf = part("shelf", PartRole.SHELF, MaterialCategory.SHEET, thicknessMm = 18.0)
        val side = part("side", PartRole.SIDE, MaterialCategory.SHEET, thicknessMm = 18.0)
        val res = JointRuleEngine.validateJoint(JointType.DADO_HOUSING, shelf, side, JointContactKind.END_TO_FACE, 40.0)
        assertTrue(res.isValid)
    }

    @Test
    fun basic_tongueAndGroove_invalidForEndToFace_withReason() {
        val a = part("a", PartRole.SHELF, MaterialCategory.SOLID_WOOD, thicknessMm = 20.0)
        val b = part("b", PartRole.SIDE, MaterialCategory.SOLID_WOOD, thicknessMm = 20.0)
        val res = JointRuleEngine.validateJoint(JointType.TONGUE_AND_GROOVE, a, b, JointContactKind.END_TO_FACE, 40.0)
        assertFalse(res.isValid)
        assertNotNull(res.reason)
        assertTrue(res.reason!!.contains("Edge-to-Edge", ignoreCase = true))
    }

    @Test
    fun basic_dadoAndTongueGroove_cutListAllowances() {
        val (dadoLen, dadoWid) = JointRuleEngine.computeCutListAllowanceMm(JointType.DADO_HOUSING, 18.0, 300.0, 18.0)
        assertEquals(6.0, dadoLen, 0.2)
        assertEquals(0.0, dadoWid, 0.01)
        val (_, tgWid) = JointRuleEngine.computeCutListAllowanceMm(JointType.TONGUE_AND_GROOVE, 18.0, 150.0, 18.0)
        assertEquals(6.0, tgWid, 0.2)
    }

    // ==================== GROUP 2: CORNER (3 tests) ====================

    @Test
    fun corner_fingerBox_validAtRightAngleCorner() {
        val sideA = part("sideA", PartRole.DRAWER_SIDE, MaterialCategory.SOLID_WOOD, thicknessMm = 16.0)
        val sideB = part("sideB", PartRole.DRAWER_FRONT, MaterialCategory.SOLID_WOOD, thicknessMm = 16.0)
        val res = JointRuleEngine.validateJoint(
            JointType.FINGER_BOX, sideA, sideB,
            contactKind = JointContactKind.CORNER_MITER,
            overlapMm = 80.0,
            isRightAngleCorner = true
        )
        assertTrue(res.isValid)
    }

    @Test
    fun corner_throughDovetail_invalidOnSheetOnly_withReason() {
        val a = part("a", PartRole.SIDE, MaterialCategory.SHEET, thicknessMm = 18.0)
        val b = part("b", PartRole.TOP, MaterialCategory.SHEET, thicknessMm = 18.0)
        val res = JointRuleEngine.validateJoint(
            JointType.THROUGH_DOVETAIL, a, b,
            contactKind = JointContactKind.CORNER_MITER,
            overlapMm = 80.0,
            isRightAngleCorner = true
        )
        assertFalse(res.isValid)
        assertTrue(res.reason!!.contains("Solid Wood", ignoreCase = true))
    }

    @Test
    fun corner_fingerAndDovetail_oddFingerCountAndCutListLength() {
        val finger = JointRuleEngine.computeProportionParams(JointType.FINGER_BOX, 16.0, 120.0, 16.0, 120.0)
        assertTrue("Finger count should be odd", finger.fastenerCount % 2 == 1)
        assertEquals(16.0, finger.cutListExtraLengthMm, 0.2)
        val dt = JointRuleEngine.computeProportionParams(JointType.HALF_BLIND_DOVETAIL, 18.0, 120.0, 20.0, 120.0)
        assertEquals(14.4, dt.cutListExtraLengthMm, 0.3)
    }

    // ==================== GROUP 3: FRAME (3 tests) ====================

    @Test
    fun frame_mortiseTenon_validForLegAndApron() {
        val apron = part("apron", PartRole.APRON_RAIL, MaterialCategory.SOLID_WOOD, thicknessMm = 25.0)
        val leg = part("leg", PartRole.LEG, MaterialCategory.SOLID_WOOD, thicknessMm = 60.0)
        val res = JointRuleEngine.validateJoint(JointType.MORTISE_TENON, apron, leg, JointContactKind.END_TO_FACE, 50.0)
        assertTrue(res.isValid)
    }

    @Test
    fun frame_throughTenon_invalidWhenTooThin_withReason() {
        val thin = part("thin", PartRole.APRON_RAIL, MaterialCategory.SOLID_WOOD, thicknessMm = 6.0)
        val leg = part("leg", PartRole.LEG, MaterialCategory.SOLID_WOOD, thicknessMm = 60.0)
        val res = JointRuleEngine.validateJoint(JointType.THROUGH_TENON, thin, leg, JointContactKind.END_TO_FACE, 40.0)
        assertFalse(res.isValid)
        assertTrue(res.reason!!.contains("thick", ignoreCase = true))
    }

    @Test
    fun frame_throughTenon_addsFullDepthPlus2mm() {
        val p = JointRuleEngine.computeProportionParams(JointType.THROUGH_TENON, 24.0, 90.0, 60.0, 90.0)
        assertEquals(62.0, p.depthMm, 0.1)
        assertEquals(62.0, p.cutListExtraLengthMm, 0.1)
        assertEquals(8.0, p.thicknessMm, 0.2) // 1/3 of 24
        assertEquals(60.0, p.widthMm, 0.2)    // 2/3 of 90
    }

    // ==================== GROUP 4: LOOSE / FASTENERS (3 tests) ====================

    @Test
    fun loose_camLock_validForCarcass() {
        val top = part("top", PartRole.TOP, MaterialCategory.SHEET, thicknessMm = 18.0)
        val side = part("side", PartRole.SIDE, MaterialCategory.SHEET, thicknessMm = 18.0)
        val res = JointRuleEngine.validateJoint(JointType.CAM_LOCK, top, side, JointContactKind.END_TO_FACE, 40.0)
        assertTrue(res.isValid)
    }

    @Test
    fun loose_biscuit_invalidForThinSheet_withReason() {
        val thin = part("thin", PartRole.BACK, MaterialCategory.SHEET, thicknessMm = 4.0)
        val side = part("side", PartRole.SIDE, MaterialCategory.SHEET, thicknessMm = 18.0)
        val res = JointRuleEngine.validateJoint(JointType.BISCUIT, thin, side, JointContactKind.END_TO_FACE, 40.0)
        assertFalse(res.isValid)
        assertNotNull(res.reason)
    }

    @Test
    fun loose_dowelBiscuitPocketHole_proportionParams() {
        val dowel = JointRuleEngine.computeProportionParams(JointType.DOWEL, 18.0, 220.0, 20.0, 220.0)
        assertEquals(8.0, dowel.fastenerSizeMm, 0.01)
        assertTrue(dowel.fastenerCount >= 3)

        val biscuit = JointRuleEngine.computeProportionParams(JointType.BISCUIT, 18.0, 300.0, 18.0, 300.0)
        assertEquals("#10", biscuit.biscuitCode)

        val pocket = JointRuleEngine.computeProportionParams(JointType.POCKET_HOLE, 20.0, 250.0, 20.0, 250.0)
        assertEquals(15.0, pocket.angleDeg, 0.01)
        assertEquals(32.0, pocket.fastenerLengthMm, 0.01)
        assertEquals(4, pocket.fastenerCount) // 2 + ceil(150/100)
    }

    // ==================== GROUP 5: LENGTHENING (3 tests) ====================

    @Test
    fun lengthening_scarf_validEndToEndSolid() {
        val b1 = part("b1", PartRole.APRON_RAIL, MaterialCategory.SOLID_WOOD, thicknessMm = 30.0)
        val b2 = part("b2", PartRole.APRON_RAIL, MaterialCategory.SOLID_WOOD, thicknessMm = 30.0)
        val res = JointRuleEngine.validateJoint(
            JointType.SCARF, b1, b2,
            contactKind = JointContactKind.END_TO_END,
            overlapMm = 40.0,
            isCollinearEndToEnd = true
        )
        assertTrue(res.isValid)
    }

    @Test
    fun lengthening_scarf_invalidWhenNotEndToEnd_withReason() {
        val b1 = part("b1", PartRole.APRON_RAIL, MaterialCategory.SOLID_WOOD, thicknessMm = 30.0)
        val b2 = part("b2", PartRole.LEG, MaterialCategory.SOLID_WOOD, thicknessMm = 60.0)
        val res = JointRuleEngine.validateJoint(JointType.SCARF, b1, b2, JointContactKind.END_TO_FACE, 40.0)
        assertFalse(res.isValid)
        assertTrue(res.reason!!.contains("collinear", ignoreCase = true))
    }

    @Test
    fun lengthening_scarf_uses1to8SlopeOverlapAllowance() {
        val p = JointRuleEngine.computeProportionParams(JointType.SCARF, 25.0, 80.0, 25.0, 80.0)
        assertEquals(200.0, p.depthMm, 0.1) // 8 × 25 mm
        assertEquals(100.0, p.cutListExtraLengthMm, 0.1)
    }

    // ==================== GROUP 6: LOCAL ESSENTIALS - PAKISTAN (4 tests) ====================

    @Test
    fun local_zClip_validOnlyForTableTopToApron() {
        val top = part("top", PartRole.TABLE_TOP, MaterialCategory.SOLID_WOOD, thicknessMm = 30.0)
        val apron = part("apron", PartRole.APRON_RAIL, MaterialCategory.SOLID_WOOD, thicknessMm = 25.0)
        assertTrue(JointRuleEngine.validateJoint(JointType.Z_CLIP, top, apron, JointContactKind.FACE_TO_FACE, 30.0).isValid)
    }

    @Test
    fun local_zClip_invalidForLegAndShelf_withReason() {
        val leg = part("leg", PartRole.LEG, MaterialCategory.SOLID_WOOD, thicknessMm = 60.0)
        val shelf = part("shelf", PartRole.SHELF, MaterialCategory.SOLID_WOOD, thicknessMm = 22.0)
        val res = JointRuleEngine.validateJoint(JointType.Z_CLIP, leg, shelf, JointContactKind.END_TO_FACE, 40.0)
        assertFalse(res.isValid)
        assertTrue(res.reason!!.contains("Table Top", ignoreCase = true))
    }

    @Test
    fun local_nailScrewConfirmatLBracket_hardwareScaling() {
        val nailReq = JointType.NAIL_AND_GLUE.spec.requiredHardware.first()
        assertEquals(5, JointRuleEngine.computeHardwareQuantity(nailReq, JointType.NAIL_AND_GLUE, contactLengthMm = 600.0))

        val screwReq = JointType.SCREW_AND_GLUE.spec.requiredHardware.first()
        val screwParams = JointRuleEngine.computeProportionParams(JointType.SCREW_AND_GLUE, 20.0, 500.0, 20.0, 500.0)
        assertEquals(50.0, screwParams.fastenerLengthMm, 0.1) // 2.5 × 20
        assertEquals(4, JointRuleEngine.computeHardwareQuantity(screwReq, JointType.SCREW_AND_GLUE, contactLengthMm = 500.0))

        val confReq = JointType.CONFIRMAT_SCREW.spec.requiredHardware.first()
        val confParams = JointRuleEngine.computeProportionParams(JointType.CONFIRMAT_SCREW, 18.0, 550.0, 18.0, 550.0)
        assertEquals(7.0, confParams.fastenerSizeMm, 0.01)
        assertEquals(50.0, confParams.fastenerLengthMm, 0.01)
        assertEquals(4, JointRuleEngine.computeHardwareQuantity(confReq, JointType.CONFIRMAT_SCREW, contactLengthMm = 550.0))

        val lReq = JointType.L_BRACKET.spec.requiredHardware.first()
        assertEquals(3, JointRuleEngine.computeHardwareQuantity(lReq, JointType.L_BRACKET, contactLengthMm = 900.0))
    }

    @Test
    fun local_cutListNoExtraLengthAddedForFasteners() {
        val (extraL, extraW) = JointRuleEngine.computeCutListAllowanceMm(JointType.CONFIRMAT_SCREW, 18.0, 400.0, 18.0)
        assertEquals(0.0, extraL, 0.01)
        assertEquals(0.0, extraW, 0.01)
    }

    // ==================== GROUP 7: ADVANCED (4 tests) ====================

    @Test
    fun advanced_butterflyKey_validCoplanarEdgeToEdgeOnly() {
        val s1 = part("s1", PartRole.TABLE_TOP, MaterialCategory.SOLID_WOOD, thicknessMm = 35.0)
        val s2 = part("s2", PartRole.TABLE_TOP, MaterialCategory.SOLID_WOOD, thicknessMm = 35.0)
        assertTrue(
            JointRuleEngine.validateJoint(
                JointType.BUTTERFLY_KEY, s1, s2,
                contactKind = JointContactKind.EDGE_TO_EDGE,
                overlapMm = 300.0,
                isCoplanarEdges = true
            ).isValid
        )
        val invalid = JointRuleEngine.validateJoint(
            JointType.BUTTERFLY_KEY, s1, s2,
            contactKind = JointContactKind.END_TO_FACE,
            overlapMm = 300.0
        )
        assertFalse(invalid.isValid)
        assertTrue(invalid.reason!!.contains("coplanar", ignoreCase = true))
    }

    @Test
    fun advanced_wedgedTenonAndButterfly_hardwareCounts() {
        val wedgeReq = JointType.WEDGED_TENON.spec.requiredHardware.first()
        assertEquals(2, JointRuleEngine.computeHardwareQuantity(wedgeReq, JointType.WEDGED_TENON))
        assertTrue(JointType.BUTTERFLY_KEY.spec.requiredHardware.isEmpty())
        assertFalse("Advanced group hidden by default", JointGroup.ADVANCED in JointCatalog.visibleGroups(false))
        assertTrue("Advanced group visible when enabled", JointGroup.ADVANCED in JointCatalog.visibleGroups(true))
    }

    @Test
    fun advanced_slidingDovetailAndStubTenon_cutListDepth() {
        val sd = JointRuleEngine.computeProportionParams(JointType.SLIDING_DOVETAIL, 20.0, 250.0, 24.0, 250.0)
        assertEquals(8.0, sd.depthMm, 0.2) // 1/3 of 24
        val stub = JointRuleEngine.computeProportionParams(JointType.STUB_TENON, 20.0, 90.0, 40.0, 90.0)
        assertTrue(stub.cutListExtraLengthMm in 13.0..20.5)
    }

    // ==================== SMART SUGGESTIONS & TOOLS FILTER ====================

    @Test
    fun suggestJoint_coversCommonPairsAndRespectsMyTools() {
        val leg = part("leg", PartRole.LEG, MaterialCategory.SOLID_WOOD)
        val apron = part("apron", PartRole.APRON_RAIL, MaterialCategory.SOLID_WOOD)
        val top = part("top", PartRole.TABLE_TOP, MaterialCategory.SOLID_WOOD)
        val mdfSide = part("side", PartRole.SIDE, MaterialCategory.SHEET, thicknessMm = 18.0)
        val mdfTop = part("topMdf", PartRole.TOP, MaterialCategory.SHEET, thicknessMm = 18.0)
        val dFront = part("df", PartRole.DRAWER_FRONT, MaterialCategory.SOLID_WOOD, thicknessMm = 18.0)
        val dSide = part("ds", PartRole.DRAWER_SIDE, MaterialCategory.SOLID_WOOD, thicknessMm = 15.0)
        val rail = part("dr", PartRole.DOOR_RAIL, MaterialCategory.SOLID_WOOD, thicknessMm = 24.0)
        val stile = part("ds2", PartRole.DOOR_STILE, MaterialCategory.SOLID_WOOD, thicknessMm = 24.0)

        assertEquals(JointType.MORTISE_TENON, JointRuleEngine.suggestJoint(leg, apron).primary)
        assertEquals(JointType.Z_CLIP, JointRuleEngine.suggestJoint(top, apron).primary)
        assertEquals(JointType.CONFIRMAT_SCREW, JointRuleEngine.suggestJoint(mdfSide, mdfTop).primary)
        assertEquals(JointType.HALF_BLIND_DOVETAIL, JointRuleEngine.suggestJoint(dFront, dSide).primary)
        assertEquals(JointType.HAUNCHED_TENON, JointRuleEngine.suggestJoint(rail, stile).primary)

        // When user only has basic hand tools (no router), door frame prefers tool-compatible M&T over Haunched Tenon
        val basicOnlySuggestion = JointRuleEngine.suggestJoint(
            rail, stile,
            myTools = WorkshopTool.basicOnly
        )
        assertEquals(JointType.MORTISE_TENON, basicOnlySuggestion.primary)
        assertTrue(JointType.BRIDLE in basicOnlySuggestion.alternatives)
    }

    @Test
    fun legacyAliases_mapCleanlyTo33JointEnum() {
        assertEquals(JointType.NAIL_AND_GLUE, JointType.fromLegacyName("NAIL_GLUE"))
        assertEquals(JointType.CONFIRMAT_SCREW, JointType.fromLegacyName("CONFIRMAT"))
        assertEquals(JointType.L_BRACKET, JointType.fromLegacyName("ANGLE_IRON"))
        assertEquals(JointType.Z_CLIP, JointType.fromLegacyName("FIGURE_8"))
        assertEquals(JointType.BUTTERFLY_KEY, JointType.fromLegacyName("BOWTIE"))
    }

    // ==================== SHEET NAIL / SCREW POLICY ====================

    @Test
    fun sheetPairs_useConfirmatOrNailOrScrew_neverMortiseTenon() {
        val mdfSide18 = part("s1", PartRole.SIDE, MaterialCategory.SHEET, thicknessMm = 18.0)
        val mdfShelf18 = part("s2", PartRole.SHELF, MaterialCategory.SHEET, thicknessMm = 18.0)
        val plySide6 = part("p1", PartRole.SIDE, MaterialCategory.SHEET, thicknessMm = 6.0)
        val plyBack6 = part("p2", PartRole.BACK, MaterialCategory.SHEET, thicknessMm = 6.0)
        val solidLeg = part("l1", PartRole.LEG, MaterialCategory.SOLID_WOOD, thicknessMm = 45.0)

        assertEquals(JointType.CONFIRMAT_SCREW, JointCatalog.defaultSheetFastener(mdfSide18, mdfShelf18))
        assertEquals(JointType.NAIL_AND_GLUE, JointCatalog.defaultSheetFastener(plySide6, plyBack6))
        assertEquals(JointType.SCREW_AND_GLUE, JointCatalog.defaultSheetFastener(mdfSide18, solidLeg))

        val mixedSuggestion = JointRuleEngine.suggestJoint(mdfShelf18, solidLeg)
        assertEquals(JointType.SCREW_AND_GLUE, mixedSuggestion.primary)
        assertFalse(mixedSuggestion.primary.spec.requiresSolidWood)

        val mtOnMixed = JointRuleEngine.validateJoint(
            JointType.MORTISE_TENON, mdfShelf18, solidLeg, JointContactKind.END_TO_FACE, 40.0
        )
        assertFalse(mtOnMixed.isValid)
        assertTrue(mtOnMixed.reason!!.contains("sheet", ignoreCase = true))
    }

    @Test
    fun sheetExtractJoints_autoSmartAssignsFastenersWithZeroExtraCutLength() {
        val side = WoodPart(
            id = "cab_side",
            name = "Cabinet Side",
            role = PartRole.SIDE,
            materialCategory = MaterialCategory.SHEET,
            materialId = "mdf_18",
            lengthMm = 600.0,
            widthMm = 300.0,
            thicknessMm = 18.0,
            positionMm = com.bilal.woodworks.domain.model.Vector3Mm(0.0, 300.0, 0.0),
            rotationDeg = com.bilal.woodworks.domain.model.RotationDeg(0.0, 90.0, 0.0)
        )
        val shelf = WoodPart(
            id = "cab_shelf",
            name = "Cabinet Shelf",
            role = PartRole.SHELF,
            materialCategory = MaterialCategory.SHEET,
            materialId = "mdf_18",
            lengthMm = 400.0,
            widthMm = 300.0,
            thicknessMm = 18.0,
            positionMm = com.bilal.woodworks.domain.model.Vector3Mm(209.0, 300.0, 0.0),
            rotationDeg = com.bilal.woodworks.domain.model.RotationDeg(90.0, 0.0, 0.0)
        )
        val joints = com.bilal.woodworks.domain.calc.FrameJoineryEngine.extractJointsFromParts(listOf(side, shelf))
        assertEquals(1, joints.size)
        assertEquals(JointType.CONFIRMAT_SCREW, joints.first().jointType)
        val (extraL, extraW) = JointRuleEngine.computeCutListAllowanceMm(joints.first().jointType, 18.0, 300.0, 18.0)
        assertEquals(0.0, extraL, 0.01)
        assertEquals(0.0, extraW, 0.01)

        // Legacy solid-wood request on a sheet pair also sanitizes to sheet fastener
        val forcedLegacy = com.bilal.woodworks.domain.calc.FrameJoineryEngine.extractJointsFromParts(
            parts = listOf(side, shelf),
            defaultJointType = JointType.MORTISE_TENON
        )
        assertEquals(1, forcedLegacy.size)
        assertEquals(JointType.CONFIRMAT_SCREW, forcedLegacy.first().jointType)
    }

    @Test
    fun migrateLegacyJoinery_convertsSheetMortiseTenonToFasteners() {
        val sheetSide = part("side_m", PartRole.SIDE, MaterialCategory.SHEET, thicknessMm = 18.0)
            .copy(jointType = JointType.MORTISE_TENON)
        val sheetShelf = part("shelf_m", PartRole.SHELF, MaterialCategory.SHEET, thicknessMm = 18.0)
            .copy(jointType = JointType.MORTISE_TENON)
        val legacyAssign = com.bilal.woodworks.domain.model.ChoolJointAssignment(
            id = "a1",
            tenonPartId = "shelf_m",
            mortisePartId = "side_m",
            mode = com.bilal.woodworks.domain.model.ChoolJointOverrideMode.CHOOL_AND_HOLE,
            jointType = JointType.MORTISE_TENON
        )
        val design = com.bilal.woodworks.domain.templates.DesignTemplateGenerator.createDefaultAlmari().copy(
            id = "d_mig",
            title = "Legacy Sheet Cabinet",
            parts = listOf(sheetSide, sheetShelf),
            choolJointAssignments = listOf(legacyAssign)
        )
        val migrated = design.migrateLegacyJoinery()
        assertTrue(migrated.parts.all { it.jointType == JointType.CONFIRMAT_SCREW })
        assertEquals(JointType.CONFIRMAT_SCREW, migrated.choolJointAssignments.first().jointType)
    }
}
