package com.example.data

import androidx.compose.ui.graphics.Color

enum class SkillCategory(val label: String) {
    OFFENSIVE("Ofensiva"),
    DEFENSIVE("Defensiva"),
    EVOLUTION_MOD("Modificador"),
    ASCENDED("Evolução Ascendida")
}

enum class Rarity(val label: String, val accentColor: Color) {
    COMMON("Comum", Color(0xFF7FA6C9)),
    RARE("Rara", Color(0xFF22E59B)),
    EPIC("Épica", Color(0xFFF5A623)),
    ASCENDED("Ascendida", Color(0xFFFF4D5A))
}

data class HeroDef(
    val id: String,
    val name: String,
    val title: String,
    val passiveDescription: String,
    val baseHp: Float,
    val baseDamage: Float,
    val baseSpeed: Float,
    val baseCritChance: Float,
    val unlockGold: Int,
    val unlockShards: Int,
    val bodyColor: FloatArray,
    val veinColor: FloatArray,
    val accentHex: Long
)

data class WeaponDef(
    val id: String,
    val name: String,
    val style: String,
    val description: String,
    val damageMultiplier: Float,
    val attackCooldown: Float,
    val range: Float,
    val projectileCount: Int,
    val unlockGold: Int,
    val bladeColor: FloatArray,
    val accentHex: Long
)

data class SkillDef(
    val id: String,
    val name: String,
    val description: String,
    val category: SkillCategory,
    val rarity: Rarity,
    val maxLevel: Int = 5,
    val accentHex: Long,
    val synergyBaseSkillId: String? = null,
    val synergyModifierId: String? = null,
    val evolvesIntoId: String? = null
)

data class RelicDef(
    val id: String,
    val name: String,
    val effectText: String,
    val unlockShards: Int,
    val accentHex: Long
)

data class BiomeDef(
    val id: Int,
    val name: String,
    val subtitle: String,
    val bossName: String,
    val bossTitle: String,
    val totalWaves: Int,
    val enemyHpMultiplier: Float,
    val enemyDamageMultiplier: Float,
    val rewardMultiplier: Float,
    val groundColorA: FloatArray,
    val groundColorB: FloatArray,
    val cliffColor: FloatArray,
    val propColorA: FloatArray,
    val propColorB: FloatArray,
    val fogColor: FloatArray,
    val enemyTint: FloatArray,
    val bossTint: FloatArray,
    val accentHex: Long
)

data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val rewardGold: Int,
    val rewardShards: Int,
    val progressProvider: (UserProfile) -> Pair<Int, Int>
)

object GameCatalog {

    val heroes: List<HeroDef> = listOf(
        HeroDef(
            id = "vex",
            name = "Vex",
            title = "Simbionte Rúnico",
            passiveDescription = "Lâmina caudal espectral ataca inimigos próximos e +10% de roubo de impacto.",
            baseHp = 1240f,
            baseDamage = 48f,
            baseSpeed = 5.6f,
            baseCritChance = 0.14f,
            unlockGold = 0,
            unlockShards = 0,
            bodyColor = floatArrayOf(0.11f, 0.12f, 0.15f),
            veinColor = floatArrayOf(0.90f, 0.96f, 1.0f),
            accentHex = 0xFF22E59B
        ),
        HeroDef(
            id = "kael",
            name = "Kael",
            title = "Lâmina de Jade",
            passiveDescription = "+18% velocidade de ataque e golpes críticos liberam estilhaços giratórios.",
            baseHp = 1080f,
            baseDamage = 56f,
            baseSpeed = 6.2f,
            baseCritChance = 0.22f,
            unlockGold = 650,
            unlockShards = 15,
            bodyColor = floatArrayOf(0.10f, 0.24f, 0.22f),
            veinColor = floatArrayOf(0.18f, 0.96f, 0.65f),
            accentHex = 0xFF39F2AE
        ),
        HeroDef(
            id = "nyx",
            name = "Nyx",
            title = "Tece-Raios do Vazio",
            passiveDescription = "+22% alcance de habilidades e raios saltam para +2 alvos adicionais.",
            baseHp = 980f,
            baseDamage = 62f,
            baseSpeed = 5.9f,
            baseCritChance = 0.18f,
            unlockGold = 1200,
            unlockShards = 30,
            bodyColor = floatArrayOf(0.19f, 0.12f, 0.30f),
            veinColor = floatArrayOf(0.72f, 0.50f, 1.0f),
            accentHex = 0xFFA678FF
        ),
        HeroDef(
            id = "drak",
            name = "Drak",
            title = "Titã de Obsidiana",
            passiveDescription = "+35% Vida Máxima e emite uma onda sísmica automática ao receber dano.",
            baseHp = 1680f,
            baseDamage = 52f,
            baseSpeed = 5.0f,
            baseCritChance = 0.12f,
            unlockGold = 1900,
            unlockShards = 50,
            bodyColor = floatArrayOf(0.22f, 0.13f, 0.12f),
            veinColor = floatArrayOf(1.0f, 0.45f, 0.18f),
            accentHex = 0xFFFF6D3B
        )
    )

