package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Full-screen animated car battery intro with dynamic electric arcs,
 * spark particles, charging cells, and shockwave pulse on app launch.
 */
@Composable
fun ElectricBatteryIntroOverlay(
    onFinished: () -> Unit
) {
    val chargeProgress = remember { Animatable(0f) }
    val batteryScale = remember { Animatable(0.84f) }
    val textAlpha = remember { Animatable(0f) }
    val shockwave = remember { Animatable(0f) }
    val exitFlash = remember { Animatable(0f) }
    var arcTick by remember { mutableIntStateOf(0) }

    val infinite = rememberInfiniteTransition(label = "electric_pulse")
    val glowPulse by infinite.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )
    val sparkPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spark_phase"
    )

    // High-frequency lightning frame refresh (~20fps for crisp electric crackle)
    LaunchedEffect(Unit) {
        while (true) {
            delay(52L)
            arcTick++
        }
    }

    // Choreographed intro sequence (~2.25s total)
    LaunchedEffect(Unit) {
        launch {
            batteryScale.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
            )
        }
        launch {
            delay(180L)
            textAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
            )
        }
        chargeProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1550, easing = FastOutSlowInEasing)
        )
        // Full-charge surge shockwave & brief bright electric flash
        launch {
            shockwave.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing)
            )
        }
        exitFlash.animateTo(
            targetValue = 0.35f,
            animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing)
        )
        exitFlash.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
        )
        delay(220L)
        onFinished()
    }

    val chargePct = (chargeProgress.value * 100f).toInt().coerceIn(0, 100)
    val isReady = chargePct >= 100

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF030712),
                        Color(0xFF07162B),
                        Color(0xFF040A16)
                    )
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            )
            .testTag("electric_battery_intro"),
        contentAlignment = Alignment.Center
    ) {
        // Subtle electric background grid / radial glow + lightning canvas
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = batteryScale.value
                    scaleY = batteryScale.value
                }
        ) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h * 0.44f
            val progress = chargeProgress.value
            val rng = Random(arcTick * 7919 + 42)

            val cyanGlow = Color(0xFF00E5FF)
            val skyBlue = Color(0xFF38BDF8)
            val electricGold = Color(0xFFFDE047)
            val pureWhite = Color(0xFFF0FBFF)

            // Ambient radial energy halo behind the battery
            val haloRadius = (minOf(w, h) * 0.46f) * (0.85f + 0.15f * glowPulse)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        cyanGlow.copy(alpha = (0.20f + 0.18f * progress) * glowPulse),
                        skyBlue.copy(alpha = 0.08f * progress),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = haloRadius
                ),
                radius = haloRadius,
                center = Offset(cx, cy)
            )

            // Shockwave ring on reaching 100%
            val sw = shockwave.value
            if (sw > 0f && sw < 1f) {
                val maxR = minOf(w, h) * 0.56f
                val r = minOf(w, h) * 0.18f + (maxR * sw)
                drawCircle(
                    color = cyanGlow.copy(alpha = (1f - sw) * 0.72f),
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = (10f * (1f - sw)).coerceAtLeast(1.5f))
                )
                drawCircle(
                    color = electricGold.copy(alpha = (1f - sw) * 0.45f),
                    radius = r * 0.84f,
                    center = Offset(cx, cy),
                    style = Stroke(width = (4f * (1f - sw)).coerceAtLeast(1f))
                )
            }

            // Battery dimensions scaled dynamically from available container size
            val batW = (minOf(w, h) * 0.54f).coerceIn(180f, 520f)
            val batH = batW * 0.68f
            val batLeft = cx - batW / 2f
            val batTop = cy - batH / 2f
            val batRight = batLeft + batW
            val batBottom = batTop + batH
            val corner = batW * 0.065f

            // Floor reflection glow
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        cyanGlow.copy(alpha = 0.28f * progress * glowPulse),
                        Color.Transparent
                    ),
                    center = Offset(cx, batBottom + batH * 0.18f),
                    radius = batW * 0.62f
                ),
                topLeft = Offset(cx - batW * 0.62f, batBottom + batH * 0.08f),
                size = Size(batW * 1.24f, batH * 0.22f)
            )

            // Top carrying handle
            val handleW = batW * 0.46f
            val handleH = batH * 0.12f
            drawRoundRect(
                color = Color(0xFF1E293B),
                topLeft = Offset(cx - handleW / 2f, batTop - batH * 0.19f),
                size = Size(handleW, handleH),
                cornerRadius = CornerRadius(handleH * 0.4f, handleH * 0.4f)
            )
            drawRoundRect(
                color = Color(0xFF334155),
                topLeft = Offset(cx - handleW / 2f, batTop - batH * 0.19f),
                size = Size(handleW, handleH),
                cornerRadius = CornerRadius(handleH * 0.4f, handleH * 0.4f),
                style = Stroke(width = 2.5f)
            )

            // Left (-) and Right (+) terminals
            val termW = batW * 0.14f
            val termH = batH * 0.16f
            val termY = batTop - termH + 2f
            val negCenter = Offset(batLeft + batW * 0.18f, termY + termH * 0.25f)
            val posCenter = Offset(batRight - batW * 0.18f, termY + termH * 0.25f)

            // Terminal collars
            drawRoundRect(
                color = Color(0xFF0284C7),
                topLeft = Offset(negCenter.x - termW * 0.62f, termY + termH * 0.55f),
                size = Size(termW * 1.24f, termH * 0.48f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawRoundRect(
                color = Color(0xFFE11D48),
                topLeft = Offset(posCenter.x - termW * 0.62f, termY + termH * 0.55f),
                size = Size(termW * 1.24f, termH * 0.48f),
                cornerRadius = CornerRadius(6f, 6f)
            )

            // Metallic lead posts
            val metalBrush = Brush.verticalGradient(
                listOf(Color(0xFFE2E8F0), Color(0xFF94A3B8), Color(0xFF475569))
            )
            drawRoundRect(
                brush = metalBrush,
                topLeft = Offset(negCenter.x - termW / 2f, termY),
                size = Size(termW, termH * 0.62f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawRoundRect(
                brush = metalBrush,
                topLeft = Offset(posCenter.x - termW / 2f, termY),
                size = Size(termW, termH * 0.62f),
                cornerRadius = CornerRadius(6f, 6f)
            )

            // 6 subtle top maintenance caps
            val capW = batW * 0.055f
            val capH = batH * 0.045f
            val capsStart = batLeft + batW * 0.30f
            val capsStep = (batW * 0.40f - capW) / 5f
            for (i in 0 until 6) {
                drawRoundRect(
                    color = Color(0xFF334155),
                    topLeft = Offset(capsStart + i * capsStep, batTop - capH * 0.8f),
                    size = Size(capW, capH),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }

            // Battery outer body casing
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1E293B),
                        Color(0xFF0F172A),
                        Color(0xFF090F1D)
                    ),
                    startY = batTop,
                    endY = batBottom
                ),
                topLeft = Offset(batLeft, batTop),
                size = Size(batW, batH),
                cornerRadius = CornerRadius(corner, corner)
            )

            // Top lid band
            val lidH = batH * 0.16f
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF334155), Color(0xFF1E293B)),
                    startY = batTop,
                    endY = batTop + lidH
                ),
                topLeft = Offset(batLeft - 3f, batTop),
                size = Size(batW + 6f, lidH),
                cornerRadius = CornerRadius(corner, corner)
            )

            // Polarity marks on the lid (- and +)
            val markStroke = (batW * 0.018f).coerceAtLeast(3f)
            val markHalf = batW * 0.036f
            val markY = batTop + lidH * 0.52f
            // Minus (-)
            drawLine(
                color = skyBlue,
                start = Offset(negCenter.x - markHalf, markY),
                end = Offset(negCenter.x + markHalf, markY),
                strokeWidth = markStroke,
                cap = StrokeCap.Round
            )
            // Plus (+)
            drawLine(
                color = Color(0xFFFB7185),
                start = Offset(posCenter.x - markHalf, markY),
                end = Offset(posCenter.x + markHalf, markY),
                strokeWidth = markStroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFFB7185),
                start = Offset(posCenter.x, markY - markHalf),
                end = Offset(posCenter.x, markY + markHalf),
                strokeWidth = markStroke,
                cap = StrokeCap.Round
            )

            // Glowing electric border around battery casing
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        cyanGlow.copy(alpha = (0.45f + 0.55f * progress) * glowPulse),
                        skyBlue.copy(alpha = 0.65f),
                        electricGold.copy(alpha = if (isReady) 0.9f else 0.35f * progress)
                    ),
                    start = Offset(batLeft, batTop),
                    end = Offset(batRight, batBottom)
                ),
                topLeft = Offset(batLeft, batTop),
                size = Size(batW, batH),
                cornerRadius = CornerRadius(corner, corner),
                style = Stroke(width = 3.5f + progress * 1.5f)
            )

            // 4 internal glowing energy cells filling upward
            val cellCount = 4
            val innerPadX = batW * 0.09f
            val innerTop = batTop + lidH + batH * 0.11f
            val innerBottom = batBottom - batH * 0.11f
            val innerH = innerBottom - innerTop
            val cellGap = batW * 0.035f
            val totalGap = cellGap * (cellCount - 1)
            val cellW = (batW - innerPadX * 2f - totalGap) / cellCount
            val filledFloat = progress * cellCount

            for (i in 0 until cellCount) {
                val cellLeft = batLeft + innerPadX + i * (cellW + cellGap)
                // Dark cell recess
                drawRoundRect(
                    color = Color(0xFF0A1424),
                    topLeft = Offset(cellLeft, innerTop),
                    size = Size(cellW, innerH),
                    cornerRadius = CornerRadius(corner * 0.45f, corner * 0.45f)
                )
                val cellFill = (filledFloat - i).coerceIn(0f, 1f)
                if (cellFill > 0f) {
                    val fillH = innerH * cellFill
                    val fillTop = innerBottom - fillH
                    val cellColorBottom = if (isReady) Color(0xFF10B981) else Color(0xFF0284C7)
                    val cellColorTop = if (isReady) Color(0xFF6EE7B7) else cyanGlow
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(cellColorTop, cellColorBottom),
                            startY = fillTop,
                            endY = innerBottom
                        ),
                        topLeft = Offset(cellLeft + 2f, fillTop + 2f),
                        size = Size((cellW - 4f).coerceAtLeast(1f), (fillH - 4f).coerceAtLeast(1f)),
                        cornerRadius = CornerRadius(corner * 0.35f, corner * 0.35f)
                    )
                }
                drawRoundRect(
                    color = Color(0xFF334155).copy(alpha = 0.75f),
                    topLeft = Offset(cellLeft, innerTop),
                    size = Size(cellW, innerH),
                    cornerRadius = CornerRadius(corner * 0.45f, corner * 0.45f),
                    style = Stroke(width = 1.8f)
                )
            }

            // Central glowing lightning bolt emblem on the battery
            val boltH = batH * 0.56f
            val boltW = boltH * 0.62f
            val boltTop = (innerTop + innerBottom) / 2f - boltH / 2f
            val boltPath = Path().apply {
                moveTo(cx + boltW * 0.14f, boltTop)
                lineTo(cx - boltW * 0.46f, boltTop + boltH * 0.54f)
                lineTo(cx - boltW * 0.04f, boltTop + boltH * 0.54f)
                lineTo(cx - boltW * 0.18f, boltTop + boltH)
                lineTo(cx + boltW * 0.48f, boltTop + boltH * 0.40f)
                lineTo(cx + boltW * 0.06f, boltTop + boltH * 0.40f)
                close()
            }
            // Outer electric glow on bolt
            drawPath(
                path = boltPath,
                color = (if (isReady) electricGold else cyanGlow).copy(alpha = 0.45f * glowPulse),
                style = Stroke(width = 18f, join = StrokeJoin.Round, cap = StrokeCap.Round)
            )
            // Bolt core fill
            drawPath(
                path = boltPath,
                brush = Brush.verticalGradient(
                    colors = listOf(pureWhite, electricGold, Color(0xFFF59E0B)),
                    startY = boltTop,
                    endY = boltTop + boltH
                )
            )

            // Main high-voltage lightning arcs jumping between (-) and (+) terminals
            val arcIntensity = (0.35f + 0.65f * progress)
            drawLightningArc(
                start = negCenter,
                end = posCenter,
                segments = 11,
                jitter = batH * 0.18f * arcIntensity,
                glowColor = cyanGlow,
                coreColor = pureWhite,
                strokeBase = 3.2f + progress * 2.2f,
                alpha = 0.92f,
                rng = rng
            )
            // Secondary thinner crackling arc slightly above
            drawLightningArc(
                start = negCenter + Offset(0f, -batH * 0.04f),
                end = posCenter + Offset(0f, -batH * 0.04f),
                segments = 9,
                jitter = batH * 0.28f * arcIntensity,
                glowColor = if (rng.nextFloat() > 0.35f) skyBlue else electricGold,
                coreColor = pureWhite,
                strokeBase = 1.8f,
                alpha = 0.65f * glowPulse,
                rng = rng
            )

            // Side discharge bolts bursting outward from the battery rim
            if (rng.nextFloat() > 0.25f) {
                val leftStart = Offset(batLeft, batTop + batH * rng.nextFloat().coerceIn(0.2f, 0.8f))
                val leftEnd = leftStart + Offset(-batW * (0.14f + rng.nextFloat() * 0.18f), (rng.nextFloat() - 0.5f) * batH * 0.36f)
                drawLightningArc(leftStart, leftEnd, 5, batH * 0.08f, cyanGlow, pureWhite, 2f, 0.72f * progress, rng)
            }
            if (rng.nextFloat() > 0.25f) {
                val rightStart = Offset(batRight, batTop + batH * rng.nextFloat().coerceIn(0.2f, 0.8f))
                val rightEnd = rightStart + Offset(batW * (0.14f + rng.nextFloat() * 0.18f), (rng.nextFloat() - 0.5f) * batH * 0.36f)
                drawLightningArc(rightStart, rightEnd, 5, batH * 0.08f, electricGold, pureWhite, 2f, 0.72f * progress, rng)
            }

            // Rising electric spark particles around terminals & casing
            val sparkCount = 18
            for (i in 0 until sparkCount) {
                val seed = i * 37.3f
                val life = (sparkPhase + (i.toFloat() / sparkCount)) % 1f
                val angle = ((seed % 360f) * PI / 180.0).toFloat()
                val origin = if (i % 2 == 0) negCenter else posCenter
                val dist = batW * (0.04f + life * 0.44f)
                val sx = origin.x + cos(angle) * dist * 0.9f
                val sy = origin.y + sin(angle) * dist * 0.55f - life * batH * 0.32f
                val sparkAlpha = (1f - life) * (0.45f + 0.55f * progress)
                val sparkColor = if (i % 3 == 0) electricGold else cyanGlow
                val sparkSize = (2.5f + (1f - life) * 3.5f)
                drawCircle(
                    color = sparkColor.copy(alpha = sparkAlpha * 0.45f),
                    radius = sparkSize * 2.2f,
                    center = Offset(sx, sy)
                )
                drawCircle(
                    color = pureWhite.copy(alpha = sparkAlpha),
                    radius = sparkSize,
                    center = Offset(sx, sy)
                )
            }

            // Terminal spark flares
            listOf(negCenter to cyanGlow, posCenter to electricGold).forEach { (pt, col) ->
                val flareR = batW * 0.085f * (0.8f + 0.3f * glowPulse)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(pureWhite.copy(alpha = 0.85f), col.copy(alpha = 0.45f), Color.Transparent),
                        center = pt,
                        radius = flareR
                    ),
                    radius = flareR,
                    center = pt
                )
            }

            // Brief bright flash overlay right at 100% surge
            if (exitFlash.value > 0f) {
                drawRect(color = cyanGlow.copy(alpha = exitFlash.value))
            }
        }

        // Crisp Wordmark & Live Charge Progress under the battery
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 32.dp, vertical = 72.dp)
                .graphicsLayer { alpha = textAlpha.value },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "PB",
                style = MaterialTheme.typography.displayMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 6.sp,
                    fontFamily = MonoFontFamily
                ),
                color = Color(0xFFF0F9FF)
            )
            Text(
                text = "BATTERY OPERATIONS",
                style = MaterialTheme.typography.labelLarge.copy(
                    letterSpacing = 3.2.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = Color(0xFF38BDF8),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                color = Color(0xFF0F2942).copy(alpha = 0.78f),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = if (isReady) "POWER READY • 100%" else "CHARGING • $chargePct%",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    ),
                    color = if (isReady) Color(0xFF6EE7B7) else Color(0xFFFDE047),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Tap anywhere to skip",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF94A3B8).copy(alpha = 0.65f)
            )
        }
    }
}

private fun DrawScope.drawLightningArc(
    start: Offset,
    end: Offset,
    segments: Int,
    jitter: Float,
    glowColor: Color,
    coreColor: Color,
    strokeBase: Float,
    alpha: Float,
    rng: Random
) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = kotlin.math.sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
    val nx = -dy / len
    val ny = dx / len

    val path = Path().apply {
        moveTo(start.x, start.y)
        for (i in 1 until segments) {
            val t = i.toFloat() / segments
            val envelope = sin(t * PI).toFloat()
            val offset = (rng.nextFloat() * 2f - 1f) * jitter * envelope
            lineTo(
                start.x + dx * t + nx * offset,
                start.y + dy * t + ny * offset
            )
        }
        lineTo(end.x, end.y)
    }

    // Wide soft outer electric halo
    drawPath(
        path = path,
        color = glowColor.copy(alpha = alpha * 0.28f),
        style = Stroke(width = strokeBase * 5.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Mid bright glow
    drawPath(
        path = path,
        color = glowColor.copy(alpha = alpha * 0.72f),
        style = Stroke(width = strokeBase * 2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // White-hot center core
    drawPath(
        path = path,
        color = coreColor.copy(alpha = alpha),
        style = Stroke(width = strokeBase * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}
