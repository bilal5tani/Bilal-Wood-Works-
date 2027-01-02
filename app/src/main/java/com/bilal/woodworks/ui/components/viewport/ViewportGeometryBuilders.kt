package com.bilal.woodworks.ui.components.viewport

import com.bilal.woodworks.domain.calc.ChoolCutAxis
import com.bilal.woodworks.domain.calc.FrameChoolJoint
import com.bilal.woodworks.domain.model.Vector3Mm
import com.google.android.filament.Engine
import com.google.android.filament.RenderableManager
import dev.romainguy.kotlin.math.Float2
import dev.romainguy.kotlin.math.Float3
import io.github.sceneview.geometries.Geometry
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

internal fun addDashedSegment3D(
    vertices: MutableList<Geometry.Vertex>,
    indices: MutableList<Int>,
    start: Float3,
    end: Float3,
    dashLenM: Float = 0.007f,
    gapLenM: Float = 0.0045f
) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val dz = end.z - start.z
    val total = sqrt(dx * dx + dy * dy + dz * dz)
    if (total < 1e-4f) return
    val step = (dashLenM + gapLenM).coerceAtLeast(0.002f)
    val ux = dx / total
    val uy = dy / total
    val uz = dz / total
    var t = 0f
    while (t < total) {
        val tEnd = min(t + dashLenM, total)
        val baseIdx = vertices.size
        vertices.add(Geometry.Vertex(position = Float3(start.x + ux * t, start.y + uy * t, start.z + uz * t)))
        vertices.add(Geometry.Vertex(position = Float3(start.x + ux * tEnd, start.y + uy * tEnd, start.z + uz * tEnd)))
        indices.add(baseIdx)
        indices.add(baseIdx + 1)
        t += step
    }
}

internal fun buildDashedChoolBoxGeometry(
    engine: Engine,
    widthM: Float,
    heightM: Float,
    depthM: Float
): Geometry {
    val hx = (widthM * 0.5f).coerceAtLeast(0.002f)
    val hy = (heightM * 0.5f).coerceAtLeast(0.002f)
    val hz = (depthM * 0.5f).coerceAtLeast(0.002f)
    val c = arrayOf(
        Float3(-hx, -hy, -hz),
        Float3(hx, -hy, -hz),
        Float3(hx, hy, -hz),
        Float3(-hx, hy, -hz),
        Float3(-hx, -hy, hz),
        Float3(hx, -hy, hz),
        Float3(hx, hy, hz),
        Float3(-hx, hy, hz)
    )
    val pairs = arrayOf(
        0 to 1, 1 to 2, 2 to 3, 3 to 0,
        4 to 5, 5 to 6, 6 to 7, 7 to 4,
        0 to 4, 1 to 5, 2 to 6, 3 to 7
    )
    val vertices = ArrayList<Geometry.Vertex>(96)
    val indices = ArrayList<Int>(96)
    pairs.forEach { (i, j) ->
        addDashedSegment3D(vertices, indices, c[i], c[j])
    }
    return Geometry.Builder(RenderableManager.PrimitiveType.LINES)
        .vertices(vertices)
        .indices(indices)
        .build(engine)
}

internal fun buildDashedShoulderRingGeometry(
    engine: Engine,
    widthM: Float,
    heightM: Float,
    depthM: Float,
    axis: ChoolCutAxis,
    directionSign: Float
): Geometry {
    val pad = 0.0015f
    val hx = (widthM * 0.5f).coerceAtLeast(0.002f)
    val hy = (heightM * 0.5f).coerceAtLeast(0.002f)
    val hz = (depthM * 0.5f).coerceAtLeast(0.002f)
    val corners: List<Float3> = when (axis) {
        ChoolCutAxis.X -> {
            val sx = if (directionSign > 0f) -hx else hx
            val py = hy + pad
            val pz = hz + pad
            listOf(Float3(sx, -py, -pz), Float3(sx, py, -pz), Float3(sx, py, pz), Float3(sx, -py, pz))
        }
        ChoolCutAxis.Y -> {
            val sy = if (directionSign > 0f) -hy else hy
            val px = hx + pad
            val pz = hz + pad
            listOf(Float3(-px, sy, -pz), Float3(px, sy, -pz), Float3(px, sy, pz), Float3(-px, sy, pz))
        }
        ChoolCutAxis.Z -> {
            val sz = if (directionSign > 0f) -hz else hz
            val px = hx + pad
            val py = hy + pad
            listOf(Float3(-px, -py, sz), Float3(px, -py, sz), Float3(px, py, sz), Float3(-px, py, sz))
        }
    }
    val vertices = ArrayList<Geometry.Vertex>(32)
    val indices = ArrayList<Int>(32)
    for (k in 0..3) {
        addDashedSegment3D(
            vertices, indices,
            corners[k], corners[(k + 1) % 4],
            dashLenM = 0.0045f, gapLenM = 0.0035f
        )
    }
    return Geometry.Builder(RenderableManager.PrimitiveType.LINES)
        .vertices(vertices)
        .indices(indices)
        .build(engine)
}

