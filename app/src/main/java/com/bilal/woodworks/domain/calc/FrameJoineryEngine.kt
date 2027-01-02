package com.bilal.woodworks.domain.calc

import com.bilal.woodworks.domain.model.ChoolJointAssignment
import com.bilal.woodworks.domain.model.ChoolJointOverrideMode
import com.bilal.woodworks.domain.model.ComputedJointParams
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.JointCatalog
import com.bilal.woodworks.domain.model.JointContactKind
import com.bilal.woodworks.domain.model.JointGeometryKind
import com.bilal.woodworks.domain.model.JointSummaryGroup
import com.bilal.woodworks.domain.model.JointType
import com.bilal.woodworks.domain.model.JointWarning
import com.bilal.woodworks.domain.model.JointWarningKind
import com.bilal.woodworks.domain.model.JoineryConnectMode
import com.bilal.woodworks.domain.model.MaterialCategory
import com.bilal.woodworks.domain.model.PartRole
import com.bilal.woodworks.domain.model.ProductSpec
import com.bilal.woodworks.domain.model.RotationDeg
import com.bilal.woodworks.domain.model.SkippedPartInfo
import com.bilal.woodworks.domain.model.Vector3Mm
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.templates.FreeDesignEngine
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class ChoolCutAxis {
    X, // Joint projects along +-X into receiving member
    Y, // Joint projects along +-Y into receiving member
    Z  // Joint projects along +-Z into receiving member
}

data class FrameChoolJoint(
    val id: String,
    val tenonPartId: String,
    val tenonPartName: String,
    val mortisePartId: String,
    val mortisePartName: String,
    val jointType: JointType,
    val cutAxis: ChoolCutAxis,
    val directionSign: Float, // +1f if tenon protrudes in +axis from tenonPart into mortisePart, -1f otherwise
    val centerMm: Vector3Mm,
    val sizeMm: Vector3Mm,
    val shoulderPlanePosMm: Double, // Position along cutAxis where tenon shoulder meets mortise face
    val tenonDepthMm: Double,       // Cutting depth into mortise member
    val tenonWidthMm: Double,       // Longer cross-section side perpendicular to cutAxis
    val tenonThicknessMm: Double,   // Shorter cross-section side perpendicular to cutAxis
    val selectionReason: String = "",
    val mortiseWallMm: Double = 0.0,
    val isManualOverride: Boolean = false,
    val contactKind: JointContactKind = JointContactKind.END_TO_FACE,
    val computedParams: ComputedJointParams? = null,
    val workshopNote: String = "",
    val hardwareQuantity: Int = 0
)

data class JointExtractionResult(
    val joints: List<FrameChoolJoint> = emptyList(),
    val skippedParts: List<SkippedPartInfo> = emptyList(),
    val warnings: List<JointWarning> = emptyList()
)

data class ShoulderedPartSpan(
    val bodyCenterMm: Vector3Mm,
    val bodySizeMm: Vector3Mm
)

data class PartDimensionBreakdown(
    val totalLengthMm: Double,
    val totalChoolLengthMm: Double,
    val choolEndCount: Int,
    val singleChoolDepthMm: Double,
    val clearLengthMm: Double,
    val clearWidthMm: Double,
    val clearHeightMm: Double,
    val lengthAxisDominant: ChoolCutAxis = ChoolCutAxis.X,
    val widthAxisDominant: ChoolCutAxis = ChoolCutAxis.Y,
    val thicknessAxisDominant: ChoolCutAxis = ChoolCutAxis.Z
)

data class TouchJoinCandidate(
    val partA: WoodPart,
    val partB: WoodPart,
    val suggestedTenonPartId: String,
    val suggestedMortisePartId: String,
    val existingAssignment: ChoolJointAssignment?,
    val contactAxis: ChoolCutAxis,
    val involvesSolidWood: Boolean,
    val selectionReason: String = "",
    val suggestedJointType: JointType = JointType.MORTISE_TENON
)

data class LocalJointTransform(
    val localOffsetMm: Vector3Mm,
    val localSizeMm: Vector3Mm,
    val localCutAxis: ChoolCutAxis,
    val localDirectionSign: Float
)

data class LocalAxesBasis(
    val lengthAxis: Vector3Mm,
    val widthAxis: Vector3Mm,
    val thicknessAxis: Vector3Mm
)

/**
 * Computes structural frame Chool (tenon) & Saal (mortise) joints and unified 33-type
 * woodworking joinery across all furniture products in WoodCraft 3D.
 *
 * Uses sweep-and-prune along X for roughly O(n log n) performance on 500+ parts.
 */
object FrameJoineryEngine {

    /** Default gap/contact tolerance in mm (configurable via SettingsDataStore). */
    const val DEFAULT_CONTACT_TOLERANCE_MM = 4.0

    /** Minimum tenon thickness before a strength warning chip is emitted. */
    const val MIN_STRONG_TENON_THICKNESS_MM = 6.0

    /** Minimum remaining mortise cheek wall thickness before a thin-wall warning is emitted. */
    const val MIN_SAFE_MORTISE_WALL_MM = 4.0

    private const val MIN_OVERLAP_MM = 4.0
    private const val NEAR_MISS_WARNING_BAND_MM = 12.0

    private data class PartAabb(
        val part: WoodPart,
        val minX: Double,
        val maxX: Double,
        val minY: Double,
        val maxY: Double,
        val minZ: Double,
        val maxZ: Double
    ) {
        val lenX: Double get() = maxX - minX
        val lenY: Double get() = maxY - minY
        val lenZ: Double get() = maxZ - minZ
        val cx: Double get() = (minX + maxX) * 0.5
        val cy: Double get() = (minY + maxY) * 0.5
        val cz: Double get() = (minZ + maxZ) * 0.5

        fun min(axis: ChoolCutAxis): Double = when (axis) {
            ChoolCutAxis.X -> minX
            ChoolCutAxis.Y -> minY
            ChoolCutAxis.Z -> minZ
        }

        fun max(axis: ChoolCutAxis): Double = when (axis) {
            ChoolCutAxis.X -> maxX
            ChoolCutAxis.Y -> maxY
            ChoolCutAxis.Z -> maxZ
        }

        fun len(axis: ChoolCutAxis): Double = when (axis) {
            ChoolCutAxis.X -> lenX
            ChoolCutAxis.Y -> lenY
            ChoolCutAxis.Z -> lenZ
        }

        fun center(axis: ChoolCutAxis): Double = when (axis) {
            ChoolCutAxis.X -> cx
            ChoolCutAxis.Y -> cy
            ChoolCutAxis.Z -> cz
        }

        fun crossSectionArea(): Double {
            val dims = doubleArrayOf(lenX, lenY, lenZ).sorted()
            return dims[0] * dims[1]
        }
    }

    private data class AutoDecision(
        val tenon: PartAabb,
        val mortise: PartAabb,
        val reason: String
    )

    private val excludedRoles = setOf(
        PartRole.BACK,
        PartRole.DOOR,
        PartRole.DOOR_PANEL,
        PartRole.DRAWER_FRONT,
        PartRole.DRAWER_SIDE,
        PartRole.DRAWER_BACK,
        PartRole.DRAWER_BOTTOM,
        PartRole.ROD,
        PartRole.GRILL_BAR
    )

    private val excludedCategories = setOf(
        MaterialCategory.GLASS,
        MaterialCategory.MIRROR,
        MaterialCategory.HARDWARE,
        MaterialCategory.JALI
    )

    fun isUntilt(tilt: RotationDeg): Boolean =
        abs(tilt.rx) <= 0.5 && abs(tilt.ry) <= 0.5 && abs(tilt.rz) <= 0.5

    private fun isCardinalAngleDeg(deg: Double): Boolean {
        val mod = ((deg % 90.0) + 90.0) % 90.0
        return mod <= 0.5 || mod >= 89.5
    }

    /**
     * Returns true when a part's tilt rotation aligns cleanly with world X/Y/Z axes
     * (0°, ±90°, ±180°, ±270°, etc.), so AABB joinery stays geometrically accurate.
     */
    fun isCardinalAxisAligned(tilt: RotationDeg): Boolean =
        isUntilt(tilt) || (
            isCardinalAngleDeg(tilt.rx) &&
                isCardinalAngleDeg(tilt.ry) &&
                isCardinalAngleDeg(tilt.rz)
            )

