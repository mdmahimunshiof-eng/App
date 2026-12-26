package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FaceRetouchingOff
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AppStrings
import com.example.model.BlurStyle
import com.example.model.ShieldSettings
import com.example.model.StudioUiState
import com.example.ui.components.GlassBadgePill
import com.example.ui.components.LiquidBounceClickable
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.LocalGlassPalette
import kotlin.math.roundToInt

@Composable
fun StudioScreen(
    settings: ShieldSettings,
    studioState: StudioUiState,
    strings: AppStrings,
    onPickPhoto: () -> Unit,
    onSelectBlurStyle: (BlurStyle) -> Unit,
    onChangeIntensity: (Float) -> Unit,
    onSavePhoto: () -> Unit,
    onClearPhoto: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val glass = LocalGlassPalette.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 600.dp),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 116.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header
        item {
            Column {
                GlassBadgePill(
                    text = strings.offlineBadge,
                    leadingIcon = Icons.Rounded.Lock,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = strings.studioTitle,
                    style = MaterialTheme.typography.displayMedium,
                    color = glass.textPrimary,
                )
                Text(
                    text = strings.studioSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = glass.textSecondary,
                )
            }
        }

        // Main Studio Canvas Card
        item {
            when (studioState) {
                StudioUiState.Idle -> StudioEmptyPreviewCard(
                    strings = strings,
                    onPickPhoto = onPickPhoto,
                )

                StudioUiState.Processing -> {
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            CircularProgressIndicator(
                                color = glass.accent,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(40.dp),
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = strings.studioProcessing,
                                style = MaterialTheme.typography.titleMedium,
                                color = glass.textPrimary,
                            )
                        }
                    }
                }

                is StudioUiState.Error -> {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        ) {
                            Text(
                                text = studioState.message,
                                style = MaterialTheme.typography.bodyLarge,
                                color = glass.danger,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            LiquidBounceClickable(
                                onClick = onPickPhoto,
                                shape = CircleShape,
                                testTag = "retry_pick_photo_button",
                                modifier = Modifier
                                    .height(48.dp)
                                    .background(glass.accent, CircleShape)
                                    .padding(horizontal = 20.dp),
                            ) {
                                Text(
                                    text = strings.btnPickPhoto,
                                    color = glass.onAccent,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }

                is StudioUiState.Ready -> {
                    StudioComparisonCard(
                        original = studioState.originalBitmap,
                        blurred = studioState.blurredBitmap,
                        regionsCount = studioState.detectedRegionsCount,
                        latencyMs = studioState.latencyMs,
                        savedSuccess = studioState.savedSuccess,
                        strings = strings,
                        onSavePhoto = onSavePhoto,
                        onPickAnother = onClearPhoto,
                    )
                }
            }
        }

        // Blur Style Selector Chips
        item {
            LiquidGlassCard(contentPadding = 16.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = strings.sectionBlurStyle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = glass.textPrimary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StudioStyleChip(
                            label = strings.styleFrostTitle,
                            icon = Icons.Rounded.WaterDrop,
                            selected = settings.blurStyle == BlurStyle.LIQUID_FROST,
                            onClick = { onSelectBlurStyle(BlurStyle.LIQUID_FROST) },
                            testTag = "studio_style_frost",
                            modifier = Modifier.weight(1f),
                        )
                        StudioStyleChip(
                            label = strings.styleHeavyTitle,
                            icon = Icons.Rounded.BlurOn,
                            selected = settings.blurStyle == BlurStyle.HEAVY_BLUR,
                            onClick = { onSelectBlurStyle(BlurStyle.HEAVY_BLUR) },
                            testTag = "studio_style_heavy",
                            modifier = Modifier.weight(1f),
                        )
                        StudioStyleChip(
                            label = strings.styleMosaicTitle,
                            icon = Icons.Rounded.GridView,
                            selected = settings.blurStyle == BlurStyle.MOSAIC,
                            onClick = { onSelectBlurStyle(BlurStyle.MOSAIC) },
                            testTag = "studio_style_mosaic",
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = strings.labelBlurIntensity,
                            style = MaterialTheme.typography.labelLarge,
                            color = glass.textPrimary,
                        )
                        Text(
                            text = "${(settings.blurIntensity * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = glass.accent,
                        )
                    }
                    Slider(
                        value = settings.blurIntensity,
                        onValueChange = onChangeIntensity,
                        valueRange = 0.2f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = glass.accent,
                            activeTrackColor = glass.accent,
                            inactiveTrackColor = glass.accentSoft,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioEmptyPreviewCard(
    strings: AppStrings,
    onPickPhoto: () -> Unit,
) {
    val glass = LocalGlassPalette.current
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_studio_preview_1798325275575)
    } else {
        null
    }

    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 30.dp,
        contentPadding = 14.dp,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(22.dp)),
            ) {
                AsyncImage(
                    model = R.drawable.img_studio_preview_1798325275575,
                    contentDescription = strings.studioEmptyTitle,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Column(
                modifier = Modifier.padding(horizontal = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = strings.studioEmptyTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = glass.textPrimary,
                )
                Text(
                    text = strings.studioEmptyDesc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = glass.textSecondary,
                )
            }

            LiquidBounceClickable(
                onClick = onPickPhoto,
                shape = CircleShape,
                testTag = "pick_photo_studio_button",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .shadow(10.dp, CircleShape, ambientColor = glass.accent.copy(alpha = 0.3f))
                    .background(glass.accent, CircleShape)
                    .border(1.dp, glass.borderHighlight.copy(alpha = 0.5f), CircleShape),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        tint = glass.onAccent,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.btnPickPhoto,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = glass.onAccent,
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioComparisonCard(
    original: Bitmap,
    blurred: Bitmap,
    regionsCount: Int,
    latencyMs: Int,
    savedSuccess: Boolean,
    strings: AppStrings,
    onSavePhoto: () -> Unit,
    onPickAnother: () -> Unit,
) {
    val glass = LocalGlassPalette.current
    var splitFraction by remember { mutableFloatStateOf(0.85f) }
    val originalImage = remember(original) { original.asImageBitmap() }
    val blurredImage = remember(blurred) { blurred.asImageBitmap() }

    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 30.dp,
        contentPadding = 14.dp,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Latency + Face Count pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassBadgePill(
                    text = "$latencyMs ${strings.msUnit}",
                    leadingIcon = Icons.Rounded.Bolt,
                )
                GlassBadgePill(
                    text = if (regionsCount > 0) {
                        "${strings.metricShielded}: $regionsCount"
                    } else {
                        strings.labelNoFacesFound
                    },
                    leadingIcon = Icons.Rounded.FaceRetouchingOff,
                )
            }

            // Interactive Before/After split view
            androidx.compose.foundation.layout.BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(original.width.toFloat() / original.height.toFloat().coerceAtLeast(1f))
                    .clip(RoundedCornerShape(22.dp))
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            val newFraction = (change.position.x / size.width.toFloat()).coerceIn(0.06f, 0.94f)
                            splitFraction = newFraction
                        }
                    },
            ) {
                val dividerX = maxWidth * splitFraction

                // Original underneath
                Image(
                    bitmap = originalImage,
                    contentDescription = strings.labelOriginal,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )

                // Blurred revealed on the left side up to splitFraction
                Image(
                    bitmap = blurredImage,
                    contentDescription = strings.labelBlurred,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            clipRect(right = size.width * splitFraction) {
                                this@drawWithContent.drawContent()
                            }
                        },
                )

                // Crisp vertical frosted glass divider line
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(2.dp)
                        .offset(x = dividerX - 1.dp)
                        .background(Color.White.copy(alpha = 0.92f))
                )

                // Sliding Liquid Glass handle orb
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .align(Alignment.CenterStart)
                        .offset(x = dividerX - 17.dp)
                        .shadow(8.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.88f))
                        .border(1.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CompareArrows,
                        contentDescription = strings.labelDragCompare,
                        tint = glass.accent,
                        modifier = Modifier.size(18.dp),
                    )
                }

                // Subtle bottom percentage pill
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.52f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${strings.labelBlurred} ${(splitFraction * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                    )
                }
            }

            if (savedSuccess) {
                GlassBadgePill(
                    text = strings.labelSavedOk,
                    leadingIcon = Icons.Rounded.CheckCircle,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LiquidBounceClickable(
                    onClick = onPickAnother,
                    shape = CircleShape,
                    testTag = "clear_studio_photo_button",
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .background(glass.chipFill, CircleShape)
                        .border(1.dp, glass.borderHighlight, CircleShape),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = glass.textPrimary,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.btnClearPhoto,
                            style = MaterialTheme.typography.labelLarge,
                            color = glass.textPrimary,
                        )
                    }
                }

                LiquidBounceClickable(
                    onClick = onSavePhoto,
                    shape = CircleShape,
                    testTag = "save_blurred_photo_button",
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .background(glass.accent, CircleShape)
                        .border(1.dp, glass.borderHighlight.copy(alpha = 0.5f), CircleShape),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            tint = glass.onAccent,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.btnSavePhoto,
                            style = MaterialTheme.typography.labelLarge,
                            color = glass.onAccent,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioStyleChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val glass = LocalGlassPalette.current
    LiquidBounceClickable(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        testTag = testTag,
        modifier = modifier
            .height(62.dp)
            .background(if (selected) glass.accent else glass.chipFill, RoundedCornerShape(16.dp))
            .border(
                1.dp,
                if (selected) glass.borderHighlight.copy(alpha = 0.6f) else glass.borderSoft,
                RoundedCornerShape(16.dp),
            ),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) glass.onAccent else glass.textPrimary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = if (selected) glass.onAccent else glass.textPrimary,
                maxLines = 1,
            )
        }
    }
}
