package com.bilal.woodworks.domain.templates

import com.bilal.woodworks.domain.calc.FrameJoineryEngine
import com.bilal.woodworks.domain.model.*
import java.util.UUID

object Phase2TemplateGenerators {

    fun createDefaultChair(
        title: String = "Dining / Study Chair",
        widthMm: Double = 457.2,
        heightMm: Double = 914.4,
        depthMm: Double = 457.2,
        thicknessMm: Double = 25.4
    ): DesignModel {
        val spec = ProductSpec.ChairSpec(
            overallWidthMm = widthMm,
            overallHeightMm = heightMm,
            overallDepthMm = depthMm,
            primaryThicknessMm = thicknessMm,
            seatHeightMm = (heightMm * 0.5).coerceIn(380.0, 520.0)
        )
        return DesignTemplateGenerator.rebuildDesign(
            DesignModel(
                id = UUID.randomUUID().toString(),
                title = title,
                productType = ProductType.CHAIR,
                spec = spec,
                parts = emptyList(),
                hardwareItems = emptyList()
            )
        )
    }

    fun createDefaultStool(
        title: String = "Workshop / Bar Stool",
        widthMm: Double = 381.0,
        heightMm: Double = 609.6,
        depthMm: Double = 381.0,
        thicknessMm: Double = 25.4
    ): DesignModel {
        val spec = ProductSpec.StoolSpec(
            overallWidthMm = widthMm,
            overallHeightMm = heightMm,
            overallDepthMm = depthMm,
            primaryThicknessMm = thicknessMm
        )
        return DesignTemplateGenerator.rebuildDesign(
            DesignModel(
                id = UUID.randomUUID().toString(),
                title = title,
                productType = ProductType.STOOL,
                spec = spec,
                parts = emptyList(),
                hardwareItems = emptyList()
            )
        )
    }

    fun createDefaultBed(
        title: String = "King Size Bed",
        widthMm: Double = 1828.8,
        heightMm: Double = 1066.8,
        depthMm: Double = 2032.0,
        thicknessMm: Double = 25.4
    ): DesignModel {
        val preset = when {
            widthMm <= 1050.0 -> BedSizePreset.SINGLE
            widthMm <= 1650.0 -> BedSizePreset.QUEEN
            else -> BedSizePreset.KING
        }
        val spec = ProductSpec.BedSpec(
            overallWidthMm = widthMm,
            overallHeightMm = heightMm,
            overallDepthMm = depthMm,
            primaryThicknessMm = thicknessMm,
            bedSizePreset = preset
        )
        return DesignTemplateGenerator.rebuildDesign(
            DesignModel(
                id = UUID.randomUUID().toString(),
                title = title,
                productType = ProductType.BED,
                spec = spec,
                parts = emptyList(),
                hardwareItems = emptyList()
            )
        )
    }

    fun createDefaultWindow(
        title: String = "Window with Chowkhat & Grill",
        widthMm: Double = 1524.0,
        heightMm: Double = 1219.2,
        depthMm: Double = 101.6,
        thicknessMm: Double = 31.75
    ): DesignModel {
        val innerW = (widthMm - 2 * 63.5).coerceAtLeast(300.0)
        val spec = ProductSpec.WindowFrameSpec(
            overallWidthMm = widthMm,
            overallHeightMm = heightMm,
            overallDepthMm = depthMm,
            primaryThicknessMm = thicknessMm,
            paneWidthsMm = listOf(innerW / 2.0, innerW / 2.0)
        )
        return DesignTemplateGenerator.rebuildDesign(
            DesignModel(
                id = UUID.randomUUID().toString(),
                title = title,
                productType = ProductType.WINDOW_FRAME,
                spec = spec,
                parts = emptyList(),
                hardwareItems = emptyList()
            )
        )
    }

    fun createDefaultKitchenCabinet(
        title: String = "Base Kitchen Cabinet",
        widthMm: Double = 2438.4,
        heightMm: Double = 863.6,
        depthMm: Double = 609.6,
        thicknessMm: Double = 19.0
    ): DesignModel {
        val innerAvail = (widthMm - 4 * thicknessMm).coerceAtLeast(600.0)
        val unitW = innerAvail / 3.0
        val spec = ProductSpec.KitchenCabinetSpec(
            overallWidthMm = widthMm,
            overallHeightMm = heightMm,
            overallDepthMm = depthMm,
            primaryThicknessMm = thicknessMm,
            units = listOf(
                KitchenUnitSpec("ku_1", "Unit 1", unitW, shelvesCount = 1, drawersCount = 1, hasDoors = true, doorCount = 1),
                KitchenUnitSpec("ku_2", "Sink Unit", unitW, shelvesCount = 0, drawersCount = 0, hasDoors = true, doorCount = 2, isSinkUnit = true),
                KitchenUnitSpec("ku_3", "Drawers Unit", unitW, shelvesCount = 0, drawersCount = 3, hasDoors = false, doorCount = 0)
            )
        )
        return DesignTemplateGenerator.rebuildDesign(
            DesignModel(
                id = UUID.randomUUID().toString(),
                title = title,
                productType = ProductType.KITCHEN_CABINET,
                spec = spec,
                parts = emptyList(),
                hardwareItems = emptyList()
            )
        )
    }

