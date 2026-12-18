package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.GameCatalog
import com.example.data.SkillCategory
import com.example.data.UserProfile
import com.example.engine.RunEndSummary
import com.example.engine.UpgradeChoice
import com.example.ui.theme.ImpactCrimson
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RunicAmber
import com.example.ui.theme.RunicAmberBright
import com.example.ui.theme.RunicEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun LevelUpOverlay(
    level: Int,
    choices: List<UpgradeChoice>,
    onSelect: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC090C12))
            .padding(horizontal = 18.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 500.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.level_up_title),
                style = MaterialTheme.typography.headlineLarge,
                color = RunicAmberBright
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Nível $level • ${stringResource(R.string.level_up_subtitle)}",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Spacer(Modifier.height(16.dp))

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                choices.forEachIndexed { idx, choice ->
                    val accent = Color(choice.accentHex)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ObsidianSurface,
                        border = BorderStroke(
                            width = if (choice.isEvolution) 2.5.dp else 1.5.dp,
                            color = if (choice.isEvolution) ImpactCrimson else accent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(choice.skillId) }
                            .testTag("level_up_choice_$idx")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(accent.copy(alpha = 0.16f), Color.Transparent)
                                    )
                                )
                                .padding(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = accent.copy(alpha = 0.20f),
                                    border = BorderStroke(1.dp, accent),
                                    modifier = Modifier.size(50.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        val icon = when (choice.category) {
                                            SkillCategory.ASCENDED -> Icons.Rounded.AutoAwesome
                                            SkillCategory.DEFENSIVE -> Icons.Rounded.Shield
                                            else -> Icons.Rounded.Bolt
                                        }
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }

                                Spacer(Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = choice.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (choice.isEvolution) RunicAmberBright else TextPrimary
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = choice.rarity.accentColor.copy(alpha = 0.22f)
                                        ) {
                                            Text(
                                                text = if (choice.isEvolution) {
                                                    "EVOLUÇÃO"
                                                } else if (choice.currentLevel == 0) {
                                                    "NOVA • Nv.1"
                                                } else {
                                                    "Nv.${choice.currentLevel} → ${choice.nextLevel}"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = choice.rarity.accentColor,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = choice.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                    if (choice.synergyHint != null) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = choice.synergyHint,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RunicEmerald
                                        )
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
fun RunSummaryOverlay(
    summary: RunEndSummary,
    cloudSaveStatus: String?,
    onPlayAgain: () -> Unit,
    onOpenShop: () -> Unit
) {
    val biome = GameCatalog.biomeById(summary.biomeId)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD90A0D13))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = ObsidianSurface,
            border = BorderStroke(
                2.dp,
                if (summary.victory) RunicEmerald else ImpactCrimson
            ),
            modifier = Modifier.widthIn(max = 460.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = if (summary.victory) Icons.Rounded.EmojiEvents else Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = if (summary.victory) RunicAmberBright else ImpactCrimson,
                    modifier = Modifier.size(46.dp)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (summary.victory) {
                        stringResource(R.string.victory_title)
                    } else {
                        stringResource(R.string.defeat_title)
                    },
                    style = MaterialTheme.typography.headlineLarge,
                    color = if (summary.victory) RunicEmerald else ImpactCrimson,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "${biome.name} • Onda ${summary.wavesCleared}/${biome.totalWaves}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                Spacer(Modifier.height(16.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianCard,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SummaryStatRow("Nível Alcançado", "Nv.${summary.levelReached}", TextPrimary)
                        SummaryStatRow("Inimigos Derrotados", "${summary.kills}", TextPrimary)
                        SummaryStatRow("Tempo Sobrevivido", "${summary.durationSeconds}s", TextPrimary)
                        HorizontalDivider(color = ObsidianBorder)
                        SummaryStatRow("Ouro Rúnico Ganho", "+${summary.goldEarned}", RunicAmberBright)
                        SummaryStatRow("Fragmentos Sombrios", "+${summary.shardsEarned}", RunicEmerald)
                        if (summary.bossDefeated && summary.biomeId < 5) {
                            SummaryStatRow("Desbloqueado!", "Área ${summary.biomeId + 1} liberada!", RunicEmerald)
                        }
                    }
                }

                if (cloudSaveStatus != null) {
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDone,
                            contentDescription = null,
                            tint = RunicEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = cloudSaveStatus,
                            style = MaterialTheme.typography.labelMedium,
                            color = RunicEmerald
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onOpenShop,
                        border = BorderStroke(1.dp, RunicAmber),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("summary_shop_button")
                    ) {
                        Icon(Icons.Rounded.Storefront, contentDescription = null, tint = RunicAmber, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.upgrade_hero), color = RunicAmber)
                    }
                    Button(
                        onClick = onPlayAgain,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RunicEmerald,
                            contentColor = ObsidianDeep
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("summary_play_again_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.play_again), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStatRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.titleSmall, color = valueColor)
    }
}

@Composable
fun SettingsDialog(
    profile: UserProfile,
    userEmail: String?,
    isGuestMode: Boolean,
    onDismiss: () -> Unit,
    onRestartRun: () -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.dp, ObsidianBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Text(
                    text = if (isGuestMode) {
                        "Modo Local (salvo neste aparelho)"
                    } else {
                        "Conta Google: ${userEmail ?: profile.displayName}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isGuestMode) RunicAmberBright else RunicEmerald
                )
                HorizontalDivider(color = ObsidianBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Efeitos Sonoros", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                    Switch(
                        checked = profile.soundEnabled,
                        onCheckedChange = onToggleSound,
                        modifier = Modifier.testTag("sound_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Vibração Tátil", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                    Switch(
                        checked = profile.hapticsEnabled,
                        onCheckedChange = onToggleHaptics,
                        modifier = Modifier.testTag("haptics_switch")
                    )
                }

                HorizontalDivider(color = ObsidianBorder)

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = RunicEmerald, contentColor = ObsidianDeep),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("resume_game_button")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.resume_game), fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onRestartRun,
                    border = BorderStroke(1.dp, RunicAmber),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("restart_run_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = RunicAmber, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.restart_run), color = RunicAmber)
                }

                OutlinedButton(
                    onClick = onSignOut,
                    border = BorderStroke(1.dp, if (isGuestMode) RunicEmerald else ImpactCrimson.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        tint = if (isGuestMode) RunicEmerald else ImpactCrimson,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isGuestMode) {
                            stringResource(R.string.switch_to_google_login)
                        } else {
                            stringResource(R.string.sign_out)
                        },
                        color = if (isGuestMode) RunicEmerald else ImpactCrimson
                    )
                }
            }
        }
    }
}
