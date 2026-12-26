package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.BlurStyle
import com.example.model.CoverageMode
import com.example.model.GlassThemeMode
import com.example.model.ShieldMode
import com.example.model.ShieldSettings
import com.example.model.SpeedPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.shieldDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "porda_shield_local_prefs"
)

class ShieldPreferencesRepository(private val context: Context) {

    private object Keys {
        val MODE = stringPreferencesKey("shield_mode")
        val BLUR_STYLE = stringPreferencesKey("blur_style")
        val SPEED_PRESET = stringPreferencesKey("speed_preset")
        val COVERAGE_MODE = stringPreferencesKey("coverage_mode")
        val BLUR_INTENSITY = floatPreferencesKey("blur_intensity")
        val AUTO_PAUSE = booleanPreferencesKey("auto_pause")
        val SHOW_FLOATING_PILL = booleanPreferencesKey("show_floating_pill")
        val LANGUAGE = stringPreferencesKey("app_language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val TOTAL_FACES_SHIELDED = longPreferencesKey("total_faces_shielded")
        val TOTAL_FRAMES_SCANNED = longPreferencesKey("total_frames_scanned")
        val LAST_LATENCY_MS = intPreferencesKey("last_latency_ms")
        val TOTAL_SAVED_PHOTOS = intPreferencesKey("total_saved_photos")
    }

    val settingsFlow: Flow<ShieldSettings> = context.shieldDataStore.data.map { prefs ->
        ShieldSettings(
            mode = prefs[Keys.MODE]?.let { runCatching { ShieldMode.valueOf(it) }.getOrNull() }
                ?: ShieldMode.BROTHERS,
            blurStyle = prefs[Keys.BLUR_STYLE]?.let { runCatching { BlurStyle.valueOf(it) }.getOrNull() }
                ?: BlurStyle.LIQUID_FROST,
            speedPreset = prefs[Keys.SPEED_PRESET]?.let { runCatching { SpeedPreset.valueOf(it) }.getOrNull() }
                ?: SpeedPreset.BALANCED,
            coverageMode = prefs[Keys.COVERAGE_MODE]?.let { runCatching { CoverageMode.valueOf(it) }.getOrNull() }
                ?: CoverageMode.FACE_AND_SHOULDERS,
            blurIntensity = prefs[Keys.BLUR_INTENSITY] ?: 0.78f,
            autoPauseInSensitiveApps = prefs[Keys.AUTO_PAUSE] ?: true,
            showFloatingPill = prefs[Keys.SHOW_FLOATING_PILL] ?: true,
            language = prefs[Keys.LANGUAGE]?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() }
                ?: AppLanguage.BENGALI,
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { GlassThemeMode.valueOf(it) }.getOrNull() }
                ?: GlassThemeMode.DAYLIGHT,
            totalFacesShielded = prefs[Keys.TOTAL_FACES_SHIELDED] ?: 0L,
            totalFramesScanned = prefs[Keys.TOTAL_FRAMES_SCANNED] ?: 0L,
            lastLatencyMs = prefs[Keys.LAST_LATENCY_MS] ?: 0,
            totalSavedPhotos = prefs[Keys.TOTAL_SAVED_PHOTOS] ?: 0,
        )
    }

    suspend fun setMode(mode: ShieldMode) {
        context.shieldDataStore.edit { it[Keys.MODE] = mode.name }
    }

    suspend fun setBlurStyle(style: BlurStyle) {
        context.shieldDataStore.edit { it[Keys.BLUR_STYLE] = style.name }
    }

    suspend fun setSpeedPreset(preset: SpeedPreset) {
        context.shieldDataStore.edit { it[Keys.SPEED_PRESET] = preset.name }
    }

    suspend fun setCoverageMode(coverage: CoverageMode) {
        context.shieldDataStore.edit { it[Keys.COVERAGE_MODE] = coverage.name }
    }

    suspend fun setBlurIntensity(intensity: Float) {
        context.shieldDataStore.edit { it[Keys.BLUR_INTENSITY] = intensity.coerceIn(0.2f, 1.0f) }
    }

    suspend fun setAutoPause(enabled: Boolean) {
        context.shieldDataStore.edit { it[Keys.AUTO_PAUSE] = enabled }
    }

    suspend fun setShowFloatingPill(enabled: Boolean) {
        context.shieldDataStore.edit { it[Keys.SHOW_FLOATING_PILL] = enabled }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.shieldDataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setThemeMode(themeMode: GlassThemeMode) {
        context.shieldDataStore.edit { it[Keys.THEME_MODE] = themeMode.name }
    }

    suspend fun recordSessionStats(facesAdded: Long, framesAdded: Long, latencyMs: Int) {
        context.shieldDataStore.edit { prefs ->
            prefs[Keys.TOTAL_FACES_SHIELDED] = (prefs[Keys.TOTAL_FACES_SHIELDED] ?: 0L) + facesAdded
            prefs[Keys.TOTAL_FRAMES_SCANNED] = (prefs[Keys.TOTAL_FRAMES_SCANNED] ?: 0L) + framesAdded
            if (latencyMs > 0) prefs[Keys.LAST_LATENCY_MS] = latencyMs
        }
    }

    suspend fun incrementSavedPhotos() {
        context.shieldDataStore.edit { prefs ->
            prefs[Keys.TOTAL_SAVED_PHOTOS] = (prefs[Keys.TOTAL_SAVED_PHOTOS] ?: 0) + 1
        }
    }

    suspend fun resetStats() {
        context.shieldDataStore.edit { prefs ->
            prefs[Keys.TOTAL_FACES_SHIELDED] = 0L
            prefs[Keys.TOTAL_FRAMES_SCANNED] = 0L
            prefs[Keys.LAST_LATENCY_MS] = 0
            prefs[Keys.TOTAL_SAVED_PHOTOS] = 0
        }
    }
}
