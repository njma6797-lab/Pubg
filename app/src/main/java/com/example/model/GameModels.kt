package com.example.model

enum class AppLanguage { EN, AR }

enum class GraphicsQuality(val renderScale: Float, val drawDistance: Float, val shadowEnabled: Boolean, val detailLevel: Int) {
    LOW(0.65f, 120f, false, 1),
    MEDIUM(0.80f, 180f, true, 2),
    HIGH(0.95f, 250f, true, 3),
    ULTRA(1.0f, 340f, true, 4),
}

enum class FpsCap(val hz: Int) { FPS_30(30), FPS_60(60), FPS_90(90) }

enum class CameraPerspective { TPP, FPP }

enum class WeatherType { CLEAR, RAIN, SANDSTORM, FOG }

enum class TimeOfDay { DAWN, NOON, SUNSET, NIGHT }

enum class GameMode {
    BATTLE_ROYALE,
    TEAM_DEATHMATCH,
    FREE_FOR_ALL,
    ZOMBIE_SURVIVAL,
    TRAINING,
}

enum class Gender { MALE, FEMALE }

enum class WeaponCategory {
    ASSAULT_RIFLE,
    SMG,
    SHOTGUN,
    SNIPER,
    PISTOL,
    MELEE,
}

enum class AttachmentType {
    NONE,
    RED_DOT,
    SCOPE_4X,
    SUPPRESSOR,
    EXTENDED_MAG,
    FOREGRIP,
}

enum class VehicleType {
    SEDAN,
    SUV_4X4,
    MOTORCYCLE,
    ARMORED_TRUCK,
}

enum class AnimState {
    IDLE,
    WALK,
    RUN,
    SPRINT,
    JUMP,
    CROUCH,
    PRONE,
    AIM,
    SHOOT,
    RELOAD,
    SWITCH_WEAPON,
    THROW_GRENADE,
    MELEE,
    CLIMB,
    SWIM,
    VICTORY,
    DEFEAT,
    DEATH,
}

data class WeaponSpec(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val category: WeaponCategory,
    val damage: Float,
    val fireIntervalSec: Float,
    val magSize: Int,
    val reserveMax: Int,
    val reloadSec: Float,
    val recoilKick: Float,
    val baseSpread: Float,
    val rangeMeters: Float,
    val pellets: Int = 1,
    val adsFov: Float = 42f,
    val primaryColor: Int = 0xFF2B303A.toInt(),
    val accentColor: Int = 0xFFD4A037.toInt(),
)

