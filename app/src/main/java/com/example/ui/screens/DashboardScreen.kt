package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppStrings
import com.example.model.GlassThemeMode
import com.example.model.LiveTelemetry
import com.example.model.ShieldMode
import com.example.model.ShieldSettings
import com.example.ui.components.GlassBadgePill
import com.example.ui.components.LiquidBounceClickable
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.PlusJakartaSansFontFamily

@Composable
fun DashboardScreen(
    settings: ShieldSettings,
    telemetry: LiveTelemetry,
    strings: AppStrings,
    hasOverlayPermission: Boolean,
    hasNotificationPermission: Boolean,
    onStartShield: () -> Unit,
    onTogglePause: () -> Unit,
    onStopShield: () -> Unit,
    onSelectMode: (ShieldMode) -> Unit,
    onRequestOverlay: () -> Unit,
    onRequestNotification: () -> Unit,
    onOpenStudio: () -> Unit,
    onToggleTheme: () -> Unit,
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
        // Header row inspired by clean iOS 27 greeting widget
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    GlassBadgePill(
                        text = strings.offlineBadge,
                        leadingIcon = Icons.Rounded.Lock,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = strings.appTitle,
                        style = MaterialTheme.typography.displayMedium,
                        color = glass.textPrimary,
                    )
                    Text(
                        text = strings.appSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = glass.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Quick theme orb button (>= 48dp touch target)
                LiquidBounceClickable(
                    onClick = onToggleTheme,
                    shape = CircleShape,
                    testTag = "theme_toggle_button",
                    modifier = Modifier
                        .size(50.dp)
                        .background(glass.pillFill, CircleShape)
                        .border(1.dp, glass.borderHighlight, CircleShape),
                ) {
                    Icon(
                        imageVector = if (settings.themeMode == GlassThemeMode.DAYLIGHT) {
                            Icons.Rounded.DarkMode
                        } else {
                            Icons.Rounded.LightMode
                        },
                        contentDescription = strings.prefTheme,
                        tint = glass.textPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        // Hero Liquid Glass Shield Control Card
        item {
            HeroShieldCard(
                telemetry = telemetry,
                strings = strings,
                onStartShield = onStartShield,
                onTogglePause = onTogglePause,
                onStopShield = onStopShield,
            )
        }

        // Modesty Profile Switcher (Brothers / Sisters / Universal)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.sectionMode,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = glass.textPrimary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ModeGlassTile(
                        title = strings.modeBrothersTitle,
                        icon = Icons.Rounded.VisibilityOff,
                        selected = settings.mode == ShieldMode.BROTHERS,
                        onClick = { onSelectMode(ShieldMode.BROTHERS) },
                        testTag = "mode_brothers_chip",
                        modifier = Modifier.weight(1f),
                    )
                    ModeGlassTile(
                        title = strings.modeSistersTitle,
                        icon = Icons.Rounded.VerifiedUser,
                        selected = settings.mode == ShieldMode.SISTERS,
                        onClick = { onSelectMode(ShieldMode.SISTERS) },
                        testTag = "mode_sisters_chip",
                        modifier = Modifier.weight(1f),
                    )
                    ModeGlassTile(
                        title = strings.modeUniversalTitle,
                        icon = Icons.Rounded.Public,
                        selected = settings.mode == ShieldMode.UNIVERSAL,
                        onClick = { onSelectMode(ShieldMode.UNIVERSAL) },
                        testTag = "mode_universal_chip",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Bento Metrics Widgets (Latency Gauge Ring + Protected Stats)
        item {
            val activeLatency = if (telemetry.lastLatencyMs > 0) telemetry.lastLatencyMs else settings.lastLatencyMs
            val totalBlurred = settings.totalFacesShielded + telemetry.sessionFacesBlurred
            val totalScanned = settings.totalFramesScanned + telemetry.sessionFramesScanned

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Circular liquid glass performance gauge widget
                LiquidGlassCard(
                    modifier = Modifier.weight(1f),
                    contentPadding = 16.dp,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = glass.accent,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = strings.metricSpeed,
                                style = MaterialTheme.typography.labelLarge,
                                color = glass.textSecondary,
                                maxLines = 1,
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        SpeedProgressRing(
                            latencyMs = activeLatency,
                            msUnit = strings.msUnit,
                            accentColor = glass.accent,
                            trackColor = glass.accentSoft,
                            textColor = glass.textPrimary,
                        )
                    }
                }

                // Total shielded & scanned summary widget
                LiquidGlassCard(
                    modifier = Modifier.weight(1f),
                    contentPadding = 16.dp,
                ) {
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(126.dp),
                    ) {
                        MetricLine(
                            label = strings.metricShielded,
                            value = "$totalBlurred",
                            icon = Icons.Rounded.Shield,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(glass.borderSoft),
                        )
                        MetricLine(
                            label = strings.metricFrames,
                            value = "$totalScanned",
                            icon = Icons.Rounded.Layers,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(glass.borderSoft),
                        )
                        MetricLine(
                            label = strings.metricSaved,
                            value = "${settings.totalSavedPhotos}",
                            icon = Icons.Rounded.Person,
                        )
                    }
                }
            }
        }

        // Permission Setup Widget (only prominent when permissions needed, compact checkmarks when ready)
        item {
            LiquidGlassCard(contentPadding = 16.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = strings.sectionSetup,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = glass.textPrimary,
                    )

                    PermissionGlassRow(
                        icon = Icons.Rounded.Layers,
                        title = strings.permOverlayTitle,
                        description = strings.permOverlayDesc,
                        granted = hasOverlayPermission,
                        grantLabel = strings.permGrantBtn,
                        readyLabel = strings.permReady,
                        onGrantClick = onRequestOverlay,
                        testTag = "grant_overlay_button",
                    )

                    PermissionGlassRow(
                        icon = Icons.Rounded.NotificationsActive,
                        title = strings.permNotifTitle,
                        description = strings.permNotifDesc,
                        granted = hasNotificationPermission,
                        grantLabel = strings.permGrantBtn,
                        readyLabel = strings.permReady,
                        onGrantClick = onRequestNotification,
                        testTag = "grant_notification_button",
                    )
                }
            }
        }

        // Quick Launch Photo Modesty Studio Card
        item {
            LiquidBounceClickable(
                onClick = onOpenStudio,
                shape = RoundedCornerShape(26.dp),
                testTag = "open_studio_shortcut",
            ) {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = 18.dp,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(glass.accentSoft)
                                .border(1.dp, glass.accent.copy(alpha = 0.25f), RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoFixHigh,
                                contentDescription = null,
                                tint = glass.accent,
                                modifier = Modifier.size(25.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.studioCardTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = glass.textPrimary,
                            )
                            Text(
                                text = strings.studioCardDesc,
                                style = MaterialTheme.typography.bodyMedium,
                                color = glass.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = strings.studioCardAction,
                            tint = glass.textSecondary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroShieldCard(
    telemetry: LiveTelemetry,
    strings: AppStrings,
    onStartShield: () -> Unit,
    onTogglePause: () -> Unit,
    onStopShield: () -> Unit,
) {
    val glass = LocalGlassPalette.current
    val active = telemetry.isRunning && !telemetry.isPaused
    val paused = telemetry.isRunning && telemetry.isPaused

    val infiniteTransition = rememberInfiniteTransition(label = "orb_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_scale",
    )

    val statusColor by animateColorAsState(
        targetValue = when {
            active -> glass.accent
            paused -> glass.warning
            else -> glass.textSecondary
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "status_color",
    )

    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 30.dp,
        contentPadding = 20.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Glowing Liquid Glass Shield Orb
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(72.dp),
                ) {
                    if (active) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .graphicsLayer {
                                    scaleX = pulseScale
                                    scaleY = pulseScale
                                }
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            glass.accent.copy(alpha = 0.34f),
                                            Color.Transparent,
                                        )
                                    ),
                                    CircleShape,
                                )
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .shadow(
                                elevation = if (active) 14.dp else 4.dp,
                                shape = CircleShape,
                                ambientColor = statusColor,
                                spotColor = statusColor,
                            )
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = if (active) {
                                        listOf(glass.accent, glass.accent.copy(alpha = 0.78f))
                                    } else if (paused) {
                                        listOf(glass.warning, glass.warning.copy(alpha = 0.78f))
                                    } else {
                                        listOf(glass.chipFill, glass.pillFill)
                                    }
                                )
                            )
                            .border(1.2.dp, glass.borderHighlight, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (paused) Icons.Rounded.Pause else Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = if (active || paused) glass.onAccent else glass.accent,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = when {
                                active -> strings.statusActive
                                paused -> strings.statusPaused
                                else -> strings.statusReady
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = glass.textPrimary,
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = when {
                            active -> strings.statusActiveDesc
                            paused -> strings.statusPausedDesc
                            else -> strings.statusReadyDesc
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = glass.textSecondary,
                    )
                    if (telemetry.isRunning) {
                        Spacer(modifier = Modifier.height(6.dp))
                        GlassBadgePill(
                            text = "${strings.liveFacesLabel}: ${telemetry.activeFacesCount}",
                            tint = statusColor,
                        )
                    }
                }
            }

            // Primary Action Liquid Glass Capsules
            if (!telemetry.isRunning) {
                LiquidBounceClickable(
                    onClick = onStartShield,
                    shape = CircleShape,
                    testTag = "start_live_shield_button",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .shadow(12.dp, CircleShape, ambientColor = glass.accent.copy(alpha = 0.35f))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(glass.accent, glass.accent.copy(alpha = 0.84f))
                            ),
                            CircleShape,
                        )
                        .border(1.dp, glass.borderHighlight.copy(alpha = 0.6f), CircleShape),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = glass.onAccent,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.btnStartShield,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = glass.onAccent,
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LiquidBounceClickable(
                        onClick = onTogglePause,
                        shape = CircleShape,
                        testTag = "pause_resume_shield_button",
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .background(if (paused) glass.accent else glass.accentSoft, CircleShape)
                            .border(1.dp, glass.borderHighlight, CircleShape),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                contentDescription = null,
                                tint = if (paused) glass.onAccent else glass.accent,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (paused) strings.btnResume else strings.btnPause,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (paused) glass.onAccent else glass.accent,
                            )
                        }
                    }

                    LiquidBounceClickable(
                        onClick = onStopShield,
                        shape = CircleShape,
                        testTag = "stop_live_shield_button",
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .background(glass.danger.copy(alpha = 0.14f), CircleShape)
                            .border(1.dp, glass.danger.copy(alpha = 0.35f), CircleShape),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = null,
                                tint = glass.danger,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.btnStopShield,
                                style = MaterialTheme.typography.labelLarge,
                                color = glass.danger,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeGlassTile(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val glass = LocalGlassPalette.current
    val bg by animateColorAsState(
        targetValue = if (selected) glass.accent else glass.pillFill,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "mode_tile_bg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) glass.onAccent else glass.textPrimary,
        label = "mode_tile_fg",
    )

    LiquidBounceClickable(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        testTag = testTag,
        modifier = modifier
            .height(86.dp)
            .shadow(
                elevation = if (selected) 10.dp else 4.dp,
                shape = RoundedCornerShape(22.dp),
                ambientColor = if (selected) glass.accent.copy(alpha = 0.3f) else glass.shadowColor,
            )
            .background(bg, RoundedCornerShape(22.dp))
            .border(
                width = 1.dp,
                color = if (selected) glass.borderHighlight.copy(alpha = 0.7f) else glass.borderHighlight,
                shape = RoundedCornerShape(22.dp),
            ),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = fg,
                modifier = Modifier.size(23.dp),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SpeedProgressRing(
    latencyMs: Int,
    msUnit: String,
    accentColor: Color,
    trackColor: Color,
    textColor: Color,
) {
    // Lower ms = higher speed score (<= 20ms -> ~92%)
    val progress = if (latencyMs <= 0) 0.85f else ((80f - latencyMs) / 70f).coerceIn(0.25f, 0.96f)
    val label = if (latencyMs <= 0) "--" else "$latencyMs"

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(94.dp)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 10.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
            drawArc(
                color = accentColor,
                startAngle = -90f,
                sweepAngle = 360f * progress,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = textColor,
            )
            Text(
                text = msUnit,
                style = MaterialTheme.typography.labelSmall,
                color = textColor.copy(alpha = 0.7f),
            )
        }
    }
}

@Composable
private fun MetricLine(
    label: String,
    value: String,
    icon: ImageVector,
) {
    val glass = LocalGlassPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = glass.accent,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = glass.textSecondary,
                maxLines = 1,
            )
        }
        Text(
            text = value,
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = glass.textPrimary,
        )
    }
}

@Composable
private fun PermissionGlassRow(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    grantLabel: String,
    readyLabel: String,
    onGrantClick: () -> Unit,
    testTag: String,
) {
    val glass = LocalGlassPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (granted) glass.accentSoft else glass.chipFill),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else icon,
                contentDescription = null,
                tint = if (granted) glass.accent else glass.textSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                color = glass.textPrimary,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                color = glass.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (granted) {
            GlassBadgePill(text = readyLabel, tint = glass.accent)
        } else {
            LiquidBounceClickable(
                onClick = onGrantClick,
                shape = CircleShape,
                testTag = testTag,
                modifier = Modifier
                    .height(48.dp)
                    .padding(vertical = 4.dp)
                    .background(glass.accent, CircleShape)
                    .padding(horizontal = 14.dp),
            ) {
                Text(
                    text = grantLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                    color = glass.onAccent,
                )
            }
        }
    }
}
