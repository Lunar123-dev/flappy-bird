package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.gameDataStore: DataStore<Preferences> by preferencesDataStore(name = "flappy_studio_prefs")

class GamePreferencesRepository(private val context: Context) {

    private object Keys {
        val HIGH_SCORE = intPreferencesKey("high_score")
        val HAS_CUSTOM_BIRD = booleanPreferencesKey("has_custom_bird")
        val HAS_CUSTOM_OBSTACLE = booleanPreferencesKey("has_custom_obstacle")
        val BIRD_SHAPE = stringPreferencesKey("bird_shape")
        val OBSTACLE_STYLE = stringPreferencesKey("obstacle_style")
        val DIFFICULTY = stringPreferencesKey("difficulty")
        val SKY_THEME = stringPreferencesKey("sky_theme")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
    }

    val preferences: Flow<GamePreferences> = context.gameDataStore.data.map { prefs ->
        GamePreferences(
            highScore = prefs[Keys.HIGH_SCORE] ?: 0,
            hasCustomBird = prefs[Keys.HAS_CUSTOM_BIRD] ?: false,
            hasCustomObstacle = prefs[Keys.HAS_CUSTOM_OBSTACLE] ?: false,
            birdShape = prefs[Keys.BIRD_SHAPE]?.let { name ->
                BirdShape.entries.firstOrNull { it.name == name }
            } ?: BirdShape.CIRCLE,
            obstacleStyle = prefs[Keys.OBSTACLE_STYLE]?.let { name ->
                ObstacleStyle.entries.firstOrNull { it.name == name }
            } ?: ObstacleStyle.CROP_FRAME,
            difficulty = prefs[Keys.DIFFICULTY]?.let { name ->
                Difficulty.entries.firstOrNull { it.name == name }
            } ?: Difficulty.CLASSIC,
            skyTheme = prefs[Keys.SKY_THEME]?.let { name ->
                SkyTheme.entries.firstOrNull { it.name == name }
            } ?: SkyTheme.AUTO,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true
        )
    }

    suspend fun updateHighScore(score: Int) {
        context.gameDataStore.edit { prefs ->
            val current = prefs[Keys.HIGH_SCORE] ?: 0
            if (score > current) {
                prefs[Keys.HIGH_SCORE] = score
            }
        }
    }

    suspend fun setHasCustomBird(enabled: Boolean) {
        context.gameDataStore.edit { prefs ->
            prefs[Keys.HAS_CUSTOM_BIRD] = enabled
        }
    }

    suspend fun setHasCustomObstacle(enabled: Boolean) {
        context.gameDataStore.edit { prefs ->
            prefs[Keys.HAS_CUSTOM_OBSTACLE] = enabled
        }
    }

    suspend fun setBirdShape(shape: BirdShape) {
        context.gameDataStore.edit { prefs ->
            prefs[Keys.BIRD_SHAPE] = shape.name
        }
    }

    suspend fun setObstacleStyle(style: ObstacleStyle) {
        context.gameDataStore.edit { prefs ->
            prefs[Keys.OBSTACLE_STYLE] = style.name
        }
    }

    suspend fun setDifficulty(difficulty: Difficulty) {
        context.gameDataStore.edit { prefs ->
            prefs[Keys.DIFFICULTY] = difficulty.name
        }
    }

    suspend fun setSkyTheme(theme: SkyTheme) {
        context.gameDataStore.edit { prefs ->
            prefs[Keys.SKY_THEME] = theme.name
        }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.gameDataStore.edit { prefs ->
            prefs[Keys.SOUND_ENABLED] = enabled
        }
    }
}
