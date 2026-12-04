package com.bilal.woodworks.domain.templates

import com.bilal.woodworks.domain.model.*
import com.bilal.woodworks.domain.resize.RuleValidator
import java.util.UUID
import kotlin.math.abs
import kotlin.math.round

object FreeDesignEngine {

    data class BoundingBoxMm(
        val widthX: Double,
        val heightY: Double,
        val depthZ: Double
    )

    fun resolveBoundingDimsMm(part: WoodPart): BoundingBoxMm {
        val sx = part.lengthMm.coerceAtLeast(1.0)
        val sy = part.widthMm.coerceAtLeast(1.0)
        val sz = part.thicknessMm.coerceAtLeast(1.0)
        val rx90 = abs(part.rotationDeg.rx - 90.0) < 1.0
        val ry90 = abs(part.rotationDeg.ry - 90.0) < 1.0
        val rz90 = abs(part.rotationDeg.rz - 90.0) < 1.0
        return when {
            rx90 && ry90 -> BoundingBoxMm(sy, sz, sx)
            ry90 && rz90 -> BoundingBoxMm(sz, sy, sx)
            ry90 -> BoundingBoxMm(sz, sx, sy)
            rx90 -> BoundingBoxMm(sx, sz, sy)
            rz90 -> BoundingBoxMm(sy, sx, sz)
            else -> BoundingBoxMm(sx, sy, sz)
        }
    }

    fun getOrientation(part: WoodPart): BoardOrientation {
        val rx90 = abs(part.rotationDeg.rx - 90.0) < 1.0
        val ry90 = abs(part.rotationDeg.ry - 90.0) < 1.0
        val rz90 = abs(part.rotationDeg.rz - 90.0) < 1.0
        return when {
            rx90 && ry90 -> BoardOrientation.FLAT_Z
            ry90 && rz90 -> BoardOrientation.RAIL_Z
            rx90 -> BoardOrientation.FLAT_HORIZONTAL
            ry90 -> BoardOrientation.UPRIGHT_SIDE
            rz90 -> BoardOrientation.UPRIGHT_FRONT
            else -> BoardOrientation.RAIL_X
        }
    }

    fun rotationFor(orientation: BoardOrientation): RotationDeg = when (orientation) {
        BoardOrientation.FLAT_HORIZONTAL -> RotationDeg(rx = 90.0)
        BoardOrientation.UPRIGHT_SIDE -> RotationDeg(ry = 90.0)
        BoardOrientation.UPRIGHT_FRONT -> RotationDeg(rz = 90.0)
        BoardOrientation.RAIL_X -> RotationDeg(0.0, 0.0, 0.0)
        BoardOrientation.RAIL_Z -> RotationDeg(ry = 90.0, rz = 90.0)
        BoardOrientation.FLAT_Z -> RotationDeg(rx = 90.0, ry = 90.0)
    }

    fun createDefaultCustomDesign(
        title: String = "Custom Woodwork",
        widthMm: Double = 1219.2,
        heightMm: Double = 1828.8,
        depthMm: Double = 457.2,
        thicknessMm: Double = 19.0,
        starterMode: CustomStarterMode = CustomStarterMode.BOX_FRAME
    ): DesignModel {
        val starterParts = when (starterMode) {
            CustomStarterMode.BLANK -> emptyList()
            CustomStarterMode.BOX_FRAME -> buildBoxFrameStarter(widthMm, heightMm, depthMm, thicknessMm)
            CustomStarterMode.WORKBENCH -> buildWorkbenchStarter(widthMm, heightMm, depthMm, thicknessMm)
        }
        val spec = ProductSpec.CustomSpec(
            overallWidthMm = widthMm,
            overallHeightMm = heightMm,
            overallDepthMm = depthMm,
            primaryThicknessMm = thicknessMm,
            starterMode = starterMode,
            customParts = starterParts
        )
        return DesignTemplateGenerator.rebuildDesign(
            DesignModel(
                id = UUID.randomUUID().toString(),
                title = title,
                productType = ProductType.CUSTOM,
                spec = spec,
                parts = starterParts,
                hardwareItems = emptyList()
            )
        )
    }

    private fun buildBoxFrameStarter(w: Double, h: Double, d: Double, t: Double): List<WoodPart> {
        val innerW = (w - 2 * t).coerceAtLeast(100.0)
        val backT = 6.0
        val innerD = (d - backT).coerceAtLeast(100.0)
        val innerH = (h - 2 * t).coerceAtLeast(150.0)
        val shelfY1 = t + innerH / 3.0
        val shelfY2 = t + (2.0 * innerH) / 3.0
        return listOf(
            WoodPart(
                id = "free_left_side",
                name = "Left Side Board",
                groupId = "carcass",
                role = PartRole.SIDE,
                lengthMm = h,
                widthMm = innerD,
                thicknessMm = t,
                positionMm = Vector3Mm(-w / 2.0 + t / 2.0, h / 2.0, backT / 2.0),
                rotationDeg = rotationFor(BoardOrientation.UPRIGHT_SIDE),
                materialId = "sheet_plywood_19",
                materialCategory = MaterialCategory.SHEET,
                edgeBanding = EdgeBandingSpec(left = true, top = true)
            ),
            WoodPart(
                id = "free_right_side",
                name = "Right Side Board",
                groupId = "carcass",
                role = PartRole.SIDE,
                lengthMm = h,
                widthMm = innerD,
                thicknessMm = t,
                positionMm = Vector3Mm(w / 2.0 - t / 2.0, h / 2.0, backT / 2.0),
                rotationDeg = rotationFor(BoardOrientation.UPRIGHT_SIDE),
                materialId = "sheet_plywood_19",
                materialCategory = MaterialCategory.SHEET,
                edgeBanding = EdgeBandingSpec(left = true, top = true)
            ),
            WoodPart(
                id = "free_top_board",
                name = "Top Board",
                groupId = "carcass",
                role = PartRole.TOP,
                lengthMm = innerW,
                widthMm = innerD,
                thicknessMm = t,
                positionMm = Vector3Mm(0.0, h - t / 2.0, backT / 2.0),
                rotationDeg = rotationFor(BoardOrientation.FLAT_HORIZONTAL),
                materialId = "sheet_plywood_19",
                materialCategory = MaterialCategory.SHEET,
                edgeBanding = EdgeBandingSpec(top = true)
            ),
            WoodPart(
                id = "free_bottom_board",
                name = "Bottom Board",
                groupId = "carcass",
                role = PartRole.BOTTOM,
                lengthMm = innerW,
                widthMm = innerD,
                thicknessMm = t,
                positionMm = Vector3Mm(0.0, t / 2.0, backT / 2.0),
                rotationDeg = rotationFor(BoardOrientation.FLAT_HORIZONTAL),
                materialId = "sheet_plywood_19",
                materialCategory = MaterialCategory.SHEET,
                edgeBanding = EdgeBandingSpec(top = true)
            ),
            WoodPart(
                id = "free_back_panel",
                name = "Back Panel",
                groupId = "carcass",
                role = PartRole.BACK,
                lengthMm = h,
                widthMm = w,
                thicknessMm = backT,
                positionMm = Vector3Mm(0.0, h / 2.0, -d / 2.0 + backT / 2.0),
                rotationDeg = rotationFor(BoardOrientation.UPRIGHT_FRONT),
                materialId = "sheet_mdf_6",
                materialCategory = MaterialCategory.SHEET,
                grainDirection = GrainDirection.NONE
            ),
            WoodPart(
                id = "free_shelf_1",
                name = "Shelf 1",
                groupId = "shelves",
                role = PartRole.SHELF,
                lengthMm = innerW,
                widthMm = innerD - 10.0,
                thicknessMm = t,
                positionMm = Vector3Mm(0.0, shelfY1, backT / 2.0 - 5.0),
                rotationDeg = rotationFor(BoardOrientation.FLAT_HORIZONTAL),
                materialId = "sheet_plywood_19",
                materialCategory = MaterialCategory.SHEET,
                edgeBanding = EdgeBandingSpec(top = true)
            ),
            WoodPart(
                id = "free_shelf_2",
                name = "Shelf 2",
                groupId = "shelves",
                role = PartRole.SHELF,
                lengthMm = innerW,
                widthMm = innerD - 10.0,
                thicknessMm = t,
                positionMm = Vector3Mm(0.0, shelfY2, backT / 2.0 - 5.0),
                rotationDeg = rotationFor(BoardOrientation.FLAT_HORIZONTAL),
                materialId = "sheet_plywood_19",
                materialCategory = MaterialCategory.SHEET,
                edgeBanding = EdgeBandingSpec(top = true)
            )
        )
    }

