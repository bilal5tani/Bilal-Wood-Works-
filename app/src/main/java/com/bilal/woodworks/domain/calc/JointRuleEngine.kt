package com.bilal.woodworks.domain.calc

import com.bilal.woodworks.domain.model.ComputedJointParams
import com.bilal.woodworks.domain.model.JointCatalog
import com.bilal.woodworks.domain.model.JointContactKind
import com.bilal.woodworks.domain.model.JointGeometryKind
import com.bilal.woodworks.domain.model.JointHardwareRequirement
import com.bilal.woodworks.domain.model.JointSuggestion
import com.bilal.woodworks.domain.model.JointType
import com.bilal.woodworks.domain.model.JointValidityResult
import com.bilal.woodworks.domain.model.MaterialCategory
import com.bilal.woodworks.domain.model.PartRole
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.model.WorkshopTool
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Single centralized rule engine for ALL 33 woodworking joints.
 * Reads metadata from [JointCatalog] (no duplicated joint catalogs) and computes:
 * - Contact classification
 * - Strict geometry validation with human-readable invalid reasons
 * - Proportion-based default parameters & editable bounds
 * - Hardware quantity scaling (from contact length & board thickness)
 * - Cut-list length/width allowances
 * - Grouped workshop PDF note text
 * - Smart joinery suggestions filtered by the user's "My Tools" setting
 */
object JointRuleEngine {

    /**
     * Classifies the physical relationship between two touching structural boxes.
     */
    fun classifyContact(
        tenonLenX: Double,
        tenonLenY: Double,
        tenonLenZ: Double,
        mortLenX: Double,
        mortLenY: Double,
        mortLenZ: Double,
        cutAxis: ChoolCutAxis,
        overlapLongMm: Double,
        overlapShortMm: Double,
        isEndToEndCollinear: Boolean = false,
        isCoplanarEdges: Boolean = false,
        isRightAngleCorner: Boolean = false
    ): JointContactKind {
        if (isEndToEndCollinear) return JointContactKind.END_TO_END
        if (isCoplanarEdges) return JointContactKind.EDGE_TO_EDGE
        if (isRightAngleCorner) return JointContactKind.CORNER_MITER

        val tenonSpanAlongCut = when (cutAxis) {
            ChoolCutAxis.X -> tenonLenX
            ChoolCutAxis.Y -> tenonLenY
            ChoolCutAxis.Z -> tenonLenZ
        }
        val mortSpanAlongCut = when (cutAxis) {
            ChoolCutAxis.X -> mortLenX
            ChoolCutAxis.Y -> mortLenY
            ChoolCutAxis.Z -> mortLenZ
        }
        val tenonMax = max(tenonLenX, max(tenonLenY, tenonLenZ))
        val mortMax = max(mortLenX, max(mortLenY, mortLenZ))

        return when {
            // Very flat contact covering large face area compared to thickness
            overlapLongMm > tenonMax * 0.55 && overlapShortMm > mortMax * 0.25 &&
                tenonSpanAlongCut <= min(tenonLenX, min(tenonLenY, tenonLenZ)) * 1.25 &&
                mortSpanAlongCut <= min(mortLenX, min(mortLenY, mortLenZ)) * 1.25 ->
                JointContactKind.FACE_TO_FACE

            // Long narrow edge meeting parallel long narrow edge
            overlapLongMm > min(tenonMax, mortMax) * 0.65 && overlapShortMm <= 60.0 ->
                JointContactKind.EDGE_TO_EDGE

            // Lengthwise parallel run (e.g. tongue & groove / panel into groove)
            overlapLongMm > tenonMax * 0.70 && mortSpanAlongCut <= 45.0 && tenonSpanAlongCut <= 45.0 ->
                JointContactKind.LENGTHWISE

            else -> JointContactKind.END_TO_FACE
        }
    }

