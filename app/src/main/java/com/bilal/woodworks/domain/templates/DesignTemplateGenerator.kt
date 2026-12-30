package com.bilal.woodworks.domain.templates

import com.bilal.woodworks.domain.calc.FrameJoineryEngine
import com.bilal.woodworks.domain.calc.HardwareCalculator
import com.bilal.woodworks.domain.model.*
import java.util.UUID

object DesignTemplateGenerator {

    fun createDefaultAlmari(
        title: String = "3-Door Almari",
        widthMm: Double = 1828.8,
        heightMm: Double = 2133.6,
        depthMm: Double = 609.6,
        thicknessMm: Double = 19.0
    ): DesignModel {
        val innerAvailable = widthMm - (4 * thicknessMm) // 2 outer sides + 2 partitions
        val colWidth = innerAvailable / 3.0
        val spec = ProductSpec.AlmariSpec(
            overallWidthMm = widthMm,
            overallHeightMm = heightMm,
            overallDepthMm = depthMm,
            primaryThicknessMm = thicknessMm,
            compartments = listOf(
                CompartmentSpec(
                    id = "comp_1",
                    label = "Khana 1",
                    widthMm = colWidth,
                    shelvesCount = 4,
                    drawersCount = 0,
                    hasHangerRod = false,
                    doorType = AlmariDoorType.HINGED,
                    doorCount = 1
                ),
                CompartmentSpec(
                    id = "comp_2",
                    label = "Khana 2",
                    widthMm = colWidth,
                    shelvesCount = 1,
                    drawersCount = 2,
                    hasHangerRod = true,
                    doorType = AlmariDoorType.HINGED,
                    doorCount = 1
                ),
                CompartmentSpec(
                    id = "comp_3",
                    label = "Khana 3",
                    widthMm = colWidth,
                    shelvesCount = 3,
                    drawersCount = 1,
                    hasHangerRod = false,
                    doorType = AlmariDoorType.HINGED,
                    doorCount = 1
                )
            )
        )
        return rebuildDesign(
            DesignModel(
                id = UUID.randomUUID().toString(),
                title = title,
                productType = ProductType.ALMARI,
                spec = spec,
                parts = emptyList(),
                hardwareItems = emptyList()
            )
        )
    }

    fun createDefaultTable(
        title: String = "Study / Dining Table",
        widthMm: Double = 1524.0,
        heightMm: Double = 762.0,
        depthMm: Double = 914.4,
        thicknessMm: Double = 25.4
    ): DesignModel {
        val spec = ProductSpec.TableSpec(
            overallWidthMm = widthMm,
            overallHeightMm = heightMm,
            overallDepthMm = depthMm,
            primaryThicknessMm = thicknessMm
        )
        return rebuildDesign(
            DesignModel(
                id = UUID.randomUUID().toString(),
                title = title,
                productType = ProductType.TABLE,
                spec = spec,
                parts = emptyList(),
                hardwareItems = emptyList(),
                finishingSpec = FinishingSpec(rateId = "finish_polish", finishType = FinishType.POLISH)
            )
        )
    }

    fun createDefaultDoor(
        title: String = "Panel Door with Chowkhat",
        widthMm: Double = 1066.8,
        heightMm: Double = 2133.6,
        depthMm: Double = 127.0,
        thicknessMm: Double = 38.1
    ): DesignModel {
        val railH = 120.0
        val innerDoorH = (heightMm - 76.2 - 8.0).coerceAtLeast(600.0)
        val availPanels = (innerDoorH - 4.0 * railH).coerceAtLeast(360.0)
        val spec = ProductSpec.DoorChowkhatSpec(
            overallWidthMm = widthMm,
            overallHeightMm = heightMm,
            overallDepthMm = depthMm,
            primaryThicknessMm = thicknessMm,
            frameDepthMm = depthMm,
            panelHeightsMm = List(3) { availPanels / 3.0 }
        )
        return rebuildDesign(
            DesignModel(
                id = UUID.randomUUID().toString(),
                title = title,
                productType = ProductType.DOOR_CHOWKHAT,
                spec = spec,
                parts = emptyList(),
                hardwareItems = emptyList(),
                finishingSpec = FinishingSpec(rateId = "finish_polish", finishType = FinishType.POLISH)
            )
        )
    }