    val weapons: List<WeaponDef> = listOf(
        WeaponDef(
            id = "jade_axe",
            name = "Machado de Jade",
            style = "Corte Pesado + Arco",
            description = "Golpes amplos que atravessam inimigos à frente com lâmina rúnica esmeralda.",
            damageMultiplier = 1.15f,
            attackCooldown = 0.78f,
            range = 4.2f,
            projectileCount = 1,
            unlockGold = 0,
            bladeColor = floatArrayOf(0.14f, 0.90f, 0.62f),
            accentHex = 0xFF22E59B
        ),
        WeaponDef(
            id = "shadow_dagger",
            name = "Adaga Sombria",
            style = "Disparo Rápido",
            description = "Arremessa adagas sombrias velozes em rajada contra os alvos mais próximos.",
            damageMultiplier = 0.85f,
            attackCooldown = 0.44f,
            range = 7.5f,
            projectileCount = 2,
            unlockGold = 350,
            bladeColor = floatArrayOf(0.68f, 0.44f, 1.0f),
            accentHex = 0xFF9B6BFF
        ),
        WeaponDef(
            id = "rift_staff",
            name = "Cajado de Fenda",
            style = "Orbes Perseguidores",
            description = "Conjura orbes arcanos que perseguem alvos e explodem ao impactar.",
            damageMultiplier = 1.05f,
            attackCooldown = 0.72f,
            range = 8.5f,
            projectileCount = 2,
            unlockGold = 600,
            bladeColor = floatArrayOf(0.25f, 0.80f, 1.0f),
            accentHex = 0xFF3FD2FF
        ),
        WeaponDef(
            id = "seismic_hammer",
            name = "Martelo Sísmico",
            style = "Impacto em Área",
            description = "Marteladas pesadas que criam fissuras explosivas e empurram hordas.",
            damageMultiplier = 1.45f,
            attackCooldown = 1.05f,
            range = 4.8f,
            projectileCount = 1,
            unlockGold = 900,
            bladeColor = floatArrayOf(0.98f, 0.62f, 0.16f),
            accentHex = 0xFFF5A623
        ),
        WeaponDef(
            id = "spectral_bow",
            name = "Arco Espectral",
            style = "Perfuração Longa",
            description = "Flechas espectrais perfurantes de longo alcance com alto bônus crítico.",
            damageMultiplier = 1.12f,
            attackCooldown = 0.62f,
            range = 10.0f,
            projectileCount = 2,
            unlockGold = 1250,
            bladeColor = floatArrayOf(0.32f, 0.96f, 0.76f),
            accentHex = 0xFF52F5C2
        ),
        WeaponDef(
            id = "twin_fangs",
            name = "Presas Gêmeas",
            style = "Fúria Dupla",
            description = "Rajada ultrarrápida em leque que tritura inimigos em curta e média distância.",
            damageMultiplier = 0.92f,
            attackCooldown = 0.40f,
            range = 6.2f,
            projectileCount = 3,
            unlockGold = 1600,
            bladeColor = floatArrayOf(1.0f, 0.30f, 0.38f),
            accentHex = 0xFFFF4D5A
        )
    )

