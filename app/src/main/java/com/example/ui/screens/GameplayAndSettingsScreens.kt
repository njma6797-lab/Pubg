package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.NegmViewModel
import com.example.engine3d.BattleGlViewport
import com.example.engine3d.GlMath
import com.example.model.AppLanguage
import com.example.model.AppStrings
import com.example.model.CameraPerspective
import com.example.model.FpsCap
import com.example.model.GameMode
import com.example.model.GraphicsQuality
import com.example.model.HudLayoutSettings
import com.example.model.StringsProvider
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.GunmetalElevated
import com.example.ui.theme.GunmetalSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SovereignGold
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.ZoneBlue
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun GameplayScreen(
    vm: NegmViewModel,
    strings: AppStrings,
    onMatchEnded: () -> Unit,
    onExitToMenu: () -> Unit,
) {
    val context = LocalContext.current
    val profile by vm.profileState.collectAsStateWithLifecycle()
    val hud by vm.hudState.collectAsStateWithLifecycle()
    val paused by vm.isPaused.collectAsStateWithLifecycle()
    val result by vm.lastMatchResult.collectAsStateWithLifecycle()
    val pttActive by vm.isPttActive.collectAsStateWithLifecycle()
    val mode by vm.selectedMode.collectAsStateWithLifecycle()
    val isLan by vm.isLanMatch.collectAsStateWithLifecycle()

    val layout = profile.settings.hudLayout
    val scale = layout.buttonScale

    var micDeniedTip by remember { mutableStateOf(false) }
    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            vm.startVoicePtt()
        } else {
            micDeniedTip = true
        }
    }

    LaunchedEffect(result) {
        if (result != null) onMatchEnded()
    }

    BackHandler {
        vm.togglePause()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
    ) {
        val wPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val hPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val density = LocalDensity.current

        // Full-Screen 3D Battle Royale Viewport
        BattleGlViewport(
            renderer = vm.renderer,
            enableShowcaseOrbit = false,
            modifier = Modifier.fillMaxSize(),
        )

        // Touch-Look surface across right/upper viewport
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        vm.addLookDelta(drag.x, drag.y)
                    }
                },
        )

        // Crosshair & Hit Marker in center
        Box(modifier = Modifier.align(Alignment.Center)) {
            Canvas(modifier = Modifier.size(36.dp)) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val gap = if (hud.isAiming) 3f else 7f
                val len = 6f
                val color = if (hud.hitMarkerActive) {
                    if (hud.hitMarkerHeadshot) CrimsonAlert else SovereignGold
                } else {
                    Color.White.copy(alpha = 0.85f)
                }
                drawLine(color, c + Offset(-gap - len, 0f), c + Offset(-gap, 0f), strokeWidth = 2.2f)
                drawLine(color, c + Offset(gap, 0f), c + Offset(gap + len, 0f), strokeWidth = 2.2f)
                drawLine(color, c + Offset(0f, -gap - len), c + Offset(0f, -gap), strokeWidth = 2.2f)
                drawLine(color, c + Offset(0f, gap), c + Offset(0f, gap + len), strokeWidth = 2.2f)
                if (hud.hitMarkerActive) {
                    drawLine(color, c + Offset(-10f, -10f), c + Offset(-4f, -4f), strokeWidth = 2.8f)
                    drawLine(color, c + Offset(10f, -10f), c + Offset(4f, -4f), strokeWidth = 2.8f)
                    drawLine(color, c + Offset(-10f, 10f), c + Offset(-4f, 4f), strokeWidth = 2.8f)
                    drawLine(color, c + Offset(10f, 10f), c + Offset(4f, 4f), strokeWidth = 2.8f)
                }
            }
        }

        // Top HUD: Match Telemetry, Kill Feed, Mini-Map
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            // Left: Tactical Mini-Map + Zone info
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianBg.copy(alpha = 0.78f))
                        .border(1.5.dp, SovereignGold.copy(alpha = 0.75f), RoundedCornerShape(10.dp)),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val half = 210f
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.5f
                        val scaleMap = size.width / (half * 2f)
                        // Safe Zone circle
                        drawCircle(
                            color = ZoneBlue,
                            radius = hud.zoneRadius * scaleMap,
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.5f),
                        )
                        // Blips
                        for (b in hud.blips) {
                            val bx = cx + b.x * scaleMap
                            val bz = cy + b.z * scaleMap
                            val col = when {
                                b.isLocal -> SovereignGold
                                b.isVehicle -> TacticalCyan
                                b.isEnemy -> CrimsonAlert
                                else -> EmeraldSafe
                            }
                            drawCircle(col, radius = if (b.isLocal) 4.5f else 3f, center = Offset(bx, bz))
                        }
                        // Local view cone direction
                        val rad = hud.playerYaw * GlMath.DEG_TO_RAD
                        val px = cx + hud.playerX * scaleMap
                        val pz = cy + hud.playerZ * scaleMap
                        drawLine(
                            SovereignGold,
                            Offset(px, pz),
                            Offset(px + sin(rad) * 14f, pz + cos(rad) * 14f),
                            strokeWidth = 2f,
                        )
                    }
                }
                Text(
                    text = "ZONE ${hud.zoneRadius.toInt()}m",
                    style = MaterialTheme.typography.labelSmall,
                    color = TacticalCyan,
                )
            }

            // Center: Match Counters & Kill Feed
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Surface(
                    color = GunmetalSurface.copy(alpha = 0.82f),
                    shape = RoundedCornerShape(10.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, TacticalBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text("${strings.alive}: ${hud.aliveCount}", style = MaterialTheme.typography.labelLarge, color = EmeraldSafe)
                        Text("${strings.kills}: ${hud.kills}", style = MaterialTheme.typography.labelLarge, color = SovereignGold)
                        if (mode == GameMode.TEAM_DEATHMATCH) {
                            Text("R ${hud.teamRedScore} : ${hud.teamBlueScore} B", style = MaterialTheme.typography.labelLarge, color = TacticalCyan)
                        } else if (mode == GameMode.ZOMBIE_SURVIVAL) {
                            Text("${strings.waveLabel} ${hud.zombieWave}", style = MaterialTheme.typography.labelLarge, color = CrimsonAlert)
                        }
                        val min = hud.elapsedSec / 60
                        val sec = hud.elapsedSec % 60
                        Text("%02d:%02d".format(min, sec), style = MaterialTheme.typography.labelLarge)
                    }
                }

                hud.killFeed.take(3).forEach { kf ->
                    Surface(
                        color = ObsidianBg.copy(alpha = 0.70f),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = "${kf.killerName} [${kf.weaponName}] ${kf.victimName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (kf.isHeadshot) CrimsonAlert else Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            // Right: Pause + Optional LAN PTT Mic
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isLan) {
                    IconButton(
                        onClick = {
                            if (pttActive) {
                                vm.stopVoicePtt()
                            } else {
                                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                if (granted) vm.startVoicePtt() else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (pttActive) EmeraldSafe else GunmetalSurface.copy(alpha = 0.85f))
                            .border(1.dp, TacticalBorder, CircleShape)
                            .testTag("hud_ptt_button"),
                    ) {
                        Icon(
                            if (pttActive) Icons.Default.Mic else Icons.Default.MicOff,
                            contentDescription = strings.pushToTalk,
                            tint = if (pttActive) ObsidianBg else TacticalCyan,
                        )
                    }
                }

                IconButton(
                    onClick = { vm.togglePause() },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(GunmetalSurface.copy(alpha = 0.85f))
                        .border(1.dp, TacticalBorder, CircleShape)
                        .testTag("hud_pause_button"),
                ) {
                    Icon(Icons.Default.Pause, contentDescription = strings.pause, tint = SovereignGold)
                }
            }
        }

        if (micDeniedTip) {
            Surface(
                color = CrimsonAlert.copy(alpha = 0.9f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 74.dp),
            ) {
                Text(strings.micPermissionNeeded, color = Color.White, modifier = Modifier.padding(8.dp))
            }
        }

        // Context Prompts (Loot Pickup / Enter or Exit Vehicle)
        if (hud.nearbyLootName != null || hud.nearbyVehiclePrompt || hud.inVehicle) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 96.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (hud.nearbyLootName != null) {
                    Button(
                        onClick = { vm.triggerInteract() },
                        colors = ButtonDefaults.buttonColors(containerColor = SovereignGold, contentColor = ObsidianBg),
                        modifier = Modifier.height(48.dp).testTag("hud_loot_button"),
                    ) {
                        Text(hud.nearbyLootName ?: strings.lootPickup, fontWeight = FontWeight.Bold)
                    }
                }
                if (hud.nearbyVehiclePrompt || hud.inVehicle) {
                    Button(
                        onClick = { vm.triggerInteract() },
                        colors = ButtonDefaults.buttonColors(containerColor = TacticalCyan, contentColor = ObsidianBg),
                        modifier = Modifier.height(48.dp).testTag("hud_vehicle_button"),
                    ) {
                        Icon(Icons.Default.DirectionsCar, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (hud.inVehicle) strings.exitVehicle else strings.enterVehicle, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Bottom Center: Health, Armor, Weapon Slots, Medkit, Grenade
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("1", "2", "3", "M").forEachIndexed { idx, label ->
                    Surface(
                        color = if (hud.activeSlot == idx) SovereignGold else GunmetalSurface.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .size(width = 48.dp, height = 36.dp)
                            .clickable { vm.switchWeaponSlot(idx) }
                            .testTag("hud_slot_$idx"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                color = if (hud.activeSlot == idx) ObsidianBg else Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                Surface(
                    color = GunmetalSurface.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .height(36.dp)
                        .clickable { vm.triggerHeal() }
                        .padding(horizontal = 10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Healing, contentDescription = "Heal", tint = EmeraldSafe, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("${hud.medkits}", color = EmeraldSafe, fontWeight = FontWeight.Bold)
                    }
                }
                Surface(
                    color = GunmetalSurface.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .height(36.dp)
                        .clickable { vm.triggerGrenade() }
                        .padding(horizontal = 10.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("GRN ${hud.grenades}", color = CrimsonAlert, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            Surface(
                color = GunmetalSurface.copy(alpha = 0.85f),
                shape = RoundedCornerShape(10.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, TacticalBorder),
                modifier = Modifier.widthIn(max = 310.dp).fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            if (hud.reloading) "RELOADING..." else "${hud.weaponName}  ${hud.magAmmo}/${hud.reserveAmmo}",
                            style = MaterialTheme.typography.labelLarge,
                            color = SovereignGold,
                        )
                        Text("HP ${hud.health.toInt()}  ARM ${hud.armor.toInt()}", style = MaterialTheme.typography.labelSmall)
                    }
                    LinearProgressIndicator(
                        progress = { (hud.armor / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(4.dp),
                        color = TacticalCyan,
                        trackColor = GunmetalElevated,
                    )
                    LinearProgressIndicator(
                        progress = { (hud.health / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(7.dp),
                        color = if (hud.health > 35f) EmeraldSafe else CrimsonAlert,
                        trackColor = GunmetalElevated,
                    )
                }
            }
        }

        // Virtual Movement Joystick (Customizable Position)
        val joySizePx = with(density) { (114.dp * scale).toPx() }
        VirtualJoystick(
            modifier = Modifier
                .offset {
                    IntOffset(
                        (layout.joystickBiasX * wPx - joySizePx / 2f).roundToInt(),
                        (layout.joystickBiasY * hPx - joySizePx / 2f).roundToInt(),
                    )
                }
                .size(114.dp * scale),
            onMove = { mx, my, sprint ->
                vm.joyX = mx
                vm.joyY = my
                vm.isSprinting = sprint
            },
        )

        // Fire Button (Customizable Position)
        val fireSize = 74.dp * scale
        val firePx = with(density) { fireSize.toPx() }
        HoldActionCircle(
            label = "FIRE",
            color = CrimsonAlert,
            modifier = Modifier
                .offset {
                    IntOffset(
                        (layout.fireBiasX * wPx - firePx / 2f).roundToInt(),
                        (layout.fireBiasY * hPx - firePx / 2f).roundToInt(),
                    )
                }
                .size(fireSize)
                .testTag("hud_fire_button"),
            onPressChange = { vm.isFiring = it },
        )

        // ADS Scope Button
        val adsSize = 54.dp * scale
        val adsPx = with(density) { adsSize.toPx() }
        Surface(
            color = if (hud.isAiming) SovereignGold else GunmetalSurface.copy(alpha = 0.85f),
            shape = CircleShape,
            border = androidx.compose.foundation.BorderStroke(2.dp, SovereignGold),
            modifier = Modifier
                .offset {
                    IntOffset(
                        (layout.adsBiasX * wPx - adsPx / 2f).roundToInt(),
                        (layout.adsBiasY * hPx - adsPx / 2f).roundToInt(),
                    )
                }
                .size(adsSize)
                .clickable { vm.isAiming = !vm.isAiming }
                .testTag("hud_ads_button"),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Default.GpsFixed, contentDescription = "ADS", tint = if (hud.isAiming) ObsidianBg else SovereignGold)
            }
        }

        // Jump + Reload + Crouch + Prone Cluster
        val jumpSize = 50.dp * scale
        val jumpPx = with(density) { jumpSize.toPx() }
        HudMiniButton(
            label = "JMP",
            active = false,
            modifier = Modifier
                .offset {
                    IntOffset(
                        (layout.jumpBiasX * wPx - jumpPx / 2f).roundToInt(),
                        (layout.jumpBiasY * hPx - jumpPx / 2f).roundToInt(),
                    )
                }
                .size(jumpSize)
                .testTag("hud_jump_button"),
            onClick = { vm.triggerJump() },
        )

        HudMiniButton(
            label = if (hud.isProne) "PRN" else "CRC",
            active = hud.isCrouching || hud.isProne,
            modifier = Modifier
                .offset {
                    IntOffset(
                        (layout.crouchBiasX * wPx - jumpPx / 2f).roundToInt(),
                        (layout.crouchBiasY * hPx - jumpPx / 2f).roundToInt(),
                    )
                }
                .size(jumpSize)
                .testTag("hud_crouch_button"),
            onClick = { if (hud.isCrouching) vm.triggerProne() else vm.triggerCrouch() },
        )

        IconButton(
            onClick = { vm.triggerReload() },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 14.dp, bottom = 18.dp)
                .size(48.dp)
                .clip(CircleShape)
                .background(GunmetalSurface.copy(alpha = 0.85f))
                .border(1.dp, TacticalBorder, CircleShape)
                .testTag("hud_reload_button"),
        ) {
            Icon(Icons.Default.Refresh, contentDescription = "Reload", tint = TacticalCyan)
        }

        // Pause Overlay
        if (paused) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBg.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center,
            ) {
                Card(
                    modifier = Modifier.widthIn(max = 340.dp).fillMaxWidth().padding(20.dp),
                    colors = CardDefaults.cardColors(containerColor = GunmetalSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SovereignGold),
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(strings.pause, style = MaterialTheme.typography.headlineMedium, color = SovereignGold)
                        Button(
                            onClick = { vm.setPaused(false) },
                            colors = ButtonDefaults.buttonColors(containerColor = SovereignGold, contentColor = ObsidianBg),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("resume_match_button"),
                        ) {
                            Text(strings.resume, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                vm.setPaused(false)
                                vm.exitToMenuCleanup()
                                onExitToMenu()
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("exit_match_button"),
                        ) {
                            Text(strings.exitMatch, color = CrimsonAlert)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VirtualJoystick(
    modifier: Modifier,
    onMove: (Float, Float, Boolean) -> Unit,
) {
    var knob by remember { mutableStateOf(Offset.Zero) }
    Box(
        modifier = modifier
            .pointerInput(Unit) {
                val maxR = size.width * 0.42f
                detectDragGestures(
                    onDragEnd = {
                        knob = Offset.Zero
                        onMove(0f, 0f, false)
                    },
                    onDragCancel = {
                        knob = Offset.Zero
                        onMove(0f, 0f, false)
                    },
                ) { change, drag ->
                    change.consume()
                    val nx = knob.x + drag.x
                    val ny = knob.y + drag.y
                    val len = sqrt(nx * nx + ny * ny).coerceAtLeast(1e-4f)
                    val clamped = if (len > maxR) Offset(nx / len * maxR, ny / len * maxR) else Offset(nx, ny)
                    knob = clamped
                    val mag = (len / maxR).coerceIn(0f, 1f)
                    onMove((clamped.x / maxR), -(clamped.y / maxR), mag > 0.85f)
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(Color.White.copy(alpha = 0.12f), radius = size.width * 0.46f, center = center)
            drawCircle(SovereignGold.copy(alpha = 0.45f), radius = size.width * 0.46f, center = center, style = Stroke(2.5f))
            drawCircle(SovereignGold.copy(alpha = 0.85f), radius = size.width * 0.19f, center = center + knob)
        }
    }
}

@Composable
private fun HoldActionCircle(
    label: String,
    color: Color,
    modifier: Modifier,
    onPressChange: (Boolean) -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    Surface(
        color = color.copy(alpha = if (pressed) 0.95f else 0.72f),
        shape = CircleShape,
        border = androidx.compose.foundation.BorderStroke(2.dp, Color.White),
        modifier = modifier.pointerInput(Unit) {
            detectTapGestures(
                onPress = {
                    pressed = true
                    onPressChange(true)
                    tryAwaitRelease()
                    pressed = false
                    onPressChange(false)
                },
            )
        },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun HudMiniButton(
    label: String,
    active: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Surface(
        color = if (active) SovereignGold else GunmetalSurface.copy(alpha = 0.84f),
        shape = CircleShape,
        border = androidx.compose.foundation.BorderStroke(1.5.dp, TacticalBorder),
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = if (active) ObsidianBg else Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun SettingsScreen(
    vm: NegmViewModel,
    strings: AppStrings,
    onBack: () -> Unit,
) {
    val profile by vm.profileState.collectAsStateWithLifecycle()
    val s = profile.settings
    var showHudEditor by remember { mutableStateOf(false) }

    if (showHudEditor) {
        HudLayoutEditorOverlay(
            layout = s.hudLayout,
            strings = strings,
            onUpdate = { vm.updateSettings(s.copy(hudLayout = it)) },
            onClose = { showHudEditor = false },
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        TopHeaderBar(title = strings.settings, onBack = onBack, strings = strings)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(strings.languageLabel, style = MaterialTheme.typography.labelLarge, color = SovereignGold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = s.language == AppLanguage.AR,
                    onClick = { vm.updateSettings(s.copy(language = AppLanguage.AR)) },
                    label = { Text("العربية (RTL)") },
                    modifier = Modifier.testTag("settings_lang_ar"),
                )
                FilterChip(
                    selected = s.language == AppLanguage.EN,
                    onClick = { vm.updateSettings(s.copy(language = AppLanguage.EN)) },
                    label = { Text("English (LTR)") },
                    modifier = Modifier.testTag("settings_lang_en"),
                )
            }

            Text(strings.graphicsQuality, style = MaterialTheme.typography.labelLarge, color = SovereignGold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GraphicsQuality.entries.forEach { q ->
                    FilterChip(
                        selected = s.graphicsQuality == q,
                        onClick = { vm.updateSettings(s.copy(graphicsQuality = q)) },
                        label = { Text(q.name) },
                    )
                }
            }

            Text(strings.fpsCap, style = MaterialTheme.typography.labelLarge, color = SovereignGold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FpsCap.entries.forEach { fps ->
                    FilterChip(
                        selected = s.fpsCap == fps,
                        onClick = { vm.updateSettings(s.copy(fpsCap = fps)) },
                        label = { Text("${fps.hz} FPS") },
                    )
                }
            }

            Text(strings.cameraPerspective, style = MaterialTheme.typography.labelLarge, color = SovereignGold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CameraPerspective.entries.forEach { p ->
                    FilterChip(
                        selected = s.perspective == p,
                        onClick = { vm.updateSettings(s.copy(perspective = p)) },
                        label = { Text(p.name) },
                    )
                }
            }

            SliderSettingRow("${strings.cameraSensitivity}: ${"%.1f".format(s.cameraSensitivity)}", s.cameraSensitivity, 0.3f..2.5f) {
                vm.updateSettings(s.copy(cameraSensitivity = it))
            }
            SliderSettingRow("${strings.adsSensitivity}: ${"%.1f".format(s.adsSensitivity)}", s.adsSensitivity, 0.2f..2.0f) {
                vm.updateSettings(s.copy(adsSensitivity = it))
            }
            SliderSettingRow("${strings.masterVolume}: ${(s.masterVolume * 100).toInt()}%", s.masterVolume, 0f..1f) {
                vm.updateSettings(s.copy(masterVolume = it))
            }
            SliderSettingRow("${strings.sfxVolume}: ${(s.sfxVolume * 100).toInt()}%", s.sfxVolume, 0f..1f) {
                vm.updateSettings(s.copy(sfxVolume = it))
            }
            SliderSettingRow("${strings.musicVolume}: ${(s.musicVolume * 100).toInt()}%", s.musicVolume, 0f..1f) {
                vm.updateSettings(s.copy(musicVolume = it))
            }
            SliderSettingRow("${strings.voiceVolume}: ${(s.voiceVolume * 100).toInt()}%", s.voiceVolume, 0f..1f) {
                vm.updateSettings(s.copy(voiceVolume = it))
            }

            Button(
                onClick = { showHudEditor = true },
                colors = ButtonDefaults.buttonColors(containerColor = GunmetalElevated, contentColor = SovereignGold),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .border(1.dp, SovereignGold, RoundedCornerShape(8.dp))
                    .testTag("open_hud_editor_button"),
            ) {
                Text(strings.hudLayoutEditor, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun HudLayoutEditorOverlay(
    layout: HudLayoutSettings,
    strings: AppStrings,
    onUpdate: (HudLayoutSettings) -> Unit,
    onClose: () -> Unit,
) {
    var cur by remember(layout) { mutableStateOf(layout) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        val w = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val h = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val density = LocalDensity.current

        Column(
            modifier = Modifier.align(Alignment.TopCenter).padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(strings.hudLayoutEditor, style = MaterialTheme.typography.titleLarge, color = SovereignGold)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.buttonSize, style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = cur.buttonScale,
                    onValueChange = {
                        cur = cur.copy(buttonScale = it)
                        onUpdate(cur)
                    },
                    valueRange = 0.7f..1.4f,
                    modifier = Modifier.width(160.dp),
                )
                IconButton(onClick = {
                    cur = HudLayoutSettings()
                    onUpdate(cur)
                }) {
                    Icon(Icons.Default.RestartAlt, contentDescription = strings.resetHud, tint = TacticalCyan)
                }
                Button(onClick = onClose) { Text(strings.back) }
            }
        }

        DraggableHudChip("JOY", cur.joystickBiasX, cur.joystickBiasY, w, h, with(density) { 80.dp.toPx() }) { bx, by ->
            cur = cur.copy(joystickBiasX = bx, joystickBiasY = by); onUpdate(cur)
        }
        DraggableHudChip("FIRE", cur.fireBiasX, cur.fireBiasY, w, h, with(density) { 68.dp.toPx() }) { bx, by ->
            cur = cur.copy(fireBiasX = bx, fireBiasY = by); onUpdate(cur)
        }
        DraggableHudChip("ADS", cur.adsBiasX, cur.adsBiasY, w, h, with(density) { 52.dp.toPx() }) { bx, by ->
            cur = cur.copy(adsBiasX = bx, adsBiasY = by); onUpdate(cur)
        }
        DraggableHudChip("JMP", cur.jumpBiasX, cur.jumpBiasY, w, h, with(density) { 50.dp.toPx() }) { bx, by ->
            cur = cur.copy(jumpBiasX = bx, jumpBiasY = by); onUpdate(cur)
        }
        DraggableHudChip("CRC", cur.crouchBiasX, cur.crouchBiasY, w, h, with(density) { 50.dp.toPx() }) { bx, by ->
            cur = cur.copy(crouchBiasX = bx, crouchBiasY = by); onUpdate(cur)
        }
    }
}

@Composable
private fun DraggableHudChip(
    label: String,
    biasX: Float,
    biasY: Float,
    maxW: Float,
    maxH: Float,
    sizePx: Float,
    onDrag: (Float, Float) -> Unit,
) {
    Surface(
        color = SovereignGold.copy(alpha = 0.85f),
        shape = CircleShape,
        modifier = Modifier
            .offset {
                IntOffset((biasX * maxW - sizePx / 2f).roundToInt(), (biasY * maxH - sizePx / 2f).roundToInt())
            }
            .size(56.dp)
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    onDrag((biasX + drag.x / maxW).coerceIn(0.08f, 0.92f), (biasY + drag.y / maxH).coerceIn(0.22f, 0.90f))
                }
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, color = ObsidianBg, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun SliderSettingRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    Column {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}

@Composable
fun ResultsScreen(
    vm: NegmViewModel,
    strings: AppStrings,
    onPlayAgain: () -> Unit,
    onReturnMenu: () -> Unit,
) {
    val result by vm.lastMatchResult.collectAsStateWithLifecycle()
    val r = result

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = GunmetalSurface),
            border = androidx.compose.foundation.BorderStroke(
                2.dp,
                if (r?.victory == true) SovereignGold else CrimsonAlert,
            ),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = if (r?.victory == true) strings.victory else strings.defeated,
                    style = MaterialTheme.typography.displayLarge,
                    color = if (r?.victory == true) SovereignGold else CrimsonAlert,
                    fontWeight = FontWeight.Bold,
                )
                if (r != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        ResultStat(strings.kills, "${r.kills}")
                        ResultStat(strings.deaths, "${r.deaths}")
                        ResultStat(strings.damage, "${r.damageDealt}")
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        ResultStat(strings.accuracy, "${r.accuracyPercent}%")
                        ResultStat(strings.survivalTime, "${r.survivalSeconds}s")
                        ResultStat("#", "${r.placement}/${r.totalCombatants}")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            vm.exitToMenuCleanup()
                            onReturnMenu()
                        },
                        modifier = Modifier.weight(1f).height(52.dp).testTag("results_menu_button"),
                    ) {
                        Text(strings.returnMenu)
                    }
                    Button(
                        onClick = {
                            vm.startOfflineMatch()
                            onPlayAgain()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SovereignGold, contentColor = ObsidianBg),
                        modifier = Modifier.weight(1f).height(52.dp).testTag("results_replay_button"),
                    ) {
                        Text(strings.playAgain, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = SovereignGold, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
