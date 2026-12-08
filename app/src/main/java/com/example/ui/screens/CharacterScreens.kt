package com.example.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.NegmViewModel
import com.example.engine3d.BattleGlViewport
import com.example.model.AnimState
import com.example.model.AppLanguage
import com.example.model.AppStrings
import com.example.model.AttachmentType
import com.example.model.CharacterAppearance
import com.example.model.CharacterPalettes
import com.example.model.Gender
import com.example.model.WeaponArsenal
import com.example.model.WeaponCategory
import com.example.ui.theme.GunmetalElevated
import com.example.ui.theme.GunmetalSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SovereignGold
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalCyan

@Composable
fun CharacterSelectionScreen(
    vm: NegmViewModel,
    strings: AppStrings,
    onBack: () -> Unit,
    onOpenCustomize: () -> Unit,
) {
    val profile by vm.profileState.collectAsStateWithLifecycle()
    val app = profile.appearance
    var zoom by remember { mutableFloatStateOf(2.8f) }
    var previewAnim by remember { mutableIntStateOf(0) }

    val presets = remember {
        listOf(
            "Ghost Striker" to CharacterAppearance(gender = Gender.MALE, skinToneIndex = 2, hairStyle = 1, beardStyle = 1, helmetLevel = 2, vestLevel = 2, maskStyle = 1, glassesStyle = 1, jacketColorIndex = 0),
            "Desert Falcon" to CharacterAppearance(gender = Gender.MALE, skinToneIndex = 3, hairStyle = 2, beardStyle = 2, helmetLevel = 1, vestLevel = 3, maskStyle = 0, glassesStyle = 2, jacketColorIndex = 2, pantsColorIndex = 2),
            "Valkyrie Ops" to CharacterAppearance(gender = Gender.FEMALE, skinToneIndex = 1, hairStyle = 3, beardStyle = 0, mustacheEnabled = false, helmetLevel = 0, vestLevel = 2, maskStyle = 0, glassesStyle = 3, jacketColorIndex = 3),
            "Juggernaut" to CharacterAppearance(gender = Gender.MALE, skinToneIndex = 4, hairStyle = 4, beardStyle = 3, helmetLevel = 3, vestLevel = 3, backpackLevel = 3, maskStyle = 2, jacketColorIndex = 4),
        )
    }

    LaunchedEffect(zoom, previewAnim) {
        val anim = when (previewAnim) {
            1 -> AnimState.VICTORY
            2 -> AnimState.DEFEAT
            3 -> AnimState.AIM
            else -> AnimState.IDLE
        }
        vm.setShowcaseMode(anim)
        vm.renderer.showcaseZoom = zoom
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            // 360° 3D Viewport
            Box(
                modifier = Modifier
                    .weight(1.2f)
                    .fillMaxHeight(),
            ) {
                BattleGlViewport(
                    renderer = vm.renderer,
                    enableShowcaseOrbit = true,
                    modifier = Modifier.fillMaxSize(),
                )
                TopHeaderBar(title = strings.characterSelect, onBack = onBack, strings = strings)

                // Zoom & Rotation Indicator at bottom
                Surface(
                    color = GunmetalSurface.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                        Text(strings.rotateHint, style = MaterialTheme.typography.labelSmall, color = SovereignGold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.ZoomIn, contentDescription = strings.zoomLabel, tint = TacticalCyan, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Slider(
                                value = 4.5f - zoom,
                                onValueChange = { zoom = (4.5f - it).coerceIn(1.6f, 4.2f) },
                                valueRange = 0.3f..2.9f,
                                modifier = Modifier.width(160.dp),
                            )
                        }
                    }
                }
            }

            // Preset & Gender & Animation Control Panel
            Column(
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight()
                    .background(GunmetalSurface)
                    .padding(14.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = app.gender == Gender.MALE,
                        onClick = { vm.updateAppearance(app.copy(gender = Gender.MALE)) },
                        label = { Text(strings.male) },
                        modifier = Modifier.testTag("select_male_chip"),
                    )
                    FilterChip(
                        selected = app.gender == Gender.FEMALE,
                        onClick = { vm.updateAppearance(app.copy(gender = Gender.FEMALE, beardStyle = 0, mustacheEnabled = false)) },
                        label = { Text(strings.female) },
                        modifier = Modifier.testTag("select_female_chip"),
                    )
                }

                presets.forEachIndexed { idx, (label, preset) ->
                    Surface(
                        color = GunmetalElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, TacticalBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { vm.updateAppearance(preset) }
                            .testTag("preset_card_$idx"),
                    ) {
                        Text(
                            text = label,
                            modifier = Modifier.padding(14.dp),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                Text(strings.tabEmotes, style = MaterialTheme.typography.labelLarge, color = SovereignGold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Idle", "Win", "Loss", "Aim").forEachIndexed { idx, label ->
                        FilterChip(
                            selected = previewAnim == idx,
                            onClick = { previewAnim = idx },
                            label = { Text(label) },
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))
                Button(
                    onClick = onOpenCustomize,
                    colors = ButtonDefaults.buttonColors(containerColor = SovereignGold, contentColor = ObsidianBg),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("open_customize_from_select"),
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.customize, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun CharacterCustomizationScreen(
    vm: NegmViewModel,
    strings: AppStrings,
    onBack: () -> Unit,
) {
    val profile by vm.profileState.collectAsStateWithLifecycle()
    val app = profile.appearance
    var tabIndex by remember { mutableIntStateOf(0) }
    var zoom by remember { mutableFloatStateOf(2.6f) }

    LaunchedEffect(tabIndex, zoom) {
        vm.setShowcaseMode(if (tabIndex == 3) AnimState.VICTORY else AnimState.IDLE)
        vm.renderer.showcaseZoom = if (tabIndex == 0) 1.75f else zoom
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1.05f)
                    .fillMaxHeight(),
            ) {
                BattleGlViewport(
                    renderer = vm.renderer,
                    enableShowcaseOrbit = true,
                    modifier = Modifier.fillMaxSize(),
                )
                TopHeaderBar(title = strings.customize, onBack = onBack, strings = strings)
            }

            Column(
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxHeight()
                    .background(GunmetalSurface),
            ) {
                TabRow(selectedTabIndex = tabIndex, containerColor = GunmetalElevated) {
                    listOf(strings.tabFaceHair, strings.tabClothing, strings.tabGear, strings.tabEmotes).forEachIndexed { idx, title ->
                        Tab(
                            selected = tabIndex == idx,
                            onClick = { tabIndex = idx },
                            text = { Text(title, maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("custom_tab_$idx"),
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    when (tabIndex) {
                        0 -> {
                            ColorSwatchRow(strings.skinTone, CharacterPalettes.skinTones, app.skinToneIndex) {
                                vm.updateAppearance(app.copy(skinToneIndex = it))
                            }
                            IndexSelectorRow(strings.hairStyle, 0..4, app.hairStyle) {
                                vm.updateAppearance(app.copy(hairStyle = it))
                            }
                            ColorSwatchRow(strings.hairColor, CharacterPalettes.hairColors, app.hairColorIndex) {
                                vm.updateAppearance(app.copy(hairColorIndex = it))
                            }
                            IndexSelectorRow(strings.beard, 0..3, app.beardStyle) {
                                vm.updateAppearance(app.copy(beardStyle = it))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(strings.mustache, style = MaterialTheme.typography.bodyLarge)
                                Switch(
                                    checked = app.mustacheEnabled,
                                    onCheckedChange = { vm.updateAppearance(app.copy(mustacheEnabled = it)) },
                                )
                            }
                        }
                        1 -> {
                            IndexSelectorRow(strings.shirt, 0..1, app.shirtStyle) {
                                vm.updateAppearance(app.copy(shirtStyle = it))
                            }
                            ColorSwatchRow(strings.shirt, CharacterPalettes.clothColors, app.shirtColorIndex) {
                                vm.updateAppearance(app.copy(shirtColorIndex = it))
                            }
                            IndexSelectorRow(strings.jacket, 0..2, app.jacketStyle) {
                                vm.updateAppearance(app.copy(jacketStyle = it))
                            }
                            ColorSwatchRow(strings.jacket, CharacterPalettes.clothColors, app.jacketColorIndex) {
                                vm.updateAppearance(app.copy(jacketColorIndex = it))
                            }
                            ColorSwatchRow(strings.pants, CharacterPalettes.clothColors, app.pantsColorIndex) {
                                vm.updateAppearance(app.copy(pantsColorIndex = it))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(strings.gloves, style = MaterialTheme.typography.bodyLarge)
                                Switch(
                                    checked = app.glovesEnabled,
                                    onCheckedChange = { vm.updateAppearance(app.copy(glovesEnabled = it)) },
                                )
                            }
                        }
                        2 -> {
                            IndexSelectorRow(strings.helmet, 0..3, app.helmetLevel) {
                                vm.updateAppearance(app.copy(helmetLevel = it))
                            }
                            IndexSelectorRow(strings.vest, 0..3, app.vestLevel) {
                                vm.updateAppearance(app.copy(vestLevel = it))
                            }
                            IndexSelectorRow(strings.backpack, 0..3, app.backpackLevel) {
                                vm.updateAppearance(app.copy(backpackLevel = it))
                            }
                            IndexSelectorRow(strings.mask, 0..3, app.maskStyle) {
                                vm.updateAppearance(app.copy(maskStyle = it))
                            }
                            IndexSelectorRow(strings.glasses, 0..3, app.glassesStyle) {
                                vm.updateAppearance(app.copy(glassesStyle = it))
                            }
                        }
                        3 -> {
                            IndexSelectorRow(strings.stance, 0..2, app.idleStance) {
                                vm.updateAppearance(app.copy(idleStance = it))
                                vm.setShowcaseMode(AnimState.IDLE)
                            }
                            IndexSelectorRow(strings.victoryPose, 0..2, app.victoryPose) {
                                vm.updateAppearance(app.copy(victoryPose = it))
                                vm.setShowcaseMode(AnimState.VICTORY)
                            }
                            IndexSelectorRow(strings.defeatPose, 0..1, app.defeatPose) {
                                vm.updateAppearance(app.copy(defeatPose = it))
                                vm.setShowcaseMode(AnimState.DEFEAT)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InventoryScreen(
    vm: NegmViewModel,
    strings: AppStrings,
    onBack: () -> Unit,
) {
    val profile by vm.profileState.collectAsStateWithLifecycle()
    val matches by vm.recentMatches.collectAsStateWithLifecycle()
    val loadout = profile.loadout
    val lang = profile.settings.language

    LaunchedEffect(Unit) {
        vm.setShowcaseMode(AnimState.IDLE)
        vm.renderer.showcaseZoom = 2.65f
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        TopHeaderBar(title = strings.inventory, onBack = onBack, strings = strings)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = GunmetalSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, TacticalBorder),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        StatBadge(strings.matchesPlayed, "${matches.size}")
                        StatBadge(strings.totalWins, "${matches.count { it.victory }}")
                        StatBadge(strings.totalKills, "${matches.sumOf { it.kills }}")
                    }
                }
            }

            item {
                Text(strings.attachments, style = MaterialTheme.typography.titleMedium, color = SovereignGold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AttachmentType.entries.forEach { att ->
                        FilterChip(
                            selected = loadout.primaryAttachment == att,
                            onClick = { vm.updateLoadout(loadout.copy(primaryAttachment = att)) },
                            label = { Text(att.name.replace("_", " "), style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
            }

            items(WeaponArsenal.all.filter { it.category != WeaponCategory.MELEE }) { spec ->
                val isPrimary = loadout.primaryWeaponId == spec.id
                val isSecondary = loadout.secondaryWeaponId == spec.id
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isPrimary) GunmetalElevated else GunmetalSurface,
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (isPrimary) SovereignGold else if (isSecondary) TacticalCyan else TacticalBorder,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (lang == AppLanguage.AR) spec.nameAr else spec.nameEn,
                                style = MaterialTheme.typography.titleMedium,
                                color = SovereignGold,
                            )
                            Text(
                                text = "DMG ${spec.damage.toInt()} • MAG ${spec.magSize} • RNG ${spec.rangeMeters.toInt()}m",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { vm.updateLoadout(loadout.copy(primaryWeaponId = spec.id)) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isPrimary) SovereignGold else GunmetalElevated,
                                    contentColor = if (isPrimary) ObsidianBg else MaterialTheme.colorScheme.onSurface,
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("equip_primary_${spec.id}"),
                            ) {
                                Text("1")
                            }
                            Button(
                                onClick = { vm.updateLoadout(loadout.copy(secondaryWeaponId = spec.id)) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSecondary) TacticalCyan else GunmetalElevated,
                                    contentColor = if (isSecondary) ObsidianBg else MaterialTheme.colorScheme.onSurface,
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("equip_secondary_${spec.id}"),
                            ) {
                                Text("2")
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
fun TopHeaderBar(
    title: String,
    onBack: () -> Unit,
    strings: AppStrings,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(GunmetalSurface.copy(alpha = 0.88f))
                .border(1.dp, TacticalBorder, RoundedCornerShape(10.dp))
                .testTag("back_button"),
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back, tint = SovereignGold)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = SovereignGold,
        )
    }
}

@Composable
private fun ColorSwatchRow(
    label: String,
    colors: List<Int>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = SovereignGold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            colors.forEachIndexed { idx, argb ->
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(
                            width = if (idx == selectedIndex) 3.dp else 1.dp,
                            color = if (idx == selectedIndex) SovereignGold else TacticalBorder,
                            shape = CircleShape,
                        )
                        .clickable { onSelect(idx) },
                )
            }
        }
    }
}

@Composable
private fun IndexSelectorRow(
    label: String,
    range: IntRange,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (i in range) {
                FilterChip(
                    selected = selected == i,
                    onClick = { onSelect(i) },
                    label = { Text(if (i == 0) "Off" else "#$i") },
                )
            }
        }
    }
}

@Composable
private fun StatBadge(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = SovereignGold, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
