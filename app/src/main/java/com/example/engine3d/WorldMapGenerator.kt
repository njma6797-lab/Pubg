package com.example.engine3d

import android.opengl.GLES30
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class WorldData(
    val terrainMesh: GpuMesh,
    val waterMesh: GpuMesh,
    val structuresMesh: GpuMesh,
    val foliageMesh: GpuMesh,
    val skyDomeMesh: GpuMesh,
    val zoneWallMesh: GpuMesh,
    val solidColliders: List<Aabb>,
    val supportColliders: List<Aabb>,
)

object WorldMapGenerator {
    fun buildCollisionOnly(detailLevel: Int = 3): Pair<List<Aabb>, List<Aabb>> {
        val solidColliders = ArrayList<Aabb>(256)
        val supportColliders = ArrayList<Aabb>(128)
        populateWorldGeometry(detailLevel, MeshBuilder(), MeshBuilder(), solidColliders, supportColliders)
        return solidColliders to supportColliders
    }

    fun buildWorld(detailLevel: Int): WorldData {
        val solidColliders = ArrayList<Aabb>(256)
        val supportColliders = ArrayList<Aabb>(128)

        val terrain = buildTerrainMesh(detailLevel)
        val water = buildWaterMesh()
        val structures = MeshBuilder()
        val foliage = MeshBuilder()
        populateWorldGeometry(detailLevel, structures, foliage, solidColliders, supportColliders)

        return WorldData(
            terrainMesh = terrain,
            waterMesh = water,
            structuresMesh = structures.build(),
            foliageMesh = foliage.build(),
            skyDomeMesh = buildSkyDome(),
            zoneWallMesh = buildZoneCylinder(),
            solidColliders = solidColliders,
            supportColliders = supportColliders,
        )
    }

