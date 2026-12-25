package com.bilal.woodworks.ui.components

import com.bilal.woodworks.domain.ar.ArUnits
import com.bilal.woodworks.domain.model.TableTopShape
import com.bilal.woodworks.domain.model.WoodPart
import com.google.android.filament.Engine
import com.google.android.filament.RenderableManager
import dev.romainguy.kotlin.math.Float2
import dev.romainguy.kotlin.math.Float3
import io.github.sceneview.geometries.Geometry
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Generates lit, wood-grain-UV-mapped 3D extruded plank geometries for shaped tabletops and boards
 * (`ROUNDED_CORNER`, `OVAL`, `CHAMFERED`, `SEMI_ROUND`) using SceneView's [Geometry.Builder].
 *
 * The 2D profile lies in the local XZ plane (`widthM` along X, `depthM` along Z) and extrudes
 * along local Y (`heightM`), matching [CubeNode] bounding dimensions identically.
 * Returns `null` for [TableTopShape.RECTANGLE] so callers keep using the ultra-fast [CubeNode].
 */
object Shape3DMeshBuilder {

    /** Helper returning the effective profile for a part (falls back cleanly for flat horizontal planks). */
    fun shouldUseShapedGeometry(part: WoodPart): Boolean {
        return when (part.shapeProfile) {
            TableTopShape.RECTANGLE -> false
            TableTopShape.ROUNDED_CORNER -> part.cornerRadiusMm >= 2.0
            TableTopShape.OVAL,
            TableTopShape.CHAMFERED,
            TableTopShape.SEMI_ROUND -> true
        }
    }

    /**
     * Builds a 2D outline polygon in CCW order in the XZ plane (centered at 0,0).
     * Shared by both 3D mesh extrusion and unit checks / 2D preview math.
     */
    fun buildProfilePolygonXz(
        widthM: Float,
        depthM: Float,
        shape: TableTopShape,
        cornerRadiusM: Float,
        arcSegments: Int = 10
    ): List<Pair<Float, Float>> {
        val hw = widthM * 0.5f
        val hd = depthM * 0.5f
        val maxR = minOf(hw, hd).coerceAtLeast(0.001f)
        val r = cornerRadiusM.coerceIn(0.0f, maxR)

        return when (shape) {
            TableTopShape.RECTANGLE -> listOf(
                -hw to -hd,
                hw to -hd,
                hw to hd,
                -hw to hd
            )

            TableTopShape.CHAMFERED -> {
                val c = r.coerceAtLeast(maxR * 0.08f).coerceAtMost(maxR * 0.92f)
                listOf(
                    (-hw + c) to -hd,
                    (hw - c) to -hd,
                    hw to (-hd + c),
                    hw to (hd - c),
                    (hw - c) to hd,
                    (-hw + c) to hd,
                    -hw to (hd - c),
                    -hw to (-hd + c)
                )
            }

            TableTopShape.OVAL -> {
                val totalSegs = (arcSegments * 4).coerceIn(24, 64)
                List(totalSegs) { i ->
                    val angle = (2.0 * PI * i / totalSegs).toFloat()
                    (cos(angle) * hw) to (sin(angle) * hd)
                }
            }

            TableTopShape.ROUNDED_CORNER -> {
                if (r <= 0.002f) {
                    listOf(-hw to -hd, hw to -hd, hw to hd, -hw to hd)
                } else {
                    val pts = ArrayList<Pair<Float, Float>>(4 * (arcSegments + 1))
                    // 4 corners CCW in XZ when looking from +Y down: (-Z is back, +Z is front)
                    // Corner centers: (hw-r, -hd+r), (hw-r, hd-r), (-hw+r, hd-r), (-hw+r, -hd+r)
                    appendArc(pts, hw - r, -hd + r, r, -90f, 0f, arcSegments)
                    appendArc(pts, hw - r, hd - r, r, 0f, 90f, arcSegments)
                    appendArc(pts, -hw + r, hd - r, r, 90f, 180f, arcSegments)
                    appendArc(pts, -hw + r, -hd + r, r, 180f, 270f, arcSegments)
                    pts
                }
            }

            TableTopShape.SEMI_ROUND -> {
                // Flat back edge (z = -hd), smooth rounded front corners / half-circle edge (+Z side)
                val frontR = r.coerceAtLeast(minOf(hw, depthM * 0.55f)).coerceAtMost(maxR)
                val pts = ArrayList<Pair<Float, Float>>(2 + 2 * (arcSegments + 1))
                pts.add(-hw to -hd)
                pts.add(hw to -hd)
                appendArc(pts, hw - frontR, hd - frontR, frontR, 0f, 90f, arcSegments)
                appendArc(pts, -hw + frontR, hd - frontR, frontR, 90f, 180f, arcSegments)
                pts
            }
        }
    }