    private fun buildWorkbenchStarter(w: Double, h: Double, d: Double, t: Double): List<WoodPart> {
        val topT = t.coerceAtLeast(25.4)
        val benchH = h.coerceAtMost(950.0).coerceAtLeast(500.0)
        val legS = 63.5
        val legH = (benchH - topT).coerceAtLeast(250.0)
        val inset = 40.0
        val legX = w / 2.0 - inset - legS / 2.0
        val legZ = d / 2.0 - inset - legS / 2.0
        val railH = 85.0
        val railY = benchH - topT - railH / 2.0
        val frontRailLen = (w - 2 * inset - 2 * legS).coerceAtLeast(100.0)
        val sideRailLen = (d - 2 * inset - 2 * legS).coerceAtLeast(100.0)

        return listOf(
            WoodPart(
                id = "free_wb_top",
                name = "Workbench Top",
                groupId = "top",
                role = PartRole.TABLE_TOP,
                lengthMm = w,
                widthMm = d,
                thicknessMm = topT,
                positionMm = Vector3Mm(0.0, benchH - topT / 2.0, 0.0),
                rotationDeg = rotationFor(BoardOrientation.FLAT_HORIZONTAL),
                materialId = "wood_sheesham",
                materialCategory = MaterialCategory.SOLID_WOOD
            ),
            WoodPart(
                id = "free_wb_leg_fl",
                name = "Leg FL",
                groupId = "legs",
                role = PartRole.LEG,
                lengthMm = legH,
                widthMm = legS,
                thicknessMm = legS,
                positionMm = Vector3Mm(-legX, legH / 2.0, legZ),
                rotationDeg = rotationFor(BoardOrientation.UPRIGHT_FRONT),
                materialId = "wood_sheesham",
                materialCategory = MaterialCategory.SOLID_WOOD
            ),
            WoodPart(
                id = "free_wb_leg_fr",
                name = "Leg FR",
                groupId = "legs",
                role = PartRole.LEG,
                lengthMm = legH,
                widthMm = legS,
                thicknessMm = legS,
                positionMm = Vector3Mm(legX, legH / 2.0, legZ),
                rotationDeg = rotationFor(BoardOrientation.UPRIGHT_FRONT),
                materialId = "wood_sheesham",
                materialCategory = MaterialCategory.SOLID_WOOD
            ),
            WoodPart(
                id = "free_wb_leg_bl",
                name = "Leg BL",
                groupId = "legs",
                role = PartRole.LEG,
                lengthMm = legH,
                widthMm = legS,
                thicknessMm = legS,
                positionMm = Vector3Mm(-legX, legH / 2.0, -legZ),
                rotationDeg = rotationFor(BoardOrientation.UPRIGHT_FRONT),
                materialId = "wood_sheesham",
                materialCategory = MaterialCategory.SOLID_WOOD
            ),
            WoodPart(
                id = "free_wb_leg_br",
                name = "Leg BR",
                groupId = "legs",
                role = PartRole.LEG,
                lengthMm = legH,
                widthMm = legS,
                thicknessMm = legS,
                positionMm = Vector3Mm(legX, legH / 2.0, -legZ),
                rotationDeg = rotationFor(BoardOrientation.UPRIGHT_FRONT),
                materialId = "wood_sheesham",
                materialCategory = MaterialCategory.SOLID_WOOD
            ),
            WoodPart(
                id = "free_wb_rail_f",
                name = "Front Apron Rail",
                groupId = "rails",
                role = PartRole.APRON_RAIL,
                lengthMm = frontRailLen,
                widthMm = railH,
                thicknessMm = 22.0,
                positionMm = Vector3Mm(0.0, railY, legZ),
                rotationDeg = rotationFor(BoardOrientation.RAIL_X),
                materialId = "wood_sheesham",
                materialCategory = MaterialCategory.SOLID_WOOD
            ),
            WoodPart(
                id = "free_wb_rail_b",
                name = "Back Apron Rail",
                groupId = "rails",
                role = PartRole.APRON_RAIL,
                lengthMm = frontRailLen,
                widthMm = railH,
                thicknessMm = 22.0,
                positionMm = Vector3Mm(0.0, railY, -legZ),
                rotationDeg = rotationFor(BoardOrientation.RAIL_X),
                materialId = "wood_sheesham",
                materialCategory = MaterialCategory.SOLID_WOOD
            ),
            WoodPart(
                id = "free_wb_rail_l",
                name = "Left Side Rail",
                groupId = "rails",
                role = PartRole.APRON_RAIL,
                lengthMm = sideRailLen,
                widthMm = railH,
                thicknessMm = 22.0,
                positionMm = Vector3Mm(-legX, railY, 0.0),
                rotationDeg = rotationFor(BoardOrientation.RAIL_Z),
                materialId = "wood_sheesham",
                materialCategory = MaterialCategory.SOLID_WOOD
            ),
            WoodPart(
                id = "free_wb_rail_r",
                name = "Right Side Rail",
                groupId = "rails",
                role = PartRole.APRON_RAIL,
                lengthMm = sideRailLen,
                widthMm = railH,
                thicknessMm = 22.0,
                positionMm = Vector3Mm(legX, railY, 0.0),
                rotationDeg = rotationFor(BoardOrientation.RAIL_Z),
                materialId = "wood_sheesham",
                materialCategory = MaterialCategory.SOLID_WOOD
            )
        )
    }

    fun convertToFreeDesign(design: DesignModel, rules: List<ShopRule> = emptyList()): DesignModel {
        if (design.spec is ProductSpec.CustomSpec) return design
        val rebuiltTemplate = DesignTemplateGenerator.rebuildDesign(design)
        val bakedParts = rebuiltTemplate.parts
        val customSpec = ProductSpec.CustomSpec(
            overallWidthMm = rebuiltTemplate.spec.overallWidthMm,
            overallHeightMm = rebuiltTemplate.spec.overallHeightMm,
            overallDepthMm = rebuiltTemplate.spec.overallDepthMm,
            primaryThicknessMm = rebuiltTemplate.spec.primaryThicknessMm,
            primaryMaterialId = rebuiltTemplate.spec.primaryMaterialId,
            starterMode = CustomStarterMode.BLANK,
            snapEnabled = true,
            snapGridMm = 12.7,
            customParts = bakedParts,
            sourceProductType = design.productType
        )
        return DesignTemplateGenerator.rebuildDesign(
            rebuiltTemplate.copy(
                productType = ProductType.CUSTOM,
                spec = customSpec,
                partMaterialOverrides = emptyMap(),
                partThicknessOverrides = emptyMap(),
                partEdgeOverrides = emptyMap(),
                partGrainOverrides = emptyMap()
            )
        )
    }

    fun resolveEffectiveProductType(design: DesignModel): ProductType {
        if (design.productType != ProductType.CUSTOM) return design.productType
        val spec = design.spec as? ProductSpec.CustomSpec ?: return ProductType.CUSTOM
        spec.sourceProductType?.let { return it }
        val roles = spec.customParts.map { it.role }.toSet()
        return when {
            PartRole.COUNTERTOP in roles -> ProductType.KITCHEN_CABINET
            PartRole.CHOWKHAT_JAMB in roles || PartRole.CHOWKHAT_HEAD in roles -> ProductType.DOOR_CHOWKHAT
            PartRole.WINDOW_SHUTTER in roles || PartRole.GRILL_BAR in roles -> ProductType.WINDOW_FRAME
            PartRole.HEADBOARD in roles || PartRole.FOOTBOARD in roles || PartRole.SLAT in roles -> ProductType.BED
            PartRole.SEAT in roles && (PartRole.BACKREST in roles || PartRole.ARMREST in roles) -> ProductType.CHAIR
            PartRole.SEAT in roles -> ProductType.STOOL
            PartRole.TABLE_TOP in roles || spec.starterMode == CustomStarterMode.WORKBENCH -> ProductType.TABLE
            PartRole.ROD in roles || PartRole.PLINTH in roles || spec.starterMode == CustomStarterMode.BOX_FRAME -> ProductType.ALMARI
            else -> ProductType.CUSTOM
        }
    }

    fun presetsForProduct(
        productType: ProductType,
        starterMode: CustomStarterMode = CustomStarterMode.BLANK
    ): List<FreePartPreset> = when (productType) {
        ProductType.ALMARI -> listOf(
            FreePartPreset.SHELF_BOARD,
            FreePartPreset.VERTICAL_PARTITION,
            FreePartPreset.BACK_PANEL,
            FreePartPreset.DOOR_HINGED,
            FreePartPreset.DOOR_SLIDING,
            FreePartPreset.DRAWER,
            FreePartPreset.HANGER_ROD,
            FreePartPreset.MIRROR_PANEL,
            FreePartPreset.GLASS_PANEL
        )
        ProductType.TABLE -> listOf(
            FreePartPreset.TABLE_TOP,
            FreePartPreset.LEG_POST,
            FreePartPreset.RAIL_X,
            FreePartPreset.RAIL_Z,
            FreePartPreset.DRAWER,
            FreePartPreset.SHELF_BOARD,
            FreePartPreset.GLASS_PANEL
        )
        ProductType.DOOR_CHOWKHAT -> listOf(
            FreePartPreset.DOOR_HINGED,
            FreePartPreset.DOOR_SLIDING,
            FreePartPreset.VERTICAL_PARTITION,
            FreePartPreset.RAIL_X,
            FreePartPreset.GLASS_PANEL,
            FreePartPreset.JALI_PANEL
        )
        ProductType.CHAIR -> listOf(
            FreePartPreset.CHAIR_SEAT,
            FreePartPreset.CHAIR_BACKREST,
            FreePartPreset.LEG_POST,
            FreePartPreset.RAIL_X,
            FreePartPreset.RAIL_Z
        )
        ProductType.STOOL -> listOf(
            FreePartPreset.CHAIR_SEAT,
            FreePartPreset.LEG_POST,
            FreePartPreset.RAIL_X,
            FreePartPreset.RAIL_Z
        )
        ProductType.BED -> listOf(
            FreePartPreset.HEADBOARD_PANEL,
            FreePartPreset.BED_SLAT,
            FreePartPreset.RAIL_X,
            FreePartPreset.RAIL_Z,
            FreePartPreset.LEG_POST,
            FreePartPreset.DRAWER,
            FreePartPreset.SHELF_BOARD
        )
        ProductType.WINDOW_FRAME -> listOf(
            FreePartPreset.DOOR_HINGED,
            FreePartPreset.GLASS_PANEL,
            FreePartPreset.JALI_PANEL,
            FreePartPreset.GRILL_BAR,
            FreePartPreset.VERTICAL_PARTITION,
            FreePartPreset.RAIL_X
        )
        ProductType.KITCHEN_CABINET -> listOf(
            FreePartPreset.COUNTERTOP_SLAB,
            FreePartPreset.SHELF_BOARD,
            FreePartPreset.VERTICAL_PARTITION,
            FreePartPreset.BACK_PANEL,
            FreePartPreset.DOOR_HINGED,
            FreePartPreset.DRAWER,
            FreePartPreset.GLASS_PANEL
        )
        ProductType.SHELF_RACK -> listOf(
            FreePartPreset.SHELF_BOARD,
            FreePartPreset.VERTICAL_PARTITION,
            FreePartPreset.BACK_PANEL,
            FreePartPreset.DOOR_HINGED,
            FreePartPreset.GLASS_PANEL
        )
        ProductType.CUSTOM -> when (starterMode) {
            CustomStarterMode.WORKBENCH -> listOf(
                FreePartPreset.TABLE_TOP,
                FreePartPreset.LEG_POST,
                FreePartPreset.RAIL_X,
                FreePartPreset.RAIL_Z,
                FreePartPreset.DRAWER,
                FreePartPreset.SHELF_BOARD
            )
            CustomStarterMode.BOX_FRAME -> listOf(
                FreePartPreset.SHELF_BOARD,
                FreePartPreset.VERTICAL_PARTITION,
                FreePartPreset.BACK_PANEL,
                FreePartPreset.DOOR_HINGED,
                FreePartPreset.DOOR_SLIDING,
                FreePartPreset.DRAWER,
                FreePartPreset.HANGER_ROD,
                FreePartPreset.GLASS_PANEL,
                FreePartPreset.MIRROR_PANEL
            )
            CustomStarterMode.BLANK -> listOf(
                FreePartPreset.SHELF_BOARD,
                FreePartPreset.VERTICAL_PARTITION,
                FreePartPreset.BACK_PANEL,
                FreePartPreset.TABLE_TOP,
                FreePartPreset.LEG_POST,
                FreePartPreset.RAIL_X,
                FreePartPreset.RAIL_Z,
                FreePartPreset.DOOR_HINGED,
                FreePartPreset.DOOR_SLIDING,
                FreePartPreset.DRAWER,
                FreePartPreset.HANGER_ROD,
                FreePartPreset.GLASS_PANEL,
                FreePartPreset.MIRROR_PANEL,
                FreePartPreset.JALI_PANEL
            )
        }
    }