    private fun populateWorldGeometry(
        detailLevel: Int,
        structures: MeshBuilder,
        foliage: MeshBuilder,
        solidColliders: MutableList<Aabb>,
        supportColliders: MutableList<Aabb>,
    ) {

        // 1. Abandoned City Center (-32..32): Multi-story enterable buildings with stairs/ramps!
        buildMultiStoryBuilding(structures, solidColliders, supportColliders, cx = -18f, cz = -18f, w = 12f, d = 12f, floors = 2, wallColor = 0xFF64748B.toInt())
        buildMultiStoryBuilding(structures, solidColliders, supportColliders, cx = 18f, cz = -18f, w = 13f, d = 11f, floors = 3, wallColor = 0xFF78716C.toInt())
        buildMultiStoryBuilding(structures, solidColliders, supportColliders, cx = -19f, cz = 18f, w = 11f, d = 13f, floors = 2, wallColor = 0xFF57534E.toInt())
        buildWarehouse(structures, solidColliders, supportColliders, cx = 20f, cz = 18f, w = 15f, d = 11f)

        // 2. Military Base (85, -75): Perimeter walls, barracks, watchtowers
        buildWarehouse(structures, solidColliders, supportColliders, cx = 82f, cz = -72f, w = 18f, d = 12f)
        buildMultiStoryBuilding(structures, solidColliders, supportColliders, cx = 104f, cz = -82f, w = 10f, d = 10f, floors = 2, wallColor = 0xFF4B5563.toInt())
        buildWatchtower(structures, solidColliders, supportColliders, cx = 62f, cz = -56f)
        buildWatchtower(structures, solidColliders, supportColliders, cx = 108f, cz = -56f)
        buildWatchtower(structures, solidColliders, supportColliders, cx = 62f, cz = -96f)

        // 3. Rural Village Houses & Farmhouses
        buildVillageHouse(structures, solidColliders, supportColliders, cx = -88f, cz = 22f, color = 0xFFB45309.toInt())
        buildVillageHouse(structures, solidColliders, supportColliders, cx = -104f, cz = 12f, color = 0xFF92400E.toInt())
        buildVillageHouse(structures, solidColliders, supportColliders, cx = -96f, cz = -52f, color = 0xFF7C2D12.toInt())
        buildVillageHouse(structures, solidColliders, supportColliders, cx = 96f, cz = 32f, color = 0xFF854D0E.toInt())
        buildVillageHouse(structures, solidColliders, supportColliders, cx = 24f, cz = 104f, color = 0xFF78350F.toInt())
        buildWatchtower(structures, solidColliders, supportColliders, cx = -12f, cz = -95f)

        // 4. River Bridges spanning z ≈ 62
        buildBridge(structures, solidColliders, supportColliders, cx = 0f, cz = 62f, width = 9.5f, length = 34f)
        buildBridge(structures, solidColliders, supportColliders, cx = -64f, cz = 62f + sin(-64f * 0.022f) * 14f, width = 8f, length = 34f)

        // 5. Tactical Cover Crates & Sandbags along streets and compounds
        val crateLocations = listOf(
            -6f to -6f, 7f to 6f, -26f to 2f, 26f to -4f,
            70f to -70f, 92f to -66f, -80f to 20f, 12f to 92f,
            -4f to 32f, 5f to -34f,
        )
        for ((kx, kz) in crateLocations) {
            val ky = GlMath.sampleTerrainHeight(kx, kz)
            structures.addBox(kx, ky + 0.7f, kz, 1.5f, 1.4f, 1.5f, 0xFF4D5D3B.toInt(), roughness = 0.75f)
            solidColliders.add(Aabb(kx - 0.75f, ky, kz - 0.75f, kx + 0.75f, ky + 1.4f, kz + 0.75f))
            supportColliders.add(Aabb(kx - 0.75f, ky, kz - 0.75f, kx + 0.75f, ky + 1.4f, kz + 0.75f))
        }

        // 6. Trees & Rocks across Forest, Mountains, and Coastline
        val treeDensity = if (detailLevel >= 3) 140 else 80
        for (i in 0 until treeDensity) {
            val angle = i * 2.39996f
            val radius = 44f + (i * 1.05f)
            val tx = cos(angle) * radius
            val tz = sin(angle) * radius
            if (abs(tx) > 185f || abs(tz) > 185f) continue
            if (GlMath.isRoad(tx, tz)) continue
            if (abs(tx - 85f) < 30f && abs(tz + 75f) < 28f) continue
            val ty = GlMath.sampleTerrainHeight(tx, tz)
            if (ty < GlMath.WATER_LEVEL + 0.4f) continue

            if (tz > 90f || radius > 148f) {
                // Coastal Palm Tree
                addPalmTree(foliage, solidColliders, tx, ty, tz)
            } else {
                // Pine / Tactical Forest Tree
                addPineTree(foliage, solidColliders, tx, ty, tz, scale = 0.85f + (i % 4) * 0.18f)
            }
        }

        // Boulders
        for (i in 0 until 45) {
            val rx = sin(i * 17.3f) * 155f
            val rz = cos(i * 11.7f) * 155f
            if (abs(rx) < 42f && abs(rz) < 42f) continue
            if (GlMath.isRoad(rx, rz)) continue
            val ry = GlMath.sampleTerrainHeight(rx, rz)
            if (ry < GlMath.WATER_LEVEL + 0.2f) continue
            val rSize = 1.2f + (i % 3) * 0.7f
            foliage.addEllipsoid(rx, ry + rSize * 0.4f, rz, rSize, rSize * 0.72f, rSize * 0.9f, 0xFF64748B.toInt(), rings = 6, sectors = 8, roughness = 0.9f)
            solidColliders.add(Aabb(rx - rSize * 0.8f, ry, rz - rSize * 0.8f, rx + rSize * 0.8f, ry + rSize * 1.1f, rz + rSize * 0.8f))
        }
    }

