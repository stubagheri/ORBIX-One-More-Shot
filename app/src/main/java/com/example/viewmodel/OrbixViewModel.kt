package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundAndHapticManager
import com.example.data.OrbixPreferencesRepository
import com.example.data.OrbixUserProgress
import com.example.game.EngineStepEvent
import com.example.game.GameFrameState
import com.example.game.GamePhase
import com.example.game.LevelGenerator
import com.example.game.OrbixEngine
import com.example.game.OrbixPhysics
import com.example.game.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppScreen {
    MENU,
    GAME
}

data class GameSessionUiMeta(
    val currentStreak: Int = 0,
    val isNewBest: Boolean = false,
    val activeModal: MenuModal? = null
)

enum class MenuModal {
    SETTINGS,
    ACHIEVEMENTS
}

class OrbixViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = OrbixPreferencesRepository(application)
    private val audioHaptics = SoundAndHapticManager(application)

    val userProgress: StateFlow<OrbixUserProgress> = repository.progressFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = OrbixUserProgress()
        )

    private val _currentScreen = MutableStateFlow(AppScreen.MENU)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _sessionMeta = MutableStateFlow(GameSessionUiMeta())
    val sessionMeta: StateFlow<GameSessionUiMeta> = _sessionMeta.asStateFlow()

    private val _gameState = MutableStateFlow(
        OrbixEngine.createInitialState(LevelGenerator.generateLevel(1), carriedRunScore = 0)
    )
    val gameState: StateFlow<GameFrameState> = _gameState.asStateFlow()

    private var lastTapNanos: Long = 0L
    private var bestScoreAtRunStart: Int = 0

    init {
        viewModelScope.launch {
            userProgress.collect { progress ->
                audioHaptics.soundEnabled = progress.soundEnabled
                audioHaptics.vibrationEnabled = progress.vibrationEnabled
            }
        }
    }

    fun startStandardGame() {
        val level = userProgress.value.currentLevel
        bestScoreAtRunStart = userProgress.value.bestScore
        _sessionMeta.update {
            it.copy(
                currentStreak = 0,
                isNewBest = false,
                activeModal = null
            )
        }
        _gameState.value = OrbixEngine.createInitialState(
            config = LevelGenerator.generateLevel(level),
            carriedRunScore = 0
        )
        _currentScreen.value = AppScreen.GAME
    }

    fun startDailyChallenge() {
        val dateKey = LevelGenerator.todayKey()
        bestScoreAtRunStart = userProgress.value.bestScore
        _sessionMeta.update {
            it.copy(
                currentStreak = 0,
                isNewBest = false,
                activeModal = null
            )
        }
        _gameState.value = OrbixEngine.createInitialState(
            config = LevelGenerator.generateDailyChallenge(dateKey),
            carriedRunScore = 0
        )
        _currentScreen.value = AppScreen.GAME
    }

    fun onScreenTapToShoot() {
        val now = System.nanoTime()
        if (now - lastTapNanos < OrbixPhysics.MIN_TAP_INTERVAL_NANOS) return

        val current = _gameState.value
        if (current.phase != GamePhase.PLAYING) return
        if (current.flyingPin != null || current.remainingPins <= 0) return

        lastTapNanos = now
        audioHaptics.onTap()
        _gameState.value = OrbixEngine.launchPin(current)
    }

    fun onFrame(deltaSec: Float) {
        val current = _gameState.value
        if (_currentScreen.value != AppScreen.GAME) return

        val result = OrbixEngine.step(current, deltaSec)
        _gameState.value = result.state

        if (result.events.isNotEmpty()) {
            handleEngineEvents(result.state, result.events)
        }
    }

    private fun handleEngineEvents(state: GameFrameState, events: List<EngineStepEvent>) {
        for (event in events) {
            when (event) {
                EngineStepEvent.PinAttached -> {
                    audioHaptics.onAttach()
                    val reachedNewBest = state.runScore > bestScoreAtRunStart && state.runScore > 0
                    if (reachedNewBest) {
                        _sessionMeta.update { it.copy(isNewBest = true) }
                    }
                    viewModelScope.launch {
                        repository.recordPinAttached(state.runScore)
                    }
                }

                EngineStepEvent.CollisionDetected -> {
                    audioHaptics.onGameOver()
                    _sessionMeta.update { it.copy(currentStreak = 0) }
                }

                EngineStepEvent.LevelCleared -> {
                    audioHaptics.onLevelClear()
                    val config = state.levelConfig
                    if (config.isDaily && config.dailyDateKey != null) {
                        viewModelScope.launch {
                            repository.recordDailyCleared(config.dailyDateKey, state.runScore)
                        }
                    } else {
                        val newStreak = _sessionMeta.value.currentStreak + 1
                        _sessionMeta.update { it.copy(currentStreak = newStreak) }
                        viewModelScope.launch {
                            repository.recordLevelCleared(
                                clearedLevel = config.levelNumber,
                                runScore = state.runScore,
                                currentStreak = newStreak
                            )
                        }
                    }
                }

                EngineStepEvent.DirectionShifted -> {
                    // Subtle feedback without distracting sound
                }
            }
        }
    }

    fun advanceToNextLevel() {
        val current = _gameState.value
        if (current.levelConfig.isDaily) {
            returnToMenu()
            return
        }
        val nextLevelNum = current.levelConfig.levelNumber + 1
        _gameState.value = OrbixEngine.createInitialState(
            config = LevelGenerator.generateLevel(nextLevelNum),
            carriedRunScore = current.runScore
        )
    }

    fun retryCurrentLevel() {
        val current = _gameState.value
        val config = if (current.levelConfig.isDaily) {
            LevelGenerator.generateDailyChallenge(current.levelConfig.dailyDateKey ?: LevelGenerator.todayKey())
        } else {
            LevelGenerator.generateLevel(current.levelConfig.levelNumber)
        }
        bestScoreAtRunStart = userProgress.value.bestScore
        _sessionMeta.update { it.copy(isNewBest = false, currentStreak = 0) }
        _gameState.value = OrbixEngine.createInitialState(
            config = config,
            carriedRunScore = 0
        )
    }

    fun pauseGame() {
        val current = _gameState.value
        if (current.phase == GamePhase.PLAYING) {
            _gameState.value = current.copy(phase = GamePhase.PAUSED)
        }
    }

    fun resumeGame() {
        val current = _gameState.value
        if (current.phase == GamePhase.PAUSED) {
            _gameState.value = current.copy(phase = GamePhase.PLAYING)
        }
    }

    fun returnToMenu() {
        _currentScreen.value = AppScreen.MENU
        _sessionMeta.update { it.copy(activeModal = null) }
    }

    fun openModal(modal: MenuModal) {
        _sessionMeta.update { it.copy(activeModal = modal) }
    }

    fun dismissModal() {
        _sessionMeta.update { it.copy(activeModal = null) }
    }

    fun cycleQuickTheme(currentlyDark: Boolean) {
        val nextMode = if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK
        setThemeMode(nextMode)
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setSoundEnabled(enabled)
        }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setVibrationEnabled(enabled)
        }
    }

    fun resetProgress() {
        viewModelScope.launch {
            repository.resetProgress()
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioHaptics.release()
    }
}
