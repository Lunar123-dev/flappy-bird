package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.data.BirdShape
import com.example.data.ObstacleStyle
import com.example.data.SkyTheme
import com.example.game.GameWorldState
import com.example.game.PipeObstacle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun GameCanvas(
    worldState: GameWorldState,
    birdBitmap: ImageBitmap?,
    obstacleBitmap: ImageBitmap?,
    birdShape: BirdShape,
    obstacleStyle: ObstacleStyle,
    skyTheme: SkyTheme,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height
        if (width <= 0f || height <= 0f) return@Canvas

        val groundH = if (worldState.groundHeight > 0f) worldState.groundHeight else height * 0.13f
        val playH = (height - groundH).coerceAtLeast(100f)

        val shakeX = if (worldState.shakeIntensity > 0.5f) {
            sin(worldState.shakeIntensity * 1.9f) * worldState.shakeIntensity
        } else 0f
        val shakeY = if (worldState.shakeIntensity > 0.5f) {
            cos(worldState.shakeIntensity * 2.3f) * worldState.shakeIntensity * 0.7f
        } else 0f

        val resolvedSky = resolveSkyTheme(skyTheme, worldState.score)

        translate(left = shakeX, top = shakeY) {
            // 1. Sky backdrop
            drawSkyBackdrop(
                width = width,
                playHeight = playH,
                sky = resolvedSky,
                cloudOffset = worldState.cloudOffset
            )

            // 2. Obstacles
            worldState.pipes.forEach { pipe ->
                drawPipePair(
                    pipe = pipe,
                    playHeight = playH,
                    obstacleBitmap = obstacleBitmap,
                    obstacleStyle = obstacleStyle
                )
            }

            // 3. Scrolling ground
            drawScrollingGround(
                width = width,
                height = height,
                playHeight = playH,
                groundHeight = groundH,
                groundOffset = worldState.groundOffset,
                sky = resolvedSky
            )

            // 4. Particles
            worldState.particles.forEach { p ->
                val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
                drawCircle(
                    color = Color(p.colorArgb).copy(alpha = alpha),
                    radius = p.radius,
                    center = Offset(p.x, p.y)
                )
            }

            // 5. Bird
            val birdSize = if (worldState.birdSize > 0f) worldState.birdSize else min(width, playH) * 0.12f
            val birdX = if (worldState.birdX > 0f) worldState.birdX else width * 0.28f
            val birdY = if (worldState.birdY > 0f) worldState.birdY else playH * 0.44f
            drawBirdSprite(
                center = Offset(birdX, birdY),
                birdSize = birdSize,
                rotation = worldState.birdRotation,
                wingPhase = worldState.wingPhase,
                birdBitmap = birdBitmap,
                birdShape = birdShape
            )
        }

        // 6. Impact flash
        if (worldState.flashAlpha > 0.01f) {
            drawRect(
                color = Color.White.copy(alpha = worldState.flashAlpha.coerceIn(0f, 0.85f)),
                size = size
            )
        }
    }
}

private enum class ActiveSky { DAY, SUNSET, NIGHT }

private fun resolveSkyTheme(skyTheme: SkyTheme, score: Int): ActiveSky {
    return when (skyTheme) {
        SkyTheme.DAY -> ActiveSky.DAY
        SkyTheme.SUNSET -> ActiveSky.SUNSET
        SkyTheme.NIGHT -> ActiveSky.NIGHT
        SkyTheme.AUTO -> when ((score / 10) % 3) {
            0 -> ActiveSky.DAY
            1 -> ActiveSky.SUNSET
            else -> ActiveSky.NIGHT
        }
    }
}

