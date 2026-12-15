package com.bilal.woodworks.domain.calc

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Spatial half-space plane: a*x + b*y + c*z + d >= 0 is considered INSIDE.
 */
data class FrustumPlane(
    val a: Float,
    val b: Float,
    val c: Float,
    val d: Float
) {
    companion object {
        fun normalized(a: Float, b: Float, c: Float, d: Float): FrustumPlane {
            val len = sqrt(a * a + b * b + c * c)
            return if (len > 1e-8f) {
                val inv = 1f / len
                FrustumPlane(a * inv, b * inv, c * inv, d * inv)
            } else {
                FrustumPlane(0f, 0f, 1f, 0f)
            }
        }
    }
}

/**
 * World-space 5-plane pyramid frustum representing a 2D screen marquee rectangle
 * [leftPx, rightPx] x [topPx, bottomPx] on a viewport of size (vpW, vpH).
 */
class MarqueeFrustum(
    val left: FrustumPlane,
    val right: FrustumPlane,
    val bottom: FrustumPlane,
    val top: FrustumPlane,
    val near: FrustumPlane
) {
    /**
     * Tests a world-space AABB against all 5 planes:
     * - Returns [OUTSIDE] if completely outside any single plane.
     * - Returns [INSIDE] if completely inside ALL 5 planes (fast subtree bulk-accept).
     * - Returns [INTERSECT] if straddling one or more planes.
     */
    fun classifyAabb(
        minX: Float, minY: Float, minZ: Float,
        maxX: Float, maxY: Float, maxZ: Float
    ): Int {
        var allInside = true
        when (classifyAabbAgainstPlane(left, minX, minY, minZ, maxX, maxY, maxZ)) {
            OUTSIDE -> return OUTSIDE
            INTERSECT -> allInside = false
        }
        when (classifyAabbAgainstPlane(right, minX, minY, minZ, maxX, maxY, maxZ)) {
            OUTSIDE -> return OUTSIDE
            INTERSECT -> allInside = false
        }
        when (classifyAabbAgainstPlane(bottom, minX, minY, minZ, maxX, maxY, maxZ)) {
            OUTSIDE -> return OUTSIDE
            INTERSECT -> allInside = false
        }
        when (classifyAabbAgainstPlane(top, minX, minY, minZ, maxX, maxY, maxZ)) {
            OUTSIDE -> return OUTSIDE
            INTERSECT -> allInside = false
        }
        when (classifyAabbAgainstPlane(near, minX, minY, minZ, maxX, maxY, maxZ)) {
            OUTSIDE -> return OUTSIDE
            INTERSECT -> allInside = false
        }
        return if (allInside) INSIDE else INTERSECT
    }

    /**
     * Exact OBB vs 5-plane frustum classification using projected half-axis radii:
     * - [OUTSIDE]: OBB is strictly on the negative side of at least one plane.
     * - [INSIDE]: OBB is strictly inside all 5 planes.
     * - [INTERSECT]: OBB straddles the marquee frustum boundary.
     */
    fun classifyObb(
        cx: Float, cy: Float, cz: Float,
        axX: Float, axY: Float, axZ: Float,
        ayX: Float, ayY: Float, ayZ: Float,
        azX: Float, azY: Float, azZ: Float
    ): Int {
        var allInside = true
        when (classifyObbAgainstPlane(left, cx, cy, cz, axX, axY, axZ, ayX, ayY, ayZ, azX, azY, azZ)) {
            OUTSIDE -> return OUTSIDE
            INTERSECT -> allInside = false
        }
        when (classifyObbAgainstPlane(right, cx, cy, cz, axX, axY, axZ, ayX, ayY, ayZ, azX, azY, azZ)) {
            OUTSIDE -> return OUTSIDE
            INTERSECT -> allInside = false
        }
        when (classifyObbAgainstPlane(bottom, cx, cy, cz, axX, axY, axZ, ayX, ayY, ayZ, azX, azY, azZ)) {
            OUTSIDE -> return OUTSIDE
            INTERSECT -> allInside = false
        }
        when (classifyObbAgainstPlane(top, cx, cy, cz, axX, axY, axZ, ayX, ayY, ayZ, azX, azY, azZ)) {
            OUTSIDE -> return OUTSIDE
            INTERSECT -> allInside = false
        }
        when (classifyObbAgainstPlane(near, cx, cy, cz, axX, axY, axZ, ayX, ayY, ayZ, azX, azY, azZ)) {
            OUTSIDE -> return OUTSIDE
            INTERSECT -> allInside = false
        }
        return if (allInside) INSIDE else INTERSECT
    }

    companion object {
        const val OUTSIDE = 0
        const val INTERSECT = 1
        const val INSIDE = 2

        private fun classifyAabbAgainstPlane(
            p: FrustumPlane,
            minX: Float, minY: Float, minZ: Float,
            maxX: Float, maxY: Float, maxZ: Float
        ): Int {
            // Positive vertex (farthest in plane normal direction)
            val px = if (p.a >= 0f) maxX else minX
            val py = if (p.b >= 0f) maxY else minY
            val pz = if (p.c >= 0f) maxZ else minZ
            if (p.a * px + p.b * py + p.c * pz + p.d < 0f) return OUTSIDE

            // Negative vertex (nearest in plane normal direction)
            val nx = if (p.a >= 0f) minX else maxX
            val ny = if (p.b >= 0f) minY else maxY
            val nz = if (p.c >= 0f) minZ else maxZ
            return if (p.a * nx + p.b * ny + p.c * nz + p.d >= 0f) INSIDE else INTERSECT
        }

        private fun classifyObbAgainstPlane(
            p: FrustumPlane,
            cx: Float, cy: Float, cz: Float,
            axX: Float, axY: Float, axZ: Float,
            ayX: Float, ayY: Float, ayZ: Float,
            azX: Float, azY: Float, azZ: Float
        ): Int {
            val r = abs(p.a * axX + p.b * axY + p.c * axZ) +
                abs(p.a * ayX + p.b * ayY + p.c * ayZ) +
                abs(p.a * azX + p.b * azY + p.c * azZ)
            val dist = p.a * cx + p.b * cy + p.c * cz + p.d
            if (dist + r < 0f) return OUTSIDE
            return if (dist - r >= 0f) INSIDE else INTERSECT
        }

        /**
         * Builds a world-space 5-plane marquee frustum from a column-major View-Projection matrix [vp]
         * (`vp[col * 4 + row]`) matching OpenGL/Filament clip space where:
         * `uv = (clip.x / clip.w * 0.5 + 0.5, clip.y / clip.w * 0.5 + 0.5)` and
         * `screenX = uv.x * vpW`, `screenY = (1 - uv.y) * vpH`.
         */
        fun fromColumnMajorVP(
            vp: FloatArray,
            vpW: Float,
            vpH: Float,
            leftPx: Float,
            topPx: Float,
            rightPx: Float,
            bottomPx: Float,
            nearDistanceM: Float = 0.02f
        ): MarqueeFrustum {
            val safeW = vpW.coerceAtLeast(1f)
            val safeH = vpH.coerceAtLeast(1f)
            val l = min(leftPx, rightPx)
            val r = max(leftPx, rightPx)
            val t = min(topPx, bottomPx)
            val b = max(topPx, bottomPx)

            val nxMin = (l / safeW) * 2f - 1f
            val nxMax = (r / safeW) * 2f - 1f
            val nyMin = 1f - 2f * (b / safeH)
            val nyMax = 1f - 2f * (t / safeH)

            // Rows of column-major matrix vp
            val r0x = vp[0]; val r0y = vp[4]; val r0z = vp[8]; val r0w = vp[12]
            val r1x = vp[1]; val r1y = vp[5]; val r1z = vp[9]; val r1w = vp[13]
            val r3x = vp[3]; val r3y = vp[7]; val r3z = vp[11]; val r3w = vp[15]

            val leftPlane = FrustumPlane.normalized(
                r0x - nxMin * r3x,
                r0y - nxMin * r3y,
                r0z - nxMin * r3z,
                r0w - nxMin * r3w
            )
            val rightPlane = FrustumPlane.normalized(
                nxMax * r3x - r0x,
                nxMax * r3y - r0y,
                nxMax * r3z - r0z,
                nxMax * r3w - r0w
            )
            val bottomPlane = FrustumPlane.normalized(
                r1x - nyMin * r3x,
                r1y - nyMin * r3y,
                r1z - nyMin * r3z,
                r1w - nyMin * r3w
            )
            val topPlane = FrustumPlane.normalized(
                nyMax * r3x - r1x,
                nyMax * r3y - r1y,
                nyMax * r3z - r1z,
                nyMax * r3w - r1w
            )
            val r3Len = sqrt(r3x * r3x + r3y * r3y + r3z * r3z).coerceAtLeast(1e-8f)
            val invR3 = 1f / r3Len
            val nearPlane = FrustumPlane(
                r3x * invR3,
                r3y * invR3,
                r3z * invR3,
                r3w * invR3 - nearDistanceM
            )

            return MarqueeFrustum(
                left = leftPlane,
                right = rightPlane,
                bottom = bottomPlane,
                top = topPlane,
                near = nearPlane
            )
        }
    }
}