    val skills: List<SkillDef> = listOf(
        // Offensive (6)
        SkillDef(
            id = "runic_orbs",
            name = "Orbes Rúnicos",
            description = "Dispara projéteis mágicos teleguiados que perseguem inimigos próximos.",
            category = SkillCategory.OFFENSIVE,
            rarity = Rarity.COMMON,
            accentHex = 0xFF3FD2FF,
            evolvesIntoId = "evo_abyss_storm"
        ),
        SkillDef(
            id = "seismic_slam",
            name = "Impacto Sísmico",
            description = "Libera golpes em área ao redor do herói com alto dano e recuo.",
            category = SkillCategory.OFFENSIVE,
            rarity = Rarity.COMMON,
            accentHex = 0xFFF5A623,
            evolvesIntoId = "evo_runic_cataclysm"
        ),
        SkillDef(
            id = "shadow_nova",
            name = "Nova Sombria",
            description = "Detona explosões rúnicas sobre grupos densos de inimigos.",
            category = SkillCategory.OFFENSIVE,
            rarity = Rarity.RARE,
            accentHex = 0xFFFF5E7E,
            evolvesIntoId = "evo_runic_cataclysm"
        ),
        SkillDef(
            id = "chain_lightning",
            name = "Relâmpago Arcano",
            description = "Invoca raios em cadeia que saltam entre vários inimigos instantaneamente.",
            category = SkillCategory.OFFENSIVE,
            rarity = Rarity.RARE,
            accentHex = 0xFF8C7BFF,
            evolvesIntoId = "evo_thunder_judgment"
        ),
        SkillDef(
            id = "orbital_blades",
            name = "Lâminas Orbitais",
            description = "Lâminas giratórias de jade orbitam o herói cortando quem se aproxima.",
            category = SkillCategory.OFFENSIVE,
            rarity = Rarity.RARE,
            accentHex = 0xFF22E59B,
            evolvesIntoId = "evo_jade_vortex"
        ),
        SkillDef(
            id = "rift_wave",
            name = "Corte de Fenda",
            description = "Projeta ondas de energia cortantes que atravessam fileiras inteiras.",
            category = SkillCategory.OFFENSIVE,
            rarity = Rarity.EPIC,
            accentHex = 0xFF2EE8D6,
            evolvesIntoId = "evo_dimensional_cleave"
        ),

        // Defensive (5)
        SkillDef(
            id = "runic_aegis",
            name = "Égide Rúnica",
            description = "Gera escudos temporários periódicos que absorvem golpes pesados.",
            category = SkillCategory.DEFENSIVE,
            rarity = Rarity.COMMON,
            accentHex = 0xFF4CC9F0,
            evolvesIntoId = "evo_astral_fortress"
        ),
        SkillDef(
            id = "vital_siphon",
            name = "Sifão Vital",
            description = "Regenera vida continuamente e recupera HP extra ao abater inimigos.",
            category = SkillCategory.DEFENSIVE,
            rarity = Rarity.COMMON,
            accentHex = 0xFF3BE35F
        ),
        SkillDef(
            id = "obsidian_shell",
            name = "Carapaça de Obsidiana",
            description = "Reduz dano recebido e reflete parte do impacto contra atacantes.",
            category = SkillCategory.DEFENSIVE,
            rarity = Rarity.RARE,
            accentHex = 0xFF94A3B8
        ),
        SkillDef(
            id = "repulsor_field",
            name = "Campo de Proteção",
            description = "Aura constante que desacelera, empurra e causa dano contínuo a hordas.",
            category = SkillCategory.DEFENSIVE,
            rarity = Rarity.RARE,
            accentHex = 0xFF5EEAD4,
            evolvesIntoId = "evo_astral_fortress"
        ),
        SkillDef(
            id = "ethereal_step",
            name = "Passo Etéreo",
            description = "Esquiva automática aprimorada com chance de anular golpes e ganhar velocidade.",
            category = SkillCategory.DEFENSIVE,
            rarity = Rarity.EPIC,
            accentHex = 0xFFC084FC
        ),

        // Evolution Modifiers (5)
        SkillDef(
            id = "mod_multishot",
            name = "Eco de Projéteis",
            description = "+1 projétil adicional em ataques e habilidades. Sinergia: Corte de Fenda.",
            category = SkillCategory.EVOLUTION_MOD,
            rarity = Rarity.EPIC,
            accentHex = 0xFFFFB703
        ),
        SkillDef(
            id = "mod_reach",
            name = "Expansão Rúnica",
            description = "+22% alcance e tamanho de explosões e lâminas. Sinergia: Lâminas Orbitais.",
            category = SkillCategory.EVOLUTION_MOD,
            rarity = Rarity.COMMON,
            accentHex = 0xFF38BDF8
        ),
        SkillDef(
            id = "mod_haste",
            name = "Frenesi Sombrio",
            description = "+18% velocidade de ataque e menor recarga. Sinergia: Orbes Rúnicos.",
            category = SkillCategory.EVOLUTION_MOD,
            rarity = Rarity.RARE,
            accentHex = 0xFF34D399
        ),
        SkillDef(
            id = "mod_crit",
            name = "Lâmina Letal",
            description = "+12% chance crítica e +35% dano crítico. Sinergia: Relâmpago Arcano.",
            category = SkillCategory.EVOLUTION_MOD,
            rarity = Rarity.RARE,
            accentHex = 0xFFFF4D5A
        ),
        SkillDef(
            id = "mod_volatile",
            name = "Núcleo Instável",
            description = "Inimigos abatidos explodem e +20% dano em área. Sinergia: Nova / Sísmico.",
            category = SkillCategory.EVOLUTION_MOD,
            rarity = Rarity.EPIC,
            accentHex = 0xFFFF7A00
        ),

        // Ascended Evolutions (6)
        SkillDef(
            id = "evo_abyss_storm",
            name = "Tempestade do Abismo",
            description = "EVOLUÇÃO: Rajada contínua de orbes perfurantes que ricocheteiam entre alvos.",
            category = SkillCategory.ASCENDED,
            rarity = Rarity.ASCENDED,
            maxLevel = 1,
            accentHex = 0xFF00F5D4,
            synergyBaseSkillId = "runic_orbs",
            synergyModifierId = "mod_haste"
        ),
        SkillDef(
            id = "evo_jade_vortex",
            name = "Vórtice de Jade Eterno",
            description = "EVOLUÇÃO: Anel permanente de 6 lâminas gigantes em alta rotação que trituram hordas.",
            category = SkillCategory.ASCENDED,
            rarity = Rarity.ASCENDED,
            maxLevel = 1,
            accentHex = 0xFF22E59B,
            synergyBaseSkillId = "orbital_blades",
            synergyModifierId = "mod_reach"
        ),
        SkillDef(
            id = "evo_thunder_judgment",
            name = "Juízo Trovejante",
            description = "EVOLUÇÃO: Tempestade de raios críticos garantidos que atingem até 9 inimigos.",
            category = SkillCategory.ASCENDED,
            rarity = Rarity.ASCENDED,
            maxLevel = 1,
            accentHex = 0xFFB388FF,
            synergyBaseSkillId = "chain_lightning",
            synergyModifierId = "mod_crit"
        ),
        SkillDef(
            id = "evo_runic_cataclysm",
            name = "Cataclisma Rúnico",
            description = "EVOLUÇÃO: Explosões em cadeia gigantescas com ondas de choque duplas.",
            category = SkillCategory.ASCENDED,
            rarity = Rarity.ASCENDED,
            maxLevel = 1,
            accentHex = 0xFFFF5A1F,
            synergyBaseSkillId = "shadow_nova",
            synergyModifierId = "mod_volatile"
        ),
        SkillDef(
            id = "evo_dimensional_cleave",
            name = "Fenda Dimensional",
            description = "EVOLUÇÃO: Dispara ondas cortantes em 360° que atravessam toda a arena.",
            category = SkillCategory.ASCENDED,
            rarity = Rarity.ASCENDED,
            maxLevel = 1,
            accentHex = 0xFF00E5FF,
            synergyBaseSkillId = "rift_wave",
            synergyModifierId = "mod_multishot"
        ),
        SkillDef(
            id = "evo_astral_fortress",
            name = "Fortaleza Astral",
            description = "EVOLUÇÃO: Escudo recarregável massivo + pulso repulsor contínuo com dano astral.",
            category = SkillCategory.ASCENDED,
            rarity = Rarity.ASCENDED,
            maxLevel = 1,
            accentHex = 0xFFFFD166,
            synergyBaseSkillId = "repulsor_field",
            synergyModifierId = "runic_aegis"
        )
    )