private fun DrawScope.drawSkyBackdrop(
    width: Float,
    playHeight: Float,
    sky: ActiveSky,
    cloudOffset: Float
) {
    val skyColors = when (sky) {
        ActiveSky.DAY -> listOf(Color(0xFF2CB7F7), Color(0xFF7BD8FF), Color(0xFFD2F3FF))
        ActiveSky.SUNSET -> listOf(Color(0xFF3E3A7E), Color(0xFFD96570), Color(0xFFFFC178))
        ActiveSky.NIGHT -> listOf(Color(0xFF0A1428), Color(0xFF15294A), Color(0xFF244370))
    }

    drawRect(
        brush = Brush.verticalGradient(colors = skyColors, startY = 0f, endY = playHeight),
        topLeft = Offset.Zero,
        size = Size(width, playHeight + 4f)
    )

    // Sun, Sunset Sun, or Moon + Stars
    when (sky) {
        ActiveSky.DAY -> {
            val sunCenter = Offset(width * 0.80f, playHeight * 0.19f)
            drawCircle(
                color = Color(0xFFFFF3B0).copy(alpha = 0.35f),
                radius = width * 0.13f,
                center = sunCenter
            )
            drawCircle(
                color = Color(0xFFFFDF6B),
                radius = width * 0.075f,
                center = sunCenter
            )
        }
        ActiveSky.SUNSET -> {
            val sunCenter = Offset(width * 0.72f, playHeight * 0.62f)
            drawCircle(
                color = Color(0xFFFF9E5E).copy(alpha = 0.28f),
                radius = width * 0.22f,
                center = sunCenter
            )
            drawCircle(
                color = Color(0xFFFFCF70),
                radius = width * 0.12f,
                center = sunCenter
            )
        }
        ActiveSky.NIGHT -> {
            // Twinkling stars
            for (i in 0 until 24) {
                val sx = ((i * 197 + 43) % 100) / 100f * width
                val sy = ((i * 131 + 19) % 68) / 100f * playHeight
                val sr = if (i % 3 == 0) 3.2f else 1.8f
                drawCircle(
                    color = Color.White.copy(alpha = if (i % 2 == 0) 0.85f else 0.45f),
                    radius = sr,
                    center = Offset(sx, sy)
                )
            }
            val moonCenter = Offset(width * 0.80f, playHeight * 0.19f)
            drawCircle(
                color = Color(0xFFEAF2FF).copy(alpha = 0.22f),
                radius = width * 0.12f,
                center = moonCenter
            )
            drawCircle(
                color = Color(0xFFF6F9FF),
                radius = width * 0.072f,
                center = moonCenter
            )
        }
    }

    // Parallax Clouds
    val cloudColor = when (sky) {
        ActiveSky.DAY -> Color.White.copy(alpha = 0.82f)
        ActiveSky.SUNSET -> Color(0xFFFFE1CC).copy(alpha = 0.65f)
        ActiveSky.NIGHT -> Color(0xFF3E5E8E).copy(alpha = 0.45f)
    }
    val cloudCycle = width * 1.4f
    for (i in 0 until 5) {
        val baseX = ((i * width * 0.34f - cloudOffset) % cloudCycle + cloudCycle) % cloudCycle - width * 0.2f
        val baseY = playHeight * (0.20f + (i % 3) * 0.14f)
        val scale = 0.8f + (i % 2) * 0.35f
        drawCloudCluster(Offset(baseX, baseY), scale * (min(width, playHeight) * 0.08f), cloudColor)
    }

    // Distant silhouette hills above ground
    val hillColor = when (sky) {
        ActiveSky.DAY -> Color(0xFF8BE0B5).copy(alpha = 0.65f)
        ActiveSky.SUNSET -> Color(0xFF7D496E).copy(alpha = 0.55f)
        ActiveSky.NIGHT -> Color(0xFF1A3358).copy(alpha = 0.85f)
    }
    val hillSpan = width * 0.65f
    val hillShift = (cloudOffset * 1.6f) % hillSpan
    var hx = -hillShift - hillSpan * 0.5f
    while (hx < width + hillSpan) {
        drawCircle(
            color = hillColor,
            radius = hillSpan * 0.45f,
            center = Offset(hx + hillSpan * 0.4f, playHeight + hillSpan * 0.16f)
        )
        hx += hillSpan * 0.68f
    }
}

private fun DrawScope.drawCloudCluster(center: Offset, unit: Float, color: Color) {
    drawCircle(color = color, radius = unit * 0.9f, center = center)
    drawCircle(color = color, radius = unit * 0.72f, center = Offset(center.x - unit * 0.85f, center.y + unit * 0.18f))
    drawCircle(color = color, radius = unit * 0.76f, center = Offset(center.x + unit * 0.9f, center.y + unit * 0.15f))
    drawRoundRect(
        color = color,
        topLeft = Offset(center.x - unit * 1.25f, center.y + unit * 0.05f),
        size = Size(unit * 2.55f, unit * 0.85f),
        cornerRadius = CornerRadius(unit * 0.45f, unit * 0.45f)
    )
}