/**
 * Cache-friendly, array-backed Bounding Volume Hierarchy (BVH) over oriented 3D furniture parts.
 *
 * Designed for low-latency mobile interaction:
 * - O(log N) marquee box frustum queries with early subtree acceptance & pruning.
 * - O(log N) front-to-back ordered ray picking for tap, double-tap, and long-press.
 * - O(N) zero-allocation bottom-up refit when transforms change dynamically.
 */
class SpatialBvh(capacity: Int) {

    private val count: Int = capacity.coerceAtLeast(0)

    // Per-item OBB & AABB properties indexed by original item index [0 until count]
    private val itemWorldX = FloatArray(count)
    private val itemWorldY = FloatArray(count)
    private val itemWorldZ = FloatArray(count)
    private val itemAxX = FloatArray(count)
    private val itemAxY = FloatArray(count)
    private val itemAxZ = FloatArray(count)
    private val itemAyX = FloatArray(count)
    private val itemAyY = FloatArray(count)
    private val itemAyZ = FloatArray(count)
    private val itemAzX = FloatArray(count)
    private val itemAzY = FloatArray(count)
    private val itemAzZ = FloatArray(count)
    private val itemMinX = FloatArray(count)
    private val itemMinY = FloatArray(count)
    private val itemMinZ = FloatArray(count)
    private val itemMaxX = FloatArray(count)
    private val itemMaxY = FloatArray(count)
    private val itemMaxZ = FloatArray(count)

