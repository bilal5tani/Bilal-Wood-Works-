package com.bilal.woodworks.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class ProductType(val isPhase1Supported: Boolean, val phaseNumber: Int) {
    ALMARI(true, 1),
    TABLE(true, 1),
    DOOR_CHOWKHAT(true, 1),
    CHAIR(true, 2),
    STOOL(true, 2),
    BED(true, 2),
    WINDOW_FRAME(true, 2),
    KITCHEN_CABINET(true, 2),
    SHELF_RACK(true, 2),
    CUSTOM(true, 3)
}

@Serializable
enum class MaterialCategory {
    SOLID_WOOD,
    SHEET,
    EDGE_BANDING,
    HARDWARE,
    FINISHING,
    GLASS,
    MIRROR,
    JALI
}

@Serializable
enum class GrainDirection {
    ALONG_LENGTH,
    ALONG_WIDTH,
    NONE
}

// WoodJointType has been unified into JointType (see JointCatalog.kt).
// Legacy JSON values are safely migrated via JointTypeSerializer and DesignModel.migrateLegacyJoinery().

@Serializable
enum class PartRole {
    SIDE,
    TOP,
    BOTTOM,
    BACK,
    PLINTH,
    PARTITION,
    SHELF,
    DOOR,
    DRAWER_FRONT,
    DRAWER_SIDE,
    DRAWER_BACK,
    DRAWER_BOTTOM,
    ROD,
    TABLE_TOP,
    LEG,
    APRON_RAIL,
    CHOWKHAT_JAMB,
    CHOWKHAT_HEAD,
    DOOR_STILE,
    DOOR_RAIL,
    DOOR_PANEL,
    SEAT,
    BACKREST,
    ARMREST,
    SLAT,
    HEADBOARD,
    FOOTBOARD,
    COUNTERTOP,
    WINDOW_SHUTTER,
    GRILL_BAR,
    STRETCHER_RAIL,
    CUSTOM
}

@Serializable
data class EdgeBandingSpec(
    val top: Boolean = false,
    val bottom: Boolean = false,
    val left: Boolean = false,
    val right: Boolean = false,
    val bandMaterialId: String = "edge_pvc_2mm",
    val bandThicknessMm: Double? = null
) {
    fun hasAnyEdge(): Boolean = top || bottom || left || right

    fun activeEdgeCount(): Int =
        (if (top) 1 else 0) + (if (bottom) 1 else 0) + (if (left) 1 else 0) + (if (right) 1 else 0)

    fun shortEdgesCode(): String {
        val codes = buildList {
            if (top) add("T")
            if (bottom) add("B")
            if (left) add("L")
            if (right) add("R")
        }
        return if (codes.isEmpty()) "None" else codes.joinToString("•")
    }

    fun bandedLengthMm(lengthMm: Double, widthMm: Double): Double {
        var total = 0.0
        if (top) total += lengthMm
        if (bottom) total += lengthMm
        if (left) total += widthMm
        if (right) total += widthMm
        return total
    }

    fun bandedLengthMeters(lengthMm: Double, widthMm: Double): Double =
        bandedLengthMm(lengthMm, widthMm) / 1000.0
}

@Serializable
data class Vector3Mm(
    val x: Double,
    val y: Double,
    val z: Double
)

@Serializable
data class RotationDeg(
    val rx: Double = 0.0,
    val ry: Double = 0.0,
    val rz: Double = 0.0
)

@Serializable
data class WoodPart(
    val id: String,
    val name: String,
    val groupId: String = "main",
    val role: PartRole,
    val lengthMm: Double,
    val widthMm: Double,
    val thicknessMm: Double,
    val positionMm: Vector3Mm,
    val rotationDeg: RotationDeg = RotationDeg(),
    val materialId: String,
    val materialCategory: MaterialCategory,
    val grainDirection: GrainDirection = GrainDirection.ALONG_LENGTH,
    val jointType: JointType = JointType.BUTT,
    val edgeBanding: EdgeBandingSpec = EdgeBandingSpec(),
    val quantity: Int = 1,
    val isLocked: Boolean = false,
    val openHingeLeft: Boolean = true,
    val isSlidingDoor: Boolean = false,
    val connectedPartIds: List<String> = emptyList(),
    val customColorHex: Long? = null,
    val surfaceFinishId: String? = null,
    val tiltRotationDeg: RotationDeg = RotationDeg(),
    val shapeProfile: TableTopShape = TableTopShape.RECTANGLE,
    val cornerRadiusMm: Double = 0.0
) {
    val areaSqMm: Double get() = lengthMm * widthMm * quantity
}

