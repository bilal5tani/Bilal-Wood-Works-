package com.bilal.woodworks.domain.model

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/**
 * Logical grouping for the unified 33-type woodworking joint catalog.
 */
@Serializable
enum class JointGroup(
    val displayLabel: String,
    val urduLabel: String,
    val isAdvanced: Boolean = false,
    val colorHex: Long = 0xFF8D6E63
) {
    BASIC("Basic", "بنیادی", colorHex = 0xFF78909C),
    CORNER("Corner", "کونے", colorHex = 0xFFEF6C00),
    FRAME("Frame", "فریم", colorHex = 0xFF2E7D32),
    LOOSE_FASTENERS("Loose / Fasteners", "ڈول اور پیچ", colorHex = 0xFF1565C0),
    LENGTHENING("Lengthening", "لمبائی جوڑ", colorHex = 0xFF6A1B9A),
    LOCAL_ESSENTIALS("Local (Pakistan)", "مقامی مستری جوڑ", colorHex = 0xFFC62828),
    ADVANCED("Advanced", "ایڈوانسڈ جوڑ", isAdvanced = true, colorHex = 0xFF00838F)
}

/**
 * Physical contact relationship between two touching parts.
 */
enum class JointContactKind(val displayLabel: String) {
    END_TO_FACE("End-to-Face"),
    END_TO_END("End-to-End"),
    EDGE_TO_EDGE("Edge-to-Edge"),
    FACE_TO_FACE("Face-to-Face"),
    CORNER_MITER("Corner / Miter"),
    LENGTHWISE("Lengthwise")
}

/**
 * Workshop tools selectable in the user's "My Tools" setting for smart joinery suggestions.
 */
@Serializable
enum class WorkshopTool(
    val displayLabel: String,
    val urduLabel: String,
    val isSpecialTool: Boolean = false
) {
    HAND_TOOLS("Hand Tools (Chisel/Saw)", "دستی اوزار (چھیز/آری)", isSpecialTool = false),
    DRILL("Drill / Driver", "ڈرل مشین", isSpecialTool = false),
    CLAMPS("Bar Clamps", "کلیمپ", isSpecialTool = false),
    ROUTER("Router", "راؤٹر", isSpecialTool = true),
    TABLE_SAW("Table Saw", "ٹیبل آری", isSpecialTool = true),
    MITER_SAW("Miter Saw", "مائٹر آری", isSpecialTool = true),
    POCKET_JIG("Pocket-Hole Jig", "پاکٹ ہول جگ", isSpecialTool = true),
    DOWEL_JIG("Dowel Jig", "ڈول جگ", isSpecialTool = true),
    BISCUIT_JOINER("Biscuit Joiner", "بسکٹ مشین", isSpecialTool = true),
    DOMINO_CUTTER("Loose-Tenon Cutter", "ڈومینو کٹر", isSpecialTool = true);

    companion object {
        val defaultAll: Set<WorkshopTool> = entries.toSet()
        val basicOnly: Set<WorkshopTool> = entries.filter { !it.isSpecialTool }.toSet()
    }
}

/**
 * Visual/geometric family mapped by 3D renderer (SceneView / Filament) so all 33 joint types
 * render with accurate geometry or a clear simplified shape colored per joint group.
 */
enum class JointGeometryKind {
    BUTT,
    TENON_MORTISE,
    LAP,
    DOVETAIL,
    DADO_GROOVE,
    MITER,
    FINGER,
    FASTENER_PIN,
    SCARF,
    HARDWARE_BRACKET,
    BUTTERFLY_KEY
}

/**
 * Hardware consumed automatically per joint instance when used in a design.
 */
data class JointHardwareRequirement(
    val rateId: String,
    val hardwareId: String,
    val name: String,
    val quantityPerJoint: Int,
    val hardwareType: HardwareType,
    val defaultUnitRate: Double,
    val scaleByContactLength: Boolean = false,
    val spacingMm: Double = 0.0,
    val unitLabel: String = "pcs"
)

/**
 * Lenient serializer that accepts legacy enum names from older saved designs
 * (e.g. WoodJointType.NONE -> BUTT, ChoolJointType.DOVETAIL -> THROUGH_DOVETAIL,
 * JoineryPresetTemplate.DADO_HOUSING -> DADO_HOUSING).
 */
object JointTypeSerializer : KSerializer<JointType> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("com.bilal.woodworks.domain.model.JointType", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: JointType) {
        encoder.encodeString(value.name)
    }

    override fun deserialize(decoder: Decoder): JointType {
        val raw = runCatching { decoder.decodeString() }.getOrDefault("BUTT")
        return JointType.fromLegacyName(raw) ?: JointType.BUTT
    }
}

/**
 * Single unified enum of all 33 woodworking joints:
 * - Basic (6)
 * - Corner (6)
 * - Frame (4)
 * - Loose / Fasteners (7)
 * - Lengthening (1)
 * - Local Workshop Essentials / Pakistan (5)
 * - Advanced (4, hidden behind toggle by default)
 */
@Serializable(with = JointTypeSerializer::class)
enum class JointType {
    // Basic (6)
    BUTT,
    RABBET,
    DADO_HOUSING,
    GROOVE,
    TONGUE_AND_GROOVE,
    HALF_LAP,

    // Corner (6)
    MITER,
    SPLINE_MITER,
    FINGER_BOX,
    THROUGH_DOVETAIL,
    HALF_BLIND_DOVETAIL,
    CROSS_LAP,

    // Frame (4)
    MORTISE_TENON,
    THROUGH_TENON,
    HAUNCHED_TENON,
    BRIDLE,

    // Loose / Fasteners (7)
    DOWEL,
    BISCUIT,
    POCKET_HOLE,
    LOOSE_TENON,
    SPLINE,
    CAM_LOCK,
    SCREW_AND_PLUG,

    // Lengthening (1)
    SCARF,

    // Local Workshop Essentials - Pakistan (5)
    NAIL_AND_GLUE,
    SCREW_AND_GLUE,
    CONFIRMAT_SCREW,
    L_BRACKET,
    Z_CLIP,

    // Advanced - hidden by default (4)
    SLIDING_DOVETAIL,
    WEDGED_TENON,
    STUB_TENON,
    BUTTERFLY_KEY;

    val spec: JointSpec get() = JointCatalog.specOf(this)
    val group: JointGroup get() = spec.group
    val displayLabel: String get() = spec.displayLabel
    val urduLabel: String get() = spec.urduLabel
    val shortCode: String get() = spec.shortCode
    val specNote: String get() = spec.workshopNote
    val isSpecified: Boolean get() = this != BUTT
    val isAdvanced: Boolean get() = spec.isAdvanced

    companion object {
        fun fromLegacyName(raw: String?): JointType? {
            if (raw.isNullOrBlank()) return null
            val normalized = raw.trim().uppercase()
            return when (normalized) {
                "NONE", "PLAIN_BUTT", "BUTT_JOINT" -> BUTT
                "DOVETAIL" -> THROUGH_DOVETAIL
                "DADO", "HOUSING", "DADO_JOINT" -> DADO_HOUSING
                "CHOOL_AND_HOLE", "M_T", "M&T", "MORTISE_AND_TENON" -> MORTISE_TENON
                "HALF-LAP", "HALFLAP" -> HALF_LAP
                "CROSS-LAP", "CROSSLAP" -> CROSS_LAP
                "FINGER", "BOX", "BOX_JOINT", "FINGER_JOINT" -> FINGER_BOX
                "CAM-LOCK", "KD", "MINIFIX" -> CAM_LOCK
                "SCREW_PLUG", "SCREW" -> SCREW_AND_PLUG
                "NAIL_GLUE", "NAIL" -> NAIL_AND_GLUE
                "SCREW_GLUE" -> SCREW_AND_GLUE
                "CONFIRMAT", "CONFIRMAT_7X50" -> CONFIRMAT_SCREW
                "ANGLE_IRON", "L_ANGLE", "BRACKET" -> L_BRACKET
                "FIGURE_8", "TABLE_CLIP", "ZCLIP" -> Z_CLIP
                "BOWTIE", "BOWTIE_KEY", "BUTTERFLY" -> BUTTERFLY_KEY
                "AUTO_SMART" -> null
                else -> entries.firstOrNull { it.name == normalized }
            }
        }
    }
}

/**
 * Single data-table entry describing every aspect of a woodworking joint:
 * identity, ratings, Roman Urdu/Urdu tips, geometry rules, tool needs,
 * proportion parameters, cut-list allowance, hardware, 3D kind & PDF workshop note.
 */