    private data class ProductBayBounds(
        val bayCenterX: Double,
        val bayWidthX: Double,
        val innerMinY: Double,
        val innerMaxY: Double,
        val innerBackZ: Double,
        val innerFrontZ: Double,
        val fullFrontZ: Double,
        val fullWidthX: Double,
        val fullHeightY: Double,
        val bestGapCenterY: Double,
        val tableApronBottomY: Double
    )

    private fun analyzeProductBounds(
        spec: ProductSpec.CustomSpec,
        referenceX: Double? = null,
        excludePartId: String? = null
    ): ProductBayBounds {
        val parts = spec.customParts.filter { it.id != excludePartId }
        val w = spec.overallWidthMm
        val h = spec.overallHeightMm
        val d = spec.overallDepthMm

        val leftSide = parts.filter { it.role == PartRole.SIDE || it.role == PartRole.CHOWKHAT_JAMB }
            .minByOrNull { it.positionMm.x }
        val rightSide = parts.filter { it.role == PartRole.SIDE || it.role == PartRole.CHOWKHAT_JAMB }
            .maxByOrNull { it.positionMm.x }
        val innerMinX = if (leftSide != null && rightSide != null && leftSide.id != rightSide.id) {
            leftSide.positionMm.x + resolveBoundingDimsMm(leftSide).widthX / 2.0
        } else {
            -w / 2.0
        }
        val innerMaxX = if (leftSide != null && rightSide != null && leftSide.id != rightSide.id) {
            rightSide.positionMm.x - resolveBoundingDimsMm(rightSide).widthX / 2.0
        } else {
            w / 2.0
        }

        val bottomBoard = parts.filter { it.role == PartRole.BOTTOM || it.role == PartRole.PLINTH }
            .maxByOrNull { it.positionMm.y + resolveBoundingDimsMm(it).heightY / 2.0 }
        val innerMinY = bottomBoard?.let {
            it.positionMm.y + resolveBoundingDimsMm(it).heightY / 2.0
        } ?: 0.0

        val topBoard = parts.filter { it.role == PartRole.TOP || it.role == PartRole.CHOWKHAT_HEAD || it.role == PartRole.COUNTERTOP || it.role == PartRole.TABLE_TOP }
            .minByOrNull { it.positionMm.y - resolveBoundingDimsMm(it).heightY / 2.0 }
        val innerMaxY = topBoard?.let {
            (it.positionMm.y - resolveBoundingDimsMm(it).heightY / 2.0).coerceAtLeast(innerMinY + 120.0)
        } ?: h

        val backPart = parts.filter { it.role == PartRole.BACK }
            .maxByOrNull { it.positionMm.z + resolveBoundingDimsMm(it).depthZ / 2.0 }
        val innerBackZ = backPart?.let {
            it.positionMm.z + resolveBoundingDimsMm(it).depthZ / 2.0
        } ?: (-d / 2.0)

        val structuralForZ = parts.filter {
            it.role == PartRole.SIDE || it.role == PartRole.TOP || it.role == PartRole.BOTTOM ||
                it.role == PartRole.TABLE_TOP || it.role == PartRole.COUNTERTOP
        }
        val fullFrontZ = structuralForZ.maxOfOrNull {
            it.positionMm.z + resolveBoundingDimsMm(it).depthZ / 2.0
        } ?: (d / 2.0)
        val innerFrontZ = (fullFrontZ - 6.0).coerceAtLeast(innerBackZ + 80.0)

        // Build horizontal X bays divided by vertical partitions
        val partitions = parts.filter { it.role == PartRole.PARTITION }
            .sortedBy { it.positionMm.x }
        val bayIntervals = mutableListOf<Pair<Double, Double>>()
        var cursorX = innerMinX
        partitions.forEach { p ->
            val pb = resolveBoundingDimsMm(p)
            val pLeft = (p.positionMm.x - pb.widthX / 2.0).coerceAtLeast(cursorX)
            val pRight = (p.positionMm.x + pb.widthX / 2.0).coerceAtMost(innerMaxX)
            if (pLeft - cursorX >= 60.0) {
                bayIntervals.add(cursorX to pLeft)
            }
            cursorX = pRight
        }
        if (innerMaxX - cursorX >= 60.0 || bayIntervals.isEmpty()) {
            bayIntervals.add(cursorX to innerMaxX.coerceAtLeast(cursorX + 100.0))
        }

        val chosenBay = if (referenceX != null) {
            bayIntervals.firstOrNull { (a, b) -> referenceX in a..b }
                ?: bayIntervals.minByOrNull { (a, b) -> abs(referenceX - (a + b) * 0.5) }
        } else {
            bayIntervals.maxByOrNull { (a, b) -> b - a }
        } ?: (innerMinX to innerMaxX)

        val bayMinX = chosenBay.first
        val bayMaxX = chosenBay.second
        val bayCenterX = (bayMinX + bayMaxX) * 0.5
        val bayWidthX = (bayMaxX - bayMinX).coerceAtLeast(100.0)

        // Find vertical Y gaps inside chosen bay among horizontal parts
        val horizPartsInBay = parts.filter { p ->
            val pb = resolveBoundingDimsMm(p)
            val px0 = p.positionMm.x - pb.widthX / 2.0
            val px1 = p.positionMm.x + pb.widthX / 2.0
            val overlapsBay = px1 > bayMinX + 20.0 && px0 < bayMaxX - 20.0
            overlapsBay && (p.role == PartRole.SHELF || p.role == PartRole.ROD || p.role == PartRole.DRAWER_FRONT || p.role == PartRole.SEAT)
        }.sortedBy { it.positionMm.y }

        val yCuts = mutableListOf(innerMinY)
        horizPartsInBay.forEach { hp ->
            val hb = resolveBoundingDimsMm(hp)
            yCuts.add((hp.positionMm.y - hb.heightY / 2.0).coerceIn(innerMinY, innerMaxY))
            yCuts.add((hp.positionMm.y + hb.heightY / 2.0).coerceIn(innerMinY, innerMaxY))
        }
        yCuts.add(innerMaxY)
        var bestGapCenterY = (innerMinY + innerMaxY) * 0.5
        var bestGapSize = -1.0
        var i = 0
        while (i + 1 < yCuts.size) {
            val a = yCuts[i]
            val b = yCuts[i + 1]
            if (b - a > bestGapSize) {
                bestGapSize = b - a
                bestGapCenterY = (a + b) * 0.5
            }
            i += 2
        }

        val overallMinX = parts.minOfOrNull { it.positionMm.x - resolveBoundingDimsMm(it).widthX / 2.0 } ?: (-w / 2.0)
        val overallMaxX = parts.maxOfOrNull { it.positionMm.x + resolveBoundingDimsMm(it).widthX / 2.0 } ?: (w / 2.0)
        val overallMaxY = parts.maxOfOrNull { it.positionMm.y + resolveBoundingDimsMm(it).heightY / 2.0 } ?: h

        return ProductBayBounds(
            bayCenterX = bayCenterX,
            bayWidthX = bayWidthX,
            innerMinY = innerMinY,
            innerMaxY = innerMaxY,
            innerBackZ = innerBackZ,
            innerFrontZ = innerFrontZ,
            fullFrontZ = fullFrontZ,
            fullWidthX = (overallMaxX - overallMinX).coerceAtLeast(w),
            fullHeightY = overallMaxY.coerceAtLeast(h),
            bestGapCenterY = bestGapCenterY.coerceIn(innerMinY + 30.0, (innerMaxY - 30.0).coerceAtLeast(innerMinY + 30.0)),
            tableApronBottomY = (innerMaxY - 45.0).coerceAtLeast(150.0)
        )
    }

    fun addPartFromPreset(
        design: DesignModel,
        preset: FreePartPreset,
        rules: List<ShopRule> = emptyList(),
        autoAdjustToProduct: Boolean = true
    ): Pair<ResizeOutcome, String?> {
        val spec = design.spec as? ProductSpec.CustomSpec
            ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension) to null
        val t = spec.primaryThicknessMm.coerceAtLeast(12.0)
        val w = spec.overallWidthMm
        val h = spec.overallHeightMm
        val d = spec.overallDepthMm
        val uid = UUID.randomUUID().toString().take(6)
        val existingCount = spec.customParts.size + 1
        val bounds = analyzeProductBounds(spec)

        val innerDepth = (bounds.innerFrontZ - bounds.innerBackZ).coerceAtLeast(150.0)
        val innerCenterZ = (bounds.innerBackZ + bounds.innerFrontZ) * 0.5
        val innerHeight = (bounds.innerMaxY - bounds.innerMinY).coerceAtLeast(200.0)
        val innerCenterY = (bounds.innerMinY + bounds.innerMaxY) * 0.5
        val manualFrontZ = if (spec.customParts.isEmpty()) 0.0 else bounds.fullFrontZ + 120.0
        val manualY = (h * 0.45).coerceAtLeast(180.0)