internal fun buildWireframeBoxGeometry(
    engine: Engine,
    widthM: Float,
    heightM: Float,
    depthM: Float
): Geometry {
    val hx = (widthM * 0.5f).coerceAtLeast(0.003f)
    val hy = (heightM * 0.5f).coerceAtLeast(0.003f)
    val hz = (depthM * 0.5f).coerceAtLeast(0.003f)
    val vertices = listOf(
        Geometry.Vertex(position = Float3(-hx, -hy, -hz)),
        Geometry.Vertex(position = Float3(hx, -hy, -hz)),
        Geometry.Vertex(position = Float3(hx, hy, -hz)),
        Geometry.Vertex(position = Float3(-hx, hy, -hz)),
        Geometry.Vertex(position = Float3(-hx, -hy, hz)),
        Geometry.Vertex(position = Float3(hx, -hy, hz)),
        Geometry.Vertex(position = Float3(hx, hy, hz)),
        Geometry.Vertex(position = Float3(-hx, hy, hz))
    )
    val indices = listOf(
        0, 1, 1, 2, 2, 3, 3, 0, // Back face
        4, 5, 5, 6, 6, 7, 7, 4, // Front face
        0, 4, 1, 5, 2, 6, 3, 7  // Side edges
    )
    return Geometry.Builder(RenderableManager.PrimitiveType.LINES)
        .vertices(vertices)
        .indices(indices)
        .build(engine)
}

internal fun dovetailCorners(
    widthM: Float,
    heightM: Float,
    depthM: Float,
    axis: ChoolCutAxis,
    directionSign: Float,
    neckScale: Float = 0.62f
): Array<Float3> {
    val hx = (widthM * 0.5f).coerceAtLeast(0.002f)
    val hy = (heightM * 0.5f).coerceAtLeast(0.002f)
    val hz = (depthM * 0.5f).coerceAtLeast(0.002f)
    // Shoulder plane is at -directionSign * cutHalf, tip is at +directionSign * cutHalf
    val isShoulderFirst = directionSign > 0f
    val sStart = if (isShoulderFirst) neckScale else 1f
    val sEnd = if (isShoulderFirst) 1f else neckScale
    return when (axis) {
        ChoolCutAxis.X -> arrayOf(
            Float3(-hx, -hy * sStart, -hz), Float3(-hx, hy * sStart, -hz),
            Float3(-hx, hy * sStart, hz), Float3(-hx, -hy * sStart, hz),
            Float3(hx, -hy * sEnd, -hz), Float3(hx, hy * sEnd, -hz),
            Float3(hx, hy * sEnd, hz), Float3(hx, -hy * sEnd, hz)
        )
        ChoolCutAxis.Y -> arrayOf(
            Float3(-hx * sStart, -hy, -hz), Float3(hx * sStart, -hy, -hz),
            Float3(hx * sStart, -hy, hz), Float3(-hx * sStart, -hy, hz),
            Float3(-hx * sEnd, hy, -hz), Float3(hx * sEnd, hy, -hz),
            Float3(hx * sEnd, hy, hz), Float3(-hx * sEnd, hy, hz)
        )
        ChoolCutAxis.Z -> arrayOf(
            Float3(-hx * sStart, -hy, -hz), Float3(hx * sStart, -hy, -hz),
            Float3(hx * sStart, hy, -hz), Float3(-hx * sStart, hy, -hz),
            Float3(-hx * sEnd, -hy, hz), Float3(hx * sEnd, -hy, hz),
            Float3(hx * sEnd, hy, hz), Float3(-hx * sEnd, hy, hz)
        )
    }
}

internal fun buildDashedDovetailBoxGeometry(
    engine: Engine,
    widthM: Float,
    heightM: Float,
    depthM: Float,
    axis: ChoolCutAxis,
    directionSign: Float
): Geometry {
    val c = dovetailCorners(widthM, heightM, depthM, axis, directionSign)
    val pairs = arrayOf(
        0 to 1, 1 to 2, 2 to 3, 3 to 0,
        4 to 5, 5 to 6, 6 to 7, 7 to 4,
        0 to 4, 1 to 5, 2 to 6, 3 to 7
    )
    val vertices = ArrayList<Geometry.Vertex>(96)
    val indices = ArrayList<Int>(96)
    pairs.forEach { (i, j) ->
        addDashedSegment3D(vertices, indices, c[i], c[j])
    }
    return Geometry.Builder(RenderableManager.PrimitiveType.LINES)
        .vertices(vertices)
        .indices(indices)
        .build(engine)
}