    private fun buildTerrainMesh(detailLevel: Int): GpuMesh {
        val grid = if (detailLevel >= 3) 96 else 64
        val half = 220f
        val step = (half * 2f) / grid
        val b = MeshBuilder()

        fun colorAt(x: Float, y: Float, z: Float): Int {
            if (GlMath.isRoad(x, z) && y > GlMath.WATER_LEVEL + 0.2f) return 0xFF2B303A.toInt()
            if (y < GlMath.WATER_LEVEL + 0.35f) return 0xFFC8B07B.toInt() // Sand / Riverbank
            if (y > 14f) return 0xFF64748B.toInt() // Mountain Rock
            if (abs(x) < 44f && abs(z) < 44f) return 0xFF475569.toInt() // City Concrete
            if (abs(x - 85f) < 34f && abs(z + 75f) < 30f) return 0xFF4E5442.toInt() // Military Gravel
            val variation = ((sin(x * 0.12f) + cos(z * 0.12f)) * 0.5f)
            return if (variation > 0.2f) 0xFF3E5C38.toInt() else 0xFF324D2E.toInt()
        }

        fun normalAt(x: Float, z: Float): Vec3 {
            val e = 1.2f
            val hL = GlMath.sampleTerrainHeight(x - e, z)
            val hR = GlMath.sampleTerrainHeight(x + e, z)
            val hD = GlMath.sampleTerrainHeight(x, z - e)
            val hU = GlMath.sampleTerrainHeight(x, z + e)
            return Vec3(hL - hR, 2f * e, hD - hU).normalized()
        }

        for (ix in 0 until grid) {
            val x0 = -half + ix * step
            val x1 = x0 + step
            for (iz in 0 until grid) {
                val z0 = -half + iz * step
                val z1 = z0 + step

                val y00 = GlMath.sampleTerrainHeight(x0, z0)
                val y10 = GlMath.sampleTerrainHeight(x1, z0)
                val y11 = GlMath.sampleTerrainHeight(x1, z1)
                val y01 = GlMath.sampleTerrainHeight(x0, z1)

                val n00 = normalAt(x0, z0); val n10 = normalAt(x1, z0)
                val n11 = normalAt(x1, z1); val n01 = normalAt(x0, z1)

                val c00 = MeshBuilder.argbToFloats(colorAt(x0, y00, z0))
                val c10 = MeshBuilder.argbToFloats(colorAt(x1, y10, z0))
                val c11 = MeshBuilder.argbToFloats(colorAt(x1, y11, z1))
                val c01 = MeshBuilder.argbToFloats(colorAt(x0, y01, z1))

                b.addVertex(x0, y00, z0, n00.x, n00.y, n00.z, c00[0], c00[1], c00[2], 1f, 0.92f, 0.02f)
                b.addVertex(x0, y01, z1, n01.x, n01.y, n01.z, c01[0], c01[1], c01[2], 1f, 0.92f, 0.02f)
                b.addVertex(x1, y11, z1, n11.x, n11.y, n11.z, c11[0], c11[1], c11[2], 1f, 0.92f, 0.02f)

                b.addVertex(x0, y00, z0, n00.x, n00.y, n00.z, c00[0], c00[1], c00[2], 1f, 0.92f, 0.02f)
                b.addVertex(x1, y11, z1, n11.x, n11.y, n11.z, c11[0], c11[1], c11[2], 1f, 0.92f, 0.02f)
                b.addVertex(x1, y10, z0, n10.x, n10.y, n10.z, c10[0], c10[1], c10[2], 1f, 0.92f, 0.02f)
            }
        }
        return b.build()
    }

    private fun buildWaterMesh(): GpuMesh {
        val b = MeshBuilder()
        val (r, g, bl, _) = MeshBuilder.argbToFloats(0xFF0E4D6B.toInt())
        val y = GlMath.WATER_LEVEL
        val s = 280f
        b.addQuad(-s, y, s, s, y, s, s, y, -s, -s, y, -s, r, g, bl, 0.82f, roughness = 0.12f, metallic = 0.65f)
        return b.build()
    }

