package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backpack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.UserProfile
import com.example.engine.ActiveSkillSlot
import com.example.engine.HudSnapshot
import com.example.engine.formatCompactNumber
import com.example.ui.theme.HpBarEnemy
import com.example.ui.theme.HpBarHero
import com.example.ui.theme.HudBorderGold
import com.example.ui.theme.HudGlass
import com.example.ui.theme.ImpactCrimson
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.RunicAmber
import com.example.ui.theme.RunicAmberBright
import com.example.ui.theme.RunicEmerald
import com.example.ui.theme.ShadowViolet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.XpBarFill
import com.example.ui.theme.XpBarTrack
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun GameHudOverlay(
    hud: HudSnapshot,
    profile: UserProfile,
    hasClaimableAchievements: Boolean,
    joystickActive: Boolean,
    joystickOriginPx: Offset,
    joystickThumbPx: Offset,
    onStartWave: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenLoadout: () -> Unit,
    onOpenEvents: () -> Unit,
    onOpenBiomes: () -> Unit
) {
    var minimapExpanded by remember { mutableStateOf(false) }
    var dockExpanded by remember { mutableStateOf(true) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        // 1. World-Projected HP Bars (Hero green bar "1.24K", Enemy red bars "310")
        for (bar in hud.projectedBars) {
            val bx = (bar.screenX * widthPx).roundToInt()
            val by = (bar.screenY * heightPx).roundToInt()
            Box(
                modifier = Modifier
                    .offset { IntOffset(bx - 42, by - 14) }
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (bar.lootBonusText != null) {
                        Text(
                            text = bar.lootBonusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = RunicAmberBright
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(if (bar.isHero) 76.dp else if (bar.isElite) 68.dp else 54.dp)
                            .height(if (bar.isHero) 14.dp else 11.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xCC121218))
                            .border(1.dp, Color(0xCC000000), RoundedCornerShape(4.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(bar.hpFraction)
                                .align(Alignment.CenterStart)
                                .background(if (bar.isHero) HpBarHero else HpBarEnemy)
                        )
                        if (bar.isHero && bar.shieldFraction > 0.01f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(bar.shieldFraction.coerceAtMost(1f))
                                    .align(Alignment.CenterStart)
                                    .background(Color(0x994CC9F0))
                            )
                        }
                        Text(
                            text = bar.hpText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = if (bar.isHero) 10.sp else 9.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = Color.White
                        )
                    }
                }
            }
        }

        // 2. World-Projected Floating Damage & Loot Popups
        for (pop in hud.projectedPopups) {
            val px = (pop.screenX * widthPx).roundToInt()
            val py = (pop.screenY * heightPx).roundToInt()
            val popColor = when {
                pop.isHeal -> RunicEmerald
                pop.isLoot -> RunicAmberBright
                pop.isCrit -> Color(0xFFFFD166)
                else -> Color.White
            }
            Text(
                text = if (pop.isCrit && !pop.text.startsWith("-")) "${pop.text}!" else pop.text,
                style = if (pop.isCrit) {
                    MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                } else {
                    MaterialTheme.typography.labelMedium
                },
                color = popColor,
                modifier = Modifier
                    .offset { IntOffset(px - 24, py - 12) }
                    .alpha(pop.alpha)
            )
        }

        // 3. Top HUD Bar (Reference Layout: Left Minimap, Center Level/XP + Timer, Right Settings + Locked Area Card)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            // TOP-LEFT: Minimap + Zoom Button
            Column(
                modifier = Modifier.align(Alignment.TopStart),
                horizontalAlignment = Alignment.End
            ) {
                MinimapPanel(
                    hud = hud,
                    expanded = minimapExpanded,
                    modifier = Modifier
                        .size(if (minimapExpanded) 172.dp else 118.dp)
                        .testTag("hud_minimap")
                )
                Spacer(Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(HudGlass)
                        .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape)
                        .clickable { minimapExpanded = !minimapExpanded }
                        .testTag("minimap_zoom_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (minimapExpanded) Icons.Rounded.Remove else Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.cd_minimap_zoom),
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // TOP-CENTER: Wave/Event Timer Ring + Level & Golden XP Bar
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Circular wave/event timer pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val timerSecs = if (hud.eventRemainingSeconds > 0) hud.eventRemainingSeconds else hud.waveRemainingSeconds
                    val timerText = if (hud.bossActive) "CHEFE!" else "Onda ${hud.waveNumber}/${hud.totalWaves} • ${timerSecs}s"
                    Surface(
                        color = Color(0xCC1A1310),
                        shape = RoundedCornerShape(99.dp),
                        border = BorderStroke(1.dp, if (hud.bossActive) ImpactCrimson else HudBorderGold)
                    ) {
                        Text(
                            text = timerText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hud.bossActive) ImpactCrimson else RunicAmberBright,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))

                // Golden-Brown XP Bar & Level Label matching reference screenshot
                Box(
                    modifier = Modifier
                        .width(136.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(XpBarTrack)
                        .border(1.5.dp, HudBorderGold, RoundedCornerShape(10.dp))
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    val xpFrac = (hud.xp.toFloat() / hud.xpToNext.coerceAtLeast(1)).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(xpFrac)
                            .height(14.dp)
                            .align(Alignment.BottomStart)
                            .clip(RoundedCornerShape(6.dp))
                            .background(XpBarFill)
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.level_label, hud.level),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = RunicAmberBright
                        )
                        Text(
                            text = "${hud.xp}/${hud.xpToNext}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Color.White
                        )
                    }
                }

                // Compact Gold & Kills strip
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HudStatChip("Ouro ${profile.gold + hud.runGold}", RunicAmberBright)
                    HudStatChip("Abates ${hud.kills}", RunicEmerald)
                }

                // Boss Multi-Phase Health Bar when Boss is active
                AnimatedVisibility(visible = hud.bossActive) {
                    BossHealthBanner(
                        bossName = hud.bossName,
                        phase = hud.bossPhase,
                        hp = hud.bossHp,
                        maxHp = hud.bossMaxHp,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }

            // TOP-RIGHT: Settings Gear + Locked Area Boss Preview Card (mirrors reference "Desbloqueia na Área 4")
            Column(
                modifier = Modifier.align(Alignment.TopEnd),
                horizontalAlignment = Alignment.End
            ) {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("settings_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(HudGlass)
                            .border(1.5.dp, Color.White.copy(alpha = 0.4f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.cd_settings),
                            tint = TextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))
                val area4Locked = profile.highestUnlockedBiome < 4
                val targetArea = if (area4Locked) 4 else (profile.highestUnlockedBiome + 1).coerceAtMost(5)
                val isStillLocked = profile.highestUnlockedBiome < targetArea

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOpenBiomes() }
                        .padding(2.dp)
                        .testTag("locked_area_preview_card")
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                1.5.dp,
                                if (isStillLocked) Color(0xAA8892A8) else RunicAmber,
                                RoundedCornerShape(12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        val saturation = if (isStillLocked) 0f else 1f
                        val cm = remember(saturation) { ColorMatrix().apply { setToSaturation(saturation) } }
                        Image(
                            painter = painterResource(id = R.drawable.img_boss_titan_1797555785595),
                            contentDescription = stringResource(R.string.cd_boss_preview),
                            contentScale = ContentScale.Crop,
                            colorFilter = ColorFilter.colorMatrix(cm),
                            modifier = Modifier.fillMaxSize()
                        )
                        if (isStillLocked) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0x77000000)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (isStillLocked) {
                            stringResource(R.string.unlocks_at_area, targetArea)
                        } else {
                            stringResource(R.string.area_unlocked, profile.highestUnlockedBiome)
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            lineHeight = 12.sp
                        ),
                        color = if (isStillLocked) Color.White else RunicAmberBright,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // CENTER BANNER (Wave start, Boss arrival, Evolution unlocked)
            AnimatedVisibility(
                visible = hud.bannerMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = if (hud.bossActive) 134.dp else 94.dp)
            ) {
                Surface(
                    color = Color(0xDD111520),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, RunicEmerald)
                ) {
                    Text(
                        text = hud.bannerMessage.orEmpty(),
                        style = MaterialTheme.typography.titleSmall,
                        color = RunicEmerald,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }

            // BOTTOM-LEFT: Collapsible Vertical Equipment & Active Skills Dock (mirrors reference screenshot!)
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(bottom = 8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                AnimatedVisibility(visible = dockExpanded) {
                    Surface(
                        color = Color(0xB8181312),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0x66D99B29))
                    ) {
                        Column(
                            modifier = Modifier.padding(5.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val totalSlots = 6
                            for (idx in 0 until totalSlots) {
                                val slot = hud.equippedSlots.getOrNull(idx)
                                SkillDockSlotView(slot = slot, onClick = onOpenLoadout)
                            }
                        }
                    }
                }
                IconButton(
                    onClick = { dockExpanded = !dockExpanded },
                    modifier = Modifier.testTag("toggle_dock_button")
                ) {
                    Icon(
                        imageVector = if (dockExpanded) {
                            Icons.AutoMirrored.Rounded.KeyboardArrowLeft
                        } else {
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight
                        },
                        contentDescription = stringResource(R.string.cd_toggle_dock),
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // BOTTOM-CENTER: Start Wave CTA (before wave 1 starts)
            if (!hud.waveStarted && hud.runActive) {
                Button(
                    onClick = onStartWave,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RunicEmerald,
                        contentColor = ObsidianDeep
                    ),
                    shape = RoundedCornerShape(99.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 30.dp)
                        .height(50.dp)
                        .testTag("start_wave_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.start_wave),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            // BOTTOM-RIGHT: Stacked Stylized Action Buttons (Events/Rewards, Shop, Loadout Backpack)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                HudActionBadgeButton(
                    icon = Icons.Rounded.EmojiEvents,
                    label = "Eventos",
                    accent = ImpactCrimson,
                    showNotificationDot = hasClaimableAchievements,
                    contentDescription = stringResource(R.string.cd_events),
                    testTag = "hud_events_button",
                    onClick = onOpenEvents
                )
                HudActionBadgeButton(
                    icon = Icons.Rounded.Storefront,
                    label = "Loja",
                    accent = RunicAmber,
                    showNotificationDot = profile.gold >= 120,
                    contentDescription = stringResource(R.string.cd_shop),
                    testTag = "hud_shop_button",
                    onClick = onOpenShop
                )
                HudActionBadgeButton(
                    icon = Icons.Rounded.Backpack,
                    label = "Mochila",
                    accent = RunicEmerald,
                    showNotificationDot = false,
                    contentDescription = stringResource(R.string.cd_loadout),
                    testTag = "hud_loadout_button",
                    onClick = onOpenLoadout
                )
            }
        }

        // 4. Translucent Virtual Joystick Visual Indicator
        if (joystickActive) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val outerRadius = 56.dp.toPx()
                val innerRadius = 24.dp.toPx()
                drawCircle(
                    color = Color.White.copy(alpha = 0.14f),
                    radius = outerRadius,
                    center = joystickOriginPx
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.48f),
                    radius = outerRadius,
                    center = joystickOriginPx,
                    style = Stroke(width = 2.dp.toPx())
                )
                drawCircle(
                    color = RunicEmerald.copy(alpha = 0.72f),
                    radius = innerRadius,
                    center = joystickThumbPx
                )
            }
        }
    }
}

