package com.example.game

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min
import kotlin.random.Random

object LevelGenerator {

    fun todayKey(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return formatter.format(Date())
    }

    fun generateLevel(levelNumber: Int): LevelConfig {
        val safeLevel = levelNumber.coerceAtLeast(1)
        val rng = Random(safeLevel * 7919L + 104729L)

        val preAttachedCount = when {
            safeLevel == 1 -> 2
            safeLevel <= 3 -> 3
            safeLevel <= 7 -> 4
            safeLevel <= 14 -> 5
            safeLevel <= 25 -> 6
            else -> 6 + (safeLevel % 3)
        }.coerceAtMost(8)

        val pinsToShoot = when {
            safeLevel == 1 -> 5
            safeLevel == 2 -> 6
            safeLevel == 3 -> 7
            safeLevel <= 6 -> 8 + (safeLevel - 3)
            safeLevel <= 15 -> 10 + ((safeLevel - 6) % 5)
            else -> (12 + (safeLevel % 6)).coerceAtMost(17)
        }

        val baseSpeed = (82f + min(safeLevel * 4.5f, 135f) + rng.nextInt(-8, 12)).coerceIn(78f, 225f)
        val initialDir = if (safeLevel == 1) 1 else if (rng.nextBoolean()) 1 else -1

        val pattern = when {
            safeLevel <= 2 -> RotationPattern.STEADY
            safeLevel == 3 -> RotationPattern.STEADY
            safeLevel % 7 == 0 -> RotationPattern.SHIFT
            safeLevel % 4 == 0 -> RotationPattern.REVERSE_ON_ATTACH
            safeLevel % 3 == 0 && safeLevel >= 6 -> RotationPattern.PULSE
            safeLevel >= 10 && rng.nextFloat() < 0.35f -> RotationPattern.SHIFT
            safeLevel >= 5 && rng.nextFloat() < 0.3f -> RotationPattern.PULSE
            else -> RotationPattern.STEADY
        }

        val reverseInterval = if (safeLevel < 12) 2 else if (rng.nextBoolean()) 2 else 3
        val preAttachedAngles = generateBalancedPreAttachedAngles(preAttachedCount, rng)

        return LevelConfig(
            levelNumber = safeLevel,
            isDaily = false,
            dailyDateKey = null,
            preAttachedAnglesDeg = preAttachedAngles,
            pinsToShoot = pinsToShoot,
            baseSpeedDegPerSec = baseSpeed,
            initialDirection = initialDir,
            pattern = pattern,
            reverseInterval = reverseInterval,
            pulseAmplitude = if (safeLevel > 12) 0.48f else 0.35f,
            pulseFrequencyRad = 1.9f + (safeLevel % 4) * 0.35f
        )
    }

    fun generateDailyChallenge(dateKey: String = todayKey()): LevelConfig {
        val seed = dateKey.hashCode().toLong() * 31337L + 991L
        val rng = Random(seed)
        val preAttachedCount = rng.nextInt(5, 8)
        val pinsToShoot = rng.nextInt(12, 16)
        val baseSpeed = rng.nextInt(125, 165).toFloat()
        val initialDir = if (rng.nextBoolean()) 1 else -1
        val pattern = when (rng.nextInt(3)) {
            0 -> RotationPattern.REVERSE_ON_ATTACH
            1 -> RotationPattern.PULSE
            else -> RotationPattern.SHIFT
        }

        return LevelConfig(
            levelNumber = 0,
            isDaily = true,
            dailyDateKey = dateKey,
            preAttachedAnglesDeg = generateBalancedPreAttachedAngles(preAttachedCount, rng),
            pinsToShoot = pinsToShoot,
            baseSpeedDegPerSec = baseSpeed,
            initialDirection = initialDir,
            pattern = pattern,
            reverseInterval = 2,
            pulseAmplitude = 0.45f,
            pulseFrequencyRad = 2.4f
        )
    }

    private fun generateBalancedPreAttachedAngles(count: Int, rng: Random): List<Float> {
        if (count <= 0) return emptyList()
        val baseOffset = rng.nextFloat() * 360f
        val step = 360f / count
        val maxJitter = (step * 0.22f).coerceAtMost(14f)
        val angles = mutableListOf<Float>()
        for (i in 0 until count) {
            val jitter = (rng.nextFloat() * 2f - 1f) * maxJitter
            val angle = OrbixPhysics.normalizeAngleDeg(baseOffset + i * step + jitter)
            angles.add(angle)
        }
        return angles
    }
}