data class JointSpec(
    val type: JointType,
    val group: JointGroup,
    val displayLabel: String,
    val urduLabel: String,
    val shortCode: String,
    val iconId: String,
    val strengthRating: Int, // 1..5
    val difficultyRating: Int, // 1..5
    val recommendedUse: String,
    val recommendedUseUrdu: String,
    val tipRomanUrdu: String,
    val workshopNote: String,
    val requiredHardware: List<JointHardwareRequirement> = emptyList(),
    /** Fraction of receiving member thickness added per joint end (e.g. 0.667 for standard Chool/Saal). */
    val lengthAllowanceFactor: Double = 0.0,
    /** Fraction of receiving member thickness added to width when applicable (e.g. rabbet/T&G tongue). */
    val widthAllowanceFactor: Double = 0.0,
    val geometryKind: JointGeometryKind,
    val supportedContacts: Set<JointContactKind> = setOf(JointContactKind.END_TO_FACE),
    val minBoardThicknessMm: Double = 6.0,
    val minOverlapMm: Double = 10.0,
    val requiresSolidWood: Boolean = false,
    val requiresCoplanarEdges: Boolean = false,
    val requiresCollinearEndToEnd: Boolean = false,
    val requiresRightAngleCorner: Boolean = false,
    val allowedRolesA: Set<PartRole>? = null,
    val allowedRolesB: Set<PartRole>? = null,
    val supportsTenonSwap: Boolean = false,
    val isStructuralChool: Boolean = false,
    val is3DApproximation: Boolean = false,
    val isAdvanced: Boolean = false,
    val defaultDepthRatio: Double = 0.0,
    val maxDepthRatio: Double = 0.80,
    val minDepthMm: Double = 0.0,
    val maxDepthMm: Double = 80.0,
    val recommendedSpacingMm: Double? = null,
    val slopeRatio: String? = null,
    val miterAngleDeg: Double = 0.0,
    val requiredTools: Set<WorkshopTool> = setOf(WorkshopTool.HAND_TOOLS, WorkshopTool.CLAMPS),
    val usesGlue: Boolean = true,
    val toolSummary: String = "Hand tools"
) {
    val specialToolsRequired: Boolean
        get() = requiredTools.any { it.isSpecialTool }
}

/**
 * Unified single-source-of-truth specification table for ALL 33 woodworking joints.
 */
object JointCatalog {

    private val dowelHardware = listOf(
        JointHardwareRequirement(
            rateId = "hw_dowel_8mm",
            hardwareId = "hw_joint_dowel",
            name = "Fluted Wooden Dowels",
            quantityPerJoint = 2,
            hardwareType = HardwareType.CUSTOM,
            defaultUnitRate = 8.0,
            scaleByContactLength = true,
            spacingMm = 100.0
        )
    )

    private val biscuitHardware = listOf(
        JointHardwareRequirement(
            rateId = "hw_biscuit_20",
            hardwareId = "hw_joint_biscuit",
            name = "Beechwood Biscuits (#0/#10/#20)",
            quantityPerJoint = 2,
            hardwareType = HardwareType.CUSTOM,
            defaultUnitRate = 18.0,
            scaleByContactLength = true,
            spacingMm = 150.0
        )
    )

    private val pocketScrewHardware = listOf(
        JointHardwareRequirement(
            rateId = "hw_pocket_screw",
            hardwareId = "hw_joint_pocket_screw",
            name = "Pocket Hole Coarse Screws",
            quantityPerJoint = 2,
            hardwareType = HardwareType.SCREW_PACK,
            defaultUnitRate = 15.0,
            scaleByContactLength = true,
            spacingMm = 100.0
        )
    )

    private val camLockHardware = listOf(
        JointHardwareRequirement(
            rateId = "hw_cam_lock",
            hardwareId = "hw_joint_cam_lock",
            name = "Cam-Lock (KD) Set (2 cam + 2 bolt + 2 dowel)",
            quantityPerJoint = 2,
            hardwareType = HardwareType.CAM_LOCK,
            defaultUnitRate = 110.0
        )
    )

    private val screwPlugHardware = listOf(
        JointHardwareRequirement(
            rateId = "hw_screw_plug",
            hardwareId = "hw_joint_screw_plug",
            name = "Countersunk Screw & Wood Plug",
            quantityPerJoint = 2,
            hardwareType = HardwareType.SCREW_PACK,
            defaultUnitRate = 25.0,
            scaleByContactLength = true,
            spacingMm = 140.0
        )
    )

    private val looseTenonHardware = listOf(
        JointHardwareRequirement(
            rateId = "hw_loose_tenon",
            hardwareId = "hw_joint_loose_tenon",
            name = "Beech Loose Tenon Slip (Domino)",
            quantityPerJoint = 1,
            hardwareType = HardwareType.CUSTOM,
            defaultUnitRate = 45.0
        )
    )

    private val splineHardware = listOf(
        JointHardwareRequirement(
            rateId = "hw_spline_strip",
            hardwareId = "hw_joint_spline",
            name = "Hardwood Spline Key",
            quantityPerJoint = 1,
            hardwareType = HardwareType.CUSTOM,
            defaultUnitRate = 30.0
        )
    )

    private val nailGlueHardware = listOf(
        JointHardwareRequirement(
            rateId = "hw_wire_nails",
            hardwareId = "hw_joint_wire_nails",
            name = "Finish Wire Nails (Kile)",
            quantityPerJoint = 2,
            hardwareType = HardwareType.NAILS_GLUE,
            defaultUnitRate = 3.0,
            scaleByContactLength = true,
            spacingMm = 125.0
        )
    )

    private val screwGlueHardware = listOf(
        JointHardwareRequirement(
            rateId = "hw_wood_screw",
            hardwareId = "hw_joint_wood_screw",
            name = "Countersunk Wood Screws",
            quantityPerJoint = 2,
            hardwareType = HardwareType.SCREW_PACK,
            defaultUnitRate = 10.0,
            scaleByContactLength = true,
            spacingMm = 125.0
        )
    )

    private val confirmatHardware = listOf(
        JointHardwareRequirement(
            rateId = "hw_confirmat_7x50",
            hardwareId = "hw_joint_confirmat",
            name = "Confirmat Screws (7×50 mm)",
            quantityPerJoint = 2,
            hardwareType = HardwareType.SCREW_PACK,
            defaultUnitRate = 22.0,
            scaleByContactLength = true,
            spacingMm = 175.0
        )
    )

    private val lBracketHardware = listOf(
        JointHardwareRequirement(
            rateId = "hw_l_bracket",
            hardwareId = "hw_joint_l_bracket",
            name = "L-Bracket / Angle Iron + 4 Screws",
            quantityPerJoint = 1,
            hardwareType = HardwareType.CUSTOM,
            defaultUnitRate = 85.0,
            scaleByContactLength = true,
            spacingMm = 350.0
        )
    )

    private val zClipHardware = listOf(
        JointHardwareRequirement(
            rateId = "hw_z_clip",
            hardwareId = "hw_joint_z_clip",
            name = "Z-Clip / Figure-8 Tabletop Fastener",
            quantityPerJoint = 1,
            hardwareType = HardwareType.CUSTOM,
            defaultUnitRate = 65.0,
            scaleByContactLength = true,
            spacingMm = 350.0
        )
    )

    private val wedgeHardware = listOf(
        JointHardwareRequirement(
            rateId = "hw_tenon_wedge",
            hardwareId = "hw_joint_wedge",
            name = "Hardwood Tenon Wedges (1:8 slope)",
            quantityPerJoint = 2,
            hardwareType = HardwareType.CUSTOM,
            defaultUnitRate = 15.0
        )
    )

    private val tableTopRoles = setOf(PartRole.TABLE_TOP, PartRole.COUNTERTOP)
    private val apronRoles = setOf(PartRole.APRON_RAIL)