object WeaponArsenal {
    val M4_NEGM = WeaponSpec(
        id = "negm_m4a1",
        nameEn = "NEGM-M4A1",
        nameAr = "بندقية NEGM-M4A1",
        category = WeaponCategory.ASSAULT_RIFLE,
        damage = 28f,
        fireIntervalSec = 0.105f,
        magSize = 30,
        reserveMax = 180,
        reloadSec = 1.9f,
        recoilKick = 1.35f,
        baseSpread = 0.018f,
        rangeMeters = 180f,
        adsFov = 38f,
    )
    val AK_NEGM = WeaponSpec(
        id = "ak_negm_47",
        nameEn = "AK-NEGM 47",
        nameAr = "كلاشنكوف AK-NEGM 47",
        category = WeaponCategory.ASSAULT_RIFLE,
        damage = 36f,
        fireIntervalSec = 0.135f,
        magSize = 30,
        reserveMax = 150,
        reloadSec = 2.2f,
        recoilKick = 2.05f,
        baseSpread = 0.025f,
        rangeMeters = 170f,
        adsFov = 40f,
        primaryColor = 0xFF4B3621.toInt(),
        accentColor = 0xFF1F242D.toInt(),
    )
    val VECTOR_X9 = WeaponSpec(
        id = "vector_x9",
        nameEn = "Vector-X9",
        nameAr = "رشاش Vector-X9",
        category = WeaponCategory.SMG,
        damage = 19f,
        fireIntervalSec = 0.068f,
        magSize = 35,
        reserveMax = 210,
        reloadSec = 1.5f,
        recoilKick = 0.85f,
        baseSpread = 0.028f,
        rangeMeters = 100f,
        adsFov = 46f,
        primaryColor = 0xFF21262D.toInt(),
        accentColor = 0xFF38BDF8.toInt(),
    )
    val STRIKER_12 = WeaponSpec(
        id = "striker_12",
        nameEn = "Striker-12",
        nameAr = "شوتجن Striker-12",
        category = WeaponCategory.SHOTGUN,
        damage = 17f,
        fireIntervalSec = 0.65f,
        magSize = 8,
        reserveMax = 48,
        reloadSec = 2.4f,
        recoilKick = 3.2f,
        baseSpread = 0.085f,
        rangeMeters = 45f,
        pellets = 7,
        adsFov = 50f,
        primaryColor = 0xFF2D333B.toInt(),
        accentColor = 0xFFE63946.toInt(),
    )
    val AWM_FALCON = WeaponSpec(
        id = "awm_falcon",
        nameEn = "AWM-Falcon",
        nameAr = "قناصة AWM-Falcon",
        category = WeaponCategory.SNIPER,
        damage = 96f,
        fireIntervalSec = 1.25f,
        magSize = 5,
        reserveMax = 30,
        reloadSec = 2.7f,
        recoilKick = 3.8f,
        baseSpread = 0.004f,
        rangeMeters = 320f,
        adsFov = 18f,
        primaryColor = 0xFF3D5A3C.toInt(),
        accentColor = 0xFFF5B82E.toInt(),
    )
    val P9_TACTICAL = WeaponSpec(
        id = "p9_tactical",
        nameEn = "P9-Tactical",
        nameAr = "مسدس P9-Tactical",
        category = WeaponCategory.PISTOL,
        damage = 22f,
        fireIntervalSec = 0.22f,
        magSize = 15,
        reserveMax = 90,
        reloadSec = 1.25f,
        recoilKick = 0.9f,
        baseSpread = 0.02f,
        rangeMeters = 85f,
        adsFov = 48f,
    )
    val COMBAT_KATANA = WeaponSpec(
        id = "combat_katana",
        nameEn = "Combat Blade",
        nameAr = "نصل قتالي",
        category = WeaponCategory.MELEE,
        damage = 55f,
        fireIntervalSec = 0.45f,
        magSize = 0,
        reserveMax = 0,
        reloadSec = 0f,
        recoilKick = 0.2f,
        baseSpread = 0f,
        rangeMeters = 3.4f,
        adsFov = 60f,
        primaryColor = 0xFFCBD5E1.toInt(),
        accentColor = 0xFFF5B82E.toInt(),
    )

    val all: List<WeaponSpec> = listOf(
        M4_NEGM,
        AK_NEGM,
        VECTOR_X9,
        STRIKER_12,
        AWM_FALCON,
        P9_TACTICAL,
        COMBAT_KATANA,
    )

    fun byId(id: String): WeaponSpec = all.firstOrNull { it.id == id } ?: M4_NEGM
}

data class CharacterAppearance(
    val gender: Gender = Gender.MALE,
    val skinToneIndex: Int = 2,
    val facePreset: Int = 0,
    val hairStyle: Int = 1,
    val hairColorIndex: Int = 0,
    val beardStyle: Int = 1,
    val mustacheEnabled: Boolean = true,
    val shirtStyle: Int = 0,
    val shirtColorIndex: Int = 0,
    val jacketStyle: Int = 1,
    val jacketColorIndex: Int = 1,
    val pantsStyle: Int = 0,
    val pantsColorIndex: Int = 0,
    val bootsStyle: Int = 0,
    val glovesEnabled: Boolean = true,
    val helmetLevel: Int = 2,
    val maskStyle: Int = 1,
    val vestLevel: Int = 2,
    val backpackLevel: Int = 2,
    val glassesStyle: Int = 1,
    val idleStance: Int = 0,
    val victoryPose: Int = 0,
    val defeatPose: Int = 0,
)

