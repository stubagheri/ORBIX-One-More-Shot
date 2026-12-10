package com.example.game

import kotlin.math.PI

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class RotationPattern {
    STEADY,
    REVERSE_ON_ATTACH,
    PULSE,
    SHIFT
}

enum class GamePhase {
    PLAYING,
    PAUSED,
    LEVEL_CLEARED,
    GAME_OVER
}

data class AttachedPin(
    val id: Int,
    val localAngleDeg: Float,
    val numberLabel: Int? = null,
    val attachAnimProgress: Float = 1f
)

data class FlyingPin(
    val id: Int,
    val distanceFromCenter: Float,
    val numberLabel: Int
)

data class ImpactRipple(
    val xNorm: Float,
    val yNorm: Float,
    val progress: Float,
    val isCollision: Boolean
)

data class LevelConfig(
    val levelNumber: Int,
    val isDaily: Boolean,
    val dailyDateKey: String? = null,
    val preAttachedAnglesDeg: List<Float>,
    val pinsToShoot: Int,
    val baseSpeedDegPerSec: Float,
    val initialDirection: Int,
    val pattern: RotationPattern,
    val reverseInterval: Int = 2,
    val pulseAmplitude: Float = 0.4f,
    val pulseFrequencyRad: Float = 2.2f
)

data class GameFrameState(
    val levelConfig: LevelConfig,
    val phase: GamePhase = GamePhase.PLAYING,
    val coreRotationDeg: Float = 0f,
    val currentSpeedDegPerSec: Float = 90f,
    val currentDirection: Int = 1,
    val attachedPins: List<AttachedPin> = emptyList(),
    val flyingPin: FlyingPin? = null,
    val remainingPins: Int = 0,
    val runScore: Int = 0,
    val levelScore: Int = 0,
    val collidedPinWorldX: Float? = null,
    val collidedPinWorldY: Float? = null,
    val collisionFlashProgress: Float = 0f,
    val coreScalePulse: Float = 1f,
    val ripples: List<ImpactRipple> = emptyList(),
    val elapsedTimeSec: Float = 0f,
    val lastPatternShiftTimeSec: Float = 0f,
    val attachedPlayerPinsThisLevel: Int = 0,
    val levelClearProgress: Float = 0f
)

object OrbixPhysics {
    const val CORE_RADIUS = 0.21f
    const val ORBIT_RADIUS = 0.56f
    const val PIN_HEAD_RADIUS = 0.046f
    const val SHOOT_START_DISTANCE = 1.32f
    const val SHOOT_SPEED = 5.6f
    const val LAUNCH_ANGLE_DEG = 90f // Bottom (+Y) vertical axis in screen coordinates
    const val MIN_SAFE_ANGLE_DEG = 9.8f
    const val MIN_TAP_INTERVAL_NANOS = 110_000_000L

    fun normalizeAngleDeg(angle: Float): Float {
        var a = angle % 360f
        if (a < 0f) a += 360f
        return a
    }

    fun shortestAngleDiffDeg(a: Float, b: Float): Float {
        val diff = ((a - b + 540f) % 360f) - 180f
        return kotlin.math.abs(diff)
    }

    fun degToRad(deg: Float): Float = (deg * (PI / 180.0)).toFloat()
}