    private fun buildMultiStoryBuilding(
        b: MeshBuilder,
        solids: MutableList<Aabb>,
        supports: MutableList<Aabb>,
        cx: Float,
        cz: Float,
        w: Float,
        d: Float,
        floors: Int,
        wallColor: Int,
    ) {
        val baseY = GlMath.sampleTerrainHeight(cx, cz)
        val floorH = 3.4f
        val hw = w * 0.5f
        val hd = d * 0.5f
        val wallT = 0.35f
        val trimColor = MeshBuilder.shadeColor(wallColor, 0.68f)

        // Foundation slab
        b.addBox(cx, baseY + 0.15f, cz, w + 0.6f, 0.3f, d + 0.6f, trimColor, roughness = 0.85f)
        supports.add(Aabb(cx - hw, baseY, cz - hd, cx + hw, baseY + 0.3f, cz + hd))

        for (f in 0 until floors) {
            val fy = baseY + 0.3f + f * floorH
            // Front wall (+Z) with wide doorway/window opening
            val sideW = (w - 3.0f) * 0.5f
            b.addBox(cx - hw + sideW * 0.5f, fy + floorH * 0.5f, cz + hd, sideW, floorH, wallT, wallColor, roughness = 0.85f)
            b.addBox(cx + hw - sideW * 0.5f, fy + floorH * 0.5f, cz + hd, sideW, floorH, wallT, wallColor, roughness = 0.85f)
            b.addBox(cx, fy + floorH - 0.45f, cz + hd, 3.0f, 0.9f, wallT, wallColor, roughness = 0.85f)
            solids.add(Aabb(cx - hw, fy, cz + hd - wallT * 0.5f, cx - 1.5f, fy + floorH, cz + hd + wallT * 0.5f))
            solids.add(Aabb(cx + 1.5f, fy, cz + hd - wallT * 0.5f, cx + hw, fy + floorH, cz + hd + wallT * 0.5f))

            // Back wall (-Z)
            b.addBox(cx, fy + floorH * 0.5f, cz - hd, w, floorH, wallT, wallColor, roughness = 0.85f)
            solids.add(Aabb(cx - hw, fy, cz - hd - wallT * 0.5f, cx + hw, fy + floorH, cz - hd + wallT * 0.5f))

            // Left & Right walls with window cutouts on upper floors
            b.addBox(cx - hw, fy + floorH * 0.5f, cz, wallT, floorH, d, wallColor, roughness = 0.85f)
            b.addBox(cx + hw, fy + floorH * 0.5f, cz, wallT, floorH, d, wallColor, roughness = 0.85f)
            solids.add(Aabb(cx - hw - wallT * 0.5f, fy, cz - hd, cx - hw + wallT * 0.5f, fy + floorH, cz + hd))
            solids.add(Aabb(cx + hw - wallT * 0.5f, fy, cz - hd, cx + hw + wallT * 0.5f, fy + floorH, cz + hd))

            // Interior Stair Ramp along the right side leading to next floor
            val stairX = cx + hw - 1.5f
            val rampMinZ = cz - hd + 1.5f
            val rampMaxZ = cz + hd - 1.8f
            val steps = 8
            for (s in 0 until steps) {
                val t = (s + 0.5f) / steps
                val sy = fy + t * floorH
                val sz = rampMinZ + t * (rampMaxZ - rampMinZ)
                b.addBox(stairX, sy - 0.15f, sz, 2.0f, 0.28f, (rampMaxZ - rampMinZ) / steps + 0.2f, trimColor, roughness = 0.75f)
            }
            supports.add(
                Aabb(
                    stairX - 1.1f, fy, rampMinZ,
                    stairX + 1.1f, fy + floorH, rampMaxZ,
                    isRamp = true, rampAxisZ = true, rampLowY = fy, rampHighY = fy + floorH,
                ),
            )

            // Next ceiling / floor slab (leave stair opening on right side)
            val ceilY = fy + floorH
            val slabW = w - 2.6f
            b.addBox(cx - 1.3f, ceilY, cz, slabW, 0.30f, d, trimColor, roughness = 0.85f)
            supports.add(Aabb(cx - hw, ceilY - 0.2f, cz - hd, cx + hw - 2.4f, ceilY + 0.16f, cz + hd))
        }

        // Rooftop parapet cover walls
        val roofY = baseY + 0.3f + floors * floorH
        b.addBox(cx, roofY + 0.5f, cz - hd, w, 1.0f, wallT, trimColor)
        b.addBox(cx - hw, roofY + 0.5f, cz, wallT, 1.0f, d, trimColor)
        b.addBox(cx + hw, roofY + 0.5f, cz, wallT, 1.0f, d, trimColor)
    }

