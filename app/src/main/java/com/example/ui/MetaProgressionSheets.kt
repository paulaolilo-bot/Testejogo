package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.GameCatalog
import com.example.data.RunRecord
import com.example.data.StatUpgradeType
import com.example.data.UserProfile
import com.example.ui.theme.ImpactCrimson
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RunicAmber
import com.example.ui.theme.RunicAmberBright
import com.example.ui.theme.RunicEmerald
import com.example.ui.theme.ShadowViolet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
private fun SheetScaffold(
    title: String,
    profile: UserProfile,
    onClose: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD80A0D14))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.dp, ObsidianBorder),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(title, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                        Spacer(Modifier.height(2.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Ouro: ${profile.gold}",
                                style = MaterialTheme.typography.labelMedium,
                                color = RunicAmberBright
                            )
                            Text(
                                text = "Fragmentos: ${profile.shards}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ShadowViolet
                            )
                        }
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("close_sheet_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Fechar",
                            tint = TextPrimary
                        )
                    }
                }
                Box(modifier = Modifier.weight(1f)) {
                    content()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoadoutAndBiomesSheet(
    profile: UserProfile,
    initialTab: Int = 0,
    onSelectHero: (String) -> Unit,
    onSelectWeapon: (String) -> Unit,
    onSelectBiome: (Int) -> Unit,
    onUnlockRelic: (String) -> Unit,
    onClose: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    val tabs = listOf("Heróis", "Armas", "Biomas", "Relíquias")

    SheetScaffold(title = "Equipamentos & Biomas", profile = profile, onClose = onClose) {
        Column(modifier = Modifier.fillMaxSize()) {
            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = ObsidianCard,
                contentColor = RunicEmerald
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selectedTab == idx) RunicEmerald else TextSecondary
                            )
                        },
                        modifier = Modifier.testTag("loadout_tab_$idx")
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                when (selectedTab) {
                    0 -> {
                        items(GameCatalog.heroes) { hero ->
                            val unlocked = profile.unlockedHeroes.contains(hero.id)
                            val equipped = profile.selectedHeroId == hero.id
                            val accent = Color(hero.accentHex)
                            ProgressionItemCard(
                                title = "${hero.name} — ${hero.title}",
                                subtitle = hero.passiveDescription,
                                statsLine = "HP ${hero.baseHp.toInt()} • Dano ${hero.baseDamage.toInt()} • Vel ${hero.baseSpeed}",
                                accent = accent,
                                icon = Icons.Rounded.Person,
                                actionLabel = when {
                                    equipped -> "Equipado"
                                    unlocked -> "Equipar"
                                    else -> "${hero.unlockGold} Ouro • ${hero.unlockShards} Frag"
                                },
                                isEquipped = equipped,
                                isLocked = !unlocked,
                                onAction = { onSelectHero(hero.id) },
                                testTag = "hero_card_${hero.id}"
                            )
                        }
                    }
                    1 -> {
                        items(GameCatalog.weapons) { weapon ->
                            val unlocked = profile.unlockedWeapons.contains(weapon.id)
                            val equipped = profile.selectedWeaponId == weapon.id
                            val accent = Color(weapon.accentHex)
                            ProgressionItemCard(
                                title = "${weapon.name} (${weapon.style})",
                                subtitle = weapon.description,
                                statsLine = "Dano x${weapon.damageMultiplier} • Alcance ${weapon.range} • Proj ${weapon.projectileCount}",
                                accent = accent,
                                icon = Icons.Rounded.Bolt,
                                actionLabel = when {
                                    equipped -> "Equipada"
                                    unlocked -> "Equipar"
                                    else -> "${weapon.unlockGold} Ouro"
                                },
                                isEquipped = equipped,
                                isLocked = !unlocked,
                                onAction = { onSelectWeapon(weapon.id) },
                                testTag = "weapon_card_${weapon.id}"
                            )
                        }
                    }
                    2 -> {
                        items(GameCatalog.biomes) { biome ->
                            val unlocked = biome.id <= profile.highestUnlockedBiome
                            val selected = profile.selectedBiomeId == biome.id
                            val accent = Color(biome.accentHex)
                            ProgressionItemCard(
                                title = "Área ${biome.id}: ${biome.name}",
                                subtitle = "${biome.subtitle}\nChefe: ${biome.bossName} (${biome.totalWaves} ondas)",
                                statsLine = "Recompensas x${biome.rewardMultiplier} • Dificuldade x${biome.enemyHpMultiplier}",
                                accent = accent,
                                icon = if (unlocked) Icons.Rounded.Map else Icons.Rounded.Lock,
                                actionLabel = when {
                                    selected -> "Ativo"
                                    unlocked -> "Entrar"
                                    else -> "Bloqueado (Área ${biome.id - 1})"
                                },
                                isEquipped = selected,
                                isLocked = !unlocked,
                                onAction = { onSelectBiome(biome.id) },
                                testTag = "biome_card_${biome.id}"
                            )
                        }
                    }
                    else -> {
                        items(GameCatalog.relics) { relic ->
                            val unlocked = profile.unlockedRelics.contains(relic.id)
                            val accent = Color(relic.accentHex)
                            ProgressionItemCard(
                                title = relic.name,
                                subtitle = relic.effectText,
                                statsLine = if (unlocked) "Ativa automaticamente nas partidas" else "Desbloqueie para iniciar partidas com esta relíquia",
                                accent = accent,
                                icon = Icons.Rounded.AutoAwesome,
                                actionLabel = if (unlocked) "Desbloqueada" else "${relic.unlockShards} Fragmentos",
                                isEquipped = unlocked,
                                isLocked = !unlocked,
                                onAction = { onUnlockRelic(relic.id) },
                                testTag = "relic_card_${relic.id}"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PermanentShopSheet(
    profile: UserProfile,
    onUpgradeStat: (StatUpgradeType) -> Unit,
    onClose: () -> Unit
) {
    SheetScaffold(title = "Loja Permanente", profile = profile, onClose = onClose) {
        LazyColumn(
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Text(
                    text = "Atributos permanentes fortalecem todos os heróis em todas as partidas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            items(StatUpgradeType.entries) { stat ->
                val curLv = profile.statLevel(stat)
                val maxed = curLv >= 20
                val cost = stat.costForNextLevel(curLv)
                val canAfford = profile.gold >= cost
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, if (canAfford && !maxed) RunicAmber.copy(alpha = 0.6f) else ObsidianBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shop_stat_${stat.fieldName}")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(stat.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Nv.$curLv/20",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RunicEmerald
                                )
                            }
                            Text(stat.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Bônus por nível: ${stat.perLevelBonusText}",
                                style = MaterialTheme.typography.labelSmall,
                                color = RunicAmberBright
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Button(
                            onClick = { onUpgradeStat(stat) },
                            enabled = !maxed,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (canAfford && !maxed) RunicAmber else ObsidianBorder,
                                contentColor = ObsidianDeep
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(
                                text = if (maxed) "MÁX" else "$cost Ouro",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AchievementsAndHistorySheet(
    profile: UserProfile,
    recentRuns: List<RunRecord>,
    onClaimAchievement: (String) -> Unit,
    onClose: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    SheetScaffold(title = "Conquistas & Histórico", profile = profile, onClose = onClose) {
        Column(modifier = Modifier.fillMaxSize()) {
            PrimaryTabRow(
                selectedTabIndex = tab,
                containerColor = ObsidianCard,
                contentColor = RunicAmberBright
            ) {
                Tab(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    text = { Text("Conquistas", style = MaterialTheme.typography.labelLarge) }
                )
                Tab(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    text = { Text("Partidas (${recentRuns.size})", style = MaterialTheme.typography.labelLarge) }
                )
            }

            if (tab == 0) {
                LazyColumn(
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(GameCatalog.achievements) { ach ->
                        val (cur, target) = ach.progressProvider(profile)
                        val claimed = profile.claimedAchievements.contains(ach.id)
                        val ready = cur >= target && !claimed
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ObsidianCard,
                            border = BorderStroke(1.dp, if (ready) RunicEmerald else ObsidianBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(
                                            imageVector = if (claimed) Icons.Rounded.CheckCircle else Icons.Rounded.EmojiEvents,
                                            contentDescription = null,
                                            tint = if (claimed) RunicEmerald else RunicAmberBright,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Column {
                                            Text(ach.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                            Text(ach.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Button(
                                        onClick = { onClaimAchievement(ach.id) },
                                        enabled = ready,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (ready) RunicEmerald else ObsidianBorder,
                                            contentColor = ObsidianDeep
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("claim_ach_${ach.id}")
                                    ) {
                                        Text(
                                            text = when {
                                                claimed -> "Resgatado"
                                                ready -> "Resgatar"
                                                else -> "$cur/$target"
                                            },
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { (cur.toFloat() / target.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                    color = if (ready || claimed) RunicEmerald else RunicAmber,
                                    trackColor = ObsidianDeep,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Recompensa: +${ach.rewardGold} Ouro • +${ach.rewardShards} Fragmentos",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RunicAmberBright
                                )
                            }
                        }
                    }
                }
            } else {
                if (recentRuns.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(40.dp))
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Nenhuma partida concluída ainda.\nEnfrente a primeira horda para registrar na nuvem!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(recentRuns) { run ->
                            val biome = GameCatalog.biomeById(run.biomeId)
                            val hero = GameCatalog.heroById(run.heroId)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ObsidianCard,
                                border = BorderStroke(1.dp, if (run.victory) RunicEmerald.copy(alpha = 0.6f) else ObsidianBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${if (run.victory) "VITÓRIA" else "DERROTA"} • ${biome.name}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (run.victory) RunicEmerald else ImpactCrimson
                                        )
                                        Text(
                                            text = "${hero.name} • Onda ${run.wavesCleared} • Nv.${run.levelReached} • ${run.kills} abates",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("+${run.goldEarned} Ouro", style = MaterialTheme.typography.labelMedium, color = RunicAmberBright)
                                        Text("+${run.shardsEarned} Frag", style = MaterialTheme.typography.labelSmall, color = ShadowViolet)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressionItemCard(
    title: String,
    subtitle: String,
    statsLine: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    actionLabel: String,
    isEquipped: Boolean,
    isLocked: Boolean,
    onAction: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianCard,
        border = BorderStroke(1.5.dp, if (isEquipped) RunicEmerald else if (isLocked) ObsidianBorder else accent.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onAction() }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, accent),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Spacer(Modifier.height(4.dp))
                Text(statsLine, style = MaterialTheme.typography.labelSmall, color = accent)
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isEquipped) RunicEmerald else if (isLocked) Color(0xFF2B3144) else RunicAmber,
                modifier = Modifier.height(48.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isLocked) TextPrimary else ObsidianDeep,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