    /**
     * Derives the real unit world-space basis vectors corresponding to a part's
     * lengthMm (local X), widthMm (local Y), and thicknessMm (local Z) axes.
     *
     * Matches the cardinal base-orientation table used by [FreeDesignEngine.resolveBaseBoxDimsMm]
     * for template compatibility, and applies true quaternion rotation via
     * [FreeDesignEngine.eulerDegToQuat] for non-cardinal rotationDeg or tiltRotationDeg.
     */
    fun derivePartWorldAxes(part: WoodPart): LocalAxesBasis {
        val r = part.rotationDeg
        val rx90 = abs(r.rx - 90.0) < 1.0
        val ry90 = abs(r.ry - 90.0) < 1.0
        val rz90 = abs(r.rz - 90.0) < 1.0
        val cardinalBase = isCardinalAngleDeg(r.rx) && isCardinalAngleDeg(r.ry) && isCardinalAngleDeg(r.rz)

        var lVec: Vector3Mm
        var wVec: Vector3Mm
        var tVec: Vector3Mm

        if (cardinalBase) {
            // Exact basis matching FreeDesignEngine.resolveBaseBoxDimsMm
            when {
                rx90 && ry90 -> {
                    lVec = Vector3Mm(0.0, 0.0, 1.0)
                    wVec = Vector3Mm(1.0, 0.0, 0.0)
                    tVec = Vector3Mm(0.0, 1.0, 0.0)
                }
                ry90 && rz90 -> {
                    lVec = Vector3Mm(0.0, 0.0, 1.0)
                    wVec = Vector3Mm(0.0, 1.0, 0.0)
                    tVec = Vector3Mm(1.0, 0.0, 0.0)
                }
                ry90 -> {
                    lVec = Vector3Mm(0.0, 1.0, 0.0)
                    wVec = Vector3Mm(0.0, 0.0, 1.0)
                    tVec = Vector3Mm(1.0, 0.0, 0.0)
                }
                rx90 -> {
                    lVec = Vector3Mm(1.0, 0.0, 0.0)
                    wVec = Vector3Mm(0.0, 0.0, 1.0)
                    tVec = Vector3Mm(0.0, 1.0, 0.0)
                }
                rz90 -> {
                    lVec = Vector3Mm(0.0, 1.0, 0.0)
                    wVec = Vector3Mm(1.0, 0.0, 0.0)
                    tVec = Vector3Mm(0.0, 0.0, 1.0)
                }
                else -> {
                    val hasOtherCardinal = abs(r.rx) > 1.0 || abs(r.ry) > 1.0 || abs(r.rz) > 1.0
                    if (hasOtherCardinal) {
                        val qBase = FreeDesignEngine.eulerDegToQuat(r.rx, r.ry, r.rz)
                        lVec = FreeDesignEngine.rotateVecByQuat(qBase, 1.0, 0.0, 0.0)
                        wVec = FreeDesignEngine.rotateVecByQuat(qBase, 0.0, 1.0, 0.0)
                        tVec = FreeDesignEngine.rotateVecByQuat(qBase, 0.0, 0.0, 1.0)
                    } else {
                        lVec = Vector3Mm(1.0, 0.0, 0.0)
                        wVec = Vector3Mm(0.0, 1.0, 0.0)
                        tVec = Vector3Mm(0.0, 0.0, 1.0)
                    }
                }
            }
        } else {
            val qBase = FreeDesignEngine.eulerDegToQuat(r.rx, r.ry, r.rz)
            lVec = FreeDesignEngine.rotateVecByQuat(qBase, 1.0, 0.0, 0.0)
            wVec = FreeDesignEngine.rotateVecByQuat(qBase, 0.0, 1.0, 0.0)
            tVec = FreeDesignEngine.rotateVecByQuat(qBase, 0.0, 0.0, 1.0)
        }

        val tilt = part.tiltRotationDeg
        if (!isUntilt(tilt)) {
            val qTilt = FreeDesignEngine.eulerDegToQuat(tilt.rx, tilt.ry, tilt.rz)
            lVec = FreeDesignEngine.rotateVecByQuat(qTilt, lVec.x, lVec.y, lVec.z)
            wVec = FreeDesignEngine.rotateVecByQuat(qTilt, wVec.x, wVec.y, wVec.z)
            tVec = FreeDesignEngine.rotateVecByQuat(qTilt, tVec.x, tVec.y, tVec.z)
        }

        return LocalAxesBasis(normalize(lVec), normalize(wVec), normalize(tVec))
    }

    private fun normalize(v: Vector3Mm): Vector3Mm {
        val len = sqrt(v.x * v.x + v.y * v.y + v.z * v.z)
        return if (len < 1e-9) Vector3Mm(1.0, 0.0, 0.0) else Vector3Mm(v.x / len, v.y / len, v.z / len)
    }

    private fun dominantAxis(v: Vector3Mm): ChoolCutAxis = when {
        abs(v.x) >= abs(v.y) && abs(v.x) >= abs(v.z) -> ChoolCutAxis.X
        abs(v.y) >= abs(v.z) -> ChoolCutAxis.Y
        else -> ChoolCutAxis.Z
    }

    private fun axisUnitVec(axis: ChoolCutAxis): Vector3Mm = when (axis) {
        ChoolCutAxis.X -> Vector3Mm(1.0, 0.0, 0.0)
        ChoolCutAxis.Y -> Vector3Mm(0.0, 1.0, 0.0)
        ChoolCutAxis.Z -> Vector3Mm(0.0, 0.0, 1.0)
    }

    private fun absDot(a: Vector3Mm, b: Vector3Mm): Double =
        abs(a.x * b.x + a.y * b.y + a.z * b.z)

    /**
     * Transforms a world-space joint box into a part's un-tilted local coordinate frame
     * so Filament nodes anchored to rotated parts never suffer double-rotation.
     */
    fun worldToPartLocal(
        part: WoodPart,
        worldCenterMm: Vector3Mm,
        worldSizeMm: Vector3Mm,
        worldCutAxis: ChoolCutAxis,
        worldDirectionSign: Float
    ): LocalJointTransform {
        val dx = worldCenterMm.x - part.positionMm.x
        val dy = worldCenterMm.y - part.positionMm.y
        val dz = worldCenterMm.z - part.positionMm.z
        val tilt = part.tiltRotationDeg
        if (isUntilt(tilt)) {
            return LocalJointTransform(
                localOffsetMm = Vector3Mm(dx, dy, dz),
                localSizeMm = worldSizeMm,
                localCutAxis = worldCutAxis,
                localDirectionSign = worldDirectionSign
            )
        }
        val q = FreeDesignEngine.eulerDegToQuat(tilt.rx, tilt.ry, tilt.rz)
        val localOffset = FreeDesignEngine.invRotateVecByQuat(q, dx, dy, dz)
        val ax = FreeDesignEngine.invRotateVecByQuat(q, 1.0, 0.0, 0.0)
        val ay = FreeDesignEngine.invRotateVecByQuat(q, 0.0, 1.0, 0.0)
        val az = FreeDesignEngine.invRotateVecByQuat(q, 0.0, 0.0, 1.0)
        val localSize = Vector3Mm(
            x = abs(ax.x) * worldSizeMm.x + abs(ay.x) * worldSizeMm.y + abs(az.x) * worldSizeMm.z,
            y = abs(ax.y) * worldSizeMm.x + abs(ay.y) * worldSizeMm.y + abs(az.y) * worldSizeMm.z,
            z = abs(ax.z) * worldSizeMm.x + abs(ay.z) * worldSizeMm.y + abs(az.z) * worldSizeMm.z
        )
        val worldAxisVec = when (worldCutAxis) {
            ChoolCutAxis.X -> Vector3Mm(worldDirectionSign.toDouble(), 0.0, 0.0)
            ChoolCutAxis.Y -> Vector3Mm(0.0, worldDirectionSign.toDouble(), 0.0)
            ChoolCutAxis.Z -> Vector3Mm(0.0, 0.0, worldDirectionSign.toDouble())
        }
        val localAxisVec = FreeDesignEngine.invRotateVecByQuat(q, worldAxisVec.x, worldAxisVec.y, worldAxisVec.z)
        val (localAxis, localSign) = when {
            abs(localAxisVec.x) >= abs(localAxisVec.y) && abs(localAxisVec.x) >= abs(localAxisVec.z) ->
                ChoolCutAxis.X to (if (localAxisVec.x >= 0.0) 1f else -1f)
            abs(localAxisVec.y) >= abs(localAxisVec.z) ->
                ChoolCutAxis.Y to (if (localAxisVec.y >= 0.0) 1f else -1f)
            else ->
                ChoolCutAxis.Z to (if (localAxisVec.z >= 0.0) 1f else -1f)
        }
        return LocalJointTransform(localOffset, localSize, localAxis, localSign)
    }

    fun canonicalPairKey(idA: String, idB: String): String =
        if (idA <= idB) "${idA}__${idB}" else "${idB}__${idA}"

    /**
     * Traditional solid-wood Chool (tenon) depth allowance per joint end:
     * ~2/3 of receiving mortise member depth, clamped safely so outer wall remains intact.
     */
    fun recommendedMortiseTenonDepthMm(mortiseMemberSizeMm: Double): Double =
        (mortiseMemberSizeMm * (2.0 / 3.0)).coerceIn(12.0, 55.0)
            .coerceAtMost((mortiseMemberSizeMm * 0.80).coerceAtLeast(8.0))

    /**
     * Traditional door/shutter rail Chool allowance entering wider stiles (~2/3 stile width).
     */
    fun recommendedDoorRailChoolMm(stileWidthMm: Double): Double =
        (stileWidthMm * (2.0 / 3.0)).coerceIn(24.0, 58.0)
            .coerceAtMost((stileWidthMm * 0.80).coerceAtLeast(16.0))

    private fun joinPriority(role: PartRole): Int = when (role) {
        PartRole.SLAT -> 8
        PartRole.APRON_RAIL,
        PartRole.STRETCHER_RAIL,
        PartRole.DOOR_RAIL,
        PartRole.ARMREST -> 10
        PartRole.BACKREST -> 14
        PartRole.CUSTOM -> 18

        PartRole.SHELF,
        PartRole.TOP,
        PartRole.BOTTOM,
        PartRole.PLINTH -> 20

        PartRole.CHOWKHAT_JAMB,
        PartRole.WINDOW_SHUTTER -> 25

        PartRole.PARTITION -> 30

        PartRole.SIDE -> 40
        PartRole.HEADBOARD,
        PartRole.FOOTBOARD -> 45
        PartRole.DOOR_STILE,
        PartRole.CHOWKHAT_HEAD,
        PartRole.TABLE_TOP,
        PartRole.COUNTERTOP,
        PartRole.SEAT,
        PartRole.LEG -> 55
        else -> 99
    }

