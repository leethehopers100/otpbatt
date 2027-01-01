package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

enum class TabIconMotion {
    OVERVIEW,
    JOBS,
    STOCK,
    WARRANTY,
    RIDERS
}

/**
 * Wraps each navigation tab icon with a refined, logo-hugging luminous glow
 * and a traveling electric sheen clipped strictly to the icon's own shape
 * (via BlendMode.SrcAtop), plus a subtle motion unique to each tab logo.
 * No orbiting circles or spinning borders around the icon.
 */
@Composable
fun ElectricTabIconFrame(
    selected: Boolean,
    motion: TabIconMotion = TabIconMotion.OVERVIEW,
    phaseOffset: Float = 0f,
    content: @Composable () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    val glowPrimary = when (motion) {
        TabIconMotion.OVERVIEW -> if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
        TabIconMotion.JOBS -> if (isDark) Color(0xFFFDE047) else Color(0xFFD97706)
        TabIconMotion.STOCK -> if (isDark) Color(0xFF34D399) else Color(0xFF059669)
        TabIconMotion.WARRANTY -> if (isDark) Color(0xFF2DD4BF) else Color(0xFF0D9488)
        TabIconMotion.RIDERS -> if (isDark) Color(0xFF60A5FA) else Color(0xFF2563EB)
    }
    val glowHighlight = if (isDark) Color(0xFFFFFFFF) else Color(0xFFE0F7FF)

    val infinite = rememberInfiniteTransition(label = "tab_glow_${motion.name}")

    // Smooth breathing glow pulse behind and inside the logo
    val glowPulse by infinite.animateFloat(
        initialValue = 0.50f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )

    // Linear shimmer band sweeping across the logo strokes themselves
    val sweepRaw by infinite.animateFloat(
        initialValue = -0.7f,
        targetValue = 1.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sheen_sweep"
    )

    // Gentle logo-matched motion while active
    val motionWave by infinite.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (motion) {
                    TabIconMotion.JOBS -> 900
                    TabIconMotion.STOCK -> 1100
                    TabIconMotion.RIDERS -> 1000
                    TabIconMotion.OVERVIEW -> 1300
                    TabIconMotion.WARRANTY -> 1400
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_motion"
    )

    val activeScale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "active_scale"
    )

    val glowAlpha by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(durationMillis = 280),
        label = "glow_alpha"
    )

    val sweepProgress = ((sweepRaw + phaseOffset * 0.4f + 2f) % 2.4f) - 0.7f

    val tx = when {
        !selected -> 0f
        motion == TabIconMotion.RIDERS -> motionWave * 2.2f
        else -> 0f
    }
    val ty = when {
        !selected -> 0f
        motion == TabIconMotion.OVERVIEW -> -((motionWave + 1f) * 0.5f) * 2.4f
        motion == TabIconMotion.STOCK -> motionWave * 2.0f
        else -> 0f
    }
    val rot = when {
        !selected -> 0f
        motion == TabIconMotion.JOBS -> motionWave * 6f
        else -> 0f
    }
    val breathScale = when {
        !selected -> 1f
        motion == TabIconMotion.WARRANTY -> 1f + ((motionWave + 1f) * 0.5f) * 0.06f
        else -> 1f
    }

    Box(
        modifier = Modifier.size(width = 44.dp, height = 30.dp),
        contentAlignment = Alignment.Center
    ) {
        // Soft diffused aura glow strictly behind the logo (no rings/borders)
        if (glowAlpha > 0.01f) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.width * (0.44f + 0.08f * glowPulse)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glowPrimary.copy(alpha = (if (isDark) 0.42f else 0.24f) * glowPulse * glowAlpha),
                            glowPrimary.copy(alpha = (if (isDark) 0.14f else 0.08f) * glowPulse * glowAlpha),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
            }
        }

        // Actual logo icon with its own tailored motion & luminous sheen clipped to the icon shape
        Box(
            modifier = Modifier
                .graphicsLayer {
                    scaleX = activeScale * breathScale
                    scaleY = activeScale * breathScale
                    translationX = tx
                    translationY = ty
                    rotationZ = rot
                    if (selected) {
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                }
                .drawWithContent {
                    drawContent()
                    if (glowAlpha > 0.01f) {
                        // Subtle colored luminous wash across the logo strokes
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    glowPrimary.copy(alpha = (if (isDark) 0.30f else 0.18f) * glowPulse * glowAlpha),
                                    Color.Transparent
                                ),
                                center = Offset(size.width / 2f, size.height / 2f),
                                radius = size.width * 0.8f
                            ),
                            blendMode = BlendMode.SrcAtop
                        )

                        // Traveling diagonal electric highlight band strictly inside the icon shape
                        val sx = size.width * sweepProgress
                        val band = size.width * 0.52f
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    glowPrimary.copy(alpha = 0.55f * glowAlpha),
                                    glowHighlight.copy(alpha = 0.90f * glowAlpha),
                                    glowPrimary.copy(alpha = 0.50f * glowAlpha),
                                    Color.Transparent
                                ),
                                start = Offset(sx - band, 0f),
                                end = Offset(sx + band, size.height)
                            ),
                            blendMode = BlendMode.SrcAtop
                        )
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}