internal fun buildDovetailWireframeGeometry(
    engine: Engine,
    widthM: Float,
    heightM: Float,
    depthM: Float,
    axis: ChoolCutAxis,
    directionSign: Float
): Geometry {
    val c = dovetailCorners(widthM, heightM, depthM, axis, directionSign)
    val vertices = c.map { Geometry.Vertex(position = it) }
    val indices = listOf(
        0, 1, 1, 2, 2, 3, 3, 0,
        4, 5, 5, 6, 6, 7, 7, 4,
        0, 4, 1, 5, 2, 6, 3, 7
    )
    return Geometry.Builder(RenderableManager.PrimitiveType.LINES)
        .vertices(vertices)
        .indices(indices)
        .build(engine)
}

internal fun buildDovetailWedgeGeometry(
    engine: Engine,
    widthM: Float,
    heightM: Float,
    depthM: Float,
    axis: ChoolCutAxis,
    directionSign: Float
): Geometry {
    val c = dovetailCorners(widthM, heightM, depthM, axis, directionSign)
    val vertices = ArrayList<Geometry.Vertex>(24)
    val indices = ArrayList<Int>(36)
    val uv = Float2(0.5f, 0.5f)
    val bodyCenter = Float3(0f, 0f, 0f)

    fun addOutwardQuad(a: Float3, b: Float3, cPt: Float3, d: Float3) {
        val e1 = b - a
        val e2 = d - a
        val cx = e1.y * e2.z - e1.z * e2.y
        val cy = e1.z * e2.x - e1.x * e2.z
        val cz = e1.x * e2.y - e1.y * e2.x
        val quadCenter = (a + b + cPt + d) * 0.25f
        val toOut = quadCenter - bodyCenter
        val dot = cx * toOut.x + cy * toOut.y + cz * toOut.z
        val flip = dot < 0f
        val len = sqrt(cx * cx + cy * cy + cz * cz).coerceAtLeast(1e-6f)
        val n = if (flip) Float3(-cx / len, -cy / len, -cz / len) else Float3(cx / len, cy / len, cz / len)
        val base = vertices.size
        vertices.add(Geometry.Vertex(position = a, normal = n, uvCoordinate = uv))
        vertices.add(Geometry.Vertex(position = b, normal = n, uvCoordinate = uv))
        vertices.add(Geometry.Vertex(position = cPt, normal = n, uvCoordinate = uv))
        vertices.add(Geometry.Vertex(position = d, normal = n, uvCoordinate = uv))
        if (flip) {
            indices.add(base); indices.add(base + 3); indices.add(base + 2)
            indices.add(base); indices.add(base + 2); indices.add(base + 1)
        } else {
            indices.add(base); indices.add(base + 1); indices.add(base + 2)
            indices.add(base); indices.add(base + 2); indices.add(base + 3)
        }
    }

    // Caps + 4 side faces of prism
    addOutwardQuad(c[0], c[1], c[2], c[3])
    addOutwardQuad(c[4], c[5], c[6], c[7])
    addOutwardQuad(c[0], c[1], c[5], c[4])
    addOutwardQuad(c[1], c[2], c[6], c[5])
    addOutwardQuad(c[2], c[3], c[7], c[6])
    addOutwardQuad(c[3], c[0], c[4], c[7])

    return Geometry.Builder(RenderableManager.PrimitiveType.TRIANGLES)
        .vertices(vertices)
        .indices(indices)
        .build(engine)
}