@Serializable
enum class HardwareType {
    HINGE,
    DRAWER_CHANNEL,
    HANDLE,
    LOCK,
    HANGER_ROD,
    HOLDFAST,
    SCREW_PACK,
    NAILS_GLUE,
    MIRROR_CLIP,
    CAM_LOCK,
    CUSTOM
}

@Serializable
enum class AttachedHardwareCategory {
    HINGE,
    DRAWER_SLIDE,
    CAM_LOCK,
    HANDLE,
    KNOB
}

@Serializable
enum class HardwareAttachmentEdge {
    AUTO_SMART,
    LEFT_EDGE,
    RIGHT_EDGE,
    BOTH_SIDES,
    TOP_EDGE,
    BOTTOM_EDGE
}

@Serializable
data class PartHardwareAttachment(
    val id: String,
    val partId: String,
    val catalogItemId: String,
    val category: AttachedHardwareCategory,
    val name: String,
    val edge: HardwareAttachmentEdge = HardwareAttachmentEdge.AUTO_SMART,
    val quantity: Int = 2,
    val linkedRateId: String,
    val offsetInsetMm: Double = 22.0
)

@Serializable
data class HardwareItem(
    val id: String,
    val rateId: String,
    val name: String,
    val type: HardwareType,
    val quantity: Int,
    val isOverridden: Boolean = false
)

@Serializable
enum class FinishType {
    POLISH,
    PAINT,
    LACQUER,
    NONE
}

@Serializable
data class FinishingSpec(
    val rateId: String = "finish_polish",
    val finishType: FinishType = FinishType.POLISH,
    val areaMultiplier: Double = 1.0
)

@Serializable
enum class LabourMode {
    PER_SQFT,
    PER_DAY,
    FIXED
}

@Serializable
data class CostSettings(
    val labourMode: LabourMode = LabourMode.FIXED,
    val labourRate: Double = 6500.0,
    val labourDays: Double = 3.0,
    val transportCharge: Double = 1500.0,
    val otherCharges: Double = 500.0,
    val profitPercent: Double = 15.0,
    val discountAmount: Double = 0.0,
    val solidWoodWastageOverrides: Map<String, Double> = emptyMap()
)

@Serializable
enum class AlmariDoorType {
    NONE,
    HINGED,
    SLIDING
}

@Serializable
data class CompartmentSpec(
    val id: String,
    val label: String,
    val widthMm: Double,
    val isLocked: Boolean = false,
    val shelvesCount: Int = 3,
    val drawersCount: Int = 0,
    val drawerHeightMm: Double = 180.0,
    val hasHangerRod: Boolean = false,
    val doorType: AlmariDoorType = AlmariDoorType.HINGED,
    val doorCount: Int = 1
)

@Serializable
enum class TableTopShape {
    RECTANGLE,
    ROUNDED_CORNER,
    OVAL,
    CHAMFERED,
    SEMI_ROUND
}

@Serializable
enum class TableLegStyle {
    STRAIGHT,
    TAPERED
}

@Serializable
enum class DoorStyle {
    PANEL,
    FLUSH,
    JALI,
    GLASS
}

@Serializable
enum class DoorLeafType {
    SINGLE,
    DOUBLE
}

@Serializable
enum class OpeningSide {
    LEFT,
    RIGHT,
    BOTH
}

@Serializable
sealed class ProductSpec {
    abstract val overallWidthMm: Double
    abstract val overallHeightMm: Double
    abstract val overallDepthMm: Double
    abstract val primaryThicknessMm: Double
    abstract val primaryMaterialId: String

    @Serializable
    data class AlmariSpec(
        override val overallWidthMm: Double = 1828.8, // 6 ft
        override val overallHeightMm: Double = 2133.6, // 7 ft
        override val overallDepthMm: Double = 609.6, // 2 ft
        override val primaryThicknessMm: Double = 19.0, // 3/4 in
        override val primaryMaterialId: String = "sheet_plywood_19",
        val backThicknessMm: Double = 6.0,
        val backMaterialId: String = "sheet_mdf_6",
        val doorMaterialId: String = "sheet_laminate_19",
        val plinthHeightMm: Double = 80.0,
        val doorGapMm: Double = 2.0,
        val compartments: List<CompartmentSpec> = emptyList()
    ) : ProductSpec()

