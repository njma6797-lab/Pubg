package com.example.engine3d

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(val x: Float = 0f, val y: Float = 0f, val z: Float = 0f) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    fun length(): Float = sqrt(x * x + y * y + z * z)
    fun lengthSq(): Float = x * x + y * y + z * z
    fun normalized(): Vec3 {
        val len = length()
        return if (len > 1e-5f) Vec3(x / len, y / len, z / len) else Vec3(0f, 1f, 0f)
    }

    fun dot(o: Vec3): Float = x * o.x + y * o.y + z * o.z
    fun cross(o: Vec3): Vec3 = Vec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x,
    )

    companion object {
        fun lerp(a: Vec3, b: Vec3, t: Float): Vec3 = Vec3(
            a.x + (b.x - a.x) * t,
            a.y + (b.y - a.y) * t,
            a.z + (b.z - a.z) * t,
        )
    }
}

data class Aabb(
    val minX: Float,
    val minY: Float,
    val minZ: Float,
    val maxX: Float,
    val maxY: Float,
    val maxZ: Float,
    val isRamp: Boolean = false,
    val rampAxisZ: Boolean = true,
    val rampLowY: Float = 0f,
    val rampHighY: Float = 0f,
) {
    fun containsXZ(x: Float, z: Float, margin: Float = 0.35f): Boolean =
        x >= minX - margin && x <= maxX + margin && z >= minZ - margin && z <= maxZ + margin

    fun supportHeightAt(x: Float, z: Float): Float {
        if (!isRamp) return maxY
        val t = if (rampAxisZ) {
            ((z - minZ) / max(0.01f, maxZ - minZ)).coerceIn(0f, 1f)
        } else {
            ((x - minX) / max(0.01f, maxX - minX)).coerceIn(0f, 1f)
        }
        return rampLowY + (rampHighY - rampLowY) * t
    }
}

object GlMath {
    const val DEG_TO_RAD = (PI / 180.0).toFloat()
    const val RAD_TO_DEG = (180.0 / PI).toFloat()

    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t.coerceIn(0f, 1f)

    fun lerpAngleDeg(a: Float, b: Float, t: Float): Float {
        var diff = (b - a) % 360f
        if (diff > 180f) diff -= 360f
        if (diff < -180f) diff += 360f
        return a + diff * t.coerceIn(0f, 1f)
    }

    fun clamp(v: Float, minV: Float, maxV: Float): Float = max(minV, min(maxV, v))

    /**
     * Deterministic heightmap for NEGM Island (-220..220m).
     * Features: Central abandoned city plateau, northern mountain ridge,
     * east-west river valley, southern coastline beach, military base flatland.
     */
    fun sampleTerrainHeight(x: Float, z: Float): Float {
        // City plateau near origin (-45..45, -45..45)
        val cityDist = max(abs(x), abs(z))
        val cityFlatten = if (cityDist < 55f) {
            val t = ((cityDist - 36f) / 19f).coerceIn(0f, 1f)
            t * t * (3f - 2f * t)
        } else 1f

        // Military base plateau around (85, -75)
        val milDist = sqrt((x - 85f) * (x - 85f) + (z + 75f) * (z + 75f))
        val milFlatten = if (milDist < 42f) {
            val t = ((milDist - 28f) / 14f).coerceIn(0f, 1f)
            t * t * (3f - 2f * t)
        } else 1f

        // Rolling natural hills + northern mountain range
        val hills = sin(x * 0.032f) * cos(z * 0.028f) * 3.8f +
            sin((x + z) * 0.019f) * 2.4f +
            cos(x * 0.07f) * sin(z * 0.06f) * 0.9f

        val northMountain = if (z < -85f) {
            ((-85f - z) / 110f).coerceIn(0f, 1f).let { it * it * 24f }
        } else 0f

        // River channel cutting around z ≈ 62 + 12*sin(x*0.02)
        val riverCenterZ = 62f + sin(x * 0.022f) * 14f
        val distToRiver = abs(z - riverCenterZ)
        val riverCarve = if (distToRiver < 16f) {
            val t = 1f - (distToRiver / 16f)
            -4.6f * (t * t)
        } else 0f

        // Southern & outer coastline slope into sea (water level = -1.6f)
        val radial = sqrt(x * x + z * z)
        val coastSlope = if (radial > 165f) {
            -((radial - 165f) / 48f).coerceIn(0f, 1.4f) * 7.5f
        } else 0f

        val raw = (1.6f + hills + northMountain) * cityFlatten * milFlatten +
            1.2f * (1f - cityFlatten) +
            1.4f * (1f - milFlatten) +
            riverCarve +
            coastSlope

        return raw.coerceAtLeast(-6.0f)
    }

    const val WATER_LEVEL = -1.35f

    fun isRoad(x: Float, z: Float): Boolean {
        // Main north-south highway x in [-4.5, 4.5] and east-west road z in [-4.5, 4.5]
        if (abs(x) < 4.5f && abs(z) < 165f) return true
        if (abs(z) < 4.5f && abs(x) < 165f) return true
        // Ring road around city
        val ring = max(abs(x), abs(z))
        if (ring in 36f..42f) return true
        // Spur road to military base (85, -75)
        if (abs(z + 75f) < 3.8f && x in 0f..90f) return true
        return false
    }

    fun rayIntersectsAabb(
        origin: Vec3,
        dir: Vec3,
        box: Aabb,
        maxDist: Float,
    ): Float? {
        var tMin = 0f
        var tMax = maxDist

        fun slab(o: Float, d: Float, minB: Float, maxB: Float): Boolean {
            if (abs(d) < 1e-6f) {
                return o >= minB && o <= maxB
            }
            var t1 = (minB - o) / d
            var t2 = (maxB - o) / d
            if (t1 > t2) {
                val tmp = t1
                t1 = t2
                t2 = tmp
            }
            tMin = max(tMin, t1)
            tMax = min(tMax, t2)
            return tMin <= tMax
        }

        if (!slab(origin.x, dir.x, box.minX, box.maxX)) return null
        if (!slab(origin.y, dir.y, box.minY, box.maxY)) return null
        if (!slab(origin.z, dir.z, box.minZ, box.maxZ)) return null
        return if (tMin >= 0f && tMin <= maxDist) tMin else null
    }

    fun rayIntersectsSphere(
        origin: Vec3,
        dir: Vec3,
        center: Vec3,
        radius: Float,
        maxDist: Float,
    ): Float? {
        val oc = origin - center
        val b = oc.dot(dir)
        val c = oc.dot(oc) - radius * radius
        val disc = b * b - c
        if (disc < 0f) return null
        val t = -b - sqrt(disc)
        return if (t in 0f..maxDist) t else null
    }
}
