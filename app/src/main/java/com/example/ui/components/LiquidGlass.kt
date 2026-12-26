package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppTab
import com.example.ui.theme.LocalGlassPalette

/**
 * Signature iOS 27 Liquid Glass container card featuring layered translucent fill,
 * diagonal optical specular rim highlights, and gentle soft ambient elevation.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    elevated: Boolean = true,
    tintOverride: Color? = null,
    contentPadding: Dp = 18.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val glass = LocalGlassPalette.current
    val shape = RoundedCornerShape(cornerRadius)

    val fillBrush = remember(glass, tintOverride) {
        if (tintOverride != null) {
            Brush.linearGradient(
                colors = listOf(tintOverride.copy(alpha = 0.85f), tintOverride.copy(alpha = 0.62f)),
                start = Offset.Zero,
                end = Offset(600f, 600f),
            )
        } else {
            Brush.linearGradient(
                colors = listOf(glass.cardFillTop, glass.cardFillBottom),
                start = Offset(0f, 0f),
                end = Offset(600f, 700f),
            )
        }
    }

    val rimBrush = remember(glass) {
        Brush.linearGradient(
            colors = listOf(
                glass.borderHighlight,
                glass.borderSoft,
                glass.borderDarkRim,
                glass.borderHighlight.copy(alpha = 0.45f),
            ),
            start = Offset(0f, 0f),
            end = Offset(700f, 700f),
        )
    }

    val shadowModifier = if (elevated) {
        Modifier.shadow(
            elevation = if (glass.isDark) 18.dp else 14.dp,
            shape = shape,
            ambientColor = glass.shadowColor,
            spotColor = glass.shadowColor,
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(shadowModifier)
            .clip(shape)
            .background(fillBrush)
            .border(width = 1.dp, brush = rimBrush, shape = shape)
            .drawWithContent {
                drawContent()
                // Subtle top optical specular sheen simulating curved liquid glass refraction
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(glass.innerGlow, Color.Transparent),
                        startY = 0f,
                        endY = size.height * 0.22f,
                    )
                )
            }
            .padding(contentPadding),
        content = content,
    )
}

/**
 * Spring-bounce press wrapper with Material touch target safety.
 */
@Composable
fun LiquidBounceClickable(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    testTag: String? = null,
    role: Role = Role.Button,
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "liquid_press_scale",
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                role = role,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/**
 * Floating iOS 27 Liquid Glass bottom capsule navigation bar directly inspired by
 * the sleek capsule + side circular action button layout.
 */
@Composable
fun LiquidGlassNavBar(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    shieldActive: Boolean,
    shieldPaused: Boolean,
    onToggleQuickShield: () -> Unit,
    tabLabels: Triple<String, String, String>,
    quickButtonDesc: String,
    modifier: Modifier = Modifier,
) {
    val glass = LocalGlassPalette.current
    val capsuleShape = CircleShape

    val rimBrush = remember(glass) {
        Brush.linearGradient(
            colors = listOf(
                glass.borderHighlight,
                glass.borderSoft,
                glass.borderHighlight.copy(alpha = 0.5f),
            )
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .widthIn(max = 520.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Main floating translucent tab capsule
        Row(
            modifier = Modifier
                .weight(1f)
                .height(64.dp)
                .shadow(
                    elevation = 20.dp,
                    shape = capsuleShape,
                    ambientColor = glass.shadowColor,
                    spotColor = glass.shadowColor,
                )
                .clip(capsuleShape)
                .background(glass.navBarFill)
                .border(1.dp, rimBrush, capsuleShape)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val items = listOf(
                Triple(AppTab.SHIELD, tabLabels.first, Icons.Rounded.Shield to Icons.Outlined.Shield),
                Triple(AppTab.STUDIO, tabLabels.second, Icons.Rounded.AutoFixHigh to Icons.Outlined.AutoFixHigh),
                Triple(AppTab.RULES, tabLabels.third, Icons.Rounded.Tune to Icons.Outlined.Tune),
            )
            items.forEach { (tab, label, iconPair) ->
                val isSelected = selectedTab == tab
                LiquidNavTabItem(
                    label = label,
                    icon = if (isSelected) iconPair.first else iconPair.second,
                    selected = isSelected,
                    onClick = { onSelectTab(tab) },
                    testTag = "nav_tab_${tab.name.lowercase()}",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Companion floating circular liquid glass Quick Power/Pause button
        val quickBg by animateColorAsState(
            targetValue = when {
                shieldActive && !shieldPaused -> glass.accent
                shieldActive && shieldPaused -> glass.warning
                else -> glass.navBarFill
            },
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "quick_shield_bg",
        )
        val quickIconTint by animateColorAsState(
            targetValue = if (shieldActive) glass.onAccent else glass.textPrimary,
            label = "quick_shield_icon",
        )

        LiquidBounceClickable(
            onClick = onToggleQuickShield,
            shape = CircleShape,
            testTag = "quick_shield_fab",
            modifier = Modifier
                .size(64.dp)
                .shadow(
                    elevation = 20.dp,
                    shape = CircleShape,
                    ambientColor = if (shieldActive) glass.accent.copy(alpha = 0.45f) else glass.shadowColor,
                    spotColor = if (shieldActive) glass.accent.copy(alpha = 0.45f) else glass.shadowColor,
                )
                .background(quickBg, CircleShape)
                .border(1.dp, rimBrush, CircleShape),
        ) {
            Icon(
                imageVector = when {
                    shieldActive && !shieldPaused -> Icons.Rounded.Pause
                    shieldActive && shieldPaused -> Icons.Rounded.PlayArrow
                    else -> Icons.Rounded.Shield
                },
                contentDescription = quickButtonDesc,
                tint = quickIconTint,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}

@Composable
private fun LiquidNavTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val glass = LocalGlassPalette.current
    val pillColor by animateColorAsState(
        targetValue = if (selected) glass.navPillActive else Color.Transparent,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "nav_pill_color",
    )
    val contentTint by animateColorAsState(
        targetValue = if (selected) glass.accent else glass.textSecondary,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "nav_content_tint",
    )

    LiquidBounceClickable(
        onClick = onClick,
        shape = CircleShape,
        testTag = testTag,
        role = Role.Tab,
        modifier = modifier
            .height(52.dp)
            .background(pillColor, CircleShape)
            .then(
                if (selected) {
                    Modifier.border(0.75.dp, glass.borderHighlight.copy(alpha = 0.7f), CircleShape)
                } else {
                    Modifier
                }
            ),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentTint,
                modifier = Modifier.size(21.dp),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = contentTint,
                maxLines = 1,
            )
        }
    }
}

/**
 * Translucent glass pill badge (used for latency ms, offline privacy indicator, status).
 */
@Composable
fun GlassBadgePill(
    text: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    tint: Color? = null,
    backgroundColor: Color? = null,
) {
    val glass = LocalGlassPalette.current
    val fg = tint ?: glass.accent
    val bg = backgroundColor ?: fg.copy(alpha = if (glass.isDark) 0.20f else 0.12f)

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .border(0.8.dp, fg.copy(alpha = 0.24f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(13.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
            maxLines = 1,
        )
    }
}