    // Permutation array mapping BVH leaf slot -> original item index
    private val sortedIndices = IntArray(count) { it }

    // Preorder BVH tree arrays (max internal+leaf nodes for N items <= 2*N)
    private val maxNodes = (count * 2).coerceAtLeast(1)
    private val nodeMinX = FloatArray(maxNodes)
    private val nodeMinY = FloatArray(maxNodes)
    private val nodeMinZ = FloatArray(maxNodes)
    private val nodeMaxX = FloatArray(maxNodes)
    private val nodeMaxY = FloatArray(maxNodes)
    private val nodeMaxZ = FloatArray(maxNodes)
    private val nodeLeft = IntArray(maxNodes) { -1 }
    private val nodeRight = IntArray(maxNodes) { -1 }
    private val nodeLeafStart = IntArray(maxNodes)
    private val nodeLeafCount = IntArray(maxNodes)

    // Reusable traversal stack sized safely for tree depth
    private var traversalStack = IntArray(64)
    private var collectStack = IntArray(64)

    var nodeCount: Int = 0
        private set

    var itemCount: Int = count
        private set

    var isDirty: Boolean = false

    fun setItemObb(
        itemIdx: Int,
        worldX: Float, worldY: Float, worldZ: Float,
        axX: Float, axY: Float, axZ: Float,
        ayX: Float, ayY: Float, ayZ: Float,
        azX: Float, azY: Float, azZ: Float
    ) {
        if (itemIdx < 0 || itemIdx >= count) return
        itemWorldX[itemIdx] = worldX
        itemWorldY[itemIdx] = worldY
        itemWorldZ[itemIdx] = worldZ
        itemAxX[itemIdx] = axX; itemAxY[itemIdx] = axY; itemAxZ[itemIdx] = axZ
        itemAyX[itemIdx] = ayX; itemAyY[itemIdx] = ayY; itemAyZ[itemIdx] = ayZ
        itemAzX[itemIdx] = azX; itemAzY[itemIdx] = azY; itemAzZ[itemIdx] = azZ

        val hx = abs(axX) + abs(ayX) + abs(azX)
        val hy = abs(axY) + abs(ayY) + abs(azY)
        val hz = abs(axZ) + abs(ayZ) + abs(azZ)
        itemMinX[itemIdx] = worldX - hx
        itemMaxX[itemIdx] = worldX + hx
        itemMinY[itemIdx] = worldY - hy
        itemMaxY[itemIdx] = worldY + hy
        itemMinZ[itemIdx] = worldZ - hz
        itemMaxZ[itemIdx] = worldZ + hz
    }