    /**
     * Backward-compatible convenience wrapper returning only computed joints.
     * Supports MANUAL mode for ALL designs (not just Custom), defaulting to AUTO_SMART.
     */
    fun extractFrameJoints(
        design: DesignModel,
        connectMode: JoineryConnectMode = JoineryConnectMode.AUTO_SMART,
        defaultJointType: JointType? = null,
        contactToleranceMm: Double = DEFAULT_CONTACT_TOLERANCE_MM
    ): List<FrameChoolJoint> =
        extractJoineryResult(
            design = design,
            connectMode = connectMode,
            defaultJointType = defaultJointType,
            contactToleranceMm = contactToleranceMm
        ).joints

    /**
     * Full joinery extraction returning joints, skipped non-cardinal parts + reasons,
     * and geometric/strength/tolerance warnings for UI display.
     */
    fun extractJoineryResult(
        design: DesignModel,
        connectMode: JoineryConnectMode = JoineryConnectMode.AUTO_SMART,
        defaultJointType: JointType? = null,
        contactToleranceMm: Double = DEFAULT_CONTACT_TOLERANCE_MM
    ): JointExtractionResult {
        val isCustom = design.spec is ProductSpec.CustomSpec
        return extractJoineryResultFromParts(
            parts = design.parts,
            assignments = design.choolJointAssignments,
            connectMode = connectMode,
            allowEqualSolidWood = isCustom,
            defaultJointType = defaultJointType,
            contactToleranceMm = contactToleranceMm
        )
    }

    fun extractJointsFromParts(
        parts: List<WoodPart>,
        assignments: List<ChoolJointAssignment> = emptyList(),
        connectMode: JoineryConnectMode = JoineryConnectMode.AUTO_SMART,
        allowEqualSolidWood: Boolean = true,
        defaultJointType: JointType? = null,
        contactToleranceMm: Double = DEFAULT_CONTACT_TOLERANCE_MM
    ): List<FrameChoolJoint> =
        extractJoineryResultFromParts(
            parts = parts,
            assignments = assignments,
            connectMode = connectMode,
            allowEqualSolidWood = allowEqualSolidWood,
            defaultJointType = defaultJointType,
            contactToleranceMm = contactToleranceMm
        ).joints

    fun extractJoineryResultFromParts(
        parts: List<WoodPart>,
        assignments: List<ChoolJointAssignment> = emptyList(),
        connectMode: JoineryConnectMode = JoineryConnectMode.AUTO_SMART,
        allowEqualSolidWood: Boolean = true,
        defaultJointType: JointType? = null,
        contactToleranceMm: Double = DEFAULT_CONTACT_TOLERANCE_MM
    ): JointExtractionResult {
        val tol = contactToleranceMm.coerceIn(0.5, 20.0)
        val (structural, skippedParts, skipWarnings) = buildStructuralAabbsWithReport(parts)
        if (structural.size < 2) {
            return JointExtractionResult(
                joints = emptyList(),
                skippedParts = skippedParts,
                warnings = skipWarnings
            )
        }

        val byId = structural.associateBy { it.part.id }
        val assignmentByPair = HashMap<String, ChoolJointAssignment>(assignments.size)
        assignments.forEach { a ->
            if (a.tenonPartId != a.mortisePartId) {
                assignmentByPair[canonicalPairKey(a.tenonPartId, a.mortisePartId)] = a
            }
        }

        val joints = mutableListOf<FrameChoolJoint>()
        val warnings = mutableListOf<JointWarning>().apply { addAll(skipWarnings) }
        val seenPairs = HashSet<String>()
        val nearMissTol = tol + NEAR_MISS_WARNING_BAND_MM

        for (i in structural.indices) {
            val aRaw = structural[i]
            val aMaxXWithNear = aRaw.maxX + nearMissTol
            for (j in i + 1 until structural.size) {
                val bRaw = structural[j]
                // Sweep-and-prune: structural is sorted by minX
                if (bRaw.minX > aMaxXWithNear) break

                val overlapY = min(aRaw.maxY, bRaw.maxY) - max(aRaw.minY, bRaw.minY)
                if (overlapY < -nearMissTol) continue
                val overlapZ = min(aRaw.maxZ, bRaw.maxZ) - max(aRaw.minZ, bRaw.minZ)
                if (overlapZ < -nearMissTol) continue

                val overlapX = min(aRaw.maxX, bRaw.maxX) - max(aRaw.minX, bRaw.minX)
                val withinTol = overlapX >= -tol && overlapY >= -tol && overlapZ >= -tol

                val canonKey = canonicalPairKey(aRaw.part.id, bRaw.part.id)
                if (canonKey in seenPairs) continue

                if (!withinTol) {
                    // Check if it's a plausible near-miss (positive overlap in 2 axes, small gap in 1 axis)
                    val gapX = if (overlapX < 0) -overlapX else 0.0
                    val gapY = if (overlapY < 0) -overlapY else 0.0
                    val gapZ = if (overlapZ < 0) -overlapZ else 0.0
                    val positiveCount = (if (overlapX >= MIN_OVERLAP_MM) 1 else 0) +
                        (if (overlapY >= MIN_OVERLAP_MM) 1 else 0) +
                        (if (overlapZ >= MIN_OVERLAP_MM) 1 else 0)
                    val maxGap = max(gapX, max(gapY, gapZ))
                    if (positiveCount == 2 && maxGap > tol && maxGap <= nearMissTol) {
                        val decision = chooseAutoTenonAndMortise(
                            aRaw, bRaw, nearMissTol, allowEqualSolidWood, structural
                        )
                        if (decision != null) {
                            warnings += JointWarning(
                                kind = JointWarningKind.GAP_EXCEEDS_TOLERANCE,
                                partId = decision.tenon.part.id,
                                partName = decision.tenon.part.name,
                                secondaryPartId = decision.mortise.part.id,
                                secondaryPartName = decision.mortise.part.name,
                                valueMm = maxGap,
                                thresholdMm = tol,
                                detail = "Gap %.1f mm > %.1f mm tolerance between ${decision.tenon.part.name} and ${decision.mortise.part.name}".format(maxGap, tol)
                            )
                        }
                    }
                    continue
                }

                val explicit = assignmentByPair[canonKey]
                if (explicit != null) {
                    if (explicit.mode == ChoolJointOverrideMode.PLAIN_BUTT ||
                        explicit.resolvedJointType == JointType.BUTT
                    ) {
                        seenPairs += canonKey
                        continue
                    }
                    val tenonBox = byId[explicit.tenonPartId] ?: continue
                    val mortiseBox = byId[explicit.mortisePartId] ?: continue
                    val requested = explicit.resolvedJointType ?: defaultJointType
                    val reason = explicit.selectionReason?.takeIf { it.isNotBlank() }
                        ?: "Manual assignment: ${tenonBox.part.name} → ${mortiseBox.part.name}"
                    val joint = detectJointAlongAxis(
                        tenon = tenonBox,
                        mortise = mortiseBox,
                        overlapX = overlapX,
                        overlapY = overlapY,
                        overlapZ = overlapZ,
                        tol = tol,
                        forceAllowAnyRole = true,
                        requestedType = requested,
                        customTenonDepthMm = explicit.customTenonDepthMm,
                        customTenonWidthMm = explicit.customTenonWidthMm,
                        customTenonThicknessMm = explicit.customTenonThicknessMm,
                        selectionReason = reason,
                        isManualOverride = true
                    )
                    if (joint != null) {
                        val validity = JointRuleEngine.validateJoint(
                            type = joint.jointType,
                            partA = tenonBox.part,
                            partB = mortiseBox.part,
                            contactKind = joint.contactKind,
                            overlapMm = max(joint.tenonWidthMm, joint.tenonThicknessMm),
                            isRightAngleCorner = joint.contactKind == JointContactKind.CORNER_MITER ||
                                joint.contactKind == JointContactKind.END_TO_FACE,
                            isCoplanarEdges = joint.contactKind == JointContactKind.EDGE_TO_EDGE,
                            isCollinearEndToEnd = joint.contactKind == JointContactKind.END_TO_END
                        )
                        if (!validity.isValid) {
                            warnings += JointWarning(
                                kind = JointWarningKind.INVALID_JOINT_GEOMETRY,
                                partId = tenonBox.part.id,
                                partName = tenonBox.part.name,
                                secondaryPartId = mortiseBox.part.id,
                                secondaryPartName = mortiseBox.part.name,
                                detail = validity.reason ?: "Invalid geometry for ${joint.jointType.displayLabel}"
                            )
                        }
                        seenPairs += canonKey
                        joints += joint
                        collectJointStrengthWarnings(joint, mortiseBox, warnings)
                    } else {
                        warnings += JointWarning(
                            kind = JointWarningKind.NO_VALID_AUTO_JOINT,
                            partId = tenonBox.part.id,
                            partName = tenonBox.part.name,
                            secondaryPartId = mortiseBox.part.id,
                            secondaryPartName = mortiseBox.part.name,
                            detail = "No valid geometry for ${requested?.displayLabel ?: "auto"} joint between ${tenonBox.part.name} and ${mortiseBox.part.name}"
                        )
                    }
                    continue
                }

                if (connectMode == JoineryConnectMode.MANUAL) continue

                val decision = chooseAutoTenonAndMortise(
                    aRaw = aRaw,
                    bRaw = bRaw,
                    tol = tol,
                    allowEqualSolidWood = allowEqualSolidWood,
                    allStructural = structural
                ) ?: continue

                // Single source of truth: honor part's own non-Butt jointType when no pair override exists
                val partPreferred = when {
                    defaultJointType != null -> defaultJointType
                    decision.tenon.part.jointType.isSpecified -> decision.tenon.part.jointType
                    else -> null
                }

                val joint = detectJointAlongAxis(
                    tenon = decision.tenon,
                    mortise = decision.mortise,
                    overlapX = overlapX,
                    overlapY = overlapY,
                    overlapZ = overlapZ,
                    tol = tol,
                    requestedType = partPreferred,
                    selectionReason = decision.reason,
                    isManualOverride = false
                )
                if (joint != null) {
                    seenPairs += canonKey
                    joints += joint
                    collectJointStrengthWarnings(joint, decision.mortise, warnings)
                } else {
                    warnings += JointWarning(
                        kind = JointWarningKind.NO_VALID_AUTO_JOINT,
                        partId = decision.tenon.part.id,
                        partName = decision.tenon.part.name,
                        secondaryPartId = decision.mortise.part.id,
                        secondaryPartName = decision.mortise.part.name,
                        detail = "Skipped auto joint between ${decision.tenon.part.name} and ${decision.mortise.part.name}: no valid joint fits thickness/contact geometry"
                    )
                }
            }
        }

        return JointExtractionResult(
            joints = joints,
            skippedParts = skippedParts,
            warnings = warnings
        )
    }

