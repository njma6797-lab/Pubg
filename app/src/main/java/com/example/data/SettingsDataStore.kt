package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.AttachmentType
import com.example.model.CameraPerspective
import com.example.model.CharacterAppearance
import com.example.model.FpsCap
import com.example.model.Gender
import com.example.model.GraphicsQuality
import com.example.model.HudLayoutSettings
import com.example.model.PlayerLoadout
import com.example.model.PlayerSettings
import com.example.model.WeaponArsenal
import com.example.network.LanProtocol
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.negmDataStore by preferencesDataStore(name = "negm_battle_prefs")

class SettingsRepository(private val context: Context) {
    private object Keys {
        val CALLSIGN = stringPreferencesKey("callsign")
        val APPEARANCE = stringPreferencesKey("appearance_csv")
        val GRAPHICS = stringPreferencesKey("graphics_quality")
        val FPS = stringPreferencesKey("fps_cap")
        val CAM_SENS = floatPreferencesKey("cam_sens")
        val ADS_SENS = floatPreferencesKey("ads_sens")
        val VOL_MASTER = floatPreferencesKey("vol_master")
        val VOL_SFX = floatPreferencesKey("vol_sfx")
        val VOL_MUSIC = floatPreferencesKey("vol_music")
        val VOL_VOICE = floatPreferencesKey("vol_voice")
        val PERSPECTIVE = stringPreferencesKey("perspective")
        val LANGUAGE = stringPreferencesKey("language")
        val HUD_SCALE = floatPreferencesKey("hud_scale")
        val JOY_X = floatPreferencesKey("joy_x")
        val JOY_Y = floatPreferencesKey("joy_y")
        val FIRE_X = floatPreferencesKey("fire_x")
        val FIRE_Y = floatPreferencesKey("fire_y")
        val ADS_X = floatPreferencesKey("ads_x")
        val ADS_Y = floatPreferencesKey("ads_y")
        val JUMP_X = floatPreferencesKey("jump_x")
        val JUMP_Y = floatPreferencesKey("jump_y")
        val CROUCH_X = floatPreferencesKey("crouch_x")
        val CROUCH_Y = floatPreferencesKey("crouch_y")
        val PRIMARY_W = stringPreferencesKey("primary_weapon")
        val SECONDARY_W = stringPreferencesKey("secondary_weapon")
        val SIDEARM_W = stringPreferencesKey("sidearm_weapon")
        val PRIMARY_ATT = stringPreferencesKey("primary_att")
        val SECONDARY_ATT = stringPreferencesKey("secondary_att")
        val LOGGED_IN = booleanPreferencesKey("logged_in")
    }

    data class PersistedProfile(
        val callsign: String = "NEGM-01",
        val loggedIn: Boolean = false,
        val appearance: CharacterAppearance = CharacterAppearance(),
        val settings: PlayerSettings = PlayerSettings(),
        val loadout: PlayerLoadout = PlayerLoadout(),
    )

