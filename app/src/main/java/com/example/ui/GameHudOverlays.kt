package com.example.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GamePreferences
import com.example.game.GamePhase
import com.example.game.GameWorldState
import com.example.game.PipeObstacle
import com.example.ui.theme.EmeraldPipe
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.SunGold

@Composable
fun GameHudOverlays(
    worldState: GameWorldState,
    preferences: GamePreferences,
    birdBitmap: ImageBitmap?,
    obstacleBitmap: ImageBitmap?,
    onPauseClick: () -> Unit,
    onResumeClick: () -> Unit,
    onRestartClick: () -> Unit,
    onHomeClick: () -> Unit,
    onOpenCustomize: () -> Unit,
    onToggleSound: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        when (worldState.phase) {
            GamePhase.READY -> {
                ReadyHudOverlay(
                    preferences = preferences,
                    birdBitmap = birdBitmap,
                    obstacleBitmap = obstacleBitmap,
                    onOpenCustomize = onOpenCustomize,
                    onToggleSound = onToggleSound
                )
            }
            GamePhase.PLAYING -> {
                PlayingHudOverlay(
                    score = worldState.score,
                    soundEnabled = preferences.soundEnabled,
                    onPauseClick = onPauseClick,
                    onToggleSound = onToggleSound
                )
            }
            GamePhase.PAUSED -> {
                PlayingHudOverlay(
                    score = worldState.score,
                    soundEnabled = preferences.soundEnabled,
                    onPauseClick = onResumeClick,
                    onToggleSound = onToggleSound
                )
                PausedOverlay(
                    onResumeClick = onResumeClick,
                    onRestartClick = onRestartClick,
                    onOpenCustomize = onOpenCustomize,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            GamePhase.GAME_OVER -> {
                GameOverOverlay(
                    score = worldState.score,
                    highScore = preferences.highScore,
                    isNewRecord = worldState.isNewRecord,
                    onRestartClick = onRestartClick,
                    onOpenCustomize = onOpenCustomize,
                    onHomeClick = onHomeClick,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }
}

@Composable
private fun ReadyHudOverlay(
    preferences: GamePreferences,
    birdBitmap: ImageBitmap?,
    obstacleBitmap: ImageBitmap?,
    onOpenCustomize: () -> Unit,
    onToggleSound: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "tapPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.78f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Top bar: High score + Sound toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFF1C2430).copy(alpha = 0.55f),
                contentColor = Color.White,
                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = SunGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Kỷ lục: ${preferences.highScore}",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            SoundToggleChip(
                enabled = preferences.soundEnabled,
                onClick = onToggleSound
            )
        }

        // Title Banner positioned neatly above the bobbing bird
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 64.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "FLAPPY STUDIO",
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = FredokaFontFamily,
                    color = Color.White,
                    shadow = Shadow(
                        color = Color(0xFF1C2430),
                        offset = Offset(0f, 6f),
                        blurRadius = 6f
                    )
                ),
                textAlign = TextAlign.Center
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = SunGold,
                contentColor = Color(0xFF3F2E00),
                border = BorderStroke(2.dp, Color.White),
                modifier = Modifier.padding(top = 6.dp)
            ) {
                Text(
                    text = "${preferences.difficulty.label} • ${preferences.skyTheme.label}",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }

        // Bottom Prompt & Quick Customize Dock
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 28.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier
                    .scale(pulseScale)
                    .alpha(pulseAlpha)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF1C2430).copy(alpha = 0.62f))
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.TouchApp,
                    contentDescription = null,
                    tint = SunGold,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Chạm màn hình để bay!",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
            }

            Surface(
                onClick = onOpenCustomize,
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(2.dp, Color.White),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_customize_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Mini Bird & Pipe Skin Previews
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Canvas(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF2CB7F7), Color(0xFF9BE2FF))
                                    )
                                )
                        ) {
                            drawBirdSprite(
                                center = Offset(size.width * 0.5f, size.height * 0.5f),
                                birdSize = size.minDimension * 0.7f,
                                rotation = -8f,
                                wingPhase = 0.5f,
                                birdBitmap = birdBitmap,
                                birdShape = preferences.birdShape
                            )
                        }
                        Canvas(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF2CB7F7), Color(0xFF9BE2FF))
                                    )
                                )
                        ) {
                            val w = size.width * 0.54f
                            drawPipePair(
                                pipe = PipeObstacle(
                                    id = 0L,
                                    x = (size.width - w) * 0.5f,
                                    gapCenterY = size.height * 0.5f,
                                    gapHeight = size.height * 0.30f,
                                    width = w
                                ),
                                playHeight = size.height,
                                obstacleBitmap = obstacleBitmap,
                                obstacleStyle = preferences.obstacleStyle
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Đổi ảnh Chim & Vật cản",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Chọn ảnh từ thư viện máy",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.PhotoLibrary,
                                contentDescription = "Mở thư viện tùy chỉnh ảnh",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayingHudOverlay(
    score: Int,
    soundEnabled: Boolean,
    onPauseClick: () -> Unit,
    onToggleSound: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Score counter
        Text(
            text = score.toString(),
            style = MaterialTheme.typography.displayLarge.copy(
                fontFamily = FredokaFontFamily,
                fontSize = 58.sp,
                color = Color.White,
                shadow = Shadow(
                    color = Color(0xFF1C2430),
                    offset = Offset(0f, 6f),
                    blurRadius = 6f
                )
            ),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 8.dp)
                .testTag("live_score_text")
        )

        Row(
            modifier = Modifier.align(Alignment.TopEnd),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SoundToggleChip(enabled = soundEnabled, onClick = onToggleSound)
            Surface(
                onClick = onPauseClick,
                shape = CircleShape,
                color = Color(0xFF1C2430).copy(alpha = 0.55f),
                contentColor = Color.White,
                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.35f)),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("pause_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Pause,
                        contentDescription = "Tạm dừng"
                    )
                }
            }
        }
    }
}