    fun rebuildDesign(design: DesignModel): DesignModel {
        val normalized = design.migrateLegacyJoinery()
        val existingJointByPartId = normalized.parts.associate { it.id to it.jointType }
        val rawParts = when (val spec = normalized.spec) {
            is ProductSpec.AlmariSpec -> generateAlmariParts(spec)
            is ProductSpec.TableSpec -> generateTableParts(spec)
            is ProductSpec.DoorChowkhatSpec -> generateDoorParts(spec)
            is ProductSpec.ChairSpec -> Phase2TemplateGenerators.generateChairParts(spec)
            is ProductSpec.StoolSpec -> Phase2TemplateGenerators.generateStoolParts(spec)
            is ProductSpec.BedSpec -> Phase2TemplateGenerators.generateBedParts(spec)
            is ProductSpec.WindowFrameSpec -> Phase2TemplateGenerators.generateWindowParts(spec)
            is ProductSpec.KitchenCabinetSpec -> Phase2TemplateGenerators.generateKitchenParts(spec)
            is ProductSpec.ShelfRackSpec -> Phase2TemplateGenerators.generateRackParts(spec)
            is ProductSpec.CustomSpec -> spec.customParts
        }
        val baseParts = if (normalized.spec !is ProductSpec.CustomSpec && normalized.bayLayoutRoot != null) {
            BayLayoutTree.applyTreeToDesignParts(
                design = normalized.copy(parts = rawParts),
                root = normalized.bayLayoutRoot
            )
        } else {
            rawParts
        }
        val finalParts = baseParts.map { part ->
            val matId = normalized.partMaterialOverrides[part.id] ?: part.materialId
            val thick = normalized.partThicknessOverrides[part.id] ?: part.thicknessMm
            val edge = normalized.partEdgeOverrides[part.id] ?: part.edgeBanding
            val grain = normalized.partGrainOverrides[part.id] ?: part.grainDirection
            val joint = existingJointByPartId[part.id]?.takeIf { it.isSpecified } ?: part.jointType
            val customColor = normalized.partColorOverrides[part.id] ?: part.customColorHex
            val finishId = normalized.partFinishOverrides[part.id] ?: part.surfaceFinishId
            part.copy(
                materialId = matId,
                materialCategory = inferCategory(matId, part.materialCategory),
                thicknessMm = thick,
                edgeBanding = edge,
                grainDirection = grain,
                jointType = joint,
                customColorHex = customColor,
                surfaceFinishId = finishId
            )
        }
        val validPartIds = finalParts.mapTo(HashSet()) { it.id }
        val validAttachments = normalized.hardwareAttachments.filter { it.partId in validPartIds && it.quantity > 0 }
        val validChoolAssignments = normalized.choolJointAssignments.filter {
            it.tenonPartId in validPartIds &&
                it.mortisePartId in validPartIds &&
                it.tenonPartId != it.mortisePartId
        }
        val hardware = HardwareCalculator.calculateHardware(
            spec = normalized.spec,
            parts = finalParts,
            existingOverrides = normalized.hardwareItems,
            hardwareAttachments = validAttachments,
            choolJointAssignments = validChoolAssignments
        )
        return normalized.copy(
            parts = finalParts,
            hardwareItems = hardware,
            hardwareAttachments = validAttachments,
            choolJointAssignments = validChoolAssignments,
            partJointOverrides = emptyMap()
        )
    }

    private fun inferCategory(materialId: String, fallback: MaterialCategory): MaterialCategory {
        return when {
            materialId.startsWith("wood_") -> MaterialCategory.SOLID_WOOD
            materialId.startsWith("sheet_") -> MaterialCategory.SHEET
            materialId.startsWith("edge_") || materialId.startsWith("pvc_") -> MaterialCategory.EDGE_BANDING
            materialId.startsWith("glass") -> MaterialCategory.GLASS
            materialId.startsWith("mirror") -> MaterialCategory.MIRROR
            materialId.startsWith("jali") -> MaterialCategory.JALI
            materialId.startsWith("hw_") -> MaterialCategory.HARDWARE
            else -> fallback
        }
    }

