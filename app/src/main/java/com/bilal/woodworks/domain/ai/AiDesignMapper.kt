package com.bilal.woodworks.domain.ai

import com.bilal.woodworks.domain.model.*
import com.bilal.woodworks.domain.templates.DesignTemplateGenerator
import com.bilal.woodworks.domain.templates.FreeDesignEngine
import java.util.UUID

object AiDesignMapper {

    private val VALID_MATERIAL_IDS = setOf(
        "wood_diyar",
        "wood_sheesham",
        "wood_kail",
        "wood_partal",
        "sheet_plywood_19",
        "sheet_laminate_19",
        "sheet_mdf_16",
        "sheet_lasani_16",
        "sheet_mdf_6",
        "glass_clear_6",
        "mirror_5",
        "jali_ms_grill"
    )

    fun sanitizeMaterialId(rawId: String, productType: ProductType, preferLaminate: Boolean = false): String {
        val trimmed = rawId.trim().lowercase()
        if (trimmed in VALID_MATERIAL_IDS) return trimmed
        return when (productType) {
            ProductType.TABLE,
            ProductType.CHAIR,
            ProductType.STOOL,
            ProductType.BED -> "wood_sheesham"
            ProductType.DOOR_CHOWKHAT,
            ProductType.WINDOW_FRAME -> "wood_diyar"
            else -> if (preferLaminate) "sheet_laminate_19" else "sheet_plywood_19"
        }
    }

    fun mapToDesignModel(estimate: AiPhotoDesignEstimate): DesignModel {
        val type = estimate.productType
        val title = estimate.title.trim().ifBlank { "AI Woodwork Estimate" }
        val primaryMat = sanitizeMaterialId(estimate.primaryMaterialId, type)
        val doorMat = sanitizeMaterialId(estimate.doorMaterialId, type, preferLaminate = true)

        val finishRateId = when (estimate.finishType) {
            FinishType.POLISH -> "finish_polish"
            FinishType.PAINT -> "finish_paint"
            FinishType.LACQUER -> "finish_lacquer"
            FinishType.NONE -> "finish_polish"
        }
        val finishing = FinishingSpec(
            rateId = finishRateId,
            finishType = estimate.finishType,
            areaMultiplier = if (estimate.finishType == FinishType.NONE) 0.0 else 1.0
        )

        val spec: ProductSpec = when (type) {
            ProductType.ALMARI -> buildAlmariSpec(estimate, primaryMat, doorMat)
            ProductType.TABLE -> buildTableSpec(estimate, primaryMat)
            ProductType.DOOR_CHOWKHAT -> buildDoorSpec(estimate, primaryMat)
            ProductType.CHAIR -> buildChairSpec(estimate, primaryMat)
            ProductType.STOOL -> buildStoolSpec(estimate, primaryMat)
            ProductType.BED -> buildBedSpec(estimate, primaryMat)
            ProductType.WINDOW_FRAME -> buildWindowSpec(estimate, primaryMat)
            ProductType.KITCHEN_CABINET -> buildKitchenSpec(estimate, primaryMat, doorMat)
            ProductType.SHELF_RACK -> buildRackSpec(estimate, primaryMat)
            ProductType.CUSTOM -> buildCustomSpec(estimate, primaryMat)
        }

        val baseModel = DesignModel(
            id = UUID.randomUUID().toString(),
            title = title,
            productType = type,
            spec = spec,
            parts = emptyList(),
            hardwareItems = emptyList(),
            finishingSpec = finishing,
            isAiEstimate = true
        )

        return DesignTemplateGenerator.rebuildDesign(baseModel).copy(isAiEstimate = true)
    }

