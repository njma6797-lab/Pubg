package com.example.engine3d

import android.content.Context
import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Interleaved vertex layout: 12 floats per vertex (48 bytes)
 * pos(3), normal(3), rgba(4), material(roughness, metallic)(2)
 */
class GpuMesh(
    private val vertices: FloatArray,
    private val drawMode: Int = GLES30.GL_TRIANGLES,
) {
    private var vaoId = 0
    private var vboId = 0
    val vertexCount = vertices.size / 12

    fun upload() {
        if (vaoId != 0 || vertexCount == 0) return
        val vaos = IntArray(1)
        val vbos = IntArray(1)
        GLES30.glGenVertexArrays(1, vaos, 0)
        GLES30.glGenBuffers(1, vbos, 0)
        vaoId = vaos[0]
        vboId = vbos[0]

        val buf: FloatBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        buf.put(vertices).position(0)

        GLES30.glBindVertexArray(vaoId)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboId)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, vertices.size * 4, buf, GLES30.GL_STATIC_DRAW)

        val stride = 12 * 4
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 3 * 4)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 4, GLES30.GL_FLOAT, false, stride, 6 * 4)
        GLES30.glEnableVertexAttribArray(3)
        GLES30.glVertexAttribPointer(3, 2, GLES30.GL_FLOAT, false, stride, 10 * 4)

        GLES30.glBindVertexArray(0)
    }

    fun draw() {
        if (vertexCount == 0) return
        if (vaoId == 0) upload()
        GLES30.glBindVertexArray(vaoId)
        GLES30.glDrawArrays(drawMode, 0, vertexCount)
        GLES30.glBindVertexArray(0)
    }

    fun dispose() {
        if (vboId != 0) {
            GLES30.glDeleteBuffers(1, intArrayOf(vboId), 0)
            vboId = 0
        }
        if (vaoId != 0) {
            GLES30.glDeleteVertexArrays(1, intArrayOf(vaoId), 0)
            vaoId = 0
        }
    }
}

class MeshBuilder {
    private val data = ArrayList<Float>(4096)

    fun addVertex(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float, a: Float = 1f,
        roughness: Float = 0.65f, metallic: Float = 0.05f,
    ) {
        data.add(x); data.add(y); data.add(z)
        data.add(nx); data.add(ny); data.add(nz)
        data.add(r); data.add(g); data.add(b); data.add(a)
        data.add(roughness); data.add(metallic)
    }

