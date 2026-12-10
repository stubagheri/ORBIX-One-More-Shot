package com.example

import com.example.game.EngineStepEvent
import com.example.game.GamePhase
import com.example.game.LevelConfig
import com.example.game.LevelGenerator
import com.example.game.OrbixEngine
import com.example.game.OrbixPhysics
import com.example.game.RotationPattern
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OrbixEngineTest {

    @Test
    fun `launch and attach pin into empty core succeeds and clears level`() {
        val config = LevelConfig(
            levelNumber = 1,
            isDaily = false,
            preAttachedAnglesDeg = listOf(0f, 180f),
            pinsToShoot = 1,
            baseSpeedDegPerSec = 0f,
            initialDirection = 1,
            pattern = RotationPattern.STEADY
        )
        var state = OrbixEngine.createInitialState(config, carriedRunScore = 0)
        state = OrbixEngine.launchPin(state)
        assertEquals(0, state.remainingPins)

        var clearedEventSeen = false
        var attachedEventSeen = false
        repeat(40) {
            val result = OrbixEngine.step(state, 0.016f)
            state = result.state
            if (EngineStepEvent.PinAttached in result.events) attachedEventSeen = true
            if (EngineStepEvent.LevelCleared in result.events) clearedEventSeen = true
        }

        assertTrue(attachedEventSeen)
        assertTrue(clearedEventSeen)
        assertEquals(GamePhase.LEVEL_CLEARED, state.phase)
        assertNull(state.flyingPin)
        assertEquals(3, state.attachedPins.size)
        assertTrue(state.runScore > 0)
    }

    @Test
    fun `shooting toward an occupied angle triggers deterministic game over`() {
        val config = LevelConfig(
            levelNumber = 2,
            isDaily = false,
            preAttachedAnglesDeg = listOf(OrbixPhysics.LAUNCH_ANGLE_DEG),
            pinsToShoot = 3,
            baseSpeedDegPerSec = 0f,
            initialDirection = 1,
            pattern = RotationPattern.STEADY
        )
        var state = OrbixEngine.createInitialState(config, carriedRunScore = 0)
        state = OrbixEngine.launchPin(state)

        var collisionSeen = false
        repeat(40) {
            val result = OrbixEngine.step(state, 0.016f)
            state = result.state
            if (EngineStepEvent.CollisionDetected in result.events) {
                collisionSeen = true
            }
        }

        assertTrue(collisionSeen)
        assertEquals(GamePhase.GAME_OVER, state.phase)
    }

    @Test
    fun `reverse on attach pattern flips rotation direction`() {
        val config = LevelConfig(
            levelNumber = 4,
            isDaily = false,
            preAttachedAnglesDeg = listOf(0f),
            pinsToShoot = 3,
            baseSpeedDegPerSec = 60f,
            initialDirection = 1,
            pattern = RotationPattern.REVERSE_ON_ATTACH,
            reverseInterval = 1
        )
        var state = OrbixEngine.createInitialState(config, carriedRunScore = 0)
        state = OrbixEngine.launchPin(state)

        repeat(40) {
            if (state.phase == GamePhase.PLAYING && state.flyingPin != null) {
                state = OrbixEngine.step(state, 0.016f).state
            }
        }

        assertEquals(-1, state.currentDirection)
    }

    @Test
    fun `level generator produces safe pre-attached spacing across levels 1 to 50`() {
        for (level in 1..50) {
            val config = LevelGenerator.generateLevel(level)
            assertTrue(config.pinsToShoot >= 5)
            val angles = config.preAttachedAnglesDeg
            for (i in angles.indices) {
                for (j in i + 1 until angles.size) {
                    val diff = OrbixPhysics.shortestAngleDiffDeg(angles[i], angles[j])
                    assertTrue("Level $level angles too close: $diff", diff > OrbixPhysics.MIN_SAFE_ANGLE_DEG * 1.5f)
                }
            }
        }
    }

    @Test
    fun `daily challenge generator is deterministic for the same date key`() {
        val d1 = LevelGenerator.generateDailyChallenge("2026-12-09")
        val d2 = LevelGenerator.generateDailyChallenge("2026-12-09")
        assertEquals(d1, d2)
        assertTrue(d1.isDaily)
    }
}