    val allSpecs: List<JointSpec> = listOf(
        // ==================== BASIC (6) ====================
        JointSpec(
            type = JointType.BUTT,
            group = JointGroup.BASIC,
            displayLabel = "Butt Joint",
            urduLabel = "بٹ جوڑ / سادہ جوڑ",
            shortCode = "Butt",
            iconId = "joint_butt",
            strengthRating = 1,
            difficultyRating = 1,
            recommendedUse = "Light trim, temporary jigs, or backed boxes.",
            recommendedUseUrdu = "ہلکے فریم اور سادہ پینل جہاں زیادہ وزن نہ ہو۔",
            tipRomanUrdu = "Halka aur aasaan jor — glue aur clamp se lagayen, bhari wazan ke liye screw ya dowel add karein.",
            workshopNote = "Square cut 90° edges, glue + clamps (reinforce for heavy load).",
            geometryKind = JointGeometryKind.BUTT,
            supportedContacts = setOf(
                JointContactKind.END_TO_FACE,
                JointContactKind.EDGE_TO_EDGE,
                JointContactKind.FACE_TO_FACE,
                JointContactKind.END_TO_END
            ),
            minBoardThicknessMm = 6.0,
            minOverlapMm = 6.0,
            requiredTools = setOf(WorkshopTool.HAND_TOOLS, WorkshopTool.CLAMPS),
            toolSummary = "Hand saw, clamps"
        ),
        JointSpec(
            type = JointType.RABBET,
            group = JointGroup.BASIC,
            displayLabel = "Rabbet",
            urduLabel = "ریبیٹ / پتری کھانچا",
            shortCode = "Rabbet",
            iconId = "joint_rabbet",
            strengthRating = 3,
            difficultyRating = 2,
            recommendedUse = "Cabinet backs, drawer bottoms, and carcass corners.",
            recommendedUseUrdu = "الماری کی بیک شیٹ اور کونے کے جوڑ کے لیے۔",
            tipRomanUrdu = "Sheet ke kinaray par 1/3 gehra khancha (patam) — back ply aur almari ke konon ke liye behtreen.",
            workshopNote = "Step cut 1/3 board thickness deep (max 1/2), width = mating thickness; router or table saw.",
            lengthAllowanceFactor = 0.33,
            widthAllowanceFactor = 0.33,
            geometryKind = JointGeometryKind.DADO_GROOVE,
            supportedContacts = setOf(JointContactKind.END_TO_FACE, JointContactKind.CORNER_MITER),
            minBoardThicknessMm = 8.0,
            minOverlapMm = 10.0,
            supportsTenonSwap = true,
            isStructuralChool = false,
            defaultDepthRatio = 0.33,
            maxDepthRatio = 0.50,
            minDepthMm = 2.0,
            maxDepthMm = 25.0,
            requiredTools = setOf(WorkshopTool.ROUTER, WorkshopTool.CLAMPS),
            toolSummary = "Router / Table saw"
        ),
        JointSpec(
            type = JointType.DADO_HOUSING,
            group = JointGroup.BASIC,
            displayLabel = "Dado (Housing)",
            urduLabel = "ڈاڈو / خانچا جوڑ",
            shortCode = "Dado",
            iconId = "joint_dado",
            strengthRating = 4,
            difficultyRating = 2,
            recommendedUse = "Fixed shelves and cabinet vertical partitions.",
            recommendedUseUrdu = "فکس شیلف اور پارٹیشن کو سائیڈ میں مضبوط جمانے کے لیے۔",
            tipRomanUrdu = "Shelf ko side mein jamane ke liye 1/3 gehra dado — wazan uthane ke liye bohat mazboot.",
            workshopNote = "Cross-grain trench 1/3 board thickness deep (max 1/2), width = shelf thickness; router + glue.",
            lengthAllowanceFactor = 0.33,
            geometryKind = JointGeometryKind.DADO_GROOVE,
            supportedContacts = setOf(JointContactKind.END_TO_FACE),
            minBoardThicknessMm = 6.0,
            minOverlapMm = 12.0,
            supportsTenonSwap = true,
            isStructuralChool = false,
            defaultDepthRatio = 0.33,
            maxDepthRatio = 0.50,
            minDepthMm = 2.0,
            maxDepthMm = 25.0,
            requiredTools = setOf(WorkshopTool.ROUTER, WorkshopTool.CLAMPS),
            toolSummary = "Router / Table saw"
        ),
        JointSpec(
            type = JointType.GROOVE,
            group = JointGroup.BASIC,
            displayLabel = "Groove",
            urduLabel = "نالی / گروو جوڑ",
            shortCode = "Groove",
            iconId = "joint_groove",
            strengthRating = 3,
            difficultyRating = 2,
            recommendedUse = "Floating door panels, drawer bottoms, and back ply.",
            recommendedUseUrdu = "دروازے کے پینل اور دراز کے تلے کے لیے۔",
            tipRomanUrdu = "Reshay ke sath nali (jhiri) banayen — drawer bottom aur door panel hawa ke sath phail saken.",
            workshopNote = "Along-grain channel 1/3 board thickness deep, width = panel thickness (dry-fit floating).",
            lengthAllowanceFactor = 0.33,
            geometryKind = JointGeometryKind.DADO_GROOVE,
            supportedContacts = setOf(JointContactKind.END_TO_FACE, JointContactKind.LENGTHWISE),
            minBoardThicknessMm = 8.0,
            minOverlapMm = 12.0,
            supportsTenonSwap = true,
            isStructuralChool = false,
            defaultDepthRatio = 0.33,
            maxDepthRatio = 0.50,
            minDepthMm = 2.0,
            maxDepthMm = 20.0,
            requiredTools = setOf(WorkshopTool.TABLE_SAW, WorkshopTool.ROUTER),
            usesGlue = false,
            toolSummary = "Table saw / Router"
        ),
        JointSpec(
            type = JointType.TONGUE_AND_GROOVE,
            group = JointGroup.BASIC,
            displayLabel = "Tongue & Groove",
            urduLabel = "ٹنگ اینڈ گروو / نر مادہ",
            shortCode = "T&G",
            iconId = "joint_tg",
            strengthRating = 4,
            difficultyRating = 3,
            recommendedUse = "Wide tabletop glue-ups, wall cladding, and floorboards.",
            recommendedUseUrdu = "چوڑے پینل جوڑنے، دیوار کی لکڑی اور فرش کے لیے۔",
            tipRomanUrdu = "Nar-mada patti se wide panel bilkul seedha jurta hai — glue up ke liye ideal.",
            workshopNote = "Matching tongue (1/3 thickness) into groove; add tongue allowance to board width.",
            widthAllowanceFactor = 0.33,
            geometryKind = JointGeometryKind.DADO_GROOVE,
            supportedContacts = setOf(JointContactKind.EDGE_TO_EDGE, JointContactKind.LENGTHWISE),
            minBoardThicknessMm = 12.0,
            minOverlapMm = 20.0,
            supportsTenonSwap = true,
            isStructuralChool = true,
            defaultDepthRatio = 0.33,
            maxDepthRatio = 0.50,
            minDepthMm = 4.0,
            maxDepthMm = 16.0,
            requiredTools = setOf(WorkshopTool.ROUTER, WorkshopTool.CLAMPS),
            toolSummary = "Router / Shaper, clamps"
        ),
        JointSpec(
            type = JointType.HALF_LAP,
            group = JointGroup.BASIC,
            displayLabel = "Half-Lap",
            urduLabel = "ہاف لیپ / آدھا آدھا جوڑ",
            shortCode = "H-Lap",
            iconId = "joint_half_lap",
            strengthRating = 4,
            difficultyRating = 2,
            recommendedUse = "Frames, stretchers, base aprons, and flat rails.",
            recommendedUseUrdu = "فریم کے کونے، بیس پٹیاں اور سادہ مضبوط جوڑ کے لیے۔",
            tipRomanUrdu = "Dono lakriyon ko aadha-aadha (50%) kat kar milayen — satah barabar aur mazboot jor.",
            workshopNote = "Remove 50% thickness from both overlapping members; glue + clamps.",
            lengthAllowanceFactor = 0.50,
            geometryKind = JointGeometryKind.LAP,
            supportedContacts = setOf(JointContactKind.END_TO_FACE, JointContactKind.CORNER_MITER),
            minBoardThicknessMm = 12.0,
            minOverlapMm = 20.0,
            supportsTenonSwap = true,
            isStructuralChool = true,
            defaultDepthRatio = 0.75,
            maxDepthRatio = 0.80,
            minDepthMm = 8.0,
            maxDepthMm = 80.0,
            requiredTools = setOf(WorkshopTool.HAND_TOOLS, WorkshopTool.CLAMPS),
            toolSummary = "Hand saw / Chisel, clamps"
        ),

        // ==================== CORNER (6) ====================
        JointSpec(
            type = JointType.MITER,
            group = JointGroup.CORNER,
            displayLabel = "Miter (45°)",
            urduLabel = "کلم / 45 ڈگری کونا",
            shortCode = "Miter",
            iconId = "joint_miter",
            strengthRating = 2,
            difficultyRating = 2,
            recommendedUse = "Picture frames, moldings, and clean hidden-edge boxes.",
            recommendedUseUrdu = "تصویر کے فریم، بیڈنگ اور صفائی والے کونوں کے لیے۔",
            tipRomanUrdu = "45° kalam saf dikhta hai lekin kamzor hota hai — wazan ke liye spline ya biscuit add karein.",
            workshopNote = "Cut both mating ends at 45°; tape/band clamp with glue (reinforce for strength).",
            geometryKind = JointGeometryKind.MITER,
            supportedContacts = setOf(JointContactKind.CORNER_MITER, JointContactKind.END_TO_FACE),
            minBoardThicknessMm = 8.0,
            minOverlapMm = 10.0,
            is3DApproximation = true,
            miterAngleDeg = 45.0,
            requiredTools = setOf(WorkshopTool.MITER_SAW, WorkshopTool.CLAMPS),
            toolSummary = "Miter saw, tape/clamps"
        ),
        JointSpec(
            type = JointType.SPLINE_MITER,
            group = JointGroup.CORNER,
            displayLabel = "Spline Miter",
            urduLabel = "اسپلائن کلم جوڑ",
            shortCode = "SpMitr",
            iconId = "joint_spline_miter",
            strengthRating = 4,
            difficultyRating = 3,
            recommendedUse = "Decorative picture frames and sturdy mitered boxes.",
            recommendedUseUrdu = "مضبوط فریم اور خوبصورت ڈیزائنر بکس کے لیے۔",
            tipRomanUrdu = "45° kalam mein lakri ki choti spline (key) lagayen — khubsurat aur kaafi mazboot.",
            workshopNote = "45° miter + cross-grain hardwood spline key (1/3 thickness); glue + flush trim.",
            requiredHardware = splineHardware,
            geometryKind = JointGeometryKind.MITER,
            supportedContacts = setOf(JointContactKind.CORNER_MITER, JointContactKind.END_TO_FACE),
            minBoardThicknessMm = 12.0,
            minOverlapMm = 14.0,
            is3DApproximation = true,
            miterAngleDeg = 45.0,
            requiredTools = setOf(WorkshopTool.TABLE_SAW, WorkshopTool.MITER_SAW, WorkshopTool.CLAMPS),
            toolSummary = "Miter saw + Table saw"
        ),
        JointSpec(
            type = JointType.FINGER_BOX,
            group = JointGroup.CORNER,
            displayLabel = "Finger / Box",
            urduLabel = "فنگر / باکس جوڑ",
            shortCode = "Finger",
            iconId = "joint_finger",
            strengthRating = 4,
            difficultyRating = 3,
            recommendedUse = "Utensil trays, jewelry boxes, and clean cabinet drawers.",
            recommendedUseUrdu = "دراز کے کونے اور مضبوط لکڑی کے ڈبوں کے لیے۔",
            tipRomanUrdu = "Danday (fingers) ki chorai lakri ki motai ke 1–1.5× aur ginti taaq (odd) rakhein.",
            workshopNote = "Odd count interlocking fingers (1.0–1.5× thickness wide); cut 90° corner + glue.",
            lengthAllowanceFactor = 0.90,
            geometryKind = JointGeometryKind.FINGER,
            supportedContacts = setOf(JointContactKind.CORNER_MITER, JointContactKind.END_TO_FACE),
            minBoardThicknessMm = 8.0,
            minOverlapMm = 18.0,
            requiresRightAngleCorner = true,
            supportsTenonSwap = true,
            isStructuralChool = true,
            is3DApproximation = true,
            defaultDepthRatio = 0.90,
            maxDepthRatio = 1.0,
            minDepthMm = 6.0,
            maxDepthMm = 45.0,
            requiredTools = setOf(WorkshopTool.TABLE_SAW, WorkshopTool.CLAMPS),
            toolSummary = "Table saw + box jig"
        ),
        JointSpec(
            type = JointType.THROUGH_DOVETAIL,
            group = JointGroup.CORNER,
            displayLabel = "Through Dovetail",
            urduLabel = "ڈووٹیل / فاختہ دم جوڑ",
            shortCode = "Dovetail",
            iconId = "joint_dovetail",
            strengthRating = 5,
            difficultyRating = 5,
            recommendedUse = "Heirloom chests, carcasses, and exposed artisan drawers.",
            recommendedUseUrdu = "درازوں اور مضبوط صندوق کے ظاہری کونوں کے لیے۔",
            tipRomanUrdu = "Khichao (pull) ke khilaf sab se mazboot jor — 1:8 slope hardwood aur 1:6 softwood ke liye.",
            workshopNote = "Interlocking 1:8 sloped tails & pins through full thickness; glue + mallet.",
            lengthAllowanceFactor = 1.0,
            geometryKind = JointGeometryKind.DOVETAIL,
            supportedContacts = setOf(JointContactKind.CORNER_MITER, JointContactKind.END_TO_FACE),
            minBoardThicknessMm = 10.0,
            minOverlapMm = 20.0,
            requiresSolidWood = true,
            requiresRightAngleCorner = true,
            supportsTenonSwap = true,
            isStructuralChool = true,
            defaultDepthRatio = 1.0,
            maxDepthRatio = 1.0,
            minDepthMm = 8.0,
            maxDepthMm = 50.0,
            slopeRatio = "1:8",
            requiredTools = setOf(WorkshopTool.HAND_TOOLS, WorkshopTool.CLAMPS),
            toolSummary = "Dovetail saw + chisel"
        ),
        JointSpec(
            type = JointType.HALF_BLIND_DOVETAIL,
            group = JointGroup.CORNER,
            displayLabel = "Half-Blind Dovetail",
            urduLabel = "آدھی ڈووٹیل (دراز فرنٹ)",
            shortCode = "HB-DT",
            iconId = "joint_hb_dovetail",
            strengthRating = 5,
            difficultyRating = 5,
            recommendedUse = "Drawer fronts where front grain must stay clean.",
            recommendedUseUrdu = "دراز کے فرنٹ کے لیے جہاں باہر سے جوڑ چھپانا ہو۔",
            tipRomanUrdu = "Front se end-grain nazar nahi aata — drawer pulls ke liye sab se behtreen traditional jor.",
            workshopNote = "Blind tails stopped 2/3–3/4 into drawer front thickness; concealed face.",
            lengthAllowanceFactor = 0.72,
            geometryKind = JointGeometryKind.DOVETAIL,
            supportedContacts = setOf(JointContactKind.CORNER_MITER, JointContactKind.END_TO_FACE),
            minBoardThicknessMm = 12.0,
            minOverlapMm = 20.0,
            requiresSolidWood = true,
            requiresRightAngleCorner = true,
            supportsTenonSwap = true,
            isStructuralChool = true,
            is3DApproximation = true,
            defaultDepthRatio = 0.72,
            maxDepthRatio = 0.80,
            minDepthMm = 8.0,
            maxDepthMm = 35.0,
            slopeRatio = "1:8",
            requiredTools = setOf(WorkshopTool.HAND_TOOLS, WorkshopTool.ROUTER, WorkshopTool.CLAMPS),
            toolSummary = "Router + dovetail jig / chisel"
        ),
        JointSpec(
            type = JointType.CROSS_LAP,
            group = JointGroup.CORNER,
            displayLabel = "Cross-Lap",
            urduLabel = "کراس لیپ / کراس جوڑ",
            shortCode = "X-Lap",
            iconId = "joint_cross_lap",
            strengthRating = 4,
            difficultyRating = 3,
            recommendedUse = "Intersecting X-rails, window muntins, and shelving grids.",
            recommendedUseUrdu = "کراس ہونے والی پٹیوں، گرل اور بیس فریم کے لیے۔",
            tipRomanUrdu = "Mid-span par dono lakriyon mein 50% khancha kat kar ek doosre mein phansa dein.",
            workshopNote = "Half-depth notches (50% each member) crossing flush; glue + square check.",
            geometryKind = JointGeometryKind.LAP,
            supportedContacts = setOf(JointContactKind.END_TO_FACE, JointContactKind.FACE_TO_FACE),
            minBoardThicknessMm = 12.0,
            minOverlapMm = 18.0,
            supportsTenonSwap = true,
            isStructuralChool = true,
            defaultDepthRatio = 0.50,
            maxDepthRatio = 0.50,
            minDepthMm = 8.0,
            maxDepthMm = 60.0,
            requiredTools = setOf(WorkshopTool.HAND_TOOLS, WorkshopTool.CLAMPS),
            toolSummary = "Hand saw / Router, clamps"
        ),

        // ==================== FRAME (4) ====================
        JointSpec(
            type = JointType.MORTISE_TENON,
            group = JointGroup.FRAME,
            displayLabel = "Mortise & Tenon",
            urduLabel = "چول سال (Mortise & Tenon)",
            shortCode = "M&T",
            iconId = "joint_mt",
            strengthRating = 5,
            difficultyRating = 3,
            recommendedUse = "Tables, chairs, doors, beds, and heavy structural frames.",
            recommendedUseUrdu = "میز، کرسی، دروازے اور بیڈ کے مضبوط فریم کے لیے۔",
            tipRomanUrdu = "Rule of thirds: Chool ki motai 1/3, chorai 2/3, gehrai 2/3 — Pakistani mistri ka #1 mazboot jor.",
            workshopNote = "Chool 1/3 thick × 2/3 wide × 2/3 deep into Saal; chisel + glue + clamps.",
            lengthAllowanceFactor = 0.667,
            geometryKind = JointGeometryKind.TENON_MORTISE,
            supportedContacts = setOf(JointContactKind.END_TO_FACE),
            minBoardThicknessMm = 16.0,
            minOverlapMm = 20.0,
            requiresSolidWood = true,
            supportsTenonSwap = true,
            isStructuralChool = true,
            defaultDepthRatio = 0.667,
            maxDepthRatio = 0.80,
            minDepthMm = 12.0,
            maxDepthMm = 80.0,
            requiredTools = setOf(WorkshopTool.HAND_TOOLS, WorkshopTool.DRILL, WorkshopTool.CLAMPS),
            toolSummary = "Chisel, mallet, drill, clamps"
        ),
        JointSpec(
            type = JointType.THROUGH_TENON,
            group = JointGroup.FRAME,
            displayLabel = "Through Tenon",
            urduLabel = "آر پار چول سال",
            shortCode = "ThruMT",
            iconId = "joint_through_mt",
            strengthRating = 5,
            difficultyRating = 4,
            recommendedUse = "Heavy benches, dining aprons, and exposed joinery frames.",
            recommendedUseUrdu = "بھاری بینچ اور کھلی دکھنے والی چول سال کے لیے۔",
            tipRomanUrdu = "Chool saal se poora bahar nikalta hai (+2 mm) — flush ya chamferred dikhao.",
            workshopNote = "Full-depth Chool protruding +2 mm through Saal; glue + sand flush.",
            lengthAllowanceFactor = 1.0,
            geometryKind = JointGeometryKind.TENON_MORTISE,
            supportedContacts = setOf(JointContactKind.END_TO_FACE),
            minBoardThicknessMm = 18.0,
            minOverlapMm = 24.0,
            requiresSolidWood = true,
            supportsTenonSwap = true,
            isStructuralChool = true,
            defaultDepthRatio = 1.0,
            maxDepthRatio = 1.0,
            minDepthMm = 18.0,
            maxDepthMm = 100.0,
            requiredTools = setOf(WorkshopTool.HAND_TOOLS, WorkshopTool.DRILL, WorkshopTool.CLAMPS),
            toolSummary = "Tenon saw, chisel, clamps"
        ),
        JointSpec(
            type = JointType.HAUNCHED_TENON,
            group = JointGroup.FRAME,
            displayLabel = "Haunched Tenon",
            urduLabel = "کاندھا دار چول (Haunched)",
            shortCode = "Haunch",
            iconId = "joint_haunched_mt",
            strengthRating = 5,
            difficultyRating = 4,
            recommendedUse = "Door corners, window frames, and grooved rail-and-stile.",
            recommendedUseUrdu = "دروازے اور کھڑکی کے کونوں پر مضبوط فریم کے لیے۔",
            tipRomanUrdu = "1/4 width ka chota haunch (kandha) rail ko ghoomne (twist) se rokta hai.",
            workshopNote = "M&T with 1/4-width haunch shoulder filling frame groove; prevents racking.",
            lengthAllowanceFactor = 0.667,
            geometryKind = JointGeometryKind.TENON_MORTISE,
            supportedContacts = setOf(JointContactKind.END_TO_FACE, JointContactKind.CORNER_MITER),
            minBoardThicknessMm = 18.0,
            minOverlapMm = 24.0,
            requiresSolidWood = true,
            supportsTenonSwap = true,
            isStructuralChool = true,
            is3DApproximation = true,
            defaultDepthRatio = 0.667,
            maxDepthRatio = 0.80,
            minDepthMm = 14.0,
            maxDepthMm = 80.0,
            requiredTools = setOf(WorkshopTool.HAND_TOOLS, WorkshopTool.ROUTER, WorkshopTool.CLAMPS),
            toolSummary = "Tenon saw, chisel, router"
        ),
        JointSpec(
            type = JointType.BRIDLE,
            group = JointGroup.FRAME,
            displayLabel = "Bridle Joint",
            urduLabel = "برائیڈل / کھلی چول",
            shortCode = "Bridle",
            iconId = "joint_bridle",
            strengthRating = 4,
            difficultyRating = 3,
            recommendedUse = "Light doors, stool rails, and open-end T or corner frames.",
            recommendedUseUrdu = "دروازے کے فریم اور ہلکی اسٹول/ٹیبل فریم کے لیے۔",
            tipRomanUrdu = "Saal upar se khula slot hota hai — M&T se tez banta hai aur glue surface barabar deta hai.",
            workshopNote = "Open-ended fork slot (1/3 thickness) receiving matching rail tongue; glue + clamps.",
            lengthAllowanceFactor = 0.80,
            geometryKind = JointGeometryKind.LAP,
            supportedContacts = setOf(JointContactKind.END_TO_FACE, JointContactKind.CORNER_MITER),
            minBoardThicknessMm = 16.0,
            minOverlapMm = 22.0,
            requiresSolidWood = true,
            supportsTenonSwap = true,
            isStructuralChool = true,
            is3DApproximation = true,
            defaultDepthRatio = 0.80,
            maxDepthRatio = 1.0,
            minDepthMm = 16.0,
            maxDepthMm = 90.0,
            requiredTools = setOf(WorkshopTool.HAND_TOOLS, WorkshopTool.CLAMPS),
            toolSummary = "Tenon saw, chisel, clamps"
        ),

        // ==================== LOOSE / FASTENERS (7) ====================
        JointSpec(
            type = JointType.DOWEL,
            group = JointGroup.LOOSE_FASTENERS,
            displayLabel = "Dowel Joint",
            urduLabel = "ڈول / کیل جوڑ",
            shortCode = "Dowel",
            iconId = "joint_dowel",
            strengthRating = 3,
            difficultyRating = 2,
            recommendedUse = "Cabinet frames, chair repairs, and sheet panel alignment.",
            recommendedUseUrdu = "کیبنٹ فریم اور پینل کو سیدھا رکھنے اور مضبوط جوڑ کے لیے۔",
            tipRomanUrdu = "6/8/10 mm fluted dowel — gehrai 2.5× diameter dono taraf aur 80–120 mm faasla.",
            workshopNote = "6/8/10 mm dowels @ 80–120 mm spacing, depth = 2.5×Ø each side + glue.",
            requiredHardware = dowelHardware,
            geometryKind = JointGeometryKind.FASTENER_PIN,
            supportedContacts = setOf(
                JointContactKind.END_TO_FACE,
                JointContactKind.EDGE_TO_EDGE,
                JointContactKind.END_TO_END
            ),
            minBoardThicknessMm = 12.0,
            minOverlapMm = 16.0,
            is3DApproximation = true,
            recommendedSpacingMm = 100.0,
            requiredTools = setOf(WorkshopTool.DRILL, WorkshopTool.DOWEL_JIG, WorkshopTool.CLAMPS),
            toolSummary = "Drill + dowel jig, clamps"
        ),
        JointSpec(
            type = JointType.BISCUIT,
            group = JointGroup.LOOSE_FASTENERS,
            displayLabel = "Biscuit Joint",
            urduLabel = "بسکٹ جوڑ",
            shortCode = "Biscuit",
            iconId = "joint_biscuit",
            strengthRating = 3,
            difficultyRating = 2,
            recommendedUse = "Wide tabletop glue-ups, miter alignment, and plywood edges.",
            recommendedUseUrdu = "پلائی اور لکڑی کے چوڑے پینل جوڑنے کے لیے۔",
            tipRomanUrdu = "Thickness ke mutabiq #0/#10/#20 biscuit — glue lagane par phool kar tight ho jata hai.",
            workshopNote = "Biscuit #0/#10/#20 slots @ ~150 mm spacing; glue + flush alignment clamps.",
            requiredHardware = biscuitHardware,
            geometryKind = JointGeometryKind.FASTENER_PIN,
            supportedContacts = setOf(
                JointContactKind.EDGE_TO_EDGE,
                JointContactKind.END_TO_FACE,
                JointContactKind.CORNER_MITER
            ),
            minBoardThicknessMm = 12.0,
            minOverlapMm = 18.0,
            is3DApproximation = true,
            recommendedSpacingMm = 150.0,
            requiredTools = setOf(WorkshopTool.BISCUIT_JOINER, WorkshopTool.CLAMPS),
            toolSummary = "Biscuit joiner, clamps"
        ),
        JointSpec(
            type = JointType.POCKET_HOLE,
            group = JointGroup.LOOSE_FASTENERS,
            displayLabel = "Pocket Hole",
            urduLabel = "پاکٹ ہول (ترچھا پیچ)",
            shortCode = "Pocket",
            iconId = "joint_pocket",
            strengthRating = 3,
            difficultyRating = 1,
            recommendedUse = "Fast face-frames, kitchen boxes, and hidden cabinet joints.",
            recommendedUseUrdu = "تیز کیبنٹ، کچن اور پوشیدہ فریم جوڑ کے لیے۔",
            tipRomanUrdu = "15° tirchay surakh mein coarse screw (25/32/38 mm) — clamp ke baghair bhi tez kaam.",
            workshopNote = "15° pocket holes (2 up to 100 mm, +1 per 100 mm); coarse screw 25/32/38 mm.",
            requiredHardware = pocketScrewHardware,
            geometryKind = JointGeometryKind.FASTENER_PIN,
            supportedContacts = setOf(JointContactKind.END_TO_FACE, JointContactKind.EDGE_TO_EDGE),
            minBoardThicknessMm = 12.0,
            minOverlapMm = 16.0,
            is3DApproximation = true,
            recommendedSpacingMm = 100.0,
            requiredTools = setOf(WorkshopTool.DRILL, WorkshopTool.POCKET_JIG),
            toolSummary = "Drill + pocket-hole jig"
        ),
        JointSpec(
            type = JointType.LOOSE_TENON,
            group = JointGroup.LOOSE_FASTENERS,
            displayLabel = "Loose Tenon (Domino)",
            urduLabel = "لوز چول (ڈومینو)",
            shortCode = "Domino",
            iconId = "joint_loose_tenon",
            strengthRating = 5,
            difficultyRating = 3,
            recommendedUse = "Modern tables, chairs, and fast strong mortise assemblies.",
            recommendedUseUrdu = "جدید مضبوط فرنیچر اور تیز چول سال کے لیے۔",
            tipRomanUrdu = "Dono taraf barabar saal kar ke loose beech slip lagayen — M&T jaisi mazbooti, tez speed.",
            workshopNote = "Matched mortises on both members + floating hardwood slip; glue + clamps.",
            requiredHardware = looseTenonHardware,
            geometryKind = JointGeometryKind.TENON_MORTISE,
            supportedContacts = setOf(
                JointContactKind.END_TO_FACE,
                JointContactKind.CORNER_MITER,
                JointContactKind.EDGE_TO_EDGE
            ),
            minBoardThicknessMm = 14.0,
            minOverlapMm = 18.0,
            is3DApproximation = true,
            defaultDepthRatio = 0.50,
            maxDepthRatio = 0.70,
            minDepthMm = 10.0,
            maxDepthMm = 50.0,
            requiredTools = setOf(WorkshopTool.DOMINO_CUTTER, WorkshopTool.CLAMPS),
            toolSummary = "Loose-tenon cutter / Router"
        ),
        JointSpec(
            type = JointType.SPLINE,
            group = JointGroup.LOOSE_FASTENERS,
            displayLabel = "Spline Joint",
            urduLabel = "اسپلائن / پٹی جوڑ",
            shortCode = "Spline",
            iconId = "joint_spline",
            strengthRating = 4,
            difficultyRating = 3,
            recommendedUse = "Wide panel glue-ups and strong edge alignment.",
            recommendedUseUrdu = "دو تختوں کو سائیڈ سے سیدھا اور مضبوط جوڑنے کے لیے۔",
            tipRomanUrdu = "Dono edges mein jhiri (groove) kat kar patli plywood ya hardwood patti lagayen.",
            workshopNote = "Matching edge grooves + 1/3 thickness spline strip; glue + bar clamps.",
            requiredHardware = splineHardware,
            geometryKind = JointGeometryKind.DADO_GROOVE,
            supportedContacts = setOf(JointContactKind.EDGE_TO_EDGE, JointContactKind.LENGTHWISE),
            minBoardThicknessMm = 12.0,
            minOverlapMm = 20.0,
            is3DApproximation = true,
            defaultDepthRatio = 0.33,
            maxDepthRatio = 0.50,
            minDepthMm = 4.0,
            maxDepthMm = 18.0,
            requiredTools = setOf(WorkshopTool.TABLE_SAW, WorkshopTool.ROUTER, WorkshopTool.CLAMPS),
            toolSummary = "Table saw / Router, clamps"
        ),
        JointSpec(
            type = JointType.CAM_LOCK,
            group = JointGroup.LOOSE_FASTENERS,
            displayLabel = "Cam-Lock (KD)",
            urduLabel = "کیم لاک / منی فکس",
            shortCode = "CamLock",
            iconId = "joint_cam_lock",
            strengthRating = 4,
            difficultyRating = 2,
            recommendedUse = "Knock-down flat-pack wardrobes, kitchen boxes, and racks.",
            recommendedUseUrdu = "کھلنے اور بند ہونے والی الماری اور کیبنٹ کے لیے۔",
            tipRomanUrdu = "15 mm cam hole + 5 mm shelf-pin — shifting/flat-pack furniture ke liye best (2 cam+2 bolt+2 dowel).",
            workshopNote = "2× Ø15 mm cam + 2× bolt + 2× dowel per joint; 5 mm shelf-pin drill (no glue).",
            requiredHardware = camLockHardware,
            geometryKind = JointGeometryKind.FASTENER_PIN,
            supportedContacts = setOf(JointContactKind.END_TO_FACE, JointContactKind.CORNER_MITER),
            minBoardThicknessMm = 15.0,
            minOverlapMm = 24.0,
            is3DApproximation = true,
            requiredTools = setOf(WorkshopTool.DRILL),
            usesGlue = false,
            toolSummary = "Drill + 15mm Forstner bit"
        ),
        JointSpec(
            type = JointType.SCREW_AND_PLUG,
            group = JointGroup.LOOSE_FASTENERS,
            displayLabel = "Screw & Plug",
            urduLabel = "پیچ اور پلگ",
            shortCode = "ScrPlug",
            iconId = "joint_screw_plug",
            strengthRating = 3,
            difficultyRating = 1,
            recommendedUse = "Outdoor benches, heavy frames, and repairable wood joints.",
            recommendedUseUrdu = "مضبوط جوڑ جہاں پیچ چھپانے کے لیے لکڑی کا ڈاٹ لگے۔",
            tipRomanUrdu = "Counterbore hole kar ke screw lagayen, phir match grain wood plug glue se band karein.",
            workshopNote = "Counterbore 8/10/12 mm, wood screw (2.5× thk), glue matching grain plug.",
            requiredHardware = screwPlugHardware,
            geometryKind = JointGeometryKind.FASTENER_PIN,
            supportedContacts = setOf(JointContactKind.END_TO_FACE, JointContactKind.FACE_TO_FACE),
            minBoardThicknessMm = 14.0,
            minOverlapMm = 16.0,
            is3DApproximation = true,
            recommendedSpacingMm = 140.0,
            requiredTools = setOf(WorkshopTool.DRILL, WorkshopTool.HAND_TOOLS),
            toolSummary = "Drill + countersink/plug bit"
        ),

        // ==================== LENGTHENING (1) ====================
        JointSpec(
            type = JointType.SCARF,
            group = JointGroup.LENGTHENING,
            displayLabel = "Scarf Joint",
            urduLabel = "اسکارف / لمبائی جوڑ",
            shortCode = "Scarf",
            iconId = "joint_scarf",
            strengthRating = 4,
            difficultyRating = 4,
            recommendedUse = "Joining two beams end-to-end for extra long rails or trims.",
            recommendedUseUrdu = "دو لکڑیوں کو لمبائی میں جوڑ کر ایک لمبا پیس بنانے کے لیے۔",
            tipRomanUrdu = "1:8 slope ka tircha cut lagayen — dono seedh mein end-to-end hon to bohat mazboot banta hai.",
            workshopNote = "Matched 1:8 sloped scarf cut (overlap ≈ 8× thickness); glue + multiple clamps.",
            lengthAllowanceFactor = 0.50,
            geometryKind = JointGeometryKind.SCARF,
            supportedContacts = setOf(JointContactKind.END_TO_END),
            minBoardThicknessMm = 18.0,
            minOverlapMm = 20.0,
            requiresSolidWood = true,
            requiresCollinearEndToEnd = true,
            supportsTenonSwap = true,
            isStructuralChool = true,
            is3DApproximation = true,
            defaultDepthRatio = 0.75,
            maxDepthRatio = 0.90,
            minDepthMm = 40.0,
            maxDepthMm = 240.0,
            slopeRatio = "1:8",
            requiredTools = setOf(WorkshopTool.HAND_TOOLS, WorkshopTool.CLAMPS),
            toolSummary = "Hand saw, plane, clamps"
        ),

        // ==================== LOCAL WORKSHOP ESSENTIALS - PAKISTAN (5) ====================
        JointSpec(
            type = JointType.NAIL_AND_GLUE,
            group = JointGroup.LOCAL_ESSENTIALS,
            displayLabel = "Nail + Glue",
            urduLabel = "کیل اور سریش (عام مستری جوڑ)",
            shortCode = "Nail+G",
            iconId = "joint_nail_glue",
            strengthRating = 2,
            difficultyRating = 1,
            recommendedUse = "Back sheets, trims, moldings, and light drawer boxes.",
            recommendedUseUrdu = "بیک پلائی، بیڈنگ اور ہلکی پٹیوں کا تیز پاکستانی مستری جوڑ۔",
            tipRomanUrdu = "Nail length = 2× top thickness, 100–150 mm faasla, saath German glue/shirish zaroor lagayen.",
            workshopNote = "Wire nail = 2× top part thickness @ 100–150 mm spacing + wood glue.",
            requiredHardware = nailGlueHardware,
            geometryKind = JointGeometryKind.FASTENER_PIN,
            supportedContacts = setOf(
                JointContactKind.END_TO_FACE,
                JointContactKind.FACE_TO_FACE,
                JointContactKind.EDGE_TO_EDGE
            ),
            minBoardThicknessMm = 6.0,
            minOverlapMm = 10.0,
            is3DApproximation = true,
            recommendedSpacingMm = 125.0,
            requiredTools = setOf(WorkshopTool.HAND_TOOLS),
            toolSummary = "Hammer, hand saw (no special tools)"
        ),
        JointSpec(
            type = JointType.SCREW_AND_GLUE,
            group = JointGroup.LOCAL_ESSENTIALS,
            displayLabel = "Screw + Glue",
            urduLabel = "پیچ اور سریش",
            shortCode = "Scrw+G",
            iconId = "joint_screw_glue",
            strengthRating = 3,
            difficultyRating = 1,
            recommendedUse = "Fast solid frames, bed slats, kitchen carcasses, and repairs.",
            recommendedUseUrdu = "تیز فریم، بیڈ پٹیاں اور کیبنٹ کے عام مضبوط جوڑ کے لیے۔",
            tipRomanUrdu = "Screw length = 2.5× top thickness, 100–150 mm spacing; pilot hole + countersink zaroor karein.",
            workshopNote = "Wood screw = 2.5× top thickness @ 100–150 mm; pilot hole + countersink + glue.",
            requiredHardware = screwGlueHardware,
            geometryKind = JointGeometryKind.FASTENER_PIN,
            supportedContacts = setOf(
                JointContactKind.END_TO_FACE,
                JointContactKind.FACE_TO_FACE,
                JointContactKind.CORNER_MITER
            ),
            minBoardThicknessMm = 10.0,
            minOverlapMm = 12.0,
            is3DApproximation = true,
            recommendedSpacingMm = 125.0,
            requiredTools = setOf(WorkshopTool.DRILL, WorkshopTool.HAND_TOOLS),
            toolSummary = "Drill / screwdriver"
        ),
        JointSpec(
            type = JointType.CONFIRMAT_SCREW,
            group = JointGroup.LOCAL_ESSENTIALS,
            displayLabel = "Confirmat Screw",
            urduLabel = "کنفرمیٹ پیچ (MDF / پلائی)",
            shortCode = "Confrm",
            iconId = "joint_confirmat",
            strengthRating = 4,
            difficultyRating = 1,
            recommendedUse = "MDF, chipboard, and plywood carcass box corners.",
            recommendedUseUrdu = "MDF، لیمینیشن شیٹ اور پلائی کے کیبنٹ کونوں کے لیے۔",
            tipRomanUrdu = "7×50 mm standard confirmat: pehle 5 mm + 7 mm pre-drill, 150–200 mm faasla (MDF nahi phat'ta).",
            workshopNote = "7×50 mm confirmat @ 150–200 mm spacing; stepped pre-drill 5 mm + 7 mm.",
            requiredHardware = confirmatHardware,
            geometryKind = JointGeometryKind.FASTENER_PIN,
            supportedContacts = setOf(JointContactKind.END_TO_FACE, JointContactKind.CORNER_MITER),
            minBoardThicknessMm = 15.0,
            minOverlapMm = 20.0,
            is3DApproximation = true,
            recommendedSpacingMm = 175.0,
            requiredTools = setOf(WorkshopTool.DRILL),
            usesGlue = false,
            toolSummary = "Drill + stepped confirmat bit"
        ),
        JointSpec(
            type = JointType.L_BRACKET,
            group = JointGroup.LOCAL_ESSENTIALS,
            displayLabel = "L-Bracket / Angle Iron",
            urduLabel = "ایل بریکٹ / اینگل آئرن",
            shortCode = "L-Brkt",
            iconId = "joint_l_bracket",
            strengthRating = 4,
            difficultyRating = 1,
            recommendedUse = "Heavy bed rails, counter corners, shelves, and repairs.",
            recommendedUseUrdu = "بھاری بیڈ، کاؤنٹر، شیلف اور فوری مضبوط کونے کے لیے۔",
            tipRomanUrdu = "40/50/75 mm bracket @ 300–400 mm faasla, har leg par 2 screws — bohat reliable desi solution.",
            workshopNote = "40/50/75 mm steel L-bracket (2 screws/leg), 1 per 300–400 mm contact.",
            requiredHardware = lBracketHardware,
            geometryKind = JointGeometryKind.HARDWARE_BRACKET,
            supportedContacts = setOf(JointContactKind.END_TO_FACE, JointContactKind.CORNER_MITER),
            minBoardThicknessMm = 12.0,
            minOverlapMm = 20.0,
            is3DApproximation = true,
            recommendedSpacingMm = 350.0,
            requiredTools = setOf(WorkshopTool.DRILL, WorkshopTool.HAND_TOOLS),
            usesGlue = false,
            toolSummary = "Drill / screwdriver"
        ),
        JointSpec(
            type = JointType.Z_CLIP,
            group = JointGroup.LOCAL_ESSENTIALS,
            displayLabel = "Z-Clip / Figure-8",
            urduLabel = "زیڈ کلپ / فگر 8 (ٹیبل ٹاپ)",
            shortCode = "Z-Clip",
            iconId = "joint_z_clip",
            strengthRating = 4,
            difficultyRating = 1,
            recommendedUse = "Solid wood tabletop to apron rail (allows movement).",
            recommendedUseUrdu = "میز کے ٹاپ کو اپرن سے جوڑنے کے لیے (لکڑی پھیلنے کی گنجائش)۔",
            tipRomanUrdu = "Sirf Table Top se Apron Rail ke liye: slotted clip mausam mein lakri phatne se bachata hai.",
            workshopNote = "Slotted Z-Clip / Figure-8 @ 300–400 mm; allows seasonal wood movement.",
            requiredHardware = zClipHardware,
            geometryKind = JointGeometryKind.HARDWARE_BRACKET,
            supportedContacts = setOf(JointContactKind.END_TO_FACE, JointContactKind.FACE_TO_FACE),
            minBoardThicknessMm = 16.0,
            minOverlapMm = 16.0,
            allowedRolesA = tableTopRoles,
            allowedRolesB = apronRoles,
            is3DApproximation = true,
            recommendedSpacingMm = 350.0,
            requiredTools = setOf(WorkshopTool.DRILL, WorkshopTool.HAND_TOOLS),
            usesGlue = false,
            toolSummary = "Drill / screwdriver (optional slot)"
        ),

        // ==================== ADVANCED - HIDDEN BY DEFAULT (4) ====================
        JointSpec(
            type = JointType.SLIDING_DOVETAIL,
            group = JointGroup.ADVANCED,
            displayLabel = "Sliding Dovetail",
            urduLabel = "سلائیڈنگ ڈووٹیل",
            shortCode = "Sl-DT",
            iconId = "joint_sliding_dt",
            strengthRating = 5,
            difficultyRating = 5,
            recommendedUse = "Wide shelves/dividers into sides and solid drawer runners.",
            recommendedUseUrdu = "چوڑی شیلف، پارٹیشن اور دراز رنر کے انتہائی مضبوط جوڑ کے لیے۔",
            tipRomanUrdu = "1:8 slope, depth 1/3 receiving board — poori chorai mein slide kar ke fit hoti hai.",
            workshopNote = "Full-width 1:8 dovetail housing, depth = 1/3 receiving board; router + glue rear stop.",
            lengthAllowanceFactor = 0.33,
            geometryKind = JointGeometryKind.DOVETAIL,
            supportedContacts = setOf(JointContactKind.END_TO_FACE),
            minBoardThicknessMm = 15.0,
            minOverlapMm = 30.0,
            requiresSolidWood = true,
            supportsTenonSwap = true,
            isStructuralChool = true,
            isAdvanced = true,
            is3DApproximation = true,
            defaultDepthRatio = 0.33,
            maxDepthRatio = 0.50,
            minDepthMm = 5.0,
            maxDepthMm = 20.0,
            slopeRatio = "1:8",
            requiredTools = setOf(WorkshopTool.ROUTER, WorkshopTool.TABLE_SAW, WorkshopTool.CLAMPS),
            toolSummary = "Router + dovetail bit"
        ),
        JointSpec(
            type = JointType.WEDGED_TENON,
            group = JointGroup.ADVANCED,
            displayLabel = "Wedged Tenon",
            urduLabel = "پچھر والی چول سال",
            shortCode = "WdgMT",
            iconId = "joint_wedged_mt",
            strengthRating = 5,
            difficultyRating = 5,
            recommendedUse = "Workbenches, heirloom dining tables, and trestles.",
            recommendedUseUrdu = "انتہائی بھاری بینچ اور ڈائننگ ٹیبل کی لائف ٹائم چول کے لیے۔",
            tipRomanUrdu = "Through tenon ke sire par 2/3 slot kat kar 2 hardwood wedges (1:8 slope) thok dein.",
            workshopNote = "Through tenon slotted 2/3 depth + 2 hardwood wedges (1:8 slope); locks tight.",
            lengthAllowanceFactor = 1.0,
            requiredHardware = wedgeHardware,
            geometryKind = JointGeometryKind.TENON_MORTISE,
            supportedContacts = setOf(JointContactKind.END_TO_FACE),
            minBoardThicknessMm = 22.0,
            minOverlapMm = 28.0,
            requiresSolidWood = true,
            supportsTenonSwap = true,
            isStructuralChool = true,
            isAdvanced = true,
            is3DApproximation = true,
            defaultDepthRatio = 1.0,
            maxDepthRatio = 1.0,
            minDepthMm = 22.0,
            maxDepthMm = 110.0,
            slopeRatio = "1:8",
            requiredTools = setOf(WorkshopTool.HAND_TOOLS, WorkshopTool.CLAMPS),
            toolSummary = "Tenon saw, chisel, mallet"
        ),
        JointSpec(
            type = JointType.STUB_TENON,
            group = JointGroup.ADVANCED,
            displayLabel = "Stub Tenon",
            urduLabel = "چھوٹی چول (Stub Tenon)",
            shortCode = "StubMT",
            iconId = "joint_stub_mt",
            strengthRating = 4,
            difficultyRating = 3,
            recommendedUse = "Cabinet door frames and rail-and-stile panel grooves.",
            recommendedUseUrdu = "کچن دروازوں اور پینل گروو والے فریم کے لیے۔",
            tipRomanUrdu = "1/3 se 1/2 depth ki choti chool — door panel groove ke sath clean aur tez banti hai.",
            workshopNote = "Short tenon 1/3–1/2 member depth fitting rail-and-stile panel groove + glue.",
            lengthAllowanceFactor = 0.42,
            geometryKind = JointGeometryKind.TENON_MORTISE,
            supportedContacts = setOf(JointContactKind.END_TO_FACE),
            minBoardThicknessMm = 15.0,
            minOverlapMm = 20.0,
            requiresSolidWood = true,
            supportsTenonSwap = true,
            isStructuralChool = true,
            isAdvanced = true,
            defaultDepthRatio = 0.42,
            maxDepthRatio = 0.50,
            minDepthMm = 8.0,
            maxDepthMm = 30.0,
            requiredTools = setOf(WorkshopTool.ROUTER, WorkshopTool.TABLE_SAW, WorkshopTool.CLAMPS),
            toolSummary = "Router / Table saw, clamps"
        ),
        JointSpec(
            type = JointType.BUTTERFLY_KEY,
            group = JointGroup.ADVANCED,
            displayLabel = "Butterfly / Bowtie Key",
            urduLabel = "تتلی کی / بَو ٹائی جوڑ",
            shortCode = "Bowtie",
            iconId = "joint_butterfly",
            strengthRating = 4,
            difficultyRating = 5,
            recommendedUse = "Stabilizing live-edge slabs, cracks, and coplanar glue-ups.",
            recommendedUseUrdu = "سلیب کی دراڑ روکنے اور دو برابر تختوں کو خوبصورت جوڑنے کے لیے۔",
            tipRomanUrdu = "2–3 shop-made keys: length 1/3 width, thickness 1/2 board — koi hardware zaroorat nahi.",
            workshopNote = "2–3 shop-made hardwood bowtie inlays (len 1/3 width, thk 1/2 board); chisel flush + glue.",
            geometryKind = JointGeometryKind.BUTTERFLY_KEY,
            supportedContacts = setOf(JointContactKind.EDGE_TO_EDGE),
            minBoardThicknessMm = 18.0,
            minOverlapMm = 40.0,
            requiresSolidWood = true,
            requiresCoplanarEdges = true,
            isAdvanced = true,
            is3DApproximation = true,
            requiredTools = setOf(WorkshopTool.HAND_TOOLS, WorkshopTool.ROUTER),
            toolSummary = "Chisel, marking knife / router"
        )
    )

