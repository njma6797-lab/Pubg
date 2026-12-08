package com.example.network

import com.example.engine3d.CombatantState
import com.example.engine3d.PlayerInputFrame
import com.example.model.AnimState
import com.example.model.CharacterAppearance
import com.example.model.DiscoveredRoom
import com.example.model.GameMode
import com.example.model.Gender
import com.example.model.LobbyPlayer
import com.example.model.TimeOfDay
import com.example.model.WeatherType

object LanProtocol {
    const val DISCOVERY_PORT = 45678
    const val GAME_PORT = 45679
    const val NSD_SERVICE_TYPE = "_negmbattle._udp."
    const val MAGIC = "NEGM1"

    fun encodeDiscoveryQuery(): ByteArray = "$MAGIC|DISC".toByteArray(Charsets.UTF_8)

    fun encodeRoomBeacon(
        roomId: String,
        roomName: String,
        hostName: String,
        mode: GameMode,
        currentPlayers: Int,
        maxPlayers: Int,
        hasPassword: Boolean,
        gamePort: Int,
    ): ByteArray {
        val safeRoom = roomName.replace("|", " ")
        val safeHost = hostName.replace("|", " ")
        return "$MAGIC|ROOM|$roomId|$safeRoom|$safeHost|${mode.name}|$currentPlayers|$maxPlayers|${if (hasPassword) 1 else 0}|$gamePort"
            .toByteArray(Charsets.UTF_8)
    }

    fun decodeRoomBeacon(raw: String, senderIp: String): DiscoveredRoom? {
        val p = raw.split("|")
        if (p.size < 10 || p[0] != MAGIC || p[1] != "ROOM") return null
        val mode = runCatching { GameMode.valueOf(p[5]) }.getOrDefault(GameMode.BATTLE_ROYALE)
        return DiscoveredRoom(
            roomId = p[2],
            roomName = p[3],
            hostName = p[4],
            hostIp = senderIp,
            port = p[9].toIntOrNull() ?: GAME_PORT,
            mode = mode,
            currentPlayers = p[6].toIntOrNull() ?: 1,
            maxPlayers = p[7].toIntOrNull() ?: 10,
            hasPassword = p[8] == "1",
        )
    }

    fun encodeAppearance(a: CharacterAppearance): String = listOf(
        a.gender.ordinal, a.skinToneIndex, a.facePreset, a.hairStyle, a.hairColorIndex,
        a.beardStyle, if (a.mustacheEnabled) 1 else 0, a.shirtStyle, a.shirtColorIndex,
        a.jacketStyle, a.jacketColorIndex, a.pantsStyle, a.pantsColorIndex,
        a.bootsStyle, if (a.glovesEnabled) 1 else 0, a.helmetLevel, a.maskStyle,
        a.vestLevel, a.backpackLevel, a.glassesStyle, a.idleStance, a.victoryPose, a.defeatPose,
    ).joinToString(",")

    fun decodeAppearance(s: String): CharacterAppearance {
        val v = s.split(",").mapNotNull { it.toIntOrNull() }
        if (v.size < 23) return CharacterAppearance()
        return CharacterAppearance(
            gender = Gender.entries.getOrElse(v[0]) { Gender.MALE },
            skinToneIndex = v[1], facePreset = v[2], hairStyle = v[3], hairColorIndex = v[4],
            beardStyle = v[5], mustacheEnabled = v[6] == 1, shirtStyle = v[7], shirtColorIndex = v[8],
            jacketStyle = v[9], jacketColorIndex = v[10], pantsStyle = v[11], pantsColorIndex = v[12],
            bootsStyle = v[13], glovesEnabled = v[14] == 1, helmetLevel = v[15], maskStyle = v[16],
            vestLevel = v[17], backpackLevel = v[18], glassesStyle = v[19],
            idleStance = v[20], victoryPose = v[21], defeatPose = v[22],
        )
    }

    fun encodeJoinRequest(
        playerId: String,
        callsign: String,
        password: String,
        appearance: CharacterAppearance,
    ): ByteArray {
        val safeCall = callsign.replace("|", " ")
        val safePwd = password.replace("|", "")
        return "$MAGIC|JOIN|$playerId|$safeCall|$safePwd|${encodeAppearance(appearance)}"
            .toByteArray(Charsets.UTF_8)
    }

