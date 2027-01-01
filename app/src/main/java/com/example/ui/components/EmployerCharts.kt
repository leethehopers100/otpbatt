package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ReportFormatter
import com.example.ui.theme.ChargeEmerald500
import com.example.ui.theme.LocalAppTemplatePalette
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.VoltAmber500
import kotlin.math.abs

data class TrendPoint(
    val label: String,
    val fullLabel: String,
    val value: Double
)

data class DonutSlice(
    val label: String,
    val value: Double,
    val count: Long,
    val color: Color,
    val badge: String? = null
)

data class RankedBarItem(
    val label: String,
    val primaryValue: Double,
    val displayText: String,
    val subText: String = "",
    val color: Color
)

@Composable
fun RevenueAreaChart(
    points: List<TrendPoint>,
    valueFormatter: (Double) -> String = { ReportFormatter.formatRm(it) },
    modifier: Modifier = Modifier
) {
    var selectedIdx by remember(points) {
        mutableStateOf(
            points.indices.maxByOrNull { points[it].value }?.takeIf { points[it].value > 0.0 }
        )
    }
    var targetProgress by remember(points) { mutableStateOf(0f) }
    LaunchedEffect(points) { targetProgress = 1f }
    val progress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "area_chart_progress"
    )

    val tpl = LocalAppTemplatePalette.current
    val maxVal = (points.maxOfOrNull { it.value } ?: 0.0).coerceAtLeast(1.0)
    val lineColor = tpl.heroMid
    val areaStart = tpl.heroStart.copy(alpha = 0.34f)
    val areaEnd = tpl.heroEnd.copy(alpha = 0.02f)
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val surfaceBg = MaterialTheme.colorScheme.surface

    Column(modifier = modifier.fillMaxWidth()) {
        // Active point readout pill
        val activePoint = selectedIdx?.let { points.getOrNull(it) }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = activePoint?.fullLabel ?: "Tap chart point to inspect",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (activePoint != null) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = valueFormatter(activePoint.value),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        if (points.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No revenue data for this period",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        if (points.isEmpty()) return@detectTapGestures
                        val padX = 18.dp.toPx()
                        val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                        val step = if (points.size == 1) 0f else usableW / (points.size - 1)
                        val closest = points.indices.minByOrNull { idx ->
                            val px = if (points.size == 1) size.width / 2f else padX + idx * step
                            abs(offset.x - px)
                        }
                        selectedIdx = closest
                    }
                }
        ) {
            val padX = 18.dp.toPx()
            val padTop = 18.dp.toPx()
            val padBottom = 10.dp.toPx()
            val chartW = (size.width - padX * 2f).coerceAtLeast(1f)
            val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)
            val baseY = padTop + chartH

            // Dashed horizontal gridlines
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
            for (step in 0..3) {
                val y = padTop + (chartH / 3f) * step
                drawLine(
                    color = gridColor,
                    start = Offset(padX, y),
                    end = Offset(size.width - padX, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = if (step == 3) null else dashEffect
                )
            }

            val coords = points.mapIndexed { idx, p ->
                val x = if (points.size == 1) size.width / 2f else padX + (chartW * idx / (points.size - 1))
                val ratio = ((p.value / maxVal).toFloat() * progress).coerceIn(0f, 1f)
                val y = baseY - (ratio * chartH)
                Offset(x, y)
            }

            if (coords.size >= 2) {
                val linePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 0 until coords.lastIndex) {
                        val p0 = coords[i]
                        val p1 = coords[i + 1]
                        val midX = (p0.x + p1.x) / 2f
                        cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                    }
                }
                val areaPath = Path().apply {
                    addPath(linePath)
                    lineTo(coords.last().x, baseY)
                    lineTo(coords.first().x, baseY)
                    close()
                }
                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(areaStart, areaEnd),
                        startY = padTop,
                        endY = baseY
                    )
                )
                drawPath(
                    path = linePath,
                    brush = Brush.horizontalGradient(listOf(tpl.heroStart, tpl.heroEnd)),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // Draw nodes & selected vertical indicator
            coords.forEachIndexed { idx, pt ->
                val isSelected = idx == selectedIdx
                if (isSelected) {
                    drawLine(
                        color = lineColor.copy(alpha = 0.4f),
                        start = Offset(pt.x, pt.y),
                        end = Offset(pt.x, baseY),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = dashEffect
                    )
                    drawCircle(
                        color = lineColor.copy(alpha = 0.22f),
                        radius = 10.dp.toPx(),
                        center = pt
                    )
                }
                if (points.size <= 12 || isSelected || points[idx].value > 0.0) {
                    drawCircle(
                        color = surfaceBg,
                        radius = if (isSelected) 5.5.dp.toPx() else 3.5.dp.toPx(),
                        center = pt
                    )
                    drawCircle(
                        color = if (isSelected) ChargeEmerald500 else lineColor,
                        radius = if (isSelected) 3.8.dp.toPx() else 2.2.dp.toPx(),
                        center = pt
                    )
                }
            }
        }

        // X-axis labels
        val labelStep = when {
            points.size <= 7 -> 1
            points.size <= 12 -> 1
            else -> (points.size / 6).coerceAtLeast(1)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEachIndexed { idx, pt ->
                if (idx % labelStep == 0 || idx == points.lastIndex) {
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (idx == selectedIdx) FontWeight.Bold else FontWeight.Normal,
                            fontFamily = MonoFontFamily
                        ),
                        color = if (idx == selectedIdx) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun JobsBarChart(
    points: List<TrendPoint>,
    modifier: Modifier = Modifier
) {
    var selectedIdx by remember(points) {
        mutableStateOf(
            points.indices.maxByOrNull { points[it].value }?.takeIf { points[it].value > 0.0 }
        )
    }
    var targetProgress by remember(points) { mutableStateOf(0f) }
    LaunchedEffect(points) { targetProgress = 1f }
    val progress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "bar_chart_progress"
    )

    val tpl = LocalAppTemplatePalette.current
    val maxVal = (points.maxOfOrNull { it.value } ?: 0.0).coerceAtLeast(1.0)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)

    Column(modifier = modifier.fillMaxWidth()) {
        val activePoint = selectedIdx?.let { points.getOrNull(it) }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = activePoint?.fullLabel ?: "Tap bar to inspect",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (activePoint != null) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "${activePoint.value.toLong()} job(s)",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        if (points.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No jobs recorded for this period",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        if (points.isEmpty()) return@detectTapGestures
                        val slot = size.width / points.size.toFloat()
                        val idx = (offset.x / slot).toInt().coerceIn(0, points.lastIndex)
                        selectedIdx = idx
                    }
                }
        ) {
            val slot = size.width / points.size.toFloat()
            val barW = (slot * 0.56f).coerceIn(6.dp.toPx(), 34.dp.toPx())
            val maxH = size.height - 12.dp.toPx()

            points.forEachIndexed { idx, p ->
                val left = idx * slot + (slot - barW) / 2f
                val corner = CornerRadius(barW / 2f, barW / 2f)

                // Track background pill
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(left, 6.dp.toPx()),
                    size = Size(barW, maxH),
                    cornerRadius = corner
                )

                val ratio = ((p.value / maxVal).toFloat() * progress).coerceIn(0f, 1f)
                val barH = (maxH * ratio).coerceAtLeast(if (p.value > 0) 6.dp.toPx() else 0f)
                if (barH > 0f) {
                    val isPeak = p.value == maxVal && p.value > 0
                    val isSelected = idx == selectedIdx
                    val brush = when {
                        isSelected -> Brush.verticalGradient(listOf(ChargeEmerald500, tpl.heroEnd))
                        isPeak -> Brush.verticalGradient(listOf(VoltAmber500, tpl.heroMid))
                        else -> Brush.verticalGradient(listOf(tpl.heroStart, tpl.heroMid))
                    }
                    drawRoundRect(
                        brush = brush,
                        topLeft = Offset(left, 6.dp.toPx() + maxH - barH),
                        size = Size(barW, barH),
                        cornerRadius = corner
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        val labelStep = if (points.size <= 12) 1 else (points.size / 6).coerceAtLeast(1)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            points.forEachIndexed { idx, pt ->
                if (idx % labelStep == 0 || idx == points.lastIndex) {
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (idx == selectedIdx) FontWeight.Bold else FontWeight.Normal,
                            fontFamily = MonoFontFamily
                        ),
                        color = if (idx == selectedIdx) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun PaymentDonutChart(
    slices: List<DonutSlice>,
    modifier: Modifier = Modifier
) {
    val total = slices.sumOf { it.value }
    var targetSweep by remember(slices) { mutableStateOf(0f) }
    LaunchedEffect(slices) { targetSweep = 1f }
    val sweepProgress by animateFloatAsState(
        targetValue = targetSweep,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "donut_progress"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)

    if (total <= 0.0 || slices.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(100.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No payment breakdown recorded yet",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier.size(124.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(120.dp)) {
                val strokeWidth = 18.dp.toPx()
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                )

                var startAngle = -90f
                slices.forEach { slice ->
                    val frac = (slice.value / total).toFloat()
                    val sweep = (frac * 360f * sweepProgress).coerceAtLeast(0f)
                    if (sweep > 0.5f) {
                        drawArc(
                            color = slice.color,
                            startAngle = startAngle,
                            sweepAngle = (sweep - if (slices.size > 1) 2f else 0f).coerceAtLeast(0.5f),
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                        startAngle += sweep
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "TOTAL",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = ReportFormatter.formatRm(total).removePrefix("RM "),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            slices.sortedByDescending { it.value }.forEach { slice ->
                val pct = ((slice.value / total) * 100.0).toInt()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(slice.color)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = slice.label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        slice.badge?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = ReportFormatter.formatRm(slice.value),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RankedHorizontalBars(
    items: List<RankedBarItem>,
    emptyText: String = "No data yet",
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) {
        Text(
            text = emptyText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier.padding(vertical = 8.dp)
        )
        return
    }

    val maxVal = items.maxOf { it.primaryValue }.coerceAtLeast(1.0)
    var animateIn by remember(items) { mutableStateOf(false) }
    LaunchedEffect(items) { animateIn = true }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items.forEachIndexed { idx, item ->
            val targetFrac = if (animateIn) (item.primaryValue / maxVal).toFloat().coerceIn(0.04f, 1f) else 0f
            val frac by animateFloatAsState(
                targetValue = targetFrac,
                animationSpec = tween(durationMillis = 480 + (idx * 60), easing = FastOutSlowInEasing),
                label = "ranked_bar_$idx"
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = item.displayText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(frac)
                            .height(10.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(item.color.copy(alpha = 0.85f), item.color)
                                )
                            )
                    )
                }
                if (item.subText.isNotBlank()) {
                    Text(
                        text = item.subText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
