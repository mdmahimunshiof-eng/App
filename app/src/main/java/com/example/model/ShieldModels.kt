package com.example.model

import android.graphics.Bitmap
import android.graphics.RectF

enum class AppTab {
    SHIELD,
    STUDIO,
    RULES,
}

enum class ShieldMode {
    BROTHERS,
    SISTERS,
    UNIVERSAL,
}

enum class BlurStyle {
    LIQUID_FROST,
    HEAVY_BLUR,
    MOSAIC,
}

enum class SpeedPreset(val targetFps: Int, val captureWidthPx: Int) {
    ECO(targetFps = 8, captureWidthPx = 320),
    BALANCED(targetFps = 14, captureWidthPx = 420),
    ULTRA_FAST(targetFps = 22, captureWidthPx = 360),
}

enum class CoverageMode(
    val horizontalPadFactor: Float,
    val topPadFactor: Float,
    val bottomPadFactor: Float,
) {
    FACE_ONLY(horizontalPadFactor = 0.22f, topPadFactor = 0.28f, bottomPadFactor = 0.24f),
    FACE_AND_SHOULDERS(horizontalPadFactor = 0.58f, topPadFactor = 0.36f, bottomPadFactor = 1.45f),
    FULL_PORTRAIT(horizontalPadFactor = 0.88f, topPadFactor = 0.42f, bottomPadFactor = 2.65f),
}

enum class AppLanguage {
    BENGALI,
    ENGLISH,
}

enum class GlassThemeMode {
    DAYLIGHT,
    MIDNIGHT,
}

data class ShieldSettings(
    val mode: ShieldMode = ShieldMode.BROTHERS,
    val blurStyle: BlurStyle = BlurStyle.LIQUID_FROST,
    val speedPreset: SpeedPreset = SpeedPreset.BALANCED,
    val coverageMode: CoverageMode = CoverageMode.FACE_AND_SHOULDERS,
    val blurIntensity: Float = 0.78f,
    val autoPauseInSensitiveApps: Boolean = true,
    val showFloatingPill: Boolean = true,
    val language: AppLanguage = AppLanguage.BENGALI,
    val themeMode: GlassThemeMode = GlassThemeMode.DAYLIGHT,
    val totalFacesShielded: Long = 0L,
    val totalFramesScanned: Long = 0L,
    val lastLatencyMs: Int = 0,
    val totalSavedPhotos: Int = 0,
)

data class LiveTelemetry(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val activeFacesCount: Int = 0,
    val lastLatencyMs: Int = 0,
    val currentFps: Float = 0f,
    val sessionFacesBlurred: Int = 0,
    val sessionFramesScanned: Int = 0,
    val errorMessage: String? = null,
)

data class DetectedRegion(
    val rect: RectF,
    val cornerRadius: Float,
)

sealed interface StudioUiState {
    data object Idle : StudioUiState
    data object Processing : StudioUiState
    data class Ready(
        val originalBitmap: Bitmap,
        val blurredBitmap: Bitmap,
        val detectedRegionsCount: Int,
        val latencyMs: Int,
        val savedSuccess: Boolean = false,
    ) : StudioUiState
    data class Error(val message: String) : StudioUiState
}
