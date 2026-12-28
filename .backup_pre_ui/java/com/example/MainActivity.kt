package com.example

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.audio.AudioEngine
import com.example.audio.MusicMode
import com.example.data.GamePreferences
import com.example.data.GameSettings
import com.example.data.SavedProgress
import com.example.game.GameEventListener
import com.example.game.GameHudSnapshot
import com.example.game.GamePhase
import com.example.game.GameSimulation
import com.example.game.ShadowEscapeGameView
import com.example.ui.GameOverOverlay
import com.example.ui.GameplayHudOverlay
import com.example.ui.GoldenOrbEndingOverlay
import com.example.ui.MainMenuOverlay
import com.example.ui.PauseMenuOverlay
import com.example.ui.SettingsOverlay
import com.example.ui.TouchControlsOverlay
import com.example.ui.theme.ShadowEscapeTheme

class MainActivity : ComponentActivity(), GameEventListener {

    private lateinit var prefs: GamePreferences
    private lateinit var audio: AudioEngine
    private lateinit var simulation: GameSimulation

    private var savedProgress by mutableStateOf(SavedProgress())
    private var settings by mutableStateOf(GameSettings())
    private var gameViewRef: ShadowEscapeGameView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        enterImmersiveMode()

        prefs = GamePreferences(this)
        settings = prefs.loadSettings()
        savedProgress = prefs.loadProgress()

        audio = AudioEngine(this).apply {
            updateSettings(settings.musicVolume, settings.sfxVolume, settings.vibrationEnabled)
            setMusicMode(MusicMode.MENU)
            start()
        }

        simulation = GameSimulation(listener = this)

        setContent {
            ShadowEscapeTheme {
                ShadowEscapeApp(
                    simulation = simulation,
                    savedProgress = savedProgress,
                    settings = settings,
                    onAttachGameView = { gameViewRef = it },
                    onStartNewGame = {
                        audio.playUiClick()
                        prefs.clearActiveSave()
                        savedProgress = prefs.loadProgress()
                        audio.setPaused(false)
                        audio.setMusicMode(MusicMode.DARK)
                        simulation.startNewGame()
                    },
                    onContinueGame = {
                        audio.playUiClick()
                        val save = prefs.loadProgress()
                        audio.setPaused(false)
                        audio.setMusicMode(MusicMode.DARK)
                        simulation.continueFromSave(
                            checkpointIndex = save.checkpointIndex,
                            savedCoinIds = save.collectedCoinIds,
                            savedRelicIds = save.collectedRelicIds,
                            savedLives = save.lives,
                            savedElapsed = save.elapsedSeconds
                        )
                    },
                    onPause = {
                        audio.playUiClick()
                        audio.setPaused(true)
                        simulation.setPaused(true)
                    },
                    onResume = {
                        audio.playUiClick()
                        audio.setPaused(false)
                        simulation.setPaused(false)
                    },
                    onRespawnCheckpoint = {
                        audio.playUiClick()
                        audio.setPaused(false)
                        audio.setMusicMode(MusicMode.DARK)
                        simulation.respawnAtCheckpoint()
                    },
                    onMainMenu = {
                        audio.playUiClick()
                        audio.setPaused(false)
                        audio.setMusicMode(MusicMode.MENU)
                        savedProgress = prefs.loadProgress()
                        simulation.returnToMainMenu()
                    },
                    onUpdateSettings = { updated ->
                        settings = updated
                        prefs.saveSettings(updated)
                        audio.updateSettings(updated.musicVolume, updated.sfxVolume, updated.vibrationEnabled)
                    },
                    onResetProgress = {
                        audio.playUiClick()
                        prefs.resetAllProgress()
                        savedProgress = prefs.loadProgress()
                    }
                )
            }
        }
    }

    private fun enterImmersiveMode() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enterImmersiveMode()
    }

    override fun onDestroy() {
        gameViewRef?.stopLoop()
        audio.release()
        super.onDestroy()
    }

    // Hardware keyboard support for desktop/emulator playability
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (simulation.phase != GamePhase.PLAYING) return super.onKeyDown(keyCode, event)
        return when (keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_A -> {
                simulation.input.left = true; true
            }
            KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_D -> {
                simulation.input.right = true; true
            }
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_W -> {
                simulation.input.up = true; true
            }
            KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_S -> {
                simulation.input.down = true; true
            }
            KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_K -> {
                if (event?.repeatCount == 0) simulation.input.jumpPressed = true
                simulation.input.jumpHeld = true
                true
            }
            KeyEvent.KEYCODE_E, KeyEvent.KEYCODE_SHIFT_LEFT -> {
                if (event?.repeatCount == 0) simulation.input.hidePressed = true
                true
            }
            else -> super.onKeyDown(keyCode, event)
        }
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        return when (keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_A -> {
                simulation.input.left = false; true
            }
            KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_D -> {
                simulation.input.right = false; true
            }
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_W -> {
                simulation.input.up = false; true
            }
            KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_S -> {
                simulation.input.down = false; true
            }
            KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_K -> {
                simulation.input.jumpHeld = false; true
            }
            else -> super.onKeyUp(keyCode, event)
        }
    }

    // --- GameEventListener callbacks bridging simulation -> Audio & Persistence ---

    override fun onFootstep() = audio.playFootstep()

    override fun onJump(isDouble: Boolean) {
        if (isDouble) audio.playDoubleJump() else audio.playJump()
    }

    override fun onLand(intensity: Float) = audio.playLand(intensity)

    override fun onCoinCollected(totalCoins: Int) = audio.playCoin()

    override fun onRelicCollected(totalRelics: Int) = audio.playRelic()

    override fun onCheckpointActivated(
        index: Int,
        lives: Int,
        elapsedSeconds: Float,
        coinIds: Set<Int>,
        relicIds: Set<Int>
    ) {
        audio.playCheckpoint()
        prefs.saveCheckpoint(index, coinIds, relicIds, lives, elapsedSeconds)
        savedProgress = prefs.loadProgress()
    }

    override fun onHideChanged(hiding: Boolean) = audio.playHide(hiding)

    override fun onShadowGrowl() = audio.playShadowGrowl()

    override fun onShadowDetect() = audio.playShadowDetect()

    override fun onPlayerDamaged(remainingLives: Int) = audio.playDamage()

    override fun onGameOver() = audio.setMusicMode(MusicMode.SILENT)

    override fun onGoldenOrbActivated() {
        audio.playOrbActivate()
        audio.setMusicMode(MusicMode.EPIC_DAWN)
    }

    override fun onVictoryCompleted(coinCount: Int, relicCount: Int, elapsedSeconds: Float) {
        prefs.recordCompletion(coinCount, relicCount, elapsedSeconds)
        savedProgress = prefs.loadProgress()
    }

    override fun onNearShadowIntensity(intensity: Float) = audio.setNearShadowIntensity(intensity)
}

