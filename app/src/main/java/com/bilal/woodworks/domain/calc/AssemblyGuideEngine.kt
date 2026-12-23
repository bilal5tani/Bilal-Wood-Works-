package com.bilal.woodworks.domain.calc

import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.PartRole
import com.bilal.woodworks.domain.model.WoodJointType
import com.bilal.woodworks.domain.model.WoodPart

enum class AssemblyStage(
    val order: Int,
    val titleEn: String,
    val titleUr: String,
    val tipEn: String,
    val tipUr: String
) {
    BASE_AND_LEGS(
        order = 0,
        titleEn = "Base, Legs & Frame Support",
        titleUr = "بیس، پائے اور سپورٹ فریم",
        tipEn = "Start on a flat floor. Square the base diagonals before tightening joints.",
        tipUr = "ہموار فرش پر شروع کریں۔ جوڑ کسنے سے پہلے ڈائیگنل چیک کرکے گنیا سیدھا کر لیں۔"
    ),
    CARCASS_AND_RAILS(
        order = 1,
        titleEn = "Main Sides, Rails & Frame",
        titleUr = "سائیڈ پینل، ریلز اور مین فریم",
        tipEn = "Assemble outer carcass panels, jambs, aprons, and stretchers tightly in clamps.",
        tipUr = "باہر کے سائیڈ پینلز، فریم اور ریلز کو کلیمپ لگا کر مضبوطی سے جوڑیں۔"
    ),
    BACK_AND_PARTITIONS(
        order = 2,
        titleEn = "Back Panel & Dividers",
        titleUr = "بیک پینل اور پارٹیشن",
        tipEn = "Dry-fit vertical partitions and lock the back sheet to square the entire box.",
        tipUr = "درمیانی پارٹیشن سیٹ کر کے بیک شیٹ لگائیں تاکہ پورا ڈھانچہ گنیا میں لاک ہو جائے۔"
    ),
    SHELVES_AND_TOP(
        order = 3,
        titleEn = "Top, Countertop & Shelves",
        titleUr = "ٹاپ، کاؤنٹر اور شیلفس",
        tipEn = "Check clearance for doors and confirm grain direction faces the front edge.",
        tipUr = "دروازوں کی جگہ اور سامنے کے کنارے پر ریشے کا رخ چیک کر کے فکس کریں۔"
    ),
    DRAWERS(
        order = 4,
        titleEn = "Drawers & Sliding Boxes",
        titleUr = "دراز اور سلائیڈنگ باکس",
        tipEn = "Assemble drawer boxes squarely first, install runners, then align drawer fronts.",
        tipUr = "پہلے دراز کے باکس جوڑیں، پھر چینل لگا کر سامنے کے ماتھے برابر کریں۔"
    ),
    DOORS_AND_SHUTTERS(
        order = 5,
        titleEn = "Doors, Shutters & Panels",
        titleUr = "دروازے، پلے اور پینلز",
        tipEn = "Hang doors last and fine-tune hinges so all vertical and top reveals match evenly.",
        tipUr = "آخر میں دروازے لٹکائیں اور قبضوں سے جھری (گیپ) چاروں طرف برابر کریں۔"
    ),
    TRIM_AND_CUSTOM(
        order = 6,
        titleEn = "Seat, Rods, Bars & Details",
        titleUr = "سیٹ، راڈز اور اضافی پرزے",
        tipEn = "Fit final hanging rods, slats, grill bars, and custom finish pieces cleanly.",
        tipUr = "آخر میں راڈز، سلیٹس، گرل اور کسٹم پرزے احتیاط سے فکس کریں۔"
    )
}

data class AssemblyStep(
    val stepNumber: Int,
    val totalSteps: Int,
    val stage: AssemblyStage,
    val parts: List<WoodPart>,
    val activePartIds: Set<String>,
    val cumulativePartIds: Set<String>,
    val jointSummary: String
) {
    val pieceCount: Int get() = parts.sumOf { it.quantity.coerceAtLeast(1) }
}

/**
 * Generates an ordered, carpentry-accurate step-by-step assembly sequence
 * from any WoodCraft 3D design's live parts list.
 */
object AssemblyGuideEngine {

    fun buildSteps(design: DesignModel): List<AssemblyStep> {
        if (design.parts.isEmpty()) return emptyList()

        val grouped = design.parts.groupBy { classifyStage(it.role) }
        val orderedStages = AssemblyStage.entries.filter { !grouped[it].isNullOrEmpty() }
        val total = orderedStages.size
        val cumulative = linkedSetOf<String>()

        return orderedStages.mapIndexed { idx, stage ->
            val stageParts = grouped[stage].orEmpty()
                .sortedWith(compareBy({ it.positionMm.y }, { it.positionMm.x }, { it.name }))
            val activeIds = stageParts.map { it.id }.toSet()
            cumulative.addAll(activeIds)
            AssemblyStep(
                stepNumber = idx + 1,
                totalSteps = total,
                stage = stage,
                parts = stageParts,
                activePartIds = activeIds,
                cumulativePartIds = cumulative.toSet(),
                jointSummary = summarizeJoints(stageParts)
            )
        }
    }

    private fun classifyStage(role: PartRole): AssemblyStage = when (role) {
        PartRole.LEG, PartRole.PLINTH, PartRole.BOTTOM, PartRole.FOOTBOARD -> AssemblyStage.BASE_AND_LEGS
        PartRole.SIDE, PartRole.APRON_RAIL, PartRole.STRETCHER_RAIL,
        PartRole.CHOWKHAT_JAMB, PartRole.CHOWKHAT_HEAD, PartRole.HEADBOARD -> AssemblyStage.CARCASS_AND_RAILS
        PartRole.BACK, PartRole.PARTITION -> AssemblyStage.BACK_AND_PARTITIONS
        PartRole.TOP, PartRole.TABLE_TOP, PartRole.COUNTERTOP, PartRole.SHELF -> AssemblyStage.SHELVES_AND_TOP
        PartRole.DRAWER_SIDE, PartRole.DRAWER_BACK, PartRole.DRAWER_BOTTOM,
        PartRole.DRAWER_FRONT -> AssemblyStage.DRAWERS
        PartRole.DOOR, PartRole.DOOR_STILE, PartRole.DOOR_RAIL,
        PartRole.DOOR_PANEL, PartRole.WINDOW_SHUTTER -> AssemblyStage.DOORS_AND_SHUTTERS
        PartRole.ROD, PartRole.SEAT, PartRole.BACKREST, PartRole.ARMREST,
        PartRole.SLAT, PartRole.GRILL_BAR, PartRole.CUSTOM -> AssemblyStage.TRIM_AND_CUSTOM
    }

    private fun summarizeJoints(parts: List<WoodPart>): String {
        val counts = parts
            .filter { it.jointType != WoodJointType.NONE }
            .groupingBy { it.jointType }
            .eachCount()
        if (counts.isEmpty()) return ""
        return counts.entries
            .sortedByDescending { it.value }
            .joinToString(" · ") { (joint, count) -> "${joint.shortCode} ×$count" }
    }
}
