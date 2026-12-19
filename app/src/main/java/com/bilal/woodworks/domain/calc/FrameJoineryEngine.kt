package com.bilal.woodworks.domain.calc

import com.bilal.woodworks.domain.model.ChoolJointAssignment
import com.bilal.woodworks.domain.model.ChoolJointOverrideMode
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.JoineryConnectMode
import com.bilal.woodworks.domain.model.JoineryPresetTemplate
import com.bilal.woodworks.domain.model.MaterialCategory
import com.bilal.woodworks.domain.model.PartRole
import com.bilal.woodworks.domain.model.ProductSpec
import com.bilal.woodworks.domain.model.RotationDeg
import com.bilal.woodworks.domain.model.Vector3Mm
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.templates.FreeDesignEngine
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

enum class ChoolJointType {
    MORTISE_TENON, // Solid wood rail/stretcher/stile-rail Chool & Saal
    HALF_LAP,      // Stepped 50% thickness overlapping lap joint
    DOVETAIL,      // Interlocking flared dovetail joint
    DADO_HOUSING   // Sheet/plywood/board groove & tongue Chool (Almari, Rack, Kitchen)
}

enum class ChoolCutAxis {
    X, // Tenon projects along +-X into receiving member
    Y, // Tenon projects along +-Y into receiving member
    Z  // Tenon projects along +-Z into receiving member
}

data class FrameChoolJoint(
    val id: String,
    val tenonPartId: String,
    val tenonPartName: String,
    val mortisePartId: String,
    val mortisePartName: String,
    val jointType: ChoolJointType,
    val cutAxis: ChoolCutAxis,
    val directionSign: Float, // +1f if tenon protrudes in +axis from tenonPart into mortisePart, -1f otherwise
    val centerMm: Vector3Mm,
    val sizeMm: Vector3Mm,
    val shoulderPlanePosMm: Double, // Position along cutAxis where tenon shoulder meets mortise face
    val tenonDepthMm: Double,       // Cutting depth into mortise member
    val tenonWidthMm: Double,       // Span perpendicular to thickness
    val tenonThicknessMm: Double    // Tenon/dado cheek thickness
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
    val clearHeightMm: Double
)

data class TouchJoinCandidate(
    val partA: WoodPart,
    val partB: WoodPart,
    val suggestedTenonPartId: String,
    val suggestedMortisePartId: String,
    val existingAssignment: ChoolJointAssignment?,
    val contactAxis: ChoolCutAxis,
    val involvesSolidWood: Boolean
)

data class LocalJointTransform(
    val localOffsetMm: Vector3Mm,
    val localSizeMm: Vector3Mm,
    val localCutAxis: ChoolCutAxis,
    val localDirectionSign: Float
)

/**
 * Computes structural frame Chool (mortise-tenon & dado housing) joints across all furniture
 * and woodwork products (Tables, Beds, Almari, Shelf Racks, Chairs, Stools, Doors, Windows,
 * Kitchen Cabinets, and Free Design / Scratch Studio).
 */