    private fun appendArc(
        out: MutableList<Pair<Float, Float>>,
        cx: Float,
        cz: Float,
        r: Float,
        startDeg: Float,
        endDeg: Float,
        segments: Int
    ) {
        val segs = segments.coerceAtLeast(4)
        for (i in 0..segs) {
            val deg = startDeg + (endDeg - startDeg) * (i.toFloat() / segs.toFloat())
            val rad = Math.toRadians(deg.toDouble())
            out.add((cx + cos(rad).toFloat() * r) to (cz + sin(rad).toFloat() * r))
        }
    }

    /**
     * Builds an extruded solid [Geometry] for [part] using its local axis mapping.
     * Note: for a flat horizontal tabletop (`rotationDeg.rx == 90`), the plank thickness is
     * along local Z while [widthM] x [depthM] span XY — so we detect the thinnest axis automatically
     * and extrude cleanly along it!
     */
    fun buildExtrudedGeometryForPart(
        engine: Engine,
        part: WoodPart,
        bodyW: Float,
        bodyH: Float,
        bodyD: Float
    ): Geometry? {
        if (!shouldUseShapedGeometry(part)) return null
        val rMeters = ArUnits.mmToM(part.cornerRadiusMm)

        // Identify the thinnest dimension (plank thickness) so both generated & Scratch Studio planks work!
        return runCatching {
            when {
                bodyH <= bodyW && bodyH <= bodyD -> {
                    // Extrude along Y (standard horizontal tabletop in world axes)
                    val poly = buildProfilePolygonXz(bodyW, bodyD, part.shapeProfile, rMeters)
                    buildExtrudedAlongY(engine, poly, bodyW, bodyH, bodyD)
                }
                bodyD <= bodyW && bodyD <= bodyH -> {
                    // Extrude along Z (e.g. local-space rotated top board before Rx=90)
                    val poly = buildProfilePolygonXz(bodyW, bodyH, part.shapeProfile, rMeters)
                    buildExtrudedAlongZ(engine, poly, bodyW, bodyH, bodyD)
                }
                else -> {
                    val poly = buildProfilePolygonXz(bodyD, bodyH, part.shapeProfile, rMeters)
                    buildExtrudedAlongX(engine, poly, bodyW, bodyH, bodyD)
                }
            }
        }.getOrNull()
    }