    private fun collectJointStrengthWarnings(
        joint: FrameChoolJoint,
        mortiseBox: PartAabb,
        warnings: MutableList<JointWarning>
    ) {
        val spec = joint.jointType.spec
        if (!spec.isStructuralChool) return
        if (joint.tenonThicknessMm < MIN_STRONG_TENON_THICKNESS_MM &&
            minOf(mortiseBox.lenX, mortiseBox.lenY, mortiseBox.lenZ) >= 12.0
        ) {
            warnings += JointWarning(
                kind = JointWarningKind.TENON_TOO_THIN,
                partId = joint.tenonPartId,
                partName = joint.tenonPartName,
                secondaryPartId = joint.mortisePartId,
                secondaryPartName = joint.mortisePartName,
                valueMm = joint.tenonThicknessMm,
                thresholdMm = MIN_STRONG_TENON_THICKNESS_MM,
                detail = "Weak Chool (%.1f mm < %.0f mm) on ${joint.tenonPartName}".format(
                    joint.tenonThicknessMm,
                    MIN_STRONG_TENON_THICKNESS_MM
                )
            )
        }
        if (joint.jointType != JointType.THROUGH_TENON &&
            joint.jointType != JointType.THROUGH_DOVETAIL &&
            joint.jointType != JointType.HALF_LAP &&
            joint.jointType != JointType.CROSS_LAP &&
            joint.jointType != JointType.BRIDLE &&
            joint.mortiseWallMm > 0.0 &&
            joint.mortiseWallMm < MIN_SAFE_MORTISE_WALL_MM
        ) {
            warnings += JointWarning(
                kind = JointWarningKind.MORTISE_WALL_TOO_THIN,
                partId = joint.mortisePartId,
                partName = joint.mortisePartName,
                secondaryPartId = joint.tenonPartId,
                secondaryPartName = joint.tenonPartName,
                valueMm = joint.mortiseWallMm,
                thresholdMm = MIN_SAFE_MORTISE_WALL_MM,
                detail = "Thin Saal wall (%.1f mm < %.0f mm) in ${joint.mortisePartName}".format(
                    joint.mortiseWallMm,
                    MIN_SAFE_MORTISE_WALL_MM
                )
            )
        }
    }

    /**
     * Computes the shoulder-to-shoulder main body bounds for a structural member so that any
     * carved Mortise-Tenon Chool ends project cleanly from the flat shoulders in 3D & Exploded views.
     */
    fun computeShoulderedBodySpan(
        part: WoodPart,
        joints: List<FrameChoolJoint>
    ): ShoulderedPartSpan {
        val base = FreeDesignEngine.resolveBaseBoxDimsMm(part)
        val tilt = part.tiltRotationDeg
        if (!isCardinalAxisAligned(tilt)) {
            return ShoulderedPartSpan(
                bodyCenterMm = part.positionMm,
                bodySizeMm = Vector3Mm(base.widthX, base.heightY, base.depthZ)
            )
        }
        val untilt = isUntilt(tilt)
        val worldBox = if (untilt) base else FreeDesignEngine.resolveBoundingDimsMm(part)
        var minX = part.positionMm.x - worldBox.widthX * 0.5
        var maxX = part.positionMm.x + worldBox.widthX * 0.5
        var minY = part.positionMm.y - worldBox.heightY * 0.5
        var maxY = part.positionMm.y + worldBox.heightY * 0.5
        var minZ = part.positionMm.z - worldBox.depthZ * 0.5
        var maxZ = part.positionMm.z + worldBox.depthZ * 0.5

        var trimmed = false
        joints.forEach { joint ->
            if (joint.tenonPartId != part.id) return@forEach
            val gKind = joint.jointType.spec.geometryKind
            if (gKind == JointGeometryKind.DADO_GROOVE ||
                gKind == JointGeometryKind.FASTENER_PIN ||
                gKind == JointGeometryKind.BUTT ||
                gKind == JointGeometryKind.MITER ||
                gKind == JointGeometryKind.SCARF ||
                gKind == JointGeometryKind.HARDWARE_BRACKET ||
                gKind == JointGeometryKind.BUTTERFLY_KEY
            ) return@forEach
            val sh = joint.shoulderPlanePosMm
            when (joint.cutAxis) {
                ChoolCutAxis.X -> {
                    if (joint.directionSign > 0f && sh < maxX - 0.2 && sh > minX + 8.0) {
                        maxX = min(maxX, sh)
                        trimmed = true
                    } else if (joint.directionSign < 0f && sh > minX + 0.2 && sh < maxX - 8.0) {
                        minX = max(minX, sh)
                        trimmed = true
                    }
                }
                ChoolCutAxis.Y -> {
                    if (joint.directionSign > 0f && sh < maxY - 0.2 && sh > minY + 8.0) {
                        maxY = min(maxY, sh)
                        trimmed = true
                    } else if (joint.directionSign < 0f && sh > minY + 0.2 && sh < maxY - 8.0) {
                        minY = max(minY, sh)
                        trimmed = true
                    }
                }
                ChoolCutAxis.Z -> {
                    if (joint.directionSign > 0f && sh < maxZ - 0.2 && sh > minZ + 8.0) {
                        maxZ = min(maxZ, sh)
                        trimmed = true
                    } else if (joint.directionSign < 0f && sh > minZ + 0.2 && sh < maxZ - 8.0) {
                        minZ = max(minZ, sh)
                        trimmed = true
                    }
                }
            }
        }

        if (!trimmed) {
            return ShoulderedPartSpan(
                bodyCenterMm = part.positionMm,
                bodySizeMm = Vector3Mm(base.widthX, base.heightY, base.depthZ)
            )
        }

        val worldCenter = Vector3Mm(
            x = (minX + maxX) * 0.5,
            y = (minY + maxY) * 0.5,
            z = (minZ + maxZ) * 0.5
        )
        val worldSize = Vector3Mm(
            x = (maxX - minX).coerceAtLeast(5.0),
            y = (maxY - minY).coerceAtLeast(5.0),
            z = (maxZ - minZ).coerceAtLeast(5.0)
        )
        if (untilt) {
            return ShoulderedPartSpan(bodyCenterMm = worldCenter, bodySizeMm = worldSize)
        }
        val local = worldToPartLocal(
            part = part,
            worldCenterMm = worldCenter,
            worldSizeMm = worldSize,
            worldCutAxis = ChoolCutAxis.X,
            worldDirectionSign = 1f
        )
        return ShoulderedPartSpan(
            bodyCenterMm = Vector3Mm(
                x = part.positionMm.x + local.localOffsetMm.x,
                y = part.positionMm.y + local.localOffsetMm.y,
                z = part.positionMm.z + local.localOffsetMm.z
            ),
            bodySizeMm = local.localSizeMm
        )
    }

    /**
     * Derives the part's real local axes via quaternion helpers and projects every joint's
     * cut axis onto length, width, and thickness axes accurately for 0°, 45°, 90°, and mixed rotations.
     */
    fun computePartBreakdown(
        part: WoodPart,
        joints: List<FrameChoolJoint>
    ): PartDimensionBreakdown {
        val partChools = joints.filter { it.tenonPartId == part.id && it.jointType.spec.isStructuralChool }
        val basis = derivePartWorldAxes(part)

        var choolAlongLength = 0.0
        var choolAlongWidth = 0.0
        var choolAlongThk = 0.0
        partChools.forEach { joint ->
            val jVec = axisUnitVec(joint.cutAxis)
            val dL = absDot(basis.lengthAxis, jVec)
            val dW = absDot(basis.widthAxis, jVec)
            val dT = absDot(basis.thicknessAxis, jVec)
            choolAlongLength += joint.tenonDepthMm * dL
            choolAlongWidth += joint.tenonDepthMm * dW
            choolAlongThk += joint.tenonDepthMm * dT
        }

        val count = partChools.size
        val totalChool = if (choolAlongLength > 0.01) choolAlongLength else partChools.sumOf { it.tenonDepthMm }
        val singleDepth = if (count > 0) totalChool / count else 0.0

        val clearLength = (part.lengthMm - choolAlongLength).coerceAtLeast(1.0)
        val clearWidth = (part.widthMm - choolAlongWidth).coerceAtLeast(1.0)
        val clearHeight = (part.thicknessMm - choolAlongThk).coerceAtLeast(1.0)

        return PartDimensionBreakdown(
            totalLengthMm = part.lengthMm,
            totalChoolLengthMm = totalChool,
            choolEndCount = count,
            singleChoolDepthMm = singleDepth,
            clearLengthMm = clearLength,
            clearWidthMm = clearWidth,
            clearHeightMm = clearHeight,
            lengthAxisDominant = dominantAxis(basis.lengthAxis),
            widthAxisDominant = dominantAxis(basis.widthAxis),
            thicknessAxisDominant = dominantAxis(basis.thicknessAxis)
        )
    }

