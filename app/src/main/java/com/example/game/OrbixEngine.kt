package com.example.game

import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

sealed interface EngineStepEvent {
    data object PinAttached : EngineStepEvent
    data object CollisionDetected : EngineStepEvent
    data object LevelCleared : EngineStepEvent
    data object DirectionShifted : EngineStepEvent
}

data class EngineStepResult(
    val state: GameFrameState,
    val events: List<EngineStepEvent>
)

object OrbixEngine {

    fun createInitialState(config: LevelConfig, carriedRunScore: Int): GameFrameState {
        val initialPins = config.preAttachedAnglesDeg.mapIndexed { index, angle ->
            AttachedPin(
                id = -(index + 1),
                localAngleDeg = OrbixPhysics.normalizeAngleDeg(angle),
                numberLabel = null,
                attachAnimProgress = 1f
            )
        }
        return GameFrameState(
            levelConfig = config,
            phase = GamePhase.PLAYING,
            coreRotationDeg = 0f,
            currentSpeedDegPerSec = config.baseSpeedDegPerSec,
            currentDirection = config.initialDirection,
            attachedPins = initialPins,
            flyingPin = null,
            remainingPins = config.pinsToShoot,
            runScore = carriedRunScore,
            levelScore = 0
        )
    }

    fun launchPin(state: GameFrameState): GameFrameState {
        if (state.phase != GamePhase.PLAYING) return state
        if (state.flyingPin != null || state.remainingPins <= 0) return state

        val nextPinNumber = state.remainingPins
        val newPin = FlyingPin(
            id = state.attachedPlayerPinsThisLevel + 1,
            distanceFromCenter = OrbixPhysics.SHOOT_START_DISTANCE,
            numberLabel = nextPinNumber
        )
        return state.copy(
            flyingPin = newPin,
            remainingPins = state.remainingPins - 1
        )
    }