    private fun generateAlmariParts(spec: ProductSpec.AlmariSpec): List<WoodPart> {
        val parts = mutableListOf<WoodPart>()
        val w = spec.overallWidthMm
        val h = spec.overallHeightMm
        val d = spec.overallDepthMm
        val t = spec.primaryThicknessMm
        val backT = spec.backThicknessMm
        val plinth = spec.plinthHeightMm.coerceIn(0.0, h * 0.2)
        val innerDepth = (d - backT - t).coerceAtLeast(100.0) // leave space for front door + back panel
        val carcassZ = -t / 2.0 + backT / 2.0
        val carcassHeight = h - plinth
        val innerTopBottomW = (w - 2 * t).coerceAtLeast(100.0)

        // Left & Right outer sides (full height)
        parts += WoodPart(
            id = "almari_side_left",
            name = "Left Side Panel",
            groupId = "carcass",
            role = PartRole.SIDE,
            lengthMm = h,
            widthMm = d - t,
            thicknessMm = t,
            positionMm = Vector3Mm(-w / 2.0 + t / 2.0, h / 2.0, -t / 2.0),
            rotationDeg = RotationDeg(ry = 90.0),
            materialId = spec.primaryMaterialId,
            materialCategory = MaterialCategory.SHEET,
            edgeBanding = EdgeBandingSpec(left = true, top = true)
        )
        parts += WoodPart(
            id = "almari_side_right",
            name = "Right Side Panel",
            groupId = "carcass",
            role = PartRole.SIDE,
            lengthMm = h,
            widthMm = d - t,
            thicknessMm = t,
            positionMm = Vector3Mm(w / 2.0 - t / 2.0, h / 2.0, -t / 2.0),
            rotationDeg = RotationDeg(ry = 90.0),
            materialId = spec.primaryMaterialId,
            materialCategory = MaterialCategory.SHEET,
            edgeBanding = EdgeBandingSpec(left = true, top = true)
        )

        // Top & Bottom carcass boards
        parts += WoodPart(
            id = "almari_top",
            name = "Top Board",
            groupId = "carcass",
            role = PartRole.TOP,
            lengthMm = innerTopBottomW,
            widthMm = d - t,
            thicknessMm = t,
            positionMm = Vector3Mm(0.0, h - t / 2.0, -t / 2.0),
            rotationDeg = RotationDeg(rx = 90.0),
            materialId = spec.primaryMaterialId,
            materialCategory = MaterialCategory.SHEET,
            edgeBanding = EdgeBandingSpec(top = true),
            grainDirection = GrainDirection.NONE
        )
        parts += WoodPart(
            id = "almari_bottom",
            name = "Bottom Board",
            groupId = "carcass",
            role = PartRole.BOTTOM,
            lengthMm = innerTopBottomW,
            widthMm = d - t,
            thicknessMm = t,
            positionMm = Vector3Mm(0.0, plinth + t / 2.0, -t / 2.0),
            rotationDeg = RotationDeg(rx = 90.0),
            materialId = spec.primaryMaterialId,
            materialCategory = MaterialCategory.SHEET,
            edgeBanding = EdgeBandingSpec(top = true),
            grainDirection = GrainDirection.NONE
        )

        if (plinth > 10.0) {
            parts += WoodPart(
                id = "almari_plinth",
                name = "Front Plinth / Skirting",
                groupId = "carcass",
                role = PartRole.PLINTH,
                lengthMm = innerTopBottomW,
                widthMm = plinth,
                thicknessMm = t,
                positionMm = Vector3Mm(0.0, plinth / 2.0, (d - t) / 2.0 - t),
                materialId = spec.primaryMaterialId,
                materialCategory = MaterialCategory.SHEET,
                edgeBanding = EdgeBandingSpec(top = true),
                grainDirection = GrainDirection.NONE
            )
        }

        // Back panel
        parts += WoodPart(
            id = "almari_back",
            name = "Back Panel",
            groupId = "carcass",
            role = PartRole.BACK,
            lengthMm = h - plinth,
            widthMm = innerTopBottomW,
            thicknessMm = backT,
            positionMm = Vector3Mm(0.0, plinth + carcassHeight / 2.0, -d / 2.0 + backT / 2.0),
            rotationDeg = RotationDeg(rz = 90.0),
            materialId = spec.backMaterialId,
            materialCategory = MaterialCategory.SHEET,
            grainDirection = GrainDirection.NONE
        )

        val innerHeight = (h - plinth - 2 * t).coerceAtLeast(150.0)
        val innerBottomY = plinth + t
        var cursorX = -w / 2.0 + t

        spec.compartments.forEachIndexed { idx, comp ->
            val cw = comp.widthMm.coerceAtLeast(80.0)
            val centerX = cursorX + cw / 2.0

            // Partition to the right of this compartment (except after last)
            if (idx < spec.compartments.lastIndex) {
                val partX = cursorX + cw + t / 2.0
                parts += WoodPart(
                    id = "almari_partition_$idx",
                    name = "Partition ${idx + 1}",
                    groupId = "carcass",
                    role = PartRole.PARTITION,
                    lengthMm = innerHeight,
                    widthMm = innerDepth,
                    thicknessMm = t,
                    positionMm = Vector3Mm(partX, innerBottomY + innerHeight / 2.0, carcassZ),
                    rotationDeg = RotationDeg(ry = 90.0),
                    materialId = spec.primaryMaterialId,
                    materialCategory = MaterialCategory.SHEET,
                    edgeBanding = EdgeBandingSpec(left = true),
                    grainDirection = GrainDirection.NONE
                )
            }

            // Drawers at bottom of compartment
            val drawersTotalH = (comp.drawersCount * comp.drawerHeightMm)
                .coerceAtMost(innerHeight * 0.55)
            val actualDrawerH = if (comp.drawersCount > 0) drawersTotalH / comp.drawersCount else 0.0
            for (dIdx in 0 until comp.drawersCount) {
                val dy = innerBottomY + dIdx * actualDrawerH + actualDrawerH / 2.0
                val drawerW = (cw - 24.0).coerceAtLeast(60.0) // 12mm channel clearance each side
                val drawerD = (innerDepth - 40.0).coerceAtLeast(100.0)
                parts += WoodPart(
                    id = "${comp.id}_drawer_front_$dIdx",
                    name = "${comp.label} Drawer ${dIdx + 1} Front",
                    groupId = comp.id,
                    role = PartRole.DRAWER_FRONT,
                    lengthMm = cw - 4.0,
                    widthMm = actualDrawerH - 4.0,
                    thicknessMm = t,
                    positionMm = Vector3Mm(centerX, dy, d / 2.0 - t * 1.5),
                    materialId = spec.doorMaterialId,
                    materialCategory = MaterialCategory.SHEET,
                    edgeBanding = EdgeBandingSpec(top = true, bottom = true, left = true, right = true)
                )
                parts += WoodPart(
                    id = "${comp.id}_drawer_box_l_$dIdx",
                    name = "${comp.label} Drawer ${dIdx + 1} Left Side",
                    groupId = comp.id,
                    role = PartRole.DRAWER_SIDE,
                    lengthMm = drawerD,
                    widthMm = (actualDrawerH - 25.0).coerceAtLeast(60.0),
                    thicknessMm = 12.0,
                    positionMm = Vector3Mm(centerX - drawerW / 2.0 + 6.0, dy, carcassZ),
                    rotationDeg = RotationDeg(ry = 90.0, rz = 90.0),
                    materialId = spec.primaryMaterialId,
                    materialCategory = MaterialCategory.SHEET,
                    grainDirection = GrainDirection.NONE
                )
                parts += WoodPart(
                    id = "${comp.id}_drawer_box_r_$dIdx",
                    name = "${comp.label} Drawer ${dIdx + 1} Right Side",
                    groupId = comp.id,
                    role = PartRole.DRAWER_SIDE,
                    lengthMm = drawerD,
                    widthMm = (actualDrawerH - 25.0).coerceAtLeast(60.0),
                    thicknessMm = 12.0,
                    positionMm = Vector3Mm(centerX + drawerW / 2.0 - 6.0, dy, carcassZ),
                    rotationDeg = RotationDeg(ry = 90.0, rz = 90.0),
                    materialId = spec.primaryMaterialId,
                    materialCategory = MaterialCategory.SHEET,
                    grainDirection = GrainDirection.NONE
                )
                parts += WoodPart(
                    id = "${comp.id}_drawer_bottom_$dIdx",
                    name = "${comp.label} Drawer ${dIdx + 1} Bottom",
                    groupId = comp.id,
                    role = PartRole.DRAWER_BOTTOM,
                    lengthMm = drawerW,
                    widthMm = drawerD,
                    thicknessMm = spec.backThicknessMm,
                    positionMm = Vector3Mm(centerX, dy - actualDrawerH / 2.0 + 12.0, carcassZ),
                    rotationDeg = RotationDeg(rx = 90.0),
                    materialId = spec.backMaterialId,
                    materialCategory = MaterialCategory.SHEET,
                    grainDirection = GrainDirection.NONE
                )
            }

            // Shelves above drawers
            val shelfRegionStartY = innerBottomY + drawersTotalH
            val shelfRegionH = (innerHeight - drawersTotalH).coerceAtLeast(100.0)
            if (comp.shelvesCount > 0) {
                val gap = shelfRegionH / (comp.shelvesCount + 1)
                for (sIdx in 1..comp.shelvesCount) {
                    val sy = shelfRegionStartY + gap * sIdx
                    parts += WoodPart(
                        id = "${comp.id}_shelf_$sIdx",
                        name = "${comp.label} Shelf $sIdx",
                        groupId = comp.id,
                        role = PartRole.SHELF,
                        lengthMm = cw,
                        widthMm = innerDepth - 10.0,
                        thicknessMm = t,
                        positionMm = Vector3Mm(centerX, sy, carcassZ - 5.0),
                        rotationDeg = RotationDeg(rx = 90.0),
                        materialId = spec.primaryMaterialId,
                        materialCategory = MaterialCategory.SHEET,
                        edgeBanding = EdgeBandingSpec(top = true),
                        grainDirection = GrainDirection.NONE
                    )
                }
            }

            // Hanger rod (in upper half of shelf region)
            if (comp.hasHangerRod) {
                val rodY = (innerBottomY + innerHeight - 160.0).coerceAtLeast(shelfRegionStartY + 120.0)
                parts += WoodPart(
                    id = "${comp.id}_rod",
                    name = "${comp.label} Hanger Rod",
                    groupId = comp.id,
                    role = PartRole.ROD,
                    lengthMm = cw - 10.0,
                    widthMm = 25.0,
                    thicknessMm = 25.0,
                    positionMm = Vector3Mm(centerX, rodY, carcassZ + 20.0),
                    materialId = "hw_hanger_rod",
                    materialCategory = MaterialCategory.HARDWARE,
                    grainDirection = GrainDirection.NONE
                )
            }

            // Doors covering compartment
            if (comp.doorType != AlmariDoorType.NONE && comp.doorCount > 0) {
                val dCount = comp.doorCount.coerceAtLeast(1)
                val gap = spec.doorGapMm
                val totalDoorW = cw + t * 0.6 // overlay over partitions
                val eachDoorW = (totalDoorW - gap * (dCount + 1)) / dCount
                val doorH = carcassHeight - 2 * gap
                val startDoorX = centerX - totalDoorW / 2.0 + gap
                for (doorIdx in 0 until dCount) {
                    val doorCenterX = startDoorX + doorIdx * (eachDoorW + gap) + eachDoorW / 2.0
                    val zOffset = if (comp.doorType == AlmariDoorType.SLIDING && doorIdx % 2 == 1) {
                        d / 2.0 - t * 1.5
                    } else {
                        d / 2.0 - t / 2.0
                    }
                    parts += WoodPart(
                        id = "${comp.id}_door_$doorIdx",
                        name = "${comp.label} Door ${doorIdx + 1}",
                        groupId = comp.id,
                        role = PartRole.DOOR,
                        lengthMm = doorH,
                        widthMm = eachDoorW,
                        thicknessMm = t,
                        positionMm = Vector3Mm(doorCenterX, plinth + carcassHeight / 2.0, zOffset),
                        rotationDeg = RotationDeg(rz = 90.0),
                        materialId = spec.doorMaterialId,
                        materialCategory = MaterialCategory.SHEET,
                        edgeBanding = EdgeBandingSpec(top = true, bottom = true, left = true, right = true),
                        openHingeLeft = (doorIdx % 2 == 0),
                        isSlidingDoor = (comp.doorType == AlmariDoorType.SLIDING)
                    )
                }
            }

            cursorX += cw + t
        }

        return parts
    }

