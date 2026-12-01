package com.example.game

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEffectsManager
import com.example.data.BirdShape
import com.example.data.Difficulty
import com.example.data.GamePreferencesRepository
import com.example.data.ObstacleStyle
import com.example.data.SkinStorageManager
import com.example.data.SkyTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class FlappyViewModel(application: Application) : AndroidViewModel(application) {

    private val preferencesRepository = GamePreferencesRepository(application)
    private val skinStorageManager = SkinStorageManager(application)
    private val soundEffects = SoundEffectsManager()

    private val _uiState = MutableStateFlow(FlappyUiState())
    val uiState: StateFlow<FlappyUiState> = _uiState.asStateFlow()

    private val _worldState = MutableStateFlow(GameWorldState())
    val worldState: StateFlow<GameWorldState> = _worldState.asStateFlow()

    private var nextPipeId = 1L
    private var densityPx = 3f

    init {
        viewModelScope.launch {
            preferencesRepository.preferences.collect { prefs ->
                _uiState.update { it.copy(preferences = prefs) }
            }
        }
        viewModelScope.launch {
            val bird = skinStorageManager.loadBirdBitmap()
            val obstacle = skinStorageManager.loadObstacleBitmap()
            _uiState.update {
                it.copy(
                    birdBitmap = bird,
                    obstacleBitmap = obstacle
                )
            }
        }
    }

    fun updateWorldDimensions(width: Float, height: Float, density: Float) {
        if (width <= 0f || height <= 0f) return
        densityPx = density.coerceAtLeast(1f)
        val current = _worldState.value
        val groundH = (height * 0.13f).coerceIn(68f * densityPx, 118f * densityPx)
        val playH = (height - groundH).coerceAtLeast(240f)
        val birdSz = (min(width, playH) * 0.125f).coerceIn(48f * densityPx, 76f * densityPx)
        val birdXPos = (width * 0.28f).coerceIn(birdSz * 1.2f, width * 0.36f)

        if (current.worldWidth == 0f || current.worldHeight == 0f) {
            _worldState.value = current.copy(
                worldWidth = width,
                worldHeight = height,
                groundHeight = groundH,
                birdX = birdXPos,
                birdY = playH * 0.44f,
                birdSize = birdSz
            )
        } else if (current.worldWidth != width || current.worldHeight != height) {
            val widthRatio = width / current.worldWidth
            val oldPlayH = (current.worldHeight - current.groundHeight).coerceAtLeast(1f)
            val heightRatio = playH / oldPlayH
            _worldState.update { state ->
                state.copy(
                    worldWidth = width,
                    worldHeight = height,
                    groundHeight = groundH,
                    birdX = birdXPos,
                    birdY = (state.birdY * heightRatio).coerceIn(birdSz, playH - birdSz),
                    birdSize = birdSz,
                    pipes = state.pipes.map { pipe ->
                        pipe.copy(
                            x = pipe.x * widthRatio,
                            gapCenterY = pipe.gapCenterY * heightRatio,
                            gapHeight = pipe.gapHeight * heightRatio,
                            width = birdSz * 1.48f
                        )
                    }
                )
            }
        }
    }

    fun flap() {
        val state = _worldState.value
        if (state.worldWidth <= 0f || state.worldHeight <= 0f) return
        val prefs = _uiState.value.preferences
        val playH = (state.worldHeight - state.groundHeight).coerceAtLeast(240f)
        val flapVel = playH * prefs.difficulty.flapFactor

        when (state.phase) {
            GamePhase.READY -> {
                val initialPipes = listOf(
                    createPipe(
                        x = state.worldWidth * 1.15f,
                        worldWidth = state.worldWidth,
                        playHeight = playH,
                        birdSize = state.birdSize,
                        difficulty = prefs.difficulty
                    )
                )
                _worldState.update {
                    it.copy(
                        phase = GamePhase.PLAYING,
                        birdVelocity = flapVel,
                        birdRotation = -26f,
                        pipes = initialPipes,
                        score = 0,
                        isNewRecord = false,
                        particles = spawnFlapParticles(it.birdX, it.birdY, it.birdSize)
                    )
                }
                soundEffects.playFlap(prefs.soundEnabled)
            }
            GamePhase.PLAYING -> {
                _worldState.update {
                    it.copy(
                        birdVelocity = flapVel,
                        birdRotation = -26f,
                        wingPhase = 0f,
                        particles = (it.particles + spawnFlapParticles(it.birdX, it.birdY, it.birdSize)).takeLast(45)
                    )
                }
                soundEffects.playFlap(prefs.soundEnabled)
            }
            GamePhase.PAUSED, GamePhase.GAME_OVER -> Unit
        }
    }

    fun pauseGame() {
        _worldState.update { state ->
            if (state.phase == GamePhase.PLAYING) state.copy(phase = GamePhase.PAUSED) else state
        }
    }

    fun resumeGame() {
        _worldState.update { state ->
            if (state.phase == GamePhase.PAUSED) state.copy(phase = GamePhase.PLAYING) else state
        }
    }

    fun resetToReady() {
        _worldState.update { state ->
            val playH = (state.worldHeight - state.groundHeight).coerceAtLeast(240f)
            state.copy(
                phase = GamePhase.READY,
                birdY = playH * 0.44f,
                birdVelocity = 0f,
                birdRotation = 0f,
                pipes = emptyList(),
                particles = emptyList(),
                score = 0,
                isNewRecord = false,
                flashAlpha = 0f,
                shakeIntensity = 0f
            )
        }
    }

    fun stepPhysics(rawDtSeconds: Float) {
        val dt = rawDtSeconds.coerceIn(0f, 0.033f)
        if (dt <= 0f) return

        val state = _worldState.value
        if (state.worldWidth <= 0f || state.worldHeight <= 0f) return

        val prefs = _uiState.value.preferences
        val playH = (state.worldHeight - state.groundHeight).coerceAtLeast(240f)
        val scrollSpeed = min(state.worldWidth, playH) * 0.56f * (prefs.difficulty.speedFactor / 0.34f)

        val updatedParticles = updateParticles(state.particles, dt)
        val nextFlash = (state.flashAlpha - dt * 3.2f).coerceAtLeast(0f)
        val nextShake = (state.shakeIntensity - dt * 42f).coerceAtLeast(0f)

        when (state.phase) {
            GamePhase.READY -> {
                val bobPhase = state.idleBobPhase + dt * 4.2f
                val bobOffset = sin(bobPhase) * (state.birdSize * 0.16f)
                _worldState.value = state.copy(
                    idleBobPhase = bobPhase,
                    wingPhase = state.wingPhase + dt * 11f,
                    birdY = playH * 0.44f + bobOffset,
                    birdRotation = sin(bobPhase) * 6f,
                    groundOffset = (state.groundOffset + scrollSpeed * 0.65f * dt) % 1000f,
                    cloudOffset = (state.cloudOffset + scrollSpeed * 0.14f * dt) % 10000f,
                    particles = updatedParticles,
                    flashAlpha = nextFlash,
                    shakeIntensity = nextShake
                )
            }

            GamePhase.PAUSED -> {
                if (nextFlash != state.flashAlpha || nextShake != state.shakeIntensity) {
                    _worldState.value = state.copy(flashAlpha = nextFlash, shakeIntensity = nextShake)
                }
            }

            GamePhase.GAME_OVER -> {
                val hitRadius = state.birdSize * 0.36f
                val floorY = playH - hitRadius
                if (state.birdY < floorY || updatedParticles.isNotEmpty() || nextFlash > 0f || nextShake > 0f) {
                    val gravity = playH * prefs.difficulty.gravityFactor * 1.15f
                    val newVel = state.birdVelocity + gravity * dt
                    val newY = (state.birdY + newVel * dt).coerceAtMost(floorY)
                    val newRot = (state.birdRotation + 260f * dt).coerceAtMost(85f)
                    _worldState.value = state.copy(
                        birdY = newY,
                        birdVelocity = if (newY >= floorY) 0f else newVel,
                        birdRotation = newRot,
                        particles = updatedParticles,
                        flashAlpha = nextFlash,
                        shakeIntensity = nextShake
                    )
                }
            }

            GamePhase.PLAYING -> {
                val gravity = playH * prefs.difficulty.gravityFactor
                val maxFallSpeed = playH * 1.05f
                val newVelocity = (state.birdVelocity + gravity * dt).coerceAtMost(maxFallSpeed)
                val hitRadius = state.birdSize * 0.36f
                var newBirdY = state.birdY + newVelocity * dt
                var adjustedVelocity = newVelocity

                if (newBirdY - hitRadius < 0f) {
                    newBirdY = hitRadius
                    if (adjustedVelocity < 0f) adjustedVelocity = 0f
                }

                val targetRotation = if (adjustedVelocity < 0f) {
                    -26f
                } else {
                    ((adjustedVelocity / maxFallSpeed) * 95f - 10f).coerceIn(-18f, 75f)
                }
                val newRotation = state.birdRotation + (targetRotation - state.birdRotation) * (dt * 10f).coerceAtMost(1f)

                var scoredThisFrame = 0
                val movedPipes = state.pipes.map { pipe ->
                    val newX = pipe.x - scrollSpeed * dt
                    val justPassed = !pipe.passed && (newX + pipe.width * 0.5f < state.birdX)
                    if (justPassed) {
                        scoredThisFrame += 1
                    }
                    pipe.copy(x = newX, passed = pipe.passed || justPassed)
                }.filter { it.x + it.width > -60f }.toMutableList()

                val pipeSpacing = (min(state.worldWidth, playH) * prefs.difficulty.spacingRatio)
                    .coerceAtLeast(state.birdSize * 3.6f)
                val lastPipe = movedPipes.lastOrNull()
                if (lastPipe == null || lastPipe.x <= state.worldWidth - pipeSpacing) {
                    val spawnX = if (lastPipe == null) {
                        state.worldWidth + 60f
                    } else {
                        maxOf(state.worldWidth + 30f, lastPipe.x + pipeSpacing)
                    }
                    movedPipes.add(
                        createPipe(
                            x = spawnX,
                            worldWidth = state.worldWidth,
                            playHeight = playH,
                            birdSize = state.birdSize,
                            difficulty = prefs.difficulty
                        )
                    )
                }

                val newScore = state.score + scoredThisFrame
                val newRecordReached = state.isNewRecord || (newScore > prefs.highScore && newScore > 0)
                if (scoredThisFrame > 0) {
                    soundEffects.playScore(prefs.soundEnabled)
                    if (newScore > prefs.highScore) {
                        viewModelScope.launch {
                            preferencesRepository.updateHighScore(newScore)
                        }
                    }
                }

                val hitGround = newBirdY + hitRadius >= playH
                val hitPipe = movedPipes.any { pipe ->
                    collidesWithPipe(
                        birdX = state.birdX,
                        birdY = newBirdY,
                        hitRadius = hitRadius,
                        pipe = pipe,
                        playHeight = playH
                    )
                }

                if (hitGround || hitPipe) {
                    soundEffects.playCrash(prefs.soundEnabled)
                    if (newScore > prefs.highScore) {
                        viewModelScope.launch {
                            preferencesRepository.updateHighScore(newScore)
                        }
                    }
                    val crashParticles = (updatedParticles + spawnCrashParticles(state.birdX, newBirdY, state.birdSize)).takeLast(50)
                    _worldState.value = state.copy(
                        phase = GamePhase.GAME_OVER,
                        birdY = newBirdY.coerceAtMost(playH - hitRadius),
                        birdVelocity = 0f,
                        birdRotation = newRotation,
                        pipes = movedPipes,
                        score = newScore,
                        isNewRecord = newRecordReached,
                        particles = crashParticles,
                        flashAlpha = 0.72f,
                        shakeIntensity = 18f * densityPx
                    )
                } else {
                    _worldState.value = state.copy(
                        birdY = newBirdY,
                        birdVelocity = adjustedVelocity,
                        birdRotation = newRotation,
                        wingPhase = state.wingPhase + dt * (if (adjustedVelocity < 0f) 18f else 9f),
                        pipes = movedPipes,
                        groundOffset = (state.groundOffset + scrollSpeed * dt) % 1000f,
                        cloudOffset = (state.cloudOffset + scrollSpeed * 0.18f * dt) % 10000f,
                        particles = updatedParticles,
                        score = newScore,
                        isNewRecord = newRecordReached,
                        flashAlpha = nextFlash,
                        shakeIntensity = nextShake
                    )
                }
            }
        }
    }

    fun selectBirdImage(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isImportingImage = true, statusMessage = null) }
            val bitmap = skinStorageManager.saveBirdFromUri(uri)
            if (bitmap != null) {
                preferencesRepository.setHasCustomBird(true)
                _uiState.update {
                    it.copy(
                        birdBitmap = bitmap,
                        isImportingImage = false,
                        statusMessage = "Đã cập nhật ảnh con chim!"
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isImportingImage = false,
                        statusMessage = "Không thể đọc ảnh này. Vui lòng chọn ảnh khác."
                    )
                }
            }
        }
    }

    fun selectObstacleImage(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isImportingImage = true, statusMessage = null) }
            val bitmap = skinStorageManager.saveObstacleFromUri(uri)
            if (bitmap != null) {
                preferencesRepository.setHasCustomObstacle(true)
                _uiState.update {
                    it.copy(
                        obstacleBitmap = bitmap,
                        isImportingImage = false,
                        statusMessage = "Đã cập nhật ảnh vật cản!"
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isImportingImage = false,
                        statusMessage = "Không thể đọc ảnh này. Vui lòng chọn ảnh khác."
                    )
                }
            }
        }
    }

    fun resetBirdImage() {
        viewModelScope.launch {
            skinStorageManager.clearBirdSkin()
            preferencesRepository.setHasCustomBird(false)
            _uiState.update {
                it.copy(
                    birdBitmap = null,
                    statusMessage = "Đã khôi phục chim mặc định."
                )
            }
        }
    }

    fun resetObstacleImage() {
        viewModelScope.launch {
            skinStorageManager.clearObstacleSkin()
            preferencesRepository.setHasCustomObstacle(false)
            _uiState.update {
                it.copy(
                    obstacleBitmap = null,
                    statusMessage = "Đã khôi phục ống nước mặc định."
                )
            }
        }
    }

    fun setBirdShape(shape: BirdShape) {
        viewModelScope.launch { preferencesRepository.setBirdShape(shape) }
    }

    fun setObstacleStyle(style: ObstacleStyle) {
        viewModelScope.launch { preferencesRepository.setObstacleStyle(style) }
    }

    fun setDifficulty(difficulty: Difficulty) {
        viewModelScope.launch { preferencesRepository.setDifficulty(difficulty) }
    }

    fun setSkyTheme(theme: SkyTheme) {
        viewModelScope.launch { preferencesRepository.setSkyTheme(theme) }
    }

    fun toggleSound() {
        val current = _uiState.value.preferences.soundEnabled
        viewModelScope.launch { preferencesRepository.setSoundEnabled(!current) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        soundEffects.release()
    }

    private fun createPipe(
        x: Float,
        worldWidth: Float,
        playHeight: Float,
        birdSize: Float,
        difficulty: Difficulty
    ): PipeObstacle {
        val pipeWidth = birdSize * 1.48f
        val gapHeight = (playHeight * difficulty.gapRatio).coerceIn(birdSize * 2.75f, playHeight * 0.42f)
        val margin = (playHeight * 0.14f).coerceAtLeast(gapHeight * 0.55f)
        val minCenter = margin + gapHeight * 0.5f
        val maxCenter = (playHeight - margin - gapHeight * 0.5f).coerceAtLeast(minCenter + 1f)
        val gapCenterY = minCenter + Random.nextFloat() * (maxCenter - minCenter)
        return PipeObstacle(
            id = nextPipeId++,
            x = x.coerceAtLeast(worldWidth * 0.85f),
            gapCenterY = gapCenterY,
            gapHeight = gapHeight,
            width = pipeWidth
        )
    }

    private fun collidesWithPipe(
        birdX: Float,
        birdY: Float,
        hitRadius: Float,
        pipe: PipeObstacle,
        playHeight: Float
    ): Boolean {
        val pipeLeft = pipe.x
        val pipeRight = pipe.x + pipe.width
        if (birdX + hitRadius <= pipeLeft || birdX - hitRadius >= pipeRight) return false

        val topPipeBottom = pipe.gapCenterY - pipe.gapHeight * 0.5f
        val bottomPipeTop = pipe.gapCenterY + pipe.gapHeight * 0.5f

        val hitsTop = circleIntersectsRect(
            cx = birdX,
            cy = birdY,
            r = hitRadius,
            left = pipeLeft,
            top = 0f,
            right = pipeRight,
            bottom = topPipeBottom
        )
        val hitsBottom = circleIntersectsRect(
            cx = birdX,
            cy = birdY,
            r = hitRadius,
            left = pipeLeft,
            top = bottomPipeTop,
            right = pipeRight,
            bottom = playHeight
        )
        return hitsTop || hitsBottom
    }

    private fun circleIntersectsRect(
        cx: Float,
        cy: Float,
        r: Float,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float
    ): Boolean {
        if (right <= left || bottom <= top) return false
        val closestX = cx.coerceIn(left, right)
        val closestY = cy.coerceIn(top, bottom)
        val dx = cx - closestX
        val dy = cy - closestY
        return (dx * dx + dy * dy) < (r * r)
    }

    private fun spawnFlapParticles(x: Float, y: Float, birdSize: Float): List<GameParticle> {
        return List(4) { index ->
            val angle = PI.toFloat() * (0.65f + index * 0.22f)
            val speed = birdSize * (1.1f + Random.nextFloat() * 0.9f)
            GameParticle(
                x = x - birdSize * 0.25f,
                y = y + birdSize * 0.1f,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed * 0.6f,
                life = 0.35f,
                maxLife = 0.35f,
                radius = birdSize * (0.07f + Random.nextFloat() * 0.05f),
                colorArgb = 0xFFFFFFFF
            )
        }
    }

    private fun spawnCrashParticles(x: Float, y: Float, birdSize: Float): List<GameParticle> {
        return List(14) { index ->
            val angle = (2f * PI.toFloat() * index) / 14f + Random.nextFloat() * 0.3f
            val speed = birdSize * (2.0f + Random.nextFloat() * 2.5f)
            GameParticle(
                x = x,
                y = y,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed,
                life = 0.55f,
                maxLife = 0.55f,
                radius = birdSize * (0.08f + Random.nextFloat() * 0.07f),
                colorArgb = if (index % 2 == 0) 0xFFFFC800 else 0xFFFF4B4B
            )
        }
    }

    private fun updateParticles(particles: List<GameParticle>, dt: Float): List<GameParticle> {
        if (particles.isEmpty()) return emptyList()
        return particles.mapNotNull { p ->
            val nextLife = p.life - dt
            if (nextLife <= 0f) null
            else p.copy(
                x = p.x + p.vx * dt,
                y = p.y + p.vy * dt,
                vy = p.vy + 350f * dt,
                life = nextLife
            )
        }
    }
}