@Composable
private fun MinimapPanel(
    hud: HudSnapshot,
    expanded: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Color(0xEE22171A),
        border = BorderStroke(2.dp, Color(0xFFE6ECF5))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Stylized canyon arena terrain
            drawRoundRect(
                color = when (hud.biomeId) {
                    1 -> Color(0xFFA84A32)
                    2 -> Color(0xFF1F4736)
                    3 -> Color(0xFF2D3952)
                    4 -> Color(0xFF3A1D20)
                    else -> Color(0xFF4B708A)
                },
                cornerRadius = CornerRadius(12.dp.toPx())
            )

            // Subtle tactical grid
            val step = w / 6f
            for (i in 1..5) {
                drawLine(Color.White.copy(alpha = 0.08f), Offset(step * i, 0f), Offset(step * i, h), 1f)
                drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, step * i), Offset(w, step * i), 1f)
            }

            // Locked fog-of-war territory on east rim (matches reference screenshot!)
            val fogPath = Path().apply {
                moveTo(w * 0.72f, 0f)
                lineTo(w, 0f)
                lineTo(w, h)
                lineTo(w * 0.66f, h)
                lineTo(w * 0.78f, h * 0.55f)
                close()
            }
            drawPath(fogPath, color = Color(0xDDF0F4FA))

            // Enemies, elites, events & boss markers
            for (dot in hud.minimapDots) {
                val dx = dot.normX * w * 0.82f + w * 0.05f
                val dy = dot.normZ * h * 0.88f + h * 0.06f
                when (dot.kind) {
                    1 -> { // Boss skull orange dot
                        drawCircle(Color(0xFFFF8811), radius = if (expanded) 6.5.dp.toPx() else 5.dp.toPx(), center = Offset(dx, dy))
                        drawCircle(Color.White, radius = 2.dp.toPx(), center = Offset(dx, dy))
                    }
                    2 -> { // Event / Chest gold square
                        drawRect(RunicAmberBright, topLeft = Offset(dx - 4f, dy - 4f), size = Size(8f, 8f))
                    }
                    3 -> { // Elite purple marker
                        drawCircle(ShadowViolet, radius = 4.dp.toPx(), center = Offset(dx, dy))
                    }
                    else -> {
                        drawCircle(Color(0xFFFF4D5A), radius = 2.2.dp.toPx(), center = Offset(dx, dy))
                    }
                }
            }

            // Player green directional arrow
            val px = hud.playerNormX * w * 0.82f + w * 0.05f
            val py = hud.playerNormZ * h * 0.88f + h * 0.06f
            val arrowLen = if (expanded) 8.dp.toPx() else 6.5.dp.toPx()
            val ang = hud.playerFacingRad
            val tip = Offset(px + sin(ang) * arrowLen, py + cos(ang) * arrowLen)
            val left = Offset(px + sin(ang + 2.4f) * arrowLen * 0.75f, py + cos(ang + 2.4f) * arrowLen * 0.75f)
            val right = Offset(px + sin(ang - 2.4f) * arrowLen * 0.75f, py + cos(ang - 2.4f) * arrowLen * 0.75f)
            val pPath = Path().apply {
                moveTo(tip.x, tip.y)
                lineTo(left.x, left.y)
                lineTo(right.x, right.y)
                close()
            }
            drawPath(pPath, color = RunicEmerald)
        }
    }
}