    /**
     * Builds the BVH top-down over all [itemCount] entries using longest-centroid-axis splitting.
     */
    fun build() {
        nodeCount = 0
        isDirty = false
        if (count == 0) return
        for (i in 0 until count) {
            sortedIndices[i] = i
        }
        buildRecursive(0, count)
        val neededStack = (nodeCount + 4).coerceAtLeast(64)
        if (traversalStack.size < neededStack) {
            traversalStack = IntArray(neededStack)
            collectStack = IntArray(neededStack)
        }
    }

    /**
     * Refits all existing BVH node AABBs bottom-up in O(N) with zero heap allocations.
     * Preorder node ordering guarantees every child has index > parent.
     */
    fun refit() {
        isDirty = false
        if (count == 0 || nodeCount == 0) return
        for (nodeIdx in nodeCount - 1 downTo 0) {
            val lCount = nodeLeafCount[nodeIdx]
            if (lCount > 0) {
                val start = nodeLeafStart[nodeIdx]
                var minX = Float.POSITIVE_INFINITY
                var minY = Float.POSITIVE_INFINITY
                var minZ = Float.POSITIVE_INFINITY
                var maxX = Float.NEGATIVE_INFINITY
                var maxY = Float.NEGATIVE_INFINITY
                var maxZ = Float.NEGATIVE_INFINITY
                for (k in start until start + lCount) {
                    val idx = sortedIndices[k]
                    if (itemMinX[idx] < minX) minX = itemMinX[idx]
                    if (itemMinY[idx] < minY) minY = itemMinY[idx]
                    if (itemMinZ[idx] < minZ) minZ = itemMinZ[idx]
                    if (itemMaxX[idx] > maxX) maxX = itemMaxX[idx]
                    if (itemMaxY[idx] > maxY) maxY = itemMaxY[idx]
                    if (itemMaxZ[idx] > maxZ) maxZ = itemMaxZ[idx]
                }
                nodeMinX[nodeIdx] = minX
                nodeMinY[nodeIdx] = minY
                nodeMinZ[nodeIdx] = minZ
                nodeMaxX[nodeIdx] = maxX
                nodeMaxY[nodeIdx] = maxY
                nodeMaxZ[nodeIdx] = maxZ
            } else {
                val lc = nodeLeft[nodeIdx]
                val rc = nodeRight[nodeIdx]
                nodeMinX[nodeIdx] = min(nodeMinX[lc], nodeMinX[rc])
                nodeMinY[nodeIdx] = min(nodeMinY[lc], nodeMinY[rc])
                nodeMinZ[nodeIdx] = min(nodeMinZ[lc], nodeMinZ[rc])
                nodeMaxX[nodeIdx] = max(nodeMaxX[lc], nodeMaxX[rc])
                nodeMaxY[nodeIdx] = max(nodeMaxY[lc], nodeMaxY[rc])
                nodeMaxZ[nodeIdx] = max(nodeMaxZ[lc], nodeMaxZ[rc])
            }
        }
    }