    /**
     * Produces a human-readable cut-list impact line for preview-before-apply UI.
     * Example: "Front Rail length +42 mm for 2 tenons".
     */
    fun formatCutListImpactLine(
        partName: String,
        jointType: JointType,
        tenonDepthMm: Double,
        endCount: Int
    ): String {
        val spec = jointType.spec
        val totalAdded = (tenonDepthMm * endCount * spec.lengthAllowanceFactor.coerceAtLeast(0.0).let {
            if (spec.isStructuralChool) 1.0 else 0.0
        }).roundToInt()
        return when {
            !spec.isStructuralChool && spec.requiredHardware.isNotEmpty() -> {
                val hw = spec.requiredHardware.first()
                "$partName: cut length unchanged (+${hw.quantityPerJoint * endCount} ${hw.name})"
            }
            totalAdded > 0 -> "$partName length +$totalAdded mm for $endCount ${if (endCount == 1) "tenon" else "tenons"}"
            spec.widthAllowanceFactor > 0.0 -> "$partName width +${(tenonDepthMm * endCount).roundToInt()} mm (${spec.shortCode} tongue)"
            else -> "$partName: cut length unchanged (${spec.displayLabel})"
        }
    }

    /**
     * Groups extracted joints by type with counts, sample parts, and workshop notes
     * for Cutting Optimizer and PDF Quotation summaries.
     */
    fun summarizeJoints(joints: List<FrameChoolJoint>): List<JointSummaryGroup> {
        if (joints.isEmpty()) return emptyList()
        return joints
            .groupBy { it.jointType }
            .entries
            .sortedByDescending { it.value.size }
            .map { (type, list) ->
                val dynamicNote = list.firstOrNull { it.workshopNote.isNotBlank() }?.workshopNote
                    ?: type.spec.workshopNote
                JointSummaryGroup(
                    jointType = type,
                    count = list.size,
                    sampleParts = list
                        .map { "${it.tenonPartName} → ${it.mortisePartName}" }
                        .distinct()
                        .take(3),
                    workshopNote = dynamicNote
                )
            }
    }

    private fun buildStructuralAabbsWithReport(
        parts: List<WoodPart>
    ): Triple<List<PartAabb>, List<SkippedPartInfo>, List<JointWarning>> {
        val aabbs = ArrayList<PartAabb>(parts.size)
        val skipped = mutableListOf<SkippedPartInfo>()
        val warnings = mutableListOf<JointWarning>()

        for (part in parts) {
            if (part.role in excludedRoles || part.materialCategory in excludedCategories) {
                continue
            }
            if (!isCardinalAxisAligned(part.tiltRotationDeg)) {
                val tiltDesc = "rx=${part.tiltRotationDeg.rx.roundToInt()}°, ry=${part.tiltRotationDeg.ry.roundToInt()}°, rz=${part.tiltRotationDeg.rz.roundToInt()}°"
                val reason = "Non-standard tilt ($tiltDesc) — AABB joinery skipped"
                skipped += SkippedPartInfo(part.id, part.name, reason)
                warnings += JointWarning(
                    kind = JointWarningKind.NON_STANDARD_TILT,
                    partId = part.id,
                    partName = part.name,
                    detail = "${part.name}: $reason"
                )
                continue
            }
            val box = FreeDesignEngine.resolveBoundingDimsMm(part)
            aabbs += PartAabb(
                part = part,
                minX = part.positionMm.x - box.widthX * 0.5,
                maxX = part.positionMm.x + box.widthX * 0.5,
                minY = part.positionMm.y - box.heightY * 0.5,
                maxY = part.positionMm.y + box.heightY * 0.5,
                minZ = part.positionMm.z - box.depthZ * 0.5,
                maxZ = part.positionMm.z + box.depthZ * 0.5
            )
        }
        aabbs.sortBy { it.minX }
        return Triple(aabbs, skipped, warnings)
    }

    fun findAttachedJoinCandidates(
        design: DesignModel,
        focusPartId: String? = null,
        contactToleranceMm: Double = DEFAULT_CONTACT_TOLERANCE_MM
    ): List<TouchJoinCandidate> {
        val tol = contactToleranceMm.coerceIn(0.5, 20.0)
        val (structural, _, _) = buildStructuralAabbsWithReport(design.parts)
        if (structural.size < 2) return emptyList()
        val assignmentByPair = HashMap<String, ChoolJointAssignment>(design.choolJointAssignments.size)
        design.choolJointAssignments.forEach { a ->
            if (a.tenonPartId != a.mortisePartId) {
                assignmentByPair[canonicalPairKey(a.tenonPartId, a.mortisePartId)] = a
            }
        }
        val out = mutableListOf<TouchJoinCandidate>()

        fun evaluatePair(aRaw: PartAabb, bRaw: PartAabb) {
            val overlapX = min(aRaw.maxX, bRaw.maxX) - max(aRaw.minX, bRaw.minX)
            if (overlapX < -tol) return
            val overlapY = min(aRaw.maxY, bRaw.maxY) - max(aRaw.minY, bRaw.minY)
            if (overlapY < -tol) return
            val overlapZ = min(aRaw.maxZ, bRaw.maxZ) - max(aRaw.minZ, bRaw.minZ)
            if (overlapZ < -tol) return

            val decision = chooseAutoTenonAndMortise(aRaw, bRaw, tol)
            val suggTenon = decision?.tenon ?: aRaw
            val suggMortise = decision?.mortise ?: bRaw
            val reason = decision?.reason ?: "Touching pair (${aRaw.part.name} & ${bRaw.part.name})"
            val trialJoint = detectJointAlongAxis(
                tenon = suggTenon,
                mortise = suggMortise,
                overlapX = overlapX,
                overlapY = overlapY,
                overlapZ = overlapZ,
                tol = tol,
                forceAllowAnyRole = true,
                selectionReason = reason
            ) ?: detectJointAlongAxis(
                tenon = suggMortise,
                mortise = suggTenon,
                overlapX = overlapX,
                overlapY = overlapY,
                overlapZ = overlapZ,
                tol = tol,
                forceAllowAnyRole = true,
                selectionReason = reason
            ) ?: return

            val canonKey = canonicalPairKey(aRaw.part.id, bRaw.part.id)
            val existing = assignmentByPair[canonKey]
            val involvesSolidWood = aRaw.part.materialCategory == MaterialCategory.SOLID_WOOD ||
                bRaw.part.materialCategory == MaterialCategory.SOLID_WOOD

            out += TouchJoinCandidate(
                partA = suggTenon.part,
                partB = suggMortise.part,
                suggestedTenonPartId = trialJoint.tenonPartId,
                suggestedMortisePartId = trialJoint.mortisePartId,
                existingAssignment = existing,
                contactAxis = trialJoint.cutAxis,
                involvesSolidWood = involvesSolidWood,
                selectionReason = reason,
                suggestedJointType = trialJoint.jointType
            )
        }

        if (focusPartId != null) {
            val focusAabb = structural.firstOrNull { it.part.id == focusPartId } ?: return emptyList()
            for (other in structural) {
                if (other.part.id == focusPartId) continue
                if (other.minX > focusAabb.maxX + tol) break
                if (other.maxX < focusAabb.minX - tol) continue
                evaluatePair(focusAabb, other)
            }
            return out
        }

        for (i in structural.indices) {
            val aRaw = structural[i]
            val aMaxXWithTol = aRaw.maxX + tol
            for (j in i + 1 until structural.size) {
                val bRaw = structural[j]
                if (bRaw.minX > aMaxXWithTol) break
                evaluatePair(aRaw, bRaw)
            }
        }
        return out
    }

    /**
     * Computes default (or previewed) joint geometry for a touching pair.
     */
    fun computeDefaultJointPreview(
        partA: WoodPart,
        partB: WoodPart,
        tenonPartId: String,
        mortisePartId: String,
        requestedType: JointType? = null,
        contactToleranceMm: Double = DEFAULT_CONTACT_TOLERANCE_MM
    ): FrameChoolJoint? {
        val tol = contactToleranceMm.coerceIn(0.5, 20.0)
        val (structural, _, _) = buildStructuralAabbsWithReport(listOf(partA, partB))
        if (structural.size < 2) return null
        val tenon = structural.firstOrNull { it.part.id == tenonPartId } ?: return null
        val mortise = structural.firstOrNull { it.part.id == mortisePartId } ?: return null
        val overlapX = min(tenon.maxX, mortise.maxX) - max(tenon.minX, mortise.minX)
        val overlapY = min(tenon.maxY, mortise.maxY) - max(tenon.minY, mortise.minY)
        val overlapZ = min(tenon.maxZ, mortise.maxZ) - max(tenon.minZ, mortise.minZ)
        return detectJointAlongAxis(
            tenon = tenon,
            mortise = mortise,
            overlapX = overlapX,
            overlapY = overlapY,
            overlapZ = overlapZ,
            tol = tol,
            forceAllowAnyRole = true,
            requestedType = requestedType,
            selectionReason = "Preview: ${tenon.part.name} → ${mortise.part.name}"
        )
    }