    private fun buildAlmariSpec(
        estimate: AiPhotoDesignEstimate,
        primaryMat: String,
        doorMat: String
    ): ProductSpec.AlmariSpec {
        val w = estimate.overallWidthMm.coerceIn(600.0, 3650.0)
        val h = estimate.overallHeightMm.coerceIn(1200.0, 2800.0)
        val d = estimate.overallDepthMm.coerceIn(380.0, 900.0)
        val t = estimate.primaryThicknessMm.coerceIn(15.0, 25.4)

        val hints = estimate.compartments.take(6)
        val count = if (hints.isNotEmpty()) hints.size else estimate.compartmentCount.coerceIn(1, 6)
        val innerAvailable = (w - (count + 1) * t).coerceAtLeast(count * 200.0)

        val rawRatios = if (hints.isNotEmpty()) {
            hints.map { it.widthRatio.coerceIn(0.2, 5.0) }
        } else {
            List(count) { 1.0 }
        }
        val ratioSum = rawRatios.sum().coerceAtLeast(1.0)
        val widths = rawRatios.map { (innerAvailable * (it / ratioSum)).coerceAtLeast(160.0) }.toMutableList()
        // Keep exact mathematical invariant: sum(widths) + (count + 1)*t == w
        val sumDiff = innerAvailable - widths.sum()
        widths[widths.lastIndex] = (widths.last() + sumDiff).coerceAtLeast(160.0)

        val compartments = (0 until count).map { idx ->
            val hint = hints.getOrNull(idx)
            val fallbackDoorType = estimate.doorType
            val fallbackShelves = estimate.shelvesCount.coerceIn(0, 8)
            val fallbackDrawers = if (idx == count / 2) estimate.drawersCount.coerceIn(0, 4) else 0
            val fallbackRod = estimate.hasHangerRod && idx == (count / 2)
            val dType = hint?.doorType ?: fallbackDoorType
            val dCount = when {
                dType == AlmariDoorType.NONE -> 0
                hint != null -> hint.doorCount.coerceIn(1, 2)
                widths[idx] > 760.0 -> 2
                else -> 1
            }
            CompartmentSpec(
                id = "comp_${idx + 1}",
                label = hint?.label?.takeIf { it.isNotBlank() } ?: "Khana ${idx + 1}",
                widthMm = widths[idx],
                shelvesCount = (hint?.shelvesCount ?: fallbackShelves).coerceIn(0, 8),
                drawersCount = (hint?.drawersCount ?: fallbackDrawers).coerceIn(0, 5),
                hasHangerRod = hint?.hasHangerRod ?: fallbackRod,
                doorType = dType,
                doorCount = dCount
            )
        }

        return ProductSpec.AlmariSpec(
            overallWidthMm = w,
            overallHeightMm = h,
            overallDepthMm = d,
            primaryThicknessMm = t,
            primaryMaterialId = if (primaryMat.startsWith("sheet_")) primaryMat else "sheet_plywood_19",
            doorMaterialId = if (doorMat.startsWith("sheet_")) doorMat else "sheet_laminate_19",
            compartments = compartments
        )
    }

    private fun buildTableSpec(estimate: AiPhotoDesignEstimate, primaryMat: String): ProductSpec.TableSpec {
        val w = estimate.overallWidthMm.coerceIn(600.0, 3000.0)
        val h = estimate.overallHeightMm.coerceIn(420.0, 1100.0)
        val d = estimate.overallDepthMm.coerceIn(450.0, 1500.0)
        val t = estimate.primaryThicknessMm.coerceIn(18.0, 55.0)
        return ProductSpec.TableSpec(
            overallWidthMm = w,
            overallHeightMm = h,
            overallDepthMm = d,
            primaryThicknessMm = t,
            primaryMaterialId = primaryMat,
            topShape = estimate.tableTopShape,
            legCount = if (w >= 2100.0) 6 else 4,
            drawersCount = estimate.drawersCount.coerceIn(0, 4),
            hasLowerShelf = estimate.shelvesCount > 0
        )
    }

    private fun buildDoorSpec(estimate: AiPhotoDesignEstimate, primaryMat: String): ProductSpec.DoorChowkhatSpec {
        val w = estimate.overallWidthMm.coerceIn(650.0, 2450.0)
        val h = estimate.overallHeightMm.coerceIn(1700.0, 2650.0)
        val d = estimate.overallDepthMm.coerceIn(75.0, 250.0)
        val t = estimate.primaryThicknessMm.coerceIn(28.0, 52.0)

        val resolvedStyle = when {
            estimate.hasJali -> DoorStyle.JALI
            estimate.hasGlass && estimate.doorStyle == DoorStyle.PANEL -> DoorStyle.GLASS
            else -> estimate.doorStyle
        }
        val leafType = if (w >= 1380.0) DoorLeafType.DOUBLE else estimate.doorLeafType
        val panelCount = if (resolvedStyle == DoorStyle.FLUSH) 1 else estimate.doorPanelCount.coerceIn(1, 5)
        val railH = 120.0
        val innerDoorH = (h - 76.2 - 8.0).coerceAtLeast(600.0)
        val availPanels = (innerDoorH - (panelCount + 1) * railH).coerceAtLeast(panelCount * 140.0)
        val panelHeights = List(panelCount) { availPanels / panelCount }

        return ProductSpec.DoorChowkhatSpec(
            overallWidthMm = w,
            overallHeightMm = h,
            overallDepthMm = d,
            primaryThicknessMm = t,
            primaryMaterialId = if (primaryMat.startsWith("wood_")) primaryMat else "wood_diyar",
            frameMaterialId = if (primaryMat.startsWith("wood_")) primaryMat else "wood_diyar",
            frameDepthMm = d,
            doorStyle = resolvedStyle,
            leafType = leafType,
            panelCount = panelCount,
            panelHeightsMm = panelHeights
        )
    }

