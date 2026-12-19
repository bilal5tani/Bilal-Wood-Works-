package com.bilal.woodworks.domain.calc

import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.ProductSpec
import com.bilal.woodworks.domain.model.ResizeBlockedReason
import com.bilal.woodworks.domain.model.ResizeOutcome
import com.bilal.woodworks.domain.model.ShopRule
import com.bilal.woodworks.domain.model.Vector3Mm
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.resize.RuleValidator
import com.bilal.woodworks.domain.templates.DesignTemplateGenerator
import com.bilal.woodworks.domain.templates.FreeDesignEngine

/**
 * Alignment actions supported on multi-selected woodworking parts.
 */
enum class PartAlignAction {
    LEFT,
    CENTER_X,
    RIGHT,
    BOTTOM,
    CENTER_Y,
    TOP,
    BACK,
    CENTER_Z,
    FRONT
}

/**
 * Axis along which 3+ selected parts are evenly distributed.
 */
enum class PartDistributeAxis {
    X,
    Y,
    Z
}

/**
 * Pure JVM geometry engine for multi-select alignment and equal spacing distribution.
 *
 * Locked parts inside a selection act as fixed anchors so carpenters can lock two
 * outer panels (e.g., Left & Right sides) and evenly distribute shelves or dividers between them.
 */
object AlignDistributeEngine {

    private data class PartMetric(
        val part: WoodPart,
        val widthX: Double,
        val heightY: Double,
        val depthZ: Double
    ) {
        val minX: Double get() = part.positionMm.x - widthX * 0.5
        val maxX: Double get() = part.positionMm.x + widthX * 0.5
        val centerX: Double get() = part.positionMm.x

        val minY: Double get() = part.positionMm.y - heightY * 0.5
        val maxY: Double get() = part.positionMm.y + heightY * 0.5
        val centerY: Double get() = part.positionMm.y

        val minZ: Double get() = part.positionMm.z - depthZ * 0.5
        val maxZ: Double get() = part.positionMm.z + depthZ * 0.5
        val centerZ: Double get() = part.positionMm.z

        fun minOn(axis: PartDistributeAxis): Double = when (axis) {
            PartDistributeAxis.X -> minX
            PartDistributeAxis.Y -> minY
            PartDistributeAxis.Z -> minZ
        }

        fun maxOn(axis: PartDistributeAxis): Double = when (axis) {
            PartDistributeAxis.X -> maxX
            PartDistributeAxis.Y -> maxY
            PartDistributeAxis.Z -> maxZ
        }

        fun centerOn(axis: PartDistributeAxis): Double = when (axis) {
            PartDistributeAxis.X -> centerX
            PartDistributeAxis.Y -> centerY
            PartDistributeAxis.Z -> centerZ
        }

        fun sizeOn(axis: PartDistributeAxis): Double = when (axis) {
            PartDistributeAxis.X -> widthX
            PartDistributeAxis.Y -> heightY
            PartDistributeAxis.Z -> depthZ
        }
    }

    private fun metricOf(part: WoodPart): PartMetric {
        val dims = FreeDesignEngine.resolveBoundingDimsMm(part)
        return PartMetric(part, dims.widthX, dims.heightY, dims.depthZ)
    }

    /**
     * Aligns all unlocked parts in [partIds] to the combined bounding box (or locked anchor bounds
     * if any selected parts are locked) along the chosen [action].
     */
    fun alignParts(
        design: DesignModel,
        partIds: Set<String>,
        action: PartAlignAction,
        rules: List<ShopRule> = emptyList()
    ): ResizeOutcome {
        val spec = design.spec as? ProductSpec.CustomSpec
            ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        val selected = spec.customParts.filter { it.id in partIds }
        if (selected.size < 2) {
            return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        }
        val unlocked = selected.filter { !it.isLocked }
        if (unlocked.isEmpty()) {
            return ResizeOutcome.Blocked(ResizeBlockedReason.PartIsLocked(selected.first().name))
        }

        val metrics = selected.map(::metricOf)
        val referenceMetrics = metrics.filter { it.part.isLocked }.ifEmpty { metrics }

        val targetRef = when (action) {
            PartAlignAction.LEFT -> referenceMetrics.minOf { it.minX }
            PartAlignAction.CENTER_X -> (referenceMetrics.minOf { it.minX } + referenceMetrics.maxOf { it.maxX }) * 0.5
            PartAlignAction.RIGHT -> referenceMetrics.maxOf { it.maxX }
            PartAlignAction.BOTTOM -> referenceMetrics.minOf { it.minY }.coerceAtLeast(0.0)
            PartAlignAction.CENTER_Y -> (referenceMetrics.minOf { it.minY } + referenceMetrics.maxOf { it.maxY }) * 0.5
            PartAlignAction.TOP -> referenceMetrics.maxOf { it.maxY }
            PartAlignAction.BACK -> referenceMetrics.minOf { it.minZ }
            PartAlignAction.CENTER_Z -> (referenceMetrics.minOf { it.minZ } + referenceMetrics.maxOf { it.maxZ }) * 0.5
            PartAlignAction.FRONT -> referenceMetrics.maxOf { it.maxZ }
        }

        val metricById = metrics.associateBy { it.part.id }
        val updatedParts = spec.customParts.map { part ->
            if (part.id !in partIds || part.isLocked) {
                part
            } else {
                val m = metricById.getValue(part.id)
                val pos = part.positionMm
                val nextPos = when (action) {
                    PartAlignAction.LEFT -> pos.copy(x = targetRef + m.widthX * 0.5)
                    PartAlignAction.CENTER_X -> pos.copy(x = targetRef)
                    PartAlignAction.RIGHT -> pos.copy(x = targetRef - m.widthX * 0.5)
                    PartAlignAction.BOTTOM -> pos.copy(y = (targetRef + m.heightY * 0.5).coerceAtLeast(m.heightY * 0.5))
                    PartAlignAction.CENTER_Y -> pos.copy(y = targetRef.coerceAtLeast(m.heightY * 0.5))
                    PartAlignAction.TOP -> pos.copy(y = (targetRef - m.heightY * 0.5).coerceAtLeast(m.heightY * 0.5))
                    PartAlignAction.BACK -> pos.copy(z = targetRef + m.depthZ * 0.5)
                    PartAlignAction.CENTER_Z -> pos.copy(z = targetRef)
                    PartAlignAction.FRONT -> pos.copy(z = targetRef - m.depthZ * 0.5)
                }
                part.copy(positionMm = nextPos)
            }
        }

        val rebuilt = DesignTemplateGenerator.rebuildDesign(
            design.copy(spec = spec.copy(customParts = updatedParts))
        )
        return ResizeOutcome.Success(rebuilt, RuleValidator.validateDesign(rebuilt, rules))
    }