        val addedParts: List<WoodPart> = when (preset) {
            FreePartPreset.SHELF_BOARD -> listOf(
                WoodPart(
                    id = "free_shelf_$uid",
                    name = "Custom Shelf $existingCount",
                    groupId = "shelves",
                    role = PartRole.SHELF,
                    lengthMm = if (autoAdjustToProduct) bounds.bayWidthX else (w * 0.5).coerceAtLeast(250.0),
                    widthMm = if (autoAdjustToProduct) innerDepth else (d * 0.6).coerceAtLeast(180.0),
                    thicknessMm = t,
                    positionMm = if (autoAdjustToProduct) {
                        Vector3Mm(bounds.bayCenterX, bounds.bestGapCenterY, innerCenterZ)
                    } else {
                        Vector3Mm(0.0, manualY, manualFrontZ)
                    },
                    rotationDeg = rotationFor(BoardOrientation.FLAT_HORIZONTAL),
                    materialId = spec.primaryMaterialId,
                    materialCategory = MaterialCategory.SHEET,
                    edgeBanding = EdgeBandingSpec(top = true)
                )
            )
            FreePartPreset.VERTICAL_PARTITION -> listOf(
                WoodPart(
                    id = "free_part_$uid",
                    name = "Vertical Partition $existingCount",
                    groupId = "carcass",
                    role = PartRole.PARTITION,
                    lengthMm = if (autoAdjustToProduct) innerHeight else (h * 0.7).coerceAtLeast(300.0),
                    widthMm = if (autoAdjustToProduct) innerDepth else (d * 0.6).coerceAtLeast(180.0),
                    thicknessMm = t,
                    positionMm = if (autoAdjustToProduct) {
                        Vector3Mm(bounds.bayCenterX, innerCenterY, innerCenterZ)
                    } else {
                        Vector3Mm(0.0, (h * 0.35).coerceAtLeast(200.0), manualFrontZ)
                    },
                    rotationDeg = rotationFor(BoardOrientation.UPRIGHT_SIDE),
                    materialId = spec.primaryMaterialId,
                    materialCategory = MaterialCategory.SHEET,
                    edgeBanding = EdgeBandingSpec(left = true)
                )
            )
            FreePartPreset.BACK_PANEL -> listOf(
                WoodPart(
                    id = "free_back_$uid",
                    name = "Back Panel $existingCount",
                    groupId = "carcass",
                    role = PartRole.BACK,
                    lengthMm = if (autoAdjustToProduct) bounds.fullHeightY else h,
                    widthMm = if (autoAdjustToProduct) bounds.fullWidthX else w,
                    thicknessMm = 6.0,
                    positionMm = if (autoAdjustToProduct) {
                        Vector3Mm(0.0, bounds.fullHeightY / 2.0, -d / 2.0 + 3.0)
                    } else {
                        Vector3Mm(0.0, h / 2.0, manualFrontZ)
                    },
                    rotationDeg = rotationFor(BoardOrientation.UPRIGHT_FRONT),
                    materialId = "sheet_mdf_6",
                    materialCategory = MaterialCategory.SHEET,
                    grainDirection = GrainDirection.NONE
                )
            )
            FreePartPreset.LEG_POST -> listOf(
                WoodPart(
                    id = "free_leg_$uid",
                    name = "Solid Leg $existingCount",
                    groupId = "legs",
                    role = PartRole.LEG,
                    lengthMm = if (autoAdjustToProduct) bounds.innerMaxY.coerceIn(120.0, 900.0) else 730.0.coerceAtMost(h),
                    widthMm = 63.5,
                    thicknessMm = 63.5,
                    positionMm = if (autoAdjustToProduct) {
                        val legH = bounds.innerMaxY.coerceIn(120.0, 900.0)
                        Vector3Mm(bounds.bayCenterX, legH / 2.0, bounds.fullFrontZ - 50.0)
                    } else {
                        val legH = 730.0.coerceAtMost(h)
                        Vector3Mm(0.0, legH / 2.0, manualFrontZ)
                    },
                    rotationDeg = rotationFor(BoardOrientation.UPRIGHT_FRONT),
                    materialId = "wood_sheesham",
                    materialCategory = MaterialCategory.SOLID_WOOD
                )
            )
            FreePartPreset.RAIL_X -> listOf(
                WoodPart(
                    id = "free_railx_$uid",
                    name = "Cross Rail $existingCount",
                    groupId = "rails",
                    role = PartRole.APRON_RAIL,
                    lengthMm = if (autoAdjustToProduct) bounds.bayWidthX else (w * 0.6).coerceAtLeast(250.0),
                    widthMm = 80.0,
                    thicknessMm = 22.0,
                    positionMm = if (autoAdjustToProduct) {
                        Vector3Mm(bounds.bayCenterX, bounds.tableApronBottomY, bounds.fullFrontZ - 11.0)
                    } else {
                        Vector3Mm(0.0, manualY, manualFrontZ)
                    },
                    rotationDeg = rotationFor(BoardOrientation.RAIL_X),
                    materialId = "wood_sheesham",
                    materialCategory = MaterialCategory.SOLID_WOOD
                )
            )
            FreePartPreset.RAIL_Z -> listOf(
                WoodPart(
                    id = "free_railz_$uid",
                    name = "Side Rail $existingCount",
                    groupId = "rails",
                    role = PartRole.APRON_RAIL,
                    lengthMm = if (autoAdjustToProduct) innerDepth else (d * 0.6).coerceAtLeast(180.0),
                    widthMm = 80.0,
                    thicknessMm = 22.0,
                    positionMm = if (autoAdjustToProduct) {
                        Vector3Mm(bounds.bayCenterX - bounds.bayWidthX / 2.0 + 11.0, bounds.tableApronBottomY, innerCenterZ)
                    } else {
                        Vector3Mm(0.0, manualY, manualFrontZ)
                    },
                    rotationDeg = rotationFor(BoardOrientation.RAIL_Z),
                    materialId = "wood_sheesham",
                    materialCategory = MaterialCategory.SOLID_WOOD
                )
            )
            FreePartPreset.DOOR_HINGED, FreePartPreset.DOOR_SLIDING -> {
                val isSliding = preset == FreePartPreset.DOOR_SLIDING
                val doorH = if (autoAdjustToProduct) (innerHeight - 4.0).coerceAtLeast(250.0) else (h * 0.7).coerceAtLeast(300.0)
                val doorW = if (autoAdjustToProduct) {
                    (bounds.bayWidthX - 4.0).coerceIn(220.0, 680.0)
                } else {
                    (w / 2.0 - 4.0).coerceIn(250.0, 650.0)
                }
                listOf(
                    WoodPart(
                        id = "free_door_$uid",
                        name = if (isSliding) "Sliding Door $existingCount" else "Hinged Door $existingCount",
                        groupId = "doors",
                        role = PartRole.DOOR,
                        lengthMm = doorH,
                        widthMm = doorW,
                        thicknessMm = t,
                        positionMm = if (autoAdjustToProduct) {
                            Vector3Mm(bounds.bayCenterX, innerCenterY, bounds.fullFrontZ + t / 2.0 + 2.0)
                        } else {
                            Vector3Mm(0.0, doorH / 2.0, manualFrontZ)
                        },
                        rotationDeg = rotationFor(BoardOrientation.UPRIGHT_FRONT),
                        materialId = "sheet_laminate_19",
                        materialCategory = MaterialCategory.SHEET,
                        edgeBanding = EdgeBandingSpec(top = true, bottom = true, left = true, right = true),
                        openHingeLeft = true,
                        isSlidingDoor = isSliding
                    )
                )
            }
            FreePartPreset.DRAWER -> {
                val drwW = if (autoAdjustToProduct) (bounds.bayWidthX - 24.0).coerceAtLeast(180.0) else (w / 2.0 - 24.0).coerceIn(250.0, 650.0)
                val drwH = 180.0
                val drwD = if (autoAdjustToProduct) (innerDepth - 30.0).coerceAtLeast(150.0) else (d - 60.0).coerceAtLeast(180.0)
                val grp = "free_drw_$uid"
                val cy = if (autoAdjustToProduct) {
                    bounds.bestGapCenterY.coerceIn(bounds.innerMinY + drwH / 2.0 + 10.0, (bounds.innerMaxY - drwH / 2.0).coerceAtLeast(bounds.innerMinY + drwH / 2.0 + 10.0))
                } else {
                    (drwH / 2.0 + t + 40.0).coerceAtMost(h - drwH)
                }
                val cx = if (autoAdjustToProduct) bounds.bayCenterX else 0.0
                val cz = if (autoAdjustToProduct) innerCenterZ else manualFrontZ
                val frontZ = if (autoAdjustToProduct) bounds.fullFrontZ + t / 2.0 else cz + drwD / 2.0
                listOf(
                    WoodPart(
                        id = "free_drw_front_$uid",
                        name = "Drawer $existingCount Front",
                        groupId = grp,
                        role = PartRole.DRAWER_FRONT,
                        lengthMm = drwW + 16.0,
                        widthMm = drwH,
                        thicknessMm = t,
                        positionMm = Vector3Mm(cx, cy, frontZ),
                        rotationDeg = rotationFor(BoardOrientation.RAIL_X),
                        materialId = "sheet_laminate_19",
                        materialCategory = MaterialCategory.SHEET,
                        edgeBanding = EdgeBandingSpec(top = true, bottom = true, left = true, right = true)
                    ),
                    WoodPart(
                        id = "free_drw_l_$uid",
                        name = "Drawer $existingCount Left Side",
                        groupId = grp,
                        role = PartRole.DRAWER_SIDE,
                        lengthMm = drwD,
                        widthMm = drwH - 25.0,
                        thicknessMm = 12.0,
                        positionMm = Vector3Mm(cx - drwW / 2.0 + 6.0, cy, cz),
                        rotationDeg = rotationFor(BoardOrientation.RAIL_Z),
                        materialId = spec.primaryMaterialId,
                        materialCategory = MaterialCategory.SHEET
                    ),
                    WoodPart(
                        id = "free_drw_r_$uid",
                        name = "Drawer $existingCount Right Side",
                        groupId = grp,
                        role = PartRole.DRAWER_SIDE,
                        lengthMm = drwD,
                        widthMm = drwH - 25.0,
                        thicknessMm = 12.0,
                        positionMm = Vector3Mm(cx + drwW / 2.0 - 6.0, cy, cz),
                        rotationDeg = rotationFor(BoardOrientation.RAIL_Z),
                        materialId = spec.primaryMaterialId,
                        materialCategory = MaterialCategory.SHEET
                    ),
                    WoodPart(
                        id = "free_drw_bot_$uid",
                        name = "Drawer $existingCount Bottom",
                        groupId = grp,
                        role = PartRole.DRAWER_BOTTOM,
                        lengthMm = drwW,
                        widthMm = drwD,
                        thicknessMm = 6.0,
                        positionMm = Vector3Mm(cx, cy - drwH / 2.0 + 12.0, cz),
                        rotationDeg = rotationFor(BoardOrientation.FLAT_HORIZONTAL),
                        materialId = "sheet_mdf_6",
                        materialCategory = MaterialCategory.SHEET,
                        grainDirection = GrainDirection.NONE
                    )
                )
            }
            FreePartPreset.HANGER_ROD -> listOf(
                WoodPart(
                    id = "free_rod_$uid",
                    name = "Hanger Rod $existingCount",
                    groupId = "hardware",
                    role = PartRole.ROD,
                    lengthMm = if (autoAdjustToProduct) (bounds.bayWidthX - 6.0).coerceAtLeast(180.0) else (w - 2 * t - 10.0).coerceAtLeast(200.0),
                    widthMm = 25.0,
                    thicknessMm = 25.0,
                    positionMm = if (autoAdjustToProduct) {
                        Vector3Mm(bounds.bayCenterX, (bounds.innerMaxY - 80.0).coerceAtLeast(bounds.bestGapCenterY), innerCenterZ)
                    } else {
                        Vector3Mm(0.0, h * 0.78, manualFrontZ)
                    },
                    rotationDeg = rotationFor(BoardOrientation.RAIL_X),
                    materialId = "hw_hanger_rod",
                    materialCategory = MaterialCategory.HARDWARE,
                    grainDirection = GrainDirection.NONE
                )
            )
            FreePartPreset.GLASS_PANEL, FreePartPreset.MIRROR_PANEL, FreePartPreset.JALI_PANEL -> {
                val (matId, matCat, label) = when (preset) {
                    FreePartPreset.MIRROR_PANEL -> Triple("mirror_5", MaterialCategory.MIRROR, "Mirror Panel")
                    FreePartPreset.JALI_PANEL -> Triple("jali_ms_grill", MaterialCategory.JALI, "Jali Panel")
                    else -> Triple("glass_clear_6", MaterialCategory.GLASS, "Glass Panel")
                }
                val panelH = if (autoAdjustToProduct) (innerHeight * 0.55).coerceAtLeast(240.0) else (h * 0.5).coerceAtLeast(250.0)
                val panelW = if (autoAdjustToProduct) (bounds.bayWidthX - 24.0).coerceAtLeast(180.0) else (w * 0.45).coerceAtLeast(200.0)
                listOf(
                    WoodPart(
                        id = "free_special_$uid",
                        name = "$label $existingCount",
                        groupId = "panels",
                        role = PartRole.DOOR_PANEL,
                        lengthMm = panelH,
                        widthMm = panelW,
                        thicknessMm = 6.0,
                        positionMm = if (autoAdjustToProduct) {
                            Vector3Mm(bounds.bayCenterX, innerCenterY, bounds.fullFrontZ + 4.0)
                        } else {
                            Vector3Mm(0.0, panelH / 2.0 + 100.0, manualFrontZ)
                        },
                        rotationDeg = rotationFor(BoardOrientation.UPRIGHT_FRONT),
                        materialId = matId,
                        materialCategory = matCat,
                        grainDirection = GrainDirection.NONE
                    )
                )
            }
            FreePartPreset.TABLE_TOP -> listOf(
                WoodPart(
                    id = "free_top_$uid",
                    name = "Table Top $existingCount",
                    groupId = "top",
                    role = PartRole.TABLE_TOP,
                    lengthMm = bounds.fullWidthX.coerceAtLeast(400.0),
                    widthMm = d.coerceAtLeast(300.0),
                    thicknessMm = t.coerceAtLeast(25.4),
                    positionMm = if (autoAdjustToProduct) {
                        Vector3Mm(0.0, h - t.coerceAtLeast(25.4) / 2.0, 0.0)
                    } else {
                        Vector3Mm(0.0, manualY, manualFrontZ)
                    },
                    rotationDeg = rotationFor(BoardOrientation.FLAT_HORIZONTAL),
                    materialId = "wood_sheesham",
                    materialCategory = MaterialCategory.SOLID_WOOD
                )
            )
            FreePartPreset.COUNTERTOP_SLAB -> listOf(
                WoodPart(
                    id = "free_counter_$uid",
                    name = "Countertop Slab $existingCount",
                    groupId = "countertop",
                    role = PartRole.COUNTERTOP,
                    lengthMm = (bounds.fullWidthX + 40.0).coerceAtLeast(450.0),
                    widthMm = (d + 25.0).coerceAtLeast(350.0),
                    thicknessMm = 32.0,
                    positionMm = if (autoAdjustToProduct) {
                        Vector3Mm(0.0, bounds.fullHeightY + 16.0, 12.5)
                    } else {
                        Vector3Mm(0.0, manualY, manualFrontZ)
                    },
                    rotationDeg = rotationFor(BoardOrientation.FLAT_HORIZONTAL),
                    materialId = "sheet_laminate_19",
                    materialCategory = MaterialCategory.SHEET,
                    edgeBanding = EdgeBandingSpec(top = true, left = true, right = true)
                )
            )
            FreePartPreset.BED_SLAT -> listOf(
                WoodPart(
                    id = "free_slat_$uid",
                    name = "Bed Slat $existingCount",
                    groupId = "slats",
                    role = PartRole.SLAT,
                    lengthMm = (w - 60.0).coerceAtLeast(600.0),
                    widthMm = 90.0,
                    thicknessMm = 22.0,
                    positionMm = if (autoAdjustToProduct) Vector3Mm(0.0, 381.0, 0.0) else Vector3Mm(0.0, 381.0, manualFrontZ),
                    rotationDeg = rotationFor(BoardOrientation.FLAT_HORIZONTAL),
                    materialId = "wood_sheesham",
                    materialCategory = MaterialCategory.SOLID_WOOD
                )
            )
            FreePartPreset.HEADBOARD_PANEL -> listOf(
                WoodPart(
                    id = "free_head_$uid",
                    name = "Headboard Panel $existingCount",
                    groupId = "headboard",
                    role = PartRole.HEADBOARD,
                    lengthMm = (w - 80.0).coerceAtLeast(600.0),
                    widthMm = (h * 0.45).coerceAtLeast(350.0),
                    thicknessMm = t.coerceAtLeast(19.0),
                    positionMm = if (autoAdjustToProduct) Vector3Mm(0.0, h * 0.6, -d / 2.0 + 30.0) else Vector3Mm(0.0, h * 0.45, manualFrontZ),
                    rotationDeg = rotationFor(BoardOrientation.RAIL_X),
                    materialId = spec.primaryMaterialId,
                    materialCategory = MaterialCategory.SHEET,
                    edgeBanding = EdgeBandingSpec(top = true, left = true, right = true)
                )
            )
            FreePartPreset.CHAIR_SEAT -> listOf(
                WoodPart(
                    id = "free_seat_$uid",
                    name = "Seat Board $existingCount",
                    groupId = "seat",
                    role = PartRole.SEAT,
                    lengthMm = w.coerceAtLeast(320.0),
                    widthMm = d.coerceAtLeast(320.0),
                    thicknessMm = t.coerceAtLeast(25.4),
                    positionMm = if (autoAdjustToProduct) Vector3Mm(0.0, (h * 0.5).coerceAtLeast(420.0), 0.0) else Vector3Mm(0.0, 450.0, manualFrontZ),
                    rotationDeg = rotationFor(BoardOrientation.FLAT_HORIZONTAL),
                    materialId = "wood_sheesham",
                    materialCategory = MaterialCategory.SOLID_WOOD
                )
            )
            FreePartPreset.CHAIR_BACKREST -> listOf(
                WoodPart(
                    id = "free_backrest_$uid",
                    name = "Backrest Slat $existingCount",
                    groupId = "backrest",
                    role = PartRole.BACKREST,
                    lengthMm = (w - 60.0).coerceAtLeast(260.0),
                    widthMm = 95.0,
                    thicknessMm = 22.0,
                    positionMm = if (autoAdjustToProduct) Vector3Mm(0.0, h * 0.78, -d / 2.0 + 22.0) else Vector3Mm(0.0, manualY, manualFrontZ),
                    rotationDeg = rotationFor(BoardOrientation.RAIL_X),
                    materialId = "wood_sheesham",
                    materialCategory = MaterialCategory.SOLID_WOOD
                )
            )
            FreePartPreset.GRILL_BAR -> listOf(
                WoodPart(
                    id = "free_grill_$uid",
                    name = "Safety Grill Bar $existingCount",
                    groupId = "grill",
                    role = PartRole.GRILL_BAR,
                    lengthMm = (bounds.bayWidthX - 20.0).coerceAtLeast(220.0),
                    widthMm = 18.0,
                    thicknessMm = 18.0,
                    positionMm = if (autoAdjustToProduct) Vector3Mm(bounds.bayCenterX, bounds.bestGapCenterY, innerCenterZ) else Vector3Mm(0.0, manualY, manualFrontZ),
                    rotationDeg = rotationFor(BoardOrientation.RAIL_X),
                    materialId = "jali_ms_grill",
                    materialCategory = MaterialCategory.JALI,
                    grainDirection = GrainDirection.NONE
                )
            )
        }