private fun DrawScope.drawScrollingGround(
    width: Float,
    height: Float,
    playHeight: Float,
    groundHeight: Float,
    groundOffset: Float,
    sky: ActiveSky
) {
    val grassTop = when (sky) {
        ActiveSky.DAY -> Color(0xFF6AD428)
        ActiveSky.SUNSET -> Color(0xFF56A82E)
        ActiveSky.NIGHT -> Color(0xFF2B6B46)
    }
    val grassStripe = when (sky) {
        ActiveSky.DAY -> Color(0xFF52B816)
        ActiveSky.SUNSET -> Color(0xFF428B20)
        ActiveSky.NIGHT -> Color(0xFF1F5335)
    }
    val dirtColor = when (sky) {
        ActiveSky.DAY -> Color(0xFFDAB676)
        ActiveSky.SUNSET -> Color(0xFFB58958)
        ActiveSky.NIGHT -> Color(0xFF4F463B)
    }

    val grassBandHeight = (groundHeight * 0.24f).coerceAtLeast(16f)

    // Earth body
    drawRect(
        color = dirtColor,
        topLeft = Offset(0f, playHeight + grassBandHeight),
        size = Size(width, height - playHeight - grassBandHeight)
    )

    // Grass strip
    drawRect(
        color = grassTop,
        topLeft = Offset(0f, playHeight),
        size = Size(width, grassBandHeight)
    )

    // Diagonal animated grass chevrons
    val stripeSpacing = grassBandHeight * 1.6f
    val shift = groundOffset % stripeSpacing
    var sx = -shift - stripeSpacing
    while (sx < width + stripeSpacing) {
        val path = Path().apply {
            moveTo(sx, playHeight + grassBandHeight)
            lineTo(sx + stripeSpacing * 0.42f, playHeight)
            lineTo(sx + stripeSpacing * 0.72f, playHeight)
            lineTo(sx + stripeSpacing * 0.30f, playHeight + grassBandHeight)
            close()
        }
        drawPath(path = path, color = grassStripe)
        sx += stripeSpacing
    }

    // Crisp dark divider lines
    drawLine(
        color = Color(0xFF1C2430),
        start = Offset(0f, playHeight),
        end = Offset(width, playHeight),
        strokeWidth = 4f
    )
    drawLine(
        color = Color(0xFF1C2430).copy(alpha = 0.45f),
        start = Offset(0f, playHeight + grassBandHeight),
        end = Offset(width, playHeight + grassBandHeight),
        strokeWidth = 3f
    )
}

fun DrawScope.drawPipePair(
    pipe: PipeObstacle,
    playHeight: Float,
    obstacleBitmap: ImageBitmap?,
    obstacleStyle: ObstacleStyle
) {
    val topHeight = (pipe.gapCenterY - pipe.gapHeight * 0.5f).coerceAtLeast(0f)
    val bottomTop = (pipe.gapCenterY + pipe.gapHeight * 0.5f).coerceAtMost(playHeight)
    val bottomHeight = (playHeight - bottomTop).coerceAtLeast(0f)

    if (obstacleBitmap == null) {
        if (topHeight > 0f) {
            drawClassicPipe(
                x = pipe.x,
                y = 0f,
                width = pipe.width,
                height = topHeight,
                capAtBottom = true
            )
        }
        if (bottomHeight > 0f) {
            drawClassicPipe(
                x = pipe.x,
                y = bottomTop,
                width = pipe.width,
                height = bottomHeight,
                capAtBottom = false
            )
        }
    } else {
        if (topHeight > 0f) {
            drawCustomObstacleColumn(
                x = pipe.x,
                y = 0f,
                width = pipe.width,
                height = topHeight,
                bitmap = obstacleBitmap,
                style = obstacleStyle,
                capAtBottom = true
            )
        }
        if (bottomHeight > 0f) {
            drawCustomObstacleColumn(
                x = pipe.x,
                y = bottomTop,
                width = pipe.width,
                height = bottomHeight,
                bitmap = obstacleBitmap,
                style = obstacleStyle,
                capAtBottom = false
            )
        }
    }
}

