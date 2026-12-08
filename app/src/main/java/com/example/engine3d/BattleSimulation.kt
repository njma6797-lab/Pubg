package com.example.engine3d

import com.example.model.AnimState
import com.example.model.AttachmentType
import com.example.model.CharacterAppearance
import com.example.model.GameMode
import com.example.model.Gender
import com.example.model.KillFeedEntry
import com.example.model.LobbyPlayer
import com.example.model.MatchResult
import com.example.model.PlayerLoadout
import com.example.model.TimeOfDay
import com.example.model.VehicleType
import com.example.model.WeaponArsenal
import com.example.model.WeaponCategory
import com.example.model.WeaponSpec
import com.example.model.WeatherType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

data class CombatantState(
    val id: String,
    val name: String,
    val isLocal: Boolean,
    val isBot: Boolean,
    val isZombie: Boolean,
    val teamId: Int,
    var appearance: CharacterAppearance,
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var vz: Float = 0f,
    var yawDeg: Float = 0f,
    var pitchDeg: Float = 0f,
    var health: Float = 100f,
    var maxHealth: Float = 100f,
    var armor: Float = 50f,
    var maxArmor: Float = 100f,
    var isCrouching: Boolean = false,
    var isProne: Boolean = false,
    var isAiming: Boolean = false,
    var isSprinting: Boolean = false,
    var isGrounded: Boolean = true,
    var isAlive: Boolean = true,
    var respawnTimer: Float = 0f,
    var animState: AnimState = AnimState.IDLE,
    var activeSlot: Int = 0, // 0=primary, 1=secondary, 2=sidearm, 3=melee
    val weaponIds: Array<String> = arrayOf(
        WeaponArsenal.M4_NEGM.id,
        WeaponArsenal.AWM_FALCON.id,
        WeaponArsenal.P9_TACTICAL.id,
        WeaponArsenal.COMBAT_KATANA.id,
    ),
    val attachments: Array<AttachmentType> = arrayOf(
        AttachmentType.RED_DOT,
        AttachmentType.SCOPE_4X,
        AttachmentType.NONE,
        AttachmentType.NONE,
    ),
    val magAmmo: IntArray = intArrayOf(30, 5, 15, 0),
    val reserveAmmo: IntArray = intArrayOf(120, 20, 45, 0),
    var medkits: Int = 2,
    var grenades: Int = 2,
    var fireCooldown: Float = 0f,
    var reloadTimer: Float = 0f,
    var actionAnimTimer: Float = 0f,
    var muzzleFlashTimer: Float = 0f,
    var vehicleId: Int = -1,
    var kills: Int = 0,
    var deaths: Int = 0,
    var damageDealt: Int = 0,
    var shotsFired: Int = 0,
    var shotsHit: Int = 0,
    var isSpeaking: Boolean = false,
    var botMoveTimer: Float = 0f,
    var botGoalX: Float = 0f,
    var botGoalZ: Float = 0f,
) {
    val activeWeapon: WeaponSpec get() = WeaponArsenal.byId(weaponIds[activeSlot.coerceIn(0, 3)])
    val activeAttachment: AttachmentType get() = attachments[activeSlot.coerceIn(0, 3)]
}

data class VehicleEntity(
    val id: Int,
    val type: VehicleType,
    var x: Float,
    var y: Float,
    var z: Float,
    var yawDeg: Float,
    var speed: Float = 0f,
    var driverId: String? = null,
    var hp: Float = 250f,
)

enum class LootKind { WEAPON, AMMO, MEDKIT, ARMOR_VEST, HELMET, GRENADE }

data class WorldLoot(
    val id: Int,
    val kind: LootKind,
    val weaponId: String = WeaponArsenal.M4_NEGM.id,
    val x: Float,
    val y: Float,
    val z: Float,
    var collected: Boolean = false,
)

data class BulletTracer(
    val sx: Float, val sy: Float, val sz: Float,
    val ex: Float, val ey: Float, val ez: Float,
    var life: Float = 0.10f,
)

data class GrenadeEntity(
    var x: Float, var y: Float, var z: Float,
    var vx: Float, var vy: Float, var vz: Float,
    var fuse: Float = 2.2f,
    val ownerId: String,
)

data class ExplosionFx(
    val x: Float, val y: Float, val z: Float,
    var life: Float = 0.65f,
)

data class PlayerInputFrame(
    val moveX: Float = 0f,
    val moveY: Float = 0f,
    val yawDelta: Float = 0f,
    val pitchDelta: Float = 0f,
    val firing: Boolean = false,
    val aiming: Boolean = false,
    val sprinting: Boolean = false,
    val jumpPressed: Boolean = false,
    val crouchToggle: Boolean = false,
    val proneToggle: Boolean = false,
    val reloadPressed: Boolean = false,
    val grenadePressed: Boolean = false,
    val meleePressed: Boolean = false,
    val interactPressed: Boolean = false,
    val healPressed: Boolean = false,
    val switchSlot: Int = -1,
    val speaking: Boolean = false,
)

interface MatchEventCallback {
    fun onGunshot(weapon: WeaponSpec, distance: Float, pan: Float)
    fun onReloadSound()
    fun onExplosionSound(distance: Float)
    fun onHitMarker(isHeadshot: Boolean)
    fun onFootstep(isWater: Boolean)
    fun onMatchFinished(result: MatchResult)
}