    private fun buildChairSpec(estimate: AiPhotoDesignEstimate, primaryMat: String): ProductSpec.ChairSpec {
        val w = estimate.overallWidthMm.coerceIn(380.0, 750.0)
        val h = estimate.overallHeightMm.coerceIn(700.0, 1250.0)
        val d = estimate.overallDepthMm.coerceIn(380.0, 750.0)
        val t = estimate.primaryThicknessMm.coerceIn(18.0, 40.0)
        return ProductSpec.ChairSpec(
            overallWidthMm = w,
            overallHeightMm = h,
            overallDepthMm = d,
            primaryThicknessMm = t,
            primaryMaterialId = primaryMat,
            seatHeightMm = (h * 0.5).coerceIn(380.0, 520.0),
            slatsCount = estimate.shelvesCount.coerceIn(1, 6),
            hasArms = estimate.chairHasArms
        )
    }

    private fun buildStoolSpec(estimate: AiPhotoDesignEstimate, primaryMat: String): ProductSpec.StoolSpec {
        val w = estimate.overallWidthMm.coerceIn(280.0, 620.0)
        val h = estimate.overallHeightMm.coerceIn(350.0, 920.0)
        val d = estimate.overallDepthMm.coerceIn(280.0, 620.0)
        val t = estimate.primaryThicknessMm.coerceIn(18.0, 40.0)
        val shape = if (estimate.tableTopShape == TableTopShape.OVAL) StoolSeatShape.ROUND else StoolSeatShape.SQUARE
        return ProductSpec.StoolSpec(
            overallWidthMm = w,
            overallHeightMm = h,
            overallDepthMm = d,
            primaryThicknessMm = t,
            primaryMaterialId = primaryMat,
            seatShape = shape,
            hasSupportRails = true
        )
    }

    private fun buildBedSpec(estimate: AiPhotoDesignEstimate, primaryMat: String): ProductSpec.BedSpec {
        val w = estimate.overallWidthMm.coerceIn(900.0, 2200.0)
        val h = estimate.overallHeightMm.coerceIn(720.0, 1600.0)
        val d = estimate.overallDepthMm.coerceIn(1800.0, 2300.0)
        val t = estimate.primaryThicknessMm.coerceIn(19.0, 45.0)
        val preset = when {
            w <= 1150.0 -> BedSizePreset.SINGLE
            w <= 1650.0 -> BedSizePreset.QUEEN
            else -> BedSizePreset.KING
        }
        return ProductSpec.BedSpec(
            overallWidthMm = w,
            overallHeightMm = h,
            overallDepthMm = d,
            primaryThicknessMm = t,
            primaryMaterialId = primaryMat,
            bedSizePreset = preset,
            storageDrawersCount = estimate.drawersCount.coerceIn(0, 4)
        )
    }

    private fun buildWindowSpec(estimate: AiPhotoDesignEstimate, primaryMat: String): ProductSpec.WindowFrameSpec {
        val w = estimate.overallWidthMm.coerceIn(450.0, 2800.0)
        val h = estimate.overallHeightMm.coerceIn(450.0, 2200.0)
        val d = estimate.overallDepthMm.coerceIn(75.0, 220.0)
        val t = estimate.primaryThicknessMm.coerceIn(22.0, 42.0)
        val frameW = 63.5
        val mullionW = 45.0
        val paneCount = estimate.compartmentCount.coerceIn(1, 4)
        val innerW = (w - 2 * frameW - (paneCount - 1) * mullionW).coerceAtLeast(paneCount * 150.0)
        val eachPane = innerW / paneCount
        return ProductSpec.WindowFrameSpec(
            overallWidthMm = w,
            overallHeightMm = h,
            overallDepthMm = d,
            primaryThicknessMm = t,
            primaryMaterialId = if (primaryMat.startsWith("wood_")) primaryMat else "wood_diyar",
            frameMaterialId = if (primaryMat.startsWith("wood_")) primaryMat else "wood_diyar",
            paneWidthsMm = List(paneCount) { eachPane },
            hasGlass = estimate.hasGlass || !estimate.hasJali,
            hasJali = estimate.hasJali,
            hasGrill = estimate.hasGrill
        )
    }