    fun addTri(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
        r: Float, g: Float, b: Float, a: Float = 1f,
        roughness: Float = 0.65f, metallic: Float = 0.05f,
    ) {
        val ux = bx - ax; val uy = by - ay; val uz = bz - az
        val vx = cx - ax; val vy = cy - ay; val vz = cz - az
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz)
        if (len > 1e-5f) {
            nx /= len; ny /= len; nz /= len
        } else {
            nx = 0f; ny = 1f; nz = 0f
        }
        addVertex(ax, ay, az, nx, ny, nz, r, g, b, a, roughness, metallic)
        addVertex(bx, by, bz, nx, ny, nz, r, g, b, a, roughness, metallic)
        addVertex(cx, cy, cz, nx, ny, nz, r, g, b, a, roughness, metallic)
    }

    fun addQuad(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
        dx: Float, dy: Float, dz: Float,
        r: Float, g: Float, b: Float, a: Float = 1f,
        roughness: Float = 0.65f, metallic: Float = 0.05f,
    ) {
        addTri(ax, ay, az, bx, by, bz, cx, cy, cz, r, g, b, a, roughness, metallic)
        addTri(ax, ay, az, cx, cy, cz, dx, dy, dz, r, g, b, a, roughness, metallic)
    }

    fun addBox(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        argb: Int,
        roughness: Float = 0.65f,
        metallic: Float = 0.05f,
    ) {
        val (r, g, b, a) = argbToFloats(argb)
        val hx = sx * 0.5f; val hy = sy * 0.5f; val hz = sz * 0.5f
        val x0 = cx - hx; val x1 = cx + hx
        val y0 = cy - hy; val y1 = cy + hy
        val z0 = cz - hz; val z1 = cz + hz
        // Front (+Z)
        addQuad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b, a, roughness, metallic)
        // Back (-Z)
        addQuad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r, g, b, a, roughness, metallic)
        // Right (+X)
        addQuad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r, g, b, a, roughness, metallic)
        // Left (-X)
        addQuad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r, g, b, a, roughness, metallic)
        // Top (+Y)
        addQuad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, r * 1.06f, g * 1.06f, b * 1.06f, a, roughness, metallic)
        // Bottom (-Y)
        addQuad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r * 0.78f, g * 0.78f, b * 0.78f, a, roughness, metallic)
    }

    /**
     * Smooth sculpted anatomical ellipsoid (head, eyes, nose, muscles, helmet dome).
     */
    fun addEllipsoid(
        cx: Float, cy: Float, cz: Float,
        rx: Float, ry: Float, rz: Float,
        argb: Int,
        rings: Int = 10,
        sectors: Int = 14,
        roughness: Float = 0.55f,
        metallic: Float = 0.04f,
        bottomFlatRatio: Float = 1.0f,
    ) {
        val (r, g, b, a) = argbToFloats(argb)
        for (i in 0 until rings) {
            val lat0 = (PI * (-0.5 + i.toDouble() / rings)).toFloat()
            val lat1 = (PI * (-0.5 + (i + 1).toDouble() / rings)).toFloat()
            val y0 = sin(lat0) * (if (lat0 < 0f) bottomFlatRatio else 1f)
            val y1 = sin(lat1) * (if (lat1 < 0f) bottomFlatRatio else 1f)
            val c0 = cos(lat0)
            val c1 = cos(lat1)

            for (j in 0 until sectors) {
                val lng0 = (2.0 * PI * j / sectors).toFloat()
                val lng1 = (2.0 * PI * (j + 1) / sectors).toFloat()
                val x0 = cos(lng0); val z0 = sin(lng0)
                val x1 = cos(lng1); val z1 = sin(lng1)

                val p00 = Vec3(cx + x0 * c0 * rx, cy + y0 * ry, cz + z0 * c0 * rz)
                val p10 = Vec3(cx + x1 * c0 * rx, cy + y0 * ry, cz + z1 * c0 * rz)
                val p11 = Vec3(cx + x1 * c1 * rx, cy + y1 * ry, cz + z1 * c1 * rz)
                val p01 = Vec3(cx + x0 * c1 * rx, cy + y1 * ry, cz + z0 * c1 * rz)

                val n00 = Vec3(x0 * c0 / rx, y0 / ry, z0 * c0 / rz).normalized()
                val n10 = Vec3(x1 * c0 / rx, y0 / ry, z1 * c0 / rz).normalized()
                val n11 = Vec3(x1 * c1 / rx, y1 / ry, z1 * c1 / rz).normalized()
                val n01 = Vec3(x0 * c1 / rx, y1 / ry, z0 * c1 / rz).normalized()

                addVertex(p00.x, p00.y, p00.z, n00.x, n00.y, n00.z, r, g, b, a, roughness, metallic)
                addVertex(p10.x, p10.y, p10.z, n10.x, n10.y, n10.z, r, g, b, a, roughness, metallic)
                addVertex(p11.x, p11.y, p11.z, n11.x, n11.y, n11.z, r, g, b, a, roughness, metallic)

                addVertex(p00.x, p00.y, p00.z, n00.x, n00.y, n00.z, r, g, b, a, roughness, metallic)
                addVertex(p11.x, p11.y, p11.z, n11.x, n11.y, n11.z, r, g, b, a, roughness, metallic)
                addVertex(p01.x, p01.y, p01.z, n01.x, n01.y, n01.z, r, g, b, a, roughness, metallic)
            }
        }
    }

    /**
     * Smooth tapered lofted limb/tube with elliptical cross-sections (realistic human anatomy).
     * Profiles are pairs of (yOffset, radiusX, radiusZ, zOffset).
     */
    fun addLoftedLimb(
        profiles: List<FloatArray>, // [y, rx, rz, zShift]
        argb: Int,
        sectors: Int = 14,
        roughness: Float = 0.55f,
        metallic: Float = 0.04f,
        capEnds: Boolean = true,
    ) {
        val (r, g, b, a) = argbToFloats(argb)
        for (i in 0 until profiles.size - 1) {
            val pA = profiles[i]
            val pB = profiles[i + 1]
            for (j in 0 until sectors) {
                val a0 = (2.0 * PI * j / sectors).toFloat()
                val a1 = (2.0 * PI * (j + 1) / sectors).toFloat()
                val ca0 = cos(a0); val sa0 = sin(a0)
                val ca1 = cos(a1); val sa1 = sin(a1)

                val ax0 = ca0 * pA[1]; val az0 = pA[3] + sa0 * pA[2]
                val ax1 = ca1 * pA[1]; val az1 = pA[3] + sa1 * pA[2]
                val bx0 = ca0 * pB[1]; val bz0 = pB[3] + sa0 * pB[2]
                val bx1 = ca1 * pB[1]; val bz1 = pB[3] + sa1 * pB[2]

                val n0 = Vec3(ca0 / pA[1].coerceAtLeast(0.01f), 0.1f, sa0 / pA[2].coerceAtLeast(0.01f)).normalized()
                val n1 = Vec3(ca1 / pA[1].coerceAtLeast(0.01f), 0.1f, sa1 / pA[2].coerceAtLeast(0.01f)).normalized()

                addVertex(ax0, pA[0], az0, n0.x, n0.y, n0.z, r, g, b, a, roughness, metallic)
                addVertex(bx0, pB[0], bz0, n0.x, n0.y, n0.z, r, g, b, a, roughness, metallic)
                addVertex(bx1, pB[0], bz1, n1.x, n1.y, n1.z, r, g, b, a, roughness, metallic)

                addVertex(ax0, pA[0], az0, n0.x, n0.y, n0.z, r, g, b, a, roughness, metallic)
                addVertex(bx1, pB[0], bz1, n1.x, n1.y, n1.z, r, g, b, a, roughness, metallic)
                addVertex(ax1, pA[0], az1, n1.x, n1.y, n1.z, r, g, b, a, roughness, metallic)
            }
        }
        if (capEnds && profiles.size >= 2) {
            val bot = profiles.first()
            val top = profiles.last()
            for (j in 0 until sectors) {
                val a0 = (2.0 * PI * j / sectors).toFloat()
                val a1 = (2.0 * PI * (j + 1) / sectors).toFloat()
                addVertex(0f, bot[0], bot[3], 0f, -1f, 0f, r * 0.85f, g * 0.85f, b * 0.85f, a, roughness, metallic)
                addVertex(cos(a1) * bot[1], bot[0], bot[3] + sin(a1) * bot[2], 0f, -1f, 0f, r * 0.85f, g * 0.85f, b * 0.85f, a, roughness, metallic)
                addVertex(cos(a0) * bot[1], bot[0], bot[3] + sin(a0) * bot[2], 0f, -1f, 0f, r * 0.85f, g * 0.85f, b * 0.85f, a, roughness, metallic)

                addVertex(0f, top[0], top[3], 0f, 1f, 0f, r * 1.05f, g * 1.05f, b * 1.05f, a, roughness, metallic)
                addVertex(cos(a0) * top[1], top[0], top[3] + sin(a0) * top[2], 0f, 1f, 0f, r * 1.05f, g * 1.05f, b * 1.05f, a, roughness, metallic)
                addVertex(cos(a1) * top[1], top[0], top[3] + sin(a1) * top[2], 0f, 1f, 0f, r * 1.05f, g * 1.05f, b * 1.05f, a, roughness, metallic)
            }
        }
    }

    /**
     * Smooth cylinder oriented along Z-axis (for gun barrels, scopes, suppressors, wheels).
     */
    fun addCylinderZ(
        cx: Float, cy: Float, zStart: Float, zEnd: Float,
        radiusStart: Float, radiusEnd: Float,
        argb: Int,
        sectors: Int = 12,
        roughness: Float = 0.35f,
        metallic: Float = 0.75f,
    ) {
        val (r, g, b, a) = argbToFloats(argb)
        for (j in 0 until sectors) {
            val a0 = (2.0 * PI * j / sectors).toFloat()
            val a1 = (2.0 * PI * (j + 1) / sectors).toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)

            val x00 = cx + c0 * radiusStart; val y00 = cy + s0 * radiusStart
            val x01 = cx + c1 * radiusStart; val y01 = cy + s1 * radiusStart
            val x10 = cx + c0 * radiusEnd; val y10 = cy + s0 * radiusEnd
            val x11 = cx + c1 * radiusEnd; val y11 = cy + s1 * radiusEnd

            addVertex(x00, y00, zStart, c0, s0, 0f, r, g, b, a, roughness, metallic)
            addVertex(x10, y10, zEnd, c0, s0, 0f, r, g, b, a, roughness, metallic)
            addVertex(x11, y11, zEnd, c1, s1, 0f, r, g, b, a, roughness, metallic)

            addVertex(x00, y00, zStart, c0, s0, 0f, r, g, b, a, roughness, metallic)
            addVertex(x11, y11, zEnd, c1, s1, 0f, r, g, b, a, roughness, metallic)
            addVertex(x01, y01, zStart, c1, s1, 0f, r, g, b, a, roughness, metallic)
        }
    }

    /**
     * Smooth cylinder oriented along X-axis (for vehicle wheels/axles).
     */
    fun addWheelX(
        cx: Float, cy: Float, cz: Float,
        width: Float, radius: Float,
        tireArgb: Int, rimArgb: Int,
        sectors: Int = 16,
    ) {
        val (tr, tg, tb, ta) = argbToFloats(tireArgb)
        val (rr, rg, rb, ra) = argbToFloats(rimArgb)
        val hx = width * 0.5f
        for (j in 0 until sectors) {
            val a0 = (2.0 * PI * j / sectors).toFloat()
            val a1 = (2.0 * PI * (j + 1) / sectors).toFloat()
            val y0 = cos(a0) * radius; val z0 = sin(a0) * radius
            val y1 = cos(a1) * radius; val z1 = sin(a1) * radius
            // Tire tread
            addQuad(
                cx - hx, cy + y0, cz + z0,
                cx + hx, cy + y0, cz + z0,
                cx + hx, cy + y1, cz + z1,
                cx - hx, cy + y1, cz + z1,
                tr, tg, tb, ta, 0.85f, 0.05f
            )
            // Rim caps
            addTri(cx + hx, cy, cz, cx + hx, cy + y0 * 0.62f, cz + z0 * 0.62f, cx + hx, cy + y1 * 0.62f, cz + z1 * 0.62f, rr, rg, rb, ra, 0.25f, 0.85f)
            addTri(cx - hx, cy, cz, cx - hx, cy + y1 * 0.62f, cz + z1 * 0.62f, cx - hx, cy + y0 * 0.62f, cz + z0 * 0.62f, rr, rg, rb, ra, 0.25f, 0.85f)
        }
    }

    fun build(drawMode: Int = GLES30.GL_TRIANGLES): GpuMesh = GpuMesh(data.toFloatArray(), drawMode)

    companion object {
        fun argbToFloats(argb: Int): FloatArray {
            val a = ((argb ushr 24) and 0xFF) / 255f
            val r = ((argb ushr 16) and 0xFF) / 255f
            val g = ((argb ushr 8) and 0xFF) / 255f
            val b = (argb and 0xFF) / 255f
            return floatArrayOf(r, g, b, a)
        }

        fun shadeColor(argb: Int, factor: Float): Int {
            val a = (argb ushr 24) and 0xFF
            val r = (((argb ushr 16) and 0xFF) * factor).toInt().coerceIn(0, 255)
            val g = (((argb ushr 8) and 0xFF) * factor).toInt().coerceIn(0, 255)
            val b = ((argb and 0xFF) * factor).toInt().coerceIn(0, 255)
            return (a shl 24) or (r shl 16) or (g shl 8) or b
        }
    }
}