class BattleSimulation(
    val mode: GameMode,
    val isLanMatch: Boolean,
    val isHost: Boolean,
    val localPlayerId: String,
    val weather: WeatherType,
    val timeOfDay: TimeOfDay,
    private val solidColliders: List<Aabb>,
    private val supportColliders: List<Aabb>,
    private val callback: MatchEventCallback?,
) {
    val combatants = LinkedHashMap<String, CombatantState>()
    val vehicles = ArrayList<VehicleEntity>()
    val loots = ArrayList<WorldLoot>()
    val tracers = ArrayList<BulletTracer>()
    val grenades = ArrayList<GrenadeEntity>()
    val explosions = ArrayList<ExplosionFx>()
    val killFeed = ArrayList<KillFeedEntry>()

    var zoneCenterX = 0f
    var zoneCenterZ = 0f
    var zoneRadius = 195f
    var zoneTargetRadius = 18f
    var matchElapsedSec = 0f
    var zombieWave = 1
    var teamRedScore = 0
    var teamBlueScore = 0
    var isMatchOver = false
    var hitMarkerTimer = 0f
    var lastHitHeadshot = false
    var nearbyLoot: WorldLoot? = null
    var nearbyVehicle: VehicleEntity? = null

    private var footstepAccum = 0f
    private var nextEntityId = 1
    private val remoteInputs = HashMap<String, PlayerInputFrame>()
    private var killFeedSeq = 1L

    fun initializeMatch(
        localName: String,
        localAppearance: CharacterAppearance,
        localLoadout: PlayerLoadout,
        lanPlayers: List<LobbyPlayer>,
    ) {
        combatants.clear()
        vehicles.clear()
        loots.clear()
        tracers.clear()
        grenades.clear()
        explosions.clear()
        killFeed.clear()
        matchElapsedSec = 0f
        zombieWave = 1
        teamRedScore = 0
        teamBlueScore = 0
        isMatchOver = false
        zoneCenterX = 0f
        zoneCenterZ = 0f
        zoneRadius = if (mode == GameMode.BATTLE_ROYALE) 195f else 140f

        if (isLanMatch) {
            // Strictly real connected LAN operators — zero fake bots!
            lanPlayers.forEachIndexed { index, lp ->
                val angle = (index.toFloat() / lanPlayers.size.coerceAtLeast(1)) * 2f * PI.toFloat()
                val spawnR = if (mode == GameMode.BATTLE_ROYALE) 46f else 28f
                val sx = cos(angle) * spawnR
                val sz = sin(angle) * spawnR
                val sy = sampleSupportHeight(sx, 2f, sz)
                val c = CombatantState(
                    id = lp.playerId,
                    name = lp.callsign,
                    isLocal = lp.playerId == localPlayerId,
                    isBot = false,
                    isZombie = false,
                    teamId = lp.teamId,
                    appearance = lp.appearance,
                    x = sx, y = sy, z = sz,
                    yawDeg = (angle * GlMath.RAD_TO_DEG + 180f) % 360f,
                )
                if (c.isLocal) applyLoadout(c, localLoadout)
                combatants[c.id] = c
            }
        } else {
            // Offline Single-Player Modes (BR Solo Practice, TDM, FFA, Zombie Survival, Training)
            val sy = sampleSupportHeight(0f, 5f, 32f)
            val local = CombatantState(
                id = localPlayerId,
                name = localName,
                isLocal = true,
                isBot = false,
                isZombie = false,
                teamId = 0,
                appearance = localAppearance,
                x = 0f, y = sy, z = 32f,
                yawDeg = 180f,
            )
            applyLoadout(local, localLoadout)
            if (mode == GameMode.TRAINING) {
                local.reserveAmmo[0] = 999
                local.reserveAmmo[1] = 999
                local.reserveAmmo[2] = 999
                local.grenades = 9
                local.medkits = 9
            }
            combatants[local.id] = local

            val botCount = when (mode) {
                GameMode.BATTLE_ROYALE -> 11
                GameMode.TEAM_DEATHMATCH -> 7
                GameMode.FREE_FOR_ALL -> 7
                GameMode.ZOMBIE_SURVIVAL -> 8
                GameMode.TRAINING -> 6
            }
            val names = listOf("Viper", "Scorpion", "Falcon", "Ghost", "Nomad", "Atlas", "Kestrel", "Orion", "Lynx", "Reaper", "Titan")
            for (i in 0 until botCount) {
                val angle = (i.toFloat() / botCount) * 2f * PI.toFloat()
                val rad = if (mode == GameMode.TRAINING) 26f else 38f + (i % 3) * 24f
                val bx = if (mode == GameMode.TRAINING) (-15f + i * 6f) else cos(angle) * rad
                val bz = if (mode == GameMode.TRAINING) -18f else sin(angle) * rad
                val by = sampleSupportHeight(bx, 6f, bz)
                val isZ = mode == GameMode.ZOMBIE_SURVIVAL
                val team = if (mode == GameMode.TEAM_DEATHMATCH) (if (i % 2 == 0) 1 else 0) else i + 1
                val app = CharacterAppearance(
                    gender = if (i % 3 == 0) Gender.FEMALE else Gender.MALE,
                    skinToneIndex = if (isZ) 0 else i % 6,
                    hairStyle = (i + 1) % 5,
                    beardStyle = if (i % 2 == 0) 1 else 0,
                    jacketStyle = if (isZ) 0 else 1,
                    jacketColorIndex = if (isZ) 1 else (i % 7),
                    shirtColorIndex = if (isZ) 1 else ((i + 2) % 7),
                    pantsColorIndex = i % 5,
                    helmetLevel = if (isZ || mode == GameMode.TRAINING) 0 else (i % 4),
                    vestLevel = if (isZ) 0 else (i % 3),
                    backpackLevel = if (isZ) 0 else (i % 3),
                )
                val bot = CombatantState(
                    id = "bot_$i",
                    name = if (isZ) "Infected-${i + 1}" else names[i % names.size],
                    isLocal = false,
                    isBot = true,
                    isZombie = isZ,
                    teamId = team,
                    appearance = app,
                    x = bx, y = by, z = bz,
                    health = if (isZ) 85f else 100f,
                    maxHealth = if (isZ) 85f else 100f,
                    armor = if (isZ) 0f else 40f,
                    activeSlot = if (isZ) 3 else 0,
                )
                if (!isZ) {
                    val wList = WeaponArsenal.all.filter { it.category != WeaponCategory.MELEE }
                    bot.weaponIds[0] = wList[i % wList.size].id
                }
                combatants[bot.id] = bot
            }
        }

        spawnVehicles()
        spawnLoot()
    }

    private fun applyLoadout(c: CombatantState, loadout: PlayerLoadout) {
        c.weaponIds[0] = loadout.primaryWeaponId
        c.weaponIds[1] = loadout.secondaryWeaponId
        c.weaponIds[2] = loadout.sidearmId
        c.weaponIds[3] = loadout.meleeId
        c.attachments[0] = loadout.primaryAttachment
        c.attachments[1] = loadout.secondaryAttachment
        for (slot in 0..2) {
            val spec = WeaponArsenal.byId(c.weaponIds[slot])
            c.magAmmo[slot] = spec.magSize
            c.reserveAmmo[slot] = spec.reserveMax / 2
        }
    }

    private fun spawnVehicles() {
        val spots = listOf(
            Triple(VehicleType.SUV_4X4, -10f, 38f),
            Triple(VehicleType.SEDAN, 12f, 38f),
            Triple(VehicleType.MOTORCYCLE, 4f, -38f),
            Triple(VehicleType.ARMORED_TRUCK, 68f, -62f),
            Triple(VehicleType.SUV_4X4, -76f, 18f),
            Triple(VehicleType.MOTORCYCLE, 28f, 94f),
        )
        for ((type, vx, vz) in spots) {
            val vy = GlMath.sampleTerrainHeight(vx, vz)
            vehicles.add(VehicleEntity(nextEntityId++, type, vx, vy, vz, yawDeg = (nextEntityId * 45f) % 360f))
        }
    }

    private fun spawnLoot() {
        val weaponPool = WeaponArsenal.all.filter { it.category != WeaponCategory.MELEE }
        for (i in 0 until 34) {
            val angle = i * 2.1f
            val rad = 10f + (i * 3.8f)
            val lx = cos(angle) * rad
            val lz = sin(angle) * rad
            val ly = sampleSupportHeight(lx, 5f, lz)
            if (ly < GlMath.WATER_LEVEL + 0.3f) continue
            val kind = when (i % 6) {
                0, 1 -> LootKind.WEAPON
                2 -> LootKind.AMMO
                3 -> LootKind.MEDKIT
                4 -> LootKind.ARMOR_VEST
                else -> if (i % 12 == 5) LootKind.HELMET else LootKind.GRENADE
            }
            loots.add(
                WorldLoot(
                    id = nextEntityId++,
                    kind = kind,
                    weaponId = weaponPool[i % weaponPool.size].id,
                    x = lx, y = ly, z = lz,
                ),
            )
        }
    }

    fun setRemoteInput(playerId: String, input: PlayerInputFrame) {
        remoteInputs[playerId] = input
    }

    fun tick(dtRaw: Float, localInput: PlayerInputFrame) {
        if (isMatchOver) return
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        matchElapsedSec += dt
        if (hitMarkerTimer > 0f) hitMarkerTimer = (hitMarkerTimer - dt).coerceAtLeast(0f)

        // Update tracers & explosions
        tracers.removeAll { it.life -= dt; it.life <= 0f }
        explosions.removeAll { it.life -= dt; it.life <= 0f }

        // Update grenades
        updateGrenades(dt)

        // Safe Zone Shrinking in Battle Royale
        if (mode == GameMode.BATTLE_ROYALE && matchElapsedSec > 12f) {
            zoneRadius = (zoneRadius - dt * 1.45f).coerceAtLeast(zoneTargetRadius)
        }

        // Update all combatants
        for (c in combatants.values) {
            if (!c.isAlive) {
                if (mode == GameMode.TEAM_DEATHMATCH || mode == GameMode.FREE_FOR_ALL || mode == GameMode.TRAINING) {
                    c.respawnTimer -= dt
                    if (c.respawnTimer <= 0f) respawnCombatant(c)
                }
                continue
            }

            if (c.fireCooldown > 0f) c.fireCooldown -= dt
            if (c.muzzleFlashTimer > 0f) c.muzzleFlashTimer -= dt
            if (c.actionAnimTimer > 0f) c.actionAnimTimer -= dt
            if (c.reloadTimer > 0f) {
                c.reloadTimer -= dt
                if (c.reloadTimer <= 0f) finishReload(c)
            }

            // Outside Safe Zone damage
            if (mode == GameMode.BATTLE_ROYALE) {
                val dZone = sqrt((c.x - zoneCenterX) * (c.x - zoneCenterX) + (c.z - zoneCenterZ) * (c.z - zoneCenterZ))
                if (dZone > zoneRadius) {
                    applyDamage(c, dt * 4.5f, attacker = null, weaponName = "Safe Zone", isHeadshot = false)
                }
            }

            val input = when {
                c.isLocal -> localInput
                c.isBot -> computeBotInput(c, dt)
                else -> remoteInputs[c.id] ?: PlayerInputFrame()
            }
            c.isSpeaking = input.speaking

            if (c.vehicleId >= 0) {
                updateDriving(c, input, dt)
            } else {
                updateOnFoot(c, input, dt)
            }
        }

        // Update nearby prompts for local player
        val local = combatants[localPlayerId]
        if (local != null && local.isAlive && local.vehicleId < 0) {
            nearbyLoot = loots.firstOrNull { !it.collected && distSq(local.x, local.z, it.x, it.z) < 4.5f && abs(local.y - it.y) < 2.2f }
            nearbyVehicle = vehicles.firstOrNull { it.driverId == null && distSq(local.x, local.z, it.x, it.z) < 9.5f }
        } else {
            nearbyLoot = null
            nearbyVehicle = null
        }

        // Zombie Survival wave progression
        if (mode == GameMode.ZOMBIE_SURVIVAL && !isLanMatch) {
            val aliveZombies = combatants.values.count { it.isZombie && it.isAlive }
            if (aliveZombies == 0) {
                zombieWave++
                spawnZombieWave(zombieWave)
            }
        }

        checkMatchEndCondition()
    }

    private fun updateOnFoot(c: CombatantState, input: PlayerInputFrame, dt: Float) {
        c.yawDeg = (c.yawDeg + input.yawDelta) % 360f
        c.pitchDeg = GlMath.clamp(c.pitchDeg + input.pitchDelta, -72f, 75f)

        if (input.crouchToggle) {
            c.isCrouching = !c.isCrouching
            if (c.isCrouching) c.isProne = false
        }
        if (input.proneToggle) {
            c.isProne = !c.isProne
            if (c.isProne) c.isCrouching = false
        }
        if (input.switchSlot in 0..3 && input.switchSlot != c.activeSlot) {
            c.activeSlot = input.switchSlot
            c.reloadTimer = 0f
            c.actionAnimTimer = 0.25f
        }
        if (input.reloadPressed && c.reloadTimer <= 0f) startReload(c)
        if (input.healPressed && c.medkits > 0 && c.health < c.maxHealth) {
            c.medkits--
            c.health = (c.health + 45f).coerceAtMost(c.maxHealth)
        }
        if (input.grenadePressed && c.grenades > 0 && c.actionAnimTimer <= 0f) {
            throwGrenade(c)
        }
        if (input.meleePressed && c.actionAnimTimer <= 0f) {
            performMelee(c)
        }
        if (input.interactPressed) {
            val loot = loots.firstOrNull { !it.collected && distSq(c.x, c.z, it.x, it.z) < 4.5f && abs(c.y - it.y) < 2.2f }
            if (loot != null) {
                pickupLoot(c, loot)
            } else {
                val veh = vehicles.firstOrNull { it.driverId == null && distSq(c.x, c.z, it.x, it.z) < 9.5f }
                if (veh != null) {
                    veh.driverId = c.id
                    c.vehicleId = veh.id
                    c.isCrouching = false
                    c.isProne = false
                    return
                }
            }
        }

        c.isAiming = input.aiming && !input.sprinting
        val moveMag = sqrt(input.moveX * input.moveX + input.moveY * input.moveY).coerceAtMost(1f)
        c.isSprinting = input.sprinting && moveMag > 0.35f && !c.isCrouching && !c.isProne && !c.isAiming

        val baseSpeed = when {
            c.isZombie -> 4.8f + min(2.5f, zombieWave * 0.25f)
            c.isProne -> 2.1f
            c.isCrouching -> 3.6f
            c.isAiming -> 3.8f
            c.isSprinting -> 8.6f
            else -> 6.1f
        }

        val yawRad = c.yawDeg * GlMath.DEG_TO_RAD
        val fwdX = sin(yawRad)
        val fwdZ = cos(yawRad)
        val rightX = -cos(yawRad)
        val rightZ = sin(yawRad)

        val wishX = fwdX * input.moveY + rightX * input.moveX
        val wishZ = fwdZ * input.moveY + rightZ * input.moveX

        val nx = c.x + wishX * baseSpeed * dt
        val nz = c.z + wishZ * baseSpeed * dt

        // Horizontal AABB collision resolution
        var resolvedX = GlMath.clamp(nx, -205f, 205f)
        var resolvedZ = GlMath.clamp(nz, -205f, 205f)
        val playerRadius = 0.42f
        for (box in solidColliders) {
            if (c.y + 1.65f > box.minY && c.y + 0.35f < box.maxY) {
                if (resolvedX + playerRadius > box.minX && resolvedX - playerRadius < box.maxX &&
                    c.z + playerRadius > box.minZ && c.z - playerRadius < box.maxZ
                ) {
                    resolvedX = c.x
                }
                if (resolvedX + playerRadius > box.minX && resolvedX - playerRadius < box.maxX &&
                    resolvedZ + playerRadius > box.minZ && resolvedZ - playerRadius < box.maxZ
                ) {
                    resolvedZ = c.z
                }
            }
        }
        c.x = resolvedX
        c.z = resolvedZ

        // Jump & Gravity & Support height (terrain + multi-story floors + ramps + bridges)
        val supportY = sampleSupportHeight(c.x, c.y + 0.9f, c.z)
        val inWater = supportY < GlMath.WATER_LEVEL - 0.15f
        if (input.jumpPressed && c.isGrounded && !inWater && !c.isProne) {
            c.vy = 7.4f
            c.isGrounded = false
            c.isCrouching = false
        }
        if (inWater) {
            c.y = GlMath.lerp(c.y, GlMath.WATER_LEVEL - 0.45f, dt * 6f)
            c.vy = 0f
            c.isGrounded = true
        } else {
            c.vy -= 19.6f * dt
            c.y += c.vy * dt
            if (c.y <= supportY) {
                c.y = supportY
                c.vy = 0f
                c.isGrounded = true
            } else {
                c.isGrounded = false
            }
        }

        // Firing
        if (input.firing && c.reloadTimer <= 0f) {
            if (c.activeWeapon.category == WeaponCategory.MELEE) {
                if (c.fireCooldown <= 0f) performMelee(c)
            } else {
                tryFireWeapon(c)
            }
        }

        // Footstep audio for local player
        if (c.isLocal && moveMag > 0.25f && c.isGrounded && !c.isProne) {
            footstepAccum += dt * (if (c.isSprinting) 3.1f else 2.1f)
            if (footstepAccum >= 1f) {
                footstepAccum = 0f
                callback?.onFootstep(inWater)
            }
        }

        // Animation State Selection
        c.animState = when {
            !c.isAlive -> AnimState.DEATH
            c.actionAnimTimer > 0f && c.activeWeapon.category == WeaponCategory.MELEE -> AnimState.MELEE
            c.reloadTimer > 0f -> AnimState.RELOAD
            inWater -> AnimState.SWIM
            !c.isGrounded -> AnimState.JUMP
            c.muzzleFlashTimer > 0f -> AnimState.SHOOT
            c.isProne -> AnimState.PRONE
            c.isCrouching -> AnimState.CROUCH
            c.isAiming -> AnimState.AIM
            c.isSprinting -> AnimState.SPRINT
            moveMag > 0.55f -> AnimState.RUN
            moveMag > 0.12f -> AnimState.WALK
            else -> AnimState.IDLE
        }
    }

    private fun updateDriving(c: CombatantState, input: PlayerInputFrame, dt: Float) {
        val veh = vehicles.firstOrNull { it.id == c.vehicleId } ?: run {
            c.vehicleId = -1
            return
        }
        c.yawDeg = (c.yawDeg + input.yawDelta) % 360f
        c.pitchDeg = GlMath.clamp(c.pitchDeg + input.pitchDelta, -35f, 45f)

        val maxSpd = when (veh.type) {
            VehicleType.MOTORCYCLE -> 26f
            VehicleType.SEDAN -> 22f
            VehicleType.SUV_4X4 -> 20f
            VehicleType.ARMORED_TRUCK -> 16f
        }
        val accel = if (input.moveY > 0.05f) 14f else if (input.moveY < -0.05f) -12f else 0f
        veh.speed = GlMath.clamp(veh.speed + accel * dt, -8f, maxSpd)
        if (abs(input.moveY) < 0.05f) veh.speed *= (1f - dt * 2.2f)

        if (abs(veh.speed) > 0.5f) {
            val steerSign = if (veh.speed >= 0f) 1f else -1f
            veh.yawDeg = (veh.yawDeg - input.moveX * 85f * steerSign * dt) % 360f
        }

        val rad = veh.yawDeg * GlMath.DEG_TO_RAD
        veh.x = GlMath.clamp(veh.x + sin(rad) * veh.speed * dt, -200f, 200f)
        veh.z = GlMath.clamp(veh.z + cos(rad) * veh.speed * dt, -200f, 200f)
        veh.y = sampleSupportHeight(veh.x, veh.y + 1.5f, veh.z)

        c.x = veh.x
        c.y = veh.y + 0.6f
        c.z = veh.z
        c.animState = AnimState.CROUCH

        if (input.interactPressed) {
            veh.driverId = null
            c.vehicleId = -1
            c.x = veh.x + cos(rad) * 2.1f
            c.z = veh.z - sin(rad) * 2.1f
            c.y = sampleSupportHeight(c.x, veh.y + 1.5f, c.z)
        }
    }

    private fun tryFireWeapon(c: CombatantState) {
        if (c.fireCooldown > 0f) return
        val slot = c.activeSlot.coerceIn(0, 2)
        if (c.magAmmo[slot] <= 0) {
            startReload(c)
            return
        }
        val spec = c.activeWeapon
        c.magAmmo[slot]--
        c.fireCooldown = spec.fireIntervalSec
        c.muzzleFlashTimer = 0.08f
        c.shotsFired++

        val eyeY = c.y + if (c.isProne) 0.35f else if (c.isCrouching) 1.05f else 1.52f
        val yawRad = c.yawDeg * GlMath.DEG_TO_RAD
        val pitchRad = c.pitchDeg * GlMath.DEG_TO_RAD
        val baseDir = Vec3(
            sin(yawRad) * cos(pitchRad),
            -sin(pitchRad),
            cos(yawRad) * cos(pitchRad),
        ).normalized()
        val origin = Vec3(c.x + baseDir.x * 0.55f, eyeY, c.z + baseDir.z * 0.55f)

        val spreadMul = (if (c.isAiming) 0.35f else 1.0f) *
            (if (c.activeAttachment == AttachmentType.FOREGRIP) 0.72f else 1.0f)

        for (p in 0 until spec.pellets) {
            val spread = spec.baseSpread * spreadMul
            val shotDir = Vec3(
                baseDir.x + (Random.nextFloat() - 0.5f) * spread,
                baseDir.y + (Random.nextFloat() - 0.5f) * spread,
                baseDir.z + (Random.nextFloat() - 0.5f) * spread,
            ).normalized()

            // World geometry intersection distance
            var bestDist = spec.rangeMeters
            for (box in solidColliders) {
                val hitD = GlMath.rayIntersectsAabb(origin, shotDir, box, bestDist)
                if (hitD != null && hitD < bestDist) bestDist = hitD
            }

            // Combatant intersection
            var hitTarget: CombatantState? = null
            var hitHead = false
            for (other in combatants.values) {
                if (other.id == c.id || !other.isAlive) continue
                if (mode == GameMode.TEAM_DEATHMATCH && other.teamId == c.teamId) continue
                val hCenter = Vec3(other.x, other.y + if (other.isCrouching) 0.95f else 1.48f, other.z)
                val bCenter = Vec3(other.x, other.y + if (other.isCrouching) 0.55f else 0.92f, other.z)
                val headHit = GlMath.rayIntersectsSphere(origin, shotDir, hCenter, 0.24f, bestDist)
                val bodyHit = GlMath.rayIntersectsSphere(origin, shotDir, bCenter, 0.44f, bestDist)
                val d = headHit ?: bodyHit
                if (d != null && d < bestDist) {
                    bestDist = d
                    hitTarget = other
                    hitHead = headHit != null
                }
            }

            val endPt = origin + shotDir * bestDist
            tracers.add(BulletTracer(origin.x, origin.y, origin.z, endPt.x, endPt.y, endPt.z))

            if (hitTarget != null) {
                c.shotsHit++
                val dmg = spec.damage * (if (hitHead) 1.85f else 1.0f)
                applyDamage(hitTarget, dmg, c, spec.nameEn, hitHead)
                if (c.isLocal) {
                    hitMarkerTimer = 0.22f
                    lastHitHeadshot = hitHead
                    callback?.onHitMarker(hitHead)
                }
            }
        }

        // Recoil kick on local camera
        if (c.isLocal) {
            val recoilMul = if (c.activeAttachment == AttachmentType.FOREGRIP) 0.72f else 1.0f
            c.pitchDeg = GlMath.clamp(c.pitchDeg - spec.recoilKick * recoilMul, -72f, 75f)
        }

        // 3D spatial gunshot sound
        val local = combatants[localPlayerId]
        if (local != null) {
            val dist = sqrt((local.x - c.x) * (local.x - c.x) + (local.z - c.z) * (local.z - c.z))
            if (dist < 140f) {
                callback?.onGunshot(spec, dist, 0f)
            }
        }
    }

    private fun performMelee(c: CombatantState) {
        c.fireCooldown = 0.45f
        c.actionAnimTimer = 0.35f
        val yawRad = c.yawDeg * GlMath.DEG_TO_RAD
        val fwdX = sin(yawRad); val fwdZ = cos(yawRad)
        for (other in combatants.values) {
            if (other.id == c.id || !other.isAlive) continue
            if (mode == GameMode.TEAM_DEATHMATCH && other.teamId == c.teamId) continue
            val dx = other.x - c.x; val dz = other.z - c.z
            val d = sqrt(dx * dx + dz * dz)
            if (d < 2.6f && abs(other.y - c.y) < 1.8f) {
                val dot = (dx * fwdX + dz * fwdZ) / max(0.01f, d)
                if (dot > 0.25f || c.isZombie) {
                    val dmg = if (c.isZombie) 16f else c.activeWeapon.damage
                    applyDamage(other, dmg, c, if (c.isZombie) "Infected Claw" else "Combat Blade", false)
                    if (c.isLocal) {
                        hitMarkerTimer = 0.2f
                        callback?.onHitMarker(false)
                    }
                }
            }
        }
    }

    private fun startReload(c: CombatantState) {
        val slot = c.activeSlot.coerceIn(0, 2)
        val spec = c.activeWeapon
        val maxMag = if (c.activeAttachment == AttachmentType.EXTENDED_MAG) (spec.magSize * 1.35f).toInt() else spec.magSize
        if (c.magAmmo[slot] >= maxMag || c.reserveAmmo[slot] <= 0) return
        c.reloadTimer = spec.reloadSec
        if (c.isLocal) callback?.onReloadSound()
    }

    private fun finishReload(c: CombatantState) {
        val slot = c.activeSlot.coerceIn(0, 2)
        val spec = c.activeWeapon
        val maxMag = if (c.activeAttachment == AttachmentType.EXTENDED_MAG) (spec.magSize * 1.35f).toInt() else spec.magSize
        val needed = (maxMag - c.magAmmo[slot]).coerceAtLeast(0)
        val take = min(needed, c.reserveAmmo[slot])
        c.magAmmo[slot] += take
        c.reserveAmmo[slot] -= take
    }

    private fun throwGrenade(c: CombatantState) {
        c.grenades--
        c.actionAnimTimer = 0.35f
        val yawRad = c.yawDeg * GlMath.DEG_TO_RAD
        val pitchRad = c.pitchDeg * GlMath.DEG_TO_RAD
        val dir = Vec3(sin(yawRad) * cos(pitchRad), -sin(pitchRad) + 0.38f, cos(yawRad) * cos(pitchRad)).normalized()
        grenades.add(
            GrenadeEntity(
                x = c.x + dir.x * 0.6f,
                y = c.y + 1.45f,
                z = c.z + dir.z * 0.6f,
                vx = dir.x * 16f,
                vy = dir.y * 16f,
                vz = dir.z * 16f,
                ownerId = c.id,
            ),
        )
    }

    private fun updateGrenades(dt: Float) {
        val iter = grenades.iterator()
        while (iter.hasNext()) {
            val g = iter.next()
            g.vy -= 18.5f * dt
            g.x += g.vx * dt
            g.y += g.vy * dt
            g.z += g.vz * dt
            val floorY = sampleSupportHeight(g.x, g.y + 0.5f, g.z)
            if (g.y < floorY) {
                g.y = floorY
                g.vy = abs(g.vy) * 0.38f
                g.vx *= 0.65f
                g.vz *= 0.65f
            }
            g.fuse -= dt
            if (g.fuse <= 0f) {
                iter.remove()
                explosions.add(ExplosionFx(g.x, g.y + 0.5f, g.z))
                val owner = combatants[g.ownerId]
                for (c in combatants.values) {
                    if (!c.isAlive) continue
                    val d = sqrt((c.x - g.x) * (c.x - g.x) + (c.y - g.y) * (c.y - g.y) + (c.z - g.z) * (c.z - g.z))
                    if (d < 9.5f) {
                        val dmg = (1f - d / 9.5f) * 105f
                        applyDamage(c, dmg, owner, "Frag Grenade", false)
                    }
                }
                val local = combatants[localPlayerId]
                if (local != null) {
                    val d = sqrt((local.x - g.x) * (local.x - g.x) + (local.z - g.z) * (local.z - g.z))
                    callback?.onExplosionSound(d)
                }
            }
        }
    }

    private fun pickupLoot(c: CombatantState, loot: WorldLoot) {
        loot.collected = true
        when (loot.kind) {
            LootKind.WEAPON -> {
                val spec = WeaponArsenal.byId(loot.weaponId)
                val targetSlot = if (spec.category == WeaponCategory.PISTOL) 2 else if (c.activeSlot == 1) 1 else 0
                c.weaponIds[targetSlot] = spec.id
                c.magAmmo[targetSlot] = spec.magSize
                c.reserveAmmo[targetSlot] += spec.magSize * 2
            }
            LootKind.AMMO -> {
                c.reserveAmmo[0] += 45
                c.reserveAmmo[1] += 15
                c.reserveAmmo[2] += 20
            }
            LootKind.MEDKIT -> c.medkits++
            LootKind.ARMOR_VEST -> {
                c.armor = c.maxArmor
                c.appearance = c.appearance.copy(vestLevel = (c.appearance.vestLevel + 1).coerceAtMost(3))
            }
            LootKind.HELMET -> {
                c.armor = (c.armor + 35f).coerceAtMost(c.maxArmor)
                c.appearance = c.appearance.copy(helmetLevel = (c.appearance.helmetLevel + 1).coerceAtMost(3))
            }
            LootKind.GRENADE -> c.grenades++
        }
    }

    private fun applyDamage(
        victim: CombatantState,
        rawDamage: Float,
        attacker: CombatantState?,
        weaponName: String,
        isHeadshot: Boolean,
    ) {
        if (!victim.isAlive) return
        val armorAbsorb = min(victim.armor, rawDamage * 0.45f)
        victim.armor = (victim.armor - armorAbsorb).coerceAtLeast(0f)
        val hpDmg = rawDamage - armorAbsorb
        victim.health = (victim.health - hpDmg).coerceAtLeast(0f)
        if (attacker != null && attacker.id != victim.id) {
            attacker.damageDealt += hpDmg.toInt()
        }
        if (victim.health <= 0f) {
            victim.isAlive = false
            victim.deaths++
            victim.animState = AnimState.DEATH
            victim.respawnTimer = 4.0f
            if (victim.vehicleId >= 0) {
                vehicles.firstOrNull { it.id == victim.vehicleId }?.driverId = null
                victim.vehicleId = -1
            }
            if (attacker != null && attacker.id != victim.id) {
                attacker.kills++
                if (mode == GameMode.TEAM_DEATHMATCH) {
                    if (attacker.teamId == 0) teamRedScore++ else teamBlueScore++
                }
            }
            killFeed.add(
                0,
                KillFeedEntry(
                    id = killFeedSeq++,
                    killerName = attacker?.name ?: "Zone",
                    victimName = victim.name,
                    weaponName = weaponName,
                    isHeadshot = isHeadshot,
                    timestampMs = System.currentTimeMillis(),
                ),
            )
            if (killFeed.size > 5) killFeed.removeAt(killFeed.lastIndex)
        }
    }

    private fun respawnCombatant(c: CombatantState) {
        val angle = Random.nextFloat() * 2f * PI.toFloat()
        val r = 24f + Random.nextFloat() * 28f
        c.x = cos(angle) * r
        c.z = sin(angle) * r
        c.y = sampleSupportHeight(c.x, 4f, c.z)
        c.health = c.maxHealth
        c.armor = 50f
        c.isAlive = true
        c.animState = AnimState.IDLE
    }

    private fun spawnZombieWave(wave: Int) {
        val count = 6 + wave * 3
        for (i in 0 until count) {
            val angle = (i.toFloat() / count) * 2f * PI.toFloat()
            val bx = cos(angle) * 48f
            val bz = sin(angle) * 48f
            val id = "zombie_${wave}_$i"
            combatants[id] = CombatantState(
                id = id,
                name = "Infected W$wave",
                isLocal = false,
                isBot = true,
                isZombie = true,
                teamId = 99,
                appearance = CharacterAppearance(
                    skinToneIndex = 0,
                    jacketStyle = 0,
                    shirtColorIndex = 1,
                    pantsColorIndex = 0,
                    helmetLevel = 0,
                    vestLevel = 0,
                    backpackLevel = 0,
                ),
                x = bx, y = sampleSupportHeight(bx, 4f, bz), z = bz,
                health = 75f + wave * 12f,
                maxHealth = 75f + wave * 12f,
                armor = 0f,
                activeSlot = 3,
            )
        }
    }

    private fun computeBotInput(bot: CombatantState, dt: Float): PlayerInputFrame {
        if (mode == GameMode.TRAINING) {
            // Training targets pace laterally
            bot.botMoveTimer += dt
            val strafe = sin(bot.botMoveTimer * 1.4f)
            return PlayerInputFrame(moveX = strafe * 0.4f)
        }

        // Find nearest valid enemy
        var nearest: CombatantState? = null
        var bestD = Float.MAX_VALUE
        for (other in combatants.values) {
            if (other.id == bot.id || !other.isAlive) continue
            if (bot.isZombie && other.isZombie) continue
            if (mode == GameMode.TEAM_DEATHMATCH && other.teamId == bot.teamId) continue
            val d = distSq(bot.x, bot.z, other.x, other.z)
            if (d < bestD) {
                bestD = d
                nearest = other
            }
        }

        if (nearest != null) {
            val dx = nearest.x - bot.x
            val dz = nearest.z - bot.z
            val dist = sqrt(dx * dx + dz * dz)
            val targetYaw = atan2(dx, dz) * GlMath.RAD_TO_DEG
            val yawDiff = ((targetYaw - bot.yawDeg + 540f) % 360f) - 180f

            if (bot.isZombie) {
                return PlayerInputFrame(
                    moveY = 1.0f,
                    yawDelta = yawDiff * dt * 5f,
                    meleePressed = dist < 2.2f,
                )
            }

            // Tactical AI: move inside safe zone or strafe/engage
            val zoneDist = sqrt(bot.x * bot.x + bot.z * bot.z)
            val moveY = if (zoneDist > zoneRadius * 0.85f) 1f else if (dist > 28f) 0.85f else if (dist < 10f) -0.5f else 0.1f
            val shouldFire = dist < 68f && abs(yawDiff) < 16f
            return PlayerInputFrame(
                moveY = moveY,
                moveX = sin(matchElapsedSec * 1.5f + bot.x) * 0.45f,
                yawDelta = yawDiff * dt * 4.5f,
                firing = shouldFire,
                aiming = dist < 50f,
                sprinting = zoneDist > zoneRadius * 0.88f,
            )
        }
        return PlayerInputFrame()
    }

    private fun checkMatchEndCondition() {
        val local = combatants[localPlayerId] ?: return
        when (mode) {
            GameMode.BATTLE_ROYALE -> {
                val aliveOps = combatants.values.filter { !it.isZombie && it.isAlive }
                if (!local.isAlive) {
                    finishMatch(victory = false, placement = aliveOps.size + 1)
                } else if (aliveOps.size <= 1 && combatants.size > 1) {
                    finishMatch(victory = true, placement = 1)
                }
            }
            GameMode.TEAM_DEATHMATCH -> {
                if (teamRedScore >= 20 || teamBlueScore >= 20) {
                    val won = if (local.teamId == 0) teamRedScore >= teamBlueScore else teamBlueScore >= teamRedScore
                    finishMatch(victory = won, placement = if (won) 1 else 2)
                }
            }
            GameMode.FREE_FOR_ALL -> {
                val leader = combatants.values.maxByOrNull { it.kills }
                if (leader != null && leader.kills >= 15) {
                    finishMatch(victory = leader.id == localPlayerId, placement = if (leader.id == localPlayerId) 1 else 2)
                }
            }
            GameMode.ZOMBIE_SURVIVAL -> {
                if (!local.isAlive) {
                    finishMatch(victory = false, placement = zombieWave)
                }
            }
            GameMode.TRAINING -> Unit
        }
    }

    fun forceEndMatch() {
        val local = combatants[localPlayerId]
        finishMatch(victory = (local?.kills ?: 0) > 0 && (local?.isAlive == true), placement = 1)
    }

    private fun finishMatch(victory: Boolean, placement: Int) {
        if (isMatchOver) return
        isMatchOver = true
        val local = combatants[localPlayerId]
        callback?.onMatchFinished(
            MatchResult(
                victory = victory,
                mode = mode,
                placement = placement,
                totalCombatants = combatants.size,
                kills = local?.kills ?: 0,
                deaths = local?.deaths ?: 0,
                damageDealt = local?.damageDealt ?: 0,
                shotsFired = local?.shotsFired ?: 0,
                shotsHit = local?.shotsHit ?: 0,
                survivalSeconds = matchElapsedSec.toInt(),
                isLanMatch = isLanMatch,
            ),
        )
    }

    fun sampleSupportHeight(x: Float, currentFeetY: Float, z: Float): Float {
        var bestY = GlMath.sampleTerrainHeight(x, z)
        for (sup in supportColliders) {
            if (sup.containsXZ(x, z, margin = 0.25f)) {
                val sy = sup.supportHeightAt(x, z)
                if (sy <= currentFeetY + 1.35f && sy > bestY) {
                    bestY = sy
                }
            }
        }
        return bestY
    }

    private fun distSq(x1: Float, z1: Float, x2: Float, z2: Float): Float {
        val dx = x1 - x2; val dz = z1 - z2
        return dx * dx + dz * dz
    }
}
