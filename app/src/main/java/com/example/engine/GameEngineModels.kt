package com.example.engine

import com.example.data.Rarity
import com.example.data.SkillCategory

enum class EnemyKind {
    SWARMER,
    BRUTE,
    SPITTER,
    DASHER,
    SPLITTER,
    ELITE,
    BOSS
}

enum class PickupKind {
    XP_GEM,
    GOLD_COIN,
    HEALTH_ORB,
    RELIC_CHEST
}

enum class ArenaEventKind(val title: String) {
    RELIC_CHEST("Baú de Relíquia"),
    RUNIC_SHRINE("Altar Rúnico"),
    ELITE_RIFT("Portal de Elite")
}

data class Vec2(val x: Float, val z: Float)

data class Obstacle(
    val x: Float,
    val z: Float,
    val radius: Float,
    val height: Float,
    val style: Int // 0 = rock/boulder, 1 = tree/spire, 2 = ruin/pillar
)

class EnemyEntity(
    val id: Int,
    val kind: EnemyKind,
    var x: Float,
    var z: Float,
    var hp: Float,
    var maxHp: Float,
    var speed: Float,
    var damage: Float,
    var radius: Float,
    var xpValue: Int,
    var goldValue: Int,
    var facingAngle: Float = 0f,
    var hitFlash: Float = 0f,
    var slowTimer: Float = 0f,
    var attackTimer: Float = 1.5f,
    var animPhase: Float = 0f,
    var bossPhase: Int = 1,
    var telegraphTimer: Float = 0f,
    var telegraphX: Float = 0f,
    var telegraphZ: Float = 0f,
    var telegraphRadius: Float = 0f,
    var telegraphType: Int = 0 // 0=none, 1=slam, 2=dash, 3=barrage
)

class ProjectileEntity(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vz: Float,
    var damage: Float,
    var radius: Float,
    var life: Float,
    var pierceLeft: Int,
    var isEnemy: Boolean,
    var homing: Boolean,
    var bouncesLeft: Int,
    var colorR: Float,
    var colorG: Float,
    var colorB: Float,
    var style: Int = 0 // 0=orb, 1=blade/dagger, 2=wave, 3=enemy bolt
)

class ShockwaveEffect(
    var x: Float,
    var z: Float,
    var currentRadius: Float,
    var maxRadius: Float,
    var life: Float,
    var maxLife: Float,
    var r: Float,
    var g: Float,
    var b: Float
)

class LightningBeam(
    val x1: Float,
    val z1: Float,
    val x2: Float,
    val z2: Float,
    var life: Float,
    val maxLife: Float = 0.22f
)

class Particle3D(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var scale: Float,
    var life: Float,
    var maxLife: Float,
    var r: Float,
    var g: Float,
    var b: Float
)

class PickupEntity(
    val id: Int,
    val kind: PickupKind,
    var x: Float,
    var z: Float,
    val value: Int,
    var bobPhase: Float = 0f
)

class ArenaEventEntity(
    val id: Int,
    val kind: ArenaEventKind,
    val x: Float,
    val z: Float,
    var remainingSeconds: Float,
    val radius: Float = 1.8f,
    var resolved: Boolean = false
)

class FloatingPopup(
    val id: Int,
    var worldX: Float,
    var worldY: Float,
    var worldZ: Float,
    val text: String,
    val isCrit: Boolean,
    val isHeal: Boolean,
    val isLoot: Boolean,
    var life: Float,
    val maxLife: Float = 0.85f
)

data class UpgradeChoice(
    val skillId: String,
    val name: String,
    val description: String,
    val category: SkillCategory,
    val rarity: Rarity,
    val currentLevel: Int,
    val nextLevel: Int,
    val isEvolution: Boolean,
    val synergyHint: String?,
    val accentHex: Long
)

data class ProjectedBar(
    val id: Int,
    val screenX: Float,
    val screenY: Float,
    val hpFraction: Float,
    val hpText: String,
    val isHero: Boolean,
    val isElite: Boolean,
    val shieldFraction: Float = 0f,
    val lootBonusText: String? = null
)

data class ProjectedPopup(
    val id: Int,
    val screenX: Float,
    val screenY: Float,
    val text: String,
    val isCrit: Boolean,
    val isHeal: Boolean,
    val isLoot: Boolean,
    val alpha: Float
)

data class MinimapDot(
    val normX: Float,
    val normZ: Float,
    val kind: Int // 0=enemy, 1=boss, 2=chest/event, 3=elite
)

data class ActiveSkillSlot(
    val id: String,
    val name: String,
    val level: Int,
    val maxLevel: Int,
    val isAscended: Boolean,
    val accentHex: Long,
    val cooldownFraction: Float
)

data class RunEndSummary(
    val victory: Boolean,
    val biomeId: Int,
    val heroId: String,
    val weaponId: String,
    val wavesCleared: Int,
    val bossDefeated: Boolean,
    val levelReached: Int,
    val kills: Int,
    val goldEarned: Int,
    val shardsEarned: Int,
    val durationSeconds: Int,
    val evolvedSkills: List<String>,
    val relicsFound: List<String>
)

data class HudSnapshot(
    val runActive: Boolean = false,
    val waveStarted: Boolean = false,
    val biomeId: Int = 1,
    val biomeName: String = "Deserto Devastado",
    val waveNumber: Int = 1,
    val totalWaves: Int = 5,
    val waveRemainingSeconds: Int = 25,
    val eventRemainingSeconds: Int = 0,
    val activeEventTitle: String? = null,
    val level: Int = 1,
    val xp: Int = 0,
    val xpToNext: Int = 20,
    val heroHp: Float = 1240f,
    val heroMaxHp: Float = 1240f,
    val heroShield: Float = 0f,
    val runGold: Int = 0,
    val runShards: Int = 0,
    val kills: Int = 0,
    val bossActive: Boolean = false,
    val bossName: String = "",
    val bossPhase: Int = 1,
    val bossHp: Float = 0f,
    val bossMaxHp: Float = 1f,
    val playerNormX: Float = 0.5f,
    val playerNormZ: Float = 0.5f,
    val playerFacingRad: Float = 0f,
    val minimapDots: List<MinimapDot> = emptyList(),
    val projectedBars: List<ProjectedBar> = emptyList(),
    val projectedPopups: List<ProjectedPopup> = emptyList(),
    val equippedSlots: List<ActiveSkillSlot> = emptyList(),
    val inRunRelics: List<String> = emptyList(),
    val pendingLevelUpChoices: List<UpgradeChoice> = emptyList(),
    val bannerMessage: String? = null,
    val runSummary: RunEndSummary? = null,
    val elapsedSeconds: Int = 0
)

fun formatCompactNumber(value: Float): String {
    val v = value.coerceAtLeast(0f)
    return when {
        v >= 1_000_000f -> String.format("%.2fM", v / 1_000_000f)
        v >= 1_000f -> String.format("%.2fK", v / 1_000f)
        else -> v.toInt().toString()
    }
}