internal fun buildThickSelectionOutlineGeometry(
    engine: Engine,
    widthM: Float,
    heightM: Float,
    depthM: Float
): Geometry {
    val hx = (widthM * 0.5f).coerceAtLeast(0.003f)
    val hy = (heightM * 0.5f).coerceAtLeast(0.003f)
    val hz = (depthM * 0.5f).coerceAtLeast(0.003f)
    val minSide = minOf(widthM, heightM, depthM).coerceAtLeast(0.006f)
    val r = (minSide * 0.016f).coerceIn(0.00045f, 0.0011f)
    val pad = 0.0007f
    val ox = hx + pad
    val oy = hy + pad
    val oz = hz + pad

    val vertices = ArrayList<Geometry.Vertex>(12 * 24)
    val indices = ArrayList<Int>(12 * 36)
    val uv = Float2(0.5f, 0.5f)

    fun addBoxBar(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float) {
        fun addFace(c: Float3, right: Float3, up: Float3, n: Float3) {
            val base = vertices.size
            vertices.add(Geometry.Vertex(position = c - right - up, normal = n, uvCoordinate = uv))
            vertices.add(Geometry.Vertex(position = c - right + up, normal = n, uvCoordinate = uv))
            vertices.add(Geometry.Vertex(position = c + right + up, normal = n, uvCoordinate = uv))
            vertices.add(Geometry.Vertex(position = c + right - up, normal = n, uvCoordinate = uv))
            indices.add(base + 3); indices.add(base + 1); indices.add(base + 0)
            indices.add(base + 3); indices.add(base + 2); indices.add(base + 1)
        }
        addFace(Float3(cx, cy, cz + sz), Float3(sx, 0f, 0f), Float3(0f, sy, 0f), Float3(0f, 0f, 1f))
        addFace(Float3(cx, cy, cz - sz), Float3(-sx, 0f, 0f), Float3(0f, sy, 0f), Float3(0f, 0f, -1f))
        addFace(Float3(cx + sx, cy, cz), Float3(0f, 0f, -sz), Float3(0f, sy, 0f), Float3(1f, 0f, 0f))
        addFace(Float3(cx - sx, cy, cz), Float3(0f, 0f, sz), Float3(0f, sy, 0f), Float3(-1f, 0f, 0f))
        addFace(Float3(cx, cy + sy, cz), Float3(sx, 0f, 0f), Float3(0f, 0f, -sz), Float3(0f, 1f, 0f))
        addFace(Float3(cx, cy - sy, cz), Float3(sx, 0f, 0f), Float3(0f, 0f, sz), Float3(0f, -1f, 0f))
    }

    // 4 edges along X
    for (sy in listOf(-oy, oy)) {
        for (sz in listOf(-oz, oz)) {
            addBoxBar(0f, sy, sz, ox + r, r, r)
        }
    }
    // 4 edges along Y
    for (sx in listOf(-ox, ox)) {
        for (sz in listOf(-oz, oz)) {
            addBoxBar(sx, 0f, sz, r, oy + r, r)
        }
    }
    // 4 edges along Z
    for (sx in listOf(-ox, ox)) {
        for (sy in listOf(-oy, oy)) {
            addBoxBar(sx, sy, 0f, r, r, oz + r)
        }
    }

    return Geometry.Builder(RenderableManager.PrimitiveType.TRIANGLES)
        .vertices(vertices)
        .indices(indices)
        .build(engine)
}

internal data class CarvedMortiseResult(
    val outerGeometry: Geometry,
    val cavityGeometry: Geometry?
)

