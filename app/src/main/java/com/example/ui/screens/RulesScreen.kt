package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppLanguage
import com.example.model.AppStrings
import com.example.model.BlurStyle
import com.example.model.CoverageMode
import com.example.model.GlassThemeMode
import com.example.model.ShieldSettings
import com.example.model.SpeedPreset
import com.example.ui.components.GlassBadgePill
import com.example.ui.components.LiquidBounceClickable
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.LocalGlassPalette

@Composable
fun RulesScreen(
    settings: ShieldSettings,
    strings: AppStrings,
    onSelectBlurStyle: (BlurStyle) -> Unit,
    onSelectCoverage: (CoverageMode) -> Unit,
    onSelectSpeed: (SpeedPreset) -> Unit,
    onToggleFloatingPill: (Boolean) -> Unit,
    onToggleAutoPause: (Boolean) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectTheme: (GlassThemeMode) -> Unit,
    onResetStats: () -> Unit,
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
                Text(
                    text = strings.rulesTitle,
                    style = MaterialTheme.typography.displayMedium,
                    color = glass.textPrimary,
                )
                Text(
                    text = strings.rulesSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = glass.textSecondary,
                )
            }
        }

        // Blur Style section
        item {
            LiquidGlassCard(contentPadding = 16.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.sectionBlurStyle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = glass.textPrimary,
                    )
                    SelectableOptionRow(
                        icon = Icons.Rounded.WaterDrop,
                        title = strings.styleFrostTitle,
                        subtitle = strings.styleFrostDesc,
                        selected = settings.blurStyle == BlurStyle.LIQUID_FROST,
                        onClick = { onSelectBlurStyle(BlurStyle.LIQUID_FROST) },
                        testTag = "rule_style_frost",
                    )
                    SelectableOptionRow(
                        icon = Icons.Rounded.BlurOn,
                        title = strings.styleHeavyTitle,
                        subtitle = strings.styleHeavyDesc,
                        selected = settings.blurStyle == BlurStyle.HEAVY_BLUR,
                        onClick = { onSelectBlurStyle(BlurStyle.HEAVY_BLUR) },
                        testTag = "rule_style_heavy",
                    )
                    SelectableOptionRow(
                        icon = Icons.Rounded.GridView,
                        title = strings.styleMosaicTitle,
                        subtitle = strings.styleMosaicDesc,
                        selected = settings.blurStyle == BlurStyle.MOSAIC,
                        onClick = { onSelectBlurStyle(BlurStyle.MOSAIC) },
                        testTag = "rule_style_mosaic",
                    )
                }
            }
        }

        // Coverage Area section
        item {
            LiquidGlassCard(contentPadding = 16.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.sectionCoverage,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = glass.textPrimary,
                    )
                    SelectableOptionRow(
                        icon = Icons.Rounded.CheckCircle,
                        title = strings.covFaceTitle,
                        subtitle = strings.covFaceDesc,
                        selected = settings.coverageMode == CoverageMode.FACE_ONLY,
                        onClick = { onSelectCoverage(CoverageMode.FACE_ONLY) },
                        testTag = "rule_coverage_face",
                    )
                    SelectableOptionRow(
                        icon = Icons.Rounded.CheckCircle,
                        title = strings.covShouldersTitle,
                        subtitle = strings.covShouldersDesc,
                        selected = settings.coverageMode == CoverageMode.FACE_AND_SHOULDERS,
                        onClick = { onSelectCoverage(CoverageMode.FACE_AND_SHOULDERS) },
                        testTag = "rule_coverage_shoulders",
                    )
                    SelectableOptionRow(
                        icon = Icons.Rounded.CheckCircle,
                        title = strings.covPortraitTitle,
                        subtitle = strings.covPortraitDesc,
                        selected = settings.coverageMode == CoverageMode.FULL_PORTRAIT,
                        onClick = { onSelectCoverage(CoverageMode.FULL_PORTRAIT) },
                        testTag = "rule_coverage_portrait",
                    )
                }
            }
        }

        // Processing Speed Presets
        item {
            LiquidGlassCard(contentPadding = 16.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = glass.accent,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.sectionSpeed,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = glass.textPrimary,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SpeedPill(
                            label = strings.speedEcoTitle,
                            selected = settings.speedPreset == SpeedPreset.ECO,
                            onClick = { onSelectSpeed(SpeedPreset.ECO) },
                            testTag = "speed_eco_pill",
                            modifier = Modifier.weight(1f),
                        )
                        SpeedPill(
                            label = strings.speedBalancedTitle,
                            selected = settings.speedPreset == SpeedPreset.BALANCED,
                            onClick = { onSelectSpeed(SpeedPreset.BALANCED) },
                            testTag = "speed_balanced_pill",
                            modifier = Modifier.weight(1f),
                        )
                        SpeedPill(
                            label = strings.speedUltraTitle,
                            selected = settings.speedPreset == SpeedPreset.ULTRA_FAST,
                            onClick = { onSelectSpeed(SpeedPreset.ULTRA_FAST) },
                            testTag = "speed_ultra_pill",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Preferences: Floating Pill, Auto Pause, Language, Theme
        item {
            LiquidGlassCard(contentPadding = 16.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = strings.sectionPreferences,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = glass.textPrimary,
                    )

                    ToggleRow(
                        title = strings.prefFloatingPill,
                        subtitle = strings.prefFloatingPillDesc,
                        checked = settings.showFloatingPill,
                        onCheckedChange = onToggleFloatingPill,
                    )

                    ToggleRow(
                        title = strings.prefAutoPause,
                        subtitle = strings.prefAutoPauseDesc,
                        checked = settings.autoPauseInSensitiveApps,
                        onCheckedChange = onToggleAutoPause,
                    )

                    // Language switcher
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = null,
                                tint = glass.accent,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.prefLanguage,
                                style = MaterialTheme.typography.bodyLarge,
                                color = glass.textPrimary,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SpeedPill(
                                label = "বাংলা",
                                selected = settings.language == AppLanguage.BENGALI,
                                onClick = { onSelectLanguage(AppLanguage.BENGALI) },
                                testTag = "lang_bn_chip",
                            )
                            SpeedPill(
                                label = "EN",
                                selected = settings.language == AppLanguage.ENGLISH,
                                onClick = { onSelectLanguage(AppLanguage.ENGLISH) },
                                testTag = "lang_en_chip",
                            )
                        }
                    }

                    // Theme switcher
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (settings.themeMode == GlassThemeMode.DAYLIGHT) {
                                    Icons.Rounded.LightMode
                                } else {
                                    Icons.Rounded.DarkMode
                                },
                                contentDescription = null,
                                tint = glass.accent,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.prefTheme,
                                style = MaterialTheme.typography.bodyLarge,
                                color = glass.textPrimary,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SpeedPill(
                                label = strings.themeDaylight,
                                selected = settings.themeMode == GlassThemeMode.DAYLIGHT,
                                onClick = { onSelectTheme(GlassThemeMode.DAYLIGHT) },
                                testTag = "theme_daylight_chip",
                            )
                            SpeedPill(
                                label = strings.themeMidnight,
                                selected = settings.themeMode == GlassThemeMode.MIDNIGHT,
                                onClick = { onSelectTheme(GlassThemeMode.MIDNIGHT) },
                                testTag = "theme_midnight_chip",
                            )
                        }
                    }
                }
            }
        }

        // Honest Privacy & Local Engine Architecture Card
        item {
            LiquidGlassCard(contentPadding = 16.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = strings.sectionPrivacy,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = glass.textPrimary,
                        )
                        GlassBadgePill(
                            text = "OFFLINE",
                            leadingIcon = Icons.Rounded.Lock,
                        )
                    }
                    Text(
                        text = strings.privacyBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = glass.textSecondary,
                    )
                    Text(
                        text = strings.privacyDisclosureNote,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = glass.textPrimary.copy(alpha = 0.85f),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    LiquidBounceClickable(
                        onClick = onResetStats,
                        shape = CircleShape,
                        testTag = "reset_stats_button",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .background(glass.danger.copy(alpha = 0.12f), CircleShape)
                            .border(1.dp, glass.danger.copy(alpha = 0.25f), CircleShape),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = glass.danger,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.btnResetStats,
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
private fun SelectableOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val glass = LocalGlassPalette.current
    LiquidBounceClickable(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        testTag = testTag,
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) glass.accentSoft else glass.chipFill, RoundedCornerShape(18.dp))
            .border(
                width = 1.dp,
                color = if (selected) glass.accent.copy(alpha = 0.5f) else glass.borderSoft,
                shape = RoundedCornerShape(18.dp),
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (selected) glass.accent else glass.pillFill),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) glass.onAccent else glass.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                    color = glass.textPrimary,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                    color = glass.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun SpeedPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val glass = LocalGlassPalette.current
    LiquidBounceClickable(
        onClick = onClick,
        shape = CircleShape,
        testTag = testTag,
        modifier = modifier
            .height(48.dp)
            .padding(vertical = 4.dp)
            .background(if (selected) glass.accent else glass.chipFill, CircleShape)
            .border(
                1.dp,
                if (selected) glass.borderHighlight.copy(alpha = 0.5f) else glass.borderSoft,
                CircleShape,
            )
            .padding(horizontal = 12.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (selected) glass.onAccent else glass.textPrimary,
            maxLines = 1,
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val glass = LocalGlassPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = glass.textPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                color = glass.textSecondary,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = glass.onAccent,
                checkedTrackColor = glass.accent,
                uncheckedThumbColor = glass.textSecondary,
                uncheckedTrackColor = glass.chipFill,
            ),
        )
    }
}