private fun DrawScope.drawClassicPipe(
    x: Float,
    y: Float,
    width: Float,
    height: Float,
    capAtBottom: Boolean
) {
    val capHeight = (width * 0.36f).coerceAtMost(height)
    val capOverhang = width * 0.08f
    val outlineColor = Color(0xFF1E3A10)
    val bodyBrush = Brush.horizontalGradient(
        colors = listOf(
            Color(0xFF47B300),
            Color(0xFF84EC33),
            Color(0xFF58CC02),
            Color(0xFF398E00)
        ),
        startX = x,
        endX = x + width
    )

    // Main shaft
    drawRect(
        brush = bodyBrush,
        topLeft = Offset(x, y),
        size = Size(width, height)
    )
    drawRect(
        color = Color.White.copy(alpha = 0.25f),
        topLeft = Offset(x + width * 0.18f, y),
        size = Size(width * 0.12f, height)
    )
    drawRect(
        color = outlineColor,
        topLeft = Offset(x, y),
        size = Size(width, height),
        style = Stroke(width = 4f)
    )

    // Pipe rim cap
    if (capHeight > 4f) {
        val capY = if (capAtBottom) y + height - capHeight else y
        val capX = x - capOverhang
        val capW = width + capOverhang * 2f
        val capBrush = Brush.horizontalGradient(
            colors = listOf(
                Color(0xFF4FBF00),
                Color(0xFF9AF54D),
                Color(0xFF5DD104),
                Color(0xFF348300)
            ),
            startX = capX,
            endX = capX + capW
        )
        drawRoundRect(
            brush = capBrush,
            topLeft = Offset(capX, capY),
            size = Size(capW, capHeight),
            cornerRadius = CornerRadius(10f, 10f)
        )
        drawRoundRect(
            color = outlineColor,
            topLeft = Offset(capX, capY),
            size = Size(capW, capHeight),
            cornerRadius = CornerRadius(10f, 10f),
            style = Stroke(width = 4f)
        )
    }
}

private fun DrawScope.drawCustomObstacleColumn(
    x: Float,
    y: Float,
    width: Float,
    height: Float,
    bitmap: ImageBitmap,
    style: ObstacleStyle,
    capAtBottom: Boolean
) {
    val cornerRadius = 16f
    val path = Path().apply {
        addRoundRect(
            RoundRect(
                rect = Rect(x, y, x + width, y + height),
                topLeft = if (capAtBottom) CornerRadius.Zero else CornerRadius(cornerRadius, cornerRadius),
                topRight = if (capAtBottom) CornerRadius.Zero else CornerRadius(cornerRadius, cornerRadius),
                bottomLeft = if (capAtBottom) CornerRadius(cornerRadius, cornerRadius) else CornerRadius.Zero,
                bottomRight = if (capAtBottom) CornerRadius(cornerRadius, cornerRadius) else CornerRadius.Zero
            )
        )
    }

    clipPath(path) {
        // Dark fallback backdrop behind transparent stickers
        drawRect(
            color = Color(0xFF202A38),
            topLeft = Offset(x, y),
            size = Size(width, height)
        )

        when (style) {
            ObstacleStyle.CROP_FRAME -> {
                val (srcOffset, srcSize) = computeCenterCrop(
                    srcW = bitmap.width,
                    srcH = bitmap.height,
                    dstW = width,
                    dstH = height
                )
                drawImage(
                    image = bitmap,
                    srcOffset = srcOffset,
                    srcSize = srcSize,
                    dstOffset = IntOffset(x.roundToInt(), y.roundToInt()),
                    dstSize = IntSize(width.roundToInt().coerceAtLeast(1), height.roundToInt().coerceAtLeast(1))
                )
            }
            ObstacleStyle.TILED -> {
                val aspect = bitmap.height.toFloat() / bitmap.width.coerceAtLeast(1).toFloat()
                val tileH = (width * aspect).coerceIn(width * 0.55f, width * 1.6f)
                if (capAtBottom) {
                    var ty = y + height - tileH
                    while (ty + tileH > y - 2f) {
                        drawImage(
                            image = bitmap,
                            dstOffset = IntOffset(x.roundToInt(), ty.roundToInt()),
                            dstSize = IntSize(width.roundToInt().coerceAtLeast(1), tileH.roundToInt().coerceAtLeast(1))
                        )
                        ty -= tileH
                    }
                } else {
                    var ty = y
                    while (ty < y + height) {
                        drawImage(
                            image = bitmap,
                            dstOffset = IntOffset(x.roundToInt(), ty.roundToInt()),
                            dstSize = IntSize(width.roundToInt().coerceAtLeast(1), tileH.roundToInt().coerceAtLeast(1))
                        )
                        ty += tileH
                    }
                }
            }
            ObstacleStyle.STRETCH -> {
                drawImage(
                    image = bitmap,
                    dstOffset = IntOffset(x.roundToInt(), y.roundToInt()),
                    dstSize = IntSize(width.roundToInt().coerceAtLeast(1), height.roundToInt().coerceAtLeast(1))
                )
            }
        }

        // Subtle left highlight strip so hitbox edge reads clearly over any bright/dark photo
        drawRect(
            color = Color.White.copy(alpha = 0.14f),
            topLeft = Offset(x, y),
            size = Size(width * 0.12f, height)
        )
    }

    // Crisp outer frame
    drawPath(
        path = path,
        color = Color(0xFF1C2430),
        style = Stroke(width = 4.5f)
    )
    drawPath(
        path = path,
        color = Color.White.copy(alpha = 0.45f),
        style = Stroke(width = 1.8f)
    )
}