    private fun buildKitchenSpec(
        estimate: AiPhotoDesignEstimate,
        primaryMat: String,
        doorMat: String
    ): ProductSpec.KitchenCabinetSpec {
        val w = estimate.overallWidthMm.coerceIn(600.0, 4500.0)
        val h = estimate.overallHeightMm.coerceIn(680.0, 1100.0)
        val d = estimate.overallDepthMm.coerceIn(450.0, 850.0)
        val t = estimate.primaryThicknessMm.coerceIn(16.0, 25.0)
        val hints = estimate.compartments.take(6)
        val unitCount = if (hints.isNotEmpty()) hints.size else estimate.compartmentCount.coerceIn(1, 6)
        val innerAvail = (w - (unitCount + 1) * t).coerceAtLeast(unitCount * 200.0)
        val rawRatios = if (hints.isNotEmpty()) hints.map { it.widthRatio.coerceIn(0.2, 5.0) } else List(unitCount) { 1.0 }
        val rSum = rawRatios.sum().coerceAtLeast(1.0)
        val widths = rawRatios.map { (innerAvail * (it / rSum)).coerceAtLeast(180.0) }.toMutableList()
        widths[widths.lastIndex] = (widths.last() + (innerAvail - widths.sum())).coerceAtLeast(180.0)

        val units = (0 until unitCount).map { idx ->
            val hint = hints.getOrNull(idx)
            val hasDoors = (hint?.doorType ?: estimate.doorType) != AlmariDoorType.NONE
            KitchenUnitSpec(
                id = "ku_${idx + 1}",
                label = hint?.label?.takeIf { it.isNotBlank() } ?: "Unit ${idx + 1}",
                widthMm = widths[idx],
                shelvesCount = (hint?.shelvesCount ?: 1).coerceIn(0, 4),
                drawersCount = (hint?.drawersCount ?: if (idx == unitCount - 1) estimate.drawersCount.coerceIn(0, 4) else 1).coerceIn(0, 4),
                hasDoors = hasDoors,
                doorCount = if (!hasDoors) 0 else (hint?.doorCount ?: if (widths[idx] > 650.0) 2 else 1).coerceIn(1, 2)
            )
        }
        return ProductSpec.KitchenCabinetSpec(
            overallWidthMm = w,
            overallHeightMm = h,
            overallDepthMm = d,
            primaryThicknessMm = t,
            primaryMaterialId = if (primaryMat.startsWith("sheet_")) primaryMat else "sheet_plywood_19",
            doorMaterialId = if (doorMat.startsWith("sheet_")) doorMat else "sheet_laminate_19",
            units = units
        )
    }

    private fun buildRackSpec(estimate: AiPhotoDesignEstimate, primaryMat: String): ProductSpec.ShelfRackSpec {
        val w = estimate.overallWidthMm.coerceIn(400.0, 3000.0)
        val h = estimate.overallHeightMm.coerceIn(500.0, 2600.0)
        val d = estimate.overallDepthMm.coerceIn(200.0, 750.0)
        val t = estimate.primaryThicknessMm.coerceIn(16.0, 28.0)
        val cols = estimate.rackColsCount.coerceIn(1, 6)
        val rows = estimate.rackRowsCount.coerceIn(2, 7)
        val colW = ((w - (cols + 1) * t) / cols).coerceAtLeast(140.0)
        val rowH = ((h - (rows + 1) * t) / rows).coerceAtLeast(140.0)
        return ProductSpec.ShelfRackSpec(
            overallWidthMm = w,
            overallHeightMm = h,
            overallDepthMm = d,
            primaryThicknessMm = t,
            primaryMaterialId = if (primaryMat.startsWith("sheet_")) primaryMat else "sheet_plywood_19",
            columnWidthsMm = List(cols) { colW },
            rowHeightsMm = List(rows) { rowH }
        )
    }

