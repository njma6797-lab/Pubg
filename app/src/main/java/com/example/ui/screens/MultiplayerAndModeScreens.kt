package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.WifiFind
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.NegmViewModel
import com.example.R
import com.example.model.AppStrings
import com.example.model.DiscoveredRoom
import com.example.model.GameMode
import com.example.model.StringsProvider
import com.example.model.TimeOfDay
import com.example.model.WeatherType
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.GunmetalElevated
import com.example.ui.theme.GunmetalSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SovereignGold
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalCyan
import kotlinx.coroutines.delay

@Composable
fun GameModeScreen(
    vm: NegmViewModel,
    strings: AppStrings,
    onBack: () -> Unit,
    onDeploySolo: () -> Unit,
    onOpenLan: () -> Unit,
) {
    val profile by vm.profileState.collectAsStateWithLifecycle()
    val selectedMode by vm.selectedMode.collectAsStateWithLifecycle()
    val weather by vm.selectedWeather.collectAsStateWithLifecycle()
    val timeOfDay by vm.selectedTime.collectAsStateWithLifecycle()
    val lang = profile.settings.language

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        TopHeaderBar(title = strings.gameModes, onBack = onBack, strings = strings)

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            GameMode.entries.forEach { mode ->
                val active = mode == selectedMode
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (active) GunmetalElevated else GunmetalSurface,
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                        width = if (active) 2.dp else 1.dp,
                        color = if (active) SovereignGold else TacticalBorder,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { vm.selectMode(mode) }
                        .testTag("mode_card_${mode.name}"),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = StringsProvider.modeTitle(mode, lang),
                            style = MaterialTheme.typography.titleLarge,
                            color = if (active) SovereignGold else MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = StringsProvider.modeDescription(mode, lang),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Text(strings.weatherLabel, style = MaterialTheme.typography.labelLarge, color = SovereignGold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WeatherType.entries.forEach { w ->
                    FilterChip(
                        selected = weather == w,
                        onClick = { vm.selectWeather(w) },
                        label = { Text(StringsProvider.weatherTitle(w, lang)) },
                    )
                }
            }

            Text(strings.timeOfDayLabel, style = MaterialTheme.typography.labelLarge, color = SovereignGold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TimeOfDay.entries.forEach { t ->
                    FilterChip(
                        selected = timeOfDay == t,
                        onClick = { vm.selectTimeOfDay(t) },
                        label = { Text(StringsProvider.timeTitle(t, lang)) },
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(
                onClick = onOpenLan,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("mode_to_lan_button"),
            ) {
                Text(strings.deployLanMatch)
            }
            Button(
                onClick = {
                    vm.startOfflineMatch()
                    onDeploySolo()
                },
                colors = ButtonDefaults.buttonColors(containerColor = SovereignGold, contentColor = ObsidianBg),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("mode_deploy_solo_button"),
            ) {
                Text(strings.deploySoloPractice, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun LocalMultiplayerScreen(
    vm: NegmViewModel,
    strings: AppStrings,
    onBack: () -> Unit,
    onCreateRoom: () -> Unit,
    onJoinRoom: () -> Unit,
) {
    val localIp = remember { vm.lanManager.getLocalIpAddress() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        TopHeaderBar(title = strings.localMultiplayer, onBack = onBack, strings = strings)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Card(
                modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = GunmetalSurface),
                border = androidx.compose.foundation.BorderStroke(1.dp, TacticalBorder),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Router, contentDescription = null, tint = TacticalCyan)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("LAN IP: $localIp", style = MaterialTheme.typography.titleMedium, color = TacticalCyan)
                    }
                    Text(
                        text = strings.lanHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Button(
                onClick = onCreateRoom,
                colors = ButtonDefaults.buttonColors(containerColor = SovereignGold, contentColor = ObsidianBg),
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .height(60.dp)
                    .testTag("lan_create_room_button"),
            ) {
                Icon(Icons.Default.AddCircle, contentDescription = null)
                Spacer(modifier = Modifier.width(10.dp))
                Text(strings.createRoom, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = onJoinRoom,
                colors = ButtonDefaults.buttonColors(containerColor = GunmetalElevated, contentColor = TacticalCyan),
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .height(60.dp)
                    .border(1.dp, TacticalCyan, RoundedCornerShape(8.dp))
                    .testTag("lan_join_room_button"),
            ) {
                Icon(Icons.Default.WifiFind, contentDescription = null)
                Spacer(modifier = Modifier.width(10.dp))
                Text(strings.joinRoom, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun CreateRoomScreen(
    vm: NegmViewModel,
    strings: AppStrings,
    onBack: () -> Unit,
    onRoomCreated: () -> Unit,
) {
    val profile by vm.profileState.collectAsStateWithLifecycle()
    val lang = profile.settings.language
    var roomName by remember { mutableStateOf("${profile.callsign} Room") }
    var password by remember { mutableStateOf("") }
    var maxPlayersSlider by remember { mutableFloatStateOf(10f) }
    var mode by remember { mutableStateOf(vm.selectedMode.value) }
    var weather by remember { mutableStateOf(vm.selectedWeather.value) }
    var timeOfDay by remember { mutableStateOf(vm.selectedTime.value) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        TopHeaderBar(title = strings.createRoom, onBack = onBack, strings = strings)

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            OutlinedTextField(
                value = roomName,
                onValueChange = { roomName = it.take(24) },
                label = { Text(strings.roomName) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_room_name_input"),
            )

            OutlinedTextField(
                value = password,
                onValueChange = { password = it.take(16) },
                label = { Text(strings.passwordOptional) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_room_password_input"),
            )

            Text(
                "${strings.maxPlayers}: ${maxPlayersSlider.toInt()}",
                style = MaterialTheme.typography.titleMedium,
                color = SovereignGold,
            )
            Slider(
                value = maxPlayersSlider,
                onValueChange = { maxPlayersSlider = it },
                valueRange = 2f..20f,
                steps = 17,
            )

            Text(strings.gameModes, style = MaterialTheme.typography.labelLarge, color = SovereignGold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(GameMode.BATTLE_ROYALE, GameMode.TEAM_DEATHMATCH, GameMode.FREE_FOR_ALL, GameMode.ZOMBIE_SURVIVAL).forEach { m ->
                    FilterChip(
                        selected = mode == m,
                        onClick = { mode = m },
                        label = { Text(StringsProvider.modeTitle(m, lang), style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            Text(strings.weatherLabel, style = MaterialTheme.typography.labelLarge, color = SovereignGold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WeatherType.entries.forEach { w ->
                    FilterChip(
                        selected = weather == w,
                        onClick = { weather = w },
                        label = { Text(StringsProvider.weatherTitle(w, lang)) },
                    )
                }
            }
        }

        Button(
            onClick = {
                vm.lanManager.createRoom(
                    roomName = roomName,
                    password = password,
                    maxPlayers = maxPlayersSlider.toInt(),
                    mode = mode,
                    weather = weather,
                    timeOfDay = timeOfDay,
                    hostCallsign = profile.callsign,
                    hostAppearance = profile.appearance,
                )
                onRoomCreated()
            },
            colors = ButtonDefaults.buttonColors(containerColor = SovereignGold, contentColor = ObsidianBg),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .height(54.dp)
                .testTag("confirm_create_room_button"),
        ) {
            Text(strings.createRoom, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun JoinRoomScreen(
    vm: NegmViewModel,
    strings: AppStrings,
    onBack: () -> Unit,
    onJoinedLobby: () -> Unit,
) {
    val profile by vm.profileState.collectAsStateWithLifecycle()
    val rooms by vm.lanManager.discoveredRooms.collectAsStateWithLifecycle()
    val err by vm.lanManager.connectionError.collectAsStateWithLifecycle()
    val lang = profile.settings.language

    var directIp by remember { mutableStateOf("") }
    var pendingRoom by remember { mutableStateOf<DiscoveredRoom?>(null) }
    var pwdInput by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        vm.lanManager.clearError()
        vm.lanManager.startDiscovery()
        onDispose { vm.lanManager.stopDiscovery() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(modifier = Modifier.weight(1f)) {
                TopHeaderBar(title = strings.joinRoom, onBack = onBack, strings = strings)
            }
            IconButton(
                onClick = { vm.lanManager.startDiscovery() },
                modifier = Modifier.padding(end = 12.dp).size(48.dp),
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = TacticalCyan)
            }
        }

        if (err != null) {
            Surface(
                color = CrimsonAlert.copy(alpha = 0.2f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Text(err ?: "", color = CrimsonAlert, modifier = Modifier.padding(10.dp))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = directIp,
                onValueChange = { directIp = it },
                label = { Text(strings.hostIpPlaceholder) },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("direct_ip_input"),
            )
            Button(
                onClick = {
                    if (directIp.isNotBlank()) {
                        vm.lanManager.joinRoom(
                            hostIp = directIp,
                            password = pwdInput,
                            callsign = profile.callsign,
                            appearance = profile.appearance,
                            onJoined = onJoinedLobby,
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = TacticalCyan, contentColor = ObsidianBg),
                modifier = Modifier.height(54.dp).testTag("direct_ip_join_button"),
            ) {
                Text(strings.join, fontWeight = FontWeight.Bold)
            }
        }

        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = TacticalCyan)
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.scanningLan, style = MaterialTheme.typography.bodyMedium, color = TacticalCyan)
        }

        if (rooms.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = strings.noRoomsFound,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(rooms, key = { it.roomId }) { room ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = GunmetalSurface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, TacticalBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (room.hasPassword) {
                                    pendingRoom = room
                                } else {
                                    vm.lanManager.joinRoom(
                                        hostIp = room.hostIp,
                                        port = room.port,
                                        password = "",
                                        callsign = profile.callsign,
                                        appearance = profile.appearance,
                                        roomName = room.roomName,
                                        onJoined = onJoinedLobby,
                                    )
                                }
                            },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(room.roomName, style = MaterialTheme.typography.titleMedium, color = SovereignGold)
                                Text(
                                    "${room.hostName} • ${StringsProvider.modeTitle(room.mode, lang)} • ${room.hostIp}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (room.hasPassword) {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = SovereignGold, modifier = Modifier.size(18.dp))
                                }
                                Text("${room.currentPlayers}/${room.maxPlayers}", color = TacticalCyan, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    pendingRoom?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingRoom = null },
            title = { Text(target.roomName) },
            text = {
                OutlinedTextField(
                    value = pwdInput,
                    onValueChange = { pwdInput = it },
                    label = { Text(strings.enterPassword) },
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(onClick = {
                    pendingRoom = null
                    vm.lanManager.joinRoom(
                        hostIp = target.hostIp,
                        port = target.port,
                        password = pwdInput,
                        callsign = profile.callsign,
                        appearance = profile.appearance,
                        roomName = target.roomName,
                        onJoined = onJoinedLobby,
                    )
                }) { Text(strings.join) }
            },
            dismissButton = {
                OutlinedButton(onClick = { pendingRoom = null }) { Text(strings.back) }
            },
        )
    }
}

@Composable
fun LobbyScreen(
    vm: NegmViewModel,
    strings: AppStrings,
    onLeaveLobby: () -> Unit,
    onMatchStarting: () -> Unit,
) {
    val profile by vm.profileState.collectAsStateWithLifecycle()
    val players by vm.lanManager.lobbyPlayers.collectAsStateWithLifecycle()
    val matchStarted by vm.lanManager.matchStartedEvent.collectAsStateWithLifecycle()
    var localReady by remember { mutableStateOf(false) }

    LaunchedEffect(matchStarted) {
        if (matchStarted) {
            vm.lanManager.resetMatchStartedFlag()
            vm.startLanMatchFromLobby()
            onMatchStarting()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(strings.lobbyTitle, style = MaterialTheme.typography.headlineMedium, color = SovereignGold)
                Text(
                    "${vm.lanManager.currentRoomName} • ${StringsProvider.modeTitle(vm.lanManager.roomMode, profile.settings.language)} • IP ${vm.lanManager.getLocalIpAddress()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TacticalCyan,
                )
            }
            OutlinedButton(
                onClick = {
                    vm.lanManager.leaveSession()
                    onLeaveLobby()
                },
                modifier = Modifier.height(48.dp).testTag("leave_lobby_button"),
            ) {
                Text(strings.leaveLobby, color = CrimsonAlert)
            }
        }

        Text(
            "${strings.playersConnected}: ${players.size}/${vm.lanManager.maxPlayers}",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(players, key = { it.playerId }) { p ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = GunmetalSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, if (p.isReady) EmeraldSafe else TacticalBorder),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Group, contentDescription = null, tint = SovereignGold)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(p.callsign, style = MaterialTheme.typography.titleMedium)
                            if (p.isHost) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(color = SovereignGold, shape = RoundedCornerShape(4.dp)) {
                                    Text(
                                        strings.hostBadge,
                                        color = ObsidianBg,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = if (p.isReady) EmeraldSafe else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (p.isReady) strings.ready else strings.notReady)
                        }
                    }
                }
            }
        }

        if (vm.lanManager.isHost) {
            Button(
                onClick = {
                    vm.lanManager.hostStartMatch()
                    vm.startLanMatchFromLobby()
                    onMatchStarting()
                },
                colors = ButtonDefaults.buttonColors(containerColor = SovereignGold, contentColor = ObsidianBg),
                modifier = Modifier.fillMaxWidth().height(56.dp).testTag("host_start_match_button"),
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.startMatch, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        } else {
            Button(
                onClick = {
                    localReady = !localReady
                    vm.lanManager.toggleLocalReady(localReady)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (localReady) EmeraldSafe else SovereignGold,
                    contentColor = ObsidianBg,
                ),
                modifier = Modifier.fillMaxWidth().height(56.dp).testTag("client_ready_button"),
            ) {
                Text(if (localReady) strings.ready else strings.notReady, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun LoadingScreen(
    vm: NegmViewModel,
    strings: AppStrings,
    onLoaded: () -> Unit,
) {
    val profile by vm.profileState.collectAsStateWithLifecycle()
    val mode by vm.selectedMode.collectAsStateWithLifecycle()
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        progress.animateTo(1f, animationSpec = tween(1100))
        delay(150)
        onLoaded()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_map_banner_1796758222145),
            contentDescription = stringResource(R.string.cd_map_banner),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().alpha(0.55f),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(ObsidianBg.copy(alpha = 0.88f))
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = StringsProvider.modeTitle(mode, profile.settings.language),
                style = MaterialTheme.typography.headlineMedium,
                color = SovereignGold,
            )
            Text(
                text = StringsProvider.modeDescription(mode, profile.settings.language),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LinearProgressIndicator(
                progress = { progress.value },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = SovereignGold,
                trackColor = GunmetalElevated,
            )
        }
    }
}
