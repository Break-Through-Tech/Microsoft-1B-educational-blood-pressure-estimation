package com.example.myapplication.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.ui.theme.MyApplicationTheme
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun WaveformView(
    rawSignal: DoubleArray,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()

    val primaryColor = MaterialTheme.colorScheme.primary
    val gradientColor = MaterialTheme.colorScheme.primaryContainer
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = onSurfaceVariant.copy(alpha = 0.2f)
    val backgroundColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)

    val labelTextStyle = TextStyle(
        color = onSurfaceVariant,
        fontSize = 11.sp,
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor)
            .padding(8.dp),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp),
        ) {
            val canvasWidth = size.width
            val canvasHeight = size.height

            val bottomPadding = 24.dp.toPx()
            val topPadding = 12.dp.toPx()
            val leftPadding = 8.dp.toPx()
            val rightPadding = 8.dp.toPx()

            val chartWidth = canvasWidth - leftPadding - rightPadding
            val chartHeight = canvasHeight - topPadding - bottomPadding
            val chartBottomY = topPadding + chartHeight

            // Draw horizontal grid lines (4 lines)
            val gridLineCount = 4
            for (i in 0 until gridLineCount) {
                val y = topPadding + ((chartHeight * i) / (gridLineCount - 1))
                drawLine(
                    color = gridColor,
                    start = Offset(leftPadding, y),
                    end = Offset(leftPadding + chartWidth, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
                )
            }

            // Draw time grid lines and time markers (0s, 1s, 2s, 3s, 4s, 5s)
            val timeMarkers = listOf("0s", "1s", "2s", "3s", "4s", "5s")
            val markerCount = timeMarkers.size
            for (i in 0 until markerCount) {
                val x = leftPadding + ((chartWidth * i) / (markerCount - 1))
                drawLine(
                    color = gridColor,
                    start = Offset(x, topPadding),
                    end = Offset(x, chartBottomY),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
                )

                val textLayoutResult = textMeasurer.measure(
                    text = timeMarkers[i],
                    style = labelTextStyle,
                )
                val textX = (x - (textLayoutResult.size.width / 2f)).coerceIn(
                    leftPadding,
                    canvasWidth - rightPadding - textLayoutResult.size.width,
                )
                val textY = chartBottomY + 4.dp.toPx()
                drawText(
                    textLayoutResult = textLayoutResult,
                    topLeft = Offset(textX, textY),
                )
            }

            if (rawSignal.isEmpty()) return@Canvas

            val totalSamples = rawSignal.size

            // Compute signal min and max for scaling
            var minVal = rawSignal[0]
            var maxVal = rawSignal[0]
            for (v in rawSignal) {
                if (v < minVal) minVal = v
                if (v > maxVal) maxVal = v
            }
            if (maxVal == minVal) {
                minVal -= 1.0
                maxVal += 1.0
            }
            val valMargin = (maxVal - minVal) * 0.1
            minVal -= valMargin
            maxVal += valMargin
            val valRange = maxVal - minVal

            val strokePath = Path()
            val fillPath = Path()

            var lastX = leftPadding

            for (i in 0 until totalSamples) {
                val x = leftPadding + ((i.toFloat() / (totalSamples - 1).coerceAtLeast(1)) * chartWidth)
                val normY = ((rawSignal[i] - minVal) / valRange).toFloat()
                val y = chartBottomY - (normY * chartHeight)

                if (i == 0) {
                    strokePath.moveTo(x, y)
                    fillPath.moveTo(x, chartBottomY)
                    fillPath.lineTo(x, y)
                } else {
                    strokePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
                lastX = x
            }

            fillPath.lineTo(lastX, chartBottomY)
            fillPath.close()

            // Draw gradient fill underneath curve
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.35f),
                        gradientColor.copy(alpha = 0.05f)
                    ),
                    startY = topPadding,
                    endY = chartBottomY
                )
            )

            // Draw PPG waveform stroke line
            drawPath(
                path = strokePath,
                color = primaryColor,
                style = Stroke(
                    width = 2.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // Draw PPG waveform stroke line
            drawPath(
                path = strokePath,
                color = primaryColor,
                style = Stroke(
                    width = 2.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun WaveformViewPreview() {
    val sampleSignal = DoubleArray(625) { i ->
        val t = i / 125.0
        100.0 + (20.0 * sin(2 * PI * 1.2 * t)) + (5.0 * sin((2 * PI * 2.4 * t) + 0.5))
    }

    MyApplicationTheme {
        WaveformView(
            rawSignal = sampleSignal,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        )
    }
}
