package com.example

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import com.example.audio.SoundEngine
import com.example.data.FirebaseCompatHelper
import com.example.data.MatchRecordEntity
import com.example.data.NegmDatabase
import com.example.data.SettingsRepository
import com.example.engine3d.BattleGlRenderer
import com.example.engine3d.BattleSimulation
import com.example.engine3d.GlViewportMode
import com.example.engine3d.MatchEventCallback
import com.example.engine3d.PlayerInputFrame
import com.example.engine3d.WorldMapGenerator
import com.example.model.AnimState
import com.example.model.AppLanguage
import com.example.model.CharacterAppearance
import com.example.model.DiscoveredRoom
import com.example.model.GameMode
import com.example.model.KillFeedEntry
import com.example.model.LobbyPlayer
import com.example.model.MatchResult
import com.example.model.PlayerLoadout
import com.example.model.PlayerSettings
import com.example.model.TimeOfDay
import com.example.model.WeaponSpec
import com.example.model.WeatherType
import com.example.network.LanSessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicReference

data class MinimapBlip(
    val x: Float,
    val z: Float,
    val isLocal: Boolean,
    val isEnemy: Boolean,
    val isVehicle: Boolean,
)

data class HudSnapshot(
    val health: Float = 100f,
    val armor: Float = 50f,
    val activeSlot: Int = 0,
    val weaponName: String = "NEGM-M4A1",
    val magAmmo: Int = 30,
    val reserveAmmo: Int = 120,
    val reloading: Boolean = false,
    val medkits: Int = 2,
    val grenades: Int = 2,
    val kills: Int = 0,
    val aliveCount: Int = 1,
    val elapsedSec: Int = 0,
    val zoneRadius: Float = 195f,
    val inVehicle: Boolean = false,
    val nearbyVehiclePrompt: Boolean = false,
    val nearbyLootName: String? = null,
    val isAiming: Boolean = false,
    val isCrouching: Boolean = false,
    val isProne: Boolean = false,
    val hitMarkerActive: Boolean = false,
    val hitMarkerHeadshot: Boolean = false,
    val teamRedScore: Int = 0,
    val teamBlueScore: Int = 0,
    val zombieWave: Int = 1,
    val playerX: Float = 0f,
    val playerZ: Float = 0f,
    val playerYaw: Float = 0f,
    val killFeed: List<KillFeedEntry> = emptyList(),
    val blips: List<MinimapBlip> = emptyList(),
)

class NegmViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val settingsRepo = SettingsRepository(appContext)
    private val db = Room.databaseBuilder(appContext, NegmDatabase::class.java, "negm_battle.db").build()
    private val matchDao = db.matchRecordDao()

    val lanManager = LanSessionManager(appContext)
    val soundEngine = SoundEngine()
    val renderer = BattleGlRenderer(appContext)

    val profileState: StateFlow<SettingsRepository.PersistedProfile> = settingsRepo.profileFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsRepository.PersistedProfile())

    val recentMatches: StateFlow<List<MatchRecordEntity>> = matchDao.getRecentMatches()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedMode = MutableStateFlow(GameMode.BATTLE_ROYALE)
    val selectedMode: StateFlow<GameMode> = _selectedMode.asStateFlow()

    private val _selectedWeather = MutableStateFlow(WeatherType.CLEAR)
    val selectedWeather: StateFlow<WeatherType> = _selectedWeather.asStateFlow()

    private val _selectedTime = MutableStateFlow(TimeOfDay.SUNSET)
    val selectedTime: StateFlow<TimeOfDay> = _selectedTime.asStateFlow()

    private val _isLanMatch = MutableStateFlow(false)
    val isLanMatch: StateFlow<Boolean> = _isLanMatch.asStateFlow()

    private val _hudState = MutableStateFlow(HudSnapshot())
    val hudState: StateFlow<HudSnapshot> = _hudState.asStateFlow()

    private val _lastMatchResult = MutableStateFlow<MatchResult?>(null)
    val lastMatchResult: StateFlow<MatchResult?> = _lastMatchResult.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private val _isPttActive = MutableStateFlow(false)
    val isPttActive: StateFlow<Boolean> = _isPttActive.asStateFlow()

    // Live gameplay input state read on GL thread
    @Volatile var joyX = 0f
    @Volatile var joyY = 0f
    @Volatile var isFiring = false
    @Volatile var isAiming = false
    @Volatile var isSprinting = false
    @Volatile var lookYawAccum = 0f
    @Volatile var lookPitchAccum = 0f

    private val pendingJump = AtomicReference(false)
    private val pendingCrouch = AtomicReference(false)
    private val pendingProne = AtomicReference(false)
    private val pendingReload = AtomicReference(false)
    private val pendingGrenade = AtomicReference(false)
    private val pendingMelee = AtomicReference(false)
    private val pendingInteract = AtomicReference(false)
    private val pendingHeal = AtomicReference(false)
    private val pendingSlot = AtomicReference(-1)

    private var currentSim: BattleSimulation? = null
    private var lastHudEmitMs = 0L
    private var cachedColliders: Pair<List<com.example.engine3d.Aabb>, List<com.example.engine3d.Aabb>>? = null

    init {
        viewModelScope.launch {
            profileState.collect { prof ->
                renderer.pendingShowcaseAppearance = prof.appearance
                renderer.graphicsQuality = prof.settings.graphicsQuality
                renderer.perspective = prof.settings.perspective
                renderer.showcaseWeaponId = prof.loadout.primaryWeaponId
                renderer.showcaseAttachment = prof.loadout.primaryAttachment
                soundEngine.masterVolume = prof.settings.masterVolume
                soundEngine.sfxVolume = prof.settings.sfxVolume
                soundEngine.musicVolume = prof.settings.musicVolume
                soundEngine.voiceVolume = prof.settings.voiceVolume
            }
        }
        lanManager.attachVoiceReceiver { pkt, len ->
            soundEngine.playRemoteVoicePacket(pkt, len)
        }
        renderer.inputProvider = { consumeInputFrame() }
        renderer.onFrameTick = { sim -> publishHudIfNeeded(sim) }
    }

    fun isFirebaseConfigured(): Boolean = FirebaseCompatHelper.isFirebaseConfigured(appContext)

    fun setShowcaseMode(anim: AnimState = AnimState.IDLE) {
        renderer.mode = GlViewportMode.SHOWCASE
        renderer.showcaseAnim = anim
        renderer.weather = _selectedWeather.value
        renderer.timeOfDay = _selectedTime.value
    }

    fun saveCallsign(callsign: String) {
        viewModelScope.launch { settingsRepo.saveCallsign(callsign) }
    }

    fun updateAppearance(appearance: CharacterAppearance) {
        renderer.pendingShowcaseAppearance = appearance
        viewModelScope.launch { settingsRepo.saveAppearance(appearance) }
    }

    fun updateSettings(settings: PlayerSettings) {
        viewModelScope.launch { settingsRepo.saveSettings(settings) }
    }

    fun updateLoadout(loadout: PlayerLoadout) {
        viewModelScope.launch { settingsRepo.saveLoadout(loadout) }
    }

    fun selectMode(mode: GameMode) {
        _selectedMode.value = mode
    }

    fun selectWeather(w: WeatherType) {
        _selectedWeather.value = w
        renderer.weather = w
    }

    fun selectTimeOfDay(t: TimeOfDay) {
        _selectedTime.value = t
        renderer.timeOfDay = t
    }

    fun startOfflineMatch() {
        _isLanMatch.value = false
        prepareMatchSimulation(isLan = false, isHost = true, lanPlayers = emptyList())
    }

    fun startLanMatchFromLobby() {
        _isLanMatch.value = true
        _selectedMode.value = lanManager.roomMode
        _selectedWeather.value = lanManager.roomWeather
        _selectedTime.value = lanManager.roomTimeOfDay
        prepareMatchSimulation(
            isLan = true,
            isHost = lanManager.isHost,
            lanPlayers = lanManager.lobbyPlayers.value,
        )
    }

    private fun prepareMatchSimulation(isLan: Boolean, isHost: Boolean, lanPlayers: List<LobbyPlayer>) {
        _isPaused.value = false
        _lastMatchResult.value = null
        val prof = profileState.value
        val (solids, supports) = cachedColliders ?: WorldMapGenerator.buildCollisionOnly(prof.settings.graphicsQuality.detailLevel).also {
            cachedColliders = it
        }

        val sim = BattleSimulation(
            mode = _selectedMode.value,
            isLanMatch = isLan,
            isHost = isHost,
            localPlayerId = lanManager.localPlayerId,
            weather = _selectedWeather.value,
            timeOfDay = _selectedTime.value,
            solidColliders = solids,
            supportColliders = supports,
            callback = object : MatchEventCallback {
                override fun onGunshot(weapon: WeaponSpec, distance: Float, pan: Float) {
                    soundEngine.playGunshot(weapon, distance)
                }

                override fun onReloadSound() {
                    soundEngine.playReload()
                }

                override fun onExplosionSound(distance: Float) {
                    soundEngine.playExplosion(distance)
                }

                override fun onHitMarker(isHeadshot: Boolean) {
                    soundEngine.playHitConfirm(isHeadshot)
                }

                override fun onFootstep(isWater: Boolean) {
                    soundEngine.playFootstep(isWater)
                }

                override fun onMatchFinished(result: MatchResult) {
                    soundEngine.playMatchResultFanfare(result.victory)
                    _lastMatchResult.value = result
                    viewModelScope.launch {
                        matchDao.insertMatch(
                            MatchRecordEntity(
                                modeName = result.mode.name,
                                victory = result.victory,
                                kills = result.kills,
                                deaths = result.deaths,
                                damageDealt = result.damageDealt,
                                accuracyPercent = result.accuracyPercent,
                                survivalSeconds = result.survivalSeconds,
                                isLanMatch = result.isLanMatch,
                            ),
                        )
                        FirebaseCompatHelper.syncMatchRecordIfConfigured(appContext, prof.callsign, result)
                    }
                }
            },
        )
        sim.initializeMatch(
            localName = prof.callsign,
            localAppearance = prof.appearance,
            localLoadout = prof.loadout,
            lanPlayers = lanPlayers,
        )
        currentSim = sim
        lanManager.attachSimulation(if (isLan) sim else null)
        renderer.weather = _selectedWeather.value
        renderer.timeOfDay = _selectedTime.value
        renderer.simulation = sim
        renderer.mode = GlViewportMode.GAMEPLAY
    }

    fun endMatchEarly() {
        currentSim?.forceEndMatch()
    }

    fun exitToMenuCleanup() {
        lanManager.attachSimulation(null)
        renderer.simulation = null
        setShowcaseMode(AnimState.IDLE)
        stopVoicePtt()
    }

    fun togglePause() {
        _isPaused.value = !_isPaused.value
    }

    fun setPaused(p: Boolean) {
        _isPaused.value = p
    }

    fun triggerJump() { pendingJump.set(true) }
    fun triggerCrouch() { pendingCrouch.set(true) }
    fun triggerProne() { pendingProne.set(true) }
    fun triggerReload() { pendingReload.set(true) }
    fun triggerGrenade() { pendingGrenade.set(true) }
    fun triggerMelee() { pendingMelee.set(true) }
    fun triggerInteract() { pendingInteract.set(true) }
    fun triggerHeal() { pendingHeal.set(true) }
    fun switchWeaponSlot(slot: Int) { pendingSlot.set(slot) }

    fun addLookDelta(dx: Float, dy: Float) {
        val sens = profileState.value.settings.let {
            if (isAiming) it.adsSensitivity else it.cameraSensitivity
        }
        lookYawAccum -= dx * 0.18f * sens
        lookPitchAccum += dy * 0.14f * sens
    }

    fun startVoicePtt() {
        _isPttActive.value = true
        soundEngine.startPushToTalk { pcm, len ->
            lanManager.sendVoicePcm(pcm, len)
        }
    }

    fun stopVoicePtt() {
        _isPttActive.value = false
        soundEngine.stopPushToTalk()
    }

    private fun consumeInputFrame(): PlayerInputFrame {
        if (_isPaused.value) return PlayerInputFrame()
        val yaw = lookYawAccum; lookYawAccum = 0f
        val pitch = lookPitchAccum; lookPitchAccum = 0f
        val frame = PlayerInputFrame(
            moveX = joyX,
            moveY = joyY,
            yawDelta = yaw,
            pitchDelta = pitch,
            firing = isFiring,
            aiming = isAiming,
            sprinting = isSprinting,
            jumpPressed = pendingJump.getAndSet(false),
            crouchToggle = pendingCrouch.getAndSet(false),
            proneToggle = pendingProne.getAndSet(false),
            reloadPressed = pendingReload.getAndSet(false),
            grenadePressed = pendingGrenade.getAndSet(false),
            meleePressed = pendingMelee.getAndSet(false),
            interactPressed = pendingInteract.getAndSet(false),
            healPressed = pendingHeal.getAndSet(false),
            switchSlot = pendingSlot.getAndSet(-1),
            speaking = _isPttActive.value,
        )
        if (_isLanMatch.value && !lanManager.isHost) {
            lanManager.sendPlayerInput(frame)
        }
        return frame
    }

    private fun publishHudIfNeeded(sim: BattleSimulation) {
        val now = System.currentTimeMillis()
        if (now - lastHudEmitMs < 60) return
        lastHudEmitMs = now
        val local = sim.combatants[sim.localPlayerId] ?: return
        val lang = profileState.value.settings.language
        val wName = if (lang == AppLanguage.AR) local.activeWeapon.nameAr else local.activeWeapon.nameEn
        val slot = local.activeSlot.coerceIn(0, 3)

        val blips = ArrayList<MinimapBlip>()
        for (c in sim.combatants.values) {
            if (!c.isAlive) continue
            blips.add(
                MinimapBlip(
                    x = c.x, z = c.z,
                    isLocal = c.isLocal,
                    isEnemy = !c.isLocal && (sim.mode != GameMode.TEAM_DEATHMATCH || c.teamId != local.teamId),
                    isVehicle = false,
                ),
            )
        }
        for (v in sim.vehicles) {
            blips.add(MinimapBlip(x = v.x, z = v.z, isLocal = false, isEnemy = false, isVehicle = true))
        }

        val lootLabel = sim.nearbyLoot?.let {
            if (lang == AppLanguage.AR) "التقاط ${it.kind.name}" else "Pick up ${it.kind.name}"
        }

        _hudState.value = HudSnapshot(
            health = local.health,
            armor = local.armor,
            activeSlot = local.activeSlot,
            weaponName = wName,
            magAmmo = local.magAmmo.getOrElse(slot) { 0 },
            reserveAmmo = local.reserveAmmo.getOrElse(slot) { 0 },
            reloading = local.reloadTimer > 0f,
            medkits = local.medkits,
            grenades = local.grenades,
            kills = local.kills,
            aliveCount = sim.combatants.values.count { !it.isZombie && it.isAlive },
            elapsedSec = sim.matchElapsedSec.toInt(),
            zoneRadius = sim.zoneRadius,
            inVehicle = local.vehicleId >= 0,
            nearbyVehiclePrompt = sim.nearbyVehicle != null,
            nearbyLootName = lootLabel,
            isAiming = local.isAiming,
            isCrouching = local.isCrouching,
            isProne = local.isProne,
            hitMarkerActive = sim.hitMarkerTimer > 0f,
            hitMarkerHeadshot = sim.lastHitHeadshot,
            teamRedScore = sim.teamRedScore,
            teamBlueScore = sim.teamBlueScore,
            zombieWave = sim.zombieWave,
            playerX = local.x,
            playerZ = local.z,
            playerYaw = local.yawDeg,
            killFeed = sim.killFeed.toList(),
            blips = blips,
        )
    }

    override fun onCleared() {
        super.onCleared()
        lanManager.leaveSession()
        lanManager.stopDiscovery()
        soundEngine.stopPushToTalk()
    }
}