        val updatedSpec = spec.copy(customParts = spec.customParts + addedParts)
        val rebuilt = DesignTemplateGenerator.rebuildDesign(design.copy(spec = updatedSpec))
        val firstAddedId = addedParts.firstOrNull()?.id
        return ResizeOutcome.Success(rebuilt, RuleValidator.validateDesign(rebuilt, rules)) to firstAddedId
    }

    /**
     * 3ds Max-style basic building block & material creator for building models piece-by-piece.
     */
    fun addPrimitivePart(
        design: DesignModel,
        primitive: FreePrimitiveType,
        rules: List<ShopRule> = emptyList(),
        autoAdjustToProduct: Boolean = true
    ): Pair<ResizeOutcome, String?> {
        val spec = design.spec as? ProductSpec.CustomSpec
            ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension) to null
        val uid = UUID.randomUUID().toString().take(6)
        val idx = spec.customParts.size + 1
        val bounds = analyzeProductBounds(spec)
        val innerDepth = (bounds.innerFrontZ - bounds.innerBackZ).coerceAtLeast(180.0)
        val innerCenterZ = (bounds.innerBackZ + bounds.innerFrontZ) * 0.5
        val manualFrontZ = if (spec.customParts.isEmpty()) 0.0 else bounds.fullFrontZ + 120.0
        val defaultLen = if (autoAdjustToProduct) bounds.bayWidthX.coerceAtLeast(250.0) else 600.0
        val defaultDepth = if (autoAdjustToProduct) innerDepth else 380.0

        val part = when (primitive) {
            FreePrimitiveType.LENGTH_TIMBER -> WoodPart(
                id = "free_prim_$uid",
                name = "Wood Length $idx",
                groupId = "timber",
                role = PartRole.APRON_RAIL,
                lengthMm = defaultLen,
                widthMm = 76.2, // 3 in
                thicknessMm = 38.1, // 1.5 in
                positionMm = if (autoAdjustToProduct) {
                    Vector3Mm(bounds.bayCenterX, bounds.bestGapCenterY, bounds.fullFrontZ - 19.0)
                } else {
                    Vector3Mm(0.0, 450.0, manualFrontZ)
                },
                rotationDeg = rotationFor(BoardOrientation.RAIL_X),
                materialId = "wood_sheesham",
                materialCategory = MaterialCategory.SOLID_WOOD
            )
            FreePrimitiveType.POST_LEG -> {
                val postH = if (autoAdjustToProduct) bounds.innerMaxY.coerceIn(200.0, 1200.0) else 762.0
                WoodPart(
                    id = "free_prim_$uid",
                    name = "Wood Post $idx",
                    groupId = "legs",
                    role = PartRole.LEG,
                    lengthMm = postH,
                    widthMm = 63.5,
                    thicknessMm = 63.5,
                    positionMm = if (autoAdjustToProduct) {
                        Vector3Mm(bounds.bayCenterX, postH / 2.0, bounds.fullFrontZ - 35.0)
                    } else {
                        Vector3Mm(0.0, postH / 2.0, manualFrontZ)
                    },
                    rotationDeg = rotationFor(BoardOrientation.UPRIGHT_FRONT),
                    materialId = "wood_diyar",
                    materialCategory = MaterialCategory.SOLID_WOOD
                )
            }
            FreePrimitiveType.PLYWOOD_SHEET -> WoodPart(
                id = "free_prim_$uid",
                name = "Plywood Board $idx",
                groupId = "sheets",
                role = PartRole.SHELF,
                lengthMm = defaultLen,
                widthMm = defaultDepth,
                thicknessMm = 19.0,
                positionMm = if (autoAdjustToProduct) {
                    Vector3Mm(bounds.bayCenterX, bounds.bestGapCenterY, innerCenterZ)
                } else {
                    Vector3Mm(0.0, 500.0, manualFrontZ)
                },
                rotationDeg = rotationFor(BoardOrientation.FLAT_HORIZONTAL),
                materialId = "sheet_plywood_19",
                materialCategory = MaterialCategory.SHEET,
                edgeBanding = EdgeBandingSpec(top = true)
            )
            FreePrimitiveType.MDF_SHEET -> WoodPart(
                id = "free_prim_$uid",
                name = "MDF Sheet $idx",
                groupId = "sheets",
                role = PartRole.SHELF,
                lengthMm = defaultLen,
                widthMm = defaultDepth,
                thicknessMm = 16.0,
                positionMm = if (autoAdjustToProduct) {
                    Vector3Mm(bounds.bayCenterX, bounds.bestGapCenterY, innerCenterZ)
                } else {
                    Vector3Mm(0.0, 500.0, manualFrontZ)
                },
                rotationDeg = rotationFor(BoardOrientation.FLAT_HORIZONTAL),
                materialId = "sheet_mdf_16",
                materialCategory = MaterialCategory.SHEET,
                edgeBanding = EdgeBandingSpec(top = true)
            )
            FreePrimitiveType.LAMINATE_UV_SHEET -> WoodPart(
                id = "free_prim_$uid",
                name = "UV / Laminate Panel $idx",
                groupId = "sheets",
                role = PartRole.DOOR,
                lengthMm = if (autoAdjustToProduct) (bounds.innerMaxY - bounds.innerMinY).coerceAtLeast(300.0) else 700.0,
                widthMm = if (autoAdjustToProduct) (bounds.bayWidthX - 4.0).coerceAtLeast(240.0) else 450.0,
                thicknessMm = 19.0,
                positionMm = if (autoAdjustToProduct) {
                    Vector3Mm(bounds.bayCenterX, (bounds.innerMinY + bounds.innerMaxY) * 0.5, bounds.fullFrontZ + 10.0)
                } else {
                    Vector3Mm(0.0, 450.0, manualFrontZ)
                },
                rotationDeg = rotationFor(BoardOrientation.UPRIGHT_FRONT),
                materialId = "sheet_laminate_19",
                materialCategory = MaterialCategory.SHEET,
                edgeBanding = EdgeBandingSpec(top = true, bottom = true, left = true, right = true)
            )
            FreePrimitiveType.PVC_SHEET -> WoodPart(
                id = "free_prim_$uid",
                name = "PVC / WPC Sheet $idx",
                groupId = "sheets",
                role = PartRole.SHELF,
                lengthMm = defaultLen,
                widthMm = defaultDepth,
                thicknessMm = 16.0,
                positionMm = if (autoAdjustToProduct) {
                    Vector3Mm(bounds.bayCenterX, bounds.bestGapCenterY, innerCenterZ)
                } else {
                    Vector3Mm(0.0, 500.0, manualFrontZ)
                },
                rotationDeg = rotationFor(BoardOrientation.FLAT_HORIZONTAL),
                materialId = "sheet_pvc_16",
                materialCategory = MaterialCategory.SHEET,
                edgeBanding = EdgeBandingSpec(top = true)
            )
            FreePrimitiveType.PVC_TRIM_STRIP -> WoodPart(
                id = "free_prim_$uid",
                name = "PVC Patti / Trim $idx",
                groupId = "trim",
                role = PartRole.STRETCHER_RAIL,
                lengthMm = defaultLen,
                widthMm = 25.0,
                thicknessMm = 6.0,
                positionMm = if (autoAdjustToProduct) {
                    Vector3Mm(bounds.bayCenterX, bounds.bestGapCenterY, bounds.fullFrontZ + 3.0)
                } else {
                    Vector3Mm(0.0, 450.0, manualFrontZ)
                },
                rotationDeg = rotationFor(BoardOrientation.RAIL_X),
                materialId = "sheet_pvc_16",
                materialCategory = MaterialCategory.SHEET,
                grainDirection = GrainDirection.NONE
            )
            FreePrimitiveType.BACK_SHEET_6MM -> WoodPart(
                id = "free_prim_$uid",
                name = "6mm Back Sheet $idx",
                groupId = "carcass",
                role = PartRole.BACK,
                lengthMm = if (autoAdjustToProduct) bounds.fullHeightY else 1200.0,
                widthMm = if (autoAdjustToProduct) bounds.fullWidthX else 900.0,
                thicknessMm = 6.0,
                positionMm = if (autoAdjustToProduct) {
                    Vector3Mm(0.0, bounds.fullHeightY / 2.0, -spec.overallDepthMm / 2.0 + 3.0)
                } else {
                    Vector3Mm(0.0, 600.0, manualFrontZ)
                },
                rotationDeg = rotationFor(BoardOrientation.UPRIGHT_FRONT),
                materialId = "sheet_mdf_6",
                materialCategory = MaterialCategory.SHEET,
                grainDirection = GrainDirection.NONE
            )
            FreePrimitiveType.GLASS_PANEL -> WoodPart(
                id = "free_prim_$uid",
                name = "Glass Panel $idx",
                groupId = "panels",
                role = PartRole.DOOR_PANEL,
                lengthMm = if (autoAdjustToProduct) ((bounds.innerMaxY - bounds.innerMinY) * 0.55).coerceAtLeast(250.0) else 600.0,
                widthMm = if (autoAdjustToProduct) (bounds.bayWidthX - 16.0).coerceAtLeast(200.0) else 450.0,
                thicknessMm = 6.0,
                positionMm = if (autoAdjustToProduct) {
                    Vector3Mm(bounds.bayCenterX, (bounds.innerMinY + bounds.innerMaxY) * 0.5, bounds.fullFrontZ + 4.0)
                } else {
                    Vector3Mm(0.0, 450.0, manualFrontZ)
                },
                rotationDeg = rotationFor(BoardOrientation.UPRIGHT_FRONT),
                materialId = "glass_clear_6",
                materialCategory = MaterialCategory.GLASS,
                grainDirection = GrainDirection.NONE
            )
            FreePrimitiveType.MIRROR_PANEL -> WoodPart(
                id = "free_prim_$uid",
                name = "Mirror Panel $idx",
                groupId = "panels",
                role = PartRole.DOOR_PANEL,
                lengthMm = if (autoAdjustToProduct) ((bounds.innerMaxY - bounds.innerMinY) * 0.7).coerceAtLeast(300.0) else 900.0,
                widthMm = if (autoAdjustToProduct) (bounds.bayWidthX - 24.0).coerceAtLeast(200.0) else 450.0,
                thicknessMm = 5.0,
                positionMm = if (autoAdjustToProduct) {
                    Vector3Mm(bounds.bayCenterX, (bounds.innerMinY + bounds.innerMaxY) * 0.5, bounds.fullFrontZ + 5.0)
                } else {
                    Vector3Mm(0.0, 600.0, manualFrontZ)
                },
                rotationDeg = rotationFor(BoardOrientation.UPRIGHT_FRONT),
                materialId = "mirror_5",
                materialCategory = MaterialCategory.MIRROR,
                grainDirection = GrainDirection.NONE
            )
            FreePrimitiveType.JALI_PANEL -> WoodPart(
                id = "free_prim_$uid",
                name = "Jali / Mesh Panel $idx",
                groupId = "panels",
                role = PartRole.DOOR_PANEL,
                lengthMm = if (autoAdjustToProduct) ((bounds.innerMaxY - bounds.innerMinY) * 0.5).coerceAtLeast(250.0) else 600.0,
                widthMm = if (autoAdjustToProduct) (bounds.bayWidthX - 20.0).coerceAtLeast(200.0) else 450.0,
                thicknessMm = 6.0,
                positionMm = if (autoAdjustToProduct) {
                    Vector3Mm(bounds.bayCenterX, (bounds.innerMinY + bounds.innerMaxY) * 0.5, bounds.fullFrontZ + 4.0)
                } else {
                    Vector3Mm(0.0, 450.0, manualFrontZ)
                },
                rotationDeg = rotationFor(BoardOrientation.UPRIGHT_FRONT),
                materialId = "jali_ms_grill",
                materialCategory = MaterialCategory.JALI,
                grainDirection = GrainDirection.NONE
            )
            FreePrimitiveType.HARDWARE_ROD -> WoodPart(
                id = "free_prim_$uid",
                name = "SS Rod / Pipe $idx",
                groupId = "hardware",
                role = PartRole.ROD,
                lengthMm = if (autoAdjustToProduct) (bounds.bayWidthX - 6.0).coerceAtLeast(180.0) else 600.0,
                widthMm = 25.0,
                thicknessMm = 25.0,
                positionMm = if (autoAdjustToProduct) {
                    Vector3Mm(bounds.bayCenterX, (bounds.innerMaxY - 80.0).coerceAtLeast(bounds.bestGapCenterY), innerCenterZ)
                } else {
                    Vector3Mm(0.0, 600.0, manualFrontZ)
                },
                rotationDeg = rotationFor(BoardOrientation.RAIL_X),
                materialId = "hw_hanger_rod",
                materialCategory = MaterialCategory.HARDWARE,
                grainDirection = GrainDirection.NONE
            )
        }

        val updatedSpec = spec.copy(customParts = spec.customParts + part)
        val rebuilt = DesignTemplateGenerator.rebuildDesign(design.copy(spec = updatedSpec))
        return ResizeOutcome.Success(rebuilt, RuleValidator.validateDesign(rebuilt, rules)) to part.id
    }

    /**
     * Automatically sizes and snaps a selected part to fit cleanly inside the product's enclosing bay / carcass.
     */
    fun autoAdjustPartToProduct(
        design: DesignModel,
        partId: String,
        rules: List<ShopRule> = emptyList()
    ): ResizeOutcome {
        val spec = design.spec as? ProductSpec.CustomSpec
            ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        val part = spec.customParts.firstOrNull { it.id == partId }
            ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        if (part.isLocked) {
            return ResizeOutcome.Blocked(ResizeBlockedReason.PartIsLocked(part.name))
        }

        val bounds = analyzeProductBounds(spec, referenceX = part.positionMm.x, excludePartId = partId)
        val box = resolveBoundingDimsMm(part)
        val innerDepth = (bounds.innerFrontZ - bounds.innerBackZ).coerceAtLeast(120.0)
        val innerCenterZ = (bounds.innerBackZ + bounds.innerFrontZ) * 0.5
        val innerHeight = (bounds.innerMaxY - bounds.innerMinY).coerceAtLeast(180.0)
        val innerCenterY = (bounds.innerMinY + bounds.innerMaxY) * 0.5
        val orientation = getOrientation(part)

        var newLen = part.lengthMm
        var newWid = part.widthMm
        var nx = part.positionMm.x
        var ny = part.positionMm.y
        var nz = part.positionMm.z

        when (part.role) {
            PartRole.SHELF, PartRole.TOP, PartRole.BOTTOM -> {
                newLen = bounds.bayWidthX
                newWid = innerDepth
                nx = bounds.bayCenterX
                nz = innerCenterZ
                ny = when (part.role) {
                    PartRole.TOP -> (spec.overallHeightMm - part.thicknessMm / 2.0).coerceAtLeast(box.heightY / 2.0)
                    PartRole.BOTTOM -> part.thicknessMm / 2.0
                    else -> bounds.bestGapCenterY
                }
            }
            PartRole.PARTITION, PartRole.SIDE -> {
                if (orientation == BoardOrientation.UPRIGHT_SIDE) {
                    newLen = innerHeight
                    newWid = innerDepth
                }
                nx = bounds.bayCenterX
                ny = innerCenterY
                nz = innerCenterZ
            }
            PartRole.BACK -> {
                newLen = bounds.fullHeightY
                newWid = bounds.fullWidthX
                nx = 0.0
                ny = bounds.fullHeightY / 2.0
                nz = -spec.overallDepthMm / 2.0 + part.thicknessMm / 2.0
            }
            PartRole.DOOR -> {
                newLen = (innerHeight - 4.0).coerceAtLeast(220.0)
                newWid = (bounds.bayWidthX - 4.0).coerceAtLeast(180.0)
                nx = bounds.bayCenterX
                ny = innerCenterY
                nz = bounds.fullFrontZ + part.thicknessMm / 2.0 + 2.0
            }
            PartRole.ROD -> {
                newLen = (bounds.bayWidthX - 6.0).coerceAtLeast(150.0)
                nx = bounds.bayCenterX
                ny = (bounds.innerMaxY - 80.0).coerceAtLeast(bounds.bestGapCenterY)
                nz = innerCenterZ
            }
            PartRole.LEG -> {
                newLen = bounds.innerMaxY.coerceIn(120.0, spec.overallHeightMm)
                ny = newLen / 2.0
                nx = bounds.bayCenterX
            }
            PartRole.APRON_RAIL, PartRole.STRETCHER_RAIL -> {
                if (orientation == BoardOrientation.RAIL_Z) {
                    newLen = innerDepth
                    nz = innerCenterZ
                } else {
                    newLen = bounds.bayWidthX
                    nx = bounds.bayCenterX
                    nz = bounds.fullFrontZ - part.thicknessMm / 2.0
                }
            }
            PartRole.DOOR_PANEL -> {
                newLen = (innerHeight - 16.0).coerceAtLeast(200.0)
                newWid = (bounds.bayWidthX - 16.0).coerceAtLeast(180.0)
                nx = bounds.bayCenterX
                ny = innerCenterY
                nz = bounds.fullFrontZ + part.thicknessMm / 2.0 + 2.0
            }
            else -> {
                // Fit within bay and snap Z/Y cleanly
                if (orientation == BoardOrientation.FLAT_HORIZONTAL) {
                    newLen = bounds.bayWidthX
                    newWid = innerDepth
                    nx = bounds.bayCenterX
                    ny = bounds.bestGapCenterY
                    nz = innerCenterZ
                } else {
                    nx = bounds.bayCenterX
                    ny = bounds.bestGapCenterY.coerceAtLeast(box.heightY / 2.0)
                    nz = innerCenterZ
                }
            }
        }

        return updatePartGeometry(
            design = design,
            partId = partId,
            lengthMm = newLen,
            widthMm = newWid,
            xMm = nx,
            yMm = ny.coerceAtLeast(box.heightY / 2.0),
            zMm = nz,
            applyGridSnap = false,
            rules = rules
        )
    }

    /**
     * Moves a part directly in 3D space (used by 3D drag gizmo), applying floor clamping and magnetic face snap.
     */
    fun movePartTo(
        design: DesignModel,
        partId: String,
        xMm: Double,
        yMm: Double,
        zMm: Double,
        rules: List<ShopRule> = emptyList()
    ): ResizeOutcome {
        val spec = design.spec as? ProductSpec.CustomSpec
            ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        val part = spec.customParts.firstOrNull { it.id == partId }
            ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        if (part.isLocked) {
            return ResizeOutcome.Blocked(ResizeBlockedReason.PartIsLocked(part.name))
        }
        val box = resolveBoundingDimsMm(part)
        val clampedY = yMm.coerceAtLeast(box.heightY / 2.0)
        val candidate = Vector3Mm(xMm, clampedY, zMm)
        val snapped = if (spec.snapEnabled) {
            applyMagneticFaceSnap(
                targetId = part.id,
                box = box,
                candidate = candidate,
                others = spec.customParts.filter { it.id != part.id },
                dxMoved = abs(xMm - part.positionMm.x) > 0.5,
                dyMoved = abs(clampedY - part.positionMm.y) > 0.5,
                dzMoved = abs(zMm - part.positionMm.z) > 0.5,
                thresholdMm = 15.0
            )
        } else {
            candidate
        }

        return updatePartGeometry(
            design = design,
            partId = partId,
            xMm = snapped.x,
            yMm = snapped.y.coerceAtLeast(box.heightY / 2.0),
            zMm = snapped.z,
            applyGridSnap = false,
            rules = rules
        )
    }

    fun resizePartByBoundingBox(
        design: DesignModel,
        partId: String,
        newBoxWidthX: Double,
        newBoxHeightY: Double,
        newBoxDepthZ: Double,
        newCenterX: Double,
        newCenterY: Double,
        newCenterZ: Double,
        rules: List<ShopRule> = emptyList()
    ): ResizeOutcome {
        val spec = design.spec as? ProductSpec.CustomSpec
            ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        val target = spec.customParts.firstOrNull { it.id == partId }
            ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        if (target.isLocked) {
            return ResizeOutcome.Blocked(ResizeBlockedReason.PartIsLocked(target.name))
        }

        val safeX = newBoxWidthX.coerceAtLeast(6.0)
        val safeY = newBoxHeightY.coerceAtLeast(6.0)
        val safeZ = newBoxDepthZ.coerceAtLeast(6.0)

        val rx90 = abs(target.rotationDeg.rx - 90.0) < 1.0
        val ry90 = abs(target.rotationDeg.ry - 90.0) < 1.0
        val rz90 = abs(target.rotationDeg.rz - 90.0) < 1.0

        val (newLen, newWid, newThk) = when {
            rx90 && ry90 -> Triple(safeZ, safeX, safeY)
            ry90 && rz90 -> Triple(safeZ, safeY, safeX)
            ry90 -> Triple(safeY, safeZ, safeX)
            rx90 -> Triple(safeX, safeZ, safeY)
            rz90 -> Triple(safeY, safeX, safeZ)
            else -> Triple(safeX, safeY, safeZ)
        }

        return updatePartGeometry(
            design = design,
            partId = partId,
            lengthMm = newLen,
            widthMm = newWid,
            thicknessMm = newThk,
            xMm = newCenterX,
            yMm = newCenterY.coerceAtLeast(safeY / 2.0),
            zMm = newCenterZ,
            applyGridSnap = false,
            rules = rules
        )
    }

    fun updatePartGeometry(
        design: DesignModel,
        partId: String,
        name: String? = null,
        lengthMm: Double? = null,
        widthMm: Double? = null,
        thicknessMm: Double? = null,
        quantity: Int? = null,
        xMm: Double? = null,
        yMm: Double? = null,
        zMm: Double? = null,
        orientation: BoardOrientation? = null,
        openHingeLeft: Boolean? = null,
        isSlidingDoor: Boolean? = null,
        applyGridSnap: Boolean = false,
        rules: List<ShopRule> = emptyList()
    ): ResizeOutcome {
        val spec = design.spec as? ProductSpec.CustomSpec
            ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        val target = spec.customParts.firstOrNull { it.id == partId }
            ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        if (target.isLocked) {
            return ResizeOutcome.Blocked(ResizeBlockedReason.PartIsLocked(target.name))
        }

        val newL = (lengthMm ?: target.lengthMm)
        val newW = (widthMm ?: target.widthMm)
        val newT = (thicknessMm ?: target.thicknessMm)
        val newQ = (quantity ?: target.quantity)
        if (newL < 10.0 || newW < 10.0 || newT < 2.0 || newQ < 1) {
            return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        }

        fun snapCoord(v: Double): Double {
            if (!applyGridSnap || !spec.snapEnabled || spec.snapGridMm <= 0.1) return v
            return round(v / spec.snapGridMm) * spec.snapGridMm
        }

        val updatedPart = target.copy(
            name = name?.takeIf { it.isNotBlank() } ?: target.name,
            lengthMm = newL,
            widthMm = newW,
            thicknessMm = newT,
            quantity = newQ,
            positionMm = Vector3Mm(
                x = snapCoord(xMm ?: target.positionMm.x),
                y = snapCoord(yMm ?: target.positionMm.y).coerceAtLeast(0.0),
                z = snapCoord(zMm ?: target.positionMm.z)
            ),
            rotationDeg = orientation?.let { rotationFor(it) } ?: target.rotationDeg,
            openHingeLeft = openHingeLeft ?: target.openHingeLeft,
            isSlidingDoor = isSlidingDoor ?: target.isSlidingDoor
        )

        val updatedParts = spec.customParts.map { if (it.id == partId) updatedPart else it }
        val newThickOverrides = if (thicknessMm != null) {
            design.partThicknessOverrides + (partId to newT)
        } else {
            design.partThicknessOverrides
        }
        val rebuilt = DesignTemplateGenerator.rebuildDesign(
            design.copy(
                spec = spec.copy(customParts = updatedParts),
                partThicknessOverrides = newThickOverrides
            )
        )
        return ResizeOutcome.Success(rebuilt, RuleValidator.validateDesign(rebuilt, rules))
    }

    fun nudgePartPosition(
        design: DesignModel,
        partId: String,
        dxMm: Double = 0.0,
        dyMm: Double = 0.0,
        dzMm: Double = 0.0,
        rules: List<ShopRule> = emptyList()
    ): ResizeOutcome {
        val spec = design.spec as? ProductSpec.CustomSpec
            ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        val part = spec.customParts.firstOrNull { it.id == partId }
            ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        if (part.isLocked) {
            return ResizeOutcome.Blocked(ResizeBlockedReason.PartIsLocked(part.name))
        }
        val box = resolveBoundingDimsMm(part)
        val rawX = part.positionMm.x + dxMm
        val rawY = (part.positionMm.y + dyMm).coerceAtLeast(box.heightY / 2.0)
        val rawZ = part.positionMm.z + dzMm

        // Magnetic face snap to neighbor within 10mm when snapEnabled is on
        val snappedPos = if (spec.snapEnabled) {
            applyMagneticFaceSnap(
                targetId = part.id,
                box = box,
                candidate = Vector3Mm(rawX, rawY, rawZ),
                others = spec.customParts.filter { it.id != part.id },
                dxMoved = abs(dxMm) > 0.01,
                dyMoved = abs(dyMm) > 0.01,
                dzMoved = abs(dzMm) > 0.01
            )
        } else {
            Vector3Mm(rawX, rawY, rawZ)
        }

        return updatePartGeometry(
            design = design,
            partId = partId,
            xMm = snappedPos.x,
            yMm = snappedPos.y,
            zMm = snappedPos.z,
            applyGridSnap = false,
            rules = rules
        )
    }

    private fun applyMagneticFaceSnap(
        targetId: String,
        box: BoundingBoxMm,
        candidate: Vector3Mm,
        others: List<WoodPart>,
        dxMoved: Boolean,
        dyMoved: Boolean,
        dzMoved: Boolean,
        thresholdMm: Double = 10.0
    ): Vector3Mm {
        var x = candidate.x
        var y = candidate.y
        var z = candidate.z

        if (dyMoved && abs((y - box.heightY / 2.0)) <= thresholdMm) {
            y = box.heightY / 2.0
        }

        others.forEach { o ->
            val ob = resolveBoundingDimsMm(o)
            val oMinX = o.positionMm.x - ob.widthX / 2.0
            val oMaxX = o.positionMm.x + ob.widthX / 2.0
            val oMinY = o.positionMm.y - ob.heightY / 2.0
            val oMaxY = o.positionMm.y + ob.heightY / 2.0
            val oMinZ = o.positionMm.z - ob.depthZ / 2.0
            val oMaxZ = o.positionMm.z + ob.depthZ / 2.0

            if (dxMoved) {
                val myMinX = x - box.widthX / 2.0
                val myMaxX = x + box.widthX / 2.0
                when {
                    abs(myMinX - oMaxX) <= thresholdMm -> x = oMaxX + box.widthX / 2.0
                    abs(myMaxX - oMinX) <= thresholdMm -> x = oMinX - box.widthX / 2.0
                }
            }
            if (dyMoved) {
                val myMinY = y - box.heightY / 2.0
                val myMaxY = y + box.heightY / 2.0
                when {
                    abs(myMinY - oMaxY) <= thresholdMm -> y = oMaxY + box.heightY / 2.0
                    abs(myMaxY - oMinY) <= thresholdMm -> y = oMinY - box.heightY / 2.0
                }
            }
            if (dzMoved) {
                val myMinZ = z - box.depthZ / 2.0
                val myMaxZ = z + box.depthZ / 2.0
                when {
                    abs(myMinZ - oMaxZ) <= thresholdMm -> z = oMaxZ + box.depthZ / 2.0
                    abs(myMaxZ - oMinZ) <= thresholdMm -> z = oMinZ - box.depthZ / 2.0
                }
            }
        }
        return Vector3Mm(x, y, z)
    }

    fun snapPart(
        design: DesignModel,
        partId: String,
        target: SnapTarget,
        rules: List<ShopRule> = emptyList()
    ): ResizeOutcome {
        val spec = design.spec as? ProductSpec.CustomSpec
            ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        val part = spec.customParts.firstOrNull { it.id == partId }
            ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        if (part.isLocked) {
            return ResizeOutcome.Blocked(ResizeBlockedReason.PartIsLocked(part.name))
        }

        val box = resolveBoundingDimsMm(part)
        val others = spec.customParts.filter { it.id != partId }
        var nx = part.positionMm.x
        var ny = part.positionMm.y
        var nz = part.positionMm.z

        when (target) {
            SnapTarget.FLOOR -> {
                ny = box.heightY / 2.0
            }
            SnapTarget.LEFT_NEIGHBOR -> {
                val candidates = others.map { it to resolveBoundingDimsMm(it) }
                    .filter { (o, ob) -> o.positionMm.x + ob.widthX / 2.0 <= part.positionMm.x - box.widthX / 2.0 + 5.0 }
                val nearestRightFace = candidates.maxOfOrNull { (o, ob) -> o.positionMm.x + ob.widthX / 2.0 }
                    ?: (-spec.overallWidthMm / 2.0)
                nx = nearestRightFace + box.widthX / 2.0
            }
            SnapTarget.RIGHT_NEIGHBOR -> {
                val candidates = others.map { it to resolveBoundingDimsMm(it) }
                    .filter { (o, ob) -> o.positionMm.x - ob.widthX / 2.0 >= part.positionMm.x + box.widthX / 2.0 - 5.0 }
                val nearestLeftFace = candidates.minOfOrNull { (o, ob) -> o.positionMm.x - ob.widthX / 2.0 }
                    ?: (spec.overallWidthMm / 2.0)
                nx = nearestLeftFace - box.widthX / 2.0
            }
            SnapTarget.ON_TOP_NEIGHBOR -> {
                val myBottom = part.positionMm.y - box.heightY / 2.0
                val below = others.map { it to resolveBoundingDimsMm(it) }
                    .filter { (o, ob) -> o.positionMm.y + ob.heightY / 2.0 <= myBottom + 15.0 }
                val topFace = below.maxOfOrNull { (o, ob) -> o.positionMm.y + ob.heightY / 2.0 } ?: 0.0
                ny = topFace + box.heightY / 2.0
            }
            SnapTarget.UNDER_NEIGHBOR -> {
                val myTop = part.positionMm.y + box.heightY / 2.0
                val above = others.map { it to resolveBoundingDimsMm(it) }
                    .filter { (o, ob) -> o.positionMm.y - ob.heightY / 2.0 >= myTop - 15.0 }
                val bottomFace = above.minOfOrNull { (o, ob) -> o.positionMm.y - ob.heightY / 2.0 }
                    ?: spec.overallHeightMm
                ny = (bottomFace - box.heightY / 2.0).coerceAtLeast(box.heightY / 2.0)
            }
            SnapTarget.FRONT_FLUSH -> {
                val maxFrontZ = others.maxOfOrNull { o ->
                    o.positionMm.z + resolveBoundingDimsMm(o).depthZ / 2.0
                } ?: (spec.overallDepthMm / 2.0)
                nz = maxFrontZ - box.depthZ / 2.0
            }
            SnapTarget.BACK_FLUSH -> {
                val minBackZ = others.minOfOrNull { o ->
                    o.positionMm.z - resolveBoundingDimsMm(o).depthZ / 2.0
                } ?: (-spec.overallDepthMm / 2.0)
                nz = minBackZ + box.depthZ / 2.0
            }
            SnapTarget.CENTER_X -> nx = 0.0
            SnapTarget.CENTER_Z -> nz = 0.0
        }

        return updatePartGeometry(
            design = design,
            partId = partId,
            xMm = nx,
            yMm = ny,
            zMm = nz,
            applyGridSnap = false,
            rules = rules
        )
    }

    fun duplicatePart(
        design: DesignModel,
        partId: String,
        rules: List<ShopRule> = emptyList()
    ): Pair<ResizeOutcome, String?> {
        val spec = design.spec as? ProductSpec.CustomSpec
            ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension) to null
        val src = spec.customParts.firstOrNull { it.id == partId }
            ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension) to null
        val newId = "free_dup_${UUID.randomUUID().toString().take(6)}"
        val box = resolveBoundingDimsMm(src)
        val offsetX = if (abs(src.positionMm.x) < 10.0) box.widthX + 20.0 else 40.0
        val copy = src.copy(
            id = newId,
            name = "${src.name} Copy",
            isLocked = false,
            positionMm = src.positionMm.copy(x = src.positionMm.x + offsetX)
        )
        val updatedSpec = spec.copy(customParts = spec.customParts + copy)
        val rebuilt = DesignTemplateGenerator.rebuildDesign(design.copy(spec = updatedSpec))
        return ResizeOutcome.Success(rebuilt, RuleValidator.validateDesign(rebuilt, rules)) to newId
    }

    fun mirrorPartX(
        design: DesignModel,
        partId: String,
        rules: List<ShopRule> = emptyList()
    ): Pair<ResizeOutcome, String?> {
        val spec = design.spec as? ProductSpec.CustomSpec
            ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension) to null
        val src = spec.customParts.firstOrNull { it.id == partId }
            ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension) to null
        val newId = "free_mir_${UUID.randomUUID().toString().take(6)}"
        val mirrored = src.copy(
            id = newId,
            name = "${src.name} (Mirrored)",
            isLocked = false,
            positionMm = src.positionMm.copy(x = -src.positionMm.x),
            openHingeLeft = !src.openHingeLeft
        )
        val updatedSpec = spec.copy(customParts = spec.customParts + mirrored)
        val rebuilt = DesignTemplateGenerator.rebuildDesign(design.copy(spec = updatedSpec))
        return ResizeOutcome.Success(rebuilt, RuleValidator.validateDesign(rebuilt, rules)) to newId
    }

    fun removePart(
        design: DesignModel,
        partId: String,
        rules: List<ShopRule> = emptyList()
    ): ResizeOutcome {
        val spec = design.spec as? ProductSpec.CustomSpec
            ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        val target = spec.customParts.firstOrNull { it.id == partId }
            ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        if (target.isLocked) {
            return ResizeOutcome.Blocked(ResizeBlockedReason.PartIsLocked(target.name))
        }
        val remaining = spec.customParts.filterNot { it.id == partId }
        val rebuilt = DesignTemplateGenerator.rebuildDesign(
            design.copy(spec = spec.copy(customParts = remaining))
        )
        return ResizeOutcome.Success(rebuilt, RuleValidator.validateDesign(rebuilt, rules))
    }

    fun togglePartLock(design: DesignModel, partId: String): DesignModel {
        val spec = design.spec as? ProductSpec.CustomSpec ?: return design
        val updated = spec.customParts.map {
            if (it.id == partId) it.copy(isLocked = !it.isLocked) else it
        }
        return DesignTemplateGenerator.rebuildDesign(design.copy(spec = spec.copy(customParts = updated)))
    }

    fun updateSnapConfig(
        design: DesignModel,
        snapEnabled: Boolean? = null,
        snapGridMm: Double? = null
    ): DesignModel {
        val spec = design.spec as? ProductSpec.CustomSpec ?: return design
        val updated = spec.copy(
            snapEnabled = snapEnabled ?: spec.snapEnabled,
            snapGridMm = (snapGridMm ?: spec.snapGridMm).coerceIn(1.0, 100.0)
        )
        return DesignTemplateGenerator.rebuildDesign(design.copy(spec = updated))
    }
}