internal fun buildCarvedMortiseGeometries(
    engine: Engine,
    bodyW: Float,
    bodyH: Float,
    bodyD: Float,
    bodyCenterMm: Vector3Mm,
    incomingJoints: List<FrameChoolJoint>
): CarvedMortiseResult {
    data class FaceHole(val u0: Float, val u1: Float, val v0: Float, val v1: Float, val depthM: Float)
    data class Rect2D(val u0: Float, val u1: Float, val v0: Float, val v1: Float)
    data class FaceSpec(
        val uDir: Float3,
        val vDir: Float3,
        val nDir: Float3,
        val halfU: Float,
        val halfV: Float,
        val faceOffset: Float,
        val inwardLimit: Float
    )

    val hx = (bodyW * 0.5f).coerceAtLeast(0.0025f)
    val hy = (bodyH * 0.5f).coerceAtLeast(0.0025f)
    val hz = (bodyD * 0.5f).coerceAtLeast(0.0025f)

    // Face indices: 0=+Z, 1=-Z, 2=+X, 3=-X, 4=+Y, 5=-Y
    val faces = arrayOf(
        FaceSpec(Float3(1f, 0f, 0f), Float3(0f, 1f, 0f), Float3(0f, 0f, 1f), hx, hy, hz, bodyD),
        FaceSpec(Float3(-1f, 0f, 0f), Float3(0f, 1f, 0f), Float3(0f, 0f, -1f), hx, hy, hz, bodyD),
        FaceSpec(Float3(0f, 0f, -1f), Float3(0f, 1f, 0f), Float3(1f, 0f, 0f), hz, hy, hx, bodyW),
        FaceSpec(Float3(0f, 0f, 1f), Float3(0f, 1f, 0f), Float3(-1f, 0f, 0f), hz, hy, hx, bodyW),
        FaceSpec(Float3(1f, 0f, 0f), Float3(0f, 0f, -1f), Float3(0f, 1f, 0f), hx, hz, hy, bodyH),
        FaceSpec(Float3(1f, 0f, 0f), Float3(0f, 0f, 1f), Float3(0f, -1f, 0f), hx, hz, hy, bodyH)
    )

    val holesByFace = Array(6) { mutableListOf<FaceHole>() }
    val clr = 0.0005f // 0.5mm clearance around tenon inside carved mortise pocket

    incomingJoints.forEach { joint ->
        val rcx = ((joint.centerMm.x - bodyCenterMm.x) / 1000.0).toFloat()
        val rcy = ((joint.centerMm.y - bodyCenterMm.y) / 1000.0).toFloat()
        val rcz = ((joint.centerMm.z - bodyCenterMm.z) / 1000.0).toFloat()
        val hsx = ((joint.sizeMm.x / 1000.0).toFloat() * 0.5f).coerceAtLeast(0.002f)
        val hsy = ((joint.sizeMm.y / 1000.0).toFloat() * 0.5f).coerceAtLeast(0.002f)
        val hsz = ((joint.sizeMm.z / 1000.0).toFloat() * 0.5f).coerceAtLeast(0.002f)

        val faceIdx: Int
        val uCenter: Float
        val vCenter: Float
        val hu: Float
        val hv: Float
        when (joint.cutAxis) {
            ChoolCutAxis.Z -> {
                faceIdx = if (joint.directionSign > 0f) 1 else 0
                uCenter = if (faceIdx == 0) rcx else -rcx
                vCenter = rcy
                hu = hsx + clr
                hv = hsy + clr
            }
            ChoolCutAxis.X -> {
                faceIdx = if (joint.directionSign > 0f) 3 else 2
                uCenter = if (faceIdx == 2) -rcz else rcz
                vCenter = rcy
                hu = hsz + clr
                hv = hsy + clr
            }
            ChoolCutAxis.Y -> {
                faceIdx = if (joint.directionSign > 0f) 5 else 4
                uCenter = rcx
                vCenter = if (faceIdx == 4) -rcz else rcz
                hu = hsx + clr
                hv = hsz + clr
            }
        }
        val spec = faces[faceIdx]
        val borderMargin = 0.0004f
        val maxU = (spec.halfU - borderMargin).coerceAtLeast(0.001f)
        val maxV = (spec.halfV - borderMargin).coerceAtLeast(0.001f)
        val u0 = (uCenter - hu).coerceIn(-maxU, maxU)
        val u1 = (uCenter + hu).coerceIn(-maxU, maxU)
        val v0 = (vCenter - hv).coerceIn(-maxV, maxV)
        val v1 = (vCenter + hv).coerceIn(-maxV, maxV)
        val maxDepth = (spec.inwardLimit - 0.002f).coerceAtLeast(0.004f)
        val depthM = ((joint.tenonDepthMm / 1000.0).toFloat() + 0.001f).coerceIn(0.004f, maxDepth)
        if (u1 - u0 > 0.002f && v1 - v0 > 0.002f) {
            holesByFace[faceIdx].add(FaceHole(u0, u1, v0, v1, depthM))
        }
    }

    val outerVerts = ArrayList<Geometry.Vertex>(96)
    val outerIdx = ArrayList<Int>(144)
    val cavityVerts = ArrayList<Geometry.Vertex>(96)
    val cavityIdx = ArrayList<Int>(144)

    fun emitQuad(
        verts: MutableList<Geometry.Vertex>,
        idxs: MutableList<Int>,
        center: Float3,
        right: Float3,
        up: Float3,
        normal: Float3,
        uv00: Float2,
        uv01: Float2,
        uv11: Float2,
        uv10: Float2
    ) {
        val base = verts.size
        verts.add(Geometry.Vertex(position = center - right - up, normal = normal, uvCoordinate = uv00))
        verts.add(Geometry.Vertex(position = center - right + up, normal = normal, uvCoordinate = uv01))
        verts.add(Geometry.Vertex(position = center + right + up, normal = normal, uvCoordinate = uv11))
        verts.add(Geometry.Vertex(position = center + right - up, normal = normal, uvCoordinate = uv10))
        idxs.add(base + 3); idxs.add(base + 1); idxs.add(base + 0)
        idxs.add(base + 3); idxs.add(base + 2); idxs.add(base + 1)
    }

    for (f in 0 until 6) {
        val spec = faces[f]
        val holes = holesByFace[f]
        var rects = listOf(Rect2D(-spec.halfU, spec.halfU, -spec.halfV, spec.halfV))
        val eps = 0.0002f
        holes.forEach { hole ->
            val next = ArrayList<Rect2D>(rects.size + 4)
            rects.forEach { r ->
                if (hole.u1 <= r.u0 + eps || hole.u0 >= r.u1 - eps || hole.v1 <= r.v0 + eps || hole.v0 >= r.v1 - eps) {
                    next.add(r)
                } else {
                    val cu0 = max(r.u0, hole.u0)
                    val cu1 = min(r.u1, hole.u1)
                    val cv0 = max(r.v0, hole.v0)
                    val cv1 = min(r.v1, hole.v1)
                    if (cu0 - r.u0 > 0.0003f) next.add(Rect2D(r.u0, cu0, r.v0, r.v1))
                    if (r.u1 - cu1 > 0.0003f) next.add(Rect2D(cu1, r.u1, r.v0, r.v1))
                    if (cu1 - cu0 > 0.0003f && cv0 - r.v0 > 0.0003f) next.add(Rect2D(cu0, cu1, r.v0, cv0))
                    if (cu1 - cu0 > 0.0003f && r.v1 - cv1 > 0.0003f) next.add(Rect2D(cu0, cu1, cv1, r.v1))
                }
            }
            rects = next
        }

        val invW = 1f / (2f * spec.halfU).coerceAtLeast(1e-4f)
        val invH = 1f / (2f * spec.halfV).coerceAtLeast(1e-4f)
        rects.forEach { r ->
            val uMid = (r.u0 + r.u1) * 0.5f
            val vMid = (r.v0 + r.v1) * 0.5f
            val hu = (r.u1 - r.u0) * 0.5f
            val hv = (r.v1 - r.v0) * 0.5f
            val center = spec.uDir * uMid + spec.vDir * vMid + spec.nDir * spec.faceOffset
            val tx0 = ((r.u0 + spec.halfU) * invW).coerceIn(0f, 1f)
            val tx1 = ((r.u1 + spec.halfU) * invW).coerceIn(0f, 1f)
            val ty0 = ((r.v0 + spec.halfV) * invH).coerceIn(0f, 1f)
            val ty1 = ((r.v1 + spec.halfV) * invH).coerceIn(0f, 1f)
            emitQuad(
                outerVerts, outerIdx,
                center = center,
                right = spec.uDir * hu,
                up = spec.vDir * hv,
                normal = spec.nDir,
                uv00 = Float2(tx0, ty0),
                uv01 = Float2(tx0, ty1),
                uv11 = Float2(tx1, ty1),
                uv10 = Float2(tx1, ty0)
            )
        }

        val flatUv = Float2(0.5f, 0.5f)
        holes.forEach { hole ->
            val uMid = (hole.u0 + hole.u1) * 0.5f
            val vMid = (hole.v0 + hole.v1) * 0.5f
            val hu = (hole.u1 - hole.u0) * 0.5f
            val hv = (hole.v1 - hole.v0) * 0.5f
            val halfD = hole.depthM * 0.5f
            val midDepth = spec.faceOffset - halfD

            // Pocket floor (facing +nDir out of hole)
            emitQuad(
                cavityVerts, cavityIdx,
                center = spec.uDir * uMid + spec.vDir * vMid + spec.nDir * (spec.faceOffset - hole.depthM),
                right = spec.uDir * hu,
                up = spec.vDir * hv,
                normal = spec.nDir,
                uv00 = flatUv, uv01 = flatUv, uv11 = flatUv, uv10 = flatUv
            )
            // Left wall (u = u0, normal = +uDir; vDir x nDir == +uDir)
            emitQuad(
                cavityVerts, cavityIdx,
                center = spec.uDir * hole.u0 + spec.vDir * vMid + spec.nDir * midDepth,
                right = spec.vDir * hv,
                up = spec.nDir * halfD,
                normal = spec.uDir,
                uv00 = flatUv, uv01 = flatUv, uv11 = flatUv, uv10 = flatUv
            )
            // Right wall (u = u1, normal = -uDir; nDir x vDir == -uDir)
            emitQuad(
                cavityVerts, cavityIdx,
                center = spec.uDir * hole.u1 + spec.vDir * vMid + spec.nDir * midDepth,
                right = spec.nDir * halfD,
                up = spec.vDir * hv,
                normal = -spec.uDir,
                uv00 = flatUv, uv01 = flatUv, uv11 = flatUv, uv10 = flatUv
            )
            // Bottom wall (v = v0, normal = +vDir; nDir x uDir == +vDir)
            emitQuad(
                cavityVerts, cavityIdx,
                center = spec.uDir * uMid + spec.vDir * hole.v0 + spec.nDir * midDepth,
                right = spec.nDir * halfD,
                up = spec.uDir * hu,
                normal = spec.vDir,
                uv00 = flatUv, uv01 = flatUv, uv11 = flatUv, uv10 = flatUv
            )
            // Top wall (v = v1, normal = -vDir; uDir x nDir == -vDir)
            emitQuad(
                cavityVerts, cavityIdx,
                center = spec.uDir * uMid + spec.vDir * hole.v1 + spec.nDir * midDepth,
                right = spec.uDir * hu,
                up = spec.nDir * halfD,
                normal = -spec.vDir,
                uv00 = flatUv, uv01 = flatUv, uv11 = flatUv, uv10 = flatUv
            )
        }
    }

    val outerGeometry = Geometry.Builder(RenderableManager.PrimitiveType.TRIANGLES)
        .vertices(outerVerts)
        .indices(outerIdx)
        .build(engine)
    val cavityGeometry = if (cavityVerts.isNotEmpty()) {
        Geometry.Builder(RenderableManager.PrimitiveType.TRIANGLES)
            .vertices(cavityVerts)
            .indices(cavityIdx)
            .build(engine)
    } else null

    return CarvedMortiseResult(outerGeometry = outerGeometry, cavityGeometry = cavityGeometry)
}

