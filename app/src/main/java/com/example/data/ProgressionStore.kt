package com.example.data

import android.content.Context
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

interface ProgressionStore {
    val isCloudBacked: Boolean
    fun observeProfile(): Flow<UserProfile?>
    fun observeRecentRuns(): Flow<List<RunRecord>>
    suspend fun ensureProfileInitialized(displayName: String?): Result<Unit>
    suspend fun updateProgression(fields: Map<String, Any>): Result<Unit>
    suspend fun updateSettings(soundEnabled: Boolean, hapticsEnabled: Boolean): Result<Unit>
    suspend fun saveCompletedRun(
        currentProfile: UserProfile,
        biomeId: Int,
        heroId: String,
        weaponId: String,
        wavesCleared: Int,
        bossDefeated: Boolean,
        victory: Boolean,
        levelReached: Int,
        kills: Int,
        goldEarned: Int,
        shardsEarned: Int,
        durationSeconds: Int,
        evolvedSkills: List<String>
    ): Result<Unit>
}

class FirestoreProgressionStore(
    private val repository: GameRepository,
    private val userId: String
) : ProgressionStore {
    override val isCloudBacked: Boolean = true

    override fun observeProfile(): Flow<UserProfile?> = repository.observeProfile(userId)

    override fun observeRecentRuns(): Flow<List<RunRecord>> = repository.observeRecentRuns(userId)

    override suspend fun ensureProfileInitialized(displayName: String?): Result<Unit> =
        repository.ensureProfileInitialized(displayName)

    override suspend fun updateProgression(fields: Map<String, Any>): Result<Unit> =
        repository.updateProgression(fields)

    override suspend fun updateSettings(soundEnabled: Boolean, hapticsEnabled: Boolean): Result<Unit> =
        repository.updateSettings(soundEnabled, hapticsEnabled)

    override suspend fun saveCompletedRun(
        currentProfile: UserProfile,
        biomeId: Int,
        heroId: String,
        weaponId: String,
        wavesCleared: Int,
        bossDefeated: Boolean,
        victory: Boolean,
        levelReached: Int,
        kills: Int,
        goldEarned: Int,
        shardsEarned: Int,
        durationSeconds: Int,
        evolvedSkills: List<String>
    ): Result<Unit> = repository.saveCompletedRun(
        currentProfile = currentProfile,
        biomeId = biomeId,
        heroId = heroId,
        weaponId = weaponId,
        wavesCleared = wavesCleared,
        bossDefeated = bossDefeated,
        victory = victory,
        levelReached = levelReached,
        kills = kills,
        goldEarned = goldEarned,
        shardsEarned = shardsEarned,
        durationSeconds = durationSeconds,
        evolvedSkills = evolvedSkills
    )
}

class LocalProgressionStore(context: Context) : ProgressionStore {
    override val isCloudBacked: Boolean = false

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val profileFlow = MutableStateFlow<UserProfile?>(loadProfile())
    private val runsFlow = MutableStateFlow<List<RunRecord>>(loadRuns())

    override fun observeProfile(): Flow<UserProfile?> = profileFlow.asStateFlow()

    override fun observeRecentRuns(): Flow<List<RunRecord>> = runsFlow.asStateFlow()