    /**
     * Returns safe editable bounds (maxDepthMm, maxWidthMm, maxThicknessMm) for a joint.
     */
    fun computeEditableTenonLimits(
        partA: WoodPart,
        partB: WoodPart,
        tenonPartId: String,
        mortisePartId: String,
        requestedType: JointType? = null,
        contactToleranceMm: Double = DEFAULT_CONTACT_TOLERANCE_MM
    ): Triple<Double, Double, Double> {
        val (structural, _, _) = buildStructuralAabbsWithReport(listOf(partA, partB))
        val tenon = structural.firstOrNull { it.part.id == tenonPartId }
        val mortise = structural.firstOrNull { it.part.id == mortisePartId }
        if (tenon == null || mortise == null) return Triple(120.0, 200.0, 80.0)
        val preview = computeDefaultJointPreview(
            partA, partB, tenonPartId, mortisePartId, requestedType, contactToleranceMm
        ) ?: return Triple(120.0, 200.0, 80.0)
        val ovX = (min(tenon.maxX, mortise.maxX) - max(tenon.minX, mortise.minX)).coerceAtLeast(6.0)
        val ovY = (min(tenon.maxY, mortise.maxY) - max(tenon.minY, mortise.minY)).coerceAtLeast(6.0)
        val ovZ = (min(tenon.maxZ, mortise.maxZ) - max(tenon.minZ, mortise.minZ)).coerceAtLeast(6.0)
        return when (preview.cutAxis) {
            ChoolCutAxis.X -> Triple((mortise.lenX * 0.95).coerceAtLeast(8.0), max(ovY, ovZ), min(ovY, ovZ))
            ChoolCutAxis.Z -> Triple((mortise.lenZ * 0.95).coerceAtLeast(8.0), max(ovX, ovY), min(ovX, ovY))
            ChoolCutAxis.Y -> Triple((mortise.lenY * 0.95).coerceAtLeast(8.0), max(ovX, ovZ), min(ovX, ovZ))
        }
    }

    private fun chooseAutoTenonAndMortise(
        aRaw: PartAabb,
        bRaw: PartAabb,
        tol: Double,
        allowEqualSolidWood: Boolean = true,
        allStructural: List<PartAabb> = emptyList()
    ): AutoDecision? {
        if (aRaw.part.role == PartRole.WINDOW_SHUTTER && bRaw.part.role == PartRole.WINDOW_SHUTTER) {
            val aHoriz = aRaw.lenX > aRaw.lenY * 1.15
            val bHoriz = bRaw.lenX > bRaw.lenY * 1.15
            val aVert = aRaw.lenY > aRaw.lenX * 1.25
            val bVert = bRaw.lenY > bRaw.lenX * 1.25
            return when {
                aHoriz && bVert -> AutoDecision(aRaw, bRaw, "${aRaw.part.name} (rail) gets the Chool into ${bRaw.part.name} (stile)")
                bHoriz && aVert -> AutoDecision(bRaw, aRaw, "${bRaw.part.name} (rail) gets the Chool into ${aRaw.part.name} (stile)")
                else -> null
            }
        }

        val pA = joinPriority(aRaw.part.role)
        val pB = joinPriority(bRaw.part.role)
        if (pA != pB) {
            val (tenon, mortise) = if (pA < pB) aRaw to bRaw else bRaw to aRaw
            if (!isValidStructuralPair(tenon.part, mortise.part)) return null
            val bothSolid = tenon.part.materialCategory == MaterialCategory.SOLID_WOOD &&
                mortise.part.materialCategory == MaterialCategory.SOLID_WOOD
            val reason = if (bothSolid) {
                "${tenon.part.name} gets the Chool (lower structural priority than ${mortise.part.name})"
            } else {
                "${tenon.part.name} fastens into ${mortise.part.name} with nails/screws (sheet board)"
            }
            return AutoDecision(tenon, mortise, reason)
        }

        val bothSolidWood = allowEqualSolidWood &&
            aRaw.part.materialCategory == MaterialCategory.SOLID_WOOD &&
            bRaw.part.materialCategory == MaterialCategory.SOLID_WOOD
        val allowsEqualRole = bothSolidWood ||
            aRaw.part.role == PartRole.CUSTOM ||
            bRaw.part.role == PartRole.CUSTOM ||
            aRaw.part.role == PartRole.PARTITION
        if (!allowsEqualRole) return null

        // Skip corner rail overlaps enclosed inside a shared higher-priority receiving post/leg
        val iMinX = max(aRaw.minX, bRaw.minX)
        val iMaxX = min(aRaw.maxX, bRaw.maxX)
        val iMinY = max(aRaw.minY, bRaw.minY)
        val iMaxY = min(aRaw.maxY, bRaw.maxY)
        val iMinZ = max(aRaw.minZ, bRaw.minZ)
        val iMaxZ = min(aRaw.maxZ, bRaw.maxZ)
        if (iMaxX > iMinX + 2.0 && iMaxY > iMinY + 2.0 && iMaxZ > iMinZ + 2.0) {
            for (post in allStructural) {
                if (post.minX > iMinX + 1.0) break
                if (post.part.id != aRaw.part.id &&
                    post.part.id != bRaw.part.id &&
                    joinPriority(post.part.role) > pA &&
                    post.maxX >= iMaxX - 1.0 &&
                    post.minY <= iMinY + 1.0 && post.maxY >= iMaxY - 1.0 &&
                    post.minZ <= iMinZ + 1.0 && post.maxZ >= iMaxZ - 1.0
                ) {
                    return null
                }
            }
        }

        val decision = resolveEqualPriorityPair(aRaw, bRaw, tol)
        return if (isValidStructuralPair(decision.tenon.part, decision.mortise.part)) decision else null
    }

    /**
     * Deterministic geometric tie-breaker (no random part-ID ordering!):
     * 1. T-joint: receiving face extending further beyond the intersection gets Saal (mortise).
     * 2. Orientation: horizontal member gets Chool into vertical post/stile.
     * 3. Length: shorter member gets Chool into longer member.
     * 4. Cross-section: larger cross-section receives Saal (mortise).
     * 5. Final spatial fallback: lower vertical center receives Saal.
     */
    private fun resolveEqualPriorityPair(
        a: PartAabb,
        b: PartAabb,
        tol: Double
    ): AutoDecision {
        val ovX = min(a.maxX, b.maxX) - max(a.minX, b.minX)
        val ovY = min(a.maxY, b.maxY) - max(a.minY, b.minY)
        val ovZ = min(a.maxZ, b.maxZ) - max(a.minZ, b.minZ)

        val aExtraY = max(0.0, a.maxY - b.maxY) + max(0.0, b.minY - a.minY)
        val bExtraY = max(0.0, b.maxY - a.maxY) + max(0.0, a.minY - b.minY)
        val aExtraX = max(0.0, a.maxX - b.maxX) + max(0.0, b.minX - a.minX)
        val bExtraX = max(0.0, b.maxX - a.maxX) + max(0.0, a.minX - b.minX)
        val aExtraZ = max(0.0, a.maxZ - b.maxZ) + max(0.0, b.minZ - a.minZ)
        val bExtraZ = max(0.0, b.maxZ - a.maxZ) + max(0.0, a.minZ - b.minZ)

        val xContact = ovY >= MIN_OVERLAP_MM && ovZ >= MIN_OVERLAP_MM &&
            (abs(a.maxX - b.minX) <= tol || abs(a.minX - b.maxX) <= tol || (ovX > 0.0 && ovX < min(a.lenX, b.lenX) * 0.9))
        val zContact = ovX >= MIN_OVERLAP_MM && ovY >= MIN_OVERLAP_MM &&
            (abs(a.maxZ - b.minZ) <= tol || abs(a.minZ - b.maxZ) <= tol || (ovZ > 0.0 && ovZ < min(a.lenZ, b.lenZ) * 0.9))
        val yContact = ovX >= MIN_OVERLAP_MM && ovZ >= MIN_OVERLAP_MM &&
            (abs(a.maxY - b.minY) <= tol || abs(a.minY - b.maxY) <= tol || (ovY > 0.0 && ovY < min(a.lenY, b.lenY) * 0.9))

        val scoreBAsMortise = when {
            xContact -> (bExtraY + bExtraZ) - (aExtraY + aExtraZ)
            zContact -> (bExtraX + bExtraY) - (aExtraX + aExtraY)
            yContact -> (bExtraX + bExtraZ) - (aExtraX + aExtraZ)
            else -> 0.0
        }
        if (abs(scoreBAsMortise) > 8.0) {
            val (t, m) = if (scoreBAsMortise > 0.0) a to b else b to a
            return AutoDecision(t, m, "${m.part.name} receives the Saal (continuous face at T-joint)")
        }

        val aVert = a.lenY > max(a.lenX, a.lenZ) * 1.2
        val bVert = b.lenY > max(b.lenX, b.lenZ) * 1.2
        if (aVert != bVert) {
            val (t, m) = if (!aVert) a to b else b to a
            return AutoDecision(t, m, "${t.part.name} (horizontal) gets the Chool into ${m.part.name} (vertical)")
        }

        val aMax = max(a.lenX, max(a.lenY, a.lenZ))
        val bMax = max(b.lenX, max(b.lenY, b.lenZ))
        if (abs(aMax - bMax) > 10.0) {
            val (t, m) = if (aMax < bMax) a to b else b to a
            return AutoDecision(t, m, "${m.part.name} receives the Saal (longer span)")
        }

        val aArea = a.crossSectionArea()
        val bArea = b.crossSectionArea()
        if (abs(aArea - bArea) > 1.0) {
            val (t, m) = if (aArea < bArea) a to b else b to a
            return AutoDecision(t, m, "${m.part.name} receives the Saal (larger cross-section)")
        }

        val (t, m) = if (a.cy >= b.cy) a to b else b to a
        return AutoDecision(t, m, "${m.part.name} receives the Saal (lower supporting member)")
    }