    private fun buildRecursive(start: Int, end: Int): Int {
        val nodeIdx = nodeCount++
        val span = end - start

        // Compute tight bounding box and centroid bounds
        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var minZ = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        var maxZ = Float.NEGATIVE_INFINITY

        var cMinX = Float.POSITIVE_INFINITY
        var cMinY = Float.POSITIVE_INFINITY
        var cMinZ = Float.POSITIVE_INFINITY
        var cMaxX = Float.NEGATIVE_INFINITY
        var cMaxY = Float.POSITIVE_INFINITY
        var cMaxZ = Float.NEGATIVE_INFINITY

        for (k in start until end) {
            val idx = sortedIndices[k]
            if (itemMinX[idx] < minX) minX = itemMinX[idx]
            if (itemMinY[idx] < minY) minY = itemMinY[idx]
            if (itemMinZ[idx] < minZ) minZ = itemMinZ[idx]
            if (itemMaxX[idx] > maxX) maxX = itemMaxX[idx]
            if (itemMaxY[idx] > maxY) maxY = itemMaxY[idx]
            if (itemMaxZ[idx] > maxZ) maxZ = itemMaxZ[idx]

            val cx = itemWorldX[idx]
            val cy = itemWorldY[idx]
            val cz = itemWorldZ[idx]
            if (cx < cMinX) cMinX = cx
            if (cx > cMaxX) cMaxX = cx
            if (cy < cMinY) cMinY = cy
            if (cy > cMaxY) cMaxY = cy
            if (cz < cMinZ) cMinZ = cz
            if (cz > cMaxZ) cMaxZ = cz
        }

        nodeMinX[nodeIdx] = minX
        nodeMinY[nodeIdx] = minY
        nodeMinZ[nodeIdx] = minZ
        nodeMaxX[nodeIdx] = maxX
        nodeMaxY[nodeIdx] = maxY
        nodeMaxZ[nodeIdx] = maxZ

        if (span <= MAX_LEAF_SIZE) {
            nodeLeft[nodeIdx] = -1
            nodeRight[nodeIdx] = -1
            nodeLeafStart[nodeIdx] = start
            nodeLeafCount[nodeIdx] = span
            return nodeIdx
        }

        // Pick longest centroid axis to split along
        val extX = cMaxX - cMinX
        val extY = cMaxY - cMinY
        val extZ = cMaxZ - cMinZ
        val axis = when {
            extX >= extY && extX >= extZ -> 0
            extY >= extZ -> 1
            else -> 2
        }
        val axisSpan = when (axis) {
            0 -> extX
            1 -> extY
            else -> extZ
        }

        var mid = if (axisSpan > 1e-6f) {
            val splitCoord = when (axis) {
                0 -> (cMinX + cMaxX) * 0.5f
                1 -> (cMinY + cMaxY) * 0.5f
                else -> (cMinZ + cMaxZ) * 0.5f
            }
            var i = start
            var j = end - 1
            while (i <= j) {
                val c = when (axis) {
                    0 -> itemWorldX[sortedIndices[i]]
                    1 -> itemWorldY[sortedIndices[i]]
                    else -> itemWorldZ[sortedIndices[i]]
                }
                if (c < splitCoord) {
                    i++
                } else {
                    val tmp = sortedIndices[i]
                    sortedIndices[i] = sortedIndices[j]
                    sortedIndices[j] = tmp
                    j--
                }
            }
            i
        } else {
            start + (span ushr 1)
        }

        // Guard against degenerate one-sided splits
        if (mid <= start || mid >= end) {
            mid = start + (span ushr 1)
        }

        nodeLeafStart[nodeIdx] = 0
        nodeLeafCount[nodeIdx] = 0
        nodeLeft[nodeIdx] = buildRecursive(start, mid)
        nodeRight[nodeIdx] = buildRecursive(mid, end)
        return nodeIdx
    }

