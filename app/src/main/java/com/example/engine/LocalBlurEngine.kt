package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.os.SystemClock
import com.example.model.BlurStyle
import com.example.model.CoverageMode
import com.example.model.DetectedRegion
import com.example.model.ShieldMode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 100% on-device face & portrait blur engine using bundled Google ML Kit Face Detection.
 * Zero network calls, ultra-fast processing designed for both live screen frames and studio photos.
 */
class LocalBlurEngine {

    private val fastDetector = FaceDetection.getClient(
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setContourMode(FaceDetectorOptions.CONTOUR_MODE_NONE)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_NONE)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_NONE)
            .setMinFaceSize(0.08f)
            .build()
    )

    data class DetectionResult(
        val regions: List<DetectedRegion>,
        val latencyMs: Int,
    )

    suspend fun detectRegions(
        bitmap: Bitmap,
        coverageMode: CoverageMode,
        shieldMode: ShieldMode,
        scaleX: Float = 1f,
        scaleY: Float = 1f,
    ): DetectionResult {
        val startMs = SystemClock.elapsedRealtime()
        val inputImage = InputImage.fromBitmap(bitmap, 0)

        val faces = suspendCancellableCoroutine { continuation ->
            fastDetector.process(inputImage)
                .addOnSuccessListener { detectedFaces ->
                    if (continuation.isActive) continuation.resume(detectedFaces)
                }
                .addOnFailureListener {
                    if (continuation.isActive) continuation.resume(emptyList())
                }
        }

        // Universal mode adds slightly wider margin for strict modesty protection
        val modeBoost = if (shieldMode == ShieldMode.UNIVERSAL) 1.16f else 1.0f
        val maxW = bitmap.width * scaleX
        val maxH = bitmap.height * scaleY

        val regions = faces.map { face ->
            val box = face.boundingBox
            val bw = box.width().toFloat()
            val bh = box.height().toFloat()

            val hPad = bw * coverageMode.horizontalPadFactor * modeBoost
            val tPad = bh * coverageMode.topPadFactor * modeBoost
            val bPad = bh * coverageMode.bottomPadFactor * modeBoost

            val left = max(0f, (box.left - hPad) * scaleX)
            val top = max(0f, (box.top - tPad) * scaleY)
            val right = min(maxW, (box.right + hPad) * scaleX)
            val bottom = min(maxH, (box.bottom + bPad) * scaleY)
            val corner = min(right - left, bottom - top) * 0.24f

            DetectedRegion(
                rect = RectF(left, top, right, bottom),
                cornerRadius = corner.coerceIn(18f, 96f),
            )
        }

        val elapsed = (SystemClock.elapsedRealtime() - startMs).toInt().coerceAtLeast(1)
        return DetectionResult(regions = regions, latencyMs = elapsed)
    }

    /**
     * Renders fast on-device modesty blur directly onto a mutable copy of the input bitmap.
     */
    fun applyBlurRegions(
        source: Bitmap,
        regions: List<DetectedRegion>,
        style: BlurStyle,
        intensity: Float,
    ): Bitmap {
        val output = source.copy(Bitmap.Config.ARGB_8888, true)
        if (regions.isEmpty()) return output

        val canvas = Canvas(output)
        val clampedIntensity = intensity.coerceIn(0.2f, 1.0f)

        regions.forEach { region ->
            val rect = RectF(region.rect)
            val intRect = Rect(
                rect.left.roundToInt().coerceIn(0, output.width),
                rect.top.roundToInt().coerceIn(0, output.height),
                rect.right.roundToInt().coerceIn(0, output.width),
                rect.bottom.roundToInt().coerceIn(0, output.height),
            )
            if (intRect.width() <= 4 || intRect.height() <= 4) return@forEach

            val clipPath = Path().apply {
                addRoundRect(rect, region.cornerRadius, region.cornerRadius, Path.Direction.CW)
            }

            canvas.save()
            canvas.clipPath(clipPath)

            val crop = Bitmap.createBitmap(
                source,
                intRect.left,
                intRect.top,
                intRect.width(),
                intRect.height(),
            )

            when (style) {
                BlurStyle.LIQUID_FROST -> {
                    val factor = (0.03f + (1f - clampedIntensity) * 0.08f).coerceIn(0.025f, 0.14f)
                    val blurred = downscaleBlur(crop, factor)
                    canvas.drawBitmap(blurred, null, rect, Paint(Paint.FILTER_BITMAP_FLAG))
                    blurred.recycle()

                    // Soft frosted Liquid Glass veil + specular sheen
                    val veilPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            rect.left, rect.top, rect.right, rect.bottom,
                            Color.argb((125 + (clampedIntensity * 65)).toInt(), 242, 247, 244),
                            Color.argb((95 + (clampedIntensity * 60)).toInt(), 210, 226, 217),
                            Shader.TileMode.CLAMP,
                        )
                    }
                    canvas.drawRect(rect, veilPaint)
                }

                BlurStyle.HEAVY_BLUR -> {
                    val factor = (0.018f + (1f - clampedIntensity) * 0.05f).coerceIn(0.015f, 0.09f)
                    val blurred = downscaleBlur(crop, factor)
                    canvas.drawBitmap(blurred, null, rect, Paint(Paint.FILTER_BITMAP_FLAG))
                    blurred.recycle()

                    // Second pass subtle darkening for high-privacy heavy blur
                    val tintPaint = Paint().apply {
                        color = Color.argb((42 + clampedIntensity * 52).toInt(), 24, 34, 28)
                    }
                    canvas.drawRect(rect, tintPaint)
                }

                BlurStyle.MOSAIC -> {
                    val factor = (0.022f + (1f - clampedIntensity) * 0.06f).coerceIn(0.018f, 0.10f)
                    val smallW = max(3, (crop.width * factor).roundToInt())
                    val smallH = max(3, (crop.height * factor).roundToInt())
                    val tiny = Bitmap.createScaledBitmap(crop, smallW, smallH, false)
                    val mosaicPaint = Paint().apply { isFilterBitmap = false }
                    canvas.drawBitmap(tiny, null, rect, mosaicPaint)
                    tiny.recycle()
                }
            }

            crop.recycle()
            canvas.restore()

            // Crisp translucent glass rim around the shielded region
            val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                strokeWidth = 2.5f
                shader = LinearGradient(
                    rect.left, rect.top, rect.right, rect.bottom,
                    Color.argb(190, 255, 255, 255),
                    Color.argb(55, 255, 255, 255),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRoundRect(rect, region.cornerRadius, region.cornerRadius, rimPaint)
        }

        return output
    }

    /**
     * Ultra-fast two-stage bilinear downscale/upscale Gaussian-like blur (~1-3ms per region).
     */
    private fun downscaleBlur(source: Bitmap, scaleFactor: Float): Bitmap {
        val midW = max(4, (source.width * 0.25f).roundToInt())
        val midH = max(4, (source.height * 0.25f).roundToInt())
        val lowW = max(3, (source.width * scaleFactor).roundToInt())
        val lowH = max(3, (source.height * scaleFactor).roundToInt())

        val step1 = Bitmap.createScaledBitmap(source, midW, midH, true)
        val step2 = Bitmap.createScaledBitmap(step1, lowW, lowH, true)
        val step3 = Bitmap.createScaledBitmap(step2, midW, midH, true)
        val out = Bitmap.createScaledBitmap(step3, source.width, source.height, true)

        if (step1 !== source) step1.recycle()
        step2.recycle()
        step3.recycle()
        return out
    }

    fun close() {
        runCatching { fastDetector.close() }
    }
}