    @Serializable
    data class TableSpec(
        override val overallWidthMm: Double = 1524.0, // 5 ft length
        override val overallHeightMm: Double = 762.0, // 30 in height
        override val overallDepthMm: Double = 914.4, // 3 ft width
        override val primaryThicknessMm: Double = 25.4, // 1 in top
        override val primaryMaterialId: String = "wood_sheesham",
        val topShape: TableTopShape = TableTopShape.RECTANGLE,
        val cornerRadiusMm: Double = 60.0,
        val legStyle: TableLegStyle = TableLegStyle.STRAIGHT,
        val legCount: Int = 4,
        val legSectionMm: Double = 63.5, // 2.5 in
        val apronHeightMm: Double = 90.0,
        val apronThicknessMm: Double = 22.0,
        val drawersCount: Int = 1,
        val hasLowerShelf: Boolean = false
    ) : ProductSpec()

    @Serializable
    data class DoorChowkhatSpec(
        override val overallWidthMm: Double = 1066.8, // 3.5 ft
        override val overallHeightMm: Double = 2133.6, // 7 ft
        override val overallDepthMm: Double = 127.0, // 5 in wall chowkhat
        override val primaryThicknessMm: Double = 38.1, // 1.5 in leaf
        override val primaryMaterialId: String = "wood_diyar",
        val frameMaterialId: String = "wood_diyar",
        val frameWidthMm: Double = 76.2, // 3 in
        val frameDepthMm: Double = 127.0, // 5 in
        val doorStyle: DoorStyle = DoorStyle.PANEL,
        val leafType: DoorLeafType = DoorLeafType.SINGLE,
        val openingSide: OpeningSide = OpeningSide.LEFT,
        val panelCount: Int = 3,
        val panelHeightsMm: List<Double> = listOf(550.0, 650.0, 520.0),
        val lockedPanelIndices: Set<Int> = emptySet(),
        val stileWidthMm: Double = 114.3 // 4.5 in
    ) : ProductSpec()

    @Serializable
    data class ChairSpec(
        override val overallWidthMm: Double = 457.2, // 18 in
        override val overallHeightMm: Double = 914.4, // 36 in
        override val overallDepthMm: Double = 457.2, // 18 in
        override val primaryThicknessMm: Double = 25.4,
        override val primaryMaterialId: String = "wood_sheesham",
        val seatHeightMm: Double = 457.2, // 18 in
        val legSectionMm: Double = 44.5, // 1.75 in
        val backStyle: ChairBackStyle = ChairBackStyle.SLATS,
        val slatsCount: Int = 4,
        val hasArms: Boolean = false
    ) : ProductSpec()

    @Serializable
    data class StoolSpec(
        override val overallWidthMm: Double = 381.0, // 15 in
        override val overallHeightMm: Double = 609.6, // 24 in
        override val overallDepthMm: Double = 381.0, // 15 in
        override val primaryThicknessMm: Double = 25.4,
        override val primaryMaterialId: String = "wood_sheesham",
        val seatShape: StoolSeatShape = StoolSeatShape.SQUARE,
        val legCount: Int = 4,
        val legSectionMm: Double = 38.1, // 1.5 in
        val hasSupportRails: Boolean = true,
        val footrestHeightMm: Double = 180.0
    ) : ProductSpec()

    @Serializable
    data class BedSpec(
        override val overallWidthMm: Double = 1828.8, // 6 ft King width
        override val overallHeightMm: Double = 1066.8, // 3.5 ft headboard height
        override val overallDepthMm: Double = 2032.0, // 6.67 ft bed length
        override val primaryThicknessMm: Double = 25.4,
        override val primaryMaterialId: String = "wood_sheesham",
        val bedSizePreset: BedSizePreset = BedSizePreset.KING,
        val headboardStyle: BedBoardStyle = BedBoardStyle.PANEL,
        val footboardStyle: BedBoardStyle = BedBoardStyle.PANEL,
        val footboardHeightMm: Double = 457.2, // 18 in
        val platformHeightMm: Double = 381.0, // 15 in
        val slatsCount: Int = 12,
        val storageDrawersCount: Int = 2
    ) : ProductSpec()