/**
 * Real Wavefront .OBJ Asset Importer so external 3D models for characters,
 * clothing, weapons, or props placed in assets/models/ (OBJ format) can be loaded cleanly.
 */
object ObjMeshLoader {
    fun loadFromAssets(
        context: Context,
        assetPath: String,
        defaultColor: Int = 0xFF94A3B8.toInt(),
        scale: Float = 1f,
    ): GpuMesh? {
        return try {
            context.assets.open(assetPath).bufferedReader().use { reader ->
                parseObj(reader.readLines(), defaultColor, scale)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun parseObj(lines: List<String>, defaultColor: Int = 0xFF94A3B8.toInt(), scale: Float = 1f): GpuMesh {
        val positions = ArrayList<Vec3>()
        val normals = ArrayList<Vec3>()
        val builder = MeshBuilder()
        val (r, g, b, a) = MeshBuilder.argbToFloats(defaultColor)

        for (raw in lines) {
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            val parts = line.split(Regex("\\s+"))
            when (parts[0]) {
                "v" -> if (parts.size >= 4) {
                    positions.add(
                        Vec3(
                            parts[1].toFloatOrNull()?.times(scale) ?: 0f,
                            parts[2].toFloatOrNull()?.times(scale) ?: 0f,
                            parts[3].toFloatOrNull()?.times(scale) ?: 0f,
                        ),
                    )
                }
                "vn" -> if (parts.size >= 4) {
                    normals.add(
                        Vec3(
                            parts[1].toFloatOrNull() ?: 0f,
                            parts[2].toFloatOrNull() ?: 1f,
                            parts[3].toFloatOrNull() ?: 0f,
                        ).normalized(),
                    )
                }
                "f" -> if (parts.size >= 4) {
                    val vIdx = IntArray(parts.size - 1)
                    val nIdx = IntArray(parts.size - 1) { -1 }
                    for (i in 1 until parts.size) {
                        val tokens = parts[i].split("/")
                        vIdx[i - 1] = (tokens[0].toIntOrNull() ?: 1) - 1
                        if (tokens.size >= 3 && tokens[2].isNotEmpty()) {
                            nIdx[i - 1] = (tokens[2].toIntOrNull() ?: 1) - 1
                        }
                    }
                    for (i in 1 until vIdx.size - 1) {
                        val p0 = positions.getOrNull(vIdx[0]) ?: continue
                        val p1 = positions.getOrNull(vIdx[i]) ?: continue
                        val p2 = positions.getOrNull(vIdx[i + 1]) ?: continue
                        val fallbackN = (p1 - p0).cross(p2 - p0).normalized()
                        val n0 = normals.getOrNull(nIdx[0]) ?: fallbackN
                        val n1 = normals.getOrNull(nIdx[i]) ?: fallbackN
                        val n2 = normals.getOrNull(nIdx[i + 1]) ?: fallbackN
                        builder.addVertex(p0.x, p0.y, p0.z, n0.x, n0.y, n0.z, r, g, b, a, 0.5f, 0.25f)
                        builder.addVertex(p1.x, p1.y, p1.z, n1.x, n1.y, n1.z, r, g, b, a, 0.5f, 0.25f)
                        builder.addVertex(p2.x, p2.y, p2.z, n2.x, n2.y, n2.z, r, g, b, a, 0.5f, 0.25f)
                    }
                }
            }
        }
        return builder.build()
    }
}