    fun encodeLobbyState(
        mode: GameMode,
        weather: WeatherType,
        timeOfDay: TimeOfDay,
        players: List<LobbyPlayer>,
    ): ByteArray {
        val playersEnc = players.joinToString(";") { p ->
            "${p.playerId}~${p.callsign.replace("~", "").replace(";", "")}~${if (p.isHost) 1 else 0}~${if (p.isReady) 1 else 0}~${p.teamId}~${encodeAppearance(p.appearance)}"
        }
        return "$MAGIC|LOBBY|${mode.name}|${weather.name}|${timeOfDay.name}|$playersEnc"
            .toByteArray(Charsets.UTF_8)
    }

    fun encodeInput(playerId: String, seq: Int, input: PlayerInputFrame): ByteArray {
        val flags = (if (input.firing) 1 else 0) or
            (if (input.aiming) 2 else 0) or
            (if (input.sprinting) 4 else 0) or
            (if (input.jumpPressed) 8 else 0) or
            (if (input.crouchToggle) 16 else 0) or
            (if (input.proneToggle) 32 else 0) or
            (if (input.reloadPressed) 64 else 0) or
            (if (input.grenadePressed) 128 else 0) or
            (if (input.meleePressed) 256 else 0) or
            (if (input.interactPressed) 512 else 0) or
            (if (input.healPressed) 1024 else 0) or
            (if (input.speaking) 2048 else 0)
        return "$MAGIC|IN|$playerId|$seq|${"%.2f".format(input.moveX)}|${"%.2f".format(input.moveY)}|${"%.2f".format(input.yawDelta)}|${"%.2f".format(input.pitchDelta)}|$flags|${input.switchSlot}"
            .toByteArray(Charsets.UTF_8)
    }

    fun decodeInput(p: List<String>): Pair<String, PlayerInputFrame>? {
        if (p.size < 10) return null
        val id = p[2]
        val flags = p[8].toIntOrNull() ?: 0
        return id to PlayerInputFrame(
            moveX = p[4].toFloatOrNull() ?: 0f,
            moveY = p[5].toFloatOrNull() ?: 0f,
            yawDelta = p[6].toFloatOrNull() ?: 0f,
            pitchDelta = p[7].toFloatOrNull() ?: 0f,
            firing = (flags and 1) != 0,
            aiming = (flags and 2) != 0,
            sprinting = (flags and 4) != 0,
            jumpPressed = (flags and 8) != 0,
            crouchToggle = (flags and 16) != 0,
            proneToggle = (flags and 32) != 0,
            reloadPressed = (flags and 64) != 0,
            grenadePressed = (flags and 128) != 0,
            meleePressed = (flags and 256) != 0,
            interactPressed = (flags and 512) != 0,
            healPressed = (flags and 1024) != 0,
            speaking = (flags and 2048) != 0,
            switchSlot = p[9].toIntOrNull() ?: -1,
        )
    }

    fun encodeSnapshot(
        zoneRadius: Float,
        elapsedSec: Float,
        redScore: Int,
        blueScore: Int,
        combatants: Collection<CombatantState>,
    ): ByteArray {
        val list = combatants.joinToString(";") { c ->
            listOf(
                c.id,
                "%.2f".format(c.x),
                "%.2f".format(c.y),
                "%.2f".format(c.z),
                "%.1f".format(c.yawDeg),
                "%.1f".format(c.pitchDeg),
                c.health.toInt(),
                c.armor.toInt(),
                c.animState.ordinal,
                c.activeSlot,
                c.activeWeapon.id,
                if (c.isAlive) 1 else 0,
                c.kills,
                c.deaths,
                c.vehicleId,
            ).joinToString(",")
        }
        return "$MAGIC|SNAP|${"%.1f".format(zoneRadius)}|${"%.1f".format(elapsedSec)}|$redScore|$blueScore|$list"
            .toByteArray(Charsets.UTF_8)
    }
}