    private fun buildExtrudedAlongY(
        engine: Engine,
        poly: List<Pair<Float, Float>>,
        w: Float,
        h: Float,
        d: Float
    ): Geometry {
        val verts = ArrayList<Geometry.Vertex>(poly.size * 6)
        val idxs = ArrayList<Int>(poly.size * 12)
        val halfH = h * 0.5f
        val invW = 1f / w.coerceAtLeast(1e-4f)
        val invD = 1f / d.coerceAtLeast(1e-4f)

        // Top cap (+Y normal, CCW when viewed from above means reversed winding in (x,z) right-handed Y-up)
        val topCenterIdx = verts.size
        verts.add(Geometry.Vertex(Float3(0f, halfH, 0f), Float3(0f, 1f, 0f), Float2(0.5f, 0.5f)))
        poly.forEach { (x, z) ->
            verts.add(
                Geometry.Vertex(
                    position = Float3(x, halfH, z),
                    normal = Float3(0f, 1f, 0f),
                    uvCoordinate = Float2((x + w * 0.5f) * invW, (z + d * 0.5f) * invD)
                )
            )
        }
        val n = poly.size
        for (i in 0 until n) {
            val next = (i + 1) % n
            idxs.add(topCenterIdx)
            idxs.add(topCenterIdx + 1 + next)
            idxs.add(topCenterIdx + 1 + i)
        }

        // Bottom cap (-Y normal)
        val botCenterIdx = verts.size
        verts.add(Geometry.Vertex(Float3(0f, -halfH, 0f), Float3(0f, -1f, 0f), Float2(0.5f, 0.5f)))
        poly.forEach { (x, z) ->
            verts.add(
                Geometry.Vertex(
                    position = Float3(x, -halfH, z),
                    normal = Float3(0f, -1f, 0f),
                    uvCoordinate = Float2((x + w * 0.5f) * invW, (z + d * 0.5f) * invD)
                )
            )
        }
        for (i in 0 until n) {
            val next = (i + 1) % n
            idxs.add(botCenterIdx)
            idxs.add(botCenterIdx + 1 + i)
            idxs.add(botCenterIdx + 1 + next)
        }

        // Side skirt walls with crisp outward normals
        var uAccum = 0f
        for (i in 0 until n) {
            val (x0, z0) = poly[i]
            val (x1, z1) = poly[(i + 1) % n]
            val dx = x1 - x0
            val dz = z1 - z0
            val segLen = kotlin.math.sqrt(dx * dx + dz * dz).coerceAtLeast(1e-5f)
            // Outward normal for clockwise-in-Y-up / CCW-in-XZ screen polygon
            val nx = dz / segLen
            val nz = -dx / segLen
            val norm = Float3(nx, 0f, nz)
            val u0 = uAccum
            uAccum += segLen * invW
            val u1 = uAccum
            val base = verts.size
            verts.add(Geometry.Vertex(Float3(x0, halfH, z0), norm, Float2(u0, 1f)))
            verts.add(Geometry.Vertex(Float3(x1, halfH, z1), norm, Float2(u1, 1f)))
            verts.add(Geometry.Vertex(Float3(x1, -halfH, z1), norm, Float2(u1, 0f)))
            verts.add(Geometry.Vertex(Float3(x0, -halfH, z0), norm, Float2(u0, 0f)))
            idxs.add(base); idxs.add(base + 1); idxs.add(base + 2)
            idxs.add(base); idxs.add(base + 2); idxs.add(base + 3)
        }

        return Geometry.Builder(RenderableManager.PrimitiveType.TRIANGLES)
            .vertices(verts)
            .indices(idxs)
            .build(engine)
    }

    private fun buildExtrudedAlongZ(
        engine: Engine,
        poly: List<Pair<Float, Float>>,
        w: Float,
        h: Float,
        d: Float
    ): Geometry {
        val verts = ArrayList<Geometry.Vertex>(poly.size * 6)
        val idxs = ArrayList<Int>(poly.size * 12)
        val halfD = d * 0.5f
        val invW = 1f / w.coerceAtLeast(1e-4f)
        val invH = 1f / h.coerceAtLeast(1e-4f)
        val n = poly.size

        // Front (+Z)
        val fCenter = verts.size
        verts.add(Geometry.Vertex(Float3(0f, 0f, halfD), Float3(0f, 0f, 1f), Float2(0.5f, 0.5f)))
        poly.forEach { (x, y) ->
            verts.add(Geometry.Vertex(Float3(x, y, halfD), Float3(0f, 0f, 1f), Float2((x + w * 0.5f) * invW, (y + h * 0.5f) * invH)))
        }
        for (i in 0 until n) {
            val next = (i + 1) % n
            idxs.add(fCenter); idxs.add(fCenter + 1 + i); idxs.add(fCenter + 1 + next)
        }

        // Back (-Z)
        val bCenter = verts.size
        verts.add(Geometry.Vertex(Float3(0f, 0f, -halfD), Float3(0f, 0f, -1f), Float2(0.5f, 0.5f)))
        poly.forEach { (x, y) ->
            verts.add(Geometry.Vertex(Float3(x, y, -halfD), Float3(0f, 0f, -1f), Float2((x + w * 0.5f) * invW, (y + h * 0.5f) * invH)))
        }
        for (i in 0 until n) {
            val next = (i + 1) % n
            idxs.add(bCenter); idxs.add(bCenter + 1 + next); idxs.add(bCenter + 1 + i)
        }

        var uAccum = 0f
        for (i in 0 until n) {
            val (x0, y0) = poly[i]
            val (x1, y1) = poly[(i + 1) % n]
            val dx = x1 - x0
            val dy = y1 - y0
            val segLen = kotlin.math.sqrt(dx * dx + dy * dy).coerceAtLeast(1e-5f)
            val norm = Float3(dy / segLen, -dx / segLen, 0f)
            val u0 = uAccum
            uAccum += segLen * invW
            val u1 = uAccum
            val base = verts.size
            verts.add(Geometry.Vertex(Float3(x0, y0, halfD), norm, Float2(u0, 1f)))
            verts.add(Geometry.Vertex(Float3(x0, y0, -halfD), norm, Float2(u0, 0f)))
            verts.add(Geometry.Vertex(Float3(x1, y1, -halfD), norm, Float2(u1, 0f)))
            verts.add(Geometry.Vertex(Float3(x1, y1, halfD), norm, Float2(u1, 1f)))
            idxs.add(base); idxs.add(base + 1); idxs.add(base + 2)
            idxs.add(base); idxs.add(base + 2); idxs.add(base + 3)
        }

        return Geometry.Builder(RenderableManager.PrimitiveType.TRIANGLES)
            .vertices(verts)
            .indices(idxs)
            .build(engine)
    }