    /**
     * Collects all original item indices intersecting [frustum].
     *
     * - Nodes completely outside any frustum plane are pruned in O(1).
     * - Nodes completely inside all frustum planes bulk-collect their entire subtree.
     * - Straddling leaves run exact OBB-vs-frustum testing and optionally invoke [confirmStraddling]
     *   for pixel-exact screen-box confirmation.
     */
    fun queryMarqueeIndices(
        frustum: MarqueeFrustum,
        outIndices: MutableList<Int>,
        confirmStraddling: ((Int) -> Boolean)? = null
    ) {
        if (count == 0 || nodeCount == 0) return
        var sp = 0
        traversalStack[sp++] = 0

        while (sp > 0) {
            val nodeIdx = traversalStack[--sp]
            val aabbClass = frustum.classifyAabb(
                nodeMinX[nodeIdx], nodeMinY[nodeIdx], nodeMinZ[nodeIdx],
                nodeMaxX[nodeIdx], nodeMaxY[nodeIdx], nodeMaxZ[nodeIdx]
            )
            if (aabbClass == MarqueeFrustum.OUTSIDE) continue

            if (aabbClass == MarqueeFrustum.INSIDE) {
                collectSubtreeItems(nodeIdx, outIndices)
                continue
            }

            val lCount = nodeLeafCount[nodeIdx]
            if (lCount > 0) {
                val start = nodeLeafStart[nodeIdx]
                for (k in start until start + lCount) {
                    val idx = sortedIndices[k]
                    val obbClass = frustum.classifyObb(
                        itemWorldX[idx], itemWorldY[idx], itemWorldZ[idx],
                        itemAxX[idx], itemAxY[idx], itemAxZ[idx],
                        itemAyX[idx], itemAyY[idx], itemAyZ[idx],
                        itemAzX[idx], itemAzY[idx], itemAzZ[idx]
                    )
                    when (obbClass) {
                        MarqueeFrustum.INSIDE -> outIndices.add(idx)
                        MarqueeFrustum.INTERSECT -> {
                            if (confirmStraddling == null || confirmStraddling(idx)) {
                                outIndices.add(idx)
                            }
                        }
                    }
                }
            } else {
                val rc = nodeRight[nodeIdx]
                val lc = nodeLeft[nodeIdx]
                if (rc >= 0) traversalStack[sp++] = rc
                if (lc >= 0) traversalStack[sp++] = lc
            }
        }
    }

    private fun collectSubtreeItems(rootNodeIdx: Int, outIndices: MutableList<Int>) {
        var sp = 0
        collectStack[sp++] = rootNodeIdx
        while (sp > 0) {
            val nodeIdx = collectStack[--sp]
            val lCount = nodeLeafCount[nodeIdx]
            if (lCount > 0) {
                val start = nodeLeafStart[nodeIdx]
                for (k in start until start + lCount) {
                    outIndices.add(sortedIndices[k])
                }
            } else {
                val rc = nodeRight[nodeIdx]
                val lc = nodeLeft[nodeIdx]
                if (rc >= 0) collectStack[sp++] = rc
                if (lc >= 0) collectStack[sp++] = lc
            }
        }
    }

