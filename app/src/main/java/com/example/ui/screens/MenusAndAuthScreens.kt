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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.NegmViewModel
import com.example.R
import com.example.engine3d.BattleGlViewport
import com.example.model.AnimState
import com.example.model.AppLanguage
import com.example.model.AppStrings
import com.example.model.StringsProvider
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
fun SplashScreen(
    strings: AppStrings,
    onSplashFinished: () -> Unit,
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, animationSpec = tween(1300))
        delay(200)
        onSplashFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_splash_art_1796758221921),
            contentDescription = stringResource(R.string.cd_splash_art),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.42f),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(ObsidianBg.copy(alpha = 0.55f), ObsidianBg.copy(alpha = 0.92f)),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_negm_foreground_art_1796758221691),
                contentDescription = stringResource(R.string.cd_app_emblem),
                modifier = Modifier
                    .size(116.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(2.dp, SovereignGold, RoundedCornerShape(24.dp)),
            )
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = strings.appTitle,
                style = MaterialTheme.typography.displayLarge,
                color = SovereignGold,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = strings.subtitle,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(36.dp))
            LinearProgressIndicator(
                progress = { progress.value },
                modifier = Modifier
                    .widthIn(max = 280.dp)
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = SovereignGold,
                trackColor = GunmetalElevated,
            )
        }
    }
}

@Composable
fun LoginScreen(
    vm: NegmViewModel,
    strings: AppStrings,
    onContinue: () -> Unit,
) {
    val profile by vm.profileState.collectAsStateWithLifecycle()
    var callsign by remember(profile.callsign) { mutableStateOf(profile.callsign) }
    val firebaseReady = remember { vm.isFirebaseConfigured() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_map_banner_1796758222145),
            contentDescription = stringResource(R.string.cd_map_banner),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.22f),
        )
        Card(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .padding(20.dp),
            colors = CardDefaults.cardColors(containerColor = GunmetalSurface.copy(alpha = 0.94f)),
            border = androidx.compose.foundation.BorderStroke(1.dp, TacticalBorder),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = SovereignGold, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = strings.loginProfile,
                        style = MaterialTheme.typography.headlineMedium,
                        color = SovereignGold,
                    )
                }

                OutlinedTextField(
                    value = callsign,
                    onValueChange = { callsign = it.take(18) },
                    label = { Text(strings.operatorCallsign) },
                    placeholder = { Text(strings.enterCallsign) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("callsign_input"),
                )

                Surface(
                    color = GunmetalElevated,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (firebaseReady) TacticalCyan else EmeraldSafe,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (firebaseReady) strings.cloudSyncAvailable else strings.offlineModeNotice,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            val nextLang = if (profile.settings.language == AppLanguage.AR) AppLanguage.EN else AppLanguage.AR
                            vm.updateSettings(profile.settings.copy(language = nextLang))
                        },
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("login_language_toggle"),
                    ) {
                        Text(if (profile.settings.language == AppLanguage.AR) "EN" else "عربي")
                    }

                    Button(
                        onClick = {
                            vm.saveCallsign(callsign.trim())
                            onContinue()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SovereignGold, contentColor = ObsidianBg),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("confirm_operator_button"),
                    ) {
                        Text(strings.saveProfile, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                    }
                }
            }
        }
    }
}

