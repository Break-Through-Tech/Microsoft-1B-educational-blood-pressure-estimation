package com.example.myapplication.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import com.example.myapplication.signal.QualityCheckResult
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myapplication.data.ModelPackage
import com.example.myapplication.ui.theme.MyApplicationTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveCameraScreen(
    mainViewModel: MainViewModel,
    liveViewModel: LiveViewModel = viewModel(),
    modifier: Modifier = Modifier,
) {
    val uiState by mainViewModel.uiState.collectAsState()
    val captureMode = uiState.captureMode

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MonitorHeart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "CufflessAI",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(
                PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = innerPadding.calculateTopPadding() + 8.dp,
                    bottom = innerPadding.calculateBottomPadding() + 16.dp
                )
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Mode toggle chips - always visible
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Mode:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FilterChip(
                    selected = captureMode == CaptureMode.DEMO,
                    onClick = { mainViewModel.selectCaptureMode(CaptureMode.DEMO) },
                    label = { Text("Demo") }
                )
                FilterChip(
                    selected = captureMode == CaptureMode.LIVE,
                    onClick = { mainViewModel.selectCaptureMode(CaptureMode.LIVE) },
                    label = { Text("Live Camera") }
                )
            }

            // Only show live camera UI when in LIVE mode
            if (captureMode == CaptureMode.LIVE) {
                LiveCameraContent(
                    liveViewModel = liveViewModel,
                    selectedModel = uiState.selectedModel
                )
            } else {
                Text(
                    text = "Switch to Live Camera mode to capture PPG from your phone's flashlight.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LiveCameraContent(
    liveViewModel: LiveViewModel,
    selectedModel: ModelPackage? = null,
) {
    val captureState by liveViewModel.captureState.collectAsState()
    val isTorchOn by liveViewModel.isTorchOn.collectAsState()
    val countdownSeconds by liveViewModel.countdownSeconds.collectAsState()
    val sampleCount by liveViewModel.sampleCount.collectAsState()
    val predictionResult by liveViewModel.predictionResult.collectAsState()
    val errorMessage by liveViewModel.errorMessage.collectAsState()
    val liveSamples by liveViewModel.samples.collectAsState()

    val isCapturing = captureState == LivePpGRepositoryCaptureState.CAPTURING ||
        captureState == LivePpGRepositoryCaptureState.COUNTDOWN
    val captureProgress = if (sampleCount > 0) sampleCount.coerceAtMost(625) / 625f else 0f

    val predResult = predictionResult
    val errMsg = errorMessage

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Countdown overlay
        AnimatedVisibility(
            visible = captureState == LivePpGRepositoryCaptureState.COUNTDOWN,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { liveViewModel.skipCountdown() },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.padding(horizontal = 32.dp, vertical = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Place finger on camera + flashlight",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Starting in $countdownSeconds s",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { liveViewModel.skipCountdown() }) {
                            Text("Skip Timer")
                        }
                    }
                }
            }
        }

        // Capture progress
        AnimatedVisibility(
            visible = captureState == LivePpGRepositoryCaptureState.CAPTURING,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Capturing PPG signal...",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LinearProgressIndicator(
                    progress = { captureProgress },
                    modifier = Modifier.fillMaxWidth().height(4.dp)
                )
                Text(
                    text = "$sampleCount / 625 samples",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Live waveform (raw signal)
        AnimatedVisibility(
            visible = captureState != LivePpGRepositoryCaptureState.IDLE,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            LiveWaveformDisplay(
                samples = liveSamples,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Prediction result (shown after capture completes)
        AnimatedVisibility(
            visible = captureState == LivePpGRepositoryCaptureState.COMPLETE,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val result = predResult
                    Text(
                        text = "Prediction Result",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    if (result != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${result.sbp?.toInt()?.toString() ?: "--"}",
                                style = MaterialTheme.typography.displaySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "SBP",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${result.dbp?.toInt()?.toString() ?: "--"}",
                                style = MaterialTheme.typography.displaySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "DBP",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        val statusText = when (result.status) {
                            QualityCheckResult.PASS -> "Reading complete"
                            QualityCheckResult.BAD_INPUT -> "Invalid signal"
                            QualityCheckResult.FLAT -> "Flat signal"
                            QualityCheckResult.JUMP -> "Signal jump"
                            else -> "Unknown status"
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        result.errorMessage?.let { errorMsg ->
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = errorMsg,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    } else {
                        Text(
                            text = "No prediction available",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Action buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = {
                    if (captureState == LivePpGRepositoryCaptureState.IDLE) {
                        liveViewModel.startCapture(
                            sbpModelPath = selectedModel?.sbpModelPath,
                            dbpModelPath = selectedModel?.dbpModelPath
                        )
                    } else {
                        liveViewModel.cancelCapture()
                    }
                },
                enabled = captureState != LivePpGRepositoryCaptureState.CAPTURING,
                modifier = Modifier.weight(1f)
            ) {
                Text(if (captureState == LivePpGRepositoryCaptureState.IDLE) "Start Capture" else "Cancel")
            }

            if (captureState == LivePpGRepositoryCaptureState.COMPLETE) {
                OutlinedButton(
                    onClick = { liveViewModel.cancelCapture() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("New Capture")
                }
            }
        }

        // Global error message
        if (errMsg != null) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                ),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "\u26A0",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = errMsg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

/**
 * Live waveform display showing captured PPG samples over time.
 */
@Composable
private fun LiveWaveformDisplay(
    samples: DoubleArray,
    modifier: Modifier = Modifier
) {
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)
    val primaryColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(200.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(surfaceVariant)
            .padding(8.dp),
    ) {
        if (samples.isEmpty()) return@Box

        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
            val canvasWidth = size.width
            val canvasHeight = size.height
            val topPadding = 12.dp.toPx()
            val bottomPadding = 24.dp.toPx()
            val leftPadding = 8.dp.toPx()
            val rightPadding = 8.dp.toPx()

            val chartWidth = canvasWidth - leftPadding - rightPadding
            val chartHeight = canvasHeight - topPadding - bottomPadding
            val chartBottomY = topPadding + chartHeight

            // Draw horizontal grid lines
            for (i in 0 until 4) {
                val y = topPadding + ((chartHeight * i) / 3f)
                drawLine(
                    color = gridColor,
                    start = Offset(leftPadding, y),
                    end = Offset(leftPadding + chartWidth, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
                )
            }

            // Draw signal line from actual samples
            val strokePath = Path()
            val totalSamples = samples.size

            // Compute min/max for scaling
            var minVal = samples[0]
            var maxVal = samples[0]
            for (v in samples) {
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

            for (i in 0 until totalSamples) {
                val x = leftPadding + ((i.toFloat() / (totalSamples - 1).coerceAtLeast(1)) * chartWidth)
                val normY = ((samples[i] - minVal) / valRange).toFloat()
                val y = chartBottomY - (normY * chartHeight)

                if (i == 0) {
                    strokePath.moveTo(x, y)
                } else {
                    strokePath.lineTo(x, y)
                }
            }

            drawPath(
                path = strokePath,
                color = primaryColor,
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = 2.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}