    private fun buildWarehouse(
        b: MeshBuilder,
        solids: MutableList<Aabb>,
        supports: MutableList<Aabb>,
        cx: Float,
        cz: Float,
        w: Float,
        d: Float,
    ) {
        val baseY = GlMath.sampleTerrainHeight(cx, cz)
        val h = 4.6f
        val hw = w * 0.5f
        val hd = d * 0.5f
        val steel = 0xFF334155.toInt()
        val roof = 0xFF1E293B.toInt()

        b.addBox(cx, baseY + 0.15f, cz, w, 0.3f, d, 0xFF475569.toInt())
        supports.add(Aabb(cx - hw, baseY, cz - hd, cx + hw, baseY + 0.3f, cz + hd))

        // Open front & back warehouse bays
        b.addBox(cx - hw, baseY + h * 0.5f, cz, 0.35f, h, d, steel, roughness = 0.55f, metallic = 0.45f)
        b.addBox(cx + hw, baseY + h * 0.5f, cz, 0.35f, h, d, steel, roughness = 0.55f, metallic = 0.45f)
        b.addBox(cx, baseY + h, cz, w + 0.4f, 0.35f, d + 0.4f, roof, roughness = 0.5f, metallic = 0.5f)
        solids.add(Aabb(cx - hw - 0.2f, baseY, cz - hd, cx - hw + 0.2f, baseY + h, cz + hd))
        solids.add(Aabb(cx + hw - 0.2f, baseY, cz - hd, cx + hw + 0.2f, baseY + h, cz + hd))

        // Interior shipping containers
        b.addBox(cx - 3.2f, baseY + 1.3f, cz, 2.4f, 2.4f, 5.2f, 0xFF991B1B.toInt(), roughness = 0.6f, metallic = 0.35f)
        solids.add(Aabb(cx - 4.4f, baseY, cz - 2.6f, cx - 2.0f, baseY + 2.5f, cz + 2.6f))
        supports.add(Aabb(cx - 4.4f, baseY, cz - 2.6f, cx - 2.0f, baseY + 2.5f, cz + 2.6f))
    }

    private fun buildVillageHouse(
        b: MeshBuilder,
        solids: MutableList<Aabb>,
        supports: MutableList<Aabb>,
        cx: Float,
        cz: Float,
        color: Int,
    ) {
        val baseY = GlMath.sampleTerrainHeight(cx, cz)
        val w = 7.2f; val d = 6.4f; val h = 3.1f
        val hw = w * 0.5f; val hd = d * 0.5f
        b.addBox(cx, baseY + 0.1f, cz, w, 0.2f, d, 0xFF57534E.toInt())
        supports.add(Aabb(cx - hw, baseY, cz - hd, cx + hw, baseY + 0.2f, cz + hd))

        b.addBox(cx, baseY + h * 0.5f, cz - hd, w, h, 0.3f, color)
        b.addBox(cx - hw, baseY + h * 0.5f, cz, 0.3f, h, d, color)
        b.addBox(cx + hw, baseY + h * 0.5f, cz, 0.3f, h, d, color)
        b.addBox(cx - 2.2f, baseY + h * 0.5f, cz + hd, 2.8f, h, 0.3f, color)
        b.addBox(cx + 2.2f, baseY + h * 0.5f, cz + hd, 2.8f, h, 0.3f, color)
        b.addBox(cx, baseY + h + 0.2f, cz, w + 0.6f, 0.35f, d + 0.6f, 0xFF3F2E21.toInt())

        solids.add(Aabb(cx - hw, baseY, cz - hd - 0.2f, cx + hw, baseY + h, cz - hd + 0.2f))
        solids.add(Aabb(cx - hw - 0.2f, baseY, cz - hd, cx - hw + 0.2f, baseY + h, cz + hd))
        solids.add(Aabb(cx + hw - 0.2f, baseY, cz - hd, cx + hw + 0.2f, baseY + h, cz + hd))
    }