    /**
     * Validates whether [type] is geometrically and structurally valid for [partA] -> [partB].
     * Returns `JointValidityResult(isValid = false, reason = ...)` when invalid.
     */
    fun validateJoint(
        type: JointType,
        partA: WoodPart,
        partB: WoodPart,
        contactKind: JointContactKind = JointContactKind.END_TO_FACE,
        overlapMm: Double = 24.0,
        isRightAngleCorner: Boolean = false,
        isCoplanarEdges: Boolean = false,
        isCollinearEndToEnd: Boolean = false
    ): JointValidityResult {
        val spec = JointCatalog.specOf(type)
        val minBoard = minOf(partA.thicknessMm, partB.thicknessMm)

        // Role restrictions (e.g. Z-Clip ONLY for Table Top / Countertop <-> Apron Rail)
        if (spec.allowedRolesA != null && spec.allowedRolesB != null) {
            val matchDirect = partA.role in spec.allowedRolesA && partB.role in spec.allowedRolesB
            val matchSwapped = partB.role in spec.allowedRolesA && partA.role in spec.allowedRolesB
            if (!matchDirect && !matchSwapped) {
                return JointValidityResult(
                    isValid = false,
                    reason = "${spec.displayLabel} is only valid between Table Top / Countertop and Apron Rail (got ${partA.role.name} & ${partB.role.name})."
                )
            }
        }

        // Special geometry invariants
        if (spec.requiresCollinearEndToEnd && !isCollinearEndToEnd && contactKind != JointContactKind.END_TO_END) {
            return JointValidityResult(
                isValid = false,
                reason = "${spec.displayLabel} needs two collinear boards meeting end-to-end."
            )
        }
        if (spec.requiresCoplanarEdges && !isCoplanarEdges && contactKind != JointContactKind.EDGE_TO_EDGE) {
            return JointValidityResult(
                isValid = false,
                reason = "${spec.displayLabel} needs two coplanar boards meeting edge-to-edge."
            )
        }
        if (spec.requiresRightAngleCorner && !isRightAngleCorner &&
            contactKind != JointContactKind.CORNER_MITER &&
            contactKind != JointContactKind.END_TO_FACE
        ) {
            return JointValidityResult(
                isValid = false,
                reason = "${spec.displayLabel} needs two boards meeting at a 90° corner."
            )
        }

        // Contact kind check
        if (contactKind !in spec.supportedContacts) {
            val allowed = spec.supportedContacts.joinToString(", ") { it.displayLabel }
            return JointValidityResult(
                isValid = false,
                reason = "${spec.displayLabel} does not support ${contactKind.displayLabel} contact (requires: $allowed)."
            )
        }

        // Minimum board thickness check
        if (minBoard < spec.minBoardThicknessMm * 0.75) {
            return JointValidityResult(
                isValid = false,
                reason = "${spec.displayLabel} needs boards at least ${spec.minBoardThicknessMm.roundToInt()} mm thick (found ${minBoard.roundToInt()} mm)."
            )
        }

        // Minimum overlap check
        if (overlapMm < spec.minOverlapMm * 0.65) {
            return JointValidityResult(
                isValid = false,
                reason = "${spec.displayLabel} needs at least ${spec.minOverlapMm.roundToInt()} mm contact overlap (found ${overlapMm.roundToInt()} mm)."
            )
        }

        // Solid wood check for structural traditional joinery (e.g. Chool/Tenon, Dovetails, Scarf, Wedged Tenon, Bowtie)
        if (spec.requiresSolidWood &&
            (partA.materialCategory != MaterialCategory.SOLID_WOOD ||
                partB.materialCategory != MaterialCategory.SOLID_WOOD)
        ) {
            return JointValidityResult(
                isValid = false,
                reason = "${spec.displayLabel} is only for Solid Wood parts — use Nail, Screw, or Confirmat Screw for sheet boards."
            )
        }

        return JointValidityResult(isValid = true, reason = null)
    }