    private fun buildExtrudedAlongX(
        engine: Engine,
        poly: List<Pair<Float, Float>>,
        w: Float,
        h: Float,
        d: Float
    ): Geometry {
        val verts = ArrayList<Geometry.Vertex>(poly.size * 6)
        val idxs = ArrayList<Int>(poly.size * 12)
        val halfW = w * 0.5f
        val invD = 1f / d.coerceAtLeast(1e-4f)
        val invH = 1f / h.coerceAtLeast(1e-4f)
        val n = poly.size

        // Right (+X)
        val rCenter = verts.size
        verts.add(Geometry.Vertex(Float3(halfW, 0f, 0f), Float3(1f, 0f, 0f), Float2(0.5f, 0.5f)))
        poly.forEach { (z, y) ->
            verts.add(Geometry.Vertex(Float3(halfW, y, z), Float3(1f, 0f, 0f), Float2((z + d * 0.5f) * invD, (y + h * 0.5f) * invH)))
        }
        for (i in 0 until n) {
            val next = (i + 1) % n
            idxs.add(rCenter); idxs.add(rCenter + 1 + next); idxs.add(rCenter + 1 + i)
        }

        // Left (-X)
        val lCenter = verts.size
        verts.add(Geometry.Vertex(Float3(-halfW, 0f, 0f), Float3(-1f, 0f, 0f), Float2(0.5f, 0.5f)))
        poly.forEach { (z, y) ->
            verts.add(Geometry.Vertex(Float3(-halfW, y, z), Float3(-1f, 0f, 0f), Float2((z + d * 0.5f) * invD, (y + h * 0.5f) * invH)))
        }
        for (i in 0 until n) {
            val next = (i + 1) % n
            idxs.add(lCenter); idxs.add(lCenter + 1 + i); idxs.add(lCenter + 1 + next)
        }

        var uAccum = 0f
        for (i in 0 until n) {
            val (z0, y0) = poly[i]
            val (z1, y1) = poly[(i + 1) % n]
            val dz = z1 - z0
            val dy = y1 - y0
            val segLen = kotlin.math.sqrt(dz * dz + dy * dy).coerceAtLeast(1e-5f)
            val norm = Float3(0f, -dz / segLen, dy / segLen)
            val u0 = uAccum
            uAccum += segLen * invD
            val u1 = uAccum
            val base = verts.size
            verts.add(Geometry.Vertex(Float3(halfW, y0, z0), norm, Float2(u0, 1f)))
            verts.add(Geometry.Vertex(Float3(-halfW, y0, z0), norm, Float2(u0, 0f)))
            verts.add(Geometry.Vertex(Float3(-halfW, y1, z1), norm, Float2(u1, 0f)))
            verts.add(Geometry.Vertex(Float3(halfW, y1, z1), norm, Float2(u1, 1f)))
            idxs.add(base); idxs.add(base + 1); idxs.add(base + 2)
            idxs.add(base); idxs.add(base + 2); idxs.add(base + 3)
        }

        return Geometry.Builder(RenderableManager.PrimitiveType.TRIANGLES)
            .vertices(verts)
            .indices(idxs)
            .build(engine)
    }
}