    val specsByType: Map<JointType, JointSpec> = allSpecs.associateBy { it.type }

    val specsByGroup: Map<JointGroup, List<JointSpec>> = allSpecs.groupBy { it.group }

    fun specOf(type: JointType): JointSpec = specsByType[type] ?: allSpecs.first()

    fun typesInGroup(group: JointGroup): List<JointType> =
        specsByGroup[group]?.map { it.type } ?: emptyList()

    fun visibleGroups(showAdvanced: Boolean): List<JointGroup> =
        JointGroup.entries.filter { showAdvanced || !it.isAdvanced }

    fun visibleTypes(showAdvanced: Boolean): List<JointType> =
        allSpecs.filter { showAdvanced || !it.isAdvanced }.map { it.type }

    fun defaultRateForHardwareItemId(hardwareItemId: String): Double? =
        allSpecs
            .flatMap { it.requiredHardware }
            .firstOrNull { it.hardwareId == hardwareItemId || it.rateId == hardwareItemId }
            ?.defaultUnitRate

    fun defaultSheetFastener(partA: WoodPart, partB: WoodPart): JointType {
        val minT = minOf(partA.thicknessMm, partB.thicknessMm)
        val involvesBack = partA.role == PartRole.BACK || partB.role == PartRole.BACK ||
            partA.role == PartRole.DRAWER_BOTTOM || partB.role == PartRole.DRAWER_BOTTOM
        val bothSheet = partA.materialCategory == MaterialCategory.SHEET &&
            partB.materialCategory == MaterialCategory.SHEET
        return when {
            involvesBack || minT < 12.0 -> JointType.NAIL_AND_GLUE
            bothSheet && minT >= 15.0 -> JointType.CONFIRMAT_SCREW
            else -> JointType.SCREW_AND_GLUE
        }
    }