    private fun generateTableParts(spec: ProductSpec.TableSpec): List<WoodPart> {
        val parts = mutableListOf<WoodPart>()
        val w = spec.overallWidthMm
        val h = spec.overallHeightMm
        val d = spec.overallDepthMm
        val topT = spec.primaryThicknessMm
        val legS = spec.legSectionMm
        val legH = (h - topT).coerceAtLeast(200.0)
        val inset = 45.0

        // Table Top
        parts += WoodPart(
            id = "table_top",
            name = "Table Top (${spec.topShape.name.lowercase()})",
            groupId = "top",
            role = PartRole.TABLE_TOP,
            lengthMm = w,
            widthMm = d,
            thicknessMm = topT,
            positionMm = Vector3Mm(0.0, h - topT / 2.0, 0.0),
            rotationDeg = RotationDeg(rx = 90.0),
            materialId = spec.primaryMaterialId,
            materialCategory = MaterialCategory.SOLID_WOOD,
            edgeBanding = EdgeBandingSpec(top = true, bottom = true, left = true, right = true),
            shapeProfile = spec.topShape,
            cornerRadiusMm = if (spec.topShape == TableTopShape.RECTANGLE) 0.0 else spec.cornerRadiusMm
        )

        // Legs (4 or 6)
        val legX = w / 2.0 - inset - legS / 2.0
        val legZ = d / 2.0 - inset - legS / 2.0
        val legPositions = mutableListOf(
            "FL" to Vector3Mm(-legX, legH / 2.0, legZ),
            "FR" to Vector3Mm(legX, legH / 2.0, legZ),
            "BL" to Vector3Mm(-legX, legH / 2.0, -legZ),
            "BR" to Vector3Mm(legX, legH / 2.0, -legZ)
        )
        if (spec.legCount >= 6) {
            legPositions += "ML" to Vector3Mm(0.0, legH / 2.0, legZ)
            legPositions += "MR" to Vector3Mm(0.0, legH / 2.0, -legZ)
        }
        legPositions.forEach { (tag, pos) ->
            parts += WoodPart(
                id = "table_leg_$tag",
                name = "Leg ($tag)",
                groupId = "legs",
                role = PartRole.LEG,
                lengthMm = legH,
                widthMm = legS,
                thicknessMm = legS,
                positionMm = pos,
                rotationDeg = RotationDeg(rz = 90.0),
                materialId = spec.primaryMaterialId,
                materialCategory = MaterialCategory.SOLID_WOOD
            )
        }

        // Apron rails (cutting length includes left + right Chool tenon allowance)
        val railY = h - topT - spec.apronHeightMm / 2.0
        val shoulderFrontSpan = (w - 2 * inset - 2 * legS).coerceAtLeast(100.0)
        val shoulderSideSpan = (d - 2 * inset - 2 * legS).coerceAtLeast(100.0)
        val railChoolMm = FrameJoineryEngine.recommendedMortiseTenonDepthMm(legS)
        val frontRailLen = shoulderFrontSpan + 2.0 * railChoolMm
        val sideRailLen = shoulderSideSpan + 2.0 * railChoolMm
        parts += WoodPart(
            id = "table_rail_front",
            name = "Front Apron Rail",
            groupId = "rails",
            role = PartRole.APRON_RAIL,
            lengthMm = frontRailLen,
            widthMm = spec.apronHeightMm,
            thicknessMm = spec.apronThicknessMm,
            positionMm = Vector3Mm(0.0, railY, legZ),
            materialId = spec.primaryMaterialId,
            materialCategory = MaterialCategory.SOLID_WOOD
        )
        parts += WoodPart(
            id = "table_rail_back",
            name = "Back Apron Rail",
            groupId = "rails",
            role = PartRole.APRON_RAIL,
            lengthMm = frontRailLen,
            widthMm = spec.apronHeightMm,
            thicknessMm = spec.apronThicknessMm,
            positionMm = Vector3Mm(0.0, railY, -legZ),
            materialId = spec.primaryMaterialId,
            materialCategory = MaterialCategory.SOLID_WOOD
        )
        parts += WoodPart(
            id = "table_rail_left",
            name = "Left Side Rail",
            groupId = "rails",
            role = PartRole.APRON_RAIL,
            lengthMm = sideRailLen,
            widthMm = spec.apronHeightMm,
            thicknessMm = spec.apronThicknessMm,
            positionMm = Vector3Mm(-legX, railY, 0.0),
            rotationDeg = RotationDeg(ry = 90.0, rz = 90.0),
            materialId = spec.primaryMaterialId,
            materialCategory = MaterialCategory.SOLID_WOOD
        )
        parts += WoodPart(
            id = "table_rail_right",
            name = "Right Side Rail",
            groupId = "rails",
            role = PartRole.APRON_RAIL,
            lengthMm = sideRailLen,
            widthMm = spec.apronHeightMm,
            thicknessMm = spec.apronThicknessMm,
            positionMm = Vector3Mm(legX, railY, 0.0),
            rotationDeg = RotationDeg(ry = 90.0, rz = 90.0),
            materialId = spec.primaryMaterialId,
            materialCategory = MaterialCategory.SOLID_WOOD
        )

        // Drawers under top
        if (spec.drawersCount > 0) {
            val drawerSpan = (shoulderFrontSpan - 40.0) / spec.drawersCount
            val drawerH = (spec.apronHeightMm - 6.0).coerceAtLeast(60.0)
            val startX = -shoulderFrontSpan / 2.0 + 20.0
            for (i in 0 until spec.drawersCount) {
                val cx = startX + i * drawerSpan + drawerSpan / 2.0
                parts += WoodPart(
                    id = "table_drawer_$i",
                    name = "Table Drawer ${i + 1}",
                    groupId = "drawers",
                    role = PartRole.DRAWER_FRONT,
                    lengthMm = drawerSpan - 8.0,
                    widthMm = drawerH,
                    thicknessMm = 19.0,
                    positionMm = Vector3Mm(cx, railY, legZ + spec.apronThicknessMm / 2.0 + 10.0),
                    materialId = spec.primaryMaterialId,
                    materialCategory = MaterialCategory.SOLID_WOOD
                )
            }
        }

        // Lower shelf
        if (spec.hasLowerShelf) {
            parts += WoodPart(
                id = "table_lower_shelf",
                name = "Lower Shelf",
                groupId = "shelf",
                role = PartRole.SHELF,
                lengthMm = shoulderFrontSpan + legS,
                widthMm = shoulderSideSpan + legS,
                thicknessMm = 19.0,
                positionMm = Vector3Mm(0.0, 180.0, 0.0),
                rotationDeg = RotationDeg(rx = 90.0),
                materialId = spec.primaryMaterialId,
                materialCategory = MaterialCategory.SOLID_WOOD
            )
        }

        return parts
    }

