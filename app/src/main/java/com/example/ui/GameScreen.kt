package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.signOutGoogle
import com.example.engine.HudSnapshot
import com.example.engine.RoguelikeEngine
import com.example.engine.ShadowRiftGlRenderer
import com.example.engine.ShadowRiftGlSurfaceView
import com.example.engine.SoundFeedback
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.RunicEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.ProgressionViewModel
import kotlinx.coroutines.delay
import kotlin.math.hypot

private enum class ActiveModal {
    NONE,
    SETTINGS,
    SHOP,
    LOADOUT,
    EVENTS
}

@Composable
fun GameScreen(
    viewModel: ProgressionViewModel,
    userEmail: String?,
    isGuestMode: Boolean = false,
    onExitGuestMode: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val profileUiState by viewModel.profileState.collectAsStateWithLifecycle()
    val recentRuns by viewModel.recentRuns.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val cloudSaveStatus by viewModel.cloudSaveStatus.collectAsStateWithLifecycle()

    val feedback = remember(context) { SoundFeedback(context) }
    val engine = remember(feedback) { RoguelikeEngine(feedback) }

    var hudSnapshot by remember { mutableStateOf(engine.buildHudSnapshot()) }
    val renderer = remember(engine) {
        ShadowRiftGlRenderer(engine) {
            hudSnapshot = engine.buildHudSnapshot()
        }
    }

    var glViewRef by remember { mutableStateOf<ShadowRiftGlSurfaceView?>(null) }
    var activeModal by remember { mutableStateOf(ActiveModal.NONE) }
    var loadoutInitialTab by remember { mutableIntStateOf(0) }
    var initializedProfileKey by remember { mutableStateOf<String?>(null) }
    var savedRunSummaryRef by remember { mutableStateOf<com.example.engine.RunEndSummary?>(null) }

    // Virtual joystick UI state
    var joystickActive by remember { mutableStateOf(false) }
    var joystickOrigin by remember { mutableStateOf(Offset.Zero) }
    var joystickThumb by remember { mutableStateOf(Offset.Zero) }
    val maxJoyRadiusPx = with(LocalDensity.current) { 56.dp.toPx() }

    DisposableEffect(lifecycleOwner, glViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glViewRef?.onResume()
                Lifecycle.Event.ON_PAUSE -> glViewRef?.onPause()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            feedback.release()
        }
    }

    // Back button closes active modal cleanly
    BackHandler(enabled = activeModal != ActiveModal.NONE) {
        activeModal = ActiveModal.NONE
    }

    // Auto-clear toast banners
    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(2600L)
            viewModel.clearToast()
        }
    }

    val currentProfile = (profileUiState as? UiState.Success)?.data

    // Re-sync engine whenever user changes hero, weapon, biome, or settings while idle
    LaunchedEffect(
        currentProfile?.selectedHeroId,
        currentProfile?.selectedWeaponId,
        currentProfile?.selectedBiomeId,
        currentProfile?.hpLevel,
        currentProfile?.damageLevel,
        currentProfile?.soundEnabled,
        currentProfile?.hapticsEnabled
    ) {
        val p = currentProfile ?: return@LaunchedEffect
        feedback.soundEnabled = p.soundEnabled
        feedback.hapticsEnabled = p.hapticsEnabled
        val configKey = "${p.selectedHeroId}:${p.selectedWeaponId}:${p.selectedBiomeId}:${p.hpLevel}:${p.damageLevel}:${p.unlockedRelics.size}"
        if (initializedProfileKey == null || (initializedProfileKey != configKey && !engine.waveStarted)) {
            initializedProfileKey = configKey
            engine.configureNewRun(p, autoStartWave = false)
            hudSnapshot = engine.buildHudSnapshot()
        }
    }

    // Pause engine whenever any modal or overlay is open
    LaunchedEffect(activeModal, hudSnapshot.pendingLevelUpChoices.isNotEmpty(), hudSnapshot.runSummary != null) {
        engine.isPaused = activeModal != ActiveModal.NONE ||
            hudSnapshot.pendingLevelUpChoices.isNotEmpty() ||
            hudSnapshot.runSummary != null
    }

    // Auto-save completed run to Firestore once per summary
    LaunchedEffect(hudSnapshot.runSummary) {
        val summary = hudSnapshot.runSummary
        if (summary != null && summary !== savedRunSummaryRef) {
            savedRunSummaryRef = summary
            viewModel.recordCompletedRun(summary)
        }
    }

    when (val state = profileUiState) {
        UiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianDeep),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = RunicEmerald, modifier = Modifier.size(44.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("Carregando sua fenda na nuvem…", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianDeep)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Erro de sincronização", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Spacer(Modifier.height(8.dp))
                    Text(state.message, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { signOutGoogle(credentialManager, scope) }) {
                        Text("Trocar Conta")
                    }
                }
            }
        }
        is UiState.Success -> {
            val profile: UserProfile = state.data
            Box(modifier = Modifier.fillMaxSize()) {
                // 1. Native OpenGL ES 3.0 3D Isometric World Viewport
                AndroidView(
                    factory = { ctx ->
                        ShadowRiftGlSurfaceView(ctx, renderer).also { glViewRef = it }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // 2. Full-Screen Virtual Joystick Drag Layer (beneath interactive HUD buttons)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(activeModal, hudSnapshot.pendingLevelUpChoices.isNotEmpty(), hudSnapshot.runSummary != null) {
                            if (activeModal != ActiveModal.NONE ||
                                hudSnapshot.pendingLevelUpChoices.isNotEmpty() ||
                                hudSnapshot.runSummary != null
                            ) {
                                return@pointerInput
                            }
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                joystickActive = true
                                joystickOrigin = down.position
                                joystickThumb = down.position
                                engine.joyX = 0f
                                engine.joyZ = 0f

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                    if (change == null || !change.pressed) {
                                        joystickActive = false
                                        engine.joyX = 0f
                                        engine.joyZ = 0f
                                        break
                                    }
                                    val delta = change.position - joystickOrigin
                                    val dist = hypot(delta.x, delta.y)
                                    val clamped = if (dist > maxJoyRadiusPx && dist > 0.01f) {
                                        Offset(
                                            delta.x / dist * maxJoyRadiusPx,
                                            delta.y / dist * maxJoyRadiusPx
                                        )
                                    } else {
                                        delta
                                    }
                                    joystickThumb = joystickOrigin + clamped
                                    engine.joyX = (clamped.x / maxJoyRadiusPx).coerceIn(-1f, 1f)
                                    engine.joyZ = (clamped.y / maxJoyRadiusPx).coerceIn(-1f, 1f)
                                }
                            }
                        }
                )

                // 3. 9:16 Roguelike HUD Overlay
                GameHudOverlay(
                    hud = hudSnapshot,
                    profile = profile,
                    hasClaimableAchievements = viewModel.hasClaimableAchievements(profile),
                    joystickActive = joystickActive,
                    joystickOriginPx = joystickOrigin,
                    joystickThumbPx = joystickThumb,
                    onStartWave = { engine.startWaveIfIdle() },
                    onOpenSettings = { activeModal = ActiveModal.SETTINGS },
                    onOpenShop = { activeModal = ActiveModal.SHOP },
                    onOpenLoadout = {
                        loadoutInitialTab = 0
                        activeModal = ActiveModal.LOADOUT
                    },
                    onOpenEvents = { activeModal = ActiveModal.EVENTS },
                    onOpenBiomes = {
                        loadoutInitialTab = 2
                        activeModal = ActiveModal.LOADOUT
                    }
                )

                // 4. Level-Up 3-Choice Selection Modal
                if (hudSnapshot.pendingLevelUpChoices.isNotEmpty() && activeModal == ActiveModal.NONE) {
                    LevelUpOverlay(
                        level = hudSnapshot.level,
                        choices = hudSnapshot.pendingLevelUpChoices,
                        onSelect = { skillId ->
                            engine.selectUpgrade(skillId)
                            hudSnapshot = engine.buildHudSnapshot()
                        }
                    )
                }

                // 5. Run End Summary Overlay
                val summary = hudSnapshot.runSummary
                if (summary != null && activeModal == ActiveModal.NONE) {
                    RunSummaryOverlay(
                        summary = summary,
                        cloudSaveStatus = cloudSaveStatus,
                        onPlayAgain = {
                            savedRunSummaryRef = null
                            viewModel.clearCloudSaveStatus()
                            engine.configureNewRun(profile, autoStartWave = true)
                            hudSnapshot = engine.buildHudSnapshot()
                        },
                        onOpenShop = {
                            activeModal = ActiveModal.SHOP
                        }
                    )
                }

                // 6. Meta-Progression & Settings Modals
                when (activeModal) {
                    ActiveModal.NONE -> {}
                    ActiveModal.SETTINGS -> {
                        SettingsDialog(
                            profile = profile,
                            userEmail = userEmail,
                            isGuestMode = isGuestMode,
                            onDismiss = { activeModal = ActiveModal.NONE },
                            onRestartRun = {
                                savedRunSummaryRef = null
                                viewModel.clearCloudSaveStatus()
                                engine.configureNewRun(profile, autoStartWave = true)
                                hudSnapshot = engine.buildHudSnapshot()
                                activeModal = ActiveModal.NONE
                            },
                            onToggleSound = { enabled ->
                                viewModel.updateSettings(enabled, profile.hapticsEnabled)
                            },
                            onToggleHaptics = { enabled ->
                                viewModel.updateSettings(profile.soundEnabled, enabled)
                            },
                            onSignOut = {
                                activeModal = ActiveModal.NONE
                                if (isGuestMode) {
                                    onExitGuestMode()
                                } else {
                                    signOutGoogle(credentialManager, scope)
                                }
                            }
                        )
                    }
                    ActiveModal.LOADOUT -> {
                        LoadoutAndBiomesSheet(
                            profile = profile,
                            initialTab = loadoutInitialTab,
                            onSelectHero = { viewModel.unlockOrSelectHero(it) },
                            onSelectWeapon = { viewModel.unlockOrSelectWeapon(it) },
                            onSelectBiome = { biomeId ->
                                viewModel.selectBiome(biomeId)
                                if (biomeId <= profile.highestUnlockedBiome) {
                                    savedRunSummaryRef = null
                                    engine.configureNewRun(profile.copy(selectedBiomeId = biomeId), autoStartWave = false)
                                    hudSnapshot = engine.buildHudSnapshot()
                                }
                            },
                            onUnlockRelic = { viewModel.unlockRelic(it) },
                            onClose = { activeModal = ActiveModal.NONE }
                        )
                    }
                    ActiveModal.SHOP -> {
                        PermanentShopSheet(
                            profile = profile,
                            onUpgradeStat = { viewModel.upgradeStat(it) },
                            onClose = { activeModal = ActiveModal.NONE }
                        )
                    }
                    ActiveModal.EVENTS -> {
                        AchievementsAndHistorySheet(
                            profile = profile,
                            recentRuns = recentRuns,
                            onClaimAchievement = { viewModel.claimAchievement(it) },
                            onClose = { activeModal = ActiveModal.NONE }
                        )
                    }
                }

                // 7. Floating Toast Feedback Pill
                AnimatedVisibility(
                    visible = toastMessage != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 16.dp, start = 20.dp, end = 20.dp)
                ) {
                    Surface(
                        color = Color(0xEE141A26),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, RunicEmerald)
                    ) {
                        Text(
                            text = toastMessage.orEmpty(),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }
}