internal fun buildFloorGridGeometry(
    engine: Engine,
    halfCells: Int,
    stepM: Float,
    yM: Float,
    majorOnly: Boolean,
    majorEvery: Int
): Geometry? {
    val halfExtent = halfCells * stepM
    val vertices = ArrayList<Geometry.Vertex>((halfCells * 2 + 1) * 4)
    val indices = ArrayList<Int>((halfCells * 2 + 1) * 4)

    for (i in -halfCells..halfCells) {
        if (i == 0) continue // center lines drawn as X/Z axes or major line if needed
        val isMajor = (i % majorEvery == 0)
        if (majorOnly && !isMajor) continue
        if (!majorOnly && isMajor) continue
        val c = i * stepM
        // Line parallel to Z at x = c
        val base1 = vertices.size
        vertices.add(Geometry.Vertex(position = Float3(c, yM, -halfExtent)))
        vertices.add(Geometry.Vertex(position = Float3(c, yM, halfExtent)))
        indices.add(base1)
        indices.add(base1 + 1)
        // Line parallel to X at z = c
        val base2 = vertices.size
        vertices.add(Geometry.Vertex(position = Float3(-halfExtent, yM, c)))
        vertices.add(Geometry.Vertex(position = Float3(halfExtent, yM, c)))
        indices.add(base2)
        indices.add(base2 + 1)
    }

    if (vertices.isEmpty()) return null
    return Geometry.Builder(RenderableManager.PrimitiveType.LINES)
        .vertices(vertices)
        .indices(indices)
        .build(engine)
}