    @Serializable
    data class WindowFrameSpec(
        override val overallWidthMm: Double = 1524.0, // 5 ft
        override val overallHeightMm: Double = 1219.2, // 4 ft
        override val overallDepthMm: Double = 101.6, // 4 in wall chowkhat
        override val primaryThicknessMm: Double = 31.75, // 1.25 in shutter
        override val primaryMaterialId: String = "wood_diyar",
        val frameMaterialId: String = "wood_diyar",
        val frameWidthMm: Double = 63.5, // 2.5 in
        val paneWidthsMm: List<Double> = listOf(694.5, 694.5),
        val lockedPaneIndices: Set<Int> = emptySet(),
        val hasGlass: Boolean = true,
        val hasJali: Boolean = true,
        val hasGrill: Boolean = true,
        val grillBarsCount: Int = 5
    ) : ProductSpec()

    @Serializable
    data class KitchenCabinetSpec(
        override val overallWidthMm: Double = 2438.4, // 8 ft
        override val overallHeightMm: Double = 863.6, // 34 in
        override val overallDepthMm: Double = 609.6, // 2 ft
        override val primaryThicknessMm: Double = 19.0,
        override val primaryMaterialId: String = "sheet_plywood_19",
        val doorMaterialId: String = "sheet_laminate_19",
        val backMaterialId: String = "sheet_mdf_6",
        val countertopMaterialId: String = "sheet_laminate_19",
        val countertopThicknessMm: Double = 32.0,
        val countertopOverhangMm: Double = 25.0,
        val plinthHeightMm: Double = 100.0,
        val units: List<KitchenUnitSpec> = emptyList()
    ) : ProductSpec()

    @Serializable
    data class ShelfRackSpec(
        override val overallWidthMm: Double = 1219.2, // 4 ft
        override val overallHeightMm: Double = 1828.8, // 6 ft
        override val overallDepthMm: Double = 355.6, // 14 in
        override val primaryThicknessMm: Double = 19.0,
        override val primaryMaterialId: String = "sheet_plywood_19",
        val backMaterialId: String = "sheet_mdf_6",
        val hasBackPanel: Boolean = true,
        val columnWidthsMm: List<Double> = emptyList(),
        val lockedColumns: Set<Int> = emptySet(),
        val rowHeightsMm: List<Double> = emptyList(),
        val lockedRows: Set<Int> = emptySet()
    ) : ProductSpec()

    @Serializable
    data class CustomSpec(
        override val overallWidthMm: Double = 1219.2, // 4 ft
        override val overallHeightMm: Double = 1828.8, // 6 ft
        override val overallDepthMm: Double = 457.2, // 18 in
        override val primaryThicknessMm: Double = 19.0,
        override val primaryMaterialId: String = "sheet_plywood_19",
        val starterMode: CustomStarterMode = CustomStarterMode.BOX_FRAME,
        val snapEnabled: Boolean = true,
        val snapGridMm: Double = 12.7,
        val customParts: List<WoodPart> = emptyList(),
        val sourceProductType: ProductType? = null,
        val isScratchStudio: Boolean = false
    ) : ProductSpec()
}

@Serializable
enum class ChairBackStyle { SLATS, SOLID, CROSS }

@Serializable
enum class StoolSeatShape { SQUARE, ROUND }

@Serializable
enum class BedSizePreset { SINGLE, QUEEN, KING, CUSTOM }

@Serializable
enum class BedBoardStyle { PANEL, SLATS, LOW }

@Serializable
data class KitchenUnitSpec(
    val id: String,
    val label: String,
    val widthMm: Double,
    val isLocked: Boolean = false,
    val shelvesCount: Int = 1,
    val drawersCount: Int = 1,
    val hasDoors: Boolean = true,
    val doorCount: Int = 1,
    val isSinkUnit: Boolean = false
)

@Serializable
enum class CustomStarterMode { BOX_FRAME, WORKBENCH, BLANK }

enum class FreePartPreset {
    SHELF_BOARD,
    VERTICAL_PARTITION,
    BACK_PANEL,
    LEG_POST,
    RAIL_X,
    RAIL_Z,
    DOOR_HINGED,
    DOOR_SLIDING,
    DRAWER,
    HANGER_ROD,
    GLASS_PANEL,
    MIRROR_PANEL,
    JALI_PANEL,
    TABLE_TOP,
    COUNTERTOP_SLAB,
    BED_SLAT,
    HEADBOARD_PANEL,
    CHAIR_SEAT,
    CHAIR_BACKREST,
    GRILL_BAR
}

enum class BoardOrientation {
    FLAT_HORIZONTAL,
    UPRIGHT_SIDE,
    UPRIGHT_FRONT,
    RAIL_X,
    RAIL_Z,
    FLAT_Z
}

