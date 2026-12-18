package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class GameRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Usuário precisa estar autenticado com Google.")
    }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "UID autenticado diverge do perfil solicitado." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeRecentRuns(userId: String): Flow<List<RunRecord>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "UID autenticado diverge das partidas solicitadas." }
        val path = "users/$uid/runs"
        emitAll(
            db.collection("users").document(uid).collection("runs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RunRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureProfileInitialized(displayName: String?): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val cleanName = displayName?.trim()?.take(60)
                    ?.takeIf { it.isNotEmpty() } ?: "Caçador Rúnico"
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "gold" to 250L,
                    "shards" to 10L,
                    "selectedHeroId" to "vex",
                    "selectedWeaponId" to "jade_axe",
                    "selectedBiomeId" to 1,
                    "highestUnlockedBiome" to 1,
                    "hpLevel" to 0,
                    "damageLevel" to 0,
                    "armorLevel" to 0,
                    "speedLevel" to 0,
                    "critLevel" to 0,
                    "magnetLevel" to 0,
                    "unlockedHeroes" to listOf("vex"),
                    "unlockedWeapons" to listOf("jade_axe"),
                    "unlockedRelics" to emptyList<String>(),
                    "claimedAchievements" to emptyList<String>(),
                    "totalKills" to 0L,
                    "totalRuns" to 0L,
                    "bestWave" to 0,
                    "soundEnabled" to true,
                    "hapticsEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProgression(fields: Map<String, Any>): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val safePayload = HashMap(fields).apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.update(safePayload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSettings(soundEnabled: Boolean, hapticsEnabled: Boolean): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "soundEnabled" to soundEnabled,
                    "hapticsEnabled" to hapticsEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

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
    ): Result<Unit> {
        var docPath = "users/unauthenticated/runs"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val runRef = userRef.collection("runs").document()
            docPath = runRef.path

            val safeBiome = biomeId.coerceIn(1, 5)
            val safeWaves = wavesCleared.coerceIn(0, 100)
            val safeLevel = levelReached.coerceIn(1, 100)
            val safeKills = kills.coerceIn(0, 100000)
            val safeGold = goldEarned.coerceIn(0, 1000000)
            val safeShards = shardsEarned.coerceIn(0, 100000)
            val safeDuration = durationSeconds.coerceIn(0, 86400)
            val safeEvolved = evolvedSkills.take(12).map { it.take(48) }

            val runPayload = mapOf(
                "userId" to uid,
                "biomeId" to safeBiome,
                "heroId" to heroId.take(40),
                "weaponId" to weaponId.take(40),
                "wavesCleared" to safeWaves,
                "bossDefeated" to bossDefeated,
                "victory" to victory,
                "levelReached" to safeLevel,
                "kills" to safeKills,
                "goldEarned" to safeGold,
                "shardsEarned" to safeShards,
                "durationSeconds" to safeDuration,
                "evolvedSkills" to safeEvolved,
                "createdAt" to FieldValue.serverTimestamp()
            )

            val nextUnlockedBiome = if (bossDefeated && safeBiome >= currentProfile.highestUnlockedBiome) {
                (safeBiome + 1).coerceAtMost(5)
            } else {
                currentProfile.highestUnlockedBiome.coerceIn(1, 5)
            }

            val profileUpdate = mapOf(
                "gold" to (currentProfile.gold + safeGold).coerceAtMost(100000000L),
                "shards" to (currentProfile.shards + safeShards).coerceAtMost(10000000L),
                "highestUnlockedBiome" to nextUnlockedBiome,
                "totalKills" to (currentProfile.totalKills + safeKills).coerceAtMost(100000000L),
                "totalRuns" to (currentProfile.totalRuns + 1L).coerceAtMost(1000000L),
                "bestWave" to maxOf(currentProfile.bestWave, safeWaves).coerceAtMost(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(runRef, runPayload)
            batch.update(userRef, profileUpdate)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