object FrameJoineryEngine {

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
    }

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

    private const val MIN_OVERLAP_MM = 4.0
    private const val JOINT_CONTACT_TOL_MM = 18.0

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
     * Transforms a world-space joint box (center, size, cut axis, direction sign) into a
     * part's un-tilted local coordinate frame so Filament nodes anchored to rotated parts
     * never suffer double-rotation.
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
     * Standard solid-wood Chool (tenon) depth allowance per joint end based on the receiving
     * mortise member width/thickness, ensuring strong joint penetration (~55%) without piercing
     * the outer face.
     */
    fun recommendedMortiseTenonDepthMm(mortiseMemberSizeMm: Double): Double =
        (mortiseMemberSizeMm * 0.55).coerceIn(14.0, 38.0)

    /**
     * Deeper Chool allowance for tall door/shutter rails entering wider stiles.
     */
    fun recommendedDoorRailChoolMm(stileWidthMm: Double): Double =
        (stileWidthMm * 0.55).coerceIn(24.0, 50.0)

    private fun joinPriority(role: PartRole): Int = when (role) {
        // Slats & rails always carry tenon into stiles/backrest/legs/posts
        PartRole.SLAT -> 8
        PartRole.APRON_RAIL,
        PartRole.STRETCHER_RAIL,
        PartRole.DOOR_RAIL,
        PartRole.ARMREST -> 10
        PartRole.BACKREST -> 14
        PartRole.CUSTOM -> 18

        // Shelves and top/bottom carcass boards enter sides, partitions & legs
        PartRole.SHELF,
        PartRole.TOP,
        PartRole.BOTTOM,
        PartRole.PLINTH -> 20

        // Jambs / shutters / mullions enter heads, sills & stiles
        PartRole.CHOWKHAT_JAMB,
        PartRole.WINDOW_SHUTTER -> 25

        // Partitions / dividers enter top, bottom, head & sill boards
        PartRole.PARTITION -> 30

        // Receiving sides, headboards, footboards, stiles, heads, seats, legs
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

    fun extractFrameJoints(
        design: DesignModel,
        connectMode: JoineryConnectMode = JoineryConnectMode.AUTO_SMART,
        defaultTemplate: JoineryPresetTemplate = JoineryPresetTemplate.AUTO_SMART
    ): List<FrameChoolJoint> {
        val isCustom = design.spec is ProductSpec.CustomSpec
        val effectiveMode = if (isCustom) {
            connectMode
        } else {
            JoineryConnectMode.AUTO_SMART
        }
        return extractJointsFromParts(
            parts = design.parts,
            assignments = design.choolJointAssignments,
            connectMode = effectiveMode,
            allowEqualSolidWood = isCustom,
            defaultTemplate = defaultTemplate
        )
    }

    /**
     * Computes the shoulder-to-shoulder main body bounds for a structural member so that any
     * carved Mortise-Tenon Chool ends project cleanly from the flat shoulders in 3D & Exploded views
     * instead of burying the tenon inside an un-carved full-length block.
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
            if (joint.tenonPartId != part.id || joint.jointType == ChoolJointType.DADO_HOUSING) return@forEach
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
     * Returns an inspection breakdown for a WoodPart:
     * - totalLengthMm: full cut length (including Chool tenons)
     * - totalChoolLengthMm / choolEndCount / singleChoolDepthMm: Chool tenon lengths
     * - clearLengthMm / clearWidthMm / clearHeightMm: body dimensions excluding Chool along cut axes
     */
    fun computePartBreakdown(
        part: WoodPart,
        joints: List<FrameChoolJoint>
    ): PartDimensionBreakdown {
        val partChools = joints.filter { it.tenonPartId == part.id }
        val rx90 = abs(part.rotationDeg.rx - 90.0) < 1.0
        val ry90 = abs(part.rotationDeg.ry - 90.0) < 1.0
        val rz90 = abs(part.rotationDeg.rz - 90.0) < 1.0

        val baseLengthAxis = when {
            (rx90 && ry90) || (ry90 && rz90) -> ChoolCutAxis.Z
            ry90 || rz90 -> ChoolCutAxis.Y
            else -> ChoolCutAxis.X
        }
        val baseWidthAxis = when {
            (rx90 && ry90) || rz90 -> ChoolCutAxis.X
            ry90 -> ChoolCutAxis.Z
            else -> ChoolCutAxis.Y
        }

        fun mapAxisByTilt(axis: ChoolCutAxis): ChoolCutAxis {
            val tilt = part.tiltRotationDeg
            if (isUntilt(tilt)) return axis
            val q = FreeDesignEngine.eulerDegToQuat(tilt.rx, tilt.ry, tilt.rz)
            val v = when (axis) {
                ChoolCutAxis.X -> FreeDesignEngine.rotateVecByQuat(q, 1.0, 0.0, 0.0)
                ChoolCutAxis.Y -> FreeDesignEngine.rotateVecByQuat(q, 0.0, 1.0, 0.0)
                ChoolCutAxis.Z -> FreeDesignEngine.rotateVecByQuat(q, 0.0, 0.0, 1.0)
            }
            return when {
                abs(v.x) >= abs(v.y) && abs(v.x) >= abs(v.z) -> ChoolCutAxis.X
                abs(v.y) >= abs(v.z) -> ChoolCutAxis.Y
                else -> ChoolCutAxis.Z
            }
        }

        val lengthAxis = mapAxisByTilt(baseLengthAxis)
        val widthAxis = mapAxisByTilt(baseWidthAxis)

        var choolAlongLength = 0.0
        var choolAlongWidth = 0.0
        var choolAlongThk = 0.0
        partChools.forEach { joint ->
            when (joint.cutAxis) {
                lengthAxis -> choolAlongLength += joint.tenonDepthMm
                widthAxis -> choolAlongWidth += joint.tenonDepthMm
                else -> choolAlongThk += joint.tenonDepthMm
            }
        }

        val totalChool = partChools.sumOf { it.tenonDepthMm }
        val count = partChools.size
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
            clearHeightMm = clearHeight
        )
    }

    private fun buildStructuralAabbs(parts: List<WoodPart>): List<PartAabb> =
        parts
            .filter {
                isCardinalAxisAligned(it.tiltRotationDeg) &&
                    it.role !in excludedRoles &&
                    it.materialCategory !in setOf(MaterialCategory.GLASS, MaterialCategory.MIRROR, MaterialCategory.HARDWARE, MaterialCategory.JALI)
            }
            .map { part ->
                val box = FreeDesignEngine.resolveBoundingDimsMm(part)
                PartAabb(
                    part = part,
                    minX = part.positionMm.x - box.widthX * 0.5,
                    maxX = part.positionMm.x + box.widthX * 0.5,
                    minY = part.positionMm.y - box.heightY * 0.5,
                    maxY = part.positionMm.y + box.heightY * 0.5,
                    minZ = part.positionMm.z - box.depthZ * 0.5,
                    maxZ = part.positionMm.z + box.depthZ * 0.5
                )
            }
            .sortedBy { it.minX }

    fun extractJointsFromParts(
        parts: List<WoodPart>,
        assignments: List<ChoolJointAssignment> = emptyList(),
        connectMode: JoineryConnectMode = JoineryConnectMode.AUTO_SMART,
        allowEqualSolidWood: Boolean = true,
        defaultTemplate: JoineryPresetTemplate = JoineryPresetTemplate.AUTO_SMART
    ): List<FrameChoolJoint> {
        val structural = buildStructuralAabbs(parts)
        if (structural.size < 2) return emptyList()
        val byId = structural.associateBy { it.part.id }
        val assignmentByPair = HashMap<String, ChoolJointAssignment>(assignments.size)
        assignments.forEach { a ->
            if (a.tenonPartId != a.mortisePartId) {
                assignmentByPair[canonicalPairKey(a.tenonPartId, a.mortisePartId)] = a
            }
        }

        val joints = mutableListOf<FrameChoolJoint>()
        val seenPairs = HashSet<String>()
        val tol = JOINT_CONTACT_TOL_MM

        for (i in structural.indices) {
            val aRaw = structural[i]
            val aMaxXWithTol = aRaw.maxX + tol
            for (j in i + 1 until structural.size) {
                val bRaw = structural[j]
                // Sweep-and-prune: structural is sorted by minX, so no later part can touch aRaw
                if (bRaw.minX > aMaxXWithTol) break

                val overlapY = min(aRaw.maxY, bRaw.maxY) - max(aRaw.minY, bRaw.minY)
                if (overlapY < -tol) continue
                val overlapZ = min(aRaw.maxZ, bRaw.maxZ) - max(aRaw.minZ, bRaw.minZ)
                if (overlapZ < -tol) continue

                val canonKey = canonicalPairKey(aRaw.part.id, bRaw.part.id)
                if (canonKey in seenPairs) continue

                val explicit = assignmentByPair[canonKey]
                if (explicit != null) {
                    if (explicit.mode == ChoolJointOverrideMode.PLAIN_BUTT) {
                        seenPairs += canonKey
                        continue
                    }
                    val tenonBox = byId[explicit.tenonPartId] ?: continue
                    val mortiseBox = byId[explicit.mortisePartId] ?: continue
                    val overlapX = min(tenonBox.maxX, mortiseBox.maxX) - max(tenonBox.minX, mortiseBox.minX)
                    val effectiveTemplate = if (explicit.template != JoineryPresetTemplate.AUTO_SMART) {
                        explicit.template
                    } else {
                        defaultTemplate
                    }
                    val joint = detectJointAlongAxis(
                        tenon = tenonBox,
                        mortise = mortiseBox,
                        overlapX = overlapX,
                        overlapY = overlapY,
                        overlapZ = overlapZ,
                        tol = tol,
                        forceAllowAnyRole = true,
                        requestedTemplate = effectiveTemplate,
                        customTenonDepthMm = explicit.customTenonDepthMm,
                        customTenonWidthMm = explicit.customTenonWidthMm,
                        customTenonThicknessMm = explicit.customTenonThicknessMm
                    )
                    if (joint != null) {
                        seenPairs += canonKey
                        joints += joint
                    }
                    continue
                }

                if (connectMode == JoineryConnectMode.MANUAL) continue

                val (tenonBox, mortiseBox) = chooseAutoTenonAndMortise(
                    aRaw = aRaw,
                    bRaw = bRaw,
                    tol = tol,
                    allowEqualSolidWood = allowEqualSolidWood,
                    allStructural = structural
                ) ?: continue
                val overlapX = min(tenonBox.maxX, mortiseBox.maxX) - max(tenonBox.minX, mortiseBox.minX)

                val joint = detectJointAlongAxis(
                    tenon = tenonBox,
                    mortise = mortiseBox,
                    overlapX = overlapX,
                    overlapY = overlapY,
                    overlapZ = overlapZ,
                    tol = tol,
                    requestedTemplate = defaultTemplate
                )
                if (joint != null) {
                    seenPairs += canonKey
                    joints += joint
                }
            }
        }
        return joints
    }

    /**
     * Finds structural wood/board pairs currently touching or overlapping along X/Y/Z
     * so the UI can show an Attach Chool vs Hole dialog or Joinery Inspector controls.
     */
    fun findAttachedJoinCandidates(
        design: DesignModel,
        focusPartId: String? = null
    ): List<TouchJoinCandidate> {
        val structural = buildStructuralAabbs(design.parts)
        if (structural.size < 2) return emptyList()
        val assignmentByPair = HashMap<String, ChoolJointAssignment>(design.choolJointAssignments.size)
        design.choolJointAssignments.forEach { a ->
            if (a.tenonPartId != a.mortisePartId) {
                assignmentByPair[canonicalPairKey(a.tenonPartId, a.mortisePartId)] = a
            }
        }
        val tol = JOINT_CONTACT_TOL_MM
        val out = mutableListOf<TouchJoinCandidate>()

        fun evaluatePair(aRaw: PartAabb, bRaw: PartAabb) {
            val overlapX = min(aRaw.maxX, bRaw.maxX) - max(aRaw.minX, bRaw.minX)
            if (overlapX < -tol) return
            val overlapY = min(aRaw.maxY, bRaw.maxY) - max(aRaw.minY, bRaw.minY)
            if (overlapY < -tol) return
            val overlapZ = min(aRaw.maxZ, bRaw.maxZ) - max(aRaw.minZ, bRaw.minZ)
            if (overlapZ < -tol) return

            val autoPair = chooseAutoTenonAndMortise(aRaw, bRaw, tol)
            val (suggTenon, suggMortise) = autoPair ?: (aRaw to bRaw)
            val trialJoint = detectJointAlongAxis(
                tenon = suggTenon,
                mortise = suggMortise,
                overlapX = overlapX,
                overlapY = overlapY,
                overlapZ = overlapZ,
                tol = tol,
                forceAllowAnyRole = true
            ) ?: detectJointAlongAxis(
                tenon = suggMortise,
                mortise = suggTenon,
                overlapX = overlapX,
                overlapY = overlapY,
                overlapZ = overlapZ,
                tol = tol,
                forceAllowAnyRole = true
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
                involvesSolidWood = involvesSolidWood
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
     * Computes the default (un-customized) joint geometry and max allowable bounds
     * for a touching pair so the Smart Connect setup dialog can pre-fill realistic dimensions.
     */
    fun computeDefaultJointPreview(
        partA: WoodPart,
        partB: WoodPart,
        tenonPartId: String,
        mortisePartId: String,
        template: JoineryPresetTemplate = JoineryPresetTemplate.AUTO_SMART
    ): FrameChoolJoint? {
        val structural = buildStructuralAabbs(listOf(partA, partB))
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
            tol = JOINT_CONTACT_TOL_MM,
            forceAllowAnyRole = true,
            requestedTemplate = template
        )
    }

    /**
     * Returns safe editable bounds (maxDepthMm, maxWidthMm, maxThicknessMm) for a tenon joint.
     */
    fun computeEditableTenonLimits(
        partA: WoodPart,
        partB: WoodPart,
        tenonPartId: String,
        mortisePartId: String,
        template: JoineryPresetTemplate = JoineryPresetTemplate.AUTO_SMART
    ): Triple<Double, Double, Double> {
        val structural = buildStructuralAabbs(listOf(partA, partB))
        val tenon = structural.firstOrNull { it.part.id == tenonPartId }
        val mortise = structural.firstOrNull { it.part.id == mortisePartId }
        if (tenon == null || mortise == null) return Triple(120.0, 200.0, 80.0)
        val preview = computeDefaultJointPreview(partA, partB, tenonPartId, mortisePartId, template)
            ?: return Triple(120.0, 200.0, 80.0)
        val ovX = (min(tenon.maxX, mortise.maxX) - max(tenon.minX, mortise.minX)).coerceAtLeast(6.0)
        val ovY = (min(tenon.maxY, mortise.maxY) - max(tenon.minY, mortise.minY)).coerceAtLeast(6.0)
        val ovZ = (min(tenon.maxZ, mortise.maxZ) - max(tenon.minZ, mortise.minZ)).coerceAtLeast(6.0)
        return when (preview.cutAxis) {
            ChoolCutAxis.X -> Triple(
                (mortise.lenX * 0.95).coerceAtLeast(8.0),
                max(ovY, ovZ),
                min(ovY, ovZ)
            )
            ChoolCutAxis.Z -> Triple(
                (mortise.lenZ * 0.95).coerceAtLeast(8.0),
                max(ovX, ovY),
                min(ovX, ovY)
            )
            ChoolCutAxis.Y -> Triple(
                (mortise.lenY * 0.95).coerceAtLeast(8.0),
                max(ovX, ovZ),
                min(ovX, ovZ)
            )
        }
    }

    private fun chooseAutoTenonAndMortise(
        aRaw: PartAabb,
        bRaw: PartAabb,
        tol: Double,
        allowEqualSolidWood: Boolean = true,
        allStructural: List<PartAabb> = emptyList()
    ): Pair<PartAabb, PartAabb>? {
        if (aRaw.part.role == PartRole.WINDOW_SHUTTER && bRaw.part.role == PartRole.WINDOW_SHUTTER) {
            val aHoriz = aRaw.lenX > aRaw.lenY * 1.15
            val bHoriz = bRaw.lenX > bRaw.lenY * 1.15
            val aVert = aRaw.lenY > aRaw.lenX * 1.25
            val bVert = bRaw.lenY > bRaw.lenX * 1.25
            return when {
                aHoriz && bVert -> aRaw to bRaw
                bHoriz && aVert -> bRaw to aRaw
                else -> null
            }
        }

        val pA = joinPriority(aRaw.part.role)
        val pB = joinPriority(bRaw.part.role)
        if (pA != pB) {
            val candidate = if (pA < pB) aRaw to bRaw else bRaw to aRaw
            return if (isValidStructuralPair(candidate.first.part, candidate.second.part)) candidate else null
        }

        // Equal role priority: allow solid-wood/custom structural members (e.g. two LENGTH_TIMBER or two POST_LEG parts)
        val bothSolidWood = allowEqualSolidWood &&
            aRaw.part.materialCategory == MaterialCategory.SOLID_WOOD &&
            bRaw.part.materialCategory == MaterialCategory.SOLID_WOOD
        val allowsEqualRole = bothSolidWood ||
            aRaw.part.role == PartRole.CUSTOM ||
            bRaw.part.role == PartRole.CUSTOM ||
            aRaw.part.role == PartRole.PARTITION
        if (!allowsEqualRole) return null

        // Skip corner rail overlaps that both terminate inside a shared higher-priority receiving post/leg
        val iMinX = max(aRaw.minX, bRaw.minX)
        val iMaxX = min(aRaw.maxX, bRaw.maxX)
        val iMinY = max(aRaw.minY, bRaw.minY)
        val iMaxY = min(aRaw.maxY, bRaw.maxY)
        val iMinZ = max(aRaw.minZ, bRaw.minZ)
        val iMaxZ = min(aRaw.maxZ, bRaw.maxZ)
        if (iMaxX > iMinX + 2.0 && iMaxY > iMinY + 2.0 && iMaxZ > iMinZ + 2.0) {
            var enclosedByReceiver = false
            for (post in allStructural) {
                if (post.minX > iMinX + 1.0) break
                if (post.part.id != aRaw.part.id &&
                    post.part.id != bRaw.part.id &&
                    joinPriority(post.part.role) > pA &&
                    post.maxX >= iMaxX - 1.0 &&
                    post.minY <= iMinY + 1.0 && post.maxY >= iMaxY - 1.0 &&
                    post.minZ <= iMinZ + 1.0 && post.maxZ >= iMaxZ - 1.0
                ) {
                    enclosedByReceiver = true
                    break
                }
            }
            if (enclosedByReceiver) return null
        }

        val ordered = resolveEqualPriorityPair(aRaw, bRaw, tol)
        return if (isValidStructuralPair(ordered.first.part, ordered.second.part)) ordered else null
    }

    private fun resolveEqualPriorityPair(
        a: PartAabb,
        b: PartAabb,
        tol: Double
    ): Pair<PartAabb, PartAabb> {
        val ovX = min(a.maxX, b.maxX) - max(a.minX, b.minX)
        val ovY = min(a.maxY, b.maxY) - max(a.minY, b.minY)
        val ovZ = min(a.maxZ, b.maxZ) - max(a.minZ, b.minZ)

        // Check T-joint perpendicular span: the piece whose side face receives the other's end extends further
        val aExtraY = max(0.0, (a.maxY - b.maxY)) + max(0.0, (b.minY - a.minY))
        val bExtraY = max(0.0, (b.maxY - a.maxY)) + max(0.0, (a.minY - b.minY))
        val aExtraX = max(0.0, (a.maxX - b.maxX)) + max(0.0, (b.minX - a.minX))
        val bExtraX = max(0.0, (b.maxX - a.maxX)) + max(0.0, (a.minX - b.minX))
        val aExtraZ = max(0.0, (a.maxZ - b.maxZ)) + max(0.0, (b.minZ - a.minZ))
        val bExtraZ = max(0.0, (b.maxZ - a.maxZ)) + max(0.0, (a.minZ - b.minZ))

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
            return if (scoreBAsMortise > 0.0) a to b else b to a
        }

        // Standard carpentry priority on equal roles: horizontal beam/rail gets Chool into vertical post/stile
        val aVert = a.lenY > max(a.lenX, a.lenZ) * 1.2
        val bVert = b.lenY > max(b.lenX, b.lenZ) * 1.2
        if (aVert != bVert) {
            return if (!aVert) a to b else b to a
        }

        val aMax = max(a.lenX, max(a.lenY, a.lenZ))
        val bMax = max(b.lenX, max(b.lenY, b.lenZ))
        if (abs(aMax - bMax) > 10.0) {
            return if (aMax < bMax) a to b else b to a
        }
        return if (a.part.id <= b.part.id) a to b else b to a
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

    private fun resolveJointType(
        tenon: WoodPart,
        mortise: WoodPart,
        forceAllowAnyRole: Boolean,
        requestedTemplate: JoineryPresetTemplate
    ): ChoolJointType = when (requestedTemplate) {
        JoineryPresetTemplate.MORTISE_TENON -> ChoolJointType.MORTISE_TENON
        JoineryPresetTemplate.HALF_LAP -> ChoolJointType.HALF_LAP
        JoineryPresetTemplate.DOVETAIL -> ChoolJointType.DOVETAIL
        JoineryPresetTemplate.DADO_HOUSING -> ChoolJointType.DADO_HOUSING
        JoineryPresetTemplate.AUTO_SMART -> {
            val bothSolidWood = tenon.materialCategory == MaterialCategory.SOLID_WOOD &&
                mortise.materialCategory == MaterialCategory.SOLID_WOOD
            val isSolidWood = tenon.materialCategory == MaterialCategory.SOLID_WOOD ||
                mortise.materialCategory == MaterialCategory.SOLID_WOOD
            if (bothSolidWood || (isSolidWood &&
                    tenon.role !in setOf(PartRole.TOP, PartRole.BOTTOM, PartRole.SHELF, PartRole.PLINTH) &&
                    (forceAllowAnyRole || mortise.role != PartRole.APRON_RAIL))
            ) {
                ChoolJointType.MORTISE_TENON
            } else {
                ChoolJointType.DADO_HOUSING
            }
        }
    }

    private fun defaultDepthForJoint(
        jointType: ChoolJointType,
        mortiseSpan: Double,
        maxDepth: Double,
        isVerticalY: Boolean = false
    ): Double = when (jointType) {
        ChoolJointType.MORTISE_TENON -> if (isVerticalY) {
            (mortiseSpan * 0.52).coerceIn(12.0, 35.0).coerceAtMost(maxDepth)
        } else {
            recommendedMortiseTenonDepthMm(mortiseSpan).coerceAtMost(maxDepth)
        }
        ChoolJointType.HALF_LAP -> (mortiseSpan * 0.85).coerceIn(12.0, 65.0).coerceAtMost(maxDepth)
        ChoolJointType.DOVETAIL -> (mortiseSpan * 0.72).coerceIn(14.0, 42.0).coerceAtMost(maxDepth)
        ChoolJointType.DADO_HOUSING -> (mortiseSpan * 0.45).coerceIn(min(6.0, maxDepth), 12.0).coerceAtMost(maxDepth)
    }

    private fun detectJointAlongAxis(
        tenon: PartAabb,
        mortise: PartAabb,
        overlapX: Double,
        overlapY: Double,
        overlapZ: Double,
        tol: Double,
        forceAllowAnyRole: Boolean = false,
        requestedTemplate: JoineryPresetTemplate = JoineryPresetTemplate.AUTO_SMART,
        customTenonDepthMm: Double? = null,
        customTenonWidthMm: Double? = null,
        customTenonThicknessMm: Double? = null
    ): FrameChoolJoint? {
        val jointType = resolveJointType(tenon.part, mortise.part, forceAllowAnyRole, requestedTemplate)

        // Helper for end-to-face contact on X
        fun tryAxisX(): FrameChoolJoint? {
            if (overlapY < MIN_OVERLAP_MM || overlapZ < MIN_OVERLAP_MM) return null
            val rightToLeftGap = abs(tenon.maxX - mortise.minX)
            val leftToRightGap = abs(tenon.minX - mortise.maxX)
            val embeddedRight = tenon.maxX > mortise.minX && tenon.minX < mortise.minX && tenon.maxX <= mortise.maxX + 14.0
            val embeddedLeft = tenon.minX < mortise.maxX && tenon.maxX > mortise.maxX && tenon.minX >= mortise.minX - 14.0
            val containedOverlap = overlapX > 4.0 && overlapX <= mortise.lenX && tenon.minX >= mortise.minX - 1.0 && tenon.maxX <= mortise.maxX + 1.0

            val maxMortiseDepth = (mortise.lenX * if (jointType == ChoolJointType.HALF_LAP) 0.90 else 0.80).coerceAtLeast(8.0)
            val templateDepth = defaultDepthForJoint(jointType, mortise.lenX, maxMortiseDepth)
            val (sign, shoulderX, embeddedDepth) = when {
                embeddedRight -> Triple(1f, mortise.minX, (tenon.maxX - mortise.minX).coerceIn(6.0, maxMortiseDepth))
                embeddedLeft -> Triple(-1f, mortise.maxX, (mortise.maxX - tenon.minX).coerceIn(6.0, maxMortiseDepth))
                containedOverlap && tenon.cx < mortise.cx -> Triple(1f, mortise.minX, templateDepth)
                containedOverlap -> Triple(-1f, mortise.maxX, templateDepth)
                rightToLeftGap <= tol -> Triple(1f, mortise.minX, null)
                leftToRightGap <= tol -> Triple(-1f, mortise.maxX, null)
                else -> return null
            }

            val maxCustomDepth = (mortise.lenX * 0.95).coerceAtLeast(8.0)
            val depth = customTenonDepthMm?.coerceIn(4.0, maxCustomDepth) ?: (embeddedDepth ?: templateDepth)
            var cy = (max(tenon.minY, mortise.minY) + min(tenon.maxY, mortise.maxY)) * 0.5
            var cz = (max(tenon.minZ, mortise.minZ) + min(tenon.maxZ, mortise.maxZ)) * 0.5

            var tenonH: Double
            var tenonT: Double
            when (jointType) {
                ChoolJointType.MORTISE_TENON -> {
                    tenonH = (overlapY * 0.68).coerceIn(min(14.0, overlapY), overlapY)
                    tenonT = (min(tenon.lenZ, overlapZ) * 0.45).coerceIn(min(6.0, overlapZ * 0.8), 16.0)
                }
                ChoolJointType.HALF_LAP -> {
                    if (overlapZ <= overlapY) {
                        tenonH = overlapY
                        tenonT = (overlapZ * 0.50).coerceAtLeast(min(6.0, overlapZ * 0.5))
                        cz += overlapZ * 0.25
                    } else {
                        tenonH = (overlapY * 0.50).coerceAtLeast(min(6.0, overlapY * 0.5))
                        tenonT = overlapZ
                        cy += overlapY * 0.25
                    }
                }
                ChoolJointType.DOVETAIL -> {
                    tenonH = (overlapY * 0.76).coerceIn(min(14.0, overlapY), overlapY)
                    tenonT = (min(tenon.lenZ, overlapZ) * 0.86).coerceIn(min(8.0, overlapZ * 0.8), overlapZ)
                }
                ChoolJointType.DADO_HOUSING -> {
                    tenonH = (overlapY * 0.55).coerceIn(min(6.0, overlapY * 0.8), 12.0)
                    tenonT = (overlapZ * 0.92).coerceAtLeast(min(12.0, overlapZ))
                }
            }
            if (overlapY >= overlapZ) {
                if (customTenonWidthMm != null) tenonH = customTenonWidthMm.coerceIn(4.0, overlapY)
                if (customTenonThicknessMm != null) tenonT = customTenonThicknessMm.coerceIn(3.0, overlapZ)
            } else {
                if (customTenonWidthMm != null) tenonT = customTenonWidthMm.coerceIn(4.0, overlapZ)
                if (customTenonThicknessMm != null) tenonH = customTenonThicknessMm.coerceIn(3.0, overlapY)
            }

            val cx = shoulderX + sign * depth * 0.5
            return FrameChoolJoint(
                id = "chool_x_${tenon.part.id}_${mortise.part.id}",
                tenonPartId = tenon.part.id,
                tenonPartName = tenon.part.name,
                mortisePartId = mortise.part.id,
                mortisePartName = mortise.part.name,
                jointType = jointType,
                cutAxis = ChoolCutAxis.X,
                directionSign = sign,
                centerMm = Vector3Mm(cx, cy, cz),
                sizeMm = Vector3Mm(depth, tenonH, tenonT),
                shoulderPlanePosMm = shoulderX,
                tenonDepthMm = depth,
                tenonWidthMm = max(tenonH, tenonT),
                tenonThicknessMm = min(tenonH, tenonT)
            )
        }

        fun tryAxisZ(): FrameChoolJoint? {
            if (overlapX < MIN_OVERLAP_MM || overlapY < MIN_OVERLAP_MM) return null
            val frontToBackGap = abs(tenon.maxZ - mortise.minZ)
            val backToFrontGap = abs(tenon.minZ - mortise.maxZ)
            val embeddedFront = tenon.maxZ > mortise.minZ && tenon.minZ < mortise.minZ && tenon.maxZ <= mortise.maxZ + 14.0
            val embeddedBack = tenon.minZ < mortise.maxZ && tenon.maxZ > mortise.maxZ && tenon.minZ >= mortise.minZ - 14.0
            val containedOverlap = overlapZ > 4.0 && overlapZ <= mortise.lenZ && tenon.minZ >= mortise.minZ - 1.0 && tenon.maxZ <= mortise.maxZ + 1.0

            val maxMortiseDepth = (mortise.lenZ * if (jointType == ChoolJointType.HALF_LAP) 0.90 else 0.80).coerceAtLeast(8.0)
            val templateDepth = defaultDepthForJoint(jointType, mortise.lenZ, maxMortiseDepth)
            val (sign, shoulderZ, embeddedDepth) = when {
                embeddedFront -> Triple(1f, mortise.minZ, (tenon.maxZ - mortise.minZ).coerceIn(6.0, maxMortiseDepth))
                embeddedBack -> Triple(-1f, mortise.maxZ, (mortise.maxZ - tenon.minZ).coerceIn(6.0, maxMortiseDepth))
                containedOverlap && tenon.cz < mortise.cz -> Triple(1f, mortise.minZ, templateDepth)
                containedOverlap -> Triple(-1f, mortise.maxZ, templateDepth)
                frontToBackGap <= tol -> Triple(1f, mortise.minZ, null)
                backToFrontGap <= tol -> Triple(-1f, mortise.maxZ, null)
                else -> return null
            }

            val maxCustomDepth = (mortise.lenZ * 0.95).coerceAtLeast(8.0)
            val depth = customTenonDepthMm?.coerceIn(4.0, maxCustomDepth) ?: (embeddedDepth ?: templateDepth)
            var cx = (max(tenon.minX, mortise.minX) + min(tenon.maxX, mortise.maxX)) * 0.5
            var cy = (max(tenon.minY, mortise.minY) + min(tenon.maxY, mortise.maxY)) * 0.5

            var tenonW: Double
            var tenonH: Double
            when (jointType) {
                ChoolJointType.HALF_LAP -> {
                    if (overlapX <= overlapY) {
                        tenonW = (overlapX * 0.50).coerceAtLeast(min(6.0, overlapX * 0.5))
                        tenonH = overlapY
                        cx += overlapX * 0.25
                    } else {
                        tenonW = overlapX
                        tenonH = (overlapY * 0.50).coerceAtLeast(min(6.0, overlapY * 0.5))
                        cy += overlapY * 0.25
                    }
                }
                ChoolJointType.DOVETAIL -> {
                    tenonW = (overlapX * 0.86).coerceIn(min(8.0, overlapX * 0.8), overlapX)
                    tenonH = (overlapY * 0.76).coerceIn(min(12.0, overlapY), overlapY)
                }
                else -> {
                    tenonW = (overlapX * 0.45).coerceIn(min(6.0, overlapX * 0.8), 16.0)
                    tenonH = (overlapY * 0.68).coerceIn(min(12.0, overlapY), overlapY)
                }
            }
            if (overlapY >= overlapX) {
                if (customTenonWidthMm != null) tenonH = customTenonWidthMm.coerceIn(4.0, overlapY)
                if (customTenonThicknessMm != null) tenonW = customTenonThicknessMm.coerceIn(3.0, overlapX)
            } else {
                if (customTenonWidthMm != null) tenonW = customTenonWidthMm.coerceIn(4.0, overlapX)
                if (customTenonThicknessMm != null) tenonH = customTenonThicknessMm.coerceIn(3.0, overlapY)
            }
            val cz = shoulderZ + sign * depth * 0.5

            return FrameChoolJoint(
                id = "chool_z_${tenon.part.id}_${mortise.part.id}",
                tenonPartId = tenon.part.id,
                tenonPartName = tenon.part.name,
                mortisePartId = mortise.part.id,
                mortisePartName = mortise.part.name,
                jointType = jointType,
                cutAxis = ChoolCutAxis.Z,
                directionSign = sign,
                centerMm = Vector3Mm(cx, cy, cz),
                sizeMm = Vector3Mm(tenonW, tenonH, depth),
                shoulderPlanePosMm = shoulderZ,
                tenonDepthMm = depth,
                tenonWidthMm = max(tenonW, tenonH),
                tenonThicknessMm = min(tenonW, tenonH)
            )
        }

        fun tryAxisY(): FrameChoolJoint? {
            if (overlapX < MIN_OVERLAP_MM || overlapZ < MIN_OVERLAP_MM) return null
            val topToBottomGap = abs(tenon.maxY - mortise.minY)
            val bottomToTopGap = abs(tenon.minY - mortise.maxY)
            val embeddedTop = tenon.maxY > mortise.minY && tenon.minY < mortise.minY && tenon.maxY <= mortise.maxY + 14.0
            val embeddedBottom = tenon.minY < mortise.maxY && tenon.maxY > mortise.maxY && tenon.minY >= mortise.minY - 14.0
            val containedOverlap = overlapY > 4.0 && overlapY <= mortise.lenY && tenon.minY >= mortise.minY - 1.0 && tenon.maxY <= mortise.maxY + 1.0

            val maxMortiseDepth = (mortise.lenY * if (jointType == ChoolJointType.HALF_LAP) 0.90 else 0.80).coerceAtLeast(8.0)
            val templateDepth = defaultDepthForJoint(jointType, mortise.lenY, maxMortiseDepth, isVerticalY = true)
            val (sign, shoulderY, embeddedDepth) = when {
                embeddedTop -> Triple(1f, mortise.minY, (tenon.maxY - mortise.minY).coerceIn(6.0, maxMortiseDepth))
                embeddedBottom -> Triple(-1f, mortise.maxY, (mortise.maxY - tenon.minY).coerceIn(6.0, maxMortiseDepth))
                containedOverlap && tenon.cy < mortise.cy -> Triple(1f, mortise.minY, templateDepth)
                containedOverlap -> Triple(-1f, mortise.maxY, templateDepth)
                topToBottomGap <= tol -> Triple(1f, mortise.minY, null)
                bottomToTopGap <= tol -> Triple(-1f, mortise.maxY, null)
                else -> return null
            }

            val maxCustomDepth = (mortise.lenY * 0.95).coerceAtLeast(8.0)
            val depth = customTenonDepthMm?.coerceIn(4.0, maxCustomDepth) ?: (embeddedDepth ?: templateDepth)
            var cx = (max(tenon.minX, mortise.minX) + min(tenon.maxX, mortise.maxX)) * 0.5
            var cz = (max(tenon.minZ, mortise.minZ) + min(tenon.maxZ, mortise.maxZ)) * 0.5

            var tx: Double
            var tz: Double
            when (jointType) {
                ChoolJointType.MORTISE_TENON -> {
                    tx = (overlapX * 0.55).coerceIn(min(8.0, overlapX * 0.8), 35.0)
                    tz = (overlapZ * 0.55).coerceIn(min(8.0, overlapZ * 0.8), 35.0)
                }
                ChoolJointType.HALF_LAP -> {
                    if (overlapZ <= overlapX) {
                        tx = overlapX
                        tz = (overlapZ * 0.50).coerceAtLeast(min(6.0, overlapZ * 0.5))
                        cz += overlapZ * 0.25
                    } else {
                        tx = (overlapX * 0.50).coerceAtLeast(min(6.0, overlapX * 0.5))
                        tz = overlapZ
                        cx += overlapX * 0.25
                    }
                }
                ChoolJointType.DOVETAIL -> {
                    tx = (overlapX * 0.76).coerceIn(min(10.0, overlapX * 0.8), overlapX)
                    tz = (overlapZ * 0.76).coerceIn(min(10.0, overlapZ * 0.8), overlapZ)
                }
                ChoolJointType.DADO_HOUSING -> {
                    tx = (overlapX * 0.52).coerceIn(min(6.0, overlapX * 0.8), 12.0)
                    tz = (overlapZ * 0.92).coerceAtLeast(min(12.0, overlapZ))
                }
            }
            if (overlapX >= overlapZ) {
                if (customTenonWidthMm != null) tx = customTenonWidthMm.coerceIn(4.0, overlapX)
                if (customTenonThicknessMm != null) tz = customTenonThicknessMm.coerceIn(3.0, overlapZ)
            } else {
                if (customTenonWidthMm != null) tz = customTenonWidthMm.coerceIn(4.0, overlapZ)
                if (customTenonThicknessMm != null) tx = customTenonThicknessMm.coerceIn(3.0, overlapX)
            }

            val cy = shoulderY + sign * depth * 0.5
            return FrameChoolJoint(
                id = "chool_y_${tenon.part.id}_${mortise.part.id}",
                tenonPartId = tenon.part.id,
                tenonPartName = tenon.part.name,
                mortisePartId = mortise.part.id,
                mortisePartName = mortise.part.name,
                jointType = jointType,
                cutAxis = ChoolCutAxis.Y,
                directionSign = sign,
                centerMm = Vector3Mm(cx, cy, cz),
                sizeMm = Vector3Mm(tx, depth, tz),
                shoulderPlanePosMm = shoulderY,
                tenonDepthMm = depth,
                tenonWidthMm = max(tx, tz),
                tenonThicknessMm = min(tx, tz)
            )
        }

        // Pick primary axis based on dominant tenon elongation
        val preferY = tenon.lenY >= tenon.lenX && tenon.lenY >= tenon.lenZ
        val preferZ = tenon.lenZ >= tenon.lenX && tenon.lenZ >= tenon.lenY
        return when {
            preferY -> tryAxisY() ?: tryAxisX() ?: tryAxisZ()
            preferZ -> tryAxisZ() ?: tryAxisX() ?: tryAxisY()
            else -> tryAxisX() ?: tryAxisZ() ?: tryAxisY()
        }
    }
}
