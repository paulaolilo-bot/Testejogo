package com.example.engine

import com.example.data.BiomeDef
import com.example.data.GameCatalog
import com.example.data.HeroDef
import com.example.data.SkillCategory
import com.example.data.UserProfile
import com.example.data.WeaponDef
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class RoguelikeEngine(
    private val feedback: SoundFeedback? = null
) {
    val stateLock = Any()

    companion object {
        const val ARENA_HALF_SIZE = 24f
        const val MAX_ENEMIES = 68
    }

    // Active configuration
    var currentBiome: BiomeDef = GameCatalog.biomeById(1)
        private set
    var currentHero: HeroDef = GameCatalog.heroById("vex")
        private set
    var currentWeapon: WeaponDef = GameCatalog.weaponById("jade_axe")
        private set
    private var profileSnapshot: UserProfile = UserProfile()

    // Simulation state
    @Volatile var isPaused: Boolean = false
    var waveStarted: Boolean = false
        private set
    var runEnded: Boolean = false
        private set

    // Input (virtual joystick normalized vector)
    @Volatile var joyX: Float = 0f
    @Volatile var joyZ: Float = 0f

    // Player runtime state
    var playerX: Float = 0f
    var playerZ: Float = 0f
    var playerFacing: Float = 0f
    var playerWalkCycle: Float = 0f
    var playerAttackSwing: Float = 0f
    var playerHitFlash: Float = 0f
    var playerInvulnTimer: Float = 0f
    var playerHp: Float = 1240f
    var playerMaxHp: Float = 1240f
    var playerShield: Float = 0f
    var playerMaxShield: Float = 0f
    var tailBladeAngle: Float = 0f

    var level: Int = 1
    var xp: Int = 0
    var xpToNext: Int = 20
    var runGold: Int = 0
    var runShards: Int = 0
    var kills: Int = 0
    var elapsedTime: Float = 0f
    var waveNumber: Int = 1
    var waveTimer: Float = 26f
    var bossSpawned: Boolean = false
    var bossDefeated: Boolean = false
    var phoenixReviveAvailable: Boolean = false
    var cameraShake: Float = 0f

    // Skill & relic state
    val skillLevels = LinkedHashMap<String, Int>()
    val inRunRelics = mutableListOf<String>()
    var pendingChoices: List<UpgradeChoice> = emptyList()
        private set
    var runSummary: RunEndSummary? = null
        private set
    var bannerMessage: String? = null
    private var bannerTimer: Float = 0f

    // Cooldowns
    private var weaponCooldown = 0f
    private var orbsCooldown = 0.6f
    private var seismicCooldown = 1.6f
    private var novaCooldown = 2.0f
    private var lightningCooldown = 1.4f
    private var riftWaveCooldown = 1.8f
    private var aegisCooldown = 5.0f
    private var stormCoreRelicTimer = 6.0f
    private var repulsorTickTimer = 0.25f
    private var spawnAccumulator = 0f
    private var eventSpawnTimer = 14f
    var orbitalAngle = 0f
        private set

    // World entities
    val obstacles = mutableListOf<Obstacle>()
    val enemies = mutableListOf<EnemyEntity>()
    val projectiles = mutableListOf<ProjectileEntity>()
    val shockwaves = mutableListOf<ShockwaveEffect>()
    val lightningBeams = mutableListOf<LightningBeam>()
    val particles = mutableListOf<Particle3D>()
    val pickups = mutableListOf<PickupEntity>()
    val events = mutableListOf<ArenaEventEntity>()
    val popups = mutableListOf<FloatingPopup>()

    private var nextEntityId = 1
    private val rng = Random(System.currentTimeMillis())

    // Projected HUD lists updated by GL renderer each frame
    @Volatile var latestProjectedBars: List<ProjectedBar> = emptyList()
    @Volatile var latestProjectedPopups: List<ProjectedPopup> = emptyList()

    init {
        configureNewRun(UserProfile(), autoStartWave = false)
    }

    fun configureNewRun(profile: UserProfile, autoStartWave: Boolean) {
        synchronized(stateLock) {
            profileSnapshot = profile
            currentBiome = GameCatalog.biomeById(profile.selectedBiomeId)
            currentHero = GameCatalog.heroById(profile.selectedHeroId)
            currentWeapon = GameCatalog.weaponById(profile.selectedWeaponId)

            feedback?.soundEnabled = profile.soundEnabled
            feedback?.hapticsEnabled = profile.hapticsEnabled

            val hpMult = 1f + profile.hpLevel * 0.14f
            val titanBonus = if (profile.unlockedRelics.contains("titan_heart")) 220f else 0f
            val heroBonus = if (currentHero.id == "drak") 1.35f else 1.0f
            playerMaxHp = (currentHero.baseHp * hpMult * heroBonus) + titanBonus
            playerHp = playerMaxHp
            playerShield = 0f
            playerMaxShield = playerMaxHp * 0.30f

            playerX = -2f
            playerZ = 2f
            playerFacing = 0f
            playerWalkCycle = 0f
            playerAttackSwing = 0f
            playerHitFlash = 0f
            playerInvulnTimer = 0f

            level = 1
            xp = 0
            xpToNext = 20
            runGold = 0
            runShards = 0
            kills = 0
            elapsedTime = 0f
            waveNumber = 1
            waveTimer = 26f
            bossSpawned = false
            bossDefeated = false
            runEnded = false
            runSummary = null
            pendingChoices = emptyList()
            waveStarted = autoStartWave
            isPaused = false
            cameraShake = 0f

            skillLevels.clear()
            // Start with 1 signature skill matching the weapon/hero feel
            val starterSkill = when (currentWeapon.id) {
                "jade_axe" -> "orbital_blades"
                "shadow_dagger" -> "runic_orbs"
                "rift_staff" -> "chain_lightning"
                "seismic_hammer" -> "seismic_slam"
                "spectral_bow" -> "rift_wave"
                else -> "shadow_nova"
            }
            skillLevels[starterSkill] = 1

            inRunRelics.clear()
            inRunRelics.addAll(profile.unlockedRelics.take(4))
            phoenixReviveAvailable = inRunRelics.contains("phoenix_feather")

            weaponCooldown = 0.25f
            orbsCooldown = 0.9f
            seismicCooldown = 1.6f
            novaCooldown = 2.0f
            lightningCooldown = 1.5f
            riftWaveCooldown = 1.8f
            aegisCooldown = 4.0f
            stormCoreRelicTimer = 6.0f
            spawnAccumulator = 0f
            eventSpawnTimer = 12f

            enemies.clear()
            projectiles.clear()
            shockwaves.clear()
            lightningBeams.clear()
            particles.clear()
            pickups.clear()
            events.clear()
            popups.clear()

            generateProceduralArena(currentBiome.id)
            // Seed a few initial ambient targets around the player so the arena feels alive immediately
            spawnInitialEncounter()
            showBanner("${currentBiome.name} — Onda 1", 2.4f)
        }
    }

    fun startWaveIfIdle() {
        synchronized(stateLock) {
            if (!waveStarted && !runEnded) {
                waveStarted = true
                showBanner("Onda 1 Iniciada!", 1.8f)
            }
        }
    }

    private fun generateProceduralArena(biomeId: Int) {
        obstacles.clear()
        val seedRng = Random(System.currentTimeMillis() xor (biomeId * 7919L))
        val targetCount = 18
        var attempts = 0
        while (obstacles.size < targetCount && attempts < 140) {
            attempts++
            val ox = seedRng.nextFloat() * 40f - 20f
            val oz = seedRng.nextFloat() * 40f - 20f
            // Keep center spawn area clear
            if (hypot(ox + 2f, oz - 2f) < 6.5f) continue
            // Keep east locked-bridge corridor tidy
            if (ox > 15f && oz in -6f..6f) continue
            val radius = 1.1f + seedRng.nextFloat() * 1.1f
            if (obstacles.any { hypot(it.x - ox, it.z - oz) < it.radius + radius + 2.6f }) continue
            val style = when (biomeId) {
                1 -> if (seedRng.nextFloat() < 0.45f) 1 else 0
                2 -> if (seedRng.nextFloat() < 0.70f) 1 else 0
                3 -> if (seedRng.nextFloat() < 0.65f) 2 else 0
                4 -> if (seedRng.nextFloat() < 0.55f) 2 else 0
                else -> if (seedRng.nextFloat() < 0.60f) 1 else 2
            }
            obstacles.add(
                Obstacle(
                    x = ox,
                    z = oz,
                    radius = radius,
                    height = 1.6f + seedRng.nextFloat() * 2.1f,
                    style = style
                )
            )
        }
    }

    private fun spawnInitialEncounter() {
        for (i in 0 until 5) {
            val angle = (i * 1.25f) + 0.4f
            val dist = 7.5f + (i % 2) * 2.5f
            val ex = (playerX + cos(angle) * dist).coerceIn(-ARENA_HALF_SIZE + 2f, ARENA_HALF_SIZE - 2f)
            val ez = (playerZ + sin(angle) * dist).coerceIn(-ARENA_HALF_SIZE + 2f, ARENA_HALF_SIZE - 2f)
            spawnEnemyAt(EnemyKind.SWARMER, ex, ez)
        }
    }

    fun selectUpgrade(skillId: String) {
        synchronized(stateLock) {
            val choice = pendingChoices.firstOrNull { it.skillId == skillId } ?: return
            if (choice.isEvolution) {
                skillLevels[choice.skillId] = 1
                showBanner("EVOLUÇÃO: ${choice.name}!", 2.8f)
                spawnShockwave(playerX, playerZ, 7.5f, 0.15f, 0.95f, 0.68f)
                cameraShake = 0.45f
            } else {
                val cur = skillLevels[choice.skillId] ?: 0
                skillLevels[choice.skillId] = cur + 1
                if (choice.skillId == "runic_aegis") {
                    playerShield = (playerShield + playerMaxHp * 0.22f).coerceAtMost(playerMaxHp * 0.6f)
                }
            }
            if (inRunRelics.contains("blood_chalice")) {
                val heal = playerMaxHp * 0.04f
                playerHp = (playerHp + heal).coerceAtMost(playerMaxHp)
                addPopup(playerX, 2.2f, playerZ, "+${heal.toInt()}", isCrit = false, isHeal = true, isLoot = false)
            }
            pendingChoices = emptyList()
            feedback?.playLevelUp()
        }
    }

    fun step(rawDt: Float) {
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        synchronized(stateLock) {
            if (isPaused || runEnded || pendingChoices.isNotEmpty()) return

            // Moving joystick auto-starts wave 1 for instant flow
            val joyMag = hypot(joyX, joyZ)
            if (!waveStarted && joyMag > 0.15f) {
                waveStarted = true
            }

            if (bannerTimer > 0f) {
                bannerTimer -= dt
                if (bannerTimer <= 0f) bannerMessage = null
            }
            if (cameraShake > 0f) cameraShake = (cameraShake - dt * 1.8f).coerceAtLeast(0f)
            if (playerHitFlash > 0f) playerHitFlash = (playerHitFlash - dt * 4f).coerceAtLeast(0f)
            if (playerInvulnTimer > 0f) playerInvulnTimer = (playerInvulnTimer - dt).coerceAtLeast(0f)
            if (playerAttackSwing > 0f) playerAttackSwing = (playerAttackSwing - dt * 5f).coerceAtLeast(0f)

            updatePlayerMovement(dt, joyMag)
            if (!waveStarted) {
                // Keep idle animations breathing smoothly before wave starts
                tailBladeAngle += dt * 2.2f
                orbitalAngle += dt * 2.6f
                updateVisualEffects(dt)
                return
            }

            elapsedTime += dt
            tailBladeAngle += dt * 3.8f

            updateWavesAndSpawning(dt)
            updateArenaEvents(dt)
            updateAutoCombat(dt)
            updateEnemies(dt)
            updateProjectiles(dt)
            updatePickups(dt)
            updateVisualEffects(dt)
        }
    }

    private fun updatePlayerMovement(dt: Float, joyMag: Float) {
        val speedBonus = 1f + profileSnapshot.speedLevel * 0.04f +
            (skillLevels["ethereal_step"] ?: 0) * 0.05f
        val moveSpeed = currentHero.baseSpeed * speedBonus

        if (joyMag > 0.08f) {
            val nx = joyX / joyMag
            val nz = joyZ / joyMag
            val factor = joyMag.coerceAtMost(1f)
            var nextX = (playerX + nx * moveSpeed * factor * dt)
                .coerceIn(-ARENA_HALF_SIZE + 1.2f, ARENA_HALF_SIZE - 1.2f)
            var nextZ = (playerZ + nz * moveSpeed * factor * dt)
                .coerceIn(-ARENA_HALF_SIZE + 1.2f, ARENA_HALF_SIZE - 1.2f)

            for (obs in obstacles) {
                val dx = nextX - obs.x
                val dz = nextZ - obs.z
                val dist = hypot(dx, dz)
                val minDist = obs.radius + 0.72f
                if (dist < minDist && dist > 0.001f) {
                    val push = minDist - dist
                    nextX += (dx / dist) * push
                    nextZ += (dz / dist) * push
                }
            }
            playerX = nextX.coerceIn(-ARENA_HALF_SIZE + 1.2f, ARENA_HALF_SIZE - 1.2f)
            playerZ = nextZ.coerceIn(-ARENA_HALF_SIZE + 1.2f, ARENA_HALF_SIZE - 1.2f)
            playerFacing = atan2(nx, nz)
            playerWalkCycle += dt * 11f * factor
        }

        // Vital siphon regen
        val regenLv = skillLevels["vital_siphon"] ?: 0
        if (regenLv > 0 && playerHp < playerMaxHp) {
            playerHp = (playerHp + (6f + regenLv * 5.5f) * dt).coerceAtMost(playerMaxHp)
        }
    }

    private fun updateWavesAndSpawning(dt: Float) {
        if (!bossSpawned) {
            waveTimer -= dt
            if (waveTimer <= 0f) {
                if (waveNumber < currentBiome.totalWaves) {
                    waveNumber++
                    waveTimer = 24f + waveNumber * 2f
                    showBanner("Onda $waveNumber / ${currentBiome.totalWaves}", 2.2f)
                    spawnEliteMiniBoss()
                } else {
                    spawnBiomeBoss()
                }
            }
        }

        val desiredCount = if (bossSpawned) 14 else (10 + waveNumber * 7).coerceAtMost(MAX_ENEMIES)
        val spawnInterval = if (bossSpawned) 1.7f else (1.05f - waveNumber * 0.11f).coerceAtLeast(0.28f)
        spawnAccumulator += dt
        if (spawnAccumulator >= spawnInterval && enemies.size < desiredCount) {
            spawnAccumulator = 0f
            val batch = if (waveNumber >= 3 && !bossSpawned) 2 else 1
            repeat(batch) {
                if (enemies.size < MAX_ENEMIES) spawnHordeEnemy()
            }
        }
    }

    private fun spawnHordeEnemy() {
        val angle = rng.nextFloat() * (2f * PI.toFloat())
        val dist = 12.5f + rng.nextFloat() * 5.5f
        val ex = (playerX + cos(angle) * dist).coerceIn(-ARENA_HALF_SIZE + 1.5f, ARENA_HALF_SIZE - 1.5f)
        val ez = (playerZ + sin(angle) * dist).coerceIn(-ARENA_HALF_SIZE + 1.5f, ARENA_HALF_SIZE - 1.5f)

        val roll = rng.nextFloat()
        val kind = when {
            waveNumber >= 4 && roll < 0.14f -> EnemyKind.SPLITTER
            waveNumber >= 3 && roll < 0.30f -> EnemyKind.DASHER
            waveNumber >= 2 && roll < 0.48f -> EnemyKind.SPITTER
            roll < 0.70f -> EnemyKind.BRUTE
            else -> EnemyKind.SWARMER
        }
        spawnEnemyAt(kind, ex, ez)
    }

    private fun spawnEliteMiniBoss() {
        val angle = rng.nextFloat() * (2f * PI.toFloat())
        val ex = (playerX + cos(angle) * 13f).coerceIn(-ARENA_HALF_SIZE + 2f, ARENA_HALF_SIZE - 2f)
        val ez = (playerZ + sin(angle) * 13f).coerceIn(-ARENA_HALF_SIZE + 2f, ARENA_HALF_SIZE - 2f)
        spawnEnemyAt(EnemyKind.ELITE, ex, ez)
    }

    private fun spawnBiomeBoss() {
        bossSpawned = true
        val ex = (playerX + 10f).coerceIn(-ARENA_HALF_SIZE + 3f, ARENA_HALF_SIZE - 3f)
        val ez = (playerZ - 6f).coerceIn(-ARENA_HALF_SIZE + 3f, ARENA_HALF_SIZE - 3f)
        spawnEnemyAt(EnemyKind.BOSS, ex, ez)
        showBanner("CHEFE: ${currentBiome.bossName}!", 3.2f)
        cameraShake = 0.6f
        feedback?.playBossAlert()
    }

    private fun spawnEnemyAt(kind: EnemyKind, x: Float, z: Float) {
        val waveScale = 1f + (waveNumber - 1) * 0.24f
        val hpMult = currentBiome.enemyHpMultiplier * waveScale
        val dmgMult = currentBiome.enemyDamageMultiplier * (1f + (waveNumber - 1) * 0.14f)

        val (hp, spd, dmg, rad, xpVal, goldVal) = when (kind) {
            EnemyKind.SWARMER -> EnemyStats(92f * hpMult, 3.2f, 24f * dmgMult, 0.62f, 6, 3)
            EnemyKind.BRUTE -> EnemyStats(240f * hpMult, 2.2f, 40f * dmgMult, 0.92f, 12, 6)
            EnemyKind.SPITTER -> EnemyStats(130f * hpMult, 2.5f, 30f * dmgMult, 0.70f, 10, 5)
            EnemyKind.DASHER -> EnemyStats(145f * hpMult, 4.1f, 36f * dmgMult, 0.68f, 11, 5)
            EnemyKind.SPLITTER -> EnemyStats(195f * hpMult, 2.6f, 34f * dmgMult, 0.85f, 14, 7)
            EnemyKind.ELITE -> EnemyStats(620f * hpMult, 2.9f, 55f * dmgMult, 1.18f, 38, 22)
            EnemyKind.BOSS -> EnemyStats(3400f * currentBiome.enemyHpMultiplier, 2.75f, 82f * currentBiome.enemyDamageMultiplier, 1.85f, 120, 140)
        }
        enemies.add(
            EnemyEntity(
                id = nextEntityId++,
                kind = kind,
                x = x,
                z = z,
                hp = hp,
                maxHp = hp,
                speed = spd,
                damage = dmg,
                radius = rad,
                xpValue = xpVal,
                goldValue = goldVal,
                animPhase = rng.nextFloat() * 6.28f
            )
        )
    }

    private data class EnemyStats(
        val hp: Float,
        val speed: Float,
        val damage: Float,
        val radius: Float,
        val xp: Int,
        val gold: Int
    )

    private fun updateArenaEvents(dt: Float) {
        eventSpawnTimer -= dt
        if (eventSpawnTimer <= 0f && events.size < 2) {
            eventSpawnTimer = 22f
            val angle = rng.nextFloat() * (2f * PI.toFloat())
            val dist = 8f + rng.nextFloat() * 7f
            val ex = (playerX + cos(angle) * dist).coerceIn(-ARENA_HALF_SIZE + 3f, ARENA_HALF_SIZE - 3f)
            val ez = (playerZ + sin(angle) * dist).coerceIn(-ARENA_HALF_SIZE + 3f, ARENA_HALF_SIZE - 3f)
            val kind = ArenaEventKind.entries[rng.nextInt(ArenaEventKind.entries.size)]
            events.add(ArenaEventEntity(nextEntityId++, kind, ex, ez, remainingSeconds = 26f))
            showBanner("Evento: ${kind.title} surgiu!", 2.2f)
        }

        val iter = events.iterator()
        while (iter.hasNext()) {
            val ev = iter.next()
            ev.remainingSeconds -= dt
            if (ev.remainingSeconds <= 0f || ev.resolved) {
                iter.remove()
                continue
            }
            if (hypot(playerX - ev.x, playerZ - ev.z) <= ev.radius + 0.9f) {
                ev.resolved = true
                when (ev.kind) {
                    ArenaEventKind.RELIC_CHEST -> {
                        val available = GameCatalog.relics.filter { !inRunRelics.contains(it.id) }
                        if (available.isNotEmpty()) {
                            val picked = available[rng.nextInt(available.size)]
                            inRunRelics.add(picked.id)
                            if (picked.id == "phoenix_feather") phoenixReviveAvailable = true
                            showBanner("Relíquia: ${picked.name}!", 2.6f)
                        } else {
                            runGold += 60
                            showBanner("Baú Dourado: +60 Ouro!", 2.0f)
                        }
                        addPopup(ev.x, 1.8f, ev.z, "+1 RELÍQUIA", isCrit = false, isHeal = false, isLoot = true)
                    }
                    ArenaEventKind.RUNIC_SHRINE -> {
                        val heal = playerMaxHp * 0.35f
                        playerHp = (playerHp + heal).coerceAtMost(playerMaxHp)
                        playerShield = (playerShield + playerMaxHp * 0.25f).coerceAtMost(playerMaxHp * 0.65f)
                        gainXp(xpToNext / 2)
                        showBanner("Altar Rúnico: Cura + Escudo!", 2.2f)
                        addPopup(ev.x, 1.8f, ev.z, "+${heal.toInt()} HP", isCrit = false, isHeal = true, isLoot = false)
                    }
                    ArenaEventKind.ELITE_RIFT -> {
                        runShards += 3
                        runGold += 45
                        spawnEliteMiniBoss()
                        showBanner("Portal de Elite: +3 Fragmentos!", 2.2f)
                        addPopup(ev.x, 1.8f, ev.z, "+3 FRAG", isCrit = false, isHeal = false, isLoot = true)
                    }
                }
                spawnShockwave(ev.x, ev.z, 5.2f, 0.95f, 0.72f, 0.20f)
                feedback?.playLevelUp()
                iter.remove()
            }
        }
    }

    private fun damageMultiplier(): Float {
        val perm = 1f + profileSnapshot.damageLevel * 0.12f
        val chalice = if (inRunRelics.contains("blood_chalice")) 1.08f else 1f
        val volatile = 1f + (skillLevels["mod_volatile"] ?: 0) * 0.12f
        return perm * chalice * volatile
    }

    private fun hasteMultiplier(): Float {
        val hasteMod = 1f + (skillLevels["mod_haste"] ?: 0) * 0.18f
        val heroKael = if (currentHero.id == "kael") 1.18f else 1f
        val hourglass = if (inRunRelics.contains("void_hourglass")) 1.11f else 1f
        return hasteMod * heroKael * hourglass
    }

    private fun reachMultiplier(): Float {
        val reachMod = 1f + (skillLevels["mod_reach"] ?: 0) * 0.22f
        val nyx = if (currentHero.id == "nyx") 1.22f else 1f
        return reachMod * nyx
    }

    private fun extraProjectiles(): Int = skillLevels["mod_multishot"] ?: 0

    private fun rollDamage(baseDamage: Float): Pair<Float, Boolean> {
        val critChance = (currentHero.baseCritChance + profileSnapshot.critLevel * 0.03f +
            (skillLevels["mod_crit"] ?: 0) * 0.12f).coerceAtMost(0.85f)
        val critMult = 1.75f + profileSnapshot.critLevel * 0.08f + (skillLevels["mod_crit"] ?: 0) * 0.35f
        val isCrit = rng.nextFloat() < critChance
        val finalDmg = baseDamage * damageMultiplier() * (if (isCrit) critMult else 1f)
        return finalDmg to isCrit
    }

    private fun findNearestEnemy(maxRange: Float): EnemyEntity? {
        var best: EnemyEntity? = null
        var bestDist = maxRange
        for (e in enemies) {
            val d = hypot(e.x - playerX, e.z - playerZ)
            if (d < bestDist) {
                bestDist = d
                best = e
            }
        }
        return best
    }

    private fun updateAutoCombat(dt: Float) {
        val haste = hasteMultiplier()
        val reach = reachMultiplier()
        val extraProj = extraProjectiles()

        // 1. Primary Equipped Weapon Auto-Attack
        weaponCooldown -= dt * haste
        if (weaponCooldown <= 0f) {
            val target = findNearestEnemy(currentWeapon.range * reach + 3f)
            if (target != null) {
                weaponCooldown = currentWeapon.attackCooldown
                playerAttackSwing = 1.0f
                val aimAngle = atan2(target.x - playerX, target.z - playerZ)
                val baseDmg = currentHero.baseDamage * currentWeapon.damageMultiplier
                val totalShots = currentWeapon.projectileCount + extraProj

                when (currentWeapon.id) {
                    "jade_axe", "seismic_hammer" -> {
                        val slashRange = currentWeapon.range * reach
                        spawnShockwave(
                            playerX + sin(aimAngle) * 1.1f,
                            playerZ + cos(aimAngle) * 1.1f,
                            slashRange,
                            currentWeapon.bladeColor[0],
                            currentWeapon.bladeColor[1],
                            currentWeapon.bladeColor[2]
                        )
                        for (e in enemies.toList()) {
                            if (hypot(e.x - playerX, e.z - playerZ) <= slashRange + e.radius) {
                                val (dmg, crit) = rollDamage(baseDmg)
                                damageEnemy(e, dmg, crit, knockback = 1.1f)
                            }
                        }
                        if (totalShots > 1) {
                            spawnProjectileFan(aimAngle, totalShots - 1, baseDmg * 0.72f, 13f, 2, false, 0, currentWeapon.bladeColor, style = 2)
                        }
                    }
                    else -> {
                        val homing = currentWeapon.id == "rift_staff"
                        val pierce = if (currentWeapon.id == "spectral_bow") 3 else 1
                        spawnProjectileFan(
                            aimAngle = aimAngle,
                            count = totalShots,
                            baseDamage = baseDmg,
                            speed = if (currentWeapon.id == "spectral_bow") 17f else 14f,
                            pierce = pierce,
                            homing = homing,
                            bounces = if (currentWeapon.id == "rift_staff") 1 else 0,
                            color = currentWeapon.bladeColor,
                            style = if (currentWeapon.id == "shadow_dagger" || currentWeapon.id == "twin_fangs") 1 else 0
                        )
                    }
                }
            }
        }

        // 2. Orbital Blades & Jade Vortex Evolution
        val orbitalLv = skillLevels["orbital_blades"] ?: 0
        val hasJadeVortex = skillLevels.containsKey("evo_jade_vortex")
        if (orbitalLv > 0 || hasJadeVortex) {
            val spinSpeed = if (hasJadeVortex) 5.2f else (2.7f + orbitalLv * 0.35f)
            orbitalAngle += dt * spinSpeed
            val bladeCount = if (hasJadeVortex) 6 else (2 + orbitalLv)
            val orbitRadius = (if (hasJadeVortex) 4.1f else 2.8f) * reach
            val bladeDmg = (if (hasJadeVortex) 56f else 24f + orbitalLv * 11f) * dt * 5.5f

            for (i in 0 until bladeCount) {
                val a = orbitalAngle + (i * (2f * PI.toFloat()) / bladeCount)
                val bx = playerX + cos(a) * orbitRadius
                val bz = playerZ + sin(a) * orbitRadius
                for (e in enemies.toList()) {
                    if (hypot(e.x - bx, e.z - bz) < e.radius + (if (hasJadeVortex) 0.95f else 0.7f)) {
                        if (e.hitFlash <= 0.15f) {
                            val (dmg, crit) = rollDamage(bladeDmg)
                            damageEnemy(e, dmg, crit, knockback = 0.55f)
                        }
                    }
                }
            }
        }

        // 3. Runic Orbs & Abyss Storm Evolution
        val orbsLv = skillLevels["runic_orbs"] ?: 0
        val hasAbyss = skillLevels.containsKey("evo_abyss_storm")
        if (orbsLv > 0 || hasAbyss) {
            orbsCooldown -= dt * haste
            if (orbsCooldown <= 0f) {
                val target = findNearestEnemy(13f * reach)
                if (target != null) {
                    orbsCooldown = if (hasAbyss) 0.36f else (1.25f - orbsLv * 0.12f).coerceAtLeast(0.55f)
                    val angle = atan2(target.x - playerX, target.z - playerZ)
                    val count = (if (hasAbyss) 4 else 1 + orbsLv / 2) + extraProj
                    val dmg = if (hasAbyss) 64f else (34f + orbsLv * 12f)
                    spawnProjectileFan(
                        aimAngle = angle,
                        count = count,
                        baseDamage = dmg,
                        speed = 13.5f,
                        pierce = if (hasAbyss) 3 else 1,
                        homing = true,
                        bounces = if (hasAbyss) 2 else 0,
                        color = if (hasAbyss) floatArrayOf(0f, 0.96f, 0.83f) else floatArrayOf(0.25f, 0.82f, 1f),
                        style = 0
                    )
                }
            }
        }

        // 4. Seismic Slam
        val seismicLv = skillLevels["seismic_slam"] ?: 0
        if (seismicLv > 0) {
            seismicCooldown -= dt * haste
            if (seismicCooldown <= 0f && enemies.isNotEmpty()) {
                seismicCooldown = (2.8f - seismicLv * 0.25f).coerceAtLeast(1.3f)
                val rad = (4.2f + seismicLv * 0.5f) * reach
                spawnShockwave(playerX, playerZ, rad, 0.96f, 0.65f, 0.14f)
                cameraShake = max(cameraShake, 0.18f)
                for (e in enemies.toList()) {
                    if (hypot(e.x - playerX, e.z - playerZ) <= rad + e.radius) {
                        val (dmg, crit) = rollDamage(52f + seismicLv * 20f)
                        damageEnemy(e, dmg, crit, knockback = 2.0f)
                    }
                }
            }
        }

        // 5. Shadow Nova & Runic Cataclysm Evolution
        val novaLv = skillLevels["shadow_nova"] ?: 0
        val hasCataclysm = skillLevels.containsKey("evo_runic_cataclysm")
        if (novaLv > 0 || hasCataclysm) {
            novaCooldown -= dt * haste
            if (novaCooldown <= 0f) {
                val target = findNearestEnemy(11f * reach)
                if (target != null) {
                    novaCooldown = if (hasCataclysm) 1.5f else (2.7f - novaLv * 0.22f).coerceAtLeast(1.4f)
                    val blastRad = (if (hasCataclysm) 5.2f else 3.2f + novaLv * 0.35f) * reach
                    val blastDmg = if (hasCataclysm) 128f else (58f + novaLv * 22f)
                    triggerExplosion(target.x, target.z, blastRad, blastDmg, if (hasCataclysm) 1f else 1f, if (hasCataclysm) 0.35f else 0.36f, if (hasCataclysm) 0.12f else 0.50f)
                    if (hasCataclysm) {
                        triggerExplosion(playerX, playerZ, blastRad * 0.85f, blastDmg * 0.7f, 1f, 0.42f, 0.12f)
                    }
                }
            }
        }

        // 6. Chain Lightning & Thunder Judgment Evolution
        val lightningLv = skillLevels["chain_lightning"] ?: 0
        val hasThunder = skillLevels.containsKey("evo_thunder_judgment")
        if (lightningLv > 0 || hasThunder) {
            lightningCooldown -= dt * haste
            if (lightningCooldown <= 0f) {
                val first = findNearestEnemy(12f * reach)
                if (first != null) {
                    lightningCooldown = if (hasThunder) 1.05f else (2.1f - lightningLv * 0.18f).coerceAtLeast(1.0f)
                    val jumps = (if (hasThunder) 9 else 2 + lightningLv) + (if (currentHero.id == "nyx") 2 else 0)
                    val baseDmg = if (hasThunder) 96f else (44f + lightningLv * 16f)
                    castChainLightning(first, jumps, baseDmg, guaranteedCrit = hasThunder)
                }
            }
        }

        // 7. Rift Wave & Dimensional Cleave Evolution
        val waveLv = skillLevels["rift_wave"] ?: 0
        val hasDimensional = skillLevels.containsKey("evo_dimensional_cleave")
        if (waveLv > 0 || hasDimensional) {
            riftWaveCooldown -= dt * haste
            if (riftWaveCooldown <= 0f) {
                val target = findNearestEnemy(13f * reach)
                if (target != null) {
                    riftWaveCooldown = if (hasDimensional) 1.45f else (2.3f - waveLv * 0.18f).coerceAtLeast(1.2f)
                    val aim = atan2(target.x - playerX, target.z - playerZ)
                    val count = if (hasDimensional) 8 else (1 + waveLv / 2 + extraProj)
                    val dmg = if (hasDimensional) 92f else (48f + waveLv * 18f)
                    if (hasDimensional) {
                        for (i in 0 until count) {
                            val a = i * (2f * PI.toFloat() / count)
                            projectiles.add(
                                ProjectileEntity(
                                    x = playerX, y = 0.9f, z = playerZ,
                                    vx = sin(a) * 15f, vz = cos(a) * 15f,
                                    damage = dmg, radius = 0.85f * reach, life = 1.4f,
                                    pierceLeft = 9, isEnemy = false, homing = false, bouncesLeft = 0,
                                    colorR = 0f, colorG = 0.9f, colorB = 1f, style = 2
                                )
                            )
                        }
                    } else {
                        spawnProjectileFan(aim, count, dmg, 14f, pierce = 5, homing = false, bounces = 0, color = floatArrayOf(0.18f, 0.91f, 0.84f), style = 2)
                    }
                }
            }
        }

        // 8. Runic Aegis & Astral Fortress Shield + Repulsor Field
        val aegisLv = skillLevels["runic_aegis"] ?: 0
        val repulsorLv = skillLevels["repulsor_field"] ?: 0
        val hasFortress = skillLevels.containsKey("evo_astral_fortress")
        if (aegisLv > 0 || hasFortress) {
            aegisCooldown -= dt
            if (aegisCooldown <= 0f) {
                aegisCooldown = if (hasFortress) 4.2f else (7.5f - aegisLv * 0.6f).coerceAtLeast(4.5f)
                val shieldGain = playerMaxHp * (if (hasFortress) 0.32f else 0.12f + aegisLv * 0.04f)
                playerMaxShield = playerMaxHp * (if (hasFortress) 0.70f else 0.45f)
                playerShield = (playerShield + shieldGain).coerceAtMost(playerMaxShield)
                spawnShockwave(playerX, playerZ, 3.6f, 0.30f, 0.80f, 0.96f)
            }
        }
        if (repulsorLv > 0 || hasFortress) {
            repulsorTickTimer -= dt
            if (repulsorTickTimer <= 0f) {
                repulsorTickTimer = 0.35f
                val rad = (if (hasFortress) 4.8f else 3.1f + repulsorLv * 0.4f) * reach
                val dmg = if (hasFortress) 42f else (14f + repulsorLv * 8f)
                for (e in enemies.toList()) {
                    if (hypot(e.x - playerX, e.z - playerZ) <= rad + e.radius) {
                        val (d, c) = rollDamage(dmg)
                        e.slowTimer = max(e.slowTimer, 0.8f)
                        damageEnemy(e, d, c, knockback = if (hasFortress) 0.95f else 0.45f)
                    }
                }
            }
        }

        // 9. Storm Core Relic free lightning
        if (inRunRelics.contains("storm_core")) {
            stormCoreRelicTimer -= dt
            if (stormCoreRelicTimer <= 0f) {
                val t = findNearestEnemy(12f)
                if (t != null) {
                    stormCoreRelicTimer = 6.0f
                    castChainLightning(t, 3, 55f, guaranteedCrit = false)
                }
            }
        }
    }

    private fun spawnProjectileFan(
        aimAngle: Float,
        count: Int,
        baseDamage: Float,
        speed: Float,
        pierce: Int,
        homing: Boolean,
        bounces: Int,
        color: FloatArray,
        style: Int
    ) {
        val spreadStep = 0.16f
        val startOffset = -((count - 1) * spreadStep) / 2f
        for (i in 0 until count) {
            val a = aimAngle + startOffset + i * spreadStep
            projectiles.add(
                ProjectileEntity(
                    x = playerX + sin(a) * 0.6f,
                    y = 0.95f,
                    z = playerZ + cos(a) * 0.6f,
                    vx = sin(a) * speed,
                    vz = cos(a) * speed,
                    damage = baseDamage,
                    radius = if (style == 2) 0.72f else 0.42f,
                    life = 1.6f,
                    pierceLeft = pierce,
                    isEnemy = false,
                    homing = homing,
                    bouncesLeft = bounces,
                    colorR = color[0],
                    colorG = color[1],
                    colorB = color[2],
                    style = style
                )
            )
        }
    }

    private fun castChainLightning(first: EnemyEntity, jumps: Int, baseDamage: Float, guaranteedCrit: Boolean) {
        val visited = HashSet<Int>()
        var current: EnemyEntity? = first
        var prevX = playerX
        var prevZ = playerZ
        var remaining = jumps
        while (current != null && remaining > 0) {
            visited.add(current.id)
            lightningBeams.add(LightningBeam(prevX, prevZ, current.x, current.z, life = 0.24f))
            val (dmg, crit) = if (guaranteedCrit) {
                (baseDamage * damageMultiplier() * 1.9f) to true
            } else {
                rollDamage(baseDamage)
            }
            prevX = current.x
            prevZ = current.z
            damageEnemy(current, dmg, crit, knockback = 0.3f)
            remaining--

            var nextBest: EnemyEntity? = null
            var bestD = 7.5f
            for (cand in enemies) {
                if (cand.id !in visited && cand.hp > 0f) {
                    val d = hypot(cand.x - prevX, cand.z - prevZ)
                    if (d < bestD) {
                        bestD = d
                        nextBest = cand
                    }
                }
            }
            current = nextBest
        }
    }

    private fun triggerExplosion(x: Float, z: Float, radius: Float, baseDamage: Float, r: Float, g: Float, b: Float) {
        spawnShockwave(x, z, radius, r, g, b)
        spawnParticles(x, 0.8f, z, 10, r, g, b)
        cameraShake = max(cameraShake, 0.22f)
        for (e in enemies.toList()) {
            if (hypot(e.x - x, e.z - z) <= radius + e.radius) {
                val (dmg, crit) = rollDamage(baseDamage)
                damageEnemy(e, dmg, crit, knockback = 1.4f)
            }
        }
    }

    private fun damageEnemy(enemy: EnemyEntity, damage: Float, isCrit: Boolean, knockback: Float) {
        if (enemy.hp <= 0f) return
        enemy.hp -= damage
        enemy.hitFlash = 1.0f
        if (inRunRelics.contains("frost_signet")) {
            enemy.slowTimer = max(enemy.slowTimer, 1.5f)
        }
        val dx = enemy.x - playerX
        val dz = enemy.z - playerZ
        val d = hypot(dx, dz).coerceAtLeast(0.01f)
        val kbFactor = if (enemy.kind == EnemyKind.BOSS) 0.12f else 1.0f
        enemy.x = (enemy.x + (dx / d) * knockback * kbFactor).coerceIn(-ARENA_HALF_SIZE + 1f, ARENA_HALF_SIZE - 1f)
        enemy.z = (enemy.z + (dz / d) * knockback * kbFactor).coerceIn(-ARENA_HALF_SIZE + 1f, ARENA_HALF_SIZE - 1f)

        addPopup(enemy.x, 1.6f + enemy.radius, enemy.z, damage.toInt().toString(), isCrit, isHeal = false, isLoot = false)
        spawnParticles(enemy.x, 0.9f, enemy.z, if (isCrit) 5 else 3, 1f, if (isCrit) 0.85f else 0.45f, 0.25f)
        feedback?.playHit(isCrit)

        // Kael passive crit splinters
        if (isCrit && currentHero.id == "kael") {
            val a = rng.nextFloat() * 6.28f
            projectiles.add(
                ProjectileEntity(
                    enemy.x, 0.8f, enemy.z,
                    cos(a) * 11f, sin(a) * 11f,
                    damage * 0.45f, 0.35f, 0.7f, 1, false, true, 0,
                    0.18f, 0.96f, 0.65f, 1
                )
            )
        }

        if (enemy.hp <= 0f) {
            onEnemyKilled(enemy)
        }
    }

    private fun onEnemyKilled(enemy: EnemyEntity) {
        enemies.remove(enemy)
        kills++
        val vitalLv = skillLevels["vital_siphon"] ?: 0
        if (vitalLv > 0) {
            playerHp = (playerHp + 4f + vitalLv * 3f).coerceAtMost(playerMaxHp)
        }
        if (currentHero.id == "vex") {
            playerHp = (playerHp + 3.5f).coerceAtMost(playerMaxHp)
        }

        // Volatile core explosion on kill
        val volLv = skillLevels["mod_volatile"] ?: 0
        if (volLv > 0 && enemy.kind != EnemyKind.BOSS) {
            spawnShockwave(enemy.x, enemy.z, 2.4f + volLv * 0.3f, 1f, 0.48f, 0.12f)
            for (other in enemies.toList()) {
                if (hypot(other.x - enemy.x, other.z - enemy.z) <= 2.4f + volLv * 0.3f) {
                    other.hp -= (24f + volLv * 14f) * damageMultiplier()
                    other.hitFlash = 0.8f
                }
            }
        }

        // Splitter splits into 2 fast swarmers
        if (enemy.kind == EnemyKind.SPLITTER && enemies.size < MAX_ENEMIES - 2) {
            spawnEnemyAt(EnemyKind.SWARMER, enemy.x + 0.8f, enemy.z)
            spawnEnemyAt(EnemyKind.SWARMER, enemy.x - 0.8f, enemy.z)
        }

        // Drop XP + Gold + occasional Health Orb
        pickups.add(PickupEntity(nextEntityId++, PickupKind.XP_GEM, enemy.x, enemy.z, enemy.xpValue, rng.nextFloat() * 6f))
        if (rng.nextFloat() < 0.42f || enemy.kind == EnemyKind.ELITE || enemy.kind == EnemyKind.BOSS) {
            val goldMult = currentBiome.rewardMultiplier * (if (inRunRelics.contains("golden_scarab")) 1.25f else 1f)
            pickups.add(
                PickupEntity(
                    nextEntityId++,
                    PickupKind.GOLD_COIN,
                    enemy.x + 0.4f,
                    enemy.z - 0.3f,
                    (enemy.goldValue * goldMult).toInt().coerceAtLeast(1),
                    rng.nextFloat() * 6f
                )
            )
        }
        if (rng.nextFloat() < 0.08f || enemy.kind == EnemyKind.ELITE) {
            pickups.add(PickupEntity(nextEntityId++, PickupKind.HEALTH_ORB, enemy.x - 0.4f, enemy.z + 0.4f, (playerMaxHp * 0.14f).toInt()))
        }

        if (enemy.kind == EnemyKind.ELITE) {
            runShards += 2
            addPopup(enemy.x, 2.2f, enemy.z, "+2 FRAG", isCrit = false, isHeal = false, isLoot = true)
        }

        if (enemy.kind == EnemyKind.BOSS) {
            bossDefeated = true
            runGold += (160 * currentBiome.rewardMultiplier).toInt()
            runShards += (12 + currentBiome.id * 4)
            spawnShockwave(enemy.x, enemy.z, 10f, 0.18f, 0.95f, 0.65f)
            finishRun(victory = true)
        }
    }

    private fun updateEnemies(dt: Float) {
        val iter = enemies.listIterator()
        while (iter.hasNext()) {
            val e = iter.next()
            if (e.hp <= 0f) {
                iter.remove()
                continue
            }
            if (e.hitFlash > 0f) e.hitFlash = (e.hitFlash - dt * 4.5f).coerceAtLeast(0f)
            if (e.slowTimer > 0f) e.slowTimer = (e.slowTimer - dt).coerceAtLeast(0f)
            e.animPhase += dt * 6f

            val dx = playerX - e.x
            val dz = playerZ - e.z
            val dist = hypot(dx, dz).coerceAtLeast(0.01f)
            e.facingAngle = atan2(dx, dz)

            val slowFactor = if (e.slowTimer > 0f) 0.72f else 1f

            if (e.kind == EnemyKind.BOSS) {
                updateBossBehavior(e, dt, dx, dz, dist, slowFactor)
            } else {
                val moveSpeed = e.speed * slowFactor
                when (e.kind) {
                    EnemyKind.SPITTER -> {
                        if (dist > 6.5f) {
                            e.x += (dx / dist) * moveSpeed * dt
                            e.z += (dz / dist) * moveSpeed * dt
                        }
                        e.attackTimer -= dt
                        if (e.attackTimer <= 0f && dist < 13f) {
                            e.attackTimer = 2.4f
                            projectiles.add(
                                ProjectileEntity(
                                    e.x, 0.9f, e.z,
                                    (dx / dist) * 8.2f, (dz / dist) * 8.2f,
                                    e.damage * 0.85f, 0.42f, 2.4f, 1,
                                    isEnemy = true, homing = false, bouncesLeft = 0,
                                    colorR = 1f, colorG = 0.25f, colorB = 0.35f, style = 3
                                )
                            )
                        }
                    }
                    EnemyKind.DASHER -> {
                        e.attackTimer -= dt
                        val boost = if (e.attackTimer < 0.45f) 2.2f else 1f
                        if (e.attackTimer <= 0f) e.attackTimer = 2.8f
                        e.x += (dx / dist) * moveSpeed * boost * dt
                        e.z += (dz / dist) * moveSpeed * boost * dt
                    }
                    else -> {
                        e.x += (dx / dist) * moveSpeed * dt
                        e.z += (dz / dist) * moveSpeed * dt
                    }
                }
            }

            // Soft separation from other enemies & bounds
            e.x = e.x.coerceIn(-ARENA_HALF_SIZE + 1f, ARENA_HALF_SIZE - 1f)
            e.z = e.z.coerceIn(-ARENA_HALF_SIZE + 1f, ARENA_HALF_SIZE - 1f)

            // Contact damage against hero
            if (dist < e.radius + 0.68f && playerInvulnTimer <= 0f) {
                damagePlayer(e.damage, e)
            }
        }
    }

    private fun updateBossBehavior(e: EnemyEntity, dt: Float, dx: Float, dz: Float, dist: Float, slowFactor: Float) {
        if (e.bossPhase == 1 && e.hp < e.maxHp * 0.5f) {
            e.bossPhase = 2
            showBanner("${currentBiome.bossName} ENFURECIDO! (Fase 2)", 2.8f)
            spawnShockwave(e.x, e.z, 8.5f, 1f, 0.24f, 0.20f)
            cameraShake = 0.55f
            feedback?.playBossAlert()
            repeat(3) {
                if (enemies.size < MAX_ENEMIES) spawnHordeEnemy()
            }
        }

        if (e.telegraphTimer > 0f) {
            e.telegraphTimer -= dt
            if (e.telegraphTimer <= 0f) {
                when (e.telegraphType) {
                    1 -> { // Ground slam shockwave
                        spawnShockwave(e.telegraphX, e.telegraphZ, e.telegraphRadius, 1f, 0.28f, 0.16f)
                        cameraShake = 0.4f
                        if (hypot(playerX - e.telegraphX, playerZ - e.telegraphZ) <= e.telegraphRadius) {
                            damagePlayer(e.damage * 1.45f, e)
                        }
                    }
                    2 -> { // Radial bullet barrage
                        val count = if (e.bossPhase == 2) 12 else 8
                        for (i in 0 until count) {
                            val a = i * (2f * PI.toFloat() / count) + e.animPhase
                            projectiles.add(
                                ProjectileEntity(
                                    e.x, 1.0f, e.z,
                                    cos(a) * 8.5f, sin(a) * 8.5f,
                                    e.damage * 0.8f, 0.48f, 3.0f, 1,
                                    isEnemy = true, homing = false, bouncesLeft = 0,
                                    colorR = 1f, colorG = 0.30f, colorB = 0.16f, style = 3
                                )
                            )
                        }
                    }
                }
                e.telegraphType = 0
            }
            return
        }

        val speed = e.speed * slowFactor * (if (e.bossPhase == 2) 1.25f else 1f)
        e.x += (dx / dist) * speed * dt
        e.z += (dz / dist) * speed * dt

        e.attackTimer -= dt
        if (e.attackTimer <= 0f) {
            e.attackTimer = if (e.bossPhase == 2) 2.6f else 3.6f
            if (dist < 7.5f) {
                e.telegraphType = 1
                e.telegraphTimer = 1.05f
                e.telegraphX = playerX
                e.telegraphZ = playerZ
                e.telegraphRadius = if (e.bossPhase == 2) 4.6f else 3.8f
            } else {
                e.telegraphType = 2
                e.telegraphTimer = 0.85f
                e.telegraphX = e.x
                e.telegraphZ = e.z
                e.telegraphRadius = 2.6f
            }
        }
    }

    private fun damagePlayer(rawDamage: Float, attacker: EnemyEntity?) {
        // Ethereal step automatic dodge
        val dodgeLv = skillLevels["ethereal_step"] ?: 0
        if (dodgeLv > 0 && rng.nextFloat() < (0.12f + dodgeLv * 0.06f).coerceAtMost(0.45f)) {
            playerInvulnTimer = 0.45f
            addPopup(playerX, 2.3f, playerZ, "ESQUIVA!", isCrit = false, isHeal = true, isLoot = false)
            return
        }

        val armorRed = (profileSnapshot.armorLevel * 0.03f +
            (skillLevels["obsidian_shell"] ?: 0) * 0.08f +
            if (inRunRelics.contains("titan_heart")) 0.05f else 0f).coerceAtMost(0.65f)
        var dmg = (rawDamage * (1f - armorRed)).coerceAtLeast(4f)

        if (playerShield > 0f) {
            val absorbed = min(playerShield, dmg)
            playerShield -= absorbed
            dmg -= absorbed
        }

        if (dmg > 0f) {
            playerHp -= dmg
            playerHitFlash = 1.0f
            playerInvulnTimer = 0.42f
            cameraShake = max(cameraShake, 0.25f)
            addPopup(playerX, 2.3f, playerZ, "-${dmg.toInt()}", isCrit = true, isHeal = false, isLoot = false)
        }

        // Obsidian shell thorns or Drak passive shockwave
        val shellLv = skillLevels["obsidian_shell"] ?: 0
        if (shellLv > 0 && attacker != null) {
            damageEnemy(attacker, rawDamage * (0.4f + shellLv * 0.25f), isCrit = false, knockback = 1.2f)
        }
        if (currentHero.id == "drak") {
            spawnShockwave(playerX, playerZ, 4.5f, 1f, 0.45f, 0.18f)
            for (e in enemies.toList()) {
                if (hypot(e.x - playerX, e.z - playerZ) < 4.5f) {
                    damageEnemy(e, currentHero.baseDamage * 1.2f, isCrit = false, knockback = 1.6f)
                }
            }
        }

        if (playerHp <= 0f) {
            if (phoenixReviveAvailable) {
                phoenixReviveAvailable = false
                playerHp = playerMaxHp * 0.45f
                playerInvulnTimer = 2.0f
                triggerExplosion(playerX, playerZ, 7.5f, 160f, 1f, 0.55f, 0.1f)
                showBanner("PENA DA FENDA: RENASCIDO!", 2.5f)
            } else {
                playerHp = 0f
                finishRun(victory = false)
            }
        }
    }

    private fun updateProjectiles(dt: Float) {
        val iter = projectiles.iterator()
        while (iter.hasNext()) {
            val p = iter.next()
            p.life -= dt
            if (p.life <= 0f) {
                iter.remove()
                continue
            }
            if (p.homing && !p.isEnemy) {
                val nearest = enemies.minByOrNull { hypot(it.x - p.x, it.z - p.z) }
                if (nearest != null) {
                    val speed = hypot(p.vx, p.vz).coerceAtLeast(8f)
                    val dx = nearest.x - p.x
                    val dz = nearest.z - p.z
                    val d = hypot(dx, dz).coerceAtLeast(0.01f)
                    p.vx = p.vx * 0.86f + (dx / d) * speed * 0.14f
                    p.vz = p.vz * 0.86f + (dz / d) * speed * 0.14f
                }
            }

            p.x += p.vx * dt
            p.z += p.vz * dt

            if (p.x < -ARENA_HALF_SIZE || p.x > ARENA_HALF_SIZE || p.z < -ARENA_HALF_SIZE || p.z > ARENA_HALF_SIZE) {
                iter.remove()
                continue
            }

            if (p.isEnemy) {
                if (hypot(p.x - playerX, p.z - playerZ) < p.radius + 0.65f && playerInvulnTimer <= 0f) {
                    damagePlayer(p.damage, null)
                    iter.remove()
                }
            } else {
                var removed = false
                for (e in enemies.toList()) {
                    if (hypot(e.x - p.x, e.z - p.z) <= e.radius + p.radius) {
                        val (dmg, crit) = rollDamage(p.damage)
                        damageEnemy(e, dmg, crit, knockback = 0.5f)
                        p.pierceLeft--
                        if (p.pierceLeft <= 0) {
                            if (p.bouncesLeft > 0) {
                                p.bouncesLeft--
                                p.pierceLeft = 1
                                val nextTarget = enemies.firstOrNull { it.id != e.id && hypot(it.x - p.x, it.z - p.z) < 8f }
                                if (nextTarget != null) {
                                    val spd = hypot(p.vx, p.vz)
                                    val d = hypot(nextTarget.x - p.x, nextTarget.z - p.z).coerceAtLeast(0.01f)
                                    p.vx = (nextTarget.x - p.x) / d * spd
                                    p.vz = (nextTarget.z - p.z) / d * spd
                                } else {
                                    iter.remove()
                                    removed = true
                                }
                            } else {
                                iter.remove()
                                removed = true
                            }
                            break
                        }
                    }
                }
                if (removed) continue
            }
        }
    }

    private fun updatePickups(dt: Float) {
        val magnetRadius = 3.4f * (1f + profileSnapshot.magnetLevel * 0.12f)
        val iter = pickups.iterator()
        while (iter.hasNext()) {
            val pk = iter.next()
            pk.bobPhase += dt * 4f
            val dx = playerX - pk.x
            val dz = playerZ - pk.z
            val dist = hypot(dx, dz)
            if (dist < magnetRadius && dist > 0.01f) {
                val pull = 12f * dt
                pk.x += (dx / dist) * pull
                pk.z += (dz / dist) * pull
            }
            if (dist < 0.95f) {
                when (pk.kind) {
                    PickupKind.XP_GEM -> {
                        val mult = if (inRunRelics.contains("jade_idol")) 1.15f else 1f
                        gainXp((pk.value * mult).toInt().coerceAtLeast(1))
                    }
                    PickupKind.GOLD_COIN -> {
                        runGold += pk.value
                        addPopup(pk.x, 1.5f, pk.z, "+${pk.value} Ouro", isCrit = false, isHeal = false, isLoot = true)
                    }
                    PickupKind.HEALTH_ORB -> {
                        playerHp = (playerHp + pk.value).coerceAtMost(playerMaxHp)
                        addPopup(pk.x, 1.6f, pk.z, "+${pk.value}", isCrit = false, isHeal = true, isLoot = false)
                    }
                    PickupKind.RELIC_CHEST -> {
                        runGold += 50
                    }
                }
                feedback?.playPickup()
                iter.remove()
            }
        }
    }

    private fun gainXp(amount: Int) {
        xp += amount
        if (xp >= xpToNext) {
            xp -= xpToNext
            level++
            xpToNext = (20 + level * 14 + (level * level * 1.4f).toInt())
            pendingChoices = generateUpgradeChoices()
            feedback?.playLevelUp()
        }
    }

    private fun generateUpgradeChoices(): List<UpgradeChoice> {
        val eligibleEvolutions = GameCatalog.skills.filter { def ->
            def.category == SkillCategory.ASCENDED &&
                !skillLevels.containsKey(def.id) &&
                def.synergyBaseSkillId != null &&
                def.synergyModifierId != null &&
                (skillLevels[def.synergyBaseSkillId] ?: 0) >= 3 &&
                (skillLevels[def.synergyModifierId] ?: 0) >= 1
        }

        val regularPool = GameCatalog.skills.filter { def ->
            def.category != SkillCategory.ASCENDED &&
                (skillLevels[def.id] ?: 0) < def.maxLevel
        }.shuffled(rng)

        val pickedDefs = mutableListOf<com.example.data.SkillDef>()
        if (eligibleEvolutions.isNotEmpty()) {
            pickedDefs.add(eligibleEvolutions.first())
        }
        for (candidate in regularPool) {
            if (pickedDefs.size >= 3) break
            pickedDefs.add(candidate)
        }

        return pickedDefs.map { def ->
            val cur = skillLevels[def.id] ?: 0
            val synergyHint = def.evolvesIntoId?.let { evoId ->
                GameCatalog.skillById(evoId)?.let { evo ->
                    val pairName = evo.synergyModifierId?.let { GameCatalog.skillById(it)?.name }
                    if (pairName != null) "Evolui com $pairName → ${evo.name}" else null
                }
            }
            UpgradeChoice(
                skillId = def.id,
                name = def.name,
                description = def.description,
                category = def.category,
                rarity = def.rarity,
                currentLevel = cur,
                nextLevel = cur + 1,
                isEvolution = def.category == SkillCategory.ASCENDED,
                synergyHint = synergyHint,
                accentHex = def.accentHex
            )
        }
    }

    private fun updateVisualEffects(dt: Float) {
        val swIter = shockwaves.iterator()
        while (swIter.hasNext()) {
            val s = swIter.next()
            s.life -= dt
            if (s.life <= 0f) {
                swIter.remove()
            } else {
                val p = 1f - (s.life / s.maxLife)
                s.currentRadius = s.maxRadius * p
            }
        }

        val lbIter = lightningBeams.iterator()
        while (lbIter.hasNext()) {
            val b = lbIter.next()
            b.life -= dt
            if (b.life <= 0f) lbIter.remove()
        }

        val ptIter = particles.iterator()
        while (ptIter.hasNext()) {
            val pt = ptIter.next()
            pt.life -= dt
            if (pt.life <= 0f) {
                ptIter.remove()
            } else {
                pt.x += pt.vx * dt
                pt.y += pt.vy * dt
                pt.z += pt.vz * dt
                pt.vy -= 9.5f * dt
                if (pt.y < 0.08f) pt.y = 0.08f
            }
        }

        val popIter = popups.iterator()
        while (popIter.hasNext()) {
            val pop = popIter.next()
            pop.life -= dt
            pop.worldY += dt * 1.45f
            if (pop.life <= 0f) popIter.remove()
        }
    }

    private fun spawnShockwave(x: Float, z: Float, maxRadius: Float, r: Float, g: Float, b: Float) {
        if (shockwaves.size > 18) shockwaves.removeAt(0)
        shockwaves.add(ShockwaveEffect(x, z, 0.3f, maxRadius, life = 0.32f, maxLife = 0.32f, r = r, g = g, b = b))
    }

    private fun spawnParticles(x: Float, y: Float, z: Float, count: Int, r: Float, g: Float, b: Float) {
        repeat(count) {
            if (particles.size > 90) particles.removeAt(0)
            val a = rng.nextFloat() * 6.28f
            val spd = 1.8f + rng.nextFloat() * 3.8f
            particles.add(
                Particle3D(
                    x = x, y = y, z = z,
                    vx = cos(a) * spd, vy = 2.5f + rng.nextFloat() * 3.2f, vz = sin(a) * spd,
                    scale = 0.14f + rng.nextFloat() * 0.14f,
                    life = 0.38f + rng.nextFloat() * 0.25f,
                    maxLife = 0.6f,
                    r = r, g = g, b = b
                )
            )
        }
    }

    private fun addPopup(x: Float, y: Float, z: Float, text: String, isCrit: Boolean, isHeal: Boolean, isLoot: Boolean) {
        if (popups.size > 24) popups.removeAt(0)
        popups.add(FloatingPopup(nextEntityId++, x, y, z, text, isCrit, isHeal, isLoot, life = 0.82f))
    }

    private fun showBanner(message: String, duration: Float) {
        bannerMessage = message
        bannerTimer = duration
    }

    private fun finishRun(victory: Boolean) {
        if (runEnded) return
        runEnded = true
        val bonusGold = (waveNumber * 28 * currentBiome.rewardMultiplier).toInt() + if (victory) 140 else 25
        val bonusShards = (waveNumber * 2) + if (victory) 10 else 2
        val totalGold = runGold + bonusGold
        val totalShards = runShards + bonusShards
        val evolved = skillLevels.keys.filter { it.startsWith("evo_") }
        runSummary = RunEndSummary(
            victory = victory,
            biomeId = currentBiome.id,
            heroId = currentHero.id,
            weaponId = currentWeapon.id,
            wavesCleared = if (victory) currentBiome.totalWaves else (waveNumber - 1).coerceAtLeast(0),
            bossDefeated = bossDefeated,
            levelReached = level,
            kills = kills,
            goldEarned = totalGold,
            shardsEarned = totalShards,
            durationSeconds = elapsedTime.toInt().coerceAtLeast(1),
            evolvedSkills = evolved,
            relicsFound = inRunRelics.toList()
        )
    }

    fun buildHudSnapshot(): HudSnapshot {
        synchronized(stateLock) {
            val boss = enemies.firstOrNull { it.kind == EnemyKind.BOSS }
            val activeEvent = events.firstOrNull()
            val dots = ArrayList<MinimapDot>(enemies.size + events.size)
            for (e in enemies) {
                val kindCode = when (e.kind) {
                    EnemyKind.BOSS -> 1
                    EnemyKind.ELITE -> 3
                    else -> 0
                }
                dots.add(
                    MinimapDot(
                        normX = ((e.x + ARENA_HALF_SIZE) / (ARENA_HALF_SIZE * 2f)).coerceIn(0.03f, 0.97f),
                        normZ = ((e.z + ARENA_HALF_SIZE) / (ARENA_HALF_SIZE * 2f)).coerceIn(0.03f, 0.97f),
                        kind = kindCode
                    )
                )
            }
            for (ev in events) {
                dots.add(
                    MinimapDot(
                        normX = ((ev.x + ARENA_HALF_SIZE) / (ARENA_HALF_SIZE * 2f)).coerceIn(0.03f, 0.97f),
                        normZ = ((ev.z + ARENA_HALF_SIZE) / (ARENA_HALF_SIZE * 2f)).coerceIn(0.03f, 0.97f),
                        kind = 2
                    )
                )
            }

            val slots = mutableListOf<ActiveSkillSlot>()
            // Slot 0: Primary Weapon
            slots.add(
                ActiveSkillSlot(
                    id = currentWeapon.id,
                    name = currentWeapon.name,
                    level = 1,
                    maxLevel = 1,
                    isAscended = false,
                    accentHex = currentWeapon.accentHex,
                    cooldownFraction = (weaponCooldown / currentWeapon.attackCooldown).coerceIn(0f, 1f)
                )
            )
            // Skill slots
            for ((sid, lv) in skillLevels) {
                val def = GameCatalog.skillById(sid) ?: continue
                slots.add(
                    ActiveSkillSlot(
                        id = def.id,
                        name = def.name,
                        level = lv,
                        maxLevel = def.maxLevel,
                        isAscended = def.category == SkillCategory.ASCENDED,
                        accentHex = def.accentHex,
                        cooldownFraction = 0f
                    )
                )
            }

            return HudSnapshot(
                runActive = !runEnded,
                waveStarted = waveStarted,
                biomeId = currentBiome.id,
                biomeName = currentBiome.name,
                waveNumber = waveNumber,
                totalWaves = currentBiome.totalWaves,
                waveRemainingSeconds = waveTimer.toInt().coerceAtLeast(0),
                eventRemainingSeconds = activeEvent?.remainingSeconds?.toInt() ?: 0,
                activeEventTitle = activeEvent?.kind?.title,
                level = level,
                xp = xp,
                xpToNext = xpToNext,
                heroHp = playerHp,
                heroMaxHp = playerMaxHp,
                heroShield = playerShield,
                runGold = runGold,
                runShards = runShards,
                kills = kills,
                bossActive = boss != null,
                bossName = currentBiome.bossName,
                bossPhase = boss?.bossPhase ?: 1,
                bossHp = boss?.hp ?: 0f,
                bossMaxHp = boss?.maxHp ?: 1f,
                playerNormX = ((playerX + ARENA_HALF_SIZE) / (ARENA_HALF_SIZE * 2f)).coerceIn(0.04f, 0.96f),
                playerNormZ = ((playerZ + ARENA_HALF_SIZE) / (ARENA_HALF_SIZE * 2f)).coerceIn(0.04f, 0.96f),
                playerFacingRad = playerFacing,
                minimapDots = dots,
                projectedBars = latestProjectedBars,
                projectedPopups = latestProjectedPopups,
                equippedSlots = slots,
                inRunRelics = inRunRelics.toList(),
                pendingLevelUpChoices = pendingChoices,
                bannerMessage = bannerMessage,
                runSummary = runSummary,
                elapsedSeconds = elapsedTime.toInt()
            )
        }
    }
}
