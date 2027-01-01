package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ChargeEmerald500
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ScrapCrimson600
import kotlin.math.roundToInt

/**
 * Draws a subtle AI grid overlay behind hero banners.
 */
fun Modifier.techGridBackground(lineColor: Color, stepDp: Dp = 22.dp): Modifier = this.drawWithContent {
    val stepPx = stepDp.toPx()
    var x = stepPx
    while (x < size.width) {
        drawLine(
            color = lineColor,
            start = Offset(x, 0f),
            end = Offset(x, size.height),
            strokeWidth = 1f
        )
        x += stepPx
    }
    var y = stepPx
    while (y < size.height) {
        drawLine(
            color = lineColor,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1f
        )
        y += stepPx
    }
    drawContent()
}

/**
 * Draws crisp futuristic HUD corner brackets around a card or container.
 */
fun Modifier.hudBracketOverlay(
    bracketColor: Color,
    cornerLength: Dp = 14.dp,
    strokeWidth: Dp = 2.dp
): Modifier = this.drawWithContent {
    drawContent()
    val len = cornerLength.toPx()
    val sw = strokeWidth.toPx()
    val pad = sw / 2f
    // Top-left
    drawLine(bracketColor, Offset(pad, pad + len), Offset(pad, pad), sw)
    drawLine(bracketColor, Offset(pad, pad), Offset(pad + len, pad), sw)
    // Top-right
    drawLine(bracketColor, Offset(size.width - pad - len, pad), Offset(size.width - pad, pad), sw)
    drawLine(bracketColor, Offset(size.width - pad, pad), Offset(size.width - pad, pad + len), sw)
    // Bottom-left
    drawLine(bracketColor, Offset(pad, size.height - pad - len), Offset(pad, size.height - pad), sw)
    drawLine(bracketColor, Offset(pad, size.height - pad), Offset(pad + len, size.height - pad), sw)
    // Bottom-right
    drawLine(
        bracketColor,
        Offset(size.width - pad - len, size.height - pad),
        Offset(size.width - pad, size.height - pad),
        sw
    )
    drawLine(
        bracketColor,
        Offset(size.width - pad, size.height - pad - len),
        Offset(size.width - pad, size.height - pad),
        sw
    )
}

/**
 * Animated radial Donut Ring Chart with side legend showing value & share %.
 */
