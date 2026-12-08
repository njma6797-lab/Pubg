package com.example.engine3d

import android.content.Context
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.model.AnimState
import com.example.model.AttachmentType
import com.example.model.CameraPerspective
import com.example.model.CharacterAppearance
import com.example.model.GraphicsQuality
import com.example.model.TimeOfDay
import com.example.model.VehicleType
import com.example.model.WeaponArsenal
import com.example.model.WeatherType
import java.util.concurrent.ConcurrentHashMap
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin

enum class GlViewportMode {
    SHOWCASE,
    GAMEPLAY,
}

class BattleGlRenderer(
    private val context: Context,
) : GLSurfaceView.Renderer {

    private val shader = ShaderProgram()
    private var worldData: WorldData? = null
    private var lastDetailLevel = -1

    private val vehicleMeshes = HashMap<VehicleType, GpuMesh>()
    private val weaponMeshes = HashMap<String, GpuMesh>()
    private val characterMeshes = ConcurrentHashMap<String, Pair<CharacterAppearance, HumanoidMeshSet>>()
    private val characterAnimators = ConcurrentHashMap<String, AnimationController>()

    private var showcaseMeshes: HumanoidMeshSet? = null
    private var showcaseAppearance: CharacterAppearance? = null
    private val showcaseAnimator = AnimationController()

    private var tracerMesh: GpuMesh? = null
    private var fxSphereMesh: GpuMesh? = null
    private var lootBoxMesh: GpuMesh? = null
    private var rainDropMesh: GpuMesh? = null
    private var shadowDiscMesh: GpuMesh? = null

    @Volatile var mode: GlViewportMode = GlViewportMode.SHOWCASE
    @Volatile var graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH
    @Volatile var perspective: CameraPerspective = CameraPerspective.TPP
    @Volatile var weather: WeatherType = WeatherType.CLEAR
    @Volatile var timeOfDay: TimeOfDay = TimeOfDay.SUNSET
    @Volatile var showcaseYawDeg: Float = 20f
    @Volatile var showcaseZoom: Float = 2.9f
    @Volatile var showcaseAnim: AnimState = AnimState.IDLE
    @Volatile var showcaseWeaponId: String = WeaponArsenal.M4_NEGM.id
    @Volatile var showcaseAttachment: AttachmentType = AttachmentType.RED_DOT
    @Volatile var pendingShowcaseAppearance: CharacterAppearance = CharacterAppearance()

    @Volatile var simulation: BattleSimulation? = null
    @Volatile var inputProvider: (() -> PlayerInputFrame)? = null
    @Volatile var onFrameTick: ((BattleSimulation) -> Unit)? = null

    private val viewMatrix = FloatArray(16)
    private val projMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var lastFrameNs = System.nanoTime()
    private var aspectRatio = 1.6f
    private var weatherAnimTime = 0f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)

        shader.compile()
        lastDetailLevel = graphicsQuality.detailLevel
        worldData = WorldMapGenerator.buildWorld(lastDetailLevel)

        VehicleType.entries.forEach { vehicleMeshes[it] = VehicleMeshFactory.buildVehicleMesh(it) }
        WeaponArsenal.all.forEach { w ->
            weaponMeshes[w.id] = WeaponMeshFactory.buildWeaponMesh(w, AttachmentType.RED_DOT)
        }
        tracerMesh = MeshBuilder().apply { addBox(0f, 0f, 0.5f, 0.04f, 0.04f, 1.0f, 0xFFFDE047.toInt()) }.build()
        fxSphereMesh = MeshBuilder().apply { addEllipsoid(0f, 0f, 0f, 1f, 1f, 1f, 0xFFF97316.toInt(), rings = 8, sectors = 10) }.build()
        lootBoxMesh = MeshBuilder().apply {
            addBox(0f, 0.18f, 0f, 0.56f, 0.34f, 0.42f, 0xFF3F4E3A.toInt())
            addBox(0f, 0.36f, 0f, 0.58f, 0.06f, 0.44f, 0xFFF5B82E.toInt())
        }.build()
        rainDropMesh = MeshBuilder().apply { addBox(0f, 0f, 0f, 0.02f, 0.45f, 0.02f, 0xFF93C5FD.toInt()) }.build()
        shadowDiscMesh = MeshBuilder().apply {
            addEllipsoid(0f, 0.03f, 0f, 0.45f, 0.02f, 0.45f, 0xFF000000.toInt(), rings = 4, sectors = 12)
        }.build()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES30.glViewport(0, 0, width, height)
        aspectRatio = width.toFloat() / height.coerceAtLeast(1).toFloat()
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000.0f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now
        weatherAnimTime += dt

        if (graphicsQuality.detailLevel != lastDetailLevel) {
            lastDetailLevel = graphicsQuality.detailLevel
            worldData = WorldMapGenerator.buildWorld(lastDetailLevel)
        }

        val (skyR, skyG, skyB, sunDir, sunCol, ambSky, ambGnd, fogCol, fogDens) = computeLightingParams()
        GLES30.glClearColor(skyR, skyG, skyB, 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        shader.use()
        GLES30.glUniform3f(shader.uLightDir, sunDir[0], sunDir[1], sunDir[2])
        GLES30.glUniform3f(shader.uSunColor, sunCol[0], sunCol[1], sunCol[2])
        GLES30.glUniform3f(shader.uAmbientSky, ambSky[0], ambSky[1], ambSky[2])
        GLES30.glUniform3f(shader.uAmbientGround, ambGnd[0], ambGnd[1], ambGnd[2])
        GLES30.glUniform3f(shader.uFogColor, fogCol[0], fogCol[1], fogCol[2])
        GLES30.glUniform1f(shader.uFogDensity, fogDens)
        GLES30.glUniform4f(shader.uColorTint, 1f, 1f, 1f, 1f)
        GLES30.glUniform1f(shader.uEmissive, 0f)
        GLES30.glUniform1f(shader.uShadowPass, 0f)

        if (mode == GlViewportMode.SHOWCASE) {
            renderShowcase(dt)
        } else {
            renderGameplay(dt)
        }
    }

    private fun renderShowcase(dt: Float) {
        val app = pendingShowcaseAppearance
        if (showcaseAppearance != app || showcaseMeshes == null) {
            showcaseMeshes?.dispose()
            showcaseMeshes = HumanoidMeshSet(app)
            showcaseAppearance = app
        }
        val camDist = showcaseZoom.coerceIn(1.5f, 4.6f)
        val camX = 0f
        val camY = 1.08f
        val camZ = camDist

        Matrix.perspectiveM(projMatrix, 0, 42f, aspectRatio, 0.1f, 80f)
        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, 0f, 0.96f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
        GLES30.glUniform3f(shader.uCameraPos, camX, camY, camZ)
        GLES30.glUniform1f(shader.uMuzzleIntensity, 0f)

        // Tactical pedestal platform
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0f, -0.14f, 0f)
        Matrix.scaleM(modelMatrix, 0, 1.8f, 0.3f, 1.8f)
        drawMesh(lootBoxMesh, 0.35f, 0.45f, 0.6f)

        // Contact shadow
        if (graphicsQuality.shadowEnabled) {
            GLES30.glUniform1f(shader.uShadowPass, 1f)
            Matrix.setIdentityM(modelMatrix, 0)
            drawMesh(shadowDiscMesh)
            GLES30.glUniform1f(shader.uShadowPass, 0f)
        }

        val pose = showcaseAnimator.update(
            dt = dt,
            animState = showcaseAnim,
            aimPitchDeg = 0f,
            isSpeaking = false,
            stanceVariant = app.idleStance,
            victoryVariant = app.victoryPose,
        )
        val wMesh = weaponMeshes[showcaseWeaponId]
        showcaseMeshes?.let { meshes ->
            HumanoidRenderer.drawCharacter(
                shader = shader,
                vpMatrix = vpMatrix,
                meshes = meshes,
                pose = pose,
                worldX = 0f, worldY = 0f, worldZ = 0f,
                yawDeg = showcaseYawDeg,
                weaponMesh = wMesh,
            )
        }
    }

    private fun renderGameplay(dt: Float) {
        val sim = simulation ?: return
        val input = inputProvider?.invoke() ?: PlayerInputFrame()
        if (sim.isHost || !sim.isLanMatch) {
            sim.tick(dt, input)
        } else {
            // Client predicts local movement / aim while receiving authoritative snapshots
            sim.tick(dt, input)
        }
        onFrameTick?.invoke(sim)

        val local = sim.combatants[sim.localPlayerId] ?: return
        val fov = if (local.isAiming) local.activeWeapon.adsFov else 62f
        val drawDist = graphicsQuality.drawDistance
        Matrix.perspectiveM(projMatrix, 0, fov, aspectRatio, 0.15f, drawDist + 140f)

        val yawRad = local.yawDeg * GlMath.DEG_TO_RAD
        val pitchRad = local.pitchDeg * GlMath.DEG_TO_RAD
        val lookX = sin(yawRad) * cos(pitchRad)
        val lookY = -sin(pitchRad)
        val lookZ = cos(yawRad) * cos(pitchRad)

        val eyeY = local.y + if (local.vehicleId >= 0) 1.55f else if (local.isProne) 0.42f else if (local.isCrouching) 1.05f else 1.56f
        val camDist = when {
            local.vehicleId >= 0 -> 5.8f
            perspective == CameraPerspective.FPP || (local.isAiming && local.activeWeapon.adsFov < 26f) -> 0.12f
            local.isAiming -> 1.45f
            else -> 3.35f
        }
        val rightX = -cos(yawRad)
        val rightZ = sin(yawRad)
        val shoulderOff = if (camDist < 0.5f) 0f else 0.45f

        var camX = local.x - lookX * camDist + rightX * shoulderOff
        var camY = eyeY - lookY * camDist + if (camDist < 0.5f) 0f else 0.35f
        var camZ = local.z - lookZ * camDist + rightZ * shoulderOff

        val terrainUnderCam = GlMath.sampleTerrainHeight(camX, camZ) + 0.45f
        if (camY < terrainUnderCam) camY = terrainUnderCam

        val targetX = local.x + lookX * 18f
        val targetY = eyeY + lookY * 18f
        val targetZ = local.z + lookZ * 18f

        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, targetX, targetY, targetZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
        GLES30.glUniform3f(shader.uCameraPos, camX, camY, camZ)

        // Muzzle flash dynamic lighting
        val muzzleShooter = sim.combatants.values.firstOrNull { it.muzzleFlashTimer > 0f }
        if (muzzleShooter != null) {
            GLES30.glUniform3f(shader.uMuzzlePos, muzzleShooter.x, muzzleShooter.y + 1.4f, muzzleShooter.z)
            GLES30.glUniform1f(shader.uMuzzleIntensity, 3.8f)
        } else {
            GLES30.glUniform1f(shader.uMuzzleIntensity, 0f)
        }

        val world = worldData ?: return

        // Sky dome centered on camera
        GLES30.glDisable(GLES30.GL_DEPTH_TEST)
        GLES30.glUniform1f(shader.uEmissive, 0.75f)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, camX, camY - 20f, camZ)
        drawMesh(world.skyDomeMesh)
        GLES30.glUniform1f(shader.uEmissive, 0f)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)

        // Terrain, Structures, Foliage, Water
        Matrix.setIdentityM(modelMatrix, 0)
        drawMesh(world.terrainMesh)
        drawMesh(world.structuresMesh)
        drawMesh(world.foliageMesh)
        drawMesh(world.waterMesh)

        // Ground Loot Crates
        for (loot in sim.loots) {
            if (loot.collected) continue
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, loot.x, loot.y + 0.05f * sin(weatherAnimTime * 3f + loot.id), loot.z)
            Matrix.rotateM(modelMatrix, 0, (weatherAnimTime * 45f) % 360f, 0f, 1f, 0f)
            drawMesh(lootBoxMesh)
        }

        // 3D Vehicles
        for (veh in sim.vehicles) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, veh.x, veh.y, veh.z)
            Matrix.rotateM(modelMatrix, 0, veh.yawDeg, 0f, 1f, 0f)
            drawMesh(vehicleMeshes[veh.type])
        }

        // 3D Human Combatants & Zombies
        for (c in sim.combatants.values) {
            if (c.vehicleId >= 0) continue
            if (c.isLocal && camDist < 0.4f) continue // Skip self mesh in FPP/4x scope
            val dx = c.x - camX; val dz = c.z - camZ
            if (dx * dx + dz * dz > drawDist * drawDist) continue

            val cached = characterMeshes[c.id]
            val meshSet = if (cached != null && cached.first == c.appearance) {
                cached.second
            } else {
                cached?.second?.dispose()
                HumanoidMeshSet(c.appearance).also { characterMeshes[c.id] = c.appearance to it }
            }
            val animator = characterAnimators.getOrPut(c.id) { AnimationController() }
            val pose = animator.update(
                dt = dt,
                animState = c.animState,
                aimPitchDeg = c.pitchDeg,
                isSpeaking = c.isSpeaking,
                stanceVariant = c.appearance.idleStance,
                victoryVariant = c.appearance.victoryPose,
            )

            // Contact shadow
            if (graphicsQuality.shadowEnabled && c.isAlive) {
                GLES30.glUniform1f(shader.uShadowPass, 1f)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, c.x, c.y + 0.02f, c.z)
                drawMesh(shadowDiscMesh)
                GLES30.glUniform1f(shader.uShadowPass, 0f)
            }

            if (c.isZombie) {
                GLES30.glUniform4f(shader.uColorTint, 0.55f, 0.85f, 0.55f, 1f)
            }
            val wMesh = if (c.isZombie) null else weaponMeshes[c.activeWeapon.id]
            HumanoidRenderer.drawCharacter(
                shader = shader,
                vpMatrix = vpMatrix,
                meshes = meshSet,
                pose = pose,
                worldX = c.x, worldY = c.y, worldZ = c.z,
                yawDeg = c.yawDeg,
                weaponMesh = wMesh,
            )
            if (c.isZombie) {
                GLES30.glUniform4f(shader.uColorTint, 1f, 1f, 1f, 1f)
            }
        }

        // Grenades
        for (g in sim.grenades) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, g.x, g.y + 0.1f, g.z)
            Matrix.scaleM(modelMatrix, 0, 0.14f, 0.16f, 0.14f)
            drawMesh(fxSphereMesh, 0.2f, 0.5f, 0.2f)
        }

        // Explosions
        for (ex in sim.explosions) {
            val scale = (1f - ex.life / 0.65f) * 5.2f + 0.8f
            GLES30.glUniform1f(shader.uEmissive, 0.85f)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, ex.x, ex.y, ex.z)
            Matrix.scaleM(modelMatrix, 0, scale, scale, scale)
            drawMesh(fxSphereMesh, 1.0f, 0.52f, 0.12f, (ex.life / 0.65f).coerceIn(0f, 1f))
            GLES30.glUniform1f(shader.uEmissive, 0f)
        }

        // Bullet Tracers
        GLES30.glUniform1f(shader.uEmissive, 1.0f)
        for (t in sim.tracers) {
            val midX = (t.sx + t.ex) * 0.5f
            val midY = (t.sy + t.ey) * 0.5f
            val midZ = (t.sz + t.ez) * 0.5f
            val dx = t.ex - t.sx; val dy = t.ey - t.sy; val dz = t.ez - t.sz
            val len = kotlin.math.sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.1f)
            val yaw = kotlin.math.atan2(dx, dz) * GlMath.RAD_TO_DEG
            val pitch = -kotlin.math.asin((dy / len).coerceIn(-1f, 1f)) * GlMath.RAD_TO_DEG
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, t.sx, t.sy, t.sz)
            Matrix.rotateM(modelMatrix, 0, yaw, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, pitch, 1f, 0f, 0f)
            Matrix.scaleM(modelMatrix, 0, 1f, 1f, len.coerceAtMost(35f))
            drawMesh(tracerMesh)
        }
        GLES30.glUniform1f(shader.uEmissive, 0f)

        // Shrinking Safe Zone Ring Wall
        GLES30.glDepthMask(false)
        GLES30.glUniform1f(shader.uEmissive, 0.65f)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, sim.zoneCenterX, 0f, sim.zoneCenterZ)
        Matrix.scaleM(modelMatrix, 0, sim.zoneRadius, 1f, sim.zoneRadius)
        drawMesh(world.zoneWallMesh)
        GLES30.glUniform1f(shader.uEmissive, 0f)

        // Weather Particles (Rain / Sandstorm)
        if (weather == WeatherType.RAIN || weather == WeatherType.SANDSTORM) {
            val count = if (graphicsQuality == GraphicsQuality.LOW) 24 else 48
            for (i in 0 until count) {
                val px = camX + sin(i * 7.3f + weatherAnimTime * 2f) * 14f
                val pz = camZ + cos(i * 11.1f + weatherAnimTime * 2f) * 14f
                val py = camY - 4f + ((12f - (weatherAnimTime * 16f + i * 1.7f) % 12f))
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, px, py, pz)
                if (weather == WeatherType.SANDSTORM) {
                    drawMesh(rainDropMesh, 0.85f, 0.68f, 0.42f, 0.55f)
                } else {
                    drawMesh(rainDropMesh, 0.65f, 0.82f, 1.0f, 0.55f)
                }
            }
        }
        GLES30.glDepthMask(true)
    }

    private fun drawMesh(mesh: GpuMesh?, r: Float = 1f, g: Float = 1f, b: Float = 1f, a: Float = 1f) {
        if (mesh == null) return
        GLES30.glUniform4f(shader.uColorTint, r, g, b, a)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(shader.uModelMatrix, 1, false, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(shader.uMvpMatrix, 1, false, mvpMatrix, 0)
        mesh.draw()
    }

    private data class LightSetup(
        val skyR: Float, val skyG: Float, val skyB: Float,
        val sunDir: FloatArray,
        val sunCol: FloatArray,
        val ambSky: FloatArray,
        val ambGnd: FloatArray,
        val fogCol: FloatArray,
        val fogDens: Float,
    )

    private fun computeLightingParams(): LightSetup {
        val base = when (timeOfDay) {
            TimeOfDay.DAWN -> LightSetup(
                0.28f, 0.34f, 0.48f,
                floatArrayOf(0.8f, 0.35f, 0.45f),
                floatArrayOf(1.1f, 0.78f, 0.62f),
                floatArrayOf(0.32f, 0.38f, 0.55f),
                floatArrayOf(0.18f, 0.16f, 0.18f),
                floatArrayOf(0.35f, 0.38f, 0.48f),
                0.0042f,
            )
            TimeOfDay.NOON -> LightSetup(
                0.38f, 0.60f, 0.84f,
                floatArrayOf(0.35f, 0.92f, 0.25f),
                floatArrayOf(1.2f, 1.16f, 1.08f),
                floatArrayOf(0.42f, 0.55f, 0.72f),
                floatArrayOf(0.24f, 0.25f, 0.20f),
                floatArrayOf(0.55f, 0.68f, 0.82f),
                0.0028f,
            )
            TimeOfDay.SUNSET -> LightSetup(
                0.26f, 0.22f, 0.34f,
                floatArrayOf(-0.85f, 0.28f, -0.45f),
                floatArrayOf(1.25f, 0.68f, 0.38f),
                floatArrayOf(0.38f, 0.30f, 0.45f),
                floatArrayOf(0.20f, 0.14f, 0.14f),
                floatArrayOf(0.42f, 0.30f, 0.34f),
                0.0038f,
            )
            TimeOfDay.NIGHT -> LightSetup(
                0.05f, 0.08f, 0.14f,
                floatArrayOf(0.4f, 0.82f, -0.4f),
                floatArrayOf(0.42f, 0.52f, 0.75f),
                floatArrayOf(0.12f, 0.18f, 0.32f),
                floatArrayOf(0.06f, 0.08f, 0.10f),
                floatArrayOf(0.06f, 0.09f, 0.15f),
                0.0065f,
            )
        }
        return when (weather) {
            WeatherType.CLEAR -> base
            WeatherType.RAIN -> base.copy(
                skyR = base.skyR * 0.65f, skyG = base.skyG * 0.7f, skyB = base.skyB * 0.78f,
                fogCol = floatArrayOf(0.28f, 0.34f, 0.42f),
                fogDens = 0.0075f,
            )
            WeatherType.SANDSTORM -> base.copy(
                skyR = 0.62f, skyG = 0.46f, skyB = 0.28f,
                fogCol = floatArrayOf(0.68f, 0.52f, 0.32f),
                fogDens = 0.0115f,
            )
            WeatherType.FOG -> base.copy(
                skyR = 0.52f, skyG = 0.56f, skyB = 0.62f,
                fogCol = floatArrayOf(0.54f, 0.58f, 0.64f),
                fogDens = 0.014f,
            )
        }
    }
}