    private fun generateDoorParts(spec: ProductSpec.DoorChowkhatSpec): List<WoodPart> {
        val parts = mutableListOf<WoodPart>()
        val w = spec.overallWidthMm
        val h = spec.overallHeightMm
        val frameW = spec.frameWidthMm
        val frameD = spec.frameDepthMm
        val leafT = spec.primaryThicknessMm

        // Chowkhat Left, Right, Top Head
        parts += WoodPart(
            id = "chowkhat_jamb_left",
            name = "Chowkhat Left Jamb",
            groupId = "chowkhat",
            role = PartRole.CHOWKHAT_JAMB,
            lengthMm = h,
            widthMm = frameD,
            thicknessMm = frameW,
            positionMm = Vector3Mm(-w / 2.0 + frameW / 2.0, h / 2.0, 0.0),
            rotationDeg = RotationDeg(ry = 90.0),
            materialId = spec.frameMaterialId,
            materialCategory = MaterialCategory.SOLID_WOOD
        )
        parts += WoodPart(
            id = "chowkhat_jamb_right",
            name = "Chowkhat Right Jamb",
            groupId = "chowkhat",
            role = PartRole.CHOWKHAT_JAMB,
            lengthMm = h,
            widthMm = frameD,
            thicknessMm = frameW,
            positionMm = Vector3Mm(w / 2.0 - frameW / 2.0, h / 2.0, 0.0),
            rotationDeg = RotationDeg(ry = 90.0),
            materialId = spec.frameMaterialId,
            materialCategory = MaterialCategory.SOLID_WOOD
        )
        parts += WoodPart(
            id = "chowkhat_head",
            name = "Chowkhat Top Head",
            groupId = "chowkhat",
            role = PartRole.CHOWKHAT_HEAD,
            lengthMm = w + 150.0, // standard horn allowance
            widthMm = frameD,
            thicknessMm = frameW,
            positionMm = Vector3Mm(0.0, h - frameW / 2.0, 0.0),
            rotationDeg = RotationDeg(rx = 90.0),
            materialId = spec.frameMaterialId,
            materialCategory = MaterialCategory.SOLID_WOOD
        )

        val leafClearance = 4.0
        val innerDoorW = (w - 2 * frameW - 2 * leafClearance).coerceAtLeast(300.0)
        val innerDoorH = (h - frameW - 2 * leafClearance).coerceAtLeast(600.0)
        val leafCount = if (spec.leafType == DoorLeafType.DOUBLE) 2 else 1
        val singleLeafW = if (leafCount == 2) (innerDoorW - 3.0) / 2.0 else innerDoorW

        for (leafIdx in 0 until leafCount) {
            val leafCenterX = if (leafCount == 1) {
                0.0
            } else if (leafIdx == 0) {
                -innerDoorW / 4.0 - 0.75
            } else {
                innerDoorW / 4.0 + 0.75
            }
            val hingeLeft = when {
                leafCount == 2 -> leafIdx == 0
                spec.openingSide == OpeningSide.RIGHT -> false
                else -> true
            }
            val leafGroup = "leaf_$leafIdx"
            val stileW = spec.stileWidthMm.coerceAtMost(singleLeafW * 0.28)
            val panelInnerW = (singleLeafW - 2 * stileW).coerceAtLeast(100.0)

            if (spec.doorStyle == DoorStyle.FLUSH) {
                parts += WoodPart(
                    id = "door_${leafIdx}_flush",
                    name = "Flush Door Leaf ${leafIdx + 1}",
                    groupId = leafGroup,
                    role = PartRole.DOOR,
                    lengthMm = innerDoorH,
                    widthMm = singleLeafW,
                    thicknessMm = leafT,
                    positionMm = Vector3Mm(leafCenterX, innerDoorH / 2.0 + leafClearance, frameD / 4.0),
                    rotationDeg = RotationDeg(rz = 90.0),
                    materialId = "sheet_laminate_19",
                    materialCategory = MaterialCategory.SHEET,
                    edgeBanding = EdgeBandingSpec(top = true, bottom = true, left = true, right = true),
                    openHingeLeft = hingeLeft
                )
            } else {
                // Left & Right Stiles
                parts += WoodPart(
                    id = "door_${leafIdx}_stile_left",
                    name = "Door Leaf ${leafIdx + 1} Left Stile",
                    groupId = leafGroup,
                    role = PartRole.DOOR_STILE,
                    lengthMm = innerDoorH,
                    widthMm = stileW,
                    thicknessMm = leafT,
                    positionMm = Vector3Mm(
                        leafCenterX - singleLeafW / 2.0 + stileW / 2.0,
                        innerDoorH / 2.0 + leafClearance,
                        frameD / 4.0
                    ),
                    rotationDeg = RotationDeg(rz = 90.0),
                    materialId = spec.primaryMaterialId,
                    materialCategory = MaterialCategory.SOLID_WOOD,
                    openHingeLeft = hingeLeft
                )
                parts += WoodPart(
                    id = "door_${leafIdx}_stile_right",
                    name = "Door Leaf ${leafIdx + 1} Right Stile",
                    groupId = leafGroup,
                    role = PartRole.DOOR_STILE,
                    lengthMm = innerDoorH,
                    widthMm = stileW,
                    thicknessMm = leafT,
                    positionMm = Vector3Mm(
                        leafCenterX + singleLeafW / 2.0 - stileW / 2.0,
                        innerDoorH / 2.0 + leafClearance,
                        frameD / 4.0
                    ),
                    rotationDeg = RotationDeg(rz = 90.0),
                    materialId = spec.primaryMaterialId,
                    materialCategory = MaterialCategory.SOLID_WOOD,
                    openHingeLeft = hingeLeft
                )

                // Top, Bottom & Middle Rails + Panels
                val railH = 120.0
                val pHeights = spec.panelHeightsMm.ifEmpty {
                    val count = spec.panelCount.coerceAtLeast(1)
                    val totalRailH = (count + 1) * railH
                    val eachP = ((innerDoorH - totalRailH) / count).coerceAtLeast(120.0)
                    List(count) { eachP }
                }

                // Bottom, Middle & Top Rails (cutting length includes left + right Chool tenons into stiles)
                val doorChoolMm = FrameJoineryEngine.recommendedDoorRailChoolMm(stileW)
                val railCutLen = panelInnerW + 2.0 * doorChoolMm
                var curY = leafClearance
                parts += WoodPart(
                    id = "door_${leafIdx}_rail_bottom",
                    name = "Door Leaf ${leafIdx + 1} Bottom Rail",
                    groupId = leafGroup,
                    role = PartRole.DOOR_RAIL,
                    lengthMm = railCutLen,
                    widthMm = railH,
                    thicknessMm = leafT,
                    positionMm = Vector3Mm(leafCenterX, curY + railH / 2.0, frameD / 4.0),
                    materialId = spec.primaryMaterialId,
                    materialCategory = MaterialCategory.SOLID_WOOD,
                    openHingeLeft = hingeLeft
                )
                curY += railH

                val panelMatId = when (spec.doorStyle) {
                    DoorStyle.GLASS -> "glass_clear_6"
                    DoorStyle.JALI -> "jali_ms_grill"
                    else -> spec.primaryMaterialId
                }
                val panelMatCat = when (spec.doorStyle) {
                    DoorStyle.GLASS -> MaterialCategory.GLASS
                    DoorStyle.JALI -> MaterialCategory.JALI
                    else -> MaterialCategory.SOLID_WOOD
                }
                val panelT = if (spec.doorStyle == DoorStyle.GLASS) 6.0 else leafT * 0.5

                pHeights.forEachIndexed { pIdx, pH ->
                    parts += WoodPart(
                        id = "door_${leafIdx}_panel_$pIdx",
                        name = "Panel ${pIdx + 1}",
                        groupId = leafGroup,
                        role = PartRole.DOOR_PANEL,
                        lengthMm = pH,
                        widthMm = panelInnerW,
                        thicknessMm = panelT,
                        positionMm = Vector3Mm(leafCenterX, curY + pH / 2.0, frameD / 4.0),
                        rotationDeg = RotationDeg(rz = 90.0),
                        materialId = panelMatId,
                        materialCategory = panelMatCat,
                        openHingeLeft = hingeLeft
                    )
                    curY += pH
                    parts += WoodPart(
                        id = "door_${leafIdx}_rail_$pIdx",
                        name = "Door Rail ${pIdx + 1}",
                        groupId = leafGroup,
                        role = PartRole.DOOR_RAIL,
                        lengthMm = railCutLen,
                        widthMm = railH,
                        thicknessMm = leafT,
                        positionMm = Vector3Mm(leafCenterX, curY + railH / 2.0, frameD / 4.0),
                        materialId = spec.primaryMaterialId,
                        materialCategory = MaterialCategory.SOLID_WOOD,
                        openHingeLeft = hingeLeft
                    )
                    curY += railH
                }
            }
        }

        return parts
    }
}