    fun createDefaultShelfRack(
        title: String = "Multi-Tier Shelf Rack",
        widthMm: Double = 1219.2,
        heightMm: Double = 1828.8,
        depthMm: Double = 355.6,
        thicknessMm: Double = 19.0
    ): DesignModel {
        val cols = 3
        val rows = 4
        val colW = (widthMm - (cols + 1) * thicknessMm) / cols
        val rowH = (heightMm - (rows + 1) * thicknessMm) / rows
        val spec = ProductSpec.ShelfRackSpec(
            overallWidthMm = widthMm,
            overallHeightMm = heightMm,
            overallDepthMm = depthMm,
            primaryThicknessMm = thicknessMm,
            columnWidthsMm = List(cols) { colW },
            rowHeightsMm = List(rows) { rowH }
        )
        return DesignTemplateGenerator.rebuildDesign(
            DesignModel(
                id = UUID.randomUUID().toString(),
                title = title,
                productType = ProductType.SHELF_RACK,
                spec = spec,
                parts = emptyList(),
                hardwareItems = emptyList()
            )
        )
    }

    fun generateChairParts(spec: ProductSpec.ChairSpec): List<WoodPart> {
        val parts = mutableListOf<WoodPart>()
        val w = spec.overallWidthMm
        val h = spec.overallHeightMm
        val d = spec.overallDepthMm
        val seatH = spec.seatHeightMm.coerceIn(300.0, h - 200.0)
        val seatT = spec.primaryThicknessMm
        val legS = spec.legSectionMm

        val lx = w / 2.0 - legS / 2.0 - 10.0
        val lz = d / 2.0 - legS / 2.0 - 10.0
        val frontLegH = (seatH - seatT).coerceAtLeast(150.0)

        // Front legs
        parts += WoodPart("chair_leg_fl", "Front Left Leg", "legs", PartRole.LEG, frontLegH, legS, legS, Vector3Mm(-lx, frontLegH / 2.0, lz), RotationDeg(rz = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)
        parts += WoodPart("chair_leg_fr", "Front Right Leg", "legs", PartRole.LEG, frontLegH, legS, legS, Vector3Mm(lx, frontLegH / 2.0, lz), RotationDeg(rz = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)

        // Back stiles (full height)
        parts += WoodPart("chair_leg_bl", "Back Left Stile", "back", PartRole.LEG, h, legS, legS, Vector3Mm(-lx, h / 2.0, -lz), RotationDeg(rz = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)
        parts += WoodPart("chair_leg_br", "Back Right Stile", "back", PartRole.LEG, h, legS, legS, Vector3Mm(lx, h / 2.0, -lz), RotationDeg(rz = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)

        // Seat
        parts += WoodPart("chair_seat", "Chair Seat", "seat", PartRole.SEAT, w, d, seatT, Vector3Mm(0.0, seatH - seatT / 2.0, 0.0), RotationDeg(rx = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)

        // Under-seat rails (cutting length includes left + right Chool tenon allowance)
        val railH = 65.0
        val frontSpan = (2 * lx - legS).coerceAtLeast(100.0)
        val sideSpan = (2 * lz - legS).coerceAtLeast(100.0)
        val chairChoolMm = FrameJoineryEngine.recommendedMortiseTenonDepthMm(legS)
        val frontRailCutLen = frontSpan + 2.0 * chairChoolMm
        val sideRailCutLen = sideSpan + 2.0 * chairChoolMm
        val railY = seatH - seatT - railH / 2.0
        parts += WoodPart("chair_rail_front", "Front Seat Rail", "rails", PartRole.APRON_RAIL, frontRailCutLen, railH, 20.0, Vector3Mm(0.0, railY, lz), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)
        parts += WoodPart("chair_rail_back", "Back Seat Rail", "rails", PartRole.APRON_RAIL, frontRailCutLen, railH, 20.0, Vector3Mm(0.0, railY, -lz), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)
        parts += WoodPart("chair_rail_left", "Left Stretcher", "rails", PartRole.STRETCHER_RAIL, sideRailCutLen, 35.0, 20.0, Vector3Mm(-lx, seatH * 0.35, 0.0), RotationDeg(ry = 90.0, rz = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)
        parts += WoodPart("chair_rail_right", "Right Stretcher", "rails", PartRole.STRETCHER_RAIL, sideRailCutLen, 35.0, 20.0, Vector3Mm(lx, seatH * 0.35, 0.0), RotationDeg(ry = 90.0, rz = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)

        // Backrest (top crest rail + vertical slats include Chool tenon allowances)
        val crestH = 75.0
        val slatSpanH = (h - seatH - crestH).coerceAtLeast(120.0)
        val slatChoolMm = 16.0
        val slatCutLen = slatSpanH + 2.0 * slatChoolMm
        parts += WoodPart("chair_top_rail", "Top Crest Rail", "back", PartRole.BACKREST, frontRailCutLen, crestH, 22.0, Vector3Mm(0.0, h - crestH / 2.0, -lz), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)
        when (spec.backStyle) {
            ChairBackStyle.SOLID -> {
                parts += WoodPart("chair_back_panel", "Solid Back Panel", "back", PartRole.BACKREST, frontRailCutLen, slatSpanH + 2.0 * 12.0, 18.0, Vector3Mm(0.0, seatH + slatSpanH / 2.0, -lz), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)
            }
            ChairBackStyle.SLATS -> {
                val count = spec.slatsCount.coerceIn(1, 7)
                val gap = frontSpan / (count + 1)
                for (i in 1..count) {
                    val sx = -frontSpan / 2.0 + gap * i
                    parts += WoodPart("chair_slat_$i", "Back Slat $i", "back", PartRole.SLAT, slatCutLen, 38.0, 16.0, Vector3Mm(sx, seatH + slatSpanH / 2.0, -lz), RotationDeg(rz = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)
                }
            }
            ChairBackStyle.CROSS -> {
                parts += WoodPart("chair_cross_1", "Cross Bar 1", "back", PartRole.SLAT, frontRailCutLen, 40.0, 18.0, Vector3Mm(0.0, seatH + slatSpanH * 0.5, -lz), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)
                parts += WoodPart("chair_cross_2", "Cross Bar 2", "back", PartRole.SLAT, slatCutLen, 40.0, 18.0, Vector3Mm(0.0, seatH + slatSpanH * 0.5, -lz), RotationDeg(rz = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)
            }
        }

        if (spec.hasArms) {
            val armH = 190.0
            val armY = seatH + armH
            val armLen = (2 * lz).coerceAtLeast(220.0)
            parts += WoodPart("chair_arm_l", "Left Armrest", "arms", PartRole.ARMREST, armLen, 45.0, 25.0, Vector3Mm(-lx, armY + 12.5, 0.0), RotationDeg(rx = 90.0, ry = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)
            parts += WoodPart("chair_arm_r", "Right Armrest", "arms", PartRole.ARMREST, armLen, 45.0, 25.0, Vector3Mm(lx, armY + 12.5, 0.0), RotationDeg(rx = 90.0, ry = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)
            parts += WoodPart("chair_arm_post_l", "Left Arm Post", "arms", PartRole.LEG, armH, 35.0, 35.0, Vector3Mm(-lx, seatH + armH / 2.0, lz), RotationDeg(rz = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)
            parts += WoodPart("chair_arm_post_r", "Right Arm Post", "arms", PartRole.LEG, armH, 35.0, 35.0, Vector3Mm(lx, seatH + armH / 2.0, lz), RotationDeg(rz = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)
        }
        return parts
    }

    fun generateStoolParts(spec: ProductSpec.StoolSpec): List<WoodPart> {
        val parts = mutableListOf<WoodPart>()
        val w = spec.overallWidthMm
        val h = spec.overallHeightMm
        val d = spec.overallDepthMm
        val topT = spec.primaryThicknessMm
        val legS = spec.legSectionMm
        val legH = (h - topT).coerceAtLeast(150.0)

        parts += WoodPart(
            id = "stool_seat",
            name = "Stool Seat (${spec.seatShape.name.lowercase()})",
            groupId = "seat",
            role = PartRole.SEAT,
            lengthMm = w,
            widthMm = d,
            thicknessMm = topT,
            positionMm = Vector3Mm(0.0, h - topT / 2.0, 0.0),
            rotationDeg = RotationDeg(rx = 90.0),
            materialId = spec.primaryMaterialId,
            materialCategory = MaterialCategory.SOLID_WOOD
        )

        val lx = w / 2.0 - legS / 2.0 - 25.0
        val lz = d / 2.0 - legS / 2.0 - 25.0
        val legCoords = if (spec.legCount == 3) {
            listOf(
                "F" to Vector3Mm(0.0, legH / 2.0, lz),
                "BL" to Vector3Mm(-lx, legH / 2.0, -lz),
                "BR" to Vector3Mm(lx, legH / 2.0, -lz)
            )
        } else {
            listOf(
                "FL" to Vector3Mm(-lx, legH / 2.0, lz),
                "FR" to Vector3Mm(lx, legH / 2.0, lz),
                "BL" to Vector3Mm(-lx, legH / 2.0, -lz),
                "BR" to Vector3Mm(lx, legH / 2.0, -lz)
            )
        }
        legCoords.forEach { (tag, pos) ->
            parts += WoodPart("stool_leg_$tag", "Stool Leg ($tag)", "legs", PartRole.LEG, legH, legS, legS, pos, RotationDeg(rz = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)
        }

        if (spec.hasSupportRails) {
            val railY = spec.footrestHeightMm.coerceIn(80.0, legH - 60.0)
            val spanX = (2 * lx - legS).coerceAtLeast(80.0)
            val spanZ = (2 * lz - legS).coerceAtLeast(80.0)
            val stoolChoolMm = FrameJoineryEngine.recommendedMortiseTenonDepthMm(legS)
            val railCutLenX = spanX + 2.0 * stoolChoolMm
            val railCutLenZ = spanZ + 2.0 * stoolChoolMm
            parts += WoodPart("stool_rail_b", "Back Footrest Rail", "rails", PartRole.STRETCHER_RAIL, railCutLenX, 32.0, 20.0, Vector3Mm(0.0, railY, -lz), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)
            if (spec.legCount == 4) {
                parts += WoodPart("stool_rail_f", "Front Footrest Rail", "rails", PartRole.STRETCHER_RAIL, railCutLenX, 32.0, 20.0, Vector3Mm(0.0, railY, lz), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)
                parts += WoodPart("stool_rail_l", "Left Footrest Rail", "rails", PartRole.STRETCHER_RAIL, railCutLenZ, 32.0, 20.0, Vector3Mm(-lx, railY, 0.0), RotationDeg(ry = 90.0, rz = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)
                parts += WoodPart("stool_rail_r", "Right Footrest Rail", "rails", PartRole.STRETCHER_RAIL, railCutLenZ, 32.0, 20.0, Vector3Mm(lx, railY, 0.0), RotationDeg(ry = 90.0, rz = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)
            } else {
                parts += WoodPart("stool_rail_c", "Center Footrest Rail", "rails", PartRole.STRETCHER_RAIL, railCutLenZ, 32.0, 20.0, Vector3Mm(0.0, railY, 0.0), RotationDeg(ry = 90.0, rz = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)
            }
        }
        return parts
    }

    fun generateBedParts(spec: ProductSpec.BedSpec): List<WoodPart> {
        val parts = mutableListOf<WoodPart>()
        val w = spec.overallWidthMm
        val headH = spec.overallHeightMm
        val len = spec.overallDepthMm
        val t = spec.primaryThicknessMm
        val footH = spec.footboardHeightMm.coerceIn(250.0, headH - 100.0)
        val platH = spec.platformHeightMm.coerceIn(250.0, footH)

        // Headboard (at -len/2)
        if (spec.headboardStyle == BedBoardStyle.SLATS) {
            parts += WoodPart("bed_hb_post_l", "Headboard Left Post", "headboard", PartRole.LEG, headH, 75.0, 75.0, Vector3Mm(-w / 2.0 + 37.5, headH / 2.0, -len / 2.0 + 37.5), RotationDeg(rz = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)
            parts += WoodPart("bed_hb_post_r", "Headboard Right Post", "headboard", PartRole.LEG, headH, 75.0, 75.0, Vector3Mm(w / 2.0 - 37.5, headH / 2.0, -len / 2.0 + 37.5), RotationDeg(rz = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)
            val hbRailChool = 38.0
            val hbRailCutLen = (w - 150.0) + 2.0 * hbRailChool
            parts += WoodPart("bed_hb_rail_top", "Headboard Top Rail", "headboard", PartRole.HEADBOARD, hbRailCutLen, 90.0, t, Vector3Mm(0.0, headH - 45.0, -len / 2.0 + 37.5), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)
            parts += WoodPart("bed_hb_rail_bottom", "Headboard Lower Rail", "headboard", PartRole.HEADBOARD, hbRailCutLen, 90.0, t, Vector3Mm(0.0, platH - 45.0, -len / 2.0 + 37.5), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)
            val hbInnerH = (headH - platH - 90.0).coerceAtLeast(150.0)
            val hbSlatCutLen = hbInnerH + 2.0 * 16.0
            val cols = 5
            val step = (w - 180.0) / (cols + 1)
            for (i in 1..cols) {
                parts += WoodPart("bed_hb_slat_$i", "Headboard Slat $i", "headboard", PartRole.SLAT, hbSlatCutLen, 55.0, 18.0, Vector3Mm(-(w - 180.0) / 2.0 + step * i, platH + hbInnerH / 2.0, -len / 2.0 + 37.5), RotationDeg(rz = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)
            }
        } else {
            parts += WoodPart("bed_headboard", "Headboard Panel", "headboard", PartRole.HEADBOARD, w, headH, t * 1.4, Vector3Mm(0.0, headH / 2.0, -len / 2.0 + t * 0.7), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)
        }

        // Footboard (at +len/2)
        val actualFootH = if (spec.footboardStyle == BedBoardStyle.LOW) platH else footH
        parts += WoodPart("bed_footboard", "Footboard", "footboard", PartRole.FOOTBOARD, w, actualFootH, t * 1.3, Vector3Mm(0.0, actualFootH / 2.0, len / 2.0 - t * 0.65), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)

        // Side Rails (cutting length includes Chool tenons into headboard & footboard)
        val sideLen = (len - t * 1.4 - t * 1.3).coerceAtLeast(600.0)
        val bedRailChoolMm = (t * 0.72).coerceIn(14.0, 26.0)
        val sideRailCutLen = sideLen + 2.0 * bedRailChoolMm
        val sideRailH = 220.0
        parts += WoodPart("bed_side_left", "Left Side Rail", "frame", PartRole.APRON_RAIL, sideRailCutLen, sideRailH, t, Vector3Mm(-w / 2.0 + t / 2.0, platH - sideRailH / 2.0, 0.0), RotationDeg(ry = 90.0, rz = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)
        parts += WoodPart("bed_side_right", "Right Side Rail", "frame", PartRole.APRON_RAIL, sideRailCutLen, sideRailH, t, Vector3Mm(w / 2.0 - t / 2.0, platH - sideRailH / 2.0, 0.0), RotationDeg(ry = 90.0, rz = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)

        // Center Spine Support for wide beds
        if (w >= 1350.0) {
            parts += WoodPart("bed_center_beam", "Center Support Beam", "frame", PartRole.APRON_RAIL, sideRailCutLen, 90.0, 45.0, Vector3Mm(0.0, platH - 55.0, 0.0), RotationDeg(ry = 90.0, rz = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)
        }

        // Slats (with dado cleat housing inside side rails)
        val slats = spec.slatsCount.coerceIn(4, 20)
        val slatGap = sideLen / (slats + 1)
        val slatHousingMm = (t * 0.45).coerceIn(8.0, 12.0)
        for (i in 1..slats) {
            val sz = -sideLen / 2.0 + slatGap * i
            parts += WoodPart("bed_slat_$i", "Bed Slat $i", "slats", PartRole.SLAT, (w - 2 * t) + 2.0 * slatHousingMm, 75.0, 19.0, Vector3Mm(0.0, platH - 12.0, sz), RotationDeg(rx = 90.0), materialId = "wood_kail", materialCategory = MaterialCategory.SOLID_WOOD)
        }

        // Under-bed Storage Drawers (split evenly left & right sides, centered along side rails)
        val dCount = spec.storageDrawersCount.coerceIn(0, 4)
        if (dCount > 0) {
            val perSide = (dCount + 1) / 2
            val dW = (sideLen * 0.65 / perSide).coerceAtLeast(350.0)
            val dH = (platH - sideRailH - 10.0).coerceIn(130.0, 220.0)
            val totalBlock = perSide * dW + (perSide - 1) * 30.0
            val startZ = -totalBlock / 2.0 + dW / 2.0
            for (i in 0 until dCount) {
                val isLeft = i % 2 == 0
                val idxOnSide = i / 2
                val dz = startZ + idxOnSide * (dW + 30.0)
                val dx = if (isLeft) -w / 2.0 + 9.5 else w / 2.0 - 9.5
                parts += WoodPart(
                    id = "bed_drawer_$i",
                    name = "Storage Drawer ${i + 1}",
                    groupId = "drawers",
                    role = PartRole.DRAWER_FRONT,
                    lengthMm = dW,
                    widthMm = dH,
                    thicknessMm = 19.0,
                    positionMm = Vector3Mm(dx, dH / 2.0 + 10.0, dz),
                    rotationDeg = RotationDeg(ry = 90.0, rz = 90.0),
                    materialId = "sheet_laminate_19",
                    materialCategory = MaterialCategory.SHEET,
                    edgeBanding = EdgeBandingSpec(top = true, bottom = true, left = true, right = true)
                )
            }
        }
        return parts
    }

    fun generateWindowParts(spec: ProductSpec.WindowFrameSpec): List<WoodPart> {
        val parts = mutableListOf<WoodPart>()
        val w = spec.overallWidthMm
        val h = spec.overallHeightMm
        val d = spec.overallDepthMm
        val fw = spec.frameWidthMm
        val shutterT = spec.primaryThicknessMm

        // Chowkhat 4 sides
        parts += WoodPart("win_frame_left", "Window Left Jamb", "frame", PartRole.CHOWKHAT_JAMB, h, d, fw, Vector3Mm(-w / 2.0 + fw / 2.0, h / 2.0, 0.0), RotationDeg(ry = 90.0), materialId = spec.frameMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)
        parts += WoodPart("win_frame_right", "Window Right Jamb", "frame", PartRole.CHOWKHAT_JAMB, h, d, fw, Vector3Mm(w / 2.0 - fw / 2.0, h / 2.0, 0.0), RotationDeg(ry = 90.0), materialId = spec.frameMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)
        parts += WoodPart("win_frame_top", "Window Top Head", "frame", PartRole.CHOWKHAT_HEAD, w + 100.0, d, fw, Vector3Mm(0.0, h - fw / 2.0, 0.0), RotationDeg(rx = 90.0), materialId = spec.frameMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)
        parts += WoodPart("win_frame_sill", "Window Bottom Sill", "frame", PartRole.CHOWKHAT_HEAD, w + 100.0, d, fw, Vector3Mm(0.0, fw / 2.0, 0.0), RotationDeg(rx = 90.0), materialId = spec.frameMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)

        val innerH = (h - 2 * fw).coerceAtLeast(250.0)
        val innerW = (w - 2 * fw).coerceAtLeast(250.0)
        val panes = spec.paneWidthsMm.ifEmpty { listOf(innerW / 2.0, innerW / 2.0) }
        val mullionW = 45.0
        var cursorX = -w / 2.0 + fw

        panes.forEachIndexed { idx, pw ->
            val cx = cursorX + pw / 2.0
            val group = "pane_$idx"

            if (idx < panes.lastIndex) {
                val mx = cursorX + pw + mullionW / 2.0
                val mullionChoolMm = FrameJoineryEngine.recommendedMortiseTenonDepthMm(fw)
                parts += WoodPart("win_mullion_$idx", "Center Mullion ${idx + 1}", "frame", PartRole.PARTITION, innerH + 2.0 * mullionChoolMm, d * 0.85, mullionW, Vector3Mm(mx, h / 2.0, 0.0), RotationDeg(ry = 90.0), materialId = spec.frameMaterialId, materialCategory = MaterialCategory.SOLID_WOOD)
            }

            // Glass / Jali Shutters
            if (spec.hasGlass) {
                val railW = (pw - 100.0).coerceAtLeast(60.0)
                val shutterRailChoolMm = FrameJoineryEngine.recommendedMortiseTenonDepthMm(50.0)
                val railCutLen = railW + 2.0 * shutterRailChoolMm
                val hingeLeft = (idx % 2 == 0)
                parts += WoodPart("${group}_glass", "Pane ${idx + 1} Glass", group, PartRole.DOOR_PANEL, innerH - 100.0, railW, 6.0, Vector3Mm(cx, h / 2.0, d * 0.18), RotationDeg(rz = 90.0), materialId = "glass_clear_6", materialCategory = MaterialCategory.GLASS, openHingeLeft = hingeLeft)
                parts += WoodPart("${group}_shutter_stile_l", "Pane ${idx + 1} Left Stile", group, PartRole.WINDOW_SHUTTER, innerH, 50.0, shutterT, Vector3Mm(cx - pw / 2.0 + 25.0, h / 2.0, d * 0.18), RotationDeg(rz = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD, openHingeLeft = hingeLeft)
                parts += WoodPart("${group}_shutter_stile_r", "Pane ${idx + 1} Right Stile", group, PartRole.WINDOW_SHUTTER, innerH, 50.0, shutterT, Vector3Mm(cx + pw / 2.0 - 25.0, h / 2.0, d * 0.18), RotationDeg(rz = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD, openHingeLeft = hingeLeft)
                parts += WoodPart("${group}_shutter_rail_t", "Pane ${idx + 1} Top Rail", group, PartRole.WINDOW_SHUTTER, railCutLen, 50.0, shutterT, Vector3Mm(cx, h / 2.0 + innerH / 2.0 - 25.0, d * 0.18), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD, openHingeLeft = hingeLeft)
                parts += WoodPart("${group}_shutter_rail_b", "Pane ${idx + 1} Bottom Rail", group, PartRole.WINDOW_SHUTTER, railCutLen, 50.0, shutterT, Vector3Mm(cx, h / 2.0 - innerH / 2.0 + 25.0, d * 0.18), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SOLID_WOOD, openHingeLeft = hingeLeft)
            }
            if (spec.hasJali) {
                parts += WoodPart("${group}_jali", "Pane ${idx + 1} Wire Mesh Jali", group, PartRole.DOOR_PANEL, innerH - 70.0, (pw - 70.0).coerceAtLeast(80.0), 4.0, Vector3Mm(cx, h / 2.0, -d * 0.18), RotationDeg(rz = 90.0), materialId = "jali_ms_grill", materialCategory = MaterialCategory.JALI, openHingeLeft = (idx % 2 == 0))
            }

            cursorX += pw + mullionW
        }

        // Security Grill Bars
        if (spec.hasGrill && spec.grillBarsCount > 0) {
            val bars = spec.grillBarsCount.coerceIn(2, 12)
            val gapY = innerH / (bars + 1)
            for (b in 1..bars) {
                val by = fw + gapY * b
                parts += WoodPart("win_grill_bar_$b", "MS Grill Bar $b", "grill", PartRole.GRILL_BAR, innerW, 12.0, 12.0, Vector3Mm(0.0, by, 0.0), materialId = "jali_ms_grill", materialCategory = MaterialCategory.JALI)
            }
        }
        return parts
    }

    fun generateKitchenParts(spec: ProductSpec.KitchenCabinetSpec): List<WoodPart> {
        val parts = mutableListOf<WoodPart>()
        val w = spec.overallWidthMm
        val h = spec.overallHeightMm
        val d = spec.overallDepthMm
        val t = spec.primaryThicknessMm
        val topT = spec.countertopThicknessMm
        val plinth = spec.plinthHeightMm.coerceIn(50.0, 160.0)
        val boxH = (h - topT - plinth).coerceAtLeast(350.0)
        val boxD = (d - spec.countertopOverhangMm).coerceAtLeast(300.0)

        // Countertop (full width + overhang)
        parts += WoodPart(
            id = "kitchen_countertop",
            name = "Countertop",
            groupId = "countertop",
            role = PartRole.COUNTERTOP,
            lengthMm = w + 20.0,
            widthMm = d,
            thicknessMm = topT,
            positionMm = Vector3Mm(0.0, h - topT / 2.0, spec.countertopOverhangMm / 2.0),
            rotationDeg = RotationDeg(rx = 90.0),
            materialId = spec.countertopMaterialId,
            materialCategory = MaterialCategory.SHEET,
            edgeBanding = EdgeBandingSpec(top = true, left = true, right = true)
        )

        // Plinth
        parts += WoodPart(
            id = "kitchen_plinth",
            name = "Base Plinth",
            groupId = "carcass",
            role = PartRole.PLINTH,
            lengthMm = w,
            widthMm = plinth,
            thicknessMm = t,
            positionMm = Vector3Mm(0.0, plinth / 2.0, boxD / 2.0 - 40.0),
            materialId = spec.primaryMaterialId,
            materialCategory = MaterialCategory.SHEET,
            grainDirection = GrainDirection.NONE
        )

        val units = spec.units.ifEmpty {
            val uW = (w - 2 * t)
            listOf(KitchenUnitSpec("ku_1", "Unit 1", uW))
        }

        // Outer left & right sides
        parts += WoodPart("kitchen_side_l", "Left Side Panel", "carcass", PartRole.SIDE, boxH, boxD, t, Vector3Mm(-w / 2.0 + t / 2.0, plinth + boxH / 2.0, 0.0), RotationDeg(ry = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SHEET, edgeBanding = EdgeBandingSpec(left = true), grainDirection = GrainDirection.NONE)
        parts += WoodPart("kitchen_side_r", "Right Side Panel", "carcass", PartRole.SIDE, boxH, boxD, t, Vector3Mm(w / 2.0 - t / 2.0, plinth + boxH / 2.0, 0.0), RotationDeg(ry = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SHEET, edgeBanding = EdgeBandingSpec(left = true), grainDirection = GrainDirection.NONE)

        var cursorX = -w / 2.0 + t
        units.forEachIndexed { idx, unit ->
            val uw = unit.widthMm.coerceAtLeast(150.0)
            val cx = cursorX + uw / 2.0

            if (idx < units.lastIndex) {
                parts += WoodPart("kitchen_div_$idx", "Unit Divider ${idx + 1}", "carcass", PartRole.PARTITION, boxH, boxD, t, Vector3Mm(cursorX + uw + t / 2.0, plinth + boxH / 2.0, 0.0), RotationDeg(ry = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SHEET, edgeBanding = EdgeBandingSpec(left = true), grainDirection = GrainDirection.NONE)
            }

            // Bottom & Back of Unit
            parts += WoodPart("${unit.id}_bottom", "${unit.label} Bottom", unit.id, PartRole.BOTTOM, uw, boxD, t, Vector3Mm(cx, plinth + t / 2.0, 0.0), RotationDeg(rx = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SHEET, edgeBanding = EdgeBandingSpec(top = true), grainDirection = GrainDirection.NONE)
            parts += WoodPart("${unit.id}_back", "${unit.label} Back", unit.id, PartRole.BACK, boxH, uw, 6.0, Vector3Mm(cx, plinth + boxH / 2.0, -boxD / 2.0 + 3.0), RotationDeg(rz = 90.0), materialId = spec.backMaterialId, materialCategory = MaterialCategory.SHEET, grainDirection = GrainDirection.NONE)

            // Drawers at top of unit
            val drawerRegionH = if (unit.drawersCount > 0 && !unit.hasDoors) boxH - t else (unit.drawersCount * 145.0).coerceAtMost(boxH * 0.45)
            val eachDrawerH = if (unit.drawersCount > 0) drawerRegionH / unit.drawersCount else 0.0
            for (dIdx in 0 until unit.drawersCount) {
                val dy = plinth + boxH - dIdx * eachDrawerH - eachDrawerH / 2.0
                parts += WoodPart("${unit.id}_drawer_$dIdx", "${unit.label} Drawer ${dIdx + 1}", unit.id, PartRole.DRAWER_FRONT, uw - 4.0, eachDrawerH - 4.0, t, Vector3Mm(cx, dy, boxD / 2.0 + t / 2.0), materialId = spec.doorMaterialId, materialCategory = MaterialCategory.SHEET, edgeBanding = EdgeBandingSpec(top = true, bottom = true, left = true, right = true))
            }

            // Shelves inside lower door area
            val lowerH = (boxH - t - drawerRegionH).coerceAtLeast(150.0)
            for (sIdx in 1..unit.shelvesCount) {
                val sy = plinth + t + (lowerH / (unit.shelvesCount + 1)) * sIdx
                parts += WoodPart("${unit.id}_shelf_$sIdx", "${unit.label} Shelf $sIdx", unit.id, PartRole.SHELF, uw, boxD - 25.0, t, Vector3Mm(cx, sy, -10.0), RotationDeg(rx = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SHEET, edgeBanding = EdgeBandingSpec(top = true), grainDirection = GrainDirection.NONE)
            }

            // Doors
            if (unit.hasDoors && unit.doorCount > 0) {
                val dc = unit.doorCount.coerceIn(1, 2)
                val dw = (uw - 4.0 * dc) / dc
                val startX = cx - uw / 2.0 + 2.0
                for (di in 0 until dc) {
                    val dx = startX + di * (dw + 4.0) + dw / 2.0
                    parts += WoodPart("${unit.id}_door_$di", "${unit.label} Door ${di + 1}", unit.id, PartRole.DOOR, lowerH - 4.0, dw, t, Vector3Mm(dx, plinth + lowerH / 2.0, boxD / 2.0 + t / 2.0), RotationDeg(rz = 90.0), materialId = spec.doorMaterialId, materialCategory = MaterialCategory.SHEET, edgeBanding = EdgeBandingSpec(top = true, bottom = true, left = true, right = true), openHingeLeft = (di % 2 == 0))
                }
            }

            cursorX += uw + t
        }
        return parts
    }

    fun generateRackParts(spec: ProductSpec.ShelfRackSpec): List<WoodPart> {
        val parts = mutableListOf<WoodPart>()
        val w = spec.overallWidthMm
        val h = spec.overallHeightMm
        val d = spec.overallDepthMm
        val t = spec.primaryThicknessMm
        val cols = spec.columnWidthsMm.ifEmpty { listOf((w - 2 * t)) }
        val rows = spec.rowHeightsMm.ifEmpty { listOf((h - 2 * t)) }

        // Outer Sides, Top, Bottom
        parts += WoodPart("rack_side_l", "Left Side", "frame", PartRole.SIDE, h, d, t, Vector3Mm(-w / 2.0 + t / 2.0, h / 2.0, 0.0), RotationDeg(ry = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SHEET, edgeBanding = EdgeBandingSpec(left = true), grainDirection = GrainDirection.NONE)
        parts += WoodPart("rack_side_r", "Right Side", "frame", PartRole.SIDE, h, d, t, Vector3Mm(w / 2.0 - t / 2.0, h / 2.0, 0.0), RotationDeg(ry = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SHEET, edgeBanding = EdgeBandingSpec(left = true), grainDirection = GrainDirection.NONE)
        parts += WoodPart("rack_top", "Top Board", "frame", PartRole.TOP, w - 2 * t, d, t, Vector3Mm(0.0, h - t / 2.0, 0.0), RotationDeg(rx = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SHEET, edgeBanding = EdgeBandingSpec(top = true), grainDirection = GrainDirection.NONE)
        parts += WoodPart("rack_bottom", "Bottom Board", "frame", PartRole.BOTTOM, w - 2 * t, d, t, Vector3Mm(0.0, t / 2.0, 0.0), RotationDeg(rx = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SHEET, edgeBanding = EdgeBandingSpec(top = true), grainDirection = GrainDirection.NONE)

        if (spec.hasBackPanel) {
            parts += WoodPart("rack_back", "Back Panel", "back", PartRole.BACK, h - 2 * t, w - 2 * t, 6.0, Vector3Mm(0.0, h / 2.0, -d / 2.0 + 3.0), RotationDeg(rz = 90.0), materialId = spec.backMaterialId, materialCategory = MaterialCategory.SHEET, grainDirection = GrainDirection.NONE)
        }

        // Vertical Column Dividers
        var curX = -w / 2.0 + t
        cols.forEachIndexed { cIdx, cw ->
            if (cIdx < cols.lastIndex) {
                parts += WoodPart("rack_col_div_$cIdx", "Vertical Divider ${cIdx + 1}", "col_$cIdx", PartRole.PARTITION, h - 2 * t, d - 6.0, t, Vector3Mm(curX + cw + t / 2.0, h / 2.0, 3.0), RotationDeg(ry = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SHEET, edgeBanding = EdgeBandingSpec(left = true), grainDirection = GrainDirection.NONE)
            }
            curX += cw + t
        }

        // Horizontal Shelves per Column (segmented cleanly between dividers)
        var curY = t
        rows.forEachIndexed { rIdx, rh ->
            if (rIdx < rows.lastIndex) {
                val shelfY = curY + rh + t / 2.0
                var sx = -w / 2.0 + t
                cols.forEachIndexed { cIdx, cw ->
                    parts += WoodPart("rack_shelf_r${rIdx}_c${cIdx}", "Row ${rIdx + 1} Col ${cIdx + 1} Shelf", "row_$rIdx", PartRole.SHELF, cw, d - 6.0, t, Vector3Mm(sx + cw / 2.0, shelfY, 3.0), RotationDeg(rx = 90.0), materialId = spec.primaryMaterialId, materialCategory = MaterialCategory.SHEET, edgeBanding = EdgeBandingSpec(top = true), grainDirection = GrainDirection.NONE)
                    sx += cw + t
                }
            }
            curY += rh + t
        }
        return parts
    }
}
