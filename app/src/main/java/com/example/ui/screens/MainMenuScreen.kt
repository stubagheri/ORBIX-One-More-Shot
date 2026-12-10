package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.OrbixUserProgress
import com.example.game.LevelGenerator
import com.example.ui.theme.LocalOrbixTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MainMenuScreen(
    progress: OrbixUserProgress,
    isDarkTheme: Boolean,
    onPlayClick: () -> Unit,
    onDailyChallengeClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAchievements: () -> Unit,
    onToggleTheme: () -> Unit
) {
    val tokens = LocalOrbixTokens.current
    val todayKey = remember { LevelGenerator.todayKey() }
    val isDailyCompleted = progress.dailyCompletedDate == todayKey

    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        entered = true
    }

    val infiniteTransition = rememberInfiniteTransition(label = "menuOrbRotation")
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbitAngle"
    )

    val playInteraction = remember { MutableInteractionSource() }
    val isPlayPressed by playInteraction.collectIsPressedAsState()
    val playScale = remember { Animatable(1f) }
    LaunchedEffect(isPlayPressed) {
        playScale.animateTo(
            targetValue = if (isPlayPressed) 0.94f else 1f,
            animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Utility Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onOpenAchievements,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("achievements_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = stringResource(R.string.cd_achievements),
                        tint = tokens.gameObject
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("theme_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = stringResource(R.string.cd_theme_toggle),
                            tint = tokens.gameObject
                        )
                    }

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.cd_settings),
                            tint = tokens.gameObject
                        )
                    }
                }
            }

            // Centerpiece: Animated ORBIX Emblem + Wordmark + Primary CTA
            AnimatedVisibility(
                visible = entered,
                enter = fadeIn(tween(420)) + slideInVertically(
                    animationSpec = tween(420, easing = FastOutSlowInEasing),
                    initialOffsetY = { it / 12 }
                )
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Canvas(
                        modifier = Modifier.size(136.dp)
                    ) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val coreR = size.minDimension * 0.19f
                        val orbitR = size.minDimension * 0.42f
                        val headR = size.minDimension * 0.048f

                        if (tokens.isDark) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        tokens.gameObject.copy(alpha = 0.22f),
                                        Color.Transparent
                                    ),
                                    center = center,
                                    radius = coreR * 2.5f
                                ),
                                radius = coreR * 2.5f,
                                center = center
                            )
                        } else {
                            drawCircle(
                                color = tokens.shadowColor,
                                radius = coreR,
                                center = center + Offset(0f, 5f)
                            )
                        }

                        drawCircle(
                            color = tokens.hairline,
                            radius = orbitR,
                            center = center,
                            style = Stroke(width = 1.5f)
                        )

                        val pinAngles = listOf(0f, 60f, 120f, 180f, 240f, 300f)
                        pinAngles.forEach { baseAngle ->
                            val rad = ((baseAngle + orbitAngle) * PI / 180.0).toFloat()
                            val start = Offset(
                                x = center.x + cos(rad) * coreR,
                                y = center.y + sin(rad) * coreR
                            )
                            val end = Offset(
                                x = center.x + cos(rad) * orbitR,
                                y = center.y + sin(rad) * orbitR
                            )
                            drawLine(
                                color = tokens.gameObject,
                                start = start,
                                end = end,
                                strokeWidth = 3f
                            )
                            drawCircle(
                                color = tokens.gameObject,
                                radius = headR,
                                center = end
                            )
                        }

                        drawCircle(
                            color = tokens.gameObject,
                            radius = coreR,
                            center = center
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = stringResource(R.string.brand_title),
                        style = MaterialTheme.typography.displayLarge,
                        color = tokens.gameObject
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = stringResource(R.string.brand_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.mutedInk
                    )

                    Spacer(modifier = Modifier.height(36.dp))

                    // Large Primary PLAY Button
                    Surface(
                        color = tokens.gameObject,
                        contentColor = tokens.onGameObject,
                        shape = RoundedCornerShape(36.dp),
                        shadowElevation = if (tokens.isDark) 0.dp else 6.dp,
                        modifier = Modifier
                            .scale(playScale.value)
                            .widthIn(min = 220.dp)
                            .height(68.dp)
                            .clip(RoundedCornerShape(36.dp))
                            .clickable(
                                interactionSource = playInteraction,
                                indication = null,
                                onClick = onPlayClick
                            )
                            .testTag("play_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 32.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.play_button),
                                style = MaterialTheme.typography.headlineMedium,
                                color = tokens.onGameObject
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Minimal Daily Challenge Pill
                    Surface(
                        onClick = onDailyChallengeClick,
                        shape = RoundedCornerShape(24.dp),
                        color = tokens.surface,
                        border = BorderStroke(1.dp, tokens.hairline),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("daily_challenge_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (isDailyCompleted) {
                                    Icons.Default.CheckCircle
                                } else {
                                    Icons.Default.CalendarToday
                                },
                                contentDescription = null,
                                tint = if (isDailyCompleted) tokens.gameObject else tokens.mutedInk,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(
                                    if (isDailyCompleted) R.string.daily_completed else R.string.daily_challenge
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.gameObject
                            )
                        }
                    }
                }
            }

            // Bottom Minimal Stats Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(tokens.surface)
                    .border(1.dp, tokens.hairline, RoundedCornerShape(20.dp))
                    .padding(vertical = 16.dp, horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MenuStatCell(
                    label = stringResource(R.string.label_best_score),
                    value = progress.bestScore.toString(),
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(width = 1.dp, height = 28.dp)
                        .background(tokens.hairline)
                )
                MenuStatCell(
                    label = stringResource(R.string.label_current_level),
                    value = progress.currentLevel.toString(),
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(width = 1.dp, height = 28.dp)
                        .background(tokens.hairline)
                )
                MenuStatCell(
                    label = stringResource(R.string.label_streak),
                    value = progress.bestStreak.toString(),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MenuStatCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrbixTokens.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = tokens.gameObject
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.mutedInk
        )
    }
}
