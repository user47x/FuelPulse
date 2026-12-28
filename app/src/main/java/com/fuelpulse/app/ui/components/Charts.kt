package com.fuelpulse.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.fuelpulse.app.ui.FormatUtils
import kotlin.math.max

data class ChartPoint(
    val label: String,
    val value: Double
)

@Composable
fun TrendLineChart(
    points: List<ChartPoint>,
    unitSuffix: String,
    lineColor: Color,
    averageValue: Double? = null,
    modifier: Modifier = Modifier
) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    if (points.isEmpty()) {
        Column(modifier = modifier.fillMaxWidth()) {
            Text(
                text = "Log at least 2 full-tank fill-ups to unlock trend chart.",
                style = MaterialTheme.typography.bodyMedium,
                color = labelColor
            )
        }
        return
    }

    val values = points.map { it.value }
    val rawMin = values.minOrNull() ?: 0.0
    val rawMax = values.maxOrNull() ?: 1.0
    val pad = max((rawMax - rawMin) * 0.2, 0.5)
    val minY = (rawMin - pad).coerceAtLeast(0.0)
    val maxY = rawMax + pad
    val rangeY = (maxY - minY).coerceAtLeast(0.1)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "High: ${FormatUtils.number(rawMax, 2)} $unitSuffix",
                style = MaterialTheme.typography.labelSmall,
                color = labelColor
            )
            averageValue?.let {
                Text(
                    text = "Avg: ${FormatUtils.number(it, 2)} $unitSuffix",
                    style = MaterialTheme.typography.labelSmall,
                    color = lineColor
                )
            }
            Text(
                text = "Low: ${FormatUtils.number(rawMin, 2)} $unitSuffix",
                style = MaterialTheme.typography.labelSmall,
                color = labelColor
            )
        }
        Spacer(Modifier.height(10.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
        ) {
            val leftPad = 12f
            val rightPad = 12f
            val topPad = 14f
            val bottomPad = 14f
            val chartW = size.width - leftPad - rightPad
            val chartH = size.height - topPad - bottomPad

            // Subtle horizontal guide lines
            for (i in 0..2) {
                val y = topPad + (chartH / 2f) * i
                drawLine(
                    color = gridColor,
                    start = Offset(leftPad, y),
                    end = Offset(size.width - rightPad, y),
                    strokeWidth = 1.5f
                )
            }

            // Optional dashed average line
            if (averageValue != null && averageValue in minY..maxY) {
                val avgY = topPad + ((maxY - averageValue) / rangeY * chartH).toFloat()
                drawLine(
                    color = lineColor.copy(alpha = 0.45f),
                    start = Offset(leftPad, avgY),
                    end = Offset(size.width - rightPad, avgY),
                    strokeWidth = 2.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                )
            }

            val coords = points.mapIndexed { idx, p ->
                val x = if (points.size == 1) {
                    leftPad + chartW / 2f
                } else {
                    leftPad + (idx.toFloat() / (points.size - 1)) * chartW
                }
                val y = topPad + ((maxY - p.value) / rangeY * chartH).toFloat()
                Offset(x, y)
            }

            if (coords.size >= 2) {
                val linePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 1 until coords.size) {
                        val prev = coords[i - 1]
                        val curr = coords[i]
                        val midX = (prev.x + curr.x) / 2f
                        cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                    }
                }

                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(coords.last().x, topPad + chartH)
                    lineTo(coords.first().x, topPad + chartH)
                    close()
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.02f)),
                        startY = topPad,
                        endY = topPad + chartH
                    )
                )

                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            coords.forEachIndexed { idx, offset ->
                val isLast = idx == coords.lastIndex
                drawCircle(
                    color = lineColor,
                    radius = if (isLast) 9f else 6f,
                    center = offset
                )
                drawCircle(
                    color = surfaceColor,
                    radius = if (isLast) 4f else 2.8f,
                    center = offset
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = points.first().label,
                style = MaterialTheme.typography.labelSmall,
                color = labelColor
            )
            if (points.size > 2) {
                Text(
                    text = points[points.size / 2].label,
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor
                )
            }
            if (points.size > 1) {
                Text(
                    text = points.last().label,
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor
                )
            }
        }
    }
}