    override suspend fun ensureProfileInitialized(displayName: String?): Result<Unit> {
        if (profileFlow.value == null) {
            val cleanName = displayName?.trim()?.take(60)?.takeIf { it.isNotEmpty() } ?: "Caçador Local"
            val initial = UserProfile(
                userId = LOCAL_UID,
                displayName = cleanName,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
            persistProfile(initial)
        }
        return Result.success(Unit)
    }

    @Suppress("UNCHECKED_CAST")
    override suspend fun updateProgression(fields: Map<String, Any>): Result<Unit> {
        val current = profileFlow.value ?: UserProfile(userId = LOCAL_UID, displayName = "Caçador Local")
        val updated = current.copy(
            displayName = (fields["displayName"] as? String) ?: current.displayName,
            gold = (fields["gold"] as? Number)?.toLong() ?: current.gold,
            shards = (fields["shards"] as? Number)?.toLong() ?: current.shards,
            selectedHeroId = (fields["selectedHeroId"] as? String) ?: current.selectedHeroId,
            selectedWeaponId = (fields["selectedWeaponId"] as? String) ?: current.selectedWeaponId,
            selectedBiomeId = (fields["selectedBiomeId"] as? Number)?.toInt() ?: current.selectedBiomeId,
            highestUnlockedBiome = (fields["highestUnlockedBiome"] as? Number)?.toInt() ?: current.highestUnlockedBiome,
            hpLevel = (fields["hpLevel"] as? Number)?.toInt() ?: current.hpLevel,
            damageLevel = (fields["damageLevel"] as? Number)?.toInt() ?: current.damageLevel,
            armorLevel = (fields["armorLevel"] as? Number)?.toInt() ?: current.armorLevel,
            speedLevel = (fields["speedLevel"] as? Number)?.toInt() ?: current.speedLevel,
            critLevel = (fields["critLevel"] as? Number)?.toInt() ?: current.critLevel,
            magnetLevel = (fields["magnetLevel"] as? Number)?.toInt() ?: current.magnetLevel,
            unlockedHeroes = (fields["unlockedHeroes"] as? List<String>) ?: current.unlockedHeroes,
            unlockedWeapons = (fields["unlockedWeapons"] as? List<String>) ?: current.unlockedWeapons,
            unlockedRelics = (fields["unlockedRelics"] as? List<String>) ?: current.unlockedRelics,
            claimedAchievements = (fields["claimedAchievements"] as? List<String>) ?: current.claimedAchievements,
            totalKills = (fields["totalKills"] as? Number)?.toLong() ?: current.totalKills,
            totalRuns = (fields["totalRuns"] as? Number)?.toLong() ?: current.totalRuns,
            bestWave = (fields["bestWave"] as? Number)?.toInt() ?: current.bestWave,
            updatedAt = Timestamp.now()
        )
        persistProfile(updated)
        return Result.success(Unit)
    }

    override suspend fun updateSettings(soundEnabled: Boolean, hapticsEnabled: Boolean): Result<Unit> {
        val current = profileFlow.value ?: UserProfile(userId = LOCAL_UID, displayName = "Caçador Local")
        persistProfile(
            current.copy(
                soundEnabled = soundEnabled,
                hapticsEnabled = hapticsEnabled,
                updatedAt = Timestamp.now()
            )
        )
        return Result.success(Unit)
    }

    override suspend fun saveCompletedRun(
        currentProfile: UserProfile,
        biomeId: Int,
        heroId: String,
        weaponId: String,
        wavesCleared: Int,
        bossDefeated: Boolean,
        victory: Boolean,
        levelReached: Int,
        kills: Int,
        goldEarned: Int,
        shardsEarned: Int,
        durationSeconds: Int,
        evolvedSkills: List<String>
    ): Result<Unit> {
        val safeBiome = biomeId.coerceIn(1, 5)
        val nextUnlockedBiome = if (bossDefeated && safeBiome >= currentProfile.highestUnlockedBiome) {
            (safeBiome + 1).coerceAtMost(5)
        } else {
            currentProfile.highestUnlockedBiome.coerceIn(1, 5)
        }

        val updatedProfile = currentProfile.copy(
            gold = (currentProfile.gold + goldEarned).coerceAtMost(100000000L),
            shards = (currentProfile.shards + shardsEarned).coerceAtMost(10000000L),
            highestUnlockedBiome = nextUnlockedBiome,
            totalKills = (currentProfile.totalKills + kills).coerceAtMost(100000000L),
            totalRuns = (currentProfile.totalRuns + 1L).coerceAtMost(1000000L),
            bestWave = maxOf(currentProfile.bestWave, wavesCleared).coerceAtMost(500),
            updatedAt = Timestamp.now()
        )
        persistProfile(updatedProfile)

        val record = RunRecord(
            id = "local_${System.currentTimeMillis()}",
            userId = LOCAL_UID,
            biomeId = safeBiome,
            heroId = heroId,
            weaponId = weaponId,
            wavesCleared = wavesCleared,
            bossDefeated = bossDefeated,
            victory = victory,
            levelReached = levelReached,
            kills = kills,
            goldEarned = goldEarned,
            shardsEarned = shardsEarned,
            durationSeconds = durationSeconds,
            evolvedSkills = evolvedSkills,
            createdAt = Timestamp.now()
        )
        val updatedRuns = (listOf(record) + runsFlow.value).take(20)
        persistRuns(updatedRuns)
        return Result.success(Unit)
    }

    private fun persistProfile(profile: UserProfile) {
        val json = JSONObject().apply {
            put("userId", profile.userId)
            put("displayName", profile.displayName)
            put("gold", profile.gold)
            put("shards", profile.shards)
            put("selectedHeroId", profile.selectedHeroId)
            put("selectedWeaponId", profile.selectedWeaponId)
            put("selectedBiomeId", profile.selectedBiomeId)
            put("highestUnlockedBiome", profile.highestUnlockedBiome)
            put("hpLevel", profile.hpLevel)
            put("damageLevel", profile.damageLevel)
            put("armorLevel", profile.armorLevel)
            put("speedLevel", profile.speedLevel)
            put("critLevel", profile.critLevel)
            put("magnetLevel", profile.magnetLevel)
            put("unlockedHeroes", JSONArray(profile.unlockedHeroes))
            put("unlockedWeapons", JSONArray(profile.unlockedWeapons))
            put("unlockedRelics", JSONArray(profile.unlockedRelics))
            put("claimedAchievements", JSONArray(profile.claimedAchievements))
            put("totalKills", profile.totalKills)
            put("totalRuns", profile.totalRuns)
            put("bestWave", profile.bestWave)
            put("soundEnabled", profile.soundEnabled)
            put("hapticsEnabled", profile.hapticsEnabled)
        }
        prefs.edit().putString(KEY_PROFILE, json.toString()).apply()
        profileFlow.value = profile
    }

    private fun loadProfile(): UserProfile? {
        val raw = prefs.getString(KEY_PROFILE, null) ?: return null
        return try {
            val j = JSONObject(raw)
            UserProfile(
                userId = j.optString("userId", LOCAL_UID),
                displayName = j.optString("displayName", "Caçador Local"),
                gold = j.optLong("gold", 250L),
                shards = j.optLong("shards", 10L),
                selectedHeroId = j.optString("selectedHeroId", "vex"),
                selectedWeaponId = j.optString("selectedWeaponId", "jade_axe"),
                selectedBiomeId = j.optInt("selectedBiomeId", 1).coerceIn(1, 5),
                highestUnlockedBiome = j.optInt("highestUnlockedBiome", 1).coerceIn(1, 5),
                hpLevel = j.optInt("hpLevel", 0),
                damageLevel = j.optInt("damageLevel", 0),
                armorLevel = j.optInt("armorLevel", 0),
                speedLevel = j.optInt("speedLevel", 0),
                critLevel = j.optInt("critLevel", 0),
                magnetLevel = j.optInt("magnetLevel", 0),
                unlockedHeroes = jsonToStringList(j.optJSONArray("unlockedHeroes"), listOf("vex")),
                unlockedWeapons = jsonToStringList(j.optJSONArray("unlockedWeapons"), listOf("jade_axe")),
                unlockedRelics = jsonToStringList(j.optJSONArray("unlockedRelics"), emptyList()),
                claimedAchievements = jsonToStringList(j.optJSONArray("claimedAchievements"), emptyList()),
                totalKills = j.optLong("totalKills", 0L),
                totalRuns = j.optLong("totalRuns", 0L),
                bestWave = j.optInt("bestWave", 0),
                soundEnabled = j.optBoolean("soundEnabled", true),
                hapticsEnabled = j.optBoolean("hapticsEnabled", true)
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun persistRuns(runs: List<RunRecord>) {
        val arr = JSONArray()
        for (r in runs) {
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("biomeId", r.biomeId)
                    put("heroId", r.heroId)
                    put("weaponId", r.weaponId)
                    put("wavesCleared", r.wavesCleared)
                    put("bossDefeated", r.bossDefeated)
                    put("victory", r.victory)
                    put("levelReached", r.levelReached)
                    put("kills", r.kills)
                    put("goldEarned", r.goldEarned)
                    put("shardsEarned", r.shardsEarned)
                    put("durationSeconds", r.durationSeconds)
                    put("evolvedSkills", JSONArray(r.evolvedSkills))
                }
            )
        }
        prefs.edit().putString(KEY_RUNS, arr.toString()).apply()
        runsFlow.value = runs
    }

    private fun loadRuns(): List<RunRecord> {
        val raw = prefs.getString(KEY_RUNS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { idx ->
                val j = arr.getJSONObject(idx)
                RunRecord(
                    id = j.optString("id", "local_$idx"),
                    userId = LOCAL_UID,
                    biomeId = j.optInt("biomeId", 1),
                    heroId = j.optString("heroId", "vex"),
                    weaponId = j.optString("weaponId", "jade_axe"),
                    wavesCleared = j.optInt("wavesCleared", 0),
                    bossDefeated = j.optBoolean("bossDefeated", false),
                    victory = j.optBoolean("victory", false),
                    levelReached = j.optInt("levelReached", 1),
                    kills = j.optInt("kills", 0),
                    goldEarned = j.optInt("goldEarned", 0),
                    shardsEarned = j.optInt("shardsEarned", 0),
                    durationSeconds = j.optInt("durationSeconds", 0),
                    evolvedSkills = jsonToStringList(j.optJSONArray("evolvedSkills"), emptyList())
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun jsonToStringList(arr: JSONArray?, fallback: List<String>): List<String> {
        if (arr == null || arr.length() == 0) return fallback
        return List(arr.length()) { arr.optString(it) }.filter { it.isNotEmpty() }.ifEmpty { fallback }
    }

    companion object {
        private const val PREFS_NAME = "shadow_rift_local_guest"
        private const val KEY_PROFILE = "profile_json"
        private const val KEY_RUNS = "runs_json"
        private const val LOCAL_UID = "local_guest"
    }
}