    private fun buildCustomSpec(estimate: AiPhotoDesignEstimate, primaryMat: String): ProductSpec.CustomSpec {
        val w = estimate.overallWidthMm.coerceIn(350.0, 3600.0)
        val h = estimate.overallHeightMm.coerceIn(350.0, 2800.0)
        val d = estimate.overallDepthMm.coerceIn(220.0, 2200.0)
        val t = estimate.primaryThicknessMm.coerceIn(12.0, 38.0)

        if (estimate.customParts.isEmpty()) {
            val baseCustom = FreeDesignEngine.createDefaultCustomDesign(
                title = estimate.title,
                widthMm = w,
                heightMm = h,
                depthMm = d,
                thicknessMm = t,
                starterMode = if (h < 1050.0 && d > 500.0) CustomStarterMode.WORKBENCH else CustomStarterMode.BOX_FRAME
            )
            return (baseCustom.spec as ProductSpec.CustomSpec).copy(primaryMaterialId = primaryMat)
        }

        val mappedParts = estimate.customParts.take(28).mapIndexed { index, hint ->
            val orientation = runCatching { BoardOrientation.valueOf(hint.orientation.uppercase()) }
                .getOrDefault(BoardOrientation.FLAT_HORIZONTAL)
            val role = when (hint.preset.uppercase()) {
                "VERTICAL_PARTITION" -> PartRole.PARTITION
                "BACK_PANEL" -> PartRole.BACK
                "LEG_POST" -> PartRole.LEG
                "RAIL_X", "RAIL_Z" -> PartRole.APRON_RAIL
                "DOOR_HINGED", "DOOR_SLIDING" -> PartRole.DOOR
                "DRAWER" -> PartRole.DRAWER_FRONT
                "HANGER_ROD" -> PartRole.ROD
                "GLASS_PANEL", "MIRROR_PANEL", "JALI_PANEL" -> PartRole.DOOR_PANEL
                else -> PartRole.SHELF
            }
            val mat = when (hint.preset.uppercase()) {
                "GLASS_PANEL" -> "glass_clear_6"
                "MIRROR_PANEL" -> "mirror_5"
                "JALI_PANEL" -> "jali_ms_grill"
                "HANGER_ROD" -> "hw_hanger_rod"
                else -> sanitizeMaterialId(hint.materialId, ProductType.CUSTOM)
            }
            val cat = when {
                mat.startsWith("wood_") -> MaterialCategory.SOLID_WOOD
                mat.startsWith("glass") -> MaterialCategory.GLASS
                mat.startsWith("mirror") -> MaterialCategory.MIRROR
                mat.startsWith("jali") -> MaterialCategory.JALI
                mat.startsWith("hw_") -> MaterialCategory.HARDWARE
                else -> MaterialCategory.SHEET
            }
            val len = hint.lengthMm.coerceIn(40.0, 3600.0)
            val wid = hint.widthMm.coerceIn(25.0, 2400.0)
            val thk = hint.thicknessMm.coerceIn(4.0, 80.0)
            val rot = FreeDesignEngine.rotationFor(orientation)
            val candidate = WoodPart(
                id = "ai_part_${index + 1}",
                name = hint.name.trim().ifBlank { "AI Part ${index + 1}" },
                groupId = "ai_custom",
                role = role,
                lengthMm = len,
                widthMm = wid,
                thicknessMm = thk,
                positionMm = Vector3Mm(hint.xMm, hint.yMm, hint.zMm),
                rotationDeg = rot,
                materialId = mat,
                materialCategory = cat,
                isSlidingDoor = hint.preset.equals("DOOR_SLIDING", ignoreCase = true)
            )
            val box = FreeDesignEngine.resolveBoundingDimsMm(candidate)
            candidate.copy(
                positionMm = candidate.positionMm.copy(
                    x = candidate.positionMm.x.coerceIn(-w / 2.0, w / 2.0),
                    y = candidate.positionMm.y.coerceAtLeast(box.heightY / 2.0),
                    z = candidate.positionMm.z.coerceIn(-d / 2.0, d / 2.0)
                )
            )
        }

        return ProductSpec.CustomSpec(
            overallWidthMm = w,
            overallHeightMm = h,
            overallDepthMm = d,
            primaryThicknessMm = t,
            primaryMaterialId = primaryMat,
            starterMode = CustomStarterMode.BLANK,
            customParts = mappedParts
        )
    }
}
