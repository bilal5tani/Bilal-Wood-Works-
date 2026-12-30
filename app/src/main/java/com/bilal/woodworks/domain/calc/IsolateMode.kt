package com.bilal.woodworks.domain.calc

import com.bilal.woodworks.domain.model.WoodPart

enum class IsolateMode {
    OFF,
    GHOST_OTHERS,
    HIDE_OTHERS;

    fun next(): IsolateMode = when (this) {
        OFF -> GHOST_OTHERS
        GHOST_OTHERS -> HIDE_OTHERS
        HIDE_OTHERS -> OFF
    }
}

enum class IsolateScope {
    SELECTED_ONLY,
    SELECTED_AND_CONNECTED
}

/**
 * Computes the set of part IDs to keep fully visible during isolation, or null when isolation is off
 * or nothing is selected.
 */
fun computeIsolatedPartIds(
    isolateMode: IsolateMode,
    isolateScope: IsolateScope,
    selectedIds: Set<String>,
    parts: List<WoodPart>,
    choolJoints: List<FrameChoolJoint>
): Set<String>? {
    if (isolateMode == IsolateMode.OFF || selectedIds.isEmpty()) return null
    if (isolateScope == IsolateScope.SELECTED_ONLY) return selectedIds

    val result = selectedIds.toMutableSet()
    choolJoints.forEach { joint ->
        if (joint.tenonPartId in selectedIds || joint.mortisePartId in selectedIds) {
            result.add(joint.tenonPartId)
            result.add(joint.mortisePartId)
        }
    }
    parts.forEach { part ->
        if (part.id in selectedIds) {
            result.addAll(part.connectedPartIds)
        } else if (part.connectedPartIds.any { it in selectedIds }) {
            result.add(part.id)
        }
    }
    return result
}