@Composable
fun MainMenuScreen(
    vm: NegmViewModel,
    strings: AppStrings,
    onNavigate: (String) -> Unit,
) {
    val profile by vm.profileState.collectAsStateWithLifecycle()
    val selectedMode by vm.selectedMode.collectAsStateWithLifecycle()
    val matches by vm.recentMatches.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        vm.setShowcaseMode(AnimState.IDLE)
        vm.renderer.showcaseZoom = 2.85f
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
    ) {
        // Live 3D Character Showcase Viewport
        BattleGlViewport(
            renderer = vm.renderer,
            enableShowcaseOrbit = true,
            modifier = Modifier.fillMaxSize(),
        )

        // Atmospheric gradient vignette for HUD readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            ObsidianBg.copy(alpha = 0.85f),
                            ObsidianBg.copy(alpha = 0.20f),
                            ObsidianBg.copy(alpha = 0.72f),
                        ),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top Tactical Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(GunmetalSurface.copy(alpha = 0.86f))
                        .border(1.dp, TacticalBorder, RoundedCornerShape(10.dp))
                        .clickable { onNavigate(com.example.ui.ScreenRoutes.LOGIN) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("menu_profile_chip"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(SovereignGold.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.Person, contentDescription = strings.loginProfile, tint = SovereignGold)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(profile.callsign, style = MaterialTheme.typography.titleMedium, color = SovereignGold)
                        Text(
                            "${strings.totalKills}: ${matches.sumOf { it.kills }}  •  ${strings.totalWins}: ${matches.count { it.victory }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = GunmetalSurface.copy(alpha = 0.86f),
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, TacticalBorder),
                        modifier = Modifier
                            .clickable {
                                val nextLang = if (profile.settings.language == AppLanguage.AR) AppLanguage.EN else AppLanguage.AR
                                vm.updateSettings(profile.settings.copy(language = nextLang))
                            }
                            .testTag("menu_lang_button"),
                    ) {
                        Text(
                            text = if (profile.settings.language == AppLanguage.AR) "EN" else "AR",
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = TacticalCyan,
                        )
                    }

                    IconButton(
                        onClick = { onNavigate(com.example.ui.ScreenRoutes.SETTINGS) },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(GunmetalSurface.copy(alpha = 0.86f))
                            .border(1.dp, TacticalBorder, RoundedCornerShape(10.dp))
                            .testTag("menu_settings_button"),
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = strings.settings, tint = SovereignGold)
                    }
                }
            }

            // Bottom Menu Grid + Deploy CTA
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                // Left Navigation Cards
                Column(
                    modifier = Modifier
                        .widthIn(max = 260.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MenuActionTile(
                        icon = Icons.Default.Wifi,
                        title = strings.localMultiplayer,
                        accent = TacticalCyan,
                        tag = "menu_lan_button",
                        onClick = { onNavigate(com.example.ui.ScreenRoutes.LOCAL_MULTIPLAYER) },
                    )
                    MenuActionTile(
                        icon = Icons.Default.Face,
                        title = strings.characterSelect,
                        accent = SovereignGold,
                        tag = "menu_character_select_button",
                        onClick = { onNavigate(com.example.ui.ScreenRoutes.CHARACTER_SELECT) },
                    )
                    MenuActionTile(
                        icon = Icons.Default.Tune,
                        title = strings.customize,
                        accent = SovereignGold,
                        tag = "menu_customize_button",
                        onClick = { onNavigate(com.example.ui.ScreenRoutes.CHARACTER_CUSTOMIZE) },
                    )
                    MenuActionTile(
                        icon = Icons.Default.Backpack,
                        title = strings.inventory,
                        accent = EmeraldSafe,
                        tag = "menu_inventory_button",
                        onClick = { onNavigate(com.example.ui.ScreenRoutes.INVENTORY) },
                    )
                    MenuActionTile(
                        icon = Icons.Default.SportsEsports,
                        title = strings.gameModes,
                        accent = CrimsonAlert,
                        tag = "menu_modes_button",
                        onClick = { onNavigate(com.example.ui.ScreenRoutes.GAME_MODE) },
                    )
                }

                // Right Primary Deploy Section
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        color = GunmetalSurface.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, TacticalBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Default.MilitaryTech, contentDescription = null, tint = SovereignGold, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = StringsProvider.modeTitle(selectedMode, profile.settings.language),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    Button(
                        onClick = {
                            vm.startOfflineMatch()
                            onNavigate(com.example.ui.ScreenRoutes.LOADING)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SovereignGold, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(58.dp)
                            .widthIn(min = 180.dp)
                            .testTag("menu_play_now_button"),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(26.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.playNow, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuActionTile(
    icon: ImageVector,
    title: String,
    accent: androidx.compose.ui.graphics.Color,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        color = GunmetalSurface.copy(alpha = 0.88f),
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, TacticalBorder),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
