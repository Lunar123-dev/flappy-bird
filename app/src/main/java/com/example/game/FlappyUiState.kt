package com.example.game

import androidx.compose.ui.graphics.ImageBitmap
import com.example.data.GamePreferences

enum class GamePhase {
    READY,
    PLAYING,
    PAUSED,
    GAME_OVER
}

data class PipeObstacle(
    val id: Long,
    val x: Float,
    val gapCenterY: Float,
    val gapHeight: Float,
    val width: Float,
    val passed: Boolean = false
)

data class GameParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val life: Float,
    val maxLife: Float,
    val radius: Float,
    val colorArgb: Long
)

data class GameWorldState(
    val phase: GamePhase = GamePhase.READY,
    val worldWidth: Float = 0f,
    val worldHeight: Float = 0f,
    val groundHeight: Float = 0f,
    val birdX: Float = 0f,
    val birdY: Float = 0f,
    val birdSize: Float = 0f,
    val birdVelocity: Float = 0f,
    val birdRotation: Float = 0f,
    val wingPhase: Float = 0f,
    val idleBobPhase: Float = 0f,
    val pipes: List<PipeObstacle> = emptyList(),
    val groundOffset: Float = 0f,
    val cloudOffset: Float = 0f,
    val particles: List<GameParticle> = emptyList(),
    val score: Int = 0,
    val isNewRecord: Boolean = false,
    val flashAlpha: Float = 0f,
    val shakeIntensity: Float = 0f
)

data class FlappyUiState(
    val preferences: GamePreferences = GamePreferences(),
    val birdBitmap: ImageBitmap? = null,
    val obstacleBitmap: ImageBitmap? = null,
    val isImportingImage: Boolean = false,
    val statusMessage: String? = null
)