    /**
     * Computes traditional proportion-based parameters with sane min/max limits for ALL 33 joints.
     */
    fun computeProportionParams(
        type: JointType,
        tenonThicknessMm: Double,
        tenonWidthMm: Double,
        mortiseThicknessMm: Double,
        contactLengthMm: Double = max(tenonWidthMm, 40.0)
    ): ComputedJointParams {
        val spec = JointCatalog.specOf(type)
        val tT = tenonThicknessMm.coerceAtLeast(3.0)
        val tW = tenonWidthMm.coerceAtLeast(10.0)
        val mT = mortiseThicknessMm.coerceAtLeast(4.0)
        val thinT = min(tT, mT)
        val cLen = contactLengthMm.coerceAtLeast(12.0)

        return when (type) {
            JointType.BUTT -> ComputedJointParams(
                jointType = type,
                summarySpecText = "Square 90° butt cut, glue + clamp"
            )

            JointType.RABBET -> {
                val depth = (mT / 3.0).coerceIn(min(2.0, mT * 0.5), mT * 0.5)
                ComputedJointParams(
                    jointType = type,
                    depthMm = depth,
                    widthMm = tT,
                    thicknessMm = depth,
                    cutListExtraLengthMm = depth,
                    cutListExtraWidthMm = 0.0,
                    summarySpecText = "${tT.roundToInt()} mm wide × ${depth.roundToInt()} mm deep step rabbet",
                    minDepthMm = 2.0,
                    maxDepthMm = (mT * 0.5).coerceAtLeast(2.0)
                )
            }

            JointType.DADO_HOUSING -> {
                val depth = (mT / 3.0).coerceIn(min(2.0, mT * 0.5), mT * 0.5)
                ComputedJointParams(
                    jointType = type,
                    depthMm = depth,
                    widthMm = tT,
                    thicknessMm = tT,
                    cutListExtraLengthMm = depth,
                    summarySpecText = "${tT.roundToInt()} mm wide × ${depth.roundToInt()} mm deep housing dado",
                    minDepthMm = 2.0,
                    maxDepthMm = (mT * 0.5).coerceAtLeast(2.0)
                )
            }

            JointType.GROOVE -> {
                val depth = (mT / 3.0).coerceIn(min(2.0, mT * 0.5), mT * 0.5)
                ComputedJointParams(
                    jointType = type,
                    depthMm = depth,
                    widthMm = tT,
                    thicknessMm = tT,
                    cutListExtraLengthMm = depth,
                    summarySpecText = "${tT.roundToInt()} mm wide × ${depth.roundToInt()} mm deep along-grain groove",
                    minDepthMm = 2.0,
                    maxDepthMm = (mT * 0.5).coerceAtLeast(2.0)
                )
            }

            JointType.TONGUE_AND_GROOVE -> {
                val tongueThk = (thinT / 3.0).coerceIn(3.0, 14.0)
                val tongueDepth = (thinT / 3.0).coerceIn(4.0, 16.0).coerceAtMost(mT * 0.5)
                ComputedJointParams(
                    jointType = type,
                    depthMm = tongueDepth,
                    widthMm = tongueDepth,
                    thicknessMm = tongueThk,
                    cutListExtraWidthMm = tongueDepth,
                    summarySpecText = "Tongue ${tongueThk.roundToInt()} mm thick × ${tongueDepth.roundToInt()} mm long",
                    minDepthMm = 4.0,
                    maxDepthMm = (mT * 0.5).coerceAtLeast(4.0)
                )
            }

            JointType.HALF_LAP -> {
                val depth = mT * 0.5
                ComputedJointParams(
                    jointType = type,
                    depthMm = depth,
                    widthMm = cLen,
                    thicknessMm = tT * 0.5,
                    cutListExtraLengthMm = cLen * 0.5,
                    summarySpecText = "50% lap (${depth.roundToInt()} mm removed each side)",
                    minDepthMm = (mT * 0.4).coerceAtLeast(4.0),
                    maxDepthMm = (mT * 0.6).coerceAtLeast(6.0)
                )
            }

            JointType.MITER -> {
                val extra = tT * 0.05 // minimal saw kerf compensation
                ComputedJointParams(
                    jointType = type,
                    angleDeg = 45.0,
                    widthMm = cLen,
                    cutListExtraLengthMm = extra,
                    summarySpecText = "45° miter cut both ends, glue + band clamp"
                )
            }

            JointType.SPLINE_MITER -> {
                val splineThk = (thinT / 3.0).coerceIn(3.0, 8.0)
                val splineDepth = (thinT * 0.75).coerceIn(6.0, 22.0)
                ComputedJointParams(
                    jointType = type,
                    angleDeg = 45.0,
                    depthMm = splineDepth,
                    thicknessMm = splineThk,
                    widthMm = cLen,
                    fastenerCount = 1,
                    cutListExtraLengthMm = tT * 0.05,
                    summarySpecText = "45° miter + ${splineThk.roundToInt()} mm spline key × ${splineDepth.roundToInt()} mm deep"
                )
            }

            JointType.FINGER_BOX -> {
                val targetFingerW = (thinT * 1.25).coerceIn(6.0, 25.0)
                val rawCount = (cLen / targetFingerW).roundToInt().coerceAtLeast(3)
                val oddCount = if (rawCount % 2 == 0) rawCount + 1 else rawCount
                val actualFingerW = cLen / oddCount
                val fingerDepth = mT.coerceIn(6.0, 45.0)
                ComputedJointParams(
                    jointType = type,
                    depthMm = fingerDepth,
                    widthMm = actualFingerW,
                    thicknessMm = thinT,
                    fastenerCount = oddCount,
                    cutListExtraLengthMm = fingerDepth,
                    summarySpecText = "$oddCount fingers × ${actualFingerW.roundToInt()} mm wide × ${fingerDepth.roundToInt()} mm deep",
                    minDepthMm = (mT * 0.7).coerceAtLeast(6.0),
                    maxDepthMm = mT
                )
            }

            JointType.THROUGH_DOVETAIL -> {
                val tailCount = (cLen / (thinT * 2.5)).roundToInt().coerceIn(2, 12)
                val depth = mT.coerceIn(8.0, 50.0)
                ComputedJointParams(
                    jointType = type,
                    depthMm = depth,
                    widthMm = cLen / tailCount,
                    thicknessMm = thinT,
                    fastenerCount = tailCount,
                    cutListExtraLengthMm = depth,
                    summarySpecText = "$tailCount tails (1:8 slope) × ${depth.roundToInt()} mm full depth",
                    minDepthMm = (mT * 0.85).coerceAtLeast(8.0),
                    maxDepthMm = mT
                )
            }

            JointType.HALF_BLIND_DOVETAIL -> {
                val tailCount = (cLen / (thinT * 2.5)).roundToInt().coerceIn(2, 12)
                val depth = (mT * 0.72).coerceIn(8.0, 35.0)
                ComputedJointParams(
                    jointType = type,
                    depthMm = depth,
                    widthMm = cLen / tailCount,
                    thicknessMm = thinT,
                    fastenerCount = tailCount,
                    cutListExtraLengthMm = depth,
                    summarySpecText = "$tailCount half-blind tails (1:8) × ${depth.roundToInt()} mm deep",
                    minDepthMm = (mT * 0.55).coerceAtLeast(8.0),
                    maxDepthMm = (mT * 0.80).coerceAtLeast(8.0)
                )
            }

            JointType.CROSS_LAP -> {
                val depth = mT * 0.5
                ComputedJointParams(
                    jointType = type,
                    depthMm = depth,
                    widthMm = cLen,
                    thicknessMm = depth,
                    summarySpecText = "Crossing 50% notches (${depth.roundToInt()} mm deep each)"
                )
            }

            JointType.MORTISE_TENON -> {
                val thk = (tT / 3.0).coerceIn(min(4.0, tT * 0.6), max(4.0, tT * 0.5))
                val wid = (tW * (2.0 / 3.0)).coerceIn(min(10.0, tW), tW)
                val depth = (mT * (2.0 / 3.0)).coerceIn(min(10.0, mT * 0.8), (mT * 0.80).coerceAtLeast(10.0))
                ComputedJointParams(
                    jointType = type,
                    depthMm = depth,
                    widthMm = wid,
                    thicknessMm = thk,
                    cutListExtraLengthMm = depth,
                    summarySpecText = "Chool ${thk.roundToInt()}×${wid.roundToInt()}×${depth.roundToInt()} mm (1/3–2/3–2/3)",
                    minDepthMm = min(10.0, mT * 0.5),
                    maxDepthMm = (mT * 0.80).coerceAtLeast(10.0)
                )
            }

            JointType.THROUGH_TENON -> {
                val thk = (tT / 3.0).coerceIn(min(5.0, tT * 0.6), max(5.0, tT * 0.5))
                val wid = (tW * (2.0 / 3.0)).coerceIn(min(12.0, tW), tW)
                val depth = mT + 2.0 // full depth + 2 mm protrusion
                ComputedJointParams(
                    jointType = type,
                    depthMm = depth,
                    widthMm = wid,
                    thicknessMm = thk,
                    cutListExtraLengthMm = depth,
                    summarySpecText = "Through Chool ${thk.roundToInt()}×${wid.roundToInt()}×${depth.roundToInt()} mm (+2 mm proud)",
                    minDepthMm = mT,
                    maxDepthMm = mT + 8.0
                )
            }

            JointType.HAUNCHED_TENON -> {
                val thk = (tT / 3.0).coerceIn(min(5.0, tT * 0.6), max(5.0, tT * 0.5))
                val wid = (tW * (2.0 / 3.0)).coerceIn(min(12.0, tW), tW)
                val haunchW = (tW * 0.25).coerceIn(6.0, 28.0)
                val depth = (mT * (2.0 / 3.0)).coerceIn(min(12.0, mT * 0.8), (mT * 0.80).coerceAtLeast(12.0))
                ComputedJointParams(
                    jointType = type,
                    depthMm = depth,
                    widthMm = wid,
                    thicknessMm = thk,
                    slotDepthMm = haunchW,
                    cutListExtraLengthMm = depth,
                    summarySpecText = "Chool ${thk.roundToInt()}×${wid.roundToInt()}×${depth.roundToInt()} mm + ${haunchW.roundToInt()} mm haunch",
                    minDepthMm = min(12.0, mT * 0.5),
                    maxDepthMm = (mT * 0.80).coerceAtLeast(12.0)
                )
            }

            JointType.BRIDLE -> {
                val thk = (tT / 3.0).coerceIn(min(5.0, tT * 0.6), max(5.0, tT * 0.5))
                val depth = (mT * 0.80).coerceIn(min(12.0, mT), mT)
                ComputedJointParams(
                    jointType = type,
                    depthMm = depth,
                    widthMm = tW,
                    thicknessMm = thk,
                    cutListExtraLengthMm = depth,
                    summarySpecText = "Open fork slot ${thk.roundToInt()} mm wide × ${depth.roundToInt()} mm deep",
                    minDepthMm = (mT * 0.5).coerceAtLeast(10.0),
                    maxDepthMm = mT
                )
            }

            JointType.DOWEL -> {
                val dia = when {
                    thinT < 16.0 -> 6.0
                    thinT < 26.0 -> 8.0
                    else -> 10.0
                }
                val spacing = 100.0 // 80-120 mm range
                val count = computeCountBySpacing(cLen, spacing, minCount = 2)
                val depthEachSide = (dia * 2.5).coerceAtMost(max(10.0, mT * 0.78))
                ComputedJointParams(
                    jointType = type,
                    depthMm = depthEachSide,
                    fastenerSizeMm = dia,
                    fastenerLengthMm = depthEachSide * 2.0,
                    spacingMm = spacing,
                    fastenerCount = count,
                    summarySpecText = "$count× Ø${dia.roundToInt()} mm dowels @ ${spacing.roundToInt()} mm (depth ${depthEachSide.roundToInt()} mm/side)"
                )
            }

            JointType.BISCUIT -> {
                val (code, biscuitDepth) = when {
                    thinT < 15.0 -> "#0" to 8.5
                    thinT < 20.0 -> "#10" to 10.5
                    else -> "#20" to 12.5
                }
                val spacing = 150.0
                val count = computeCountBySpacing(cLen, spacing, minCount = 2)
                ComputedJointParams(
                    jointType = type,
                    depthMm = biscuitDepth,
                    biscuitCode = code,
                    spacingMm = spacing,
                    fastenerCount = count,
                    summarySpecText = "$count× $code biscuits @ ~${spacing.roundToInt()} mm spacing"
                )
            }

            JointType.POCKET_HOLE -> {
                val screwLen = when {
                    thinT <= 15.0 -> 25.0
                    thinT <= 22.0 -> 32.0
                    else -> 38.0
                }
                // 2 holes up to 100 mm, +1 per extra 100 mm
                val count = 2 + max(0.0, ceil((cLen - 100.0) / 100.0)).toInt()
                ComputedJointParams(
                    jointType = type,
                    angleDeg = 15.0,
                    fastenerLengthMm = screwLen,
                    spacingMm = 100.0,
                    fastenerCount = count,
                    summarySpecText = "$count× ${screwLen.roundToInt()} mm pocket screws at 15°"
                )
            }

            JointType.LOOSE_TENON -> {
                val slipThk = (thinT / 3.0).coerceIn(4.0, 14.0)
                val slipW = (tW * 0.6).coerceIn(14.0, 50.0)
                val depthEach = (mT * 0.50).coerceIn(10.0, 40.0)
                ComputedJointParams(
                    jointType = type,
                    depthMm = depthEach,
                    widthMm = slipW,
                    thicknessMm = slipThk,
                    fastenerCount = 1,
                    summarySpecText = "Domino slip ${slipThk.roundToInt()}×${slipW.roundToInt()}×${(depthEach * 2).roundToInt()} mm"
                )
            }

            JointType.SPLINE -> {
                val splineThk = (thinT / 3.0).coerceIn(3.0, 10.0)
                val depth = (thinT / 3.0).coerceIn(4.0, 16.0)
                ComputedJointParams(
                    jointType = type,
                    depthMm = depth,
                    widthMm = cLen,
                    thicknessMm = splineThk,
                    fastenerCount = 1,
                    summarySpecText = "Spline strip ${splineThk.roundToInt()} mm thick × ${(depth * 2).roundToInt()} mm wide"
                )
            }

            JointType.CAM_LOCK -> {
                ComputedJointParams(
                    jointType = type,
                    fastenerSizeMm = 15.0,
                    slotDepthMm = 12.5,
                    fastenerCount = 2,
                    summarySpecText = "2× Ø15 mm cam + 2× bolt + 2× dowel (5 mm shelf-pin)"
                )
            }

            JointType.SCREW_AND_PLUG -> {
                val screwLen = (tT * 2.5).coerceIn(25.0, 75.0)
                val plugDia = when {
                    tT < 18.0 -> 8.0
                    tT < 28.0 -> 10.0
                    else -> 12.0
                }
                val spacing = 140.0
                val count = computeCountBySpacing(cLen, spacing, minCount = 2)
                ComputedJointParams(
                    jointType = type,
                    fastenerSizeMm = plugDia,
                    fastenerLengthMm = screwLen,
                    spacingMm = spacing,
                    fastenerCount = count,
                    summarySpecText = "$count× ${screwLen.roundToInt()} mm screw + Ø${plugDia.roundToInt()} mm plug @ ${spacing.roundToInt()} mm"
                )
            }

            JointType.SCARF -> {
                val scarfLen = (thinT * 8.0).coerceIn(60.0, 320.0) // 1:8 slope
                ComputedJointParams(
                    jointType = type,
                    depthMm = scarfLen,
                    widthMm = tW,
                    thicknessMm = thinT,
                    cutListExtraLengthMm = scarfLen * 0.5, // overlap shared between two parts
                    summarySpecText = "1:8 sloped scarf (${scarfLen.roundToInt()} mm overlap)"
                )
            }

            JointType.NAIL_AND_GLUE -> {
                val nailLen = (tT * 2.0).coerceIn(18.0, 75.0)
                val spacing = 125.0 // 100-150 mm
                val count = computeCountBySpacing(cLen, spacing, minCount = 2)
                ComputedJointParams(
                    jointType = type,
                    fastenerLengthMm = nailLen,
                    spacingMm = spacing,
                    fastenerCount = count,
                    summarySpecText = "$count× ${nailLen.roundToInt()} mm nails @ ${spacing.roundToInt()} mm + glue"
                )
            }

            JointType.SCREW_AND_GLUE -> {
                val screwLen = (tT * 2.5).coerceIn(22.0, 90.0)
                val spacing = 125.0 // 100-150 mm
                val count = computeCountBySpacing(cLen, spacing, minCount = 2)
                ComputedJointParams(
                    jointType = type,
                    fastenerLengthMm = screwLen,
                    spacingMm = spacing,
                    fastenerCount = count,
                    summarySpecText = "$count× ${screwLen.roundToInt()} mm screws @ ${spacing.roundToInt()} mm (pilot + countersink + glue)"
                )
            }

            JointType.CONFIRMAT_SCREW -> {
                val spacing = 175.0 // 150-200 mm
                val count = computeCountBySpacing(cLen, spacing, minCount = 2)
                ComputedJointParams(
                    jointType = type,
                    fastenerSizeMm = 7.0,
                    fastenerLengthMm = 50.0,
                    spacingMm = spacing,
                    fastenerCount = count,
                    summarySpecText = "$count× Confirmat 7×50 mm @ ${spacing.roundToInt()} mm (pre-drill 5 + 7 mm)"
                )
            }

            JointType.L_BRACKET -> {
                val bracketSize = when {
                    max(tT, mT) >= 35.0 -> 75.0
                    max(tT, mT) >= 22.0 -> 50.0
                    else -> 40.0
                }
                val spacing = 350.0 // 300-400 mm
                val count = computeCountBySpacing(cLen, spacing, minCount = 1)
                ComputedJointParams(
                    jointType = type,
                    fastenerSizeMm = bracketSize,
                    spacingMm = spacing,
                    fastenerCount = count,
                    summarySpecText = "$count× ${bracketSize.roundToInt()} mm L-bracket (2 screws/leg) @ ${spacing.roundToInt()} mm"
                )
            }

            JointType.Z_CLIP -> {
                val spacing = 350.0 // 300-400 mm
                val count = computeCountBySpacing(cLen, spacing, minCount = 1)
                ComputedJointParams(
                    jointType = type,
                    spacingMm = spacing,
                    fastenerCount = count,
                    summarySpecText = "$count× slotted Z-Clip / Fig-8 @ ${spacing.roundToInt()} mm (wood movement)"
                )
            }

            JointType.SLIDING_DOVETAIL -> {
                val depth = (mT / 3.0).coerceIn(5.0, (mT * 0.50).coerceAtLeast(5.0))
                ComputedJointParams(
                    jointType = type,
                    depthMm = depth,
                    widthMm = cLen,
                    thicknessMm = tT,
                    cutListExtraLengthMm = depth,
                    summarySpecText = "Full-width 1:8 sliding tail × ${depth.roundToInt()} mm deep",
                    minDepthMm = 5.0,
                    maxDepthMm = (mT * 0.50).coerceAtLeast(5.0)
                )
            }

            JointType.WEDGED_TENON -> {
                val thk = (tT / 3.0).coerceIn(min(6.0, tT * 0.6), max(6.0, tT * 0.5))
                val wid = (tW * (2.0 / 3.0)).coerceIn(min(14.0, tW), tW)
                val depth = mT + 2.0
                val slotDepth = depth * (2.0 / 3.0)
                ComputedJointParams(
                    jointType = type,
                    depthMm = depth,
                    widthMm = wid,
                    thicknessMm = thk,
                    slotDepthMm = slotDepth,
                    fastenerCount = 2, // 2 hardwood wedges
                    cutListExtraLengthMm = depth,
                    summarySpecText = "Through Chool ${depth.roundToInt()} mm + 2 wedges (1:8), slot ${slotDepth.roundToInt()} mm",
                    minDepthMm = mT,
                    maxDepthMm = mT + 8.0
                )
            }

            JointType.STUB_TENON -> {
                val thk = (tT / 3.0).coerceIn(min(5.0, tT * 0.6), max(5.0, tT * 0.5))
                val wid = (tW * (2.0 / 3.0)).coerceIn(min(12.0, tW), tW)
                val depth = (mT * 0.42).coerceIn(min(8.0, mT * 0.5), (mT * 0.50).coerceAtLeast(8.0))
                ComputedJointParams(
                    jointType = type,
                    depthMm = depth,
                    widthMm = wid,
                    thicknessMm = thk,
                    cutListExtraLengthMm = depth,
                    summarySpecText = "Stub Chool ${thk.roundToInt()}×${wid.roundToInt()}×${depth.roundToInt()} mm (panel groove)",
                    minDepthMm = (mT / 3.0).coerceAtLeast(6.0),
                    maxDepthMm = (mT * 0.50).coerceAtLeast(8.0)
                )
            }

            JointType.BUTTERFLY_KEY -> {
                val keyLen = (tW / 3.0).coerceIn(30.0, 120.0)
                val keyThk = (thinT * 0.50).coerceIn(6.0, 30.0)
                val keyCount = if (cLen >= 500.0) 3 else 2
                ComputedJointParams(
                    jointType = type,
                    depthMm = keyThk,
                    widthMm = keyLen,
                    thicknessMm = keyThk,
                    fastenerCount = keyCount,
                    summarySpecText = "$keyCount× bowtie keys (${keyLen.roundToInt()} mm long × ${keyThk.roundToInt()} mm deep, shop-made)"
                )
            }
        }
    }