    val relics: List<RelicDef> = listOf(
        RelicDef("blood_chalice", "Cálice Carmesim", "Recupera 4% de vida ao subir de nível e +8% dano.", 8, 0xFFFF4D5A),
        RelicDef("jade_idol", "Ídolo de Jade", "+15% XP recebida de todas as fontes.", 10, 0xFF22E59B),
        RelicDef("storm_core", "Núcleo da Tormenta", "A cada 6s dispara um raio extra gratuito.", 14, 0xFF9B6BFF),
        RelicDef("titan_heart", "Coração do Titã", "+220 de Vida Máxima e +5% redução de dano.", 18, 0xFFF5A623),
        RelicDef("golden_scarab", "Escaravelho Dourado", "+25% Ouro Rúnico coletado em partidas.", 12, 0xFFFFD166),
        RelicDef("void_hourglass", "Ampulheta do Vazio", "-10% tempo de recarga em todas as habilidades.", 22, 0xFF3FD2FF),
        RelicDef("frost_signet", "Sinete Glacial", "Ataques aplicam lentidão de 20% por 1.5s.", 20, 0xFF7DD3FC),
        RelicDef("phoenix_feather", "Pena da Fenda", "Revive uma vez por partida com 45% da vida e explosão!", 35, 0xFFFF7A00)
    )

