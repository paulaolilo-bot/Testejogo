package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class StatUpgradeType(
    val title: String,
    val subtitle: String,
    val fieldName: String,
    val baseCostGold: Int,
    val costStepGold: Int,
    val perLevelBonusText: String
) {
    HP(
        title = "Vitalidade Rúnica",
        subtitle = "Aumenta a vida máxima inicial",
        fieldName = "hpLevel",
        baseCostGold = 120,
        costStepGold = 90,
        perLevelBonusText = "+14% Vida"
    ),
    DAMAGE(
        title = "Fúria do Abismo",
        subtitle = "Aumenta todo dano causado",
        fieldName = "damageLevel",
        baseCostGold = 150,
        costStepGold = 110,
        perLevelBonusText = "+12% Dano"
    ),
    ARMOR(
        title = "Pele de Obsidiana",
        subtitle = "Reduz dano sofrido das hordas",
        fieldName = "armorLevel",
        baseCostGold = 130,
        costStepGold = 95,
        perLevelBonusText = "+3% Redução"
    ),
    SPEED(
        title = "Passos da Fenda",
        subtitle = "Aumenta velocidade de movimento",
        fieldName = "speedLevel",
        baseCostGold = 110,
        costStepGold = 85,
        perLevelBonusText = "+4% Velocidade"
    ),
    CRIT(
        title = "Olho Sombrio",
        subtitle = "Aumenta chance e dano crítico",
        fieldName = "critLevel",
        baseCostGold = 160,
        costStepGold = 120,
        perLevelBonusText = "+3% Crítico"
    ),
    MAGNET(
        title = "Vórtice de Coleta",
        subtitle = "Aumenta o alcance de coleta de XP e ouro",
        fieldName = "magnetLevel",
        baseCostGold = 100,
        costStepGold = 80,
        perLevelBonusText = "+12% Alcance"
    );

    fun costForNextLevel(currentLevel: Int): Int =
        baseCostGold + (currentLevel.coerceIn(0, 19) * costStepGold)
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val userId: String = "",
    val displayName: String = "Caçador Rúnico",
    val gold: Long = 250L,
    val shards: Long = 10L,
    val selectedHeroId: String = "vex",
    val selectedWeaponId: String = "jade_axe",
    val selectedBiomeId: Int = 1,
    val highestUnlockedBiome: Int = 1,
    val hpLevel: Int = 0,
    val damageLevel: Int = 0,
    val armorLevel: Int = 0,
    val speedLevel: Int = 0,
    val critLevel: Int = 0,
    val magnetLevel: Int = 0,
    val unlockedHeroes: List<String> = listOf("vex"),
    val unlockedWeapons: List<String> = listOf("jade_axe"),
    val unlockedRelics: List<String> = emptyList(),
    val claimedAchievements: List<String> = emptyList(),
    val totalKills: Long = 0L,
    val totalRuns: Long = 0L,
    val bestWave: Int = 0,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statLevel(type: StatUpgradeType): Int = when (type) {
        StatUpgradeType.HP -> hpLevel
        StatUpgradeType.DAMAGE -> damageLevel
        StatUpgradeType.ARMOR -> armorLevel
        StatUpgradeType.SPEED -> speedLevel
        StatUpgradeType.CRIT -> critLevel
        StatUpgradeType.MAGNET -> magnetLevel
    }
}

@Keep
@IgnoreExtraProperties
data class RunRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val biomeId: Int = 1,
    val heroId: String = "vex",
    val weaponId: String = "jade_axe",
    val wavesCleared: Int = 0,
    val bossDefeated: Boolean = false,
    val victory: Boolean = false,
    val levelReached: Int = 1,
    val kills: Int = 0,
    val goldEarned: Int = 0,
    val shardsEarned: Int = 0,
    val durationSeconds: Int = 0,
    val evolvedSkills: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)
