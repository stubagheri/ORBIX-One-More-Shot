package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.ThemeMode
import com.example.ui.components.AchievementsBottomSheet
import com.example.ui.components.SettingsBottomSheet
import com.example.ui.screens.GameplayScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.theme.OrbixTheme
import com.example.viewmodel.AppScreen
import com.example.viewmodel.MenuModal
import com.example.viewmodel.OrbixViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OrbixRootApp(
                onUpdateSystemBars = { isDark ->
                    enableEdgeToEdge(
                        statusBarStyle = if (isDark) {
                            SystemBarStyle.dark(Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                        },
                        navigationBarStyle = if (isDark) {
                            SystemBarStyle.dark(Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                        }
                    )
                }
            )
        }
    }
}

@Composable
fun OrbixRootApp(
    viewModel: OrbixViewModel = viewModel(),
    onUpdateSystemBars: (Boolean) -> Unit = {}
) {
    val progress by viewModel.userProgress.collectAsStateWithLifecycle()
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val sessionMeta by viewModel.sessionMeta.collectAsStateWithLifecycle()
    val gameState by viewModel.gameState.collectAsStateWithLifecycle()

    val systemIsDark = isSystemInDarkTheme()
    val isDarkTheme = when (progress.themeMode) {
        ThemeMode.SYSTEM -> systemIsDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    LaunchedEffect(isDarkTheme) {
        onUpdateSystemBars(isDarkTheme)
    }

    OrbixTheme(darkTheme = isDarkTheme) {
        Crossfade(
            targetState = currentScreen,
            animationSpec = tween(durationMillis = 260),
            label = "screenCrossfade"
        ) { screen ->
            when (screen) {
                AppScreen.MENU -> {
                    MainMenuScreen(
                        progress = progress,
                        isDarkTheme = isDarkTheme,
                        onPlayClick = { viewModel.startStandardGame() },
                        onDailyChallengeClick = { viewModel.startDailyChallenge() },
                        onOpenSettings = { viewModel.openModal(MenuModal.SETTINGS) },
                        onOpenAchievements = { viewModel.openModal(MenuModal.ACHIEVEMENTS) },
                        onToggleTheme = { viewModel.cycleQuickTheme(isDarkTheme) }
                    )
                }

                AppScreen.GAME -> {
                    GameplayScreen(
                        frameState = gameState,
                        bestScore = progress.bestScore,
                        currentStreak = sessionMeta.currentStreak,
                        isNewBest = sessionMeta.isNewBest,
                        onTapToShoot = { viewModel.onScreenTapToShoot() },
                        onFrame = { dt -> viewModel.onFrame(dt) },
                        onPause = { viewModel.pauseGame() },
                        onResume = { viewModel.resumeGame() },
                        onRetry = { viewModel.retryCurrentLevel() },
                        onNextLevel = { viewModel.advanceToNextLevel() },
                        onHome = { viewModel.returnToMenu() }
                    )
                }
            }
        }

        when (sessionMeta.activeModal) {
            MenuModal.SETTINGS -> {
                SettingsBottomSheet(
                    progress = progress,
                    onSelectTheme = { viewModel.setThemeMode(it) },
                    onToggleSound = { viewModel.setSoundEnabled(it) },
                    onToggleVibration = { viewModel.setVibrationEnabled(it) },
                    onResetProgress = { viewModel.resetProgress() },
                    onDismiss = { viewModel.dismissModal() }
                )
            }

            MenuModal.ACHIEVEMENTS -> {
                AchievementsBottomSheet(
                    unlockedIds = progress.unlockedAchievements,
                    onDismiss = { viewModel.dismissModal() }
                )
            }

            null -> Unit
        }
    }
}