    val biomes: List<BiomeDef> = listOf(
        BiomeDef(
            id = 1,
            name = "Deserto Devastado",
            subtitle = "Cânions de terracota sob a primeira fenda rúnica",
            bossName = "Colosso das Dunas",
            bossTitle = "Guardião de Arenito",
            totalWaves = 5,
            enemyHpMultiplier = 1.0f,
            enemyDamageMultiplier = 1.0f,
            rewardMultiplier = 1.0f,
            groundColorA = floatArrayOf(0.76f, 0.39f, 0.21f),
            groundColorB = floatArrayOf(0.68f, 0.33f, 0.17f),
            cliffColor = floatArrayOf(0.58f, 0.24f, 0.14f),
            propColorA = floatArrayOf(0.10f, 0.65f, 0.42f),
            propColorB = floatArrayOf(0.72f, 0.56f, 0.42f),
            fogColor = floatArrayOf(0.42f, 0.20f, 0.12f),
            enemyTint = floatArrayOf(0.86f, 0.34f, 0.22f),
            bossTint = floatArrayOf(0.95f, 0.52f, 0.16f),
            accentHex = 0xFFE07A3C
        ),
        BiomeDef(
            id = 2,
            name = "Floresta Sombria",
            subtitle = "Bosques corrompidos por esporos esmeralda",
            bossName = "Ancião Corrompido",
            bossTitle = "Senhor das Raízes",
            totalWaves = 6,
            enemyHpMultiplier = 1.38f,
            enemyDamageMultiplier = 1.25f,
            rewardMultiplier = 1.35f,
            groundColorA = floatArrayOf(0.15f, 0.28f, 0.21f),
            groundColorB = floatArrayOf(0.11f, 0.22f, 0.16f),
            cliffColor = floatArrayOf(0.10f, 0.16f, 0.14f),
            propColorA = floatArrayOf(0.08f, 0.48f, 0.32f),
            propColorB = floatArrayOf(0.32f, 0.24f, 0.18f),
            fogColor = floatArrayOf(0.07f, 0.15f, 0.12f),
            enemyTint = floatArrayOf(0.28f, 0.85f, 0.46f),
            bossTint = floatArrayOf(0.16f, 0.92f, 0.58f),
            accentHex = 0xFF22E59B
        ),
        BiomeDef(
            id = 3,
            name = "Ruínas Antigas",
            subtitle = "Muralhas esquecidas e obeliscos arcanos",
            bossName = "Guardião do Obelisco",
            bossTitle = "Sentinela Eterna",
            totalWaves = 6,
            enemyHpMultiplier = 1.85f,
            enemyDamageMultiplier = 1.50f,
            rewardMultiplier = 1.75f,
            groundColorA = floatArrayOf(0.24f, 0.29f, 0.38f),
            groundColorB = floatArrayOf(0.19f, 0.23f, 0.31f),
            cliffColor = floatArrayOf(0.16f, 0.19f, 0.27f),
            propColorA = floatArrayOf(0.24f, 0.78f, 0.92f),
            propColorB = floatArrayOf(0.45f, 0.49f, 0.58f),
            fogColor = floatArrayOf(0.11f, 0.14f, 0.22f),
            enemyTint = floatArrayOf(0.55f, 0.46f, 0.96f),
            bossTint = floatArrayOf(0.26f, 0.84f, 1.0f),
            accentHex = 0xFF56CCF2
        ),
        BiomeDef(
            id = 4,
            name = "Território Vulcânico",
            subtitle = "Basalto negro cortado por rios de magma",
            bossName = "Titã de Magma",
            bossTitle = "Fúria de Obsidiana",
            totalWaves = 7,
            enemyHpMultiplier = 2.45f,
            enemyDamageMultiplier = 1.85f,
            rewardMultiplier = 2.25f,
            groundColorA = floatArrayOf(0.20f, 0.14f, 0.16f),
            groundColorB = floatArrayOf(0.14f, 0.10f, 0.12f),
            cliffColor = floatArrayOf(0.12f, 0.08f, 0.09f),
            propColorA = floatArrayOf(0.98f, 0.34f, 0.12f),
            propColorB = floatArrayOf(0.26f, 0.19f, 0.20f),
            fogColor = floatArrayOf(0.18f, 0.07f, 0.06f),
            enemyTint = floatArrayOf(1.0f, 0.38f, 0.18f),
            bossTint = floatArrayOf(1.0f, 0.24f, 0.10f),
            accentHex = 0xFFFF5A1F
        ),
        BiomeDef(
            id = 5,
            name = "Montanhas Congeladas",
            subtitle = "Picos glaciais onde o tempo se estilhaça",
            bossName = "Soberano Glacial",
            bossTitle = "Lorde do Zero Absoluto",
            totalWaves = 7,
            enemyHpMultiplier = 3.20f,
            enemyDamageMultiplier = 2.20f,
            rewardMultiplier = 2.90f,
            groundColorA = floatArrayOf(0.56f, 0.72f, 0.82f),
            groundColorB = floatArrayOf(0.46f, 0.62f, 0.74f),
            cliffColor = floatArrayOf(0.26f, 0.38f, 0.50f),
            propColorA = floatArrayOf(0.32f, 0.90f, 1.0f),
            propColorB = floatArrayOf(0.76f, 0.88f, 0.95f),
            fogColor = floatArrayOf(0.22f, 0.34f, 0.46f),
            enemyTint = floatArrayOf(0.30f, 0.76f, 1.0f),
            bossTint = floatArrayOf(0.68f, 0.96f, 1.0f),
            accentHex = 0xFF7DD3FC
        )
    )