@Composable
private fun PausedOverlay(
    onResumeClick: () -> Unit,
    onRestartClick: () -> Unit,
    onOpenCustomize: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(2.dp, Color.White),
        shadowElevation = 10.dp,
        modifier = modifier
            .widthIn(max = 360.dp)
            .fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Đang tạm dừng",
                style = MaterialTheme.typography.headlineMedium
            )
            Button(
                onClick = onResumeClick,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("resume_button")
            ) {
                Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Tiếp tục chơi")
            }
            FilledTonalButton(
                onClick = onOpenCustomize,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("paused_customize_button")
            ) {
                Icon(imageVector = Icons.Filled.PhotoLibrary, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Đổi ảnh Chim & Vật cản")
            }
            OutlinedButton(
                onClick = onRestartClick,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("paused_restart_button")
            ) {
                Icon(imageVector = Icons.Filled.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Chơi lại từ đầu")
            }
        }
    }
}

@Composable
private fun GameOverOverlay(
    score: Int,
    highScore: Int,
    isNewRecord: Boolean,
    onRestartClick: () -> Unit,
    onOpenCustomize: () -> Unit,
    onHomeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val medalInfo = when {
        score >= 50 -> Triple("Bạch kim", Color(0xFF9BF0FF), Color(0xFF004C5E))
        score >= 30 -> Triple("Vàng", Color(0xFFFFD54F), Color(0xFF4A3500))
        score >= 15 -> Triple("Bạc", Color(0xFFE0E6ED), Color(0xFF283240))
        score >= 5 -> Triple("Đồng", Color(0xFFE09F67), Color(0xFF4A2506))
        else -> null
    }

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(2.dp, Color.White),
        shadowElevation = 12.dp,
        modifier = modifier
            .widthIn(max = 390.dp)
            .fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Kết thúc!",
                style = MaterialTheme.typography.displayMedium.copy(fontSize = 34.sp),
                color = MaterialTheme.colorScheme.onSurface
            )

            if (isNewRecord) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = SunGold,
                    contentColor = Color(0xFF3F2E00)
                ) {
                    Text(
                        text = "KỶ LỤC MỚI!",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Medal column
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Huy chương",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (medalInfo != null) {
                            Surface(
                                shape = CircleShape,
                                color = medalInfo.second,
                                border = BorderStroke(2.dp, Color.White),
                                modifier = Modifier.size(54.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.EmojiEvents,
                                        contentDescription = "Huy chương ${medalInfo.first}",
                                        tint = medalInfo.third,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            Text(
                                text = medalInfo.first,
                                style = MaterialTheme.typography.labelLarge
                            )
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                                modifier = Modifier.size(54.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "—",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = "Cố lên!",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Score & Best Score column
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Điểm số",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = score.toString(),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("gameover_score_text")
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Kỷ lục",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = highScore.toString(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onRestartClick,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPipe),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("play_again_button")
            ) {
                Icon(imageVector = Icons.Filled.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Chơi lại",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            FilledTonalButton(
                onClick = onOpenCustomize,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("gameover_customize_button")
            ) {
                Icon(imageVector = Icons.Filled.PhotoLibrary, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Đổi ảnh Chim & Vật cản")
            }

            TextButton(
                onClick = onHomeClick,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("gameover_home_button")
            ) {
                Icon(imageVector = Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Về màn hình chính")
            }
        }
    }
}

@Composable
private fun SoundToggleChip(
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color(0xFF1C2430).copy(alpha = 0.55f),
        contentColor = Color.White,
        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.35f)),
        modifier = Modifier
            .size(48.dp)
            .testTag("sound_toggle_button")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (enabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                contentDescription = if (enabled) "Tắt âm thanh" else "Bật âm thanh"
            )
        }
    }
}