    val profileFlow: Flow<PersistedProfile> = context.negmDataStore.data.map { p ->
        val appStr = p[Keys.APPEARANCE]
        val appearance = if (appStr != null) LanProtocol.decodeAppearance(appStr) else CharacterAppearance(gender = Gender.MALE)
        val settings = PlayerSettings(
            graphicsQuality = p[Keys.GRAPHICS]?.let { runCatching { GraphicsQuality.valueOf(it) }.getOrNull() } ?: GraphicsQuality.HIGH,
            fpsCap = p[Keys.FPS]?.let { runCatching { FpsCap.valueOf(it) }.getOrNull() } ?: FpsCap.FPS_60,
            cameraSensitivity = p[Keys.CAM_SENS] ?: 1.0f,
            adsSensitivity = p[Keys.ADS_SENS] ?: 0.75f,
            masterVolume = p[Keys.VOL_MASTER] ?: 0.85f,
            sfxVolume = p[Keys.VOL_SFX] ?: 0.90f,
            musicVolume = p[Keys.VOL_MUSIC] ?: 0.45f,
            voiceVolume = p[Keys.VOL_VOICE] ?: 0.80f,
            perspective = p[Keys.PERSPECTIVE]?.let { runCatching { CameraPerspective.valueOf(it) }.getOrNull() } ?: CameraPerspective.TPP,
            language = p[Keys.LANGUAGE]?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() } ?: AppLanguage.AR,
            hudLayout = HudLayoutSettings(
                buttonScale = p[Keys.HUD_SCALE] ?: 1.0f,
                joystickBiasX = p[Keys.JOY_X] ?: 0.14f,
                joystickBiasY = p[Keys.JOY_Y] ?: 0.74f,
                fireBiasX = p[Keys.FIRE_X] ?: 0.85f,
                fireBiasY = p[Keys.FIRE_Y] ?: 0.72f,
                adsBiasX = p[Keys.ADS_X] ?: 0.87f,
                adsBiasY = p[Keys.ADS_Y] ?: 0.50f,
                jumpBiasX = p[Keys.JUMP_X] ?: 0.75f,
                jumpBiasY = p[Keys.JUMP_Y] ?: 0.60f,
                crouchBiasX = p[Keys.CROUCH_X] ?: 0.75f,
                crouchBiasY = p[Keys.CROUCH_Y] ?: 0.78f,
            ),
        )
        val loadout = PlayerLoadout(
            primaryWeaponId = p[Keys.PRIMARY_W] ?: WeaponArsenal.M4_NEGM.id,
            secondaryWeaponId = p[Keys.SECONDARY_W] ?: WeaponArsenal.AWM_FALCON.id,
            sidearmId = p[Keys.SIDEARM_W] ?: WeaponArsenal.P9_TACTICAL.id,
            primaryAttachment = p[Keys.PRIMARY_ATT]?.let { runCatching { AttachmentType.valueOf(it) }.getOrNull() } ?: AttachmentType.RED_DOT,
            secondaryAttachment = p[Keys.SECONDARY_ATT]?.let { runCatching { AttachmentType.valueOf(it) }.getOrNull() } ?: AttachmentType.SCOPE_4X,
        )
        PersistedProfile(
            callsign = p[Keys.CALLSIGN] ?: "NEGM-01",
            loggedIn = p[Keys.LOGGED_IN] ?: false,
            appearance = appearance,
            settings = settings,
            loadout = loadout,
        )
    }

    suspend fun saveCallsign(callsign: String) {
        context.negmDataStore.edit { p ->
            p[Keys.CALLSIGN] = callsign.ifBlank { "NEGM-01" }
            p[Keys.LOGGED_IN] = true
        }
    }

    suspend fun saveAppearance(appearance: CharacterAppearance) {
        context.negmDataStore.edit { p ->
            p[Keys.APPEARANCE] = LanProtocol.encodeAppearance(appearance)
        }
    }

    suspend fun saveSettings(s: PlayerSettings) {
        context.negmDataStore.edit { p ->
            p[Keys.GRAPHICS] = s.graphicsQuality.name
            p[Keys.FPS] = s.fpsCap.name
            p[Keys.CAM_SENS] = s.cameraSensitivity
            p[Keys.ADS_SENS] = s.adsSensitivity
            p[Keys.VOL_MASTER] = s.masterVolume
            p[Keys.VOL_SFX] = s.sfxVolume
            p[Keys.VOL_MUSIC] = s.musicVolume
            p[Keys.VOL_VOICE] = s.voiceVolume
            p[Keys.PERSPECTIVE] = s.perspective.name
            p[Keys.LANGUAGE] = s.language.name
            p[Keys.HUD_SCALE] = s.hudLayout.buttonScale
            p[Keys.JOY_X] = s.hudLayout.joystickBiasX
            p[Keys.JOY_Y] = s.hudLayout.joystickBiasY
            p[Keys.FIRE_X] = s.hudLayout.fireBiasX
            p[Keys.FIRE_Y] = s.hudLayout.fireBiasY
            p[Keys.ADS_X] = s.hudLayout.adsBiasX
            p[Keys.ADS_Y] = s.hudLayout.adsBiasY
            p[Keys.JUMP_X] = s.hudLayout.jumpBiasX
            p[Keys.JUMP_Y] = s.hudLayout.jumpBiasY
            p[Keys.CROUCH_X] = s.hudLayout.crouchBiasX
            p[Keys.CROUCH_Y] = s.hudLayout.crouchBiasY
        }
    }

    suspend fun saveLoadout(loadout: PlayerLoadout) {
        context.negmDataStore.edit { p ->
            p[Keys.PRIMARY_W] = loadout.primaryWeaponId
            p[Keys.SECONDARY_W] = loadout.secondaryWeaponId
            p[Keys.SIDEARM_W] = loadout.sidearmId
            p[Keys.PRIMARY_ATT] = loadout.primaryAttachment.name
            p[Keys.SECONDARY_ATT] = loadout.secondaryAttachment.name
        }
    }
}