    val achievements: List<AchievementDef> = listOf(
        AchievementDef("first_blood", "Primeiro Sangue", "Derrote 25 inimigos no total.", 150, 5) { p ->
            p.totalKills.toInt().coerceAtMost(25) to 25
        },
        AchievementDef("horde_breaker", "Quebra-Hordas", "Derrote 200 inimigos no total.", 400, 12) { p ->
            p.totalKills.toInt().coerceAtMost(200) to 200
        },
        AchievementDef("rift_reaper", "Ceifador da Fenda", "Derrote 800 inimigos no total.", 900, 25) { p ->
            p.totalKills.toInt().coerceAtMost(800) to 800
        },
        AchievementDef("survivor_3", "Sobrevivente Nato", "Complete 3 partidas.", 250, 8) { p ->
            p.totalRuns.toInt().coerceAtMost(3) to 3
        },
        AchievementDef("wave_master", "Senhor das Ondas", "Alcance a onda 5 em uma partida.", 350, 12) { p ->
            p.bestWave.coerceAtMost(5) to 5
        },
        AchievementDef("biome_2", "Rumo à Floresta", "Desbloqueie a Área 2 (Floresta Sombria).", 450, 15) { p ->
            (if (p.highestUnlockedBiome >= 2) 1 else 0) to 1
        },
        AchievementDef("biome_4", "Despertar do Titã", "Desbloqueie a Área 4 (Território Vulcânico).", 1000, 35) { p ->
            (if (p.highestUnlockedBiome >= 4) 1 else 0) to 1
        },
        AchievementDef("arsenal_3", "Arsenal Rúnico", "Desbloqueie 3 armas permanentes.", 500, 15) { p ->
            p.unlockedWeapons.size.coerceAtMost(3) to 3
        },
        AchievementDef("heroes_2", "Aliança Sombria", "Desbloqueie 2 heróis permanentes.", 600, 20) { p ->
            p.unlockedHeroes.size.coerceAtMost(2) to 2
        },
        AchievementDef("relic_collector", "Caçador de Relíquias", "Desbloqueie 3 relíquias permanentes.", 700, 25) { p ->
            p.unlockedRelics.size.coerceAtMost(3) to 3
        }
    )

    fun heroById(id: String): HeroDef = heroes.firstOrNull { it.id == id } ?: heroes.first()
    fun weaponById(id: String): WeaponDef = weapons.firstOrNull { it.id == id } ?: weapons.first()
    fun skillById(id: String): SkillDef? = skills.firstOrNull { it.id == id }
    fun biomeById(id: Int): BiomeDef = biomes.firstOrNull { it.id == id } ?: biomes.first()
    fun relicById(id: String): RelicDef? = relics.firstOrNull { it.id == id }
}