    fun step(state: GameFrameState, deltaSec: Float): EngineStepResult {
        val clampedDt = deltaSec.coerceIn(0f, 0.05f)
        if (clampedDt <= 0f) return EngineStepResult(state, emptyList())

        val events = mutableListOf<EngineStepEvent>()

        if (state.phase == GamePhase.GAME_OVER) {
            val nextFlash = (state.collisionFlashProgress + clampedDt * 2.8f).coerceAtMost(1f)
            val updatedRipples = updateRipples(state.ripples, clampedDt)
            return EngineStepResult(
                state.copy(
                    collisionFlashProgress = nextFlash,
                    ripples = updatedRipples
                ),
                events
            )
        }

        if (state.phase == GamePhase.LEVEL_CLEARED) {
            val nextClear = (state.levelClearProgress + clampedDt * 1.9f).coerceAtMost(1f)
            val updatedRot = OrbixPhysics.normalizeAngleDeg(
                state.coreRotationDeg + state.currentDirection * state.currentSpeedDegPerSec * 0.45f * clampedDt
            )
            val updatedRipples = updateRipples(state.ripples, clampedDt)
            return EngineStepResult(
                state.copy(
                    coreRotationDeg = updatedRot,
                    levelClearProgress = nextClear,
                    ripples = updatedRipples
                ),
                events
            )
        }

        if (state.phase == GamePhase.PAUSED) {
            return EngineStepResult(state, events)
        }

        val newElapsed = state.elapsedTimeSec + clampedDt
        var nextDirection = state.currentDirection
        var lastShiftTime = state.lastPatternShiftTimeSec
        var nextSpeed = computeInstantSpeed(state.levelConfig, newElapsed, nextDirection)

        if (state.levelConfig.pattern == RotationPattern.SHIFT) {
            val shiftPeriod = 2.6f
            if (newElapsed - lastShiftTime >= shiftPeriod) {
                nextDirection = -nextDirection
                lastShiftTime = newElapsed
                events.add(EngineStepEvent.DirectionShifted)
            }
        }

        val prevRot = state.coreRotationDeg
        val rotDelta = nextDirection * nextSpeed * clampedDt
        val nextRot = OrbixPhysics.normalizeAngleDeg(prevRot + rotDelta)

        // Advance pin animations and ripples
        var updatedAttached = state.attachedPins.map { pin ->
            if (pin.attachAnimProgress < 1f) {
                pin.copy(attachAnimProgress = (pin.attachAnimProgress + clampedDt * 9f).coerceAtMost(1f))
            } else pin
        }
        val updatedRipples = updateRipples(state.ripples, clampedDt).toMutableList()
        var nextCorePulse = (state.coreScalePulse - clampedDt * 1.8f).coerceAtLeast(1f)

        val flying = state.flyingPin
        if (flying == null) {
            return EngineStepResult(
                state.copy(
                    coreRotationDeg = nextRot,
                    currentSpeedDegPerSec = nextSpeed,
                    currentDirection = nextDirection,
                    attachedPins = updatedAttached,
                    ripples = updatedRipples,
                    coreScalePulse = nextCorePulse,
                    elapsedTimeSec = newElapsed,
                    lastPatternShiftTimeSec = lastShiftTime
                ),
                events
            )
        }

        // Sub-step flying pin movement for deterministic, tunnel-free collision detection
        val subSteps = 4
        val subDt = clampedDt / subSteps
        var pinDist = flying.distanceFromCenter
        var simRot = prevRot
        var collided = false
        var collisionX: Float? = null
        var collisionY: Float? = null
        var attachedNow = false

        for (stepIdx in 1..subSteps) {
            val prevDist = pinDist
            val stepRotDelta = rotDelta / subSteps
            val nextSimRot = OrbixPhysics.normalizeAngleDeg(simRot + stepRotDelta)
            pinDist -= OrbixPhysics.SHOOT_SPEED * subDt

            // 1. Check real 2D circle overlap with any attached pin head during approach
            val flyingX = 0f
            val flyingY = pinDist
            for (attached in updatedAttached) {
                val worldDeg = OrbixPhysics.normalizeAngleDeg(attached.localAngleDeg + nextSimRot)
                val rad = OrbixPhysics.degToRad(worldDeg)
                val ax = cos(rad) * OrbixPhysics.ORBIT_RADIUS
                val ay = sin(rad) * OrbixPhysics.ORBIT_RADIUS
                val distBetweenHeads = hypot(flyingX - ax, flyingY - ay)
                if (distBetweenHeads < OrbixPhysics.PIN_HEAD_RADIUS * 1.94f) {
                    collided = true
                    collisionX = (flyingX + ax) * 0.5f
                    collisionY = (flyingY + ay) * 0.5f
                    break
                }
            }

            if (collided) {
                simRot = nextSimRot
                break
            }

            // 2. Check exact arrival at ORBIT_RADIUS
            if (pinDist <= OrbixPhysics.ORBIT_RADIUS) {
                val travel = (prevDist - pinDist).coerceAtLeast(0.0001f)
                val fraction = ((prevDist - OrbixPhysics.ORBIT_RADIUS) / travel).coerceIn(0f, 1f)
                val exactRot = OrbixPhysics.normalizeAngleDeg(simRot + stepRotDelta * fraction)
                val attachLocalAngle = OrbixPhysics.normalizeAngleDeg(
                    OrbixPhysics.LAUNCH_ANGLE_DEG - exactRot
                )

                val angleConflict = updatedAttached.any { existing ->
                    OrbixPhysics.shortestAngleDiffDeg(existing.localAngleDeg, attachLocalAngle) <
                        OrbixPhysics.MIN_SAFE_ANGLE_DEG
                }

                if (angleConflict) {
                    collided = true
                    collisionX = 0f
                    collisionY = OrbixPhysics.ORBIT_RADIUS
                } else {
                    attachedNow = true
                    updatedAttached = updatedAttached + AttachedPin(
                        id = flying.id,
                        localAngleDeg = attachLocalAngle,
                        numberLabel = flying.numberLabel,
                        attachAnimProgress = 0.25f
                    )
                    updatedRipples.add(
                        ImpactRipple(
                            xNorm = 0f,
                            yNorm = OrbixPhysics.ORBIT_RADIUS,
                            progress = 0f,
                            isCollision = false
                        )
                    )
                    nextCorePulse = 1.07f
                }
                simRot = nextSimRot
                break
            }

            simRot = nextSimRot
        }

        if (collided) {
            updatedRipples.add(
                ImpactRipple(
                    xNorm = collisionX ?: 0f,
                    yNorm = collisionY ?: OrbixPhysics.ORBIT_RADIUS,
                    progress = 0f,
                    isCollision = true
                )
            )
            events.add(EngineStepEvent.CollisionDetected)
            return EngineStepResult(
                state.copy(
                    phase = GamePhase.GAME_OVER,
                    coreRotationDeg = simRot,
                    flyingPin = flying.copy(distanceFromCenter = pinDist.coerceAtLeast(OrbixPhysics.CORE_RADIUS)),
                    collidedPinWorldX = collisionX,
                    collidedPinWorldY = collisionY,
                    collisionFlashProgress = 0.05f,
                    ripples = updatedRipples,
                    elapsedTimeSec = newElapsed
                ),
                events
            )
        }

        if (attachedNow) {
            events.add(EngineStepEvent.PinAttached)
            val newPlayerCount = state.attachedPlayerPinsThisLevel + 1
            val pointsEarned = 10 + (state.levelConfig.levelNumber * 2).coerceAtLeast(5)
            val newRunScore = state.runScore + pointsEarned
            val newLevelScore = state.levelScore + pointsEarned

            if (state.levelConfig.pattern == RotationPattern.REVERSE_ON_ATTACH &&
                newPlayerCount % state.levelConfig.reverseInterval == 0
            ) {
                nextDirection = -nextDirection
                events.add(EngineStepEvent.DirectionShifted)
            }

            val isCleared = state.remainingPins == 0
            val nextPhase = if (isCleared) GamePhase.LEVEL_CLEARED else GamePhase.PLAYING
            if (isCleared) {
                events.add(EngineStepEvent.LevelCleared)
            }

            return EngineStepResult(
                state.copy(
                    phase = nextPhase,
                    coreRotationDeg = nextRot,
                    currentSpeedDegPerSec = nextSpeed,
                    currentDirection = nextDirection,
                    attachedPins = updatedAttached,
                    flyingPin = null,
                    runScore = newRunScore,
                    levelScore = newLevelScore,
                    coreScalePulse = nextCorePulse,
                    ripples = updatedRipples,
                    elapsedTimeSec = newElapsed,
                    lastPatternShiftTimeSec = lastShiftTime,
                    attachedPlayerPinsThisLevel = newPlayerCount
                ),
                events
            )
        }

        return EngineStepResult(
            state.copy(
                coreRotationDeg = nextRot,
                currentSpeedDegPerSec = nextSpeed,
                currentDirection = nextDirection,
                attachedPins = updatedAttached,
                flyingPin = flying.copy(distanceFromCenter = pinDist),
                coreScalePulse = nextCorePulse,
                ripples = updatedRipples,
                elapsedTimeSec = newElapsed,
                lastPatternShiftTimeSec = lastShiftTime
            ),
            events
        )
    }

    private fun computeInstantSpeed(
        config: LevelConfig,
        elapsedSec: Float,
        direction: Int
    ): Float {
        return when (config.pattern) {
            RotationPattern.STEADY,
            RotationPattern.REVERSE_ON_ATTACH -> config.baseSpeedDegPerSec
            RotationPattern.PULSE -> {
                val wave = sin(elapsedSec * config.pulseFrequencyRad)
                (config.baseSpeedDegPerSec * (1f + config.pulseAmplitude * wave)).coerceAtLeast(36f)
            }
            RotationPattern.SHIFT -> {
                val boost = if (direction < 0) 1.15f else 1.0f
                config.baseSpeedDegPerSec * boost
            }
        }
    }

    private fun updateRipples(ripples: List<ImpactRipple>, dt: Float): List<ImpactRipple> {
        if (ripples.isEmpty()) return ripples
        return ripples.mapNotNull { ripple ->
            val next = ripple.progress + dt * if (ripple.isCollision) 2.1f else 3.2f
            if (next >= 1f) null else ripple.copy(progress = next)
        }
    }
}
