package com.example.data

enum class BirdShape(val label: String) {
    CIRCLE("Tròn"),
    ROUNDED("Bo góc"),
    FULL("Nguyên ảnh")
}

enum class ObstacleStyle(val label: String) {
    CROP_FRAME("Vừa khung"),
    TILED("Xếp lặp"),
    STRETCH("Kéo giãn")
}

enum class Difficulty(
    val label: String,
    val gravityFactor: Float,
    val flapFactor: Float,
    val speedFactor: Float,
    val gapRatio: Float,
    val spacingRatio: Float
) {
    CHILL(
        label = "Dễ",
        gravityFactor = 1.68f,
        flapFactor = -0.56f,
        speedFactor = 0.27f,
        gapRatio = 0.28f,
        spacingRatio = 0.68f
    ),
    CLASSIC(
        label = "Chuẩn",
        gravityFactor = 1.95f,
        flapFactor = -0.61f,
        speedFactor = 0.34f,
        gapRatio = 0.235f,
        spacingRatio = 0.62f
    ),
    TURBO(
        label = "Khó",
        gravityFactor = 2.25f,
        flapFactor = -0.66f,
        speedFactor = 0.43f,
        gapRatio = 0.20f,
        spacingRatio = 0.56f
    )
}

enum class SkyTheme(val label: String) {
    AUTO("Tự động"),
    DAY("Ban ngày"),
    SUNSET("Hoàng hôn"),
    NIGHT("Ban đêm")
}

data class GamePreferences(
    val highScore: Int = 0,
    val hasCustomBird: Boolean = false,
    val hasCustomObstacle: Boolean = false,
    val birdShape: BirdShape = BirdShape.CIRCLE,
    val obstacleStyle: ObstacleStyle = ObstacleStyle.CROP_FRAME,
    val difficulty: Difficulty = Difficulty.CLASSIC,
    val skyTheme: SkyTheme = SkyTheme.AUTO,
    val soundEnabled: Boolean = true
)