@Composable
private fun BossHealthBanner(
    bossName: String,
    phase: Int,
    hp: Float,
    maxHp: Float,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.width(210.dp),
        color = Color(0xDD1A0C10),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.5.dp, ImpactCrimson)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "$bossName • Fase $phase",
                style = MaterialTheme.typography.labelSmall,
                color = RunicAmberBright
            )
            Spacer(Modifier.height(3.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0xFF3A1219))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth((hp / maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f))
                        .background(
                            Brush.horizontalGradient(listOf(ImpactCrimson, RunicAmber))
                        )
                )
            }
            Text(
                text = "${formatCompactNumber(hp)} / ${formatCompactNumber(maxHp)}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = Color.White
            )
        }
    }
}

@Composable
private fun SkillDockSlotView(
    slot: ActiveSkillSlot?,
    onClick: () -> Unit
) {
    val accent = slot?.let { Color(it.accentHex) } ?: Color(0xFF4A4E5D)
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(38.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (slot != null) Color(0xDD1C2430) else Color(0x8814141A))
            .border(
                width = if (slot?.isAscended == true) 2.dp else 1.dp,
                color = if (slot != null) accent else Color(0x55777D8C),
                shape = RoundedCornerShape(8.dp)
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        if (slot == null) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = Color(0x99B5BCCB),
                modifier = Modifier.size(16.dp)
            )
        } else {
            val icon = when {
                slot.isAscended -> Icons.Rounded.AutoAwesome
                slot.id.contains("aegis") || slot.id.contains("shell") || slot.id.contains("repulsor") -> Icons.Rounded.Shield
                else -> Icons.Rounded.Bolt
            }
            Icon(
                imageVector = icon,
                contentDescription = slot.name,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = if (slot.isAscended) "★" else "${slot.level}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 2.dp, bottom = 1.dp)
            )
        }
    }
}

@Composable
private fun HudActionBadgeButton(
    icon: ImageVector,
    label: String,
    accent: Color,
    showNotificationDot: Boolean,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    Box(modifier = Modifier.testTag(testTag)) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(14.dp),
            color = Color(0xDD181D2B),
            border = BorderStroke(1.5.dp, accent),
            modifier = Modifier.size(54.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = accent,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = TextPrimary
                )
            }
        }
        if (showNotificationDot) {
            Box(
                modifier = Modifier
                    .size(11.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
                    .clip(CircleShape)
                    .background(ImpactCrimson)
                    .border(1.5.dp, Color.White, CircleShape)
            )
        }
    }
}

@Composable
private fun HudStatChip(text: String, color: Color) {
    Surface(
        color = Color(0xB8111520),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = color,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}