    /**
     * Exact hardware quantity calculation using contact length & joint rules.
     * Ensures Nail+Glue, Screw+Glue, Confirmat, L-Bracket, Z-Clip, Dowel, Biscuit,
     * Pocket Hole, Screw&Plug scale cleanly; Wedged Tenon adds 2 wedges; Butterfly adds 0.
     */
    fun computeHardwareQuantity(
        req: JointHardwareRequirement,
        jointType: JointType,
        contactLengthMm: Double = 120.0,
        tenonThicknessMm: Double = 18.0,
        tenonWidthMm: Double = 100.0,
        mortiseThicknessMm: Double = 18.0
    ): Int {
        if (jointType == JointType.BUTTERFLY_KEY) return 0
        if (jointType == JointType.WEDGED_TENON) return 2
        if (jointType == JointType.CAM_LOCK) return 2
        if (!req.scaleByContactLength || req.spacingMm <= 0.0) {
            return req.quantityPerJoint
        }
        val params = computeProportionParams(
            type = jointType,
            tenonThicknessMm = tenonThicknessMm,
            tenonWidthMm = tenonWidthMm,
            mortiseThicknessMm = mortiseThicknessMm,
            contactLengthMm = contactLengthMm
        )
        return max(req.quantityPerJoint, params.fastenerCount)
    }