enum class SnapTarget {
    FLOOR,
    LEFT_NEIGHBOR,
    RIGHT_NEIGHBOR,
    ON_TOP_NEIGHBOR,
    UNDER_NEIGHBOR,
    FRONT_FLUSH,
    BACK_FLUSH,
    CENTER_X,
    CENTER_Z
}

enum class FreePrimitiveType {
    LENGTH_TIMBER,
    POST_LEG,
    PLYWOOD_SHEET,
    MDF_SHEET,
    LAMINATE_UV_SHEET,
    PVC_SHEET,
    PVC_GOLA,
    PVC_TRIM_STRIP,
    BACK_SHEET_6MM,
    GLASS_PANEL,
    MIRROR_PANEL,
    JALI_PANEL,
    HARDWARE_ROD
}

enum class StudioArrayAxis {
    X,
    Y,
    Z
}

enum class CarpenterJoinSide {
    ON_FLOOR,
    ON_TOP,
    LEFT_SIDE,
    RIGHT_SIDE,
    FRONT_FACE,
    BACK_FACE,
    FIT_INSIDE
}

@Serializable
enum class JoineryConnectMode {
    AUTO_SMART,
    MANUAL
}

@Serializable
enum class ChoolJointOverrideMode {
    CHOOL_AND_HOLE,
    PLAIN_BUTT
}

@Serializable
data class ChoolJointAssignment(
    val id: String,
    val tenonPartId: String,
    val mortisePartId: String,
    val mode: ChoolJointOverrideMode = ChoolJointOverrideMode.CHOOL_AND_HOLE,
    /** Unified joint type for this pair; null means Auto Smart chooses the best valid joint. */
    val jointType: JointType? = null,
    /** Legacy field kept strictly for backward-compatible JSON loading; migrated into [jointType]. */
    val template: String? = null,
    val customTenonDepthMm: Double? = null,
    val customTenonWidthMm: Double? = null,
    val customTenonThicknessMm: Double? = null,
    val selectionReason: String? = null
) {
    val resolvedJointType: JointType?
        get() = jointType ?: JointType.fromLegacyName(template)
}

