package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GameCatalog
import com.example.data.ProgressionStore
import com.example.data.RunRecord
import com.example.data.StatUpgradeType
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.engine.RunEndSummary
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProgressionViewModel(
    private val store: ProgressionStore,
    private val initialDisplayName: String?
) : ViewModel() {

    val isCloudBacked: Boolean = store.isCloudBacked

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _cloudSaveStatus = MutableStateFlow<String?>(null)
    val cloudSaveStatus: StateFlow<String?> = _cloudSaveStatus.asStateFlow()

    val profileState: StateFlow<UiState<UserProfile>> = store.observeProfile()
        .map<UserProfile?, UiState<UserProfile>> { profile ->
            if (profile != null) UiState.Success(profile)
            else UiState.Loading
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing profile", root)
            emit(UiState.Error(root.message ?: "Erro ao carregar perfil na nuvem."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val recentRuns: StateFlow<List<RunRecord>> = store.observeRecentRuns()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing recent runs", firestoreError ?: error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch {
            val result = store.ensureProfileInitialized(initialDisplayName)
            result.onFailure {
                _toastMessage.value = "Não foi possível inicializar seu perfil."
            }
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    private fun currentProfile(): UserProfile? =
        (profileState.value as? UiState.Success)?.data

    fun upgradeStat(type: StatUpgradeType) {
        val profile = currentProfile() ?: return
        val curLv = profile.statLevel(type)
        if (curLv >= 20) {
            _toastMessage.value = "${type.title} já está no nível máximo!"
            return
        }
        val cost = type.costForNextLevel(curLv).toLong()
        if (profile.gold < cost) {
            _toastMessage.value = "Ouro Rúnico insuficiente ($cost necessário)."
            return
        }
        viewModelScope.launch {
            val result = store.updateProgression(
                mapOf(
                    "gold" to (profile.gold - cost),
                    type.fieldName to (curLv + 1)
                )
            )
            result.onSuccess {
                _toastMessage.value = "${type.title} aprimorado para Nv.${curLv + 1}!"
            }.onFailure {
                _toastMessage.value = "Falha ao salvar melhoria."
            }
        }
    }

    fun unlockOrSelectHero(heroId: String) {
        val profile = currentProfile() ?: return
        val hero = GameCatalog.heroById(heroId)
        if (profile.unlockedHeroes.contains(hero.id)) {
            if (profile.selectedHeroId == hero.id) return
            viewModelScope.launch {
                store.updateProgression(mapOf("selectedHeroId" to hero.id))
                    .onSuccess { _toastMessage.value = "Herói ${hero.name} selecionado!" }
                    .onFailure { _toastMessage.value = "Erro ao selecionar herói." }
            }
            return
        }
        if (profile.gold < hero.unlockGold || profile.shards < hero.unlockShards) {
            _toastMessage.value = "Necessário ${hero.unlockGold} Ouro e ${hero.unlockShards} Fragmentos."
            return
        }
        viewModelScope.launch {
            val updated = (profile.unlockedHeroes + hero.id).distinct().take(12)
            store.updateProgression(
                mapOf(
                    "gold" to (profile.gold - hero.unlockGold),
                    "shards" to (profile.shards - hero.unlockShards),
                    "unlockedHeroes" to updated,
                    "selectedHeroId" to hero.id
                )
            ).onSuccess {
                _toastMessage.value = "${hero.name} desbloqueado e equipado!"
            }.onFailure {
                _toastMessage.value = "Falha ao desbloquear herói."
            }
        }
    }

    fun unlockOrSelectWeapon(weaponId: String) {
        val profile = currentProfile() ?: return
        val weapon = GameCatalog.weaponById(weaponId)
        if (profile.unlockedWeapons.contains(weapon.id)) {
            if (profile.selectedWeaponId == weapon.id) return
            viewModelScope.launch {
                store.updateProgression(mapOf("selectedWeaponId" to weapon.id))
                    .onSuccess { _toastMessage.value = "${weapon.name} equipado!" }
                    .onFailure { _toastMessage.value = "Erro ao equipar arma." }
            }
            return
        }
        if (profile.gold < weapon.unlockGold) {
            _toastMessage.value = "Necessário ${weapon.unlockGold} Ouro Rúnico."
            return
        }
        viewModelScope.launch {
            val updated = (profile.unlockedWeapons + weapon.id).distinct().take(20)
            store.updateProgression(
                mapOf(
                    "gold" to (profile.gold - weapon.unlockGold),
                    "unlockedWeapons" to updated,
                    "selectedWeaponId" to weapon.id
                )
            ).onSuccess {
                _toastMessage.value = "${weapon.name} desbloqueado!"
            }.onFailure {
                _toastMessage.value = "Falha ao desbloquear arma."
            }
        }
    }

    fun unlockRelic(relicId: String) {
        val profile = currentProfile() ?: return
        val relic = GameCatalog.relicById(relicId) ?: return
        if (profile.unlockedRelics.contains(relic.id)) return
        if (profile.shards < relic.unlockShards) {
            _toastMessage.value = "Necessário ${relic.unlockShards} Fragmentos Sombrios."
            return
        }
        viewModelScope.launch {
            val updated = (profile.unlockedRelics + relic.id).distinct().take(24)
            store.updateProgression(
                mapOf(
                    "shards" to (profile.shards - relic.unlockShards),
                    "unlockedRelics" to updated
                )
            ).onSuccess {
                _toastMessage.value = "Relíquia ${relic.name} desbloqueada!"
            }.onFailure {
                _toastMessage.value = "Falha ao desbloquear relíquia."
            }
        }
    }

    fun selectBiome(biomeId: Int) {
        val profile = currentProfile() ?: return
        if (biomeId !in 1..profile.highestUnlockedBiome) {
            _toastMessage.value = "Derrote o chefe da Área ${biomeId - 1} para desbloquear!"
            return
        }
        if (profile.selectedBiomeId == biomeId) return
        val biome = GameCatalog.biomeById(biomeId)
        viewModelScope.launch {
            store.updateProgression(mapOf("selectedBiomeId" to biomeId))
                .onSuccess { _toastMessage.value = "Bioma alterado: ${biome.name}" }
                .onFailure { _toastMessage.value = "Erro ao trocar de bioma." }
        }
    }

    fun claimAchievement(achievementId: String) {
        val profile = currentProfile() ?: return
        if (profile.claimedAchievements.contains(achievementId)) return
        val ach = GameCatalog.achievements.firstOrNull { it.id == achievementId } ?: return
        val (cur, target) = ach.progressProvider(profile)
        if (cur < target) return

        viewModelScope.launch {
            val updated = (profile.claimedAchievements + ach.id).distinct().take(32)
            store.updateProgression(
                mapOf(
                    "gold" to (profile.gold + ach.rewardGold).coerceAtMost(100000000L),
                    "shards" to (profile.shards + ach.rewardShards).coerceAtMost(10000000L),
                    "claimedAchievements" to updated
                )
            ).onSuccess {
                _toastMessage.value = "Conquista resgatada: +${ach.rewardGold} Ouro e +${ach.rewardShards} Frag!"
            }.onFailure {
                _toastMessage.value = "Falha ao resgatar conquista."
            }
        }
    }

    fun updateSettings(soundEnabled: Boolean, hapticsEnabled: Boolean) {
        viewModelScope.launch {
            store.updateSettings(soundEnabled, hapticsEnabled)
                .onFailure { _toastMessage.value = "Erro ao salvar preferências." }
        }
    }

    fun recordCompletedRun(summary: RunEndSummary) {
        val profile = currentProfile() ?: return
        _cloudSaveStatus.value = if (isCloudBacked) "Salvando progresso na nuvem…" else "Salvando progresso local…"
        viewModelScope.launch {
            val result = store.saveCompletedRun(
                currentProfile = profile,
                biomeId = summary.biomeId,
                heroId = summary.heroId,
                weaponId = summary.weaponId,
                wavesCleared = summary.wavesCleared,
                bossDefeated = summary.bossDefeated,
                victory = summary.victory,
                levelReached = summary.levelReached,
                kills = summary.kills,
                goldEarned = summary.goldEarned,
                shardsEarned = summary.shardsEarned,
                durationSeconds = summary.durationSeconds,
                evolvedSkills = summary.evolvedSkills
            )
            result.onSuccess {
                _cloudSaveStatus.value = if (isCloudBacked) "Progresso salvo na nuvem!" else "Progresso salvo no aparelho!"
            }.onFailure {
                _cloudSaveStatus.value = "Erro ao salvar progresso."
            }
        }
    }

    fun clearCloudSaveStatus() {
        _cloudSaveStatus.value = null
    }

    fun hasClaimableAchievements(profile: UserProfile): Boolean {
        return GameCatalog.achievements.any { ach ->
            !profile.claimedAchievements.contains(ach.id) &&
                ach.progressProvider(profile).let { (c, t) -> c >= t }
        }
    }

    private companion object {
        const val TAG = "ProgressionVM"
    }
}