    /**
     * Evenly distributes 3+ selected parts along [axis].
     * - When [equalCenters] is false (default), produces identical clear gaps between adjacent faces
     *   (ideal for shelves, dividers, and slats of any thickness).
     * - When [equalCenters] is true, spaces part centers evenly between the outermost two parts.
     * - Respects locked parts by leaving them fixed in place.
     * - Falls back to equal center spacing if total part thicknesses exceed the available outer span.
     */
    fun distributeParts(
        design: DesignModel,
        partIds: Set<String>,
        axis: PartDistributeAxis,
        equalCenters: Boolean = false,
        rules: List<ShopRule> = emptyList()
    ): ResizeOutcome {
        val spec = design.spec as? ProductSpec.CustomSpec
            ?: return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        val selected = spec.customParts.filter { it.id in partIds }
        if (selected.size < 3) {
            return ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
        }
        val unlockedMiddleExists = selected
            .map(::metricOf)
            .sortedBy { it.centerOn(axis) }
            .let { sorted -> sorted.subList(1, sorted.size - 1).any { !it.part.isLocked } }
        if (!unlockedMiddleExists) {
            val firstLocked = selected.firstOrNull { it.isLocked }
            return if (firstLocked != null) {
                ResizeOutcome.Blocked(ResizeBlockedReason.PartIsLocked(firstLocked.name))
            } else {
                ResizeOutcome.Blocked(ResizeBlockedReason.InvalidDimension)
            }
        }

        val sorted = selected.map(::metricOf).sortedBy { it.centerOn(axis) }
        val first = sorted.first()
        val last = sorted.last()
        val totalSpan = last.maxOn(axis) - first.minOn(axis)
        val sumSizes = sorted.sumOf { it.sizeOn(axis) }
        val useEqualCenters = equalCenters || (totalSpan < sumSizes)

        val newCoordByPartId = HashMap<String, Double>(sorted.size)
        if (useEqualCenters) {
            val startCenter = first.centerOn(axis)
            val endCenter = last.centerOn(axis)
            val step = (endCenter - startCenter) / (sorted.size - 1)
            for (i in 1 until sorted.size - 1) {
                val m = sorted[i]
                if (!m.part.isLocked) {
                    newCoordByPartId[m.part.id] = startCenter + step * i
                }
            }
        } else {
            val gap = (totalSpan - sumSizes) / (sorted.size - 1)
            var cursor = first.maxOn(axis)
            for (i in 1 until sorted.size - 1) {
                val m = sorted[i]
                val placedMin = cursor + gap
                val placedCenter = placedMin + m.sizeOn(axis) * 0.5
                if (!m.part.isLocked) {
                    newCoordByPartId[m.part.id] = placedCenter
                    cursor = placedMin + m.sizeOn(axis)
                } else {
                    cursor = m.maxOn(axis)
                }
            }
        }

        val metricById = sorted.associateBy { it.part.id }
        val updatedParts = spec.customParts.map { part ->
            val targetCoord = newCoordByPartId[part.id] ?: return@map part
            val m = metricById.getValue(part.id)
            val pos = part.positionMm
            val nextPos = when (axis) {
                PartDistributeAxis.X -> Vector3Mm(targetCoord, pos.y, pos.z)
                PartDistributeAxis.Y -> Vector3Mm(pos.x, targetCoord.coerceAtLeast(m.heightY * 0.5), pos.z)
                PartDistributeAxis.Z -> Vector3Mm(pos.x, pos.y, targetCoord)
            }
            part.copy(positionMm = nextPos)
        }

        val rebuilt = DesignTemplateGenerator.rebuildDesign(
            design.copy(spec = spec.copy(customParts = updatedParts))
        )
        return ResizeOutcome.Success(rebuilt, RuleValidator.validateDesign(rebuilt, rules))
    }
}
