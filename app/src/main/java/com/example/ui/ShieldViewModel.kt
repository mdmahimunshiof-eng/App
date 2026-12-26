package com.example.ui

import android.app.Application
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ShieldPreferencesRepository
import com.example.engine.LocalBlurEngine
import com.example.model.AppLanguage
import com.example.model.BlurStyle
import com.example.model.CoverageMode
import com.example.model.DetectedRegion
import com.example.model.GlassThemeMode
import com.example.model.LiveTelemetry
import com.example.model.ShieldMode
import com.example.model.ShieldSettings
import com.example.model.SpeedPreset
import com.example.model.StudioUiState
import com.example.service.LiveShieldService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import kotlin.math.max

class ShieldViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ShieldPreferencesRepository(application.applicationContext)
    private val localBlurEngine = LocalBlurEngine()

    val settings: StateFlow<ShieldSettings> = repository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ShieldSettings(),
    )

    val telemetry: StateFlow<LiveTelemetry> = LiveShieldService.telemetry

    private val _studioState = MutableStateFlow<StudioUiState>(StudioUiState.Idle)
    val studioState: StateFlow<StudioUiState> = _studioState.asStateFlow()

    private var cachedOriginalBitmap: Bitmap? = null
    private var cachedRegions: List<DetectedRegion> = emptyList()
    private var cachedLatencyMs: Int = 0
    private var renderJob: Job? = null

    fun setMode(mode: ShieldMode) = viewModelScope.launch {
        repository.setMode(mode)
        if (cachedOriginalBitmap != null) {
            reDetectAndRenderStudio()
        }
    }

    fun setBlurStyle(style: BlurStyle) = viewModelScope.launch {
        repository.setBlurStyle(style)
        reRenderStudioOnly(style = style, intensity = settings.value.blurIntensity)
    }

    fun setSpeedPreset(preset: SpeedPreset) = viewModelScope.launch {
        repository.setSpeedPreset(preset)
    }

    fun setCoverageMode(coverage: CoverageMode) = viewModelScope.launch {
        repository.setCoverageMode(coverage)
        if (cachedOriginalBitmap != null) {
            reDetectAndRenderStudio(coverageOverride = coverage)
        }
    }

    fun setBlurIntensity(intensity: Float) = viewModelScope.launch {
        repository.setBlurIntensity(intensity)
        reRenderStudioOnly(style = settings.value.blurStyle, intensity = intensity)
    }

    fun setAutoPause(enabled: Boolean) = viewModelScope.launch {
        repository.setAutoPause(enabled)
    }

    fun setShowFloatingPill(enabled: Boolean) = viewModelScope.launch {
        repository.setShowFloatingPill(enabled)
    }

    fun setLanguage(language: AppLanguage) = viewModelScope.launch {
        repository.setLanguage(language)
    }

    fun setThemeMode(themeMode: GlassThemeMode) = viewModelScope.launch {
        repository.setThemeMode(themeMode)
    }

    fun resetLocalStats() = viewModelScope.launch {
        repository.resetStats()
    }

    fun processPickedPhoto(uri: Uri) {
        renderJob?.cancel()
        renderJob = viewModelScope.launch {
            _studioState.value = StudioUiState.Processing
            val loaded = withContext(Dispatchers.IO) {
                decodeSafeBitmap(getApplication(), uri, maxDimension = 1280)
            }
            if (loaded == null) {
                _studioState.value = StudioUiState.Error("Failed to open image locally.")
                return@launch
            }
            cachedOriginalBitmap = loaded
            reDetectAndRenderStudio()
        }
    }

    private fun reDetectAndRenderStudio(coverageOverride: CoverageMode? = null) {
        val original = cachedOriginalBitmap ?: return
        val current = settings.value
        val coverage = coverageOverride ?: current.coverageMode

        viewModelScope.launch {
            val detection = withContext(Dispatchers.Default) {
                localBlurEngine.detectRegions(
                    bitmap = original,
                    coverageMode = coverage,
                    shieldMode = current.mode,
                )
            }
            cachedRegions = detection.regions
            cachedLatencyMs = detection.latencyMs

            val blurred = withContext(Dispatchers.Default) {
                localBlurEngine.applyBlurRegions(
                    source = original,
                    regions = detection.regions,
                    style = current.blurStyle,
                    intensity = current.blurIntensity,
                )
            }

            if (detection.regions.isNotEmpty()) {
                repository.recordSessionStats(
                    facesAdded = detection.regions.size.toLong(),
                    framesAdded = 1L,
                    latencyMs = detection.latencyMs,
                )
            }

            _studioState.value = StudioUiState.Ready(
                originalBitmap = original,
                blurredBitmap = blurred,
                detectedRegionsCount = detection.regions.size,
                latencyMs = detection.latencyMs,
                savedSuccess = false,
            )
        }
    }

    private fun reRenderStudioOnly(style: BlurStyle, intensity: Float) {
        val original = cachedOriginalBitmap ?: return
        renderJob?.cancel()
        renderJob = viewModelScope.launch {
            val blurred = withContext(Dispatchers.Default) {
                localBlurEngine.applyBlurRegions(
                    source = original,
                    regions = cachedRegions,
                    style = style,
                    intensity = intensity,
                )
            }
            _studioState.value = StudioUiState.Ready(
                originalBitmap = original,
                blurredBitmap = blurred,
                detectedRegionsCount = cachedRegions.size,
                latencyMs = cachedLatencyMs,
                savedSuccess = false,
            )
        }
    }

    fun clearStudioPhoto() {
        cachedOriginalBitmap = null
        cachedRegions = emptyList()
        cachedLatencyMs = 0
        _studioState.value = StudioUiState.Idle
    }

    fun saveBlurredPhoto(onResult: (Boolean) -> Unit) {
        val ready = _studioState.value as? StudioUiState.Ready ?: return
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                writeBitmapToMediaStore(getApplication(), ready.blurredBitmap)
            }
            if (saved) {
                repository.incrementSavedPhotos()
                _studioState.value = ready.copy(savedSuccess = true)
            }
            onResult(saved)
        }
    }

    private fun decodeSafeBitmap(context: Context, uri: Uri, maxDimension: Int): Bitmap? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            val longest = max(boundsOpts.outWidth, boundsOpts.outHeight)
            var sampleSize = 1
            while (longest / sampleSize > maxDimension) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val bitmap = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null

            val rotation = readExifRotation(context, uri)
            if (rotation != 0f) {
                val matrix = Matrix().apply { postRotate(rotation) }
                Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            } else {
                bitmap
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun readExifRotation(context: Context, uri: Uri): Float {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        } catch (_: IOException) {
            0f
        }
    }

    private fun writeBitmapToMediaStore(context: Context, bitmap: Bitmap): Boolean {
        return try {
            val filename = "PordaShield_${System.currentTimeMillis()}.jpg"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/PordaShield")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }

            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return false

            context.contentResolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            } ?: return false

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    override fun onCleared() {
        localBlurEngine.close()
        super.onCleared()
    }
}