@Composable
fun DonutRingChart(
    segments: List<ChartSegment>,
    centerValue: String,
    centerLabel: String,
    onSegmentClick: ((ChartSegment) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val progress = remember(segments) { Animatable(0f) }
    LaunchedEffect(segments) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing))
    }
    val total = segments.sumOf { it.value.toDouble() }.toFloat().coerceAtLeast(1f)
    val nonZero = segments.filter { it.value > 0f }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier.size(134.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 17.dp.toPx()
                val glowStroke = strokeWidth + 6.dp.toPx()
                val inset = glowStroke / 2f
                val arcSize = Size(size.width - glowStroke, size.height - glowStroke)
                val topLeft = Offset(inset, inset)

                // Background ring
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                val gapAngle = if (nonZero.size > 1) 6f else 0f
                var startAngle = -90f
                nonZero.forEach { seg ->
                    val rawSweep = (seg.value / total) * 360f * progress.value
                    val sweep = (rawSweep - gapAngle).coerceAtLeast(2f)
                    // Soft glow behind arc
                    drawArc(
                        color = seg.color.copy(alpha = 0.25f),
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = glowStroke, cap = StrokeCap.Round)
                    )
                    // Crisp foreground arc
                    drawArc(
                        color = seg.color,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    startAngle += rawSweep
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = centerValue,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = centerLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            segments.forEach { seg ->
                val pct = if (segments.sumOf { it.value.toDouble() } > 0.0) {
                    ((seg.value / total) * 100f).roundToInt()
                } else 0
                val rowModifier = if (onSegmentClick != null) {
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSegmentClick(seg) }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                } else {
                    Modifier.fillMaxWidth()
                }
                Column(
                    modifier = rowModifier,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(seg.color)
                            )
                            Text(
                                text = seg.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "${seg.value.roundToInt()} ($pct%)",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = seg.color
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(trackColor)
                    ) {
                        val fraction = (seg.value / total).coerceIn(0f, 1f) * progress.value
                        if (fraction > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(seg.color)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Animated vertical rounded column / equalizer bar chart with dashed gridlines.
 */
@Composable
fun VerticalColumnChart(
    segments: List<ChartSegment>,
    onSegmentClick: ((ChartSegment) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val progress = remember(segments) { Animatable(0f) }
    LaunchedEffect(segments) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing))
    }
    val maxVal = segments.maxOfOrNull { it.value }?.coerceAtLeast(1f) ?: 1f
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
        ) {
            // Dashed reference gridlines
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 20.dp, bottom = 2.dp)
            ) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                listOf(0f, 0.33f, 0.66f, 1f).forEach { ratio ->
                    val y = size.height * ratio
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.2f,
                        pathEffect = if (ratio == 1f) null else dash
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                segments.forEach { seg ->
                    val targetRatio = if (seg.value > 0f) (seg.value / maxVal).coerceIn(0.08f, 1f) else 0.03f
                    val barFraction = targetRatio * progress.value
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(10.dp))
                            .then(
                                if (onSegmentClick != null) Modifier.clickable { onSegmentClick(seg) }
                                else Modifier
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(
                            text = seg.value.roundToInt().toString(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (seg.value > 0f) seg.color else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.72f)
                                .height(114.dp)
                                .clip(RoundedCornerShape(topStart = 9.dp, topEnd = 9.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                                .background(trackColor),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(barFraction.coerceIn(0.03f, 1f))
                                    .clip(RoundedCornerShape(topStart = 9.dp, topEnd = 9.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                seg.color,
                                                seg.color.copy(alpha = 0.58f)
                                            )
                                        )
                                    )
                            ) {
                                // Glowing cap highlight
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .background(Color.White.copy(alpha = 0.72f))
                                )
                            }
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            segments.forEach { seg ->
                Text(
                    text = seg.label.take(7),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * Ranked horizontal meter bars with glowing tracks and percentage badges.
 */
@Composable
fun HorizontalMeterBars(
    segments: List<ChartSegment>,
    onSegmentClick: ((ChartSegment) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val progress = remember(segments) { Animatable(0f) }
    LaunchedEffect(segments) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing))
    }
    val total = segments.sumOf { it.value.toDouble() }.toFloat().coerceAtLeast(1f)
    val maxVal = segments.maxOfOrNull { it.value }?.coerceAtLeast(1f) ?: 1f
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        segments.forEach { seg ->
            val pct = if (segments.sumOf { it.value.toDouble() } > 0.0) {
                ((seg.value / total) * 100f).roundToInt()
            } else 0
            val barFraction = if (seg.value > 0f) ((seg.value / maxVal).coerceIn(0.05f, 1f) * progress.value) else 0f

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .then(
                        if (onSegmentClick != null) Modifier.clickable { onSegmentClick(seg) }
                        else Modifier
                    )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(seg.color)
                            )
                            Text(
                                text = seg.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = seg.value.roundToInt().toString(),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "$pct%",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = seg.color
                            )
                        }
                    }
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                    ) {
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset.Zero,
                            size = size,
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                        )
                        if (barFraction > 0f) {
                            val w = (size.width * barFraction).coerceAtLeast(8f)
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(seg.color.copy(alpha = 0.72f), seg.color)
                                ),
                                topLeft = Offset.Zero,
                                size = Size(w, size.height),
                                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact circular ring gauge showing Sales In vs Out ratio inside the AI Donut Hero.
 */
@Composable
fun HeroCashflowGauge(
    salesIn: Double,
    cashOut: Double,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val total = (salesIn + cashOut).coerceAtLeast(1.0)
    val inRatio = (salesIn / total).toFloat().coerceIn(0f, 1f)
    val pct = (inRatio * 100f).roundToInt()

    Box(
        modifier = modifier.size(72.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val sw = 7.dp.toPx()
            val inset = sw / 2f
            val arcSize = Size(size.width - sw, size.height - sw)
            drawArc(
                color = Color.White.copy(alpha = 0.18f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = sw, cap = StrokeCap.Round)
            )
            if (cashOut > 0.0) {
                drawArc(
                    color = ScrapCrimson600.copy(alpha = 0.85f),
                    startAngle = -90f + (inRatio * 360f),
                    sweepAngle = ((1f - inRatio) * 360f).coerceAtLeast(4f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = sw, cap = StrokeCap.Round)
                )
            }
            if (salesIn > 0.0 || cashOut == 0.0) {
                drawArc(
                    color = accentColor,
                    startAngle = -90f,
                    sweepAngle = (inRatio * 360f).coerceAtLeast(if (salesIn > 0.0) 8f else 0f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = sw, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (salesIn + cashOut == 0.0) "--" else "$pct%",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = Color.White
            )
            Text(
                text = "IN",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = accentColor
            )
        }
    }
}

/**
 * Dual vertical bar comparison for Sales In vs Cash Out inside the Bar Columns hero.
 */
@Composable
fun HeroDualBars(
    salesIn: Double,
    cashOut: Double,
    inColor: Color,
    modifier: Modifier = Modifier
) {
    val maxVal = maxOf(salesIn, cashOut, 1.0)
    val inRatio = (salesIn / maxVal).toFloat().coerceIn(0.08f, 1f)
    val outRatio = (cashOut / maxVal).toFloat().coerceIn(if (cashOut > 0.0) 0.12f else 0.04f, 1f)

    Row(
        modifier = modifier.height(64.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Box(
                modifier = Modifier
                    .width(18.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White.copy(alpha = 0.14f)),
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(inRatio)
                        .clip(RoundedCornerShape(6.dp))
                        .background(inColor)
                )
            }
            Text("IN", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold), color = inColor)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Box(
                modifier = Modifier
                    .width(18.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White.copy(alpha = 0.14f)),
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(outRatio)
                        .clip(RoundedCornerShape(6.dp))
                        .background(ScrapCrimson600.copy(alpha = 0.9f))
                )
            }
            Text("OUT", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold), color = Color.White.copy(alpha = 0.8f))
        }
    }
}

/**
 * Full-width split ratio bar comparing Sales In vs Cash Out for HUD Cashflow card.
 */
@Composable
fun CashflowSplitBar(
    salesIn: Double,
    cashOut: Double,
    modifier: Modifier = Modifier
) {
    val total = (salesIn + cashOut).coerceAtLeast(1.0)
    val inRatio = if (salesIn + cashOut == 0.0) 0.5f else (salesIn / total).toFloat().coerceIn(0.05f, 0.95f)
    val inColor = ChargeEmerald500
    val outColor = ScrapCrimson600

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
    ) {
        val gap = 4.dp.toPx()
        val inW = (size.width * inRatio - gap / 2f).coerceAtLeast(6f)
        val outX = inW + gap
        val outW = (size.width - outX).coerceAtLeast(6f)
        drawRoundRect(
            color = inColor,
            topLeft = Offset.Zero,
            size = Size(inW, size.height),
            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
        )
        drawRoundRect(
            color = outColor,
            topLeft = Offset(outX, 0f),
            size = Size(outW, size.height),
            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
        )
    }
}
