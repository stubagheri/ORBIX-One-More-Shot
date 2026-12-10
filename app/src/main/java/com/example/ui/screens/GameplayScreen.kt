package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.R
import com.example.game.GameFrameState
import com.example.game.GamePhase
import com.example.game.OrbixPhysics
import com.example.game.RotationPattern
import com.example.ui.components.OrbixShareHelper
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalOrbixTokens
import com.example.ui.theme.SpaceGroteskFamily
import kotlinx.coroutines.isActive
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun GameplayScreen(
    frameState: GameFrameState,
    bestScore: Int,
    currentStreak: Int,
    isNewBest: Boolean,
    onTapToShoot: () -> Unit,
    onFrame: (Float) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onNextLevel: () -> Unit,
    onHome: () -> Unit
) {
    val tokens = LocalOrbixTokens.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Pause automatically when app goes to background
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                onPause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Android hardware/gesture back button handling
    BackHandler {
        when (frameState.phase) {
            GamePhase.PLAYING -> onPause()
            GamePhase.PAUSED -> onResume()
            GamePhase.GAME_OVER, GamePhase.LEVEL_CLEARED -> onHome()
        }
    }

    // VSYNC-locked 60/120 FPS loop
    LaunchedEffect(frameState.phase != GamePhase.PAUSED) {
        if (frameState.phase == GamePhase.PAUSED) return@LaunchedEffect
        var lastNanos = 0L
        while (isActive) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val deltaSec = (frameNanos - lastNanos) / 1_000_000_000f
                    onFrame(deltaSec)
                }
                lastNanos = frameNanos
            }
        }
    }

    val totalPins = frameState.levelConfig.pinsToShoot.coerceAtLeast(1)
    val attachedCount = frameState.attachedPlayerPinsThisLevel
    val progressRatio by animateFloatAsState(
        targetValue = (attachedCount.toFloat() / totalPins.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "levelProgress"
    )

    val textMeasurer = rememberTextMeasurer()
    val pinLabelCache = remember { mutableStateMapOf<String, TextLayoutResult>() }
    val coreTextStyle = remember(tokens.onGameObject) {
        TextStyle(
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            color = tokens.onGameObject
        )
    }
    val pinTextStyle = remember(tokens.onGameObject) {
        TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = tokens.onGameObject
        )
    }

    val showGameOverOverlay = frameState.phase == GamePhase.GAME_OVER &&
        frameState.collisionFlashProgress >= 0.42f
    val showLevelClearedOverlay = frameState.phase == GamePhase.LEVEL_CLEARED &&
        frameState.levelClearProgress >= 0.45f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.background)
            .pointerInput(frameState.phase) {
                if (frameState.phase == GamePhase.PLAYING) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        onTapToShoot()
                    }
                }
            }
            .testTag("gameplay_touch_surface")
    ) {
        // Full-Screen Game Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val centerX = size.width / 2f
            val centerY = size.height * 0.43f
            val unitScale = min(size.width * 0.44f, size.height * 0.28f)
            val coreCenter = Offset(centerX, centerY)

            val coreRadiusPx = OrbixPhysics.CORE_RADIUS * unitScale * frameState.coreScalePulse
            val orbitRadiusPx = OrbixPhysics.ORBIT_RADIUS * unitScale
            val headRadiusPx = OrbixPhysics.PIN_HEAD_RADIUS * unitScale

            // Collision background flash
            if (frameState.phase == GamePhase.GAME_OVER && frameState.collisionFlashProgress < 0.6f) {
                val flashAlpha = (1f - frameState.collisionFlashProgress / 0.6f) * 0.14f
                drawRect(color = tokens.collisionAccent.copy(alpha = flashAlpha))
            }

            // Subtle orbit guide ring
            drawCircle(
                color = tokens.hairline.copy(alpha = 0.55f),
                radius = orbitRadiusPx,
                center = coreCenter,
                style = Stroke(width = 1.5f)
            )

            // Dark mode radial glow behind core
            if (tokens.isDark) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            tokens.gameObject.copy(alpha = 0.24f),
                            Color.Transparent
                        ),
                        center = coreCenter,
                        radius = coreRadiusPx * 2.6f
                    ),
                    radius = coreRadiusPx * 2.6f,
                    center = coreCenter
                )
            } else {
                // Light mode subtle shadow
                drawCircle(
                    color = tokens.shadowColor,
                    radius = coreRadiusPx,
                    center = coreCenter + Offset(0f, 6f)
                )
            }

            // Draw attached pins
            val rotDeg = frameState.coreRotationDeg
            frameState.attachedPins.forEach { pin ->
                val worldDeg = OrbixPhysics.normalizeAngleDeg(pin.localAngleDeg + rotDeg)
                val rad = OrbixPhysics.degToRad(worldDeg)
                val cosA = cos(rad)
                val sinA = sin(rad)

                val animScale = 0.8f + 0.2f * pin.attachAnimProgress
                val headCenter = Offset(
                    x = centerX + cosA * orbitRadiusPx,
                    y = centerY + sinA * orbitRadiusPx
                )
                val stemStart = Offset(
                    x = centerX + cosA * (coreRadiusPx * 0.92f),
                    y = centerY + sinA * (coreRadiusPx * 0.92f)
                )

                drawLine(
                    color = tokens.gameObject,
                    start = stemStart,
                    end = headCenter,
                    strokeWidth = (unitScale * 0.012f).coerceAtLeast(2.4f),
                    cap = StrokeCap.Round
                )

                if (tokens.isDark) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(tokens.glowColor, Color.Transparent),
                            center = headCenter,
                            radius = headRadiusPx * 1.9f
                        ),
                        radius = headRadiusPx * 1.9f,
                        center = headCenter
                    )
                }

                drawCircle(
                    color = tokens.gameObject,
                    radius = headRadiusPx * animScale,
                    center = headCenter
                )

                val label = pin.numberLabel?.toString()
                if (label != null) {
                    val layout = pinLabelCache.getOrPut("pin_${label}_${tokens.onGameObject.value}") {
                        textMeasurer.measure(label, pinTextStyle)
                    }
                    drawText(
                        textLayoutResult = layout,
                        topLeft = Offset(
                            x = headCenter.x - layout.size.width / 2f,
                            y = headCenter.y - layout.size.height / 2f
                        )
                    )
                }
            }

            // Draw flying pin
            frameState.flyingPin?.let { flying ->
                val distPx = flying.distanceFromCenter * unitScale
                val headCenter = Offset(centerX, centerY + distPx)
                val tailEnd = Offset(centerX, centerY + distPx + unitScale * 0.28f)
                val isCollisionState = frameState.phase == GamePhase.GAME_OVER
                val pinColor = if (isCollisionState) tokens.collisionAccent else tokens.gameObject

                drawLine(
                    color = pinColor,
                    start = headCenter,
                    end = tailEnd,
                    strokeWidth = (unitScale * 0.013f).coerceAtLeast(2.5f),
                    cap = StrokeCap.Round
                )

                if (tokens.isDark) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(pinColor.copy(alpha = 0.28f), Color.Transparent),
                            center = headCenter,
                            radius = headRadiusPx * 2.1f
                        ),
                        radius = headRadiusPx * 2.1f,
                        center = headCenter
                    )
                }

                drawCircle(
                    color = pinColor,
                    radius = headRadiusPx,
                    center = headCenter
                )

                val label = flying.numberLabel.toString()
                val layout = pinLabelCache.getOrPut("fly_${label}_${tokens.onGameObject.value}") {
                    textMeasurer.measure(label, pinTextStyle)
                }
                drawText(
                    textLayoutResult = layout,
                    topLeft = Offset(
                        x = headCenter.x - layout.size.width / 2f,
                        y = headCenter.y - layout.size.height / 2f
                    )
                )
            }

            // Draw impact / collision ripples
            frameState.ripples.forEach { ripple ->
                val rx = centerX + ripple.xNorm * unitScale
                val ry = centerY + ripple.yNorm * unitScale
                val rippleColor = if (ripple.isCollision) tokens.collisionAccent else tokens.gameObject
                val maxR = if (ripple.isCollision) headRadiusPx * 5.2f else headRadiusPx * 3.0f
                val currentR = headRadiusPx + (maxR - headRadiusPx) * ripple.progress
                val alpha = (1f - ripple.progress).coerceIn(0f, 1f) * 0.65f
                drawCircle(
                    color = rippleColor.copy(alpha = alpha),
                    radius = currentR,
                    center = Offset(rx, ry),
                    style = Stroke(width = if (ripple.isCollision) 4f else 2.5f)
                )
            }

            // Draw central rotating core
            val coreColor = if (frameState.phase == GamePhase.GAME_OVER && frameState.collisionFlashProgress < 0.35f) {
                tokens.collisionAccent
            } else {
                tokens.gameObject
            }
            drawCircle(
                color = coreColor,
                radius = coreRadiusPx,
                center = coreCenter
            )

            // Draw subtle level badge inside core
            val coreLabel = if (frameState.levelConfig.isDaily) "D" else frameState.levelConfig.levelNumber.toString()
            val coreLayout = pinLabelCache.getOrPut("core_${coreLabel}_${tokens.onGameObject.value}") {
                textMeasurer.measure(coreLabel, coreTextStyle)
            }
            drawText(
                textLayoutResult = coreLayout,
                topLeft = Offset(
                    x = coreCenter.x - coreLayout.size.width / 2f,
                    y = coreCenter.y - coreLayout.size.height / 2f
                )
            )

            // Draw waiting pins queue at the bottom
            val nextNumber = frameState.remainingPins
            if (nextNumber > 0 && frameState.phase != GamePhase.LEVEL_CLEARED) {
                val queueStartY = centerY + OrbixPhysics.SHOOT_START_DISTANCE * unitScale
                val visibleCount = min(nextNumber, 4)
                val queueSpacing = headRadiusPx * 2.5f
                for (i in 0 until visibleCount) {
                    val pinNum = nextNumber - i
                    val qy = queueStartY + i * queueSpacing
                    val alpha = (1f - i * 0.24f).coerceAtLeast(0.25f)
                    val qCenter = Offset(centerX, qy)

                    if (i == 0 && frameState.flyingPin == null) {
                        // Subtle launch guide line
                        drawLine(
                            color = tokens.hairline.copy(alpha = 0.55f),
                            start = Offset(centerX, qy - headRadiusPx * 1.4f),
                            end = Offset(centerX, centerY + orbitRadiusPx + headRadiusPx * 2.2f),
                            strokeWidth = 1.5f
                        )
                    }

                    drawCircle(
                        color = tokens.gameObject.copy(alpha = alpha),
                        radius = headRadiusPx * (1f - i * 0.06f),
                        center = qCenter
                    )

                    val qLabel = pinNum.toString()
                    val qLayout = pinLabelCache.getOrPut("q_${qLabel}_${tokens.onGameObject.value}") {
                        textMeasurer.measure(qLabel, pinTextStyle)
                    }
                    drawText(
                        textLayoutResult = qLayout,
                        topLeft = Offset(
                            x = qCenter.x - qLayout.size.width / 2f,
                            y = qCenter.y - qLayout.size.height / 2f
                        )
                    )
                }
            }
        }

        // Top Minimal Gameplay HUD
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (frameState.levelConfig.isDaily) {
                            stringResource(R.string.daily_badge)
                        } else {
                            stringResource(R.string.level_format, frameState.levelConfig.levelNumber)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.gameObject
                    )
                    val patternText = when (frameState.levelConfig.pattern) {
                        RotationPattern.STEADY -> null
                        RotationPattern.REVERSE_ON_ATTACH -> "REVERSE"
                        RotationPattern.PULSE -> "PULSE"
                        RotationPattern.SHIFT -> "SHIFT"
                    }
                    if (patternText != null) {
                        Text(
                            text = patternText,
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.mutedInk
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = frameState.runScore.toString(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = tokens.gameObject,
                        modifier = Modifier.testTag("gameplay_score_text")
                    )
                    Text(
                        text = stringResource(R.string.pins_left_format, frameState.remainingPins),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.mutedInk
                    )
                }

                IconButton(
                    onClick = onPause,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("pause_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Pause,
                        contentDescription = stringResource(R.string.cd_pause),
                        tint = tokens.gameObject
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { progressRatio },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = tokens.gameObject,
                trackColor = tokens.hairline
            )
        }

        // First-level unobtrusive tap hint
        AnimatedVisibility(
            visible = frameState.phase == GamePhase.PLAYING &&
                frameState.levelConfig.levelNumber == 1 &&
                !frameState.levelConfig.isDaily &&
                frameState.attachedPlayerPinsThisLevel == 0 &&
                frameState.flyingPin == null,
            enter = fadeIn(tween(300)),
            exit = fadeOut(tween(150)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = stringResource(R.string.tap_to_shoot),
                style = MaterialTheme.typography.labelMedium,
                color = tokens.mutedInk
            )
        }

        // Pause Overlay
        AnimatedVisibility(
            visible = frameState.phase == GamePhase.PAUSED,
            enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.94f, animationSpec = tween(220)),
            exit = fadeOut(tween(150))
        ) {
            GameOverlayScrim {
                OverlayCard(title = stringResource(R.string.paused_title)) {
                    PrimaryActionPill(
                        label = stringResource(R.string.resume_button),
                        icon = Icons.Default.PlayArrow,
                        onClick = onResume,
                        testTag = "resume_button"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    SecondaryActionPill(
                        label = stringResource(R.string.restart_level_button),
                        icon = Icons.Default.Refresh,
                        onClick = onRetry,
                        testTag = "pause_restart_button"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    SecondaryActionPill(
                        label = stringResource(R.string.home_button),
                        icon = Icons.Default.Home,
                        onClick = onHome,
                        testTag = "pause_home_button"
                    )
                }
            }
        }

        // Level Cleared Overlay
        AnimatedVisibility(
            visible = showLevelClearedOverlay,
            enter = fadeIn(tween(240)) + scaleIn(initialScale = 0.92f, animationSpec = tween(260)),
            exit = fadeOut(tween(150))
        ) {
            GameOverlayScrim {
                OverlayCard(
                    title = stringResource(
                        if (frameState.levelConfig.isDaily) R.string.daily_cleared_title else R.string.level_cleared
                    ),
                    subtitle = if (frameState.levelConfig.isDaily) {
                        stringResource(R.string.daily_badge)
                    } else {
                        stringResource(R.string.level_format, frameState.levelConfig.levelNumber)
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        OverlayStatItem(
                            label = stringResource(R.string.current_score_label),
                            value = frameState.runScore.toString()
                        )
                        if (!frameState.levelConfig.isDaily) {
                            OverlayStatItem(
                                label = stringResource(R.string.label_streak),
                                value = currentStreak.toString()
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    PrimaryActionPill(
                        label = stringResource(
                            if (frameState.levelConfig.isDaily) R.string.home_button else R.string.next_level_button
                        ),
                        icon = if (frameState.levelConfig.isDaily) Icons.Default.Home else Icons.Default.PlayArrow,
                        onClick = onNextLevel,
                        testTag = "next_level_button"
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    SecondaryActionPill(
                        label = stringResource(R.string.share_button),
                        icon = Icons.Default.Share,
                        onClick = {
                            OrbixShareHelper.shareScore(
                                context = context,
                                levelReached = frameState.levelConfig.levelNumber,
                                score = frameState.runScore,
                                isDaily = frameState.levelConfig.isDaily
                            )
                        },
                        testTag = "cleared_share_button"
                    )
                }
            }
        }

        // Game Over Overlay
        AnimatedVisibility(
            visible = showGameOverOverlay,
            enter = fadeIn(tween(260)) + scaleIn(initialScale = 0.92f, animationSpec = tween(260)),
            exit = fadeOut(tween(150))
        ) {
            GameOverlayScrim {
                OverlayCard(
                    title = stringResource(R.string.game_over_title),
                    badge = if (isNewBest) stringResource(R.string.new_best_badge) else null
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        OverlayStatItem(
                            label = stringResource(R.string.current_score_label),
                            value = frameState.runScore.toString()
                        )
                        OverlayStatItem(
                            label = stringResource(R.string.best_score_label),
                            value = maxOf(bestScore, frameState.runScore).toString()
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    PrimaryActionPill(
                        label = stringResource(R.string.retry_button),
                        icon = Icons.Default.Refresh,
                        onClick = onRetry,
                        testTag = "retry_button"
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SecondaryActionPill(
                            label = stringResource(R.string.share_button),
                            icon = Icons.Default.Share,
                            onClick = {
                                OrbixShareHelper.shareScore(
                                    context = context,
                                    levelReached = frameState.levelConfig.levelNumber,
                                    score = frameState.runScore,
                                    isDaily = frameState.levelConfig.isDaily
                                )
                            },
                            testTag = "share_button",
                            modifier = Modifier.weight(1f)
                        )
                        SecondaryActionPill(
                            label = stringResource(R.string.home_button),
                            icon = Icons.Default.Home,
                            onClick = onHome,
                            testTag = "home_button",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GameOverlayScrim(content: @Composable () -> Unit) {
    val tokens = LocalOrbixTokens.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.background.copy(alpha = 0.84f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun OverlayCard(
    title: String,
    subtitle: String? = null,
    badge: String? = null,
    content: @Composable () -> Unit
) {
    val tokens = LocalOrbixTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 360.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(tokens.surface)
            .border(1.dp, tokens.hairline, RoundedCornerShape(28.dp))
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (badge != null) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(tokens.gameObject)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.onGameObject
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = tokens.mutedInk
            )
            Spacer(modifier = Modifier.height(4.dp))
        }

        Text(
            text = title,
            style = MaterialTheme.typography.displayMedium,
            color = tokens.gameObject
        )

        Spacer(modifier = Modifier.height(22.dp))
        content()
    }
}

@Composable
private fun OverlayStatItem(label: String, value: String) {
    val tokens = LocalOrbixTokens.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.displayMedium,
            color = tokens.gameObject
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.mutedInk
        )
    }
}

@Composable
private fun PrimaryActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrbixTokens.current
    Surface(
        onClick = onClick,
        color = tokens.gameObject,
        contentColor = tokens.onGameObject,
        shape = RoundedCornerShape(28.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = tokens.onGameObject
            )
        }
    }
}

@Composable
private fun SecondaryActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrbixTokens.current
    Surface(
        onClick = onClick,
        color = tokens.background,
        contentColor = tokens.gameObject,
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.dp, tokens.hairline),
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = tokens.gameObject
            )
        }
    }
}
