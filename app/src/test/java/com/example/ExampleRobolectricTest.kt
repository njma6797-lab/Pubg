package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.FirebaseCompatHelper
import com.example.engine3d.BattleSimulation
import com.example.engine3d.GlMath
import com.example.engine3d.ObjMeshLoader
import com.example.engine3d.PlayerInputFrame
import com.example.engine3d.Vec3
import com.example.engine3d.WorldMapGenerator
import com.example.model.CharacterAppearance
import com.example.model.GameMode
import com.example.model.Gender
import com.example.model.LobbyPlayer
import com.example.model.PlayerLoadout
import com.example.model.TimeOfDay
import com.example.model.WeatherType
import com.example.network.LanProtocol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name and firebase absence safety`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("NEGM BATTLE", appName)
        // Without google-services.json, FirebaseApp must safely report not configured without crashing
        assertFalse(FirebaseCompatHelper.isFirebaseConfigured(context))
        assertNull(FirebaseCompatHelper.getDynamicWebClientId(context))
    }

    @Test
    fun `lan protocol roundtrip preserves room and character appearance`() {
        val beacon = String(
            LanProtocol.encodeRoomBeacon(
                roomId = "room_42",
                roomName = "Squad Alpha",
                hostName = "NegmHost",
                mode = GameMode.TEAM_DEATHMATCH,
                currentPlayers = 3,
                maxPlayers = 10,
                hasPassword = true,
                gamePort = 45679,
            ),
            Charsets.UTF_8,
        )
        val decoded = LanProtocol.decodeRoomBeacon(beacon, "192.168.43.1")
        assertNotNull(decoded)
        assertEquals("Squad Alpha", decoded!!.roomName)
        assertEquals(GameMode.TEAM_DEATHMATCH, decoded.mode)
        assertTrue(decoded.hasPassword)
        assertEquals(10, decoded.maxPlayers)

        val app = CharacterAppearance(
            gender = Gender.FEMALE,
            skinToneIndex = 3,
            hairStyle = 3,
            helmetLevel = 3,
            vestLevel = 2,
            glassesStyle = 2,
        )
        val restored = LanProtocol.decodeAppearance(LanProtocol.encodeAppearance(app))
        assertEquals(app, restored)
    }

    @Test
    fun `lan match has zero fake bots and combat simulation runs deterministically`() {
        val (solids, supports) = WorldMapGenerator.buildCollisionOnly(detailLevel = 1)
        val realPlayers = listOf(
            LobbyPlayer("p1", "OperatorOne", isHost = true, isReady = true, teamId = 0, appearance = CharacterAppearance()),
            LobbyPlayer("p2", "OperatorTwo", isHost = false, isReady = true, teamId = 1, appearance = CharacterAppearance()),
        )
        val lanSim = BattleSimulation(
            mode = GameMode.BATTLE_ROYALE,
            isLanMatch = true,
            isHost = true,
            localPlayerId = "p1",
            weather = WeatherType.CLEAR,
            timeOfDay = TimeOfDay.NOON,
            solidColliders = solids,
            supportColliders = supports,
            callback = null,
        )
        lanSim.initializeMatch("OperatorOne", CharacterAppearance(), PlayerLoadout(), realPlayers)
        assertEquals(2, lanSim.combatants.size)
        assertTrue(lanSim.combatants.values.none { it.isBot })

        // Verify movement, firing, and terrain height sampling
        val beforeAmmo = lanSim.combatants["p1"]!!.magAmmo[0]
        lanSim.tick(0.03f, PlayerInputFrame(moveY = 1f, firing = true))
        assertEquals(beforeAmmo - 1, lanSim.combatants["p1"]!!.magAmmo[0])
        assertTrue(GlMath.sampleTerrainHeight(0f, 0f) > GlMath.WATER_LEVEL)
    }

    @Test
    fun `obj mesh loader parses valid 3d geometry`() {
        val objLines = listOf(
            "v 0 0 0",
            "v 1 0 0",
            "v 0 1 0",
            "vn 0 0 1",
            "f 1//1 2//1 3//1",
        )
        val mesh = ObjMeshLoader.parseObj(objLines)
        assertEquals(3, mesh.vertexCount)
        val hit = GlMath.rayIntersectsSphere(Vec3(0f, 0f, -5f), Vec3(0f, 0f, 1f), Vec3(0f, 0f, 0f), 1f, 20f)
        assertNotNull(hit)
    }
}