@Serializable
data class DesignModel(
    val id: String,
    val title: String,
    val productType: ProductType,
    val spec: ProductSpec,
    val parts: List<WoodPart>,
    val hardwareItems: List<HardwareItem>,
    val finishingSpec: FinishingSpec = FinishingSpec(),
    val costSettings: CostSettings = CostSettings(),
    val partMaterialOverrides: Map<String, String> = emptyMap(),
    val partThicknessOverrides: Map<String, Double> = emptyMap(),
    val partEdgeOverrides: Map<String, EdgeBandingSpec> = emptyMap(),
    val partGrainOverrides: Map<String, GrainDirection> = emptyMap(),
    /** Deprecated legacy override map kept only for deserializing older saved designs; migrated into WoodPart.jointType. */
    val partJointOverrides: Map<String, JointType> = emptyMap(),
    val partColorOverrides: Map<String, Long> = emptyMap(),
    val partFinishOverrides: Map<String, String> = emptyMap(),
    val hardwareAttachments: List<PartHardwareAttachment> = emptyList(),
    val choolJointAssignments: List<ChoolJointAssignment> = emptyList(),
    val isAiEstimate: Boolean = false,
    val completedCutKeys: Set<String> = emptySet(),
    val autoRotateCutting: Boolean = false,
    val isSavedTemplate: Boolean = false,
    val templateCategory: ProductType? = null,
    val bayLayoutRoot: BayNode? = null
) {
    /**
     * Migrates legacy saved joinery fields into the single source of truth:
     * - Copies any legacy [partJointOverrides] onto each [WoodPart.jointType] (and clears the map).
     * - Copies any legacy [ChoolJointAssignment.template] string into [ChoolJointAssignment.jointType].
     * - Syncs [ProductSpec.CustomSpec.customParts] when present.
     */
    fun migrateLegacyJoinery(): DesignModel {
        val hasLegacyPartMap = partJointOverrides.isNotEmpty()
        val hasLegacyTemplates = choolJointAssignments.any { it.template != null }
        val hasSheetChoolPart = parts.any {
            it.materialCategory == MaterialCategory.SHEET && it.jointType.spec.requiresSolidWood
        }
        val partById = parts.associateBy { it.id }
        val hasSheetChoolAssignment = choolJointAssignments.any { a ->
            val j = a.resolvedJointType
            val pA = partById[a.tenonPartId]
            val pB = partById[a.mortisePartId]
            j != null && j.spec.requiresSolidWood &&
                (pA?.materialCategory == MaterialCategory.SHEET || pB?.materialCategory == MaterialCategory.SHEET)
        }
        if (!hasLegacyPartMap && !hasLegacyTemplates && !hasSheetChoolPart && !hasSheetChoolAssignment) return this

        fun sanitizePartJoint(part: WoodPart): WoodPart {
            val legacy = if (hasLegacyPartMap) partJointOverrides[part.id] else null
            val candidate = if (legacy != null && part.jointType == JointType.BUTT) legacy else part.jointType
            val sanitized = if (part.materialCategory == MaterialCategory.SHEET && candidate.spec.requiresSolidWood) {
                if (part.role == PartRole.BACK || part.role == PartRole.DRAWER_BOTTOM || part.thicknessMm < 12.0) {
                    JointType.NAIL_AND_GLUE
                } else {
                    JointType.CONFIRMAT_SCREW
                }
            } else {
                candidate
            }
            return if (sanitized != part.jointType) part.copy(jointType = sanitized) else part
        }

        val migratedParts = parts.map(::sanitizePartJoint)
        val migratedSpec = if (spec is ProductSpec.CustomSpec) {
            spec.copy(customParts = spec.customParts.map(::sanitizePartJoint))
        } else {
            spec
        }
        val migratedPartById = migratedParts.associateBy { it.id }
        val migratedAssignments = choolJointAssignments.map { assignment ->
            val resolved = assignment.resolvedJointType
            val pA = migratedPartById[assignment.tenonPartId]
            val pB = migratedPartById[assignment.mortisePartId]
            val replacement = if (resolved != null && resolved.spec.requiresSolidWood && pA != null && pB != null &&
                (pA.materialCategory == MaterialCategory.SHEET || pB.materialCategory == MaterialCategory.SHEET)
            ) {
                JointCatalog.defaultSheetFastener(pA, pB)
            } else {
                resolved
            }
            if (assignment.template != null || replacement != assignment.jointType) {
                assignment.copy(
                    jointType = replacement,
                    template = null
                )
            } else {
                assignment
            }
        }
        return copy(
            spec = migratedSpec,
            parts = migratedParts,
            partJointOverrides = emptyMap(),
            choolJointAssignments = migratedAssignments
        )
    }
}

@Serializable
data class ShopRule(
    val id: String,
    val materialCategory: MaterialCategory,
    val thicknessMm: Double,
    val maxDoorWidthMm: Double = 600.0,
    val maxShelfSpanMm: Double = 900.0,
    val minCompartmentWidthMm: Double = 250.0,
    val minPanelHeightMm: Double = 180.0,
    val sheetLengthMm: Double = 2438.4, // 8 ft
    val sheetWidthMm: Double = 1219.2, // 4 ft
    val sawKerfMm: Double = 3.0,
    val edgeTrimMm: Double = 10.0
)

enum class SuggestionType {
    DOOR_TOO_WIDE,
    SHELF_SPAN_TOO_LONG,
    PART_EXCEEDS_SHEET
}

data class ShopRuleSuggestion(
    val type: SuggestionType,
    val targetId: String,
    val targetLabel: String,
    val actualMm: Double,
    val limitMm: Double,
    val dimensionLabel: String? = null
)

sealed class ResizeOutcome {
    data class Success(
        val updatedDesign: DesignModel,
        val suggestions: List<ShopRuleSuggestion> = emptyList()
    ) : ResizeOutcome()

    data class Blocked(
        val reason: ResizeBlockedReason
    ) : ResizeOutcome()
}

sealed class ResizeBlockedReason {
    data object NoUnlockedCompartment : ResizeBlockedReason()
    data class BelowMinimumWidth(val label: String, val minWidthMm: Double) : ResizeBlockedReason()
    data class OverallSizeTooSmall(val minRequiredMm: Double) : ResizeBlockedReason()
    data object CannotRemoveLastCompartment : ResizeBlockedReason()
    data object NoUnlockedPanel : ResizeBlockedReason()
    data class BelowMinimumPanelHeight(val panelNumber: Int, val minHeightMm: Double) : ResizeBlockedReason()
    data object InvalidDimension : ResizeBlockedReason()
    data class PartIsLocked(val partName: String) : ResizeBlockedReason()
}
