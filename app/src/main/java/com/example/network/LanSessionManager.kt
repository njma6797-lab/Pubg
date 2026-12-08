package com.example.network

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.util.Log
import com.example.engine3d.BattleSimulation
import com.example.engine3d.PlayerInputFrame
import com.example.model.AnimState
import com.example.model.CharacterAppearance
import com.example.model.DiscoveredRoom
import com.example.model.GameMode
import com.example.model.LobbyPlayer
import com.example.model.TimeOfDay
import com.example.model.WeatherType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Real offline Wi-Fi / Hotspot LAN Multiplayer Manager:
 * - Combines Android NsdManager (_negmbattle._udp.) + UDP Broadcast discovery
 *   for reliable room discovery across Android Hotspots without internet.
 * - Host-Authoritative UDP server supporting 2..20 real players.
 * - Zero fake bots or simulated network peers.
 */
class LanSessionManager(
    private val context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val nsdManager: NsdManager? = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private val wifiManager: WifiManager? = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private var multicastLock: WifiManager.MulticastLock? = null

    private val _discoveredRooms = MutableStateFlow<List<DiscoveredRoom>>(emptyList())
    val discoveredRooms: StateFlow<List<DiscoveredRoom>> = _discoveredRooms.asStateFlow()

    private val _lobbyPlayers = MutableStateFlow<List<LobbyPlayer>>(emptyList())
    val lobbyPlayers: StateFlow<List<LobbyPlayer>> = _lobbyPlayers.asStateFlow()

    private val _connectionError = MutableStateFlow<String?>(null)
    val connectionError: StateFlow<String?> = _connectionError.asStateFlow()

    private val _matchStartedEvent = MutableStateFlow(false)
    val matchStartedEvent: StateFlow<Boolean> = _matchStartedEvent.asStateFlow()

    val localPlayerId: String = UUID.randomUUID().toString().take(8)
    var isHost: Boolean = false
        private set
    var roomMode: GameMode = GameMode.BATTLE_ROYALE
        private set
    var roomWeather: WeatherType = WeatherType.CLEAR
        private set
    var roomTimeOfDay: TimeOfDay = TimeOfDay.SUNSET
        private set
    var currentRoomName: String = ""
        private set
    var currentPassword: String = ""
        private set
    var maxPlayers: Int = 10
        private set

    private var activeSimulation: BattleSimulation? = null
    private var voiceCallback: ((ByteArray, Int) -> Unit)? = null

    private var serverSocket: DatagramSocket? = null
    private var clientSocket: DatagramSocket? = null
    private var discoverySocket: DatagramSocket? = null
    private var hostAddress: InetAddress? = null
    private var hostPort: Int = LanProtocol.GAME_PORT

    private var hostJobs = ArrayList<Job>()
    private var clientJobs = ArrayList<Job>()
    private var discoveryJob: Job? = null
    private var registrationListener: NsdManager.RegistrationListener? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null

    private data class ConnectedPeer(
        val player: LobbyPlayer,
        val address: InetAddress,
        val port: Int,
        var lastSeenMs: Long,
    )

    private val peers = ConcurrentHashMap<String, ConnectedPeer>()
    private val roomMap = ConcurrentHashMap<String, DiscoveredRoom>()
    private var inputSeq = 0

    fun attachSimulation(sim: BattleSimulation?) {
        activeSimulation = sim
    }

    fun attachVoiceReceiver(onVoicePacket: ((ByteArray, Int) -> Unit)?) {
        voiceCallback = onVoicePacket
    }

    fun clearError() {
        _connectionError.value = null
    }

    fun resetMatchStartedFlag() {
        _matchStartedEvent.value = false
    }

    fun getLocalIpAddress(): String {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            for (intf in interfaces) {
                if (!intf.isUp || intf.isLoopback) continue
                for (addr in intf.inetAddresses) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        return addr.hostAddress ?: "192.168.43.1"
                    }
                }
            }
            "192.168.43.1"
        } catch (_: Exception) {
            "192.168.43.1"
        }
    }

    fun startDiscovery() {
        stopDiscovery()
        acquireMulticastLock()
        roomMap.clear()
        _discoveredRooms.value = emptyList()

        // 1. UDP Broadcast Discovery Listener + Periodic Query
        discoveryJob = scope.launch {
            try {
                val sock = DatagramSocket(null).apply {
                    reuseAddress = true
                    broadcast = true
                    bind(InetSocketAddress(LanProtocol.DISCOVERY_PORT))
                    soTimeout = 500
                }
                discoverySocket = sock

                launch {
                    val buf = ByteArray(2048)
                    while (isActive) {
                        try {
                            val pkt = DatagramPacket(buf, buf.size)
                            sock.receive(pkt)
                            val msg = String(pkt.data, 0, pkt.length, Charsets.UTF_8)
                            val room = LanProtocol.decodeRoomBeacon(msg, pkt.address.hostAddress ?: "")
                            if (room != null) {
                                roomMap[room.roomId] = room.copy(lastSeenMs = System.currentTimeMillis())
                                pruneAndPublishRooms()
                            }
                        } catch (_: Exception) {
                            pruneAndPublishRooms()
                        }
                    }
                }

                // Send discovery probes to common Hotspot & LAN broadcast addresses
                val probeBytes = LanProtocol.encodeDiscoveryQuery()
                while (isActive) {
                    for (bcast in listOf("255.255.255.255", "192.168.43.255", "192.168.1.255", "192.168.0.255")) {
                        runCatching {
                            val addr = InetAddress.getByName(bcast)
                            sock.send(DatagramPacket(probeBytes, probeBytes.size, addr, LanProtocol.DISCOVERY_PORT))
                        }
                    }
                    delay(1200)
                }
            } catch (e: Exception) {
                Log.w("LanSession", "UDP discovery bind note: ${e.message}")
            }
        }

        // 2. Android NsdManager Discovery
        try {
            val listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String) {}
                override fun onServiceFound(service: NsdServiceInfo) {
                    if (service.serviceType.contains("negmbattle")) {
                        nsdManager?.resolveService(
                            service,
                            object : NsdManager.ResolveListener {
                                override fun onResolveFailed(si: NsdServiceInfo, code: Int) {}
                                override fun onServiceResolved(si: NsdServiceInfo) {
                                    val ip = si.host?.hostAddress ?: return
                                    val room = DiscoveredRoom(
                                        roomId = si.serviceName,
                                        roomName = si.serviceName,
                                        hostName = "LAN Host",
                                        hostIp = ip,
                                        port = si.port,
                                        mode = GameMode.BATTLE_ROYALE,
                                        currentPlayers = 1,
                                        maxPlayers = 10,
                                        hasPassword = false,
                                    )
                                    roomMap[room.roomId] = room
                                    pruneAndPublishRooms()
                                }
                            },
                        )
                    }
                }
                override fun onServiceLost(service: NsdServiceInfo) {
                    roomMap.remove(service.serviceName)
                    pruneAndPublishRooms()
                }
                override fun onDiscoveryStopped(serviceType: String) {}
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {}
                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
            }
            discoveryListener = listener
            nsdManager?.discoverServices(LanProtocol.NSD_SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        } catch (_: Exception) {
        }
    }

    fun stopDiscovery() {
        discoveryJob?.cancel()
        discoveryJob = null
        runCatching { discoverySocket?.close() }
        discoverySocket = null
        discoveryListener?.let { runCatching { nsdManager?.stopServiceDiscovery(it) } }
        discoveryListener = null
    }

    private fun pruneAndPublishRooms() {
        val now = System.currentTimeMillis()
        roomMap.entries.removeIf { now - it.value.lastSeenMs > 7000 }
        _discoveredRooms.value = roomMap.values.sortedBy { it.roomName }
    }

    fun createRoom(
        roomName: String,
        password: String,
        maxPlayers: Int,
        mode: GameMode,
        weather: WeatherType,
        timeOfDay: TimeOfDay,
        hostCallsign: String,
        hostAppearance: CharacterAppearance,
    ) {
        leaveSession()
        acquireMulticastLock()
        isHost = true
        currentRoomName = roomName.ifBlank { "NEGM Squad Room" }
        currentPassword = password
        this.maxPlayers = maxPlayers.coerceIn(2, 20)
        roomMode = mode
        roomWeather = weather
        roomTimeOfDay = timeOfDay
        _matchStartedEvent.value = false
        _connectionError.value = null

        val hostPlayer = LobbyPlayer(
            playerId = localPlayerId,
            callsign = hostCallsign,
            isHost = true,
            isReady = true,
            teamId = 0,
            appearance = hostAppearance,
            pingMs = 0,
        )
        _lobbyPlayers.value = listOf(hostPlayer)

        // Start Host UDP Game Server
        val job1 = scope.launch {
            try {
                val sock = DatagramSocket(null).apply {
                    reuseAddress = true
                    broadcast = true
                    bind(InetSocketAddress(LanProtocol.GAME_PORT))
                    soTimeout = 250
                }
                serverSocket = sock
                val buf = ByteArray(4096)
                while (isActive) {
                    try {
                        val pkt = DatagramPacket(buf, buf.size)
                        sock.receive(pkt)
                        handleHostPacket(sock, pkt.data, pkt.length, pkt.address, pkt.port)
                    } catch (_: Exception) {
                    }
                }
            } catch (e: Exception) {
                _connectionError.value = "Host socket error: ${e.message}"
            }
        }

        // Host Beacon Advertiser (UDP Broadcast + NsdManager)
        val roomId = "NEGM_${localPlayerId}"
        val job2 = scope.launch {
            val beaconSock = runCatching { DatagramSocket().apply { broadcast = true } }.getOrNull()
            while (isActive) {
                val beacon = LanProtocol.encodeRoomBeacon(
                    roomId = roomId,
                    roomName = currentRoomName,
                    hostName = hostCallsign,
                    mode = roomMode,
                    currentPlayers = _lobbyPlayers.value.size,
                    maxPlayers = this@LanSessionManager.maxPlayers,
                    hasPassword = currentPassword.isNotEmpty(),
                    gamePort = LanProtocol.GAME_PORT,
                )
                for (bcast in listOf("255.255.255.255", "192.168.43.255", "192.168.1.255", "192.168.0.255")) {
                    runCatching {
                        beaconSock?.send(DatagramPacket(beacon, beacon.size, InetAddress.getByName(bcast), LanProtocol.DISCOVERY_PORT))
                    }
                }
                delay(1000)
            }
            runCatching { beaconSock?.close() }
        }

        // Host Authoritative State & Heartbeat Loop (20Hz)
        val job3 = scope.launch {
            while (isActive) {
                val now = System.currentTimeMillis()
                val removed = peers.entries.removeIf { now - it.value.lastSeenMs > 5500 }
                if (removed) publishHostLobbyPlayers()

                val sock = serverSocket
                val sim = activeSimulation
                if (sock != null && sim != null) {
                    val snap = LanProtocol.encodeSnapshot(
                        zoneRadius = sim.zoneRadius,
                        elapsedSec = sim.matchElapsedSec,
                        redScore = sim.teamRedScore,
                        blueScore = sim.teamBlueScore,
                        combatants = sim.combatants.values,
                    )
                    for (peer in peers.values) {
                        runCatching { sock.send(DatagramPacket(snap, snap.size, peer.address, peer.port)) }
                    }
                } else if (sock != null) {
                    val lobbyBytes = LanProtocol.encodeLobbyState(roomMode, roomWeather, roomTimeOfDay, _lobbyPlayers.value)
                    for (peer in peers.values) {
                        runCatching { sock.send(DatagramPacket(lobbyBytes, lobbyBytes.size, peer.address, peer.port)) }
                    }
                }
                delay(50)
            }
        }
        hostJobs.addAll(listOf(job1, job2, job3))

        // Register NsdService
        try {
            val info = NsdServiceInfo().apply {
                serviceName = currentRoomName.take(24)
                serviceType = LanProtocol.NSD_SERVICE_TYPE
                port = LanProtocol.GAME_PORT
            }
            val reg = object : NsdManager.RegistrationListener {
                override fun onServiceRegistered(nsdServiceInfo: NsdServiceInfo) {}
                override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
                override fun onServiceUnregistered(arg0: NsdServiceInfo) {}
                override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
            }
            registrationListener = reg
            nsdManager?.registerService(info, NsdManager.PROTOCOL_DNS_SD, reg)
        } catch (_: Exception) {
        }
    }

    private fun handleHostPacket(
        sock: DatagramSocket,
        data: ByteArray,
        length: Int,
        addr: InetAddress,
        port: Int,
    ) {
        // Check raw binary voice packet
        if (length > 5 && data[0] == 'V'.code.toByte() && data[1] == 'O'.code.toByte() && data[2] == 'X'.code.toByte()) {
            voiceCallback?.invoke(data, length)
            for (peer in peers.values) {
                if (peer.address != addr || peer.port != port) {
                    runCatching { sock.send(DatagramPacket(data, length, peer.address, peer.port)) }
                }
            }
            return
        }

        val raw = String(data, 0, length, Charsets.UTF_8)
        val p = raw.split("|")
        if (p.size < 2 || p[0] != LanProtocol.MAGIC) return

        when (p[1]) {
            "JOIN" -> if (p.size >= 6) {
                val id = p[2]
                val callsign = p[3]
                val pwd = p[4]
                val app = LanProtocol.decodeAppearance(p[5])
                if (currentPassword.isNotEmpty() && pwd != currentPassword) {
                    val deny = "${LanProtocol.MAGIC}|DENY|INVALID_PASSWORD".toByteArray(Charsets.UTF_8)
                    runCatching { sock.send(DatagramPacket(deny, deny.size, addr, port)) }
                    return
                }
                if (!peers.containsKey(id) && _lobbyPlayers.value.size >= maxPlayers) {
                    val deny = "${LanProtocol.MAGIC}|DENY|ROOM_FULL".toByteArray(Charsets.UTF_8)
                    runCatching { sock.send(DatagramPacket(deny, deny.size, addr, port)) }
                    return
                }
                val team = peers.size % 2
                val lp = LobbyPlayer(id, callsign, isHost = false, isReady = false, teamId = team, appearance = app)
                peers[id] = ConnectedPeer(lp, addr, port, System.currentTimeMillis())
                publishHostLobbyPlayers()
                val ack = "${LanProtocol.MAGIC}|ACK|${roomMode.name}|${roomWeather.name}|${roomTimeOfDay.name}".toByteArray(Charsets.UTF_8)
                runCatching { sock.send(DatagramPacket(ack, ack.size, addr, port)) }
            }
            "READY" -> if (p.size >= 4) {
                val id = p[2]
                val ready = p[3] == "1"
                peers[id]?.let {
                    peers[id] = it.copy(player = it.player.copy(isReady = ready), lastSeenMs = System.currentTimeMillis())
                    publishHostLobbyPlayers()
                }
            }
            "HB" -> if (p.size >= 3) {
                peers[p[2]]?.let { it.lastSeenMs = System.currentTimeMillis() }
            }
            "LEAVE" -> if (p.size >= 3) {
                peers.remove(p[2])
                publishHostLobbyPlayers()
            }
            "IN" -> {
                LanProtocol.decodeInput(p)?.let { (id, input) ->
                    peers[id]?.let { it.lastSeenMs = System.currentTimeMillis() }
                    activeSimulation?.setRemoteInput(id, input)
                }
            }
        }
    }

    private fun publishHostLobbyPlayers() {
        val host = _lobbyPlayers.value.firstOrNull { it.isHost }
        val list = ArrayList<LobbyPlayer>()
        if (host != null) list.add(host)
        list.addAll(peers.values.map { it.player }.sortedBy { it.callsign })
        _lobbyPlayers.value = list
    }

    fun hostStartMatch() {
        if (!isHost) return
        val startBytes = "${LanProtocol.MAGIC}|START|${roomMode.name}|${roomWeather.name}|${roomTimeOfDay.name}".toByteArray(Charsets.UTF_8)
        scope.launch {
            val sock = serverSocket ?: return@launch
            repeat(3) {
                for (peer in peers.values) {
                    runCatching { sock.send(DatagramPacket(startBytes, startBytes.size, peer.address, peer.port)) }
                }
                delay(60)
            }
        }
    }

    fun joinRoom(
        hostIp: String,
        port: Int = LanProtocol.GAME_PORT,
        password: String,
        callsign: String,
        appearance: CharacterAppearance,
        roomName: String = "LAN Room",
        onJoined: () -> Unit,
    ) {
        leaveSession()
        acquireMulticastLock()
        isHost = false
        currentRoomName = roomName
        hostPort = port
        _matchStartedEvent.value = false
        _connectionError.value = null

        val j1 = scope.launch {
            try {
                val addr = InetAddress.getByName(hostIp.trim())
                hostAddress = addr
                val sock = DatagramSocket().apply { soTimeout = 300 }
                clientSocket = sock

                val joinBytes = LanProtocol.encodeJoinRequest(localPlayerId, callsign, password, appearance)
                sock.send(DatagramPacket(joinBytes, joinBytes.size, addr, port))

                var acked = false
                val buf = ByteArray(4096)
                val startTime = System.currentTimeMillis()
                while (isActive) {
                    try {
                        val pkt = DatagramPacket(buf, buf.size)
                        sock.receive(pkt)
                        if (pkt.length > 5 && pkt.data[0] == 'V'.code.toByte() && pkt.data[1] == 'O'.code.toByte() && pkt.data[2] == 'X'.code.toByte()) {
                            voiceCallback?.invoke(pkt.data, pkt.length)
                            continue
                        }
                        val msg = String(pkt.data, 0, pkt.length, Charsets.UTF_8)
                        val p = msg.split("|")
                        if (p.size >= 2 && p[0] == LanProtocol.MAGIC) {
                            when (p[1]) {
                                "ACK" -> {
                                    if (p.size >= 5) {
                                        roomMode = runCatching { GameMode.valueOf(p[2]) }.getOrDefault(GameMode.BATTLE_ROYALE)
                                        roomWeather = runCatching { WeatherType.valueOf(p[3]) }.getOrDefault(WeatherType.CLEAR)
                                        roomTimeOfDay = runCatching { TimeOfDay.valueOf(p[4]) }.getOrDefault(TimeOfDay.SUNSET)
                                    }
                                    if (!acked) {
                                        acked = true
                                        launch(Dispatchers.Main) { onJoined() }
                                    }
                                }
                                "DENY" -> {
                                    val reason = p.getOrElse(2) { "DENIED" }
                                    _connectionError.value = if (reason == "INVALID_PASSWORD") {
                                        "Incorrect room password"
                                    } else {
                                        "Room is full"
                                    }
                                    break
                                }
                                "LOBBY" -> applyLobbyState(p)
                                "START" -> {
                                    if (p.size >= 5) {
                                        roomMode = runCatching { GameMode.valueOf(p[2]) }.getOrDefault(roomMode)
                                        roomWeather = runCatching { WeatherType.valueOf(p[3]) }.getOrDefault(roomWeather)
                                        roomTimeOfDay = runCatching { TimeOfDay.valueOf(p[4]) }.getOrDefault(roomTimeOfDay)
                                    }
                                    _matchStartedEvent.value = true
                                }
                                "SNAP" -> applyWorldSnapshot(p)
                            }
                        }
                    } catch (_: Exception) {
                        if (!acked && System.currentTimeMillis() - startTime > 4500) {
                            _connectionError.value = "Connection timeout: Host unreachable at $hostIp"
                            break
                        }
                    }
                }
            } catch (e: Exception) {
                _connectionError.value = "LAN connect error: ${e.message}"
            }
        }

        // Client Heartbeat loop
        val j2 = scope.launch {
            val hb = "${LanProtocol.MAGIC}|HB|$localPlayerId".toByteArray(Charsets.UTF_8)
            while (isActive) {
                val sock = clientSocket
                val addr = hostAddress
                if (sock != null && addr != null) {
                    runCatching { sock.send(DatagramPacket(hb, hb.size, addr, hostPort)) }
                }
                delay(1500)
            }
        }
        clientJobs.addAll(listOf(j1, j2))
    }

    private fun applyLobbyState(p: List<String>) {
        if (p.size < 6) return
        roomMode = runCatching { GameMode.valueOf(p[2]) }.getOrDefault(roomMode)
        roomWeather = runCatching { WeatherType.valueOf(p[3]) }.getOrDefault(roomWeather)
        roomTimeOfDay = runCatching { TimeOfDay.valueOf(p[4]) }.getOrDefault(roomTimeOfDay)
        val rawPlayers = p[5].split(";").filter { it.isNotBlank() }
        val list = rawPlayers.mapNotNull { entry ->
            val f = entry.split("~")
            if (f.size < 6) null else LobbyPlayer(
                playerId = f[0],
                callsign = f[1],
                isHost = f[2] == "1",
                isReady = f[3] == "1",
                teamId = f[4].toIntOrNull() ?: 0,
                appearance = LanProtocol.decodeAppearance(f[5]),
            )
        }
        _lobbyPlayers.value = list
    }

    private fun applyWorldSnapshot(p: List<String>) {
        val sim = activeSimulation ?: return
        if (p.size < 7) return
        sim.zoneRadius = p[2].toFloatOrNull() ?: sim.zoneRadius
        sim.matchElapsedSec = p[3].toFloatOrNull() ?: sim.matchElapsedSec
        sim.teamRedScore = p[4].toIntOrNull() ?: sim.teamRedScore
        sim.teamBlueScore = p[5].toIntOrNull() ?: sim.teamBlueScore

        val entries = p[6].split(";").filter { it.isNotBlank() }
        for (e in entries) {
            val f = e.split(",")
            if (f.size < 15) continue
            val id = f[0]
            val c = sim.combatants[id] ?: continue
            val sx = f[1].toFloatOrNull() ?: c.x
            val sy = f[2].toFloatOrNull() ?: c.y
            val sz = f[3].toFloatOrNull() ?: c.z
            val syaw = f[4].toFloatOrNull() ?: c.yawDeg
            val spitch = f[5].toFloatOrNull() ?: c.pitchDeg
            if (!c.isLocal) {
                c.x = sx; c.y = sy; c.z = sz
                c.yawDeg = syaw; c.pitchDeg = spitch
                c.animState = AnimState.entries.getOrElse(f[8].toIntOrNull() ?: 0) { AnimState.IDLE }
            }
            c.health = (f[6].toIntOrNull() ?: 100).toFloat()
            c.armor = (f[7].toIntOrNull() ?: 0).toFloat()
            c.activeSlot = f[9].toIntOrNull() ?: c.activeSlot
            c.weaponIds[c.activeSlot.coerceIn(0, 3)] = f[10]
            c.isAlive = f[11] == "1"
            c.kills = f[12].toIntOrNull() ?: c.kills
            c.deaths = f[13].toIntOrNull() ?: c.deaths
            c.vehicleId = f[14].toIntOrNull() ?: c.vehicleId
        }
    }

    fun toggleLocalReady(ready: Boolean) {
        if (isHost) return
        val bytes = "${LanProtocol.MAGIC}|READY|$localPlayerId|${if (ready) 1 else 0}".toByteArray(Charsets.UTF_8)
        scope.launch {
            val sock = clientSocket ?: return@launch
            val addr = hostAddress ?: return@launch
            runCatching { sock.send(DatagramPacket(bytes, bytes.size, addr, hostPort)) }
        }
    }

    fun sendPlayerInput(input: PlayerInputFrame) {
        if (isHost) return
        val sock = clientSocket ?: return
        val addr = hostAddress ?: return
        val bytes = LanProtocol.encodeInput(localPlayerId, ++inputSeq, input)
        scope.launch {
            runCatching { sock.send(DatagramPacket(bytes, bytes.size, addr, hostPort)) }
        }
    }

    fun sendVoicePcm(pcmChunk: ByteArray, length: Int) {
        val packet = ByteArray(length + 3)
        packet[0] = 'V'.code.toByte()
        packet[1] = 'O'.code.toByte()
        packet[2] = 'X'.code.toByte()
        System.arraycopy(pcmChunk, 0, packet, 3, length)
        scope.launch {
            if (isHost) {
                val sock = serverSocket ?: return@launch
                for (peer in peers.values) {
                    runCatching { sock.send(DatagramPacket(packet, packet.size, peer.address, peer.port)) }
                }
            } else {
                val sock = clientSocket ?: return@launch
                val addr = hostAddress ?: return@launch
                runCatching { sock.send(DatagramPacket(packet, packet.size, addr, hostPort)) }
            }
        }
    }

    fun leaveSession() {
        if (!isHost && clientSocket != null && hostAddress != null) {
            val leave = "${LanProtocol.MAGIC}|LEAVE|$localPlayerId".toByteArray(Charsets.UTF_8)
            scope.launch { runCatching { clientSocket?.send(DatagramPacket(leave, leave.size, hostAddress, hostPort)) } }
        }
        hostJobs.forEach { it.cancel() }; hostJobs.clear()
        clientJobs.forEach { it.cancel() }; clientJobs.clear()
        runCatching { serverSocket?.close() }; serverSocket = null
        runCatching { clientSocket?.close() }; clientSocket = null
        registrationListener?.let { runCatching { nsdManager?.unregisterService(it) } }
        registrationListener = null
        peers.clear()
        _lobbyPlayers.value = emptyList()
        _matchStartedEvent.value = false
        releaseMulticastLock()
    }

    private fun acquireMulticastLock() {
        runCatching {
            if (multicastLock == null) {
                multicastLock = wifiManager?.createMulticastLock("negm_lan_lock")?.apply {
                    setReferenceCounted(false)
                    acquire()
                }
            }
        }
    }

    private fun releaseMulticastLock() {
        runCatching {
            multicastLock?.let { if (it.isHeld) it.release() }
            multicastLock = null
        }
    }
}