@Composable
private fun ShadowEscapeApp(
    simulation: GameSimulation,
    savedProgress: SavedProgress,
    settings: GameSettings,
    onAttachGameView: (ShadowEscapeGameView) -> Unit,
    onStartNewGame: () -> Unit,
    onContinueGame: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRespawnCheckpoint: () -> Unit,
    onMainMenu: () -> Unit,
    onUpdateSettings: (GameSettings) -> Unit,
    onResetProgress: () -> Unit
) {
    var hud by remember {
        mutableStateOf(
            simulation.buildSnapshot(
                hasSave = savedProgress.hasSave,
                bestCoins = savedProgress.bestCoins,
                bestRelics = savedProgress.bestRelics,
                bestTimeSeconds = savedProgress.bestTimeSeconds,
                completed = savedProgress.completed
            )
        )
    }
    var showSettings by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    val gameViewHolder = remember { mutableStateOf<ShadowEscapeGameView?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> gameViewHolder.value?.startLoop()
                Lifecycle.Event.ON_PAUSE -> {
                    gameViewHolder.value?.stopLoop()
                    if (simulation.phase == GamePhase.PLAYING) {
                        onPause()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            gameViewHolder.value?.stopLoop()
        }
    }

    BackHandler(enabled = showSettings || hud.phase == GamePhase.PLAYING || hud.phase == GamePhase.PAUSED) {
        when {
            showSettings -> showSettings = false
            hud.phase == GamePhase.PLAYING -> onPause()
            hud.phase == GamePhase.PAUSED -> onResume()
        }
    }

    val mergedHud = hud.copy(
        hasSave = savedProgress.hasSave,
        bestCoins = savedProgress.bestCoins,
        bestRelics = savedProgress.bestRelics,
        bestTimeSeconds = savedProgress.bestTimeSeconds,
        gameCompleted = savedProgress.completed
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Hardware-accelerated native Android Canvas game world always alive behind menus
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                ShadowEscapeGameView(
                    context = ctx,
                    simulation = simulation,
                    onHudSnapshot = { snap -> hud = snap }
                ).also { gv ->
                    gameViewHolder.value = gv
                    onAttachGameView(gv)
                    gv.startLoop()
                }
            }
        )

        when (mergedHud.phase) {
            GamePhase.MAIN_MENU -> {
                if (!showSettings) {
                    MainMenuOverlay(
                        hud = mergedHud,
                        onContinue = onContinueGame,
                        onNewGame = onStartNewGame,
                        onOpenSettings = { showSettings = true }
                    )
                }
            }

            GamePhase.PLAYING -> {
                GameplayHudOverlay(
                    hud = mergedHud,
                    onPause = onPause
                )
                TouchControlsOverlay(
                    input = simulation.input,
                    canHide = mergedHud.canHide,
                    isHidden = mergedHud.isHidden,
                    canClimb = mergedHud.canClimb,
                    showLabels = settings.showControlLabels
                )
            }

            GamePhase.PAUSED -> {
                GameplayHudOverlay(hud = mergedHud, onPause = {})
                if (!showSettings) {
                    PauseMenuOverlay(
                        hud = mergedHud,
                        onResume = onResume,
                        onCheckpoint = onRespawnCheckpoint,
                        onRestart = onStartNewGame,
                        onSettings = { showSettings = true },
                        onMainMenu = onMainMenu
                    )
                }
            }

            GamePhase.GAME_OVER -> {
                GameOverOverlay(
                    hud = mergedHud,
                    onRetryCheckpoint = onRespawnCheckpoint,
                    onRestart = onStartNewGame,
                    onMainMenu = onMainMenu
                )
            }

            GamePhase.ENDING, GamePhase.VICTORY -> {
                GoldenOrbEndingOverlay(
                    hud = mergedHud,
                    onPlayAgain = onStartNewGame,
                    onMainMenu = onMainMenu
                )
            }
        }

        if (showSettings) {
            SettingsOverlay(
                settings = settings,
                onUpdateSettings = onUpdateSettings,
                onResetProgress = onResetProgress,
                onClose = { showSettings = false }
            )
        }
    }
}
