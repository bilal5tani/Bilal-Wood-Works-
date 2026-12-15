package com.bilal.woodworks.domain.calc

import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.MaterialCategory
import com.bilal.woodworks.domain.model.PartRole
import com.bilal.woodworks.domain.model.Vector3Mm
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.templates.FreeDesignEngine
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

enum class ChoolJointType {
    MORTISE_TENON, // Solid wood rail/stretcher/stile-rail Chool & Saal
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

/**
 * Computes structural frame Chool (mortise-tenon & dado housing) joints across all furniture
 * and woodwork products (Tables, Beds, Almari, Shelf Racks, Chairs, Stools, Doors, Windows,
 * Kitchen Cabinets, and Free Design).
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

    fun extractFrameJoints(design: DesignModel): List<FrameChoolJoint> =
        extractJointsFromParts(design.parts)

    /**
     * Computes the shoulder-to-shoulder main body bounds for a structural member so that any
     * carved Mortise-Tenon Chool ends project cleanly from the flat shoulders in 3D & Exploded views
     * instead of burying the tenon inside an un-carved full-length block.
     */
    fun computeShoulderedBodySpan(
        part: WoodPart,
        joints: List<FrameChoolJoint>
    ): ShoulderedPartSpan {
        val full = FreeDesignEngine.resolveBaseBoxDimsMm(part)
        var minX = part.positionMm.x - full.widthX * 0.5
        var maxX = part.positionMm.x + full.widthX * 0.5
        var minY = part.positionMm.y - full.heightY * 0.5
        var maxY = part.positionMm.y + full.heightY * 0.5
        var minZ = part.positionMm.z - full.depthZ * 0.5
        var maxZ = part.positionMm.z + full.depthZ * 0.5
        val tilt = part.tiltRotationDeg
        if (abs(tilt.rx) > 0.5 || abs(tilt.ry) > 0.5 || abs(tilt.rz) > 0.5) {
            return ShoulderedPartSpan(
                bodyCenterMm = part.positionMm,
                bodySizeMm = Vector3Mm(full.widthX, full.heightY, full.depthZ)
            )
        }

        joints.forEach { joint ->
            if (joint.tenonPartId != part.id || joint.jointType != ChoolJointType.MORTISE_TENON) return@forEach
            val sh = joint.shoulderPlanePosMm
            when (joint.cutAxis) {
                ChoolCutAxis.X -> {
                    if (joint.directionSign > 0f && sh < maxX - 2.0 && sh > minX + 20.0) {
                        maxX = min(maxX, sh)
                    } else if (joint.directionSign < 0f && sh > minX + 2.0 && sh < maxX - 20.0) {
                        minX = max(minX, sh)
                    }
                }
                ChoolCutAxis.Y -> {
                    if (joint.directionSign > 0f && sh < maxY - 2.0 && sh > minY + 20.0) {
                        maxY = min(maxY, sh)
                    } else if (joint.directionSign < 0f && sh > minY + 2.0 && sh < maxY - 20.0) {
                        minY = max(minY, sh)
                    }
                }
                ChoolCutAxis.Z -> {
                    if (joint.directionSign > 0f && sh < maxZ - 2.0 && sh > minZ + 20.0) {
                        maxZ = min(maxZ, sh)
                    } else if (joint.directionSign < 0f && sh > minZ + 2.0 && sh < maxZ - 20.0) {
                        minZ = max(minZ, sh)
                    }
                }
            }
        }

        return ShoulderedPartSpan(
            bodyCenterMm = Vector3Mm(
                x = (minX + maxX) * 0.5,
                y = (minY + maxY) * 0.5,
                z = (minZ + maxZ) * 0.5
            ),
            bodySizeMm = Vector3Mm(
                x = (maxX - minX).coerceAtLeast(5.0),
                y = (maxY - minY).coerceAtLeast(5.0),
                z = (maxZ - minZ).coerceAtLeast(5.0)
            )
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

        val lengthAxis = when {
            (rx90 && ry90) || (ry90 && rz90) -> ChoolCutAxis.Z
            ry90 || rz90 -> ChoolCutAxis.Y
            else -> ChoolCutAxis.X
        }
        val widthAxis = when {
            (rx90 && ry90) || rz90 -> ChoolCutAxis.X
            ry90 -> ChoolCutAxis.Z
            else -> ChoolCutAxis.Y
        }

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

    fun extractJointsFromParts(parts: List<WoodPart>): List<FrameChoolJoint> {
        val structural = parts
            .filter {
                val tilt = it.tiltRotationDeg
                val isAxisAligned = abs(tilt.rx) <= 0.5 && abs(tilt.ry) <= 0.5 && abs(tilt.rz) <= 0.5
                isAxisAligned &&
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

        val joints = mutableListOf<FrameChoolJoint>()
        val seenPairs = HashSet<String>()
        val tol = 18.0 // mm tolerance for shoulder gaps/recesses

        for (i in structural.indices) {
            for (j in i + 1 until structural.size) {
                val aRaw = structural[i]
                val bRaw = structural[j]

                // Handle horizontal shutter rails entering vertical shutter stiles (both share WINDOW_SHUTTER role)
                val (tenonBox, mortiseBox) = if (
                    aRaw.part.role == PartRole.WINDOW_SHUTTER && bRaw.part.role == PartRole.WINDOW_SHUTTER
                ) {
                    val aHoriz = aRaw.lenX > aRaw.lenY * 1.15
                    val bHoriz = bRaw.lenX > bRaw.lenY * 1.15
                    val aVert = aRaw.lenY > aRaw.lenX * 1.25
                    val bVert = bRaw.lenY > bRaw.lenX * 1.25
                    when {
                        aHoriz && bVert -> aRaw to bRaw
                        bHoriz && aVert -> bRaw to aRaw
                        else -> continue
                    }
                } else {
                    val pA = joinPriority(aRaw.part.role)
                    val pB = joinPriority(bRaw.part.role)
                    if (pA == pB && aRaw.part.role != PartRole.CUSTOM) continue
                    if (pA <= pB) aRaw to bRaw else bRaw to aRaw
                }

                val pairKey = "${tenonBox.part.id}__${mortiseBox.part.id}"
                if (pairKey in seenPairs) continue

                if (!isValidStructuralPair(tenonBox.part, mortiseBox.part)) continue

                val overlapX = min(tenonBox.maxX, mortiseBox.maxX) - max(tenonBox.minX, mortiseBox.minX)
                val overlapY = min(tenonBox.maxY, mortiseBox.maxY) - max(tenonBox.minY, mortiseBox.minY)
                val overlapZ = min(tenonBox.maxZ, mortiseBox.maxZ) - max(tenonBox.minZ, mortiseBox.minZ)

                val joint = detectJointAlongAxis(tenonBox, mortiseBox, overlapX, overlapY, overlapZ, tol)
                if (joint != null) {
                    seenPairs += pairKey
                    joints += joint
                }
            }
        }
        return joints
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

    private fun detectJointAlongAxis(
        tenon: PartAabb,
        mortise: PartAabb,
        overlapX: Double,
        overlapY: Double,
        overlapZ: Double,
        tol: Double
    ): FrameChoolJoint? {
        val isSolidWood = tenon.part.materialCategory == MaterialCategory.SOLID_WOOD ||
            mortise.part.materialCategory == MaterialCategory.SOLID_WOOD
        val jointType = if (isSolidWood &&
            tenon.part.role !in setOf(PartRole.TOP, PartRole.BOTTOM, PartRole.SHELF, PartRole.PLINTH) &&
            mortise.part.role != PartRole.APRON_RAIL
        ) {
            ChoolJointType.MORTISE_TENON
        } else {
            ChoolJointType.DADO_HOUSING
        }

        // Helper for end-to-face contact on X
        fun tryAxisX(): FrameChoolJoint? {
            if (overlapY < 10.0 || overlapZ < 10.0) return null
            val rightToLeftGap = abs(tenon.maxX - mortise.minX)
            val leftToRightGap = abs(tenon.minX - mortise.maxX)
            val embeddedRight = tenon.maxX > mortise.minX && tenon.minX < mortise.minX && tenon.maxX <= mortise.maxX + 6.0
            val embeddedLeft = tenon.minX < mortise.maxX && tenon.maxX > mortise.maxX && tenon.minX >= mortise.minX - 6.0

            val (sign, shoulderX, embeddedDepth) = when {
                embeddedRight -> Triple(1f, mortise.minX, (tenon.maxX - mortise.minX).coerceIn(6.0, mortise.lenX))
                embeddedLeft -> Triple(-1f, mortise.maxX, (mortise.maxX - tenon.minX).coerceIn(6.0, mortise.lenX))
                rightToLeftGap <= tol -> Triple(1f, mortise.minX, null)
                leftToRightGap <= tol -> Triple(-1f, mortise.maxX, null)
                else -> return null
            }

            val depth = embeddedDepth ?: if (jointType == ChoolJointType.MORTISE_TENON) {
                recommendedMortiseTenonDepthMm(mortise.lenX)
            } else {
                (mortise.lenX * 0.45).coerceIn(6.0, 12.0)
            }
            val ovCenterY = (max(tenon.minY, mortise.minY) + min(tenon.maxY, mortise.maxY)) * 0.5
            val ovCenterZ = (max(tenon.minZ, mortise.minZ) + min(tenon.maxZ, mortise.maxZ)) * 0.5

            val tenonH: Double
            val tenonT: Double
            if (jointType == ChoolJointType.MORTISE_TENON) {
                tenonH = (overlapY * 0.68).coerceIn(14.0, overlapY)
                tenonT = (min(tenon.lenZ, overlapZ) * 0.45).coerceIn(6.0, 16.0)
            } else {
                tenonH = (overlapY * 0.55).coerceIn(6.0, 12.0)
                tenonT = (overlapZ * 0.92).coerceAtLeast(12.0)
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
                centerMm = Vector3Mm(cx, ovCenterY, ovCenterZ),
                sizeMm = Vector3Mm(depth, tenonH, tenonT),
                shoulderPlanePosMm = shoulderX,
                tenonDepthMm = depth,
                tenonWidthMm = max(tenonH, tenonT),
                tenonThicknessMm = min(tenonH, tenonT)
            )
        }

        fun tryAxisZ(): FrameChoolJoint? {
            if (overlapX < 10.0 || overlapY < 10.0) return null
            val frontToBackGap = abs(tenon.maxZ - mortise.minZ)
            val backToFrontGap = abs(tenon.minZ - mortise.maxZ)
            val embeddedFront = tenon.maxZ > mortise.minZ && tenon.minZ < mortise.minZ && tenon.maxZ <= mortise.maxZ + 6.0
            val embeddedBack = tenon.minZ < mortise.maxZ && tenon.maxZ > mortise.maxZ && tenon.minZ >= mortise.minZ - 6.0

            val (sign, shoulderZ, embeddedDepth) = when {
                embeddedFront -> Triple(1f, mortise.minZ, (tenon.maxZ - mortise.minZ).coerceIn(6.0, mortise.lenZ))
                embeddedBack -> Triple(-1f, mortise.maxZ, (mortise.maxZ - tenon.minZ).coerceIn(6.0, mortise.lenZ))
                frontToBackGap <= tol -> Triple(1f, mortise.minZ, null)
                backToFrontGap <= tol -> Triple(-1f, mortise.maxZ, null)
                else -> return null
            }

            val depth = embeddedDepth ?: if (jointType == ChoolJointType.MORTISE_TENON) {
                recommendedMortiseTenonDepthMm(mortise.lenZ)
            } else {
                (mortise.lenZ * 0.45).coerceIn(6.0, 12.0)
            }
            val ovCenterX = (max(tenon.minX, mortise.minX) + min(tenon.maxX, mortise.maxX)) * 0.5
            val ovCenterY = (max(tenon.minY, mortise.minY) + min(tenon.maxY, mortise.maxY)) * 0.5

            val tenonW = (overlapX * 0.45).coerceIn(6.0, 16.0)
            val tenonH = (overlapY * 0.68).coerceIn(12.0, overlapY)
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
                centerMm = Vector3Mm(ovCenterX, ovCenterY, cz),
                sizeMm = Vector3Mm(tenonW, tenonH, depth),
                shoulderPlanePosMm = shoulderZ,
                tenonDepthMm = depth,
                tenonWidthMm = tenonH,
                tenonThicknessMm = tenonW
            )
        }

        fun tryAxisY(): FrameChoolJoint? {
            if (overlapX < 10.0 || overlapZ < 10.0) return null
            val topToBottomGap = abs(tenon.maxY - mortise.minY)
            val bottomToTopGap = abs(tenon.minY - mortise.maxY)
            val embeddedTop = tenon.maxY > mortise.minY && tenon.minY < mortise.minY && tenon.maxY <= mortise.maxY + 6.0
            val embeddedBottom = tenon.minY < mortise.maxY && tenon.maxY > mortise.maxY && tenon.minY >= mortise.minY - 6.0

            val (sign, shoulderY, embeddedDepth) = when {
                embeddedTop -> Triple(1f, mortise.minY, (tenon.maxY - mortise.minY).coerceIn(6.0, mortise.lenY))
                embeddedBottom -> Triple(-1f, mortise.maxY, (mortise.maxY - tenon.minY).coerceIn(6.0, mortise.lenY))
                topToBottomGap <= tol -> Triple(1f, mortise.minY, null)
                bottomToTopGap <= tol -> Triple(-1f, mortise.maxY, null)
                else -> return null
            }

            val depth = embeddedDepth ?: if (jointType == ChoolJointType.MORTISE_TENON) {
                (mortise.lenY * 0.52).coerceIn(12.0, 35.0)
            } else {
                (mortise.lenY * 0.45).coerceIn(6.0, 12.0)
            }
            val ovCenterX = (max(tenon.minX, mortise.minX) + min(tenon.maxX, mortise.maxX)) * 0.5
            val ovCenterZ = (max(tenon.minZ, mortise.minZ) + min(tenon.maxZ, mortise.maxZ)) * 0.5

            val tx: Double
            val tz: Double
            if (jointType == ChoolJointType.MORTISE_TENON) {
                tx = (overlapX * 0.55).coerceIn(8.0, 35.0)
                tz = (overlapZ * 0.55).coerceIn(8.0, 35.0)
            } else {
                tx = (overlapX * 0.52).coerceIn(6.0, 12.0)
                tz = (overlapZ * 0.92).coerceAtLeast(12.0)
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
                centerMm = Vector3Mm(ovCenterX, cy, ovCenterZ),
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