    private fun buildWatchtower(
        b: MeshBuilder,
        solids: MutableList<Aabb>,
        supports: MutableList<Aabb>,
        cx: Float,
        cz: Float,
    ) {
        val baseY = GlMath.sampleTerrainHeight(cx, cz)
        val topY = baseY + 6.0f
        val legCol = 0xFF334155.toInt()
        val wood = 0xFF785A3A.toInt()
        for (lx in listOf(-1.8f, 1.8f)) {
            for (lz in listOf(-1.8f, 1.8f)) {
                b.addBox(cx + lx, baseY + 3.0f, cz + lz, 0.35f, 6.0f, 0.35f, legCol, metallic = 0.5f)
            }
        }
        // Platform + Waist cover + Roof
        b.addBox(cx, topY, cz, 4.4f, 0.3f, 4.4f, wood)
        b.addBox(cx, topY + 0.55f, cz + 2.1f, 4.4f, 0.9f, 0.22f, legCol)
        b.addBox(cx, topY + 0.55f, cz - 2.1f, 4.4f, 0.9f, 0.22f, legCol)
        b.addBox(cx - 2.1f, topY + 0.55f, cz, 0.22f, 0.9f, 4.4f, legCol)
        b.addBox(cx + 2.1f, topY + 0.55f, cz, 0.22f, 0.9f, 4.4f, legCol)
        b.addBox(cx, topY + 2.8f, cz, 4.8f, 0.25f, 4.8f, 0xFF1E293B.toInt())

        // Ramp leading up to watchtower deck
        val rampLen = 7.5f
        for (i in 0 until 10) {
            val t = (i + 0.5f) / 10f
            b.addBox(cx, baseY + t * 6.0f, cz + 2.2f + (1f - t) * rampLen, 1.8f, 0.25f, 1.0f, wood)
        }
        supports.add(Aabb(cx - 2.2f, baseY, cz - 2.2f, cx + 2.2f, topY + 0.18f, cz + 2.2f))
        supports.add(
            Aabb(
                cx - 1.0f, baseY, cz + 2.2f,
                cx + 1.0f, topY + 0.18f, cz + 2.2f + rampLen,
                isRamp = true, rampAxisZ = true, rampLowY = topY + 0.15f, rampHighY = baseY,
            ),
        )
    }