object CharacterPalettes {
    val skinTones = listOf(
        0xFFF6D5BE.toInt(),
        0xFFE6B89C.toInt(),
        0xFFD2996C.toInt(),
        0xFFB17648.toInt(),
        0xFF835131.toInt(),
        0xFF5A3621.toInt(),
    )
    val hairColors = listOf(
        0xFF1A1A1E.toInt(),
        0xFF4A3122.toInt(),
        0xFF9C7248.toInt(),
        0xFFD6B76E.toInt(),
        0xFF8B2626.toInt(),
        0xFFE2E8F0.toInt(),
    )
    val clothColors = listOf(
        0xFF1E293B.toInt(), // Tactical Slate
        0xFF3F4E3A.toInt(), // Olive Drab
        0xFF8C7355.toInt(), // Desert Tan
        0xFF7F1D1D.toInt(), // Crimson Ops
        0xFF0F172A.toInt(), // Night Obsidian
        0xFF1D4ED8.toInt(), // Cobalt Squad
        0xFFB45309.toInt(), // Amber Desert
        0xFFE2E8F0.toInt(), // Arctic White
    )
}

data class HudLayoutSettings(
    val buttonScale: Float = 1.0f,
    val joystickBiasX: Float = 0.14f,
    val joystickBiasY: Float = 0.74f,
    val fireBiasX: Float = 0.85f,
    val fireBiasY: Float = 0.72f,
    val adsBiasX: Float = 0.87f,
    val adsBiasY: Float = 0.50f,
    val jumpBiasX: Float = 0.75f,
    val jumpBiasY: Float = 0.60f,
    val crouchBiasX: Float = 0.75f,
    val crouchBiasY: Float = 0.78f,
)

data class PlayerSettings(
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val fpsCap: FpsCap = FpsCap.FPS_60,
    val cameraSensitivity: Float = 1.0f,
    val adsSensitivity: Float = 0.75f,
    val masterVolume: Float = 0.85f,
    val sfxVolume: Float = 0.90f,
    val musicVolume: Float = 0.45f,
    val voiceVolume: Float = 0.80f,
    val perspective: CameraPerspective = CameraPerspective.TPP,
    val language: AppLanguage = AppLanguage.AR,
    val hudLayout: HudLayoutSettings = HudLayoutSettings(),
)

data class PlayerLoadout(
    val primaryWeaponId: String = WeaponArsenal.M4_NEGM.id,
    val secondaryWeaponId: String = WeaponArsenal.AWM_FALCON.id,
    val sidearmId: String = WeaponArsenal.P9_TACTICAL.id,
    val meleeId: String = WeaponArsenal.COMBAT_KATANA.id,
    val primaryAttachment: AttachmentType = AttachmentType.RED_DOT,
    val secondaryAttachment: AttachmentType = AttachmentType.SCOPE_4X,
)

data class DiscoveredRoom(
    val roomId: String,
    val roomName: String,
    val hostName: String,
    val hostIp: String,
    val port: Int,
    val mode: GameMode,
    val currentPlayers: Int,
    val maxPlayers: Int,
    val hasPassword: Boolean,
    val lastSeenMs: Long = System.currentTimeMillis(),
)

data class LobbyPlayer(
    val playerId: String,
    val callsign: String,
    val isHost: Boolean,
    val isReady: Boolean,
    val teamId: Int,
    val appearance: CharacterAppearance,
    val pingMs: Int = 4,
)

data class KillFeedEntry(
    val id: Long,
    val killerName: String,
    val victimName: String,
    val weaponName: String,
    val isHeadshot: Boolean,
    val timestampMs: Long,
)

data class MatchResult(
    val victory: Boolean,
    val mode: GameMode,
    val placement: Int,
    val totalCombatants: Int,
    val kills: Int,
    val deaths: Int,
    val damageDealt: Int,
    val shotsFired: Int,
    val shotsHit: Int,
    val survivalSeconds: Int,
    val isLanMatch: Boolean,
) {
    val accuracyPercent: Int
        get() = if (shotsFired <= 0) 0 else ((shotsHit.toFloat() / shotsFired) * 100f).toInt().coerceIn(0, 100)
}