    /**
     * Traverses the BVH front-to-back along ray (o, d) and returns the index of the closest item
     * hit according to [leafIntersect] (returning hit distance >= 0 or null on miss), or null.
     */
    fun queryRayFirstHit(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        leafIntersect: (Int) -> Float?
    ): Int? {
        if (count == 0 || nodeCount == 0) return null
        val rootT = intersectRayAabb(
            ox, oy, oz, dx, dy, dz,
            nodeMinX[0], nodeMinY[0], nodeMinZ[0],
            nodeMaxX[0], nodeMaxY[0], nodeMaxZ[0],
            Float.MAX_VALUE
        ) ?: return null

        var bestItem: Int? = null
        var bestDist = Float.MAX_VALUE
        var sp = 0
        traversalStack[sp++] = 0
        @Suppress("UNUSED_VARIABLE")
        val unusedRoot = rootT

        while (sp > 0) {
            val nodeIdx = traversalStack[--sp]
            val nodeT = intersectRayAabb(
                ox, oy, oz, dx, dy, dz,
                nodeMinX[nodeIdx], nodeMinY[nodeIdx], nodeMinZ[nodeIdx],
                nodeMaxX[nodeIdx], nodeMaxY[nodeIdx], nodeMaxZ[nodeIdx],
                bestDist
            ) ?: continue

            if (nodeT > bestDist) continue

            val lCount = nodeLeafCount[nodeIdx]
            if (lCount > 0) {
                val start = nodeLeafStart[nodeIdx]
                for (k in start until start + lCount) {
                    val idx = sortedIndices[k]
                    val leafAabbT = intersectRayAabb(
                        ox, oy, oz, dx, dy, dz,
                        itemMinX[idx], itemMinY[idx], itemMinZ[idx],
                        itemMaxX[idx], itemMaxY[idx], itemMaxZ[idx],
                        bestDist
                    )
                    if (leafAabbT != null) {
                        val exactT = leafIntersect(idx)
                        if (exactT != null && exactT < bestDist) {
                            bestDist = exactT
                            bestItem = idx
                        }
                    }
                }
            } else {
                val lc = nodeLeft[nodeIdx]
                val rc = nodeRight[nodeIdx]
                val lt = if (lc >= 0) {
                    intersectRayAabb(
                        ox, oy, oz, dx, dy, dz,
                        nodeMinX[lc], nodeMinY[lc], nodeMinZ[lc],
                        nodeMaxX[lc], nodeMaxY[lc], nodeMaxZ[lc],
                        bestDist
                    )
                } else null
                val rt = if (rc >= 0) {
                    intersectRayAabb(
                        ox, oy, oz, dx, dy, dz,
                        nodeMinX[rc], nodeMinY[rc], nodeMinZ[rc],
                        nodeMaxX[rc], nodeMaxY[rc], nodeMaxZ[rc],
                        bestDist
                    )
                } else null

                if (lt != null && rt != null) {
                    // Push farther child first so closer child pops first
                    if (lt <= rt) {
                        traversalStack[sp++] = rc
                        traversalStack[sp++] = lc
                    } else {
                        traversalStack[sp++] = lc
                        traversalStack[sp++] = rc
                    }
                } else if (lt != null) {
                    traversalStack[sp++] = lc
                } else if (rt != null) {
                    traversalStack[sp++] = rc
                }
            }
        }
        return bestItem
    }

    companion object {
        private const val MAX_LEAF_SIZE = 2

        fun intersectRayAabb(
            ox: Float, oy: Float, oz: Float,
            dx: Float, dy: Float, dz: Float,
            minX: Float, minY: Float, minZ: Float,
            maxX: Float, maxY: Float, maxZ: Float,
            maxDist: Float
        ): Float? {
            var tMin = 0f
            var tMax = maxDist

            if (abs(dx) < 1e-7f) {
                if (ox < minX || ox > maxX) return null
            } else {
                val invD = 1f / dx
                var t1 = (minX - ox) * invD
                var t2 = (maxX - ox) * invD
                if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
                if (t1 > tMin) tMin = t1
                if (t2 < tMax) tMax = t2
                if (tMin > tMax) return null
            }

            if (abs(dy) < 1e-7f) {
                if (oy < minY || oy > maxY) return null
            } else {
                val invD = 1f / dy
                var t1 = (minY - oy) * invD
                var t2 = (maxY - oy) * invD
                if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
                if (t1 > tMin) tMin = t1
                if (t2 < tMax) tMax = t2
                if (tMin > tMax) return null
            }

            if (abs(dz) < 1e-7f) {
                if (oz < minZ || oz > maxZ) return null
            } else {
                val invD = 1f / dz
                var t1 = (minZ - oz) * invD
                var t2 = (maxZ - oz) * invD
                if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
                if (t1 > tMin) tMin = t1
                if (t2 < tMax) tMax = t2
                if (tMin > tMax) return null
            }

            return tMin
        }
    }
}