    private fun isValidStructuralPair(tenon: WoodPart, mortise: WoodPart): Boolean {
        if (tenon.role == PartRole.DOOR_RAIL && mortise.role != PartRole.DOOR_STILE) return false
        if (tenon.role == PartRole.WINDOW_SHUTTER && mortise.role != PartRole.WINDOW_SHUTTER) return false
        if (tenon.role == PartRole.SHELF && mortise.role == PartRole.TABLE_TOP) return false
        if (tenon.role == PartRole.PLINTH && mortise.role != PartRole.SIDE) return false
        if (tenon.role == PartRole.SLAT && mortise.role == PartRole.LEG) return false
        if ((tenon.role == PartRole.APRON_RAIL || tenon.role == PartRole.STRETCHER_RAIL) &&
            mortise.role in setOf(PartRole.TABLE_TOP, PartRole.COUNTERTOP, PartRole.SEAT)
        ) {
            return false
        }
        return true
    }

    /**
     * Resolves the joint type with strict material rules:
     * - Solid Wood ↔ Solid Wood → Mortise & Tenon (Chool-Saal) when thick enough.
     * - Sheet ↔ Sheet or Sheet ↔ Solid Wood → Nails / Confirmat / Wood Screws (never Chool-Saal!).
     */
    private fun resolveJointType(
        tenon: WoodPart,
        mortise: WoodPart,
        forceAllowAnyRole: Boolean,
        requestedType: JointType?
    ): JointType? {
        val bothSolidWood = tenon.materialCategory == MaterialCategory.SOLID_WOOD &&
            mortise.materialCategory == MaterialCategory.SOLID_WOOD
        val involvesSheet = tenon.materialCategory == MaterialCategory.SHEET ||
            mortise.materialCategory == MaterialCategory.SHEET
        val minT = minOf(tenon.thicknessMm, mortise.thicknessMm)

        if (requestedType != null) {
            if (requestedType == JointType.BUTT) return null
            // Never place Chool/Tenon/Dovetail joints on sheet panels
            if (involvesSheet && requestedType.spec.requiresSolidWood) {
                return if (minT >= 4.0) JointCatalog.defaultSheetFastener(tenon, mortise) else null
            }
            return requestedType
        }

        return when {
            bothSolidWood -> if (minT >= 10.0) JointType.MORTISE_TENON else null
            involvesSheet && minT >= 4.0 -> JointCatalog.defaultSheetFastener(tenon, mortise)
            forceAllowAnyRole && minT >= 10.0 -> JointType.SCREW_AND_GLUE
            else -> null
        }
    }

    /**
     * Traditional woodworking proportions (no artificial 16 mm / 12 mm hard caps ignoring part size).
     */
    private fun defaultDepthForJoint(
        jointType: JointType,
        mortiseSpan: Double
    ): Double {
        val spec = jointType.spec
        val maxAllowed = (mortiseSpan * spec.maxDepthRatio).coerceAtLeast(min(3.0, mortiseSpan * 0.5))
        return when (spec.geometryKind) {
            JointGeometryKind.DADO_GROOVE -> {
                // 1/3 of board thickness, capped strictly at 1/2 so opposite face stays intact
                val target = mortiseSpan / 3.0
                target.coerceIn(min(2.0, maxAllowed), min(mortiseSpan * 0.50, maxAllowed))
            }
            JointGeometryKind.TENON_MORTISE -> {
                when (jointType) {
                    JointType.THROUGH_TENON, JointType.WEDGED_TENON -> (mortiseSpan + 2.0).coerceAtLeast(10.0)
                    JointType.STUB_TENON -> (mortiseSpan * 0.42).coerceIn(min(8.0, maxAllowed), maxAllowed)
                    else -> (mortiseSpan * (2.0 / 3.0)).coerceIn(min(10.0, maxAllowed), maxAllowed)
                }
            }
            JointGeometryKind.LAP -> {
                (mortiseSpan * spec.defaultDepthRatio).coerceIn(min(8.0, maxAllowed), maxAllowed)
            }
            JointGeometryKind.DOVETAIL,
            JointGeometryKind.FINGER -> {
                (mortiseSpan * spec.defaultDepthRatio).coerceIn(min(8.0, maxAllowed), maxAllowed)
            }
            JointGeometryKind.FASTENER_PIN -> {
                (mortiseSpan * 0.55).coerceIn(min(8.0, maxAllowed), maxAllowed)
            }
            JointGeometryKind.HARDWARE_BRACKET -> {
                (mortiseSpan * 0.45).coerceIn(min(12.0, mortiseSpan), min(40.0, mortiseSpan))
            }
            JointGeometryKind.BUTTERFLY_KEY -> {
                (mortiseSpan * 0.50).coerceIn(min(6.0, mortiseSpan), min(25.0, mortiseSpan))
            }
            JointGeometryKind.SCARF -> {
                (mortiseSpan * spec.defaultDepthRatio).coerceIn(min(16.0, maxAllowed), maxAllowed)
            }
            JointGeometryKind.MITER,
            JointGeometryKind.BUTT -> 0.0
        }
    }

    private fun detectJointAlongAxis(
        tenon: PartAabb,
        mortise: PartAabb,
        overlapX: Double,
        overlapY: Double,
        overlapZ: Double,
        tol: Double,
        forceAllowAnyRole: Boolean = false,
        requestedType: JointType? = null,
        customTenonDepthMm: Double? = null,
        customTenonWidthMm: Double? = null,
        customTenonThicknessMm: Double? = null,
        selectionReason: String = "",
        isManualOverride: Boolean = false
    ): FrameChoolJoint? {
        val jointType = resolveJointType(tenon.part, mortise.part, forceAllowAnyRole, requestedType)
            ?: return null

        val preferY = tenon.lenY >= tenon.lenX && tenon.lenY >= tenon.lenZ
        val preferZ = tenon.lenZ >= tenon.lenX && tenon.lenZ >= tenon.lenY
        val order = when {
            preferY -> arrayOf(ChoolCutAxis.Y, ChoolCutAxis.X, ChoolCutAxis.Z)
            preferZ -> arrayOf(ChoolCutAxis.Z, ChoolCutAxis.X, ChoolCutAxis.Y)
            else -> arrayOf(ChoolCutAxis.X, ChoolCutAxis.Z, ChoolCutAxis.Y)
        }
        val overlaps = mapOf(
            ChoolCutAxis.X to overlapX,
            ChoolCutAxis.Y to overlapY,
            ChoolCutAxis.Z to overlapZ
        )

        for (axis in order) {
            val built = tryAxis(
                axis = axis,
                tenon = tenon,
                mortise = mortise,
                overlaps = overlaps,
                tol = tol,
                jointType = jointType,
                customTenonDepthMm = customTenonDepthMm,
                customTenonWidthMm = customTenonWidthMm,
                customTenonThicknessMm = customTenonThicknessMm,
                selectionReason = selectionReason,
                isManualOverride = isManualOverride
            )
            if (built != null) return built
        }
        return null
    }

