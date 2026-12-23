package com.bilal.woodworks.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import com.bilal.woodworks.data.repository.AppJson
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.MaterialCategory
import com.bilal.woodworks.domain.model.Vector3Mm
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.templates.FreeDesignEngine
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Renders an occlusion-correct 3/4 isometric 3D preview using a per-pixel software Z-buffer
 * directly from a design's actual parts, dimensions, orientations, and material colors.
 * Eliminates painter's-algorithm overlap glitches on cabinets, shelves, doors, and joinery.
 */
fun renderDesignPreviewBitmap(
    designJson: String,
    ratesMap: Map<String, MaterialRateInfo> = emptyMap(),
    widthPx: Int = 400,
    heightPx: Int = 296,
    isDark: Boolean = true
): Bitmap? {
    val design = runCatching { AppJson.decodeFromString<DesignModel>(designJson) }.getOrNull()
        ?: return null
    val parts = design.parts
    if (parts.isEmpty()) return null

    val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)

    // Warm studio gradient backdrop matching Light/Dark theme
    val bgTop = if (isDark) AndroidColor.parseColor("#2B2219") else AndroidColor.parseColor("#F5ECE0")
    val bgBottom = if (isDark) AndroidColor.parseColor("#18120C") else AndroidColor.parseColor("#E6D5BF")
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(0f, 0f, 0f, heightPx.toFloat(), bgTop, bgBottom, Shader.TileMode.CLAMP)
    }
    canvas.drawRect(0f, 0f, widthPx.toFloat(), heightPx.toFloat(), bgPaint)

    // Classic 3/4 architectural furniture angle: Front (+Z), Right (+X), Top (+Y)
    val yawRad = Math.toRadians(32.0)
    val pitchRad = Math.toRadians(22.0)
    val cosY = cos(yawRad)
    val sinY = sin(yawRad)
    val cosP = cos(pitchRad)
    val sinP = sin(pitchRad)

    // Right-handed camera basis: right × up == forward (toward camera)
    val rx = cosY; val ry = 0.0; val rz = -sinY
    val ux = -sinY * sinP; val uy = cosP; val uz = -cosY * sinP
    val fx = sinY * cosP; val fy = sinP; val fz = cosY * cosP

    // Normalized studio key light (upper front-right) + gentle left rim light
    val lx = 0.44; val ly = 0.78; val lz = 0.44
    val lLen = sqrt(lx * lx + ly * ly + lz * lz)
    val nLx = lx / lLen; val nLy = ly / lLen; val nLz = lz / lLen

    val rmx = -0.62; val rmy = 0.25; val rmz = 0.45
    val rmLen = sqrt(rmx * rmx + rmy * rmy + rmz * rmz)
    val nRx = rmx / rmLen; val nRy = rmy / rmLen; val nRz = rmz / rmLen

    data class BoxWorld(val part: WoodPart, val corners: Array<Vector3Mm>)

    var minX = Double.POSITIVE_INFINITY
    var maxX = Double.NEGATIVE_INFINITY
    var minY = Double.POSITIVE_INFINITY
    var maxY = Double.NEGATIVE_INFINITY
    var minZ = Double.POSITIVE_INFINITY
    var maxZ = Double.NEGATIVE_INFINITY

    val boxWorlds = ArrayList<BoxWorld>(parts.size)
    for (part in parts) {
        val base = FreeDesignEngine.resolveBaseBoxDimsMm(part)
        val hx = base.widthX.coerceAtLeast(1.0) * 0.5
        val hy = base.heightY.coerceAtLeast(1.0) * 0.5
        val hz = base.depthZ.coerceAtLeast(1.0) * 0.5
        val t = part.tiltRotationDeg
        val hasTilt = abs(t.rx) >= 0.05 || abs(t.ry) >= 0.05 || abs(t.rz) >= 0.05
        val quat = if (hasTilt) FreeDesignEngine.eulerDegToQuat(t.rx, t.ry, t.rz) else null
        val p = part.positionMm

        val corners = Array(8) { idx ->
            val sx = if ((idx and 1) != 0) hx else -hx
            val sy = if ((idx and 2) != 0) hy else -hy
            val sz = if ((idx and 4) != 0) hz else -hz
            val rot = if (quat != null) FreeDesignEngine.rotateVecByQuat(quat, sx, sy, sz) else Vector3Mm(sx, sy, sz)
            val wx = p.x + rot.x
            val wy = p.y + rot.y
            val wz = p.z + rot.z
            if (wx < minX) minX = wx
            if (wx > maxX) maxX = wx
            if (wy < minY) minY = wy
            if (wy > maxY) maxY = wy
            if (wz < minZ) minZ = wz
            if (wz > maxZ) maxZ = wz
            Vector3Mm(wx, wy, wz)
        }
        boxWorlds.add(BoxWorld(part, corners))
    }

    val centerX = (minX + maxX) * 0.5
    val centerY = (minY + maxY) * 0.5
    val centerZ = (minZ + maxZ) * 0.5
    val maxSpan = maxOf(maxX - minX, maxY - minY, maxZ - minZ).coerceAtLeast(100.0)

    var projMinX = Double.POSITIVE_INFINITY
    var projMaxX = Double.NEGATIVE_INFINITY
    var projMinY = Double.POSITIVE_INFINITY
    var projMaxY = Double.NEGATIVE_INFINITY

    for (bw in boxWorlds) {
        for (c in bw.corners) {
            val dx = c.x - centerX
            val dy = c.y - centerY
            val dz = c.z - centerZ
            val sx = dx * rx + dy * ry + dz * rz
            val sy = dx * ux + dy * uy + dz * uz
            if (sx < projMinX) projMinX = sx
            if (sx > projMaxX) projMaxX = sx
            if (sy < projMinY) projMinY = sy
            if (sy > projMaxY) projMaxY = sy
        }
    }

    val spanX = (projMaxX - projMinX).coerceAtLeast(10.0)
    val spanY = (projMaxY - projMinY).coerceAtLeast(10.0)
    val padX = widthPx * 0.13
    val padY = heightPx * 0.13
    val scale = min((widthPx - padX * 2) / spanX, (heightPx - padY * 2) / spanY).toFloat()
    val midSX = (projMinX + projMaxX) * 0.5
    val midSY = (projMinY + projMaxY) * 0.5
    val screenCX = widthPx * 0.5f
    val screenCY = heightPx * 0.50f

    // Returns (screenX, screenY, cameraDepthZ) where larger Z is closer to the camera
    fun project3(c: Vector3Mm): Triple<Float, Float, Float> {
        val dx = c.x - centerX
        val dy = c.y - centerY
        val dz = c.z - centerZ
        val sx = ((dx * rx + dy * ry + dz * rz - midSX) * scale + screenCX).toFloat()
        val sy = (screenCY - (dx * ux + dy * uy + dz * uz - midSY) * scale).toFloat()
        val sz = (dx * fx + dy * fy + dz * fz).toFloat()
        return Triple(sx, sy, sz)
    }

    // Subtle ground grid beneath the furniture (always behind the Z-buffered model)
    val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isDark) AndroidColor.argb(38, 232, 163, 61) else AndroidColor.argb(42, 122, 74, 37)
        strokeWidth = 1f
        style = Paint.Style.STROKE
    }
    val gridMargin = max(maxX - minX, maxZ - minZ) * 0.25 + 60.0
    val gx0 = minX - gridMargin
    val gx1 = maxX + gridMargin
    val gz0 = minZ - gridMargin
    val gz1 = maxZ + gridMargin
    val gridSteps = 4
    for (i in 0..gridSteps) {
        val t = i.toDouble() / gridSteps
        val gx = gx0 + (gx1 - gx0) * t
        val pA = project3(Vector3Mm(gx, minY, gz0))
        val pB = project3(Vector3Mm(gx, minY, gz1))
        canvas.drawLine(pA.first, pA.second, pB.first, pB.second, gridPaint)

        val gz = gz0 + (gz1 - gz0) * t
        val pC = project3(Vector3Mm(gx0, minY, gz))
        val pD = project3(Vector3Mm(gx1, minY, gz))
        canvas.drawLine(pC.first, pC.second, pD.first, pD.second, gridPaint)
    }

    // Soft cast floor shadow rectangle
    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isDark) AndroidColor.argb(85, 0, 0, 0) else AndroidColor.argb(46, 46, 31, 20)
        style = Paint.Style.FILL
    }
    val sh1 = project3(Vector3Mm(minX, minY, minZ))
    val sh2 = project3(Vector3Mm(maxX, minY, minZ))
    val sh3 = project3(Vector3Mm(maxX, minY, maxZ))
    val sh4 = project3(Vector3Mm(minX, minY, maxZ))
    canvas.drawPath(
        Path().apply {
            moveTo(sh1.first, sh1.second)
            lineTo(sh2.first, sh2.second)
            lineTo(sh3.first, sh3.second)
            lineTo(sh4.first, sh4.second)
            close()
        },
        shadowPaint
    )

    // True per-pixel software Z-buffer for the 3D furniture model
    val pixelCount = widthPx * heightPx
    val pixels = IntArray(pixelCount)
    val zBuf = FloatArray(pixelCount) { Float.NEGATIVE_INFINITY }

    fun blendAlphaOver(dst: Int, srcR: Int, srcG: Int, srcB: Int, srcA: Int): Int {
        val dstA = (dst ushr 24) and 0xFF
        val a = srcA / 255f
        if (dstA == 0) {
            return AndroidColor.argb(srcA, srcR, srcG, srcB)
        }
        val dR = (dst ushr 16) and 0xFF
        val dG = (dst ushr 8) and 0xFF
        val dB = dst and 0xFF
        val oA = (srcA + dstA * (1f - a)).toInt().coerceIn(0, 255)
        val oR = (srcR * a + dR * (1f - a)).toInt().coerceIn(0, 255)
        val oG = (srcG * a + dG * (1f - a)).toInt().coerceIn(0, 255)
        val oB = (srcB * a + dB * (1f - a)).toInt().coerceIn(0, 255)
        return AndroidColor.argb(oA, oR, oG, oB)
    }

    fun rasterizeTri(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        r: Int, g: Int, b: Int, a: Int,
        writeZ: Boolean
    ) {
        val area = (x1 - x0) * (y2 - y0) - (y1 - y0) * (x2 - x0)
        if (abs(area) < 0.01f) return
        val invArea = 1f / area

        val bx0 = max(0, floor(minOf(x0, x1, x2)).toInt())
        val bx1 = min(widthPx - 1, ceil(maxOf(x0, x1, x2)).toInt())
        val by0 = max(0, floor(minOf(y0, y1, y2)).toInt())
        val by1 = min(heightPx - 1, ceil(maxOf(y0, y1, y2)).toInt())

        val opaqueColor = if (a >= 255) AndroidColor.argb(255, r, g, b) else 0

        for (py in by0..by1) {
            val rowOffset = py * widthPx
            val cy = py + 0.5f
            for (px in bx0..bx1) {
                val cx = px + 0.5f
                val w0 = ((x1 - cx) * (y2 - cy) - (y1 - cy) * (x2 - cx)) * invArea
                val w1 = ((x2 - cx) * (y0 - cy) - (y2 - cy) * (x0 - cx)) * invArea
                val w2 = 1f - w0 - w1
                if (w0 >= -0.0005f && w1 >= -0.0005f && w2 >= -0.0005f) {
                    val z = w0 * z0 + w1 * z1 + w2 * z2
                    val idx = rowOffset + px
                    if (z > zBuf[idx]) {
                        if (writeZ) {
                            zBuf[idx] = z
                            pixels[idx] = opaqueColor
                        } else {
                            pixels[idx] = blendAlphaOver(pixels[idx], r, g, b, a)
                        }
                    }
                }
            }
        }
    }

    val edgeBias = (maxSpan * 0.0018).toFloat()

    fun drawDepthTestedLine(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        r: Int, g: Int, b: Int, a: Int,
        writeZ: Boolean
    ) {
        val dx = x1 - x0
        val dy = y1 - y0
        val steps = max(abs(dx), abs(dy)).toInt().coerceAtLeast(1)
        val sx = dx / steps
        val sy = dy / steps
        val sz = (z1 - z0) / steps
        var x = x0
        var y = y0
        var z = z0 + edgeBias
        for (i in 0..steps) {
            val ix = x.toInt()
            val iy = y.toInt()
            if (ix in 0 until widthPx && iy in 0 until heightPx) {
                val idx = iy * widthPx + ix
                if (z >= zBuf[idx]) {
                    pixels[idx] = blendAlphaOver(pixels[idx], r, g, b, a)
                    if (writeZ) {
                        // Do not pull Z forward permanently above adjacent surfaces
                    }
                }
            }
            x += sx
            y += sy
            z += sz
        }
    }

    val faceIndices = arrayOf(
        intArrayOf(4, 5, 7, 6), // Front (+Z)
        intArrayOf(1, 0, 2, 3), // Back (-Z)
        intArrayOf(5, 1, 3, 7), // Right (+X)
        intArrayOf(0, 4, 6, 2), // Left (-X)
        intArrayOf(6, 7, 3, 2), // Top (+Y)
        intArrayOf(0, 1, 5, 4)  // Bottom (-Y)
    )

    data class PendingEdge(
        val pA: Triple<Float, Float, Float>,
        val pB: Triple<Float, Float, Float>
    )

    val opaqueEdges = ArrayList<PendingEdge>(boxWorlds.size * 12)
    val glassBoxes = ArrayList<BoxWorld>()

    val edgeR = if (isDark) 18 else 42
    val edgeG = if (isDark) 13 else 28
    val edgeB = if (isDark) 9 else 18

    // Pass 1: Opaque parts (write directly into Z-buffer)
    for (bw in boxWorlds) {
        val part = bw.part
        if (part.materialCategory == MaterialCategory.GLASS) {
            glassBoxes.add(bw)
            continue
        }
        val c = bw.corners
        val baseHex = part.customColorHex
            ?: ratesMap[part.materialId]?.colorHex
            ?: MaterialColorCatalog.factoryDefaultHex(part.materialId, part.materialCategory)
        val rBase = ((baseHex shr 16) and 0xFF).toInt()
        val gBase = ((baseHex shr 8) and 0xFF).toInt()
        val bBase = (baseHex and 0xFF).toInt()
        val alpha = 255

        for (fi in faceIndices) {
            val a = c[fi[0]]
            val b = c[fi[1]]
            val d = c[fi[3]]
            val e1x = b.x - a.x; val e1y = b.y - a.y; val e1z = b.z - a.z
            val e2x = d.x - a.x; val e2y = d.y - a.y; val e2z = d.z - a.z
            val nx = e1y * e2z - e1z * e2y
            val ny = e1z * e2x - e1x * e2z
            val nz = e1x * e2y - e1y * e2x
            val nLen = sqrt(nx * nx + ny * ny + nz * nz)
            if (nLen < 1e-6) continue
            val unx = nx / nLen; val uny = ny / nLen; val unz = nz / nLen

            // Backface cull
            if (unx * fx + uny * fy + unz * fz <= 0.0) continue

            val keyDiff = (unx * nLx + uny * nLy + unz * nLz).coerceAtLeast(0.0)
            val rimDiff = (unx * nRx + uny * nRy + unz * nRz).coerceAtLeast(0.0)
            val shade = (0.50 + 0.48 * keyDiff + 0.14 * rimDiff).coerceIn(0.42, 1.15)
            val fr = (rBase * shade).toInt().coerceIn(0, 255)
            val fg = (gBase * shade).toInt().coerceIn(0, 255)
            val fb = (bBase * shade).toInt().coerceIn(0, 255)

            val p0 = project3(c[fi[0]])
            val p1 = project3(c[fi[1]])
            val p2 = project3(c[fi[2]])
            val p3 = project3(c[fi[3]])

            rasterizeTri(
                p0.first, p0.second, p0.third,
                p1.first, p1.second, p1.third,
                p2.first, p2.second, p2.third,
                fr, fg, fb, alpha,
                writeZ = alpha >= 255
            )
            rasterizeTri(
                p0.first, p0.second, p0.third,
                p2.first, p2.second, p2.third,
                p3.first, p3.second, p3.third,
                fr, fg, fb, alpha,
                writeZ = alpha >= 255
            )

            opaqueEdges.add(PendingEdge(p0, p1))
            opaqueEdges.add(PendingEdge(p1, p2))
            opaqueEdges.add(PendingEdge(p2, p3))
            opaqueEdges.add(PendingEdge(p3, p0))
        }
    }

    // Crisp depth-tested seam edges on top of opaque surfaces
    for (edge in opaqueEdges) {
        drawDepthTestedLine(
            edge.pA.first, edge.pA.second, edge.pA.third,
            edge.pB.first, edge.pB.second, edge.pB.third,
            edgeR, edgeG, edgeB, 145,
            writeZ = false
        )
    }

    // Pass 2: Transparent glass doors / panels (depth-tested against opaque Z-buffer)
    for (bw in glassBoxes) {
        val part = bw.part
        val c = bw.corners
        val baseHex = part.customColorHex
            ?: ratesMap[part.materialId]?.colorHex
            ?: MaterialColorCatalog.factoryDefaultHex(part.materialId, part.materialCategory)
        val rBase = ((baseHex shr 16) and 0xFF).toInt()
        val gBase = ((baseHex shr 8) and 0xFF).toInt()
        val bBase = (baseHex and 0xFF).toInt()

        for (fi in faceIndices) {
            val a = c[fi[0]]
            val b = c[fi[1]]
            val d = c[fi[3]]
            val e1x = b.x - a.x; val e1y = b.y - a.y; val e1z = b.z - a.z
            val e2x = d.x - a.x; val e2y = d.y - a.y; val e2z = d.z - a.z
            val nx = e1y * e2z - e1z * e2y
            val ny = e1z * e2x - e1x * e2z
            val nz = e1x * e2y - e1y * e2x
            val nLen = sqrt(nx * nx + ny * ny + nz * nz)
            if (nLen < 1e-6) continue
            val unx = nx / nLen; val uny = ny / nLen; val unz = nz / nLen
            if (unx * fx + uny * fy + unz * fz <= 0.0) continue

            val keyDiff = (unx * nLx + uny * nLy + unz * nLz).coerceAtLeast(0.0)
            val shade = (0.72 + 0.34 * keyDiff).coerceIn(0.65, 1.15)
            val fr = (rBase * shade).toInt().coerceIn(0, 255)
            val fg = (gBase * shade).toInt().coerceIn(0, 255)
            val fb = (bBase * shade).toInt().coerceIn(0, 255)

            val p0 = project3(c[fi[0]])
            val p1 = project3(c[fi[1]])
            val p2 = project3(c[fi[2]])
            val p3 = project3(c[fi[3]])

            rasterizeTri(p0.first, p0.second, p0.third, p1.first, p1.second, p1.third, p2.first, p2.second, p2.third, fr, fg, fb, 96, writeZ = false)
            rasterizeTri(p0.first, p0.second, p0.third, p2.first, p2.second, p2.third, p3.first, p3.second, p3.third, fr, fg, fb, 96, writeZ = false)
            drawDepthTestedLine(p0.first, p0.second, p0.third, p1.first, p1.second, p1.third, 210, 235, 245, 165, writeZ = false)
            drawDepthTestedLine(p1.first, p1.second, p1.third, p2.first, p2.second, p2.third, 210, 235, 245, 165, writeZ = false)
            drawDepthTestedLine(p2.first, p2.second, p2.third, p3.first, p3.second, p3.third, 210, 235, 245, 165, writeZ = false)
            drawDepthTestedLine(p3.first, p3.second, p3.third, p0.first, p0.second, p0.third, 210, 235, 245, 165, writeZ = false)
        }
    }

    val fgBmp = Bitmap.createBitmap(pixels, widthPx, heightPx, Bitmap.Config.ARGB_8888)
    canvas.drawBitmap(fgBmp, 0f, 0f, null)
    fgBmp.recycle()

    return bmp
}