    fun isValidForMaterial(type: JointType, tenon: WoodPart, mortise: WoodPart): Boolean {
        val spec = specOf(type)
        val minT = minOf(tenon.thicknessMm, mortise.thicknessMm)
        if (minT < spec.minBoardThicknessMm * 0.75) return false
        if (spec.requiresSolidWood &&
            (tenon.materialCategory != MaterialCategory.SOLID_WOOD ||
                mortise.materialCategory != MaterialCategory.SOLID_WOOD)
        ) {
            return false
        }
        return true
    }

    /**
     * All 33 joint types in display order.
     */
    val allTypes: List<JointType> = allSpecs.map { it.type }
}

/**
 * Warnings emitted by FrameJoineryEngine for geometry/strength/tolerance issues.
 */
enum class JointWarningKind {
    NON_STANDARD_TILT,
    GAP_EXCEEDS_TOLERANCE,
    TENON_TOO_THIN,
    MORTISE_WALL_TOO_THIN,
    NO_VALID_AUTO_JOINT,
    INVALID_JOINT_GEOMETRY
}

data class JointWarning(
    val kind: JointWarningKind,
    val partId: String,
    val partName: String,
    val secondaryPartId: String? = null,
    val secondaryPartName: String? = null,
    val valueMm: Double? = null,
    val thresholdMm: Double? = null,
    val detail: String
)

