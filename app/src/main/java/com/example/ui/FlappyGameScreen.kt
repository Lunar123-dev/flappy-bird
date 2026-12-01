package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.FlappyViewModel
import com.example.game.GamePhase

@Composable
fun FlappyGameScreen(
    viewModel: FlappyViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val worldState by viewModel.worldState.collectAsStateWithLifecycle()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var showCustomizeSheet by remember { mutableStateOf(false) }

    val birdPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { viewModel.selectBirdImage(it) }
    }

    val obstaclePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { viewModel.selectObstacleImage(it) }
    }

    // Pause automatically when app leaves foreground
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                viewModel.pauseGame()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Back button behavior
    BackHandler(enabled = showCustomizeSheet || worldState.phase == GamePhase.PLAYING) {
        if (showCustomizeSheet) {
            showCustomizeSheet = false
        } else if (worldState.phase == GamePhase.PLAYING) {
            viewModel.pauseGame()
        }
    }

    // Haptic feedback on crash
    LaunchedEffect(worldState.phase) {
        if (worldState.phase == GamePhase.GAME_OVER) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    // 60/120fps frame-synchronized physics loop
    LaunchedEffect(showCustomizeSheet) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L && !showCustomizeSheet) {
                    val dt = (frameNanos - lastNanos) / 1_000_000_000f
                    viewModel.stepPhysics(dt)
                }
                lastNanos = frameNanos
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                viewModel.updateWorldDimensions(
                    width = size.width.toFloat(),
                    height = size.height.toFloat(),
                    density = density.density
                )
            }
    ) {
        GameCanvas(
            worldState = worldState,
            birdBitmap = uiState.birdBitmap,
            obstacleBitmap = uiState.obstacleBitmap,
            birdShape = uiState.preferences.birdShape,
            obstacleStyle = uiState.preferences.obstacleStyle,
            skyTheme = uiState.preferences.skyTheme,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(showCustomizeSheet, worldState.phase) {
                    if (!showCustomizeSheet &&
                        (worldState.phase == GamePhase.READY || worldState.phase == GamePhase.PLAYING)
                    ) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.flap()
                        }
                    }
                }
        )

        GameHudOverlays(
            worldState = worldState,
            preferences = uiState.preferences,
            birdBitmap = uiState.birdBitmap,
            obstacleBitmap = uiState.obstacleBitmap,
            onPauseClick = { viewModel.pauseGame() },
            onResumeClick = { viewModel.resumeGame() },
            onRestartClick = {
                viewModel.resetToReady()
            },
            onHomeClick = {
                viewModel.resetToReady()
            },
            onOpenCustomize = {
                if (worldState.phase == GamePhase.PLAYING) {
                    viewModel.pauseGame()
                }
                showCustomizeSheet = true
            },
            onToggleSound = { viewModel.toggleSound() }
        )

        if (showCustomizeSheet) {
            CustomizeSkinsSheet(
                preferences = uiState.preferences,
                birdBitmap = uiState.birdBitmap,
                obstacleBitmap = uiState.obstacleBitmap,
                isImporting = uiState.isImportingImage,
                statusMessage = uiState.statusMessage,
                onDismiss = { showCustomizeSheet = false },
                onPickBirdClick = {
                    birdPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onResetBirdClick = { viewModel.resetBirdImage() },
                onSelectBirdShape = { viewModel.setBirdShape(it) },
                onPickObstacleClick = {
                    obstaclePickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onResetObstacleClick = { viewModel.resetObstacleImage() },
                onSelectObstacleStyle = { viewModel.setObstacleStyle(it) },
                onSelectDifficulty = { viewModel.setDifficulty(it) },
                onSelectSkyTheme = { viewModel.setSkyTheme(it) },
                onClearStatusMessage = { viewModel.clearStatusMessage() }
            )
        }
    }
}