    /**
     * Single generic axis-parameterized joint builder replacing the duplicated
     * tryAxisX / tryAxisY / tryAxisZ functions.
     *
     * Maps cross-section dimensions deterministically across every axis:
     * - customTenonWidthMm ALWAYS applies to the LONGER cross-section side.
     * - customTenonThicknessMm ALWAYS applies to the SHORTER cross-section side.
     */
    private fun tryAxis(
        axis: ChoolCutAxis,
        tenon: PartAabb,
        mortise: PartAabb,
        overlaps: Map<ChoolCutAxis, Double>,
        tol: Double,
        jointType: JointType,
        customTenonDepthMm: Double?,
        customTenonWidthMm: Double?,
        customTenonThicknessMm: Double?,
        selectionReason: String,
        isManualOverride: Boolean
    ): FrameChoolJoint? {
        // Two perpendicular cross-section axes ordered consistently
        val (uAxis, vAxis) = when (axis) {
            ChoolCutAxis.X -> ChoolCutAxis.Y to ChoolCutAxis.Z
            ChoolCutAxis.Z -> ChoolCutAxis.X to ChoolCutAxis.Y
            ChoolCutAxis.Y -> ChoolCutAxis.X to ChoolCutAxis.Z
        }
        val ovCut = overlaps[axis] ?: return null
        val ovU = overlaps[uAxis] ?: return null
        val ovV = overlaps[vAxis] ?: return null
        if (ovU < MIN_OVERLAP_MM || ovV < MIN_OVERLAP_MM) return null

        val tenonMin = tenon.min(axis)
        val tenonMax = tenon.max(axis)
        val mortMin = mortise.min(axis)
        val mortMax = mortise.max(axis)
        val mortLen = mortise.len(axis)

        val posGap = abs(tenonMax - mortMin)
        val negGap = abs(tenonMin - mortMax)
        val embeddedPos = tenonMax > mortMin && tenonMin < mortMin && tenonMax <= mortMax + 14.0
        val embeddedNeg = tenonMin < mortMax && tenonMax > mortMax && tenonMin >= mortMin - 14.0
        val containedOverlap = ovCut > 4.0 && ovCut <= mortLen && tenonMin >= mortMin - 1.0 && tenonMax <= mortMax + 1.0

        val spec = jointType.spec
        val maxMortiseDepth = (mortLen * spec.maxDepthRatio).coerceAtLeast(min(4.0, mortLen))
        val templateDepth = defaultDepthForJoint(jointType, mortLen)

        val (sign, shoulderPos, embeddedDepth) = when {
            embeddedPos -> Triple(1f, mortMin, (tenonMax - mortMin).coerceIn(min(4.0, maxMortiseDepth), maxMortiseDepth))
            embeddedNeg -> Triple(-1f, mortMax, (mortMax - tenonMin).coerceIn(min(4.0, maxMortiseDepth), maxMortiseDepth))
            containedOverlap && tenon.center(axis) < mortise.center(axis) -> Triple(1f, mortMin, templateDepth)
            containedOverlap -> Triple(-1f, mortMax, templateDepth)
            posGap <= tol -> Triple(1f, mortMin, null)
            negGap <= tol -> Triple(-1f, mortMax, null)
            else -> return null
        }

        val maxCustomDepth = (mortLen * 0.98).coerceAtLeast(min(4.0, mortLen))
        val rawDepth = customTenonDepthMm?.coerceIn(min(2.0, maxCustomDepth), maxCustomDepth)
            ?: (embeddedDepth ?: templateDepth)
        val depth = if (spec.geometryKind == JointGeometryKind.DADO_GROOVE) {
            rawDepth.coerceAtMost(max(1.5, mortLen * 0.50))
        } else {
            rawDepth.coerceAtLeast(min(2.0, maxCustomDepth))
        }

        // Cross-section centers & spans (u = longer side, v = shorter side for deterministic mapping)
        val uIsLonger = ovU >= ovV
        val longAxis = if (uIsLonger) uAxis else vAxis
        val shortAxis = if (uIsLonger) vAxis else uAxis
        val ovLong = max(ovU, ovV)
        val ovShort = min(ovU, ovV)
        val tenonShortSpan = min(tenon.len(shortAxis), ovShort)

        var cLong = (max(tenon.min(longAxis), mortise.min(longAxis)) + min(tenon.max(longAxis), mortise.max(longAxis))) * 0.5
        var cShort = (max(tenon.min(shortAxis), mortise.min(shortAxis)) + min(tenon.max(shortAxis), mortise.max(shortAxis))) * 0.5

        var sizeLong: Double
        var sizeShort: Double

        when (spec.geometryKind) {
            JointGeometryKind.TENON_MORTISE -> {
                // Traditional Chool rule: width = 2/3 member width, thickness = 1/3 member thickness
                sizeLong = (ovLong * (2.0 / 3.0)).coerceIn(min(10.0, ovLong), ovLong)
                sizeShort = (tenonShortSpan / 3.0).coerceIn(min(4.0, ovShort * 0.8), ovShort)
            }
            JointGeometryKind.LAP -> {
                sizeLong = ovLong
                sizeShort = (ovShort * 0.50).coerceAtLeast(min(6.0, ovShort * 0.5))
                cShort += ovShort * 0.25
            }
            JointGeometryKind.DOVETAIL -> {
                sizeLong = (ovLong * 0.78).coerceIn(min(12.0, ovLong), ovLong)
                sizeShort = (tenonShortSpan * 0.85).coerceIn(min(6.0, ovShort * 0.8), ovShort)
            }
            JointGeometryKind.FINGER -> {
                sizeLong = (ovLong * 0.85).coerceIn(min(8.0, ovLong), ovLong)
                sizeShort = (ovShort * 0.90).coerceIn(min(6.0, ovShort), ovShort)
            }
            JointGeometryKind.DADO_GROOVE -> {
                // Full board width along long cross-section, snug groove thickness across short side
                sizeLong = ovLong
                sizeShort = (ovShort * 0.92).coerceAtLeast(min(3.0, ovShort))
            }
            JointGeometryKind.FASTENER_PIN -> {
                // Visual dowel/biscuit/cam-lock pin cluster footprint
                sizeLong = (ovLong * 0.55).coerceIn(min(8.0, ovLong), ovLong)
                sizeShort = (tenonShortSpan * 0.35).coerceIn(min(4.0, ovShort * 0.8), min(16.0, ovShort))
            }
            JointGeometryKind.MITER -> {
                sizeLong = ovLong
                sizeShort = ovShort
            }
            JointGeometryKind.SCARF -> {
                sizeLong = ovLong
                sizeShort = (ovShort * 0.80).coerceAtLeast(min(8.0, ovShort))
            }
            JointGeometryKind.HARDWARE_BRACKET -> {
                // Visual steel L-bracket / Z-Clip box footprint seated at corner/joint
                sizeLong = (ovLong * 0.45).coerceIn(min(18.0, ovLong), min(50.0, ovLong))
                sizeShort = (tenonShortSpan * 0.80).coerceIn(min(10.0, ovShort), min(40.0, ovShort))
            }
            JointGeometryKind.BUTTERFLY_KEY -> {
                sizeLong = (ovLong * 0.33).coerceIn(min(24.0, ovLong), min(90.0, ovLong))
                sizeShort = (tenonShortSpan * 0.50).coerceIn(min(6.0, ovShort), min(28.0, ovShort))
            }
            JointGeometryKind.BUTT -> return null
        }

        // Deterministic mapping: custom width ALWAYS controls longer side, custom thickness controls shorter side
        if (customTenonWidthMm != null) {
            sizeLong = customTenonWidthMm.coerceIn(min(3.0, ovLong), ovLong)
        }
        if (customTenonThicknessMm != null) {
            sizeShort = customTenonThicknessMm.coerceIn(min(2.0, ovShort), ovShort)
        }

        val cCut = shoulderPos + sign * depth * 0.5
        val center = vectorForAxes(axis, cCut, longAxis, cLong, shortAxis, cShort)
        val size = vectorForAxes(axis, depth, longAxis, sizeLong, shortAxis, sizeShort)

        val axisLetter = axis.name.lowercase()
        val mortiseWall = ((mortLen - depth)).coerceAtLeast(0.0)
        val finalReason = selectionReason.ifBlank {
            "${tenon.part.name} → ${mortise.part.name} (${jointType.displayLabel})"
        }
        val contactKind = JointRuleEngine.classifyContact(
            tenonLenX = tenon.lenX,
            tenonLenY = tenon.lenY,
            tenonLenZ = tenon.lenZ,
            mortLenX = mortise.lenX,
            mortLenY = mortise.lenY,
            mortLenZ = mortise.lenZ,
            cutAxis = axis,
            overlapLongMm = ovLong,
            overlapShortMm = ovShort
        )
        val computedParams = JointRuleEngine.computeProportionParams(
            type = jointType,
            tenonThicknessMm = tenon.part.thicknessMm,
            tenonWidthMm = ovLong,
            mortiseThicknessMm = mortLen,
            contactLengthMm = ovLong
        )
        val note = JointRuleEngine.formatWorkshopNote(jointType, computedParams)
        val hwQty = spec.requiredHardware.sumOf { req ->
            JointRuleEngine.computeHardwareQuantity(
                req = req,
                jointType = jointType,
                contactLengthMm = ovLong,
                tenonThicknessMm = tenon.part.thicknessMm,
                tenonWidthMm = ovLong,
                mortiseThicknessMm = mortLen
            )
        }

        return FrameChoolJoint(
            id = "chool_${axisLetter}_${tenon.part.id}_${mortise.part.id}",
            tenonPartId = tenon.part.id,
            tenonPartName = tenon.part.name,
            mortisePartId = mortise.part.id,
            mortisePartName = mortise.part.name,
            jointType = jointType,
            cutAxis = axis,
            directionSign = sign,
            centerMm = center,
            sizeMm = size,
            shoulderPlanePosMm = shoulderPos,
            tenonDepthMm = depth,
            tenonWidthMm = max(sizeLong, sizeShort),
            tenonThicknessMm = min(sizeLong, sizeShort),
            selectionReason = finalReason,
            mortiseWallMm = mortiseWall,
            isManualOverride = isManualOverride,
            contactKind = contactKind,
            computedParams = computedParams,
            workshopNote = note,
            hardwareQuantity = hwQty
        )
    }

    private fun vectorForAxes(
        a1: ChoolCutAxis, v1: Double,
        a2: ChoolCutAxis, v2: Double,
        a3: ChoolCutAxis, v3: Double
    ): Vector3Mm {
        var x = 0.0
        var y = 0.0
        var z = 0.0
        when (a1) {
            ChoolCutAxis.X -> x = v1
            ChoolCutAxis.Y -> y = v1
            ChoolCutAxis.Z -> z = v1
        }
        when (a2) {
            ChoolCutAxis.X -> x = v2
            ChoolCutAxis.Y -> y = v2
            ChoolCutAxis.Z -> z = v2
        }
        when (a3) {
            ChoolCutAxis.X -> x = v3
            ChoolCutAxis.Y -> y = v3
            ChoolCutAxis.Z -> z = v3
        }
        return Vector3Mm(x, y, z)
    }
}