data class SkippedPartInfo(
    val partId: String,
    val partName: String,
    val reason: String
)

data class JointSummaryGroup(
    val jointType: JointType,
    val count: Int,
    val sampleParts: List<String>,
    val workshopNote: String
)

/**
 * Structured output of JointRuleEngine.validateJoint(...)
 */
data class JointValidityResult(
    val isValid: Boolean,
    val reason: String? = null
)

/**
 * Proportion-based computed parameters + min/max editable ranges for any of the 33 joints.
 */
data class ComputedJointParams(
    val jointType: JointType,
    val depthMm: Double = 0.0,
    val widthMm: Double = 0.0,
    val thicknessMm: Double = 0.0,
    val fastenerSizeMm: Double = 0.0,
    val fastenerLengthMm: Double = 0.0,
    val spacingMm: Double = 0.0,
    val fastenerCount: Int = 0,
    val angleDeg: Double = 0.0,
    val biscuitCode: String? = null,
    val slotDepthMm: Double = 0.0,
    val cutListExtraLengthMm: Double = 0.0,
    val cutListExtraWidthMm: Double = 0.0,
    val summarySpecText: String = "",
    val minDepthMm: Double = 0.0,
    val maxDepthMm: Double = 80.0
)

/**
 * Output of smart joinery recommender suggestJoint(partA, partB, ...).
 */
data class JointSuggestion(
    val primary: JointType,
    val alternatives: List<JointType>,
    val reason: String,
    val toolsNeeded: String,
    val missingTools: Set<WorkshopTool> = emptySet()
)
