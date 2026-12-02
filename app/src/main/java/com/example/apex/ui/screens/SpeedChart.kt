package com.example.apex.ui.screens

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.max

/** Simple speed-over-time line chart drawn with Compose Canvas. */
@Composable
fun SpeedChart(speedsKmh: List<Float>, modifier: Modifier = Modifier) {
    if (speedsKmh.size < 2) {
        Column(
            modifier = modifier.fillMaxWidth().height(160.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(48.dp))
            Text(
                "Not enough data points",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outline
    val maxSpeed = max(30f, speedsKmh.max() * 1.1f)

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp),
        ) {
            val stepX = size.width / (speedsKmh.size - 1)
            fun y(v: Float): Float = size.height * (1f - (v / maxSpeed).coerceIn(0f, 1f))

            // Grid lines at 25/50/75% height
            for (fraction in listOf(0.25f, 0.5f, 0.75f)) {
                drawLine(
                    color = gridColor.copy(alpha = 0.35f),
                    start = Offset(0f, size.height * fraction),
                    end = Offset(size.width, size.height * fraction),
                    strokeWidth = 1f,
                )
            }

            val line = Path().apply {
                speedsKmh.forEachIndexed { index, v ->
                    val x = stepX * index
                    if (index == 0) moveTo(x, y(v)) else lineTo(x, y(v))
                }
            }
            // Filled area under the line
            val area = Path().apply {
                addPath(line)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(
                area,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        lineColor.copy(alpha = 0.35f),
                        lineColor.copy(alpha = 0.02f),
                    )
                ),
            )
            drawPath(
                path = line,
                color = lineColor,
                style = Stroke(width = 3f, cap = StrokeCap.Round),
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Speed over time",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterVertically),
            )
            Text(
                text = "%.0f km/h peak".format(maxSpeed),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterVertically),
            )
        }
    }
}
