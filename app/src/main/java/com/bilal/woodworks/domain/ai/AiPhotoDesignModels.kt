package com.bilal.woodworks.domain.ai

import com.bilal.woodworks.domain.model.*
import kotlinx.serialization.Serializable

@Serializable
data class AiCompartmentHint(
    val label: String,
    val widthRatio: Double = 1.0,
    val shelvesCount: Int = 3,
    val drawersCount: Int = 0,
    val hasHangerRod: Boolean = false,
    val doorType: AlmariDoorType = AlmariDoorType.HINGED,
    val doorCount: Int = 1
)

@Serializable
data class AiCustomPartHint(
    val name: String,
    val preset: String = "SHELF_BOARD",
    val orientation: String = "FLAT_HORIZONTAL",
    val lengthMm: Double,
    val widthMm: Double,
    val thicknessMm: Double = 19.0,
    val xMm: Double = 0.0,
    val yMm: Double = 500.0,
    val zMm: Double = 0.0,
    val materialId: String = "sheet_plywood_19"
)

@Serializable
data class AiPhotoDesignEstimate(
    val productType: ProductType,
    val title: String,
    val confidence: String = "MEDIUM",
    val overallWidthMm: Double,
    val overallHeightMm: Double,
    val overallDepthMm: Double,
    val primaryThicknessMm: Double = 19.0,
    val primaryMaterialId: String = "sheet_plywood_19",
    val doorMaterialId: String = "sheet_laminate_19",
    val finishType: FinishType = FinishType.POLISH,
    val compartmentCount: Int = 3,
    val doorType: AlmariDoorType = AlmariDoorType.HINGED,
    val doorStyle: DoorStyle = DoorStyle.PANEL,
    val doorLeafType: DoorLeafType = DoorLeafType.SINGLE,
    val doorPanelCount: Int = 3,
    val drawersCount: Int = 0,
    val shelvesCount: Int = 3,
    val hasHangerRod: Boolean = false,
    val rackRowsCount: Int = 4,
    val rackColsCount: Int = 3,
    val hasGlass: Boolean = false,
    val hasJali: Boolean = false,
    val hasGrill: Boolean = false,
    val tableTopShape: TableTopShape = TableTopShape.RECTANGLE,
    val chairHasArms: Boolean = false,
    val compartments: List<AiCompartmentHint> = emptyList(),
    val customParts: List<AiCustomPartHint> = emptyList(),
    val assumptionsSummary: String = ""
)