internal fun buildAxisLineGeometry(
    engine: Engine,
    start: Float3,
    end: Float3
): Geometry {
    return Geometry.Builder(RenderableManager.PrimitiveType.LINES)
        .vertices(
            listOf(
                Geometry.Vertex(position = start),
                Geometry.Vertex(position = end)
            )
        )
        .indices(listOf(0, 1))
        .build(engine)
}

internal fun isCarvedMortiseGeometry(kind: com.bilal.woodworks.domain.model.JointGeometryKind): Boolean =
    kind == com.bilal.woodworks.domain.model.JointGeometryKind.TENON_MORTISE ||
        kind == com.bilal.woodworks.domain.model.JointGeometryKind.DOVETAIL ||
        kind == com.bilal.woodworks.domain.model.JointGeometryKind.FINGER ||
        kind == com.bilal.woodworks.domain.model.JointGeometryKind.LAP ||
        kind == com.bilal.woodworks.domain.model.JointGeometryKind.DADO_GROOVE ||
        kind == com.bilal.woodworks.domain.model.JointGeometryKind.BUTTERFLY_KEY

/**
 * Builds a single merged triangle mesh containing a neat row of metallic nail or screw pins
 * (flat octagonal head at the joint seam + cylindrical shaft along [axis] toward [directionSign]).
 */