    private fun buildBridge(
        b: MeshBuilder,
        solids: MutableList<Aabb>,
        supports: MutableList<Aabb>,
        cx: Float,
        cz: Float,
        width: Float,
        length: Float,
    ) {
        val deckY = 1.4f
        val hw = width * 0.5f
        val hl = length * 0.5f
        val steel = 0xFF475569.toInt()
        val deck = 0xFF334155.toInt()
        // Road deck + guard rails + steel truss arches
        b.addBox(cx, deckY, cz, width, 0.45f, length, deck, roughness = 0.8f)
        b.addBox(cx - hw + 0.2f, deckY + 0.7f, cz, 0.3f, 1.1f, length, steel, metallic = 0.6f)
        b.addBox(cx + hw - 0.2f, deckY + 0.7f, cz, 0.3f, 1.1f, length, steel, metallic = 0.6f)
        for (pz in listOf(-hl + 2f, 0f, hl - 2f)) {
            b.addBox(cx - hw + 0.4f, deckY - 1.8f, cz + pz, 0.6f, 3.6f, 0.6f, steel)
            b.addBox(cx + hw - 0.4f, deckY - 1.8f, cz + pz, 0.6f, 3.6f, 0.6f, steel)
        }
        supports.add(Aabb(cx - hw, -3f, cz - hl, cx + hw, deckY + 0.24f, cz + hl))
        solids.add(Aabb(cx - hw - 0.2f, deckY, cz - hl, cx - hw + 0.35f, deckY + 1.3f, cz + hl))
        solids.add(Aabb(cx + hw - 0.35f, deckY, cz - hl, cx + hw + 0.2f, deckY + 1.3f, cz + hl))
    }

    private fun addPineTree(b: MeshBuilder, solids: MutableList<Aabb>, x: Float, y: Float, z: Float, scale: Float) {
        b.addBox(x, y + 1.5f * scale, z, 0.42f * scale, 3.0f * scale, 0.42f * scale, 0xFF4A321F.toInt(), roughness = 0.9f)
        b.addEllipsoid(x, y + 3.4f * scale, z, 1.9f * scale, 1.4f * scale, 1.9f * scale, 0xFF1E4620.toInt(), rings = 6, sectors = 8, roughness = 0.88f)
        b.addEllipsoid(x, y + 4.8f * scale, z, 1.4f * scale, 1.3f * scale, 1.4f * scale, 0xFF255928.toInt(), rings = 6, sectors = 8, roughness = 0.88f)
        b.addEllipsoid(x, y + 6.0f * scale, z, 0.85f * scale, 1.1f * scale, 0.85f * scale, 0xFF2E6F32.toInt(), rings = 5, sectors = 8, roughness = 0.88f)
        solids.add(Aabb(x - 0.35f * scale, y, z - 0.35f * scale, x + 0.35f * scale, y + 3.5f * scale, z + 0.35f * scale))
    }

    private fun addPalmTree(b: MeshBuilder, solids: MutableList<Aabb>, x: Float, y: Float, z: Float) {
        b.addBox(x, y + 2.4f, z, 0.34f, 4.8f, 0.34f, 0xFF6B4C35.toInt(), roughness = 0.9f)
        for (i in 0 until 5) {
            val a = (i * 2f * PI / 5f).toFloat()
            b.addBox(x + cos(a) * 1.1f, y + 4.85f, z + sin(a) * 1.1f, 2.2f, 0.14f, 0.55f, 0xFF2F6F31.toInt(), roughness = 0.8f)
        }
        solids.add(Aabb(x - 0.3f, y, z - 0.3f, x + 0.3f, y + 4.2f, z + 0.3f))
    }

    private fun buildSkyDome(): GpuMesh {
        val b = MeshBuilder()
        b.addEllipsoid(0f, 0f, 0f, 360f, 240f, 360f, 0xFFFFFFFF.toInt(), rings = 10, sectors = 18, roughness = 1.0f)
        return b.build()
    }

    private fun buildZoneCylinder(): GpuMesh {
        val b = MeshBuilder()
        val sectors = 48
        val (r, g, bl, _) = MeshBuilder.argbToFloats(0xFF2563EB.toInt())
        for (j in 0 until sectors) {
            val a0 = (2.0 * PI * j / sectors).toFloat()
            val a1 = (2.0 * PI * (j + 1) / sectors).toFloat()
            val x0 = cos(a0); val z0 = sin(a0)
            val x1 = cos(a1); val z1 = sin(a1)
            b.addQuad(x0, -8f, z0, x1, -8f, z1, x1, 65f, z1, x0, 65f, z0, r, g, bl, 0.28f, roughness = 0.2f, metallic = 0.1f)
        }
        return b.build()
    }
}