    /**
     * Returns `(extraLengthMm, extraWidthMm)` contributed to cut-list sizing by one joint end.
     */
    fun computeCutListAllowanceMm(
        type: JointType,
        tenonThicknessMm: Double,
        tenonWidthMm: Double,
        mortiseThicknessMm: Double,
        contactLengthMm: Double = tenonWidthMm
    ): Pair<Double, Double> {
        val params = computeProportionParams(
            type = type,
            tenonThicknessMm = tenonThicknessMm,
            tenonWidthMm = tenonWidthMm,
            mortiseThicknessMm = mortiseThicknessMm,
            contactLengthMm = contactLengthMm
        )
        return params.cutListExtraLengthMm to params.cutListExtraWidthMm
    }

    /**
     * Produces grouped workshop PDF instruction line, e.g.
     * "Dado 18 mm wide × 6 mm deep, cut with router, glue + clamps".
     */
    fun formatWorkshopNote(
        jointType: JointType,
        params: ComputedJointParams
    ): String {
        val spec = JointCatalog.specOf(jointType)
        val glueTail = if (spec.usesGlue) ", glue + clamps" else ", dry-fit (no glue)"
        return "${params.summarySpecText} — ${spec.toolSummary}$glueTail"
    }

    /**
     * Smart joinery recommender covering all common furniture pairs,
     * respecting the user's persisted "My Tools" selection.
     */
    fun suggestJoint(
        partA: WoodPart,
        partB: WoodPart,
        contactKind: JointContactKind = JointContactKind.END_TO_FACE,
        myTools: Set<WorkshopTool> = WorkshopTool.defaultAll,
        showAdvanced: Boolean = false
    ): JointSuggestion {
        val roles = setOf(partA.role, partB.role)
        val bothSolid = partA.materialCategory == MaterialCategory.SOLID_WOOD &&
            partB.materialCategory == MaterialCategory.SOLID_WOOD
        val bothSheet = partA.materialCategory == MaterialCategory.SHEET &&
            partB.materialCategory == MaterialCategory.SHEET

        val (candidates, baseReason) = when {
            // Tabletop / Countertop to Apron Rail -> Z-Clip!
            roles.any { it == PartRole.TABLE_TOP || it == PartRole.COUNTERTOP } &&
                PartRole.APRON_RAIL in roles ->
                listOf(JointType.Z_CLIP, JointType.L_BRACKET, JointType.POCKET_HOLE) to
                    "Tabletop needs slotted Z-Clip / Figure-8 to allow seasonal wood movement."

            // Lengthening collinear beams -> Scarf
            contactKind == JointContactKind.END_TO_END ->
                listOf(JointType.SCARF, JointType.DOWEL, JointType.SCREW_AND_GLUE) to
                    "End-to-end lengthening works best with a 1:8 Scarf or aligned dowels."

            // Slab crack / wide coplanar edge-to-edge glue-up
            contactKind == JointContactKind.EDGE_TO_EDGE -> {
                val list = buildList {
                    if (showAdvanced && bothSolid) add(JointType.BUTTERFLY_KEY)
                    add(JointType.TONGUE_AND_GROOVE)
                    add(JointType.BISCUIT)
                    add(JointType.DOWEL)
                    add(JointType.SPLINE)
                }
                list to "Edge-to-edge panels align flat with Tongue & Groove, Biscuits, or Dowels."
            }

            // Table / Chair Leg to Apron Rail
            PartRole.LEG in roles && (PartRole.APRON_RAIL in roles || PartRole.STRETCHER_RAIL in roles) -> {
                val list = buildList {
                    if (bothSolid) {
                        add(JointType.MORTISE_TENON)
                        if (showAdvanced) add(JointType.WEDGED_TENON)
                        add(JointType.LOOSE_TENON)
                    }
                    add(JointType.SCREW_AND_GLUE)
                    add(JointType.L_BRACKET)
                    add(JointType.DOWEL)
                    if (!bothSolid) add(JointType.CONFIRMAT_SCREW)
                }
                val reason = if (bothSolid) {
                    "Legs and aprons carry heavy racking loads — Chool-Saal (M&T) is strongest."
                } else {
                    "Sheet/mixed frame joints hold cleanly with screws, glue, or L-brackets."
                }
                list to reason
            }

            // Door frame rail & stile
            PartRole.DOOR_RAIL in roles && PartRole.DOOR_STILE in roles -> {
                val list = buildList {
                    if (bothSolid) {
                        add(JointType.HAUNCHED_TENON)
                        if (showAdvanced) add(JointType.STUB_TENON)
                        add(JointType.MORTISE_TENON)
                        add(JointType.BRIDLE)
                    }
                    add(JointType.SCREW_AND_GLUE)
                    add(JointType.DOWEL)
                    if (!bothSolid) add(JointType.NAIL_AND_GLUE)
                }
                val reason = if (bothSolid) {
                    "Door frames stay twist-free with a Haunched Tenon or Stub Tenon."
                } else {
                    "Sheet door panels use screws, glue, nails, or dowels instead of Chool-Saal."
                }
                list to reason
            }

            // Drawer corner
            PartRole.DRAWER_FRONT in roles && PartRole.DRAWER_SIDE in roles -> {
                if (bothSolid) {
                    listOf(
                        JointType.HALF_BLIND_DOVETAIL,
                        JointType.FINGER_BOX,
                        JointType.RABBET,
                        JointType.POCKET_HOLE,
                        JointType.NAIL_AND_GLUE
                    ) to "Drawer fronts resist pulling forces best with Half-Blind Dovetail or Finger Box."
                } else {
                    listOf(
                        JointType.CONFIRMAT_SCREW,
                        JointType.NAIL_AND_GLUE,
                        JointType.SCREW_AND_GLUE,
                        JointType.POCKET_HOLE
                    ) to "Sheet drawer boxes assemble fast and strong with screws or nails + glue."
                }
            }

            // Shelf or divider into side panel
            (PartRole.SHELF in roles || PartRole.PARTITION in roles) && PartRole.SIDE in roles -> {
                val anySheet = partA.materialCategory == MaterialCategory.SHEET ||
                    partB.materialCategory == MaterialCategory.SHEET
                if (anySheet) {
                    val minT = minOf(partA.thicknessMm, partB.thicknessMm)
                    val list = if (minT < 12.0) {
                        listOf(
                            JointType.NAIL_AND_GLUE,
                            JointType.SCREW_AND_GLUE,
                            JointType.L_BRACKET,
                            JointType.DADO_HOUSING
                        )
                    } else {
                        listOf(
                            JointType.CONFIRMAT_SCREW,
                            JointType.SCREW_AND_GLUE,
                            JointType.NAIL_AND_GLUE,
                            JointType.CAM_LOCK,
                            JointType.DOWEL
                        )
                    }
                    list to "Sheet shelves and partitions fasten best with Confirmat screws, wood screws, or nails + glue."
                } else {
                    val list = buildList {
                        if (showAdvanced && bothSolid) add(JointType.SLIDING_DOVETAIL)
                        add(JointType.DADO_HOUSING)
                        add(JointType.DOWEL)
                        add(JointType.CONFIRMAT_SCREW)
                        add(JointType.L_BRACKET)
                    }
                    list to "Fixed shelves carry downward weight cleanly inside a 1/3-depth Dado."
                }
            }

            // Back panel into side/top/bottom
            PartRole.BACK in roles -> {
                val anySheet = partA.materialCategory == MaterialCategory.SHEET ||
                    partB.materialCategory == MaterialCategory.SHEET
                if (anySheet) {
                    listOf(JointType.NAIL_AND_GLUE, JointType.SCREW_AND_GLUE, JointType.RABBET) to
                        "Back sheet fastens quickly and cleanly with finish nails + glue (or screws)."
                } else {
                    listOf(JointType.RABBET, JointType.GROOVE, JointType.NAIL_AND_GLUE) to
                        "Cabinet backs recess cleanly in a Rabbet or nail flush with glue."
                }
            }

            // Carcass corner (MDF / plywood / wardrobe box)
            bothSheet && (PartRole.SIDE in roles || PartRole.TOP in roles || PartRole.BOTTOM in roles) -> {
                val minT = minOf(partA.thicknessMm, partB.thicknessMm)
                if (minT < 12.0) {
                    listOf(
                        JointType.NAIL_AND_GLUE,
                        JointType.SCREW_AND_GLUE,
                        JointType.L_BRACKET
                    ) to "Thin sheet panels join cleanly with nails + glue or screws."
                } else {
                    listOf(
                        JointType.CONFIRMAT_SCREW,
                        JointType.SCREW_AND_GLUE,
                        JointType.CAM_LOCK,
                        JointType.POCKET_HOLE,
                        JointType.NAIL_AND_GLUE
                    ) to "MDF/plywood carcass corners hold tightest with Confirmat screws, wood screws, or nails + glue."
                }
            }

            // Picture frame / mitered corner
            contactKind == JointContactKind.CORNER_MITER -> {
                val list = buildList {
                    add(JointType.SPLINE_MITER)
                    add(JointType.MITER)
                    add(JointType.HALF_LAP)
                    if (bothSolid) add(JointType.BRIDLE) else add(JointType.NAIL_AND_GLUE)
                }
                list to "Mitered corners gain major strength from a hardwood spline key."
            }

            // Default solid frame vs sheet/mixed joinery
            bothSolid ->
                listOf(JointType.MORTISE_TENON, JointType.HALF_LAP, JointType.DOWEL, JointType.SCREW_AND_GLUE) to
                    "Solid wood frame pair favors traditional Mortise & Tenon or Half-Lap."

            else ->
                listOf(JointType.SCREW_AND_GLUE, JointType.NAIL_AND_GLUE, JointType.CONFIRMAT_SCREW, JointType.DOWEL, JointType.L_BRACKET) to
                    "Sheet and mixed joints use screws, nails + glue, or brackets instead of Chool-Saal."
        }

        val validCandidates = candidates.filter { candidate ->
            validateJoint(candidate, partA, partB, contactKind = contactKind).isValid ||
                candidate == JointType.BUTT ||
                candidate == JointType.SCREW_AND_GLUE
        }.ifEmpty { listOf(JointType.SCREW_AND_GLUE, JointType.DOWEL, JointType.BUTT) }

        val withMyTools = validCandidates.filter { candidate ->
            val reqTools = JointCatalog.specOf(candidate).requiredTools
            myTools.containsAll(reqTools)
        }

        val ranked = if (withMyTools.isNotEmpty()) {
            (withMyTools + validCandidates.filter { it !in withMyTools }).distinct()
        } else {
            validCandidates.distinct()
        }

        val primary = ranked.first()
        val alternatives = ranked.drop(1).take(2)
        val primarySpec = JointCatalog.specOf(primary)
        val missing = primarySpec.requiredTools.filter { it !in myTools }.toSet()
        val reason = if (missing.isEmpty()) {
            baseReason
        } else {
            val missingNames = missing.joinToString(", ") { it.displayLabel }
            "$baseReason (Needs: $missingNames)"
        }

        return JointSuggestion(
            primary = primary,
            alternatives = alternatives,
            reason = reason,
            toolsNeeded = primarySpec.toolSummary,
            missingTools = missing
        )
    }

    private fun computeCountBySpacing(
        contactLengthMm: Double,
        spacingMm: Double,
        minCount: Int
    ): Int {
        if (spacingMm <= 0.0) return minCount
        return max(minCount, ceil(contactLengthMm / spacingMm).toInt())
    }
}