internal fun buildFastenerPinsGeometry(
    engine: Engine,
    widthM: Float,
    heightM: Float,
    depthM: Float,
    axis: ChoolCutAxis,
    directionSign: Float,
    count: Int,
    isNail: Boolean
): Geometry {
    val sign = if (directionSign >= 0f) 1f else -1f
    val axisDir: Float3
    val cutHalf: Float
    val longDir: Float3
    val longSpan: Float
    val shortDir: Float3
    val shortSpan: Float

    when (axis) {
        ChoolCutAxis.X -> {
            axisDir = Float3(sign, 0f, 0f)
            cutHalf = (widthM * 0.5f).coerceAtLeast(0.004f)
            if (heightM >= depthM) {
                longDir = Float3(0f, 1f, 0f); longSpan = heightM
                shortDir = Float3(0f, 0f, 1f); shortSpan = depthM
            } else {
                longDir = Float3(0f, 0f, 1f); longSpan = depthM
                shortDir = Float3(0f, 1f, 0f); shortSpan = heightM
            }
        }
        ChoolCutAxis.Y -> {
            axisDir = Float3(0f, sign, 0f)
            cutHalf = (heightM * 0.5f).coerceAtLeast(0.004f)
            if (widthM >= depthM) {
                longDir = Float3(1f, 0f, 0f); longSpan = widthM
                shortDir = Float3(0f, 0f, 1f); shortSpan = depthM
            } else {
                longDir = Float3(0f, 0f, 1f); longSpan = depthM
                shortDir = Float3(1f, 0f, 0f); shortSpan = widthM
            }
        }
        ChoolCutAxis.Z -> {
            axisDir = Float3(0f, 0f, sign)
            cutHalf = (depthM * 0.5f).coerceAtLeast(0.004f)
            if (widthM >= heightM) {
                longDir = Float3(1f, 0f, 0f); longSpan = widthM
                shortDir = Float3(0f, 1f, 0f); shortSpan = heightM
            } else {
                longDir = Float3(0f, 1f, 0f); longSpan = heightM
                shortDir = Float3(1f, 0f, 0f); shortSpan = widthM
            }
        }
    }

    val safeShort = shortSpan.coerceAtLeast(0.004f)
    val actualCount = count.coerceIn(2, 6)
    val headRadius = (if (isNail) 0.0026f else 0.0042f).coerceAtMost((safeShort * 0.42f).coerceAtLeast(0.0018f))
    val shaftRadius = (if (isNail) 0.0012f else 0.0019f).coerceAtMost(headRadius * 0.58f)
    val headThickness = if (isNail) 0.0013f else 0.0022f
    val shaftLen = (cutHalf * 2f).coerceIn(0.010f, 0.055f)
    val startAxial = -cutHalf - 0.0004f
    val endHeadAxial = startAxial + headThickness
    val endShaftAxial = startAxial + shaftLen
    val edgeInset = (safeShort * 0.35f).coerceAtMost(0.025f)
    val usableHalf = (longSpan * 0.5f - edgeInset).coerceAtLeast(0.003f)

    val sides = 8
    val vertices = ArrayList<Geometry.Vertex>(actualCount * sides * 12)
    val indices = ArrayList<Int>(actualCount * sides * 18)
    val uv = Float2(0.5f, 0.5f)

    fun addTriOutward(a: Float3, b: Float3, c: Float3, refCenter: Float3) {
        val e1 = b - a
        val e2 = c - a
        val nx = e1.y * e2.z - e1.z * e2.y
        val ny = e1.z * e2.x - e1.x * e2.z
        val nz = e1.x * e2.y - e1.y * e2.x
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-6f)
        val triCenter = (a + b + c) * (1f / 3f)
        val toOut = triCenter - refCenter
        val flip = (nx * toOut.x + ny * toOut.y + nz * toOut.z) < 0f
        val n = if (flip) Float3(-nx / len, -ny / len, -nz / len) else Float3(nx / len, ny / len, nz / len)
        val base = vertices.size
        vertices.add(Geometry.Vertex(position = a, normal = n, uvCoordinate = uv))
        vertices.add(Geometry.Vertex(position = b, normal = n, uvCoordinate = uv))
        vertices.add(Geometry.Vertex(position = c, normal = n, uvCoordinate = uv))
        if (flip) {
            indices.add(base); indices.add(base + 2); indices.add(base + 1)
        } else {
            indices.add(base); indices.add(base + 1); indices.add(base + 2)
        }
    }

    fun addCylinder(offsetLong: Float, a0: Float, a1: Float, radius: Float) {
        val baseOffset = longDir * offsetLong
        val c0 = baseOffset + axisDir * a0
        val c1 = baseOffset + axisDir * a1
        val mid = (c0 + c1) * 0.5f
        for (s in 0 until sides) {
            val th0 = (2.0 * PI * s / sides).toFloat()
            val th1 = (2.0 * PI * ((s + 1) % sides) / sides).toFloat()
            val r0 = (shortDir * cos(th0) + longDir * sin(th0)) * radius
            val r1 = (shortDir * cos(th1) + longDir * sin(th1)) * radius
            val p00 = c0 + r0
            val p01 = c0 + r1
            val p10 = c1 + r0
            val p11 = c1 + r1
            // Side quad
            addTriOutward(p00, p01, p11, mid)
            addTriOutward(p00, p11, p10, mid)
            // Bottom cap
            addTriOutward(c0, p01, p00, mid)
            // Top cap
            addTriOutward(c1, p10, p11, mid)
        }
    }

    for (i in 0 until actualCount) {
        val frac = if (actualCount == 1) 0f else (i.toFloat() / (actualCount - 1).toFloat())
        val longPos = -usableHalf + 2f * usableHalf * frac
        // Head at shoulder face
        addCylinder(longPos, startAxial, endHeadAxial, headRadius)
        // Shaft extending into receiving part
        addCylinder(longPos, endHeadAxial, endShaftAxial, shaftRadius)
    }

    return Geometry.Builder(RenderableManager.PrimitiveType.TRIANGLES)
        .vertices(vertices)
        .indices(indices)
        .build(engine)
}