fun DrawScope.drawBirdSprite(
    center: Offset,
    birdSize: Float,
    rotation: Float,
    wingPhase: Float,
    birdBitmap: ImageBitmap?,
    birdShape: BirdShape
) {
    rotate(degrees = rotation, pivot = center) {
        if (birdBitmap == null) {
            drawDefaultVectorBird(center = center, birdSize = birdSize, wingPhase = wingPhase)
        } else {
            val half = birdSize * 0.5f
            val topLeft = Offset(center.x - half, center.y - half)
            when (birdShape) {
                BirdShape.CIRCLE -> {
                    val ovalPath = Path().apply {
                        addOval(Rect(topLeft, Size(birdSize, birdSize)))
                    }
                    val (srcOffset, srcSize) = computeCenterCrop(
                        srcW = birdBitmap.width,
                        srcH = birdBitmap.height,
                        dstW = 1f,
                        dstH = 1f
                    )
                    clipPath(ovalPath) {
                        drawImage(
                            image = birdBitmap,
                            srcOffset = srcOffset,
                            srcSize = srcSize,
                            dstOffset = IntOffset(topLeft.x.roundToInt(), topLeft.y.roundToInt()),
                            dstSize = IntSize(birdSize.roundToInt().coerceAtLeast(1), birdSize.roundToInt().coerceAtLeast(1))
                        )
                    }
                    drawCircle(
                        color = Color.White,
                        radius = half,
                        center = center,
                        style = Stroke(width = 4.5f)
                    )
                    drawCircle(
                        color = Color(0xFF1C2430),
                        radius = half + 1.5f,
                        center = center,
                        style = Stroke(width = 2.2f)
                    )
                }
                BirdShape.ROUNDED -> {
                    val radius = birdSize * 0.24f
                    val roundPath = Path().apply {
                        addRoundRect(
                            RoundRect(
                                rect = Rect(topLeft, Size(birdSize, birdSize)),
                                cornerRadius = CornerRadius(radius, radius)
                            )
                        )
                    }
                    val (srcOffset, srcSize) = computeCenterCrop(
                        srcW = birdBitmap.width,
                        srcH = birdBitmap.height,
                        dstW = 1f,
                        dstH = 1f
                    )
                    clipPath(roundPath) {
                        drawImage(
                            image = birdBitmap,
                            srcOffset = srcOffset,
                            srcSize = srcSize,
                            dstOffset = IntOffset(topLeft.x.roundToInt(), topLeft.y.roundToInt()),
                            dstSize = IntSize(birdSize.roundToInt().coerceAtLeast(1), birdSize.roundToInt().coerceAtLeast(1))
                        )
                    }
                    drawPath(
                        path = roundPath,
                        color = Color.White,
                        style = Stroke(width = 4.5f)
                    )
                    drawPath(
                        path = roundPath,
                        color = Color(0xFF1C2430),
                        style = Stroke(width = 2.0f)
                    )
                }
                BirdShape.FULL -> {
                    val imgAspect = birdBitmap.width.toFloat() / birdBitmap.height.coerceAtLeast(1).toFloat()
                    val drawW: Float
                    val drawH: Float
                    if (imgAspect >= 1f) {
                        drawW = birdSize * 1.12f
                        drawH = drawW / imgAspect
                    } else {
                        drawH = birdSize * 1.12f
                        drawW = drawH * imgAspect
                    }
                    clipRect(
                        left = center.x - drawW * 0.5f,
                        top = center.y - drawH * 0.5f,
                        right = center.x + drawW * 0.5f,
                        bottom = center.y + drawH * 0.5f
                    ) {
                        drawImage(
                            image = birdBitmap,
                            dstOffset = IntOffset(
                                (center.x - drawW * 0.5f).roundToInt(),
                                (center.y - drawH * 0.5f).roundToInt()
                            ),
                            dstSize = IntSize(drawW.roundToInt().coerceAtLeast(1), drawH.roundToInt().coerceAtLeast(1))
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawDefaultVectorBird(
    center: Offset,
    birdSize: Float,
    wingPhase: Float
) {
    val r = birdSize * 0.46f
    val outline = Color(0xFF2B2118)

    // Body
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFE55C), Color(0xFFFFB703)),
            center = Offset(center.x - r * 0.15f, center.y - r * 0.2f),
            radius = r * 1.3f
        ),
        topLeft = Offset(center.x - r * 1.05f, center.y - r * 0.9f),
        size = Size(r * 2.1f, r * 1.8f)
    )
    // Belly highlight
    drawOval(
        color = Color(0xFFFFF4B8),
        topLeft = Offset(center.x - r * 0.65f, center.y + r * 0.05f),
        size = Size(r * 1.25f, r * 0.72f)
    )
    // Body outline
    drawOval(
        color = outline,
        topLeft = Offset(center.x - r * 1.05f, center.y - r * 0.9f),
        size = Size(r * 2.1f, r * 1.8f),
        style = Stroke(width = 3.5f)
    )

    // Eye
    val eyeCenter = Offset(center.x + r * 0.36f, center.y - r * 0.24f)
    drawCircle(color = Color.White, radius = r * 0.34f, center = eyeCenter)
    drawCircle(color = outline, radius = r * 0.34f, center = eyeCenter, style = Stroke(width = 2.8f))
    drawCircle(color = outline, radius = r * 0.14f, center = Offset(eyeCenter.x + r * 0.08f, eyeCenter.y))
    drawCircle(color = Color.White, radius = r * 0.05f, center = Offset(eyeCenter.x + r * 0.12f, eyeCenter.y - r * 0.05f))

    // Beak
    val beakTop = Path().apply {
        moveTo(center.x + r * 0.65f, center.y - r * 0.02f)
        lineTo(center.x + r * 1.32f, center.y + r * 0.16f)
        lineTo(center.x + r * 0.65f, center.y + r * 0.26f)
        close()
    }
    drawPath(path = beakTop, color = Color(0xFFFF7B00))
    drawPath(path = beakTop, color = outline, style = Stroke(width = 2.6f, cap = StrokeCap.Round))

    val beakBottom = Path().apply {
        moveTo(center.x + r * 0.65f, center.y + r * 0.26f)
        lineTo(center.x + r * 1.18f, center.y + r * 0.28f)
        lineTo(center.x + r * 0.65f, center.y + r * 0.48f)
        close()
    }
    drawPath(path = beakBottom, color = Color(0xFFE05300))
    drawPath(path = beakBottom, color = outline, style = Stroke(width = 2.6f, cap = StrokeCap.Round))

    // Animated Wing
    val wingOffsetY = sin(wingPhase) * r * 0.22f
    val wingCenter = Offset(center.x - r * 0.32f, center.y + r * 0.06f + wingOffsetY)
    drawOval(
        color = Color(0xFFFFFDF0),
        topLeft = Offset(wingCenter.x - r * 0.45f, wingCenter.y - r * 0.28f),
        size = Size(r * 0.90f, r * 0.56f)
    )
    drawOval(
        color = outline,
        topLeft = Offset(wingCenter.x - r * 0.45f, wingCenter.y - r * 0.28f),
        size = Size(r * 0.90f, r * 0.56f),
        style = Stroke(width = 2.8f)
    )
}

private fun computeCenterCrop(srcW: Int, srcH: Int, dstW: Float, dstH: Float): Pair<IntOffset, IntSize> {
    if (srcW <= 0 || srcH <= 0 || dstW <= 0f || dstH <= 0f) {
        return IntOffset.Zero to IntSize(srcW.coerceAtLeast(1), srcH.coerceAtLeast(1))
    }
    val srcAspect = srcW.toFloat() / srcH.toFloat()
    val dstAspect = dstW / dstH
    return if (srcAspect > dstAspect) {
        val cropW = (srcH * dstAspect).roundToInt().coerceIn(1, srcW)
        val offsetX = ((srcW - cropW) / 2).coerceAtLeast(0)
        IntOffset(offsetX, 0) to IntSize(cropW, srcH)
    } else {
        val cropH = (srcW / dstAspect).roundToInt().coerceIn(1, srcH)
        val offsetY = ((srcH - cropH) / 2).coerceAtLeast(0)
        IntOffset(0, offsetY) to IntSize(srcW, cropH)
    }
}
