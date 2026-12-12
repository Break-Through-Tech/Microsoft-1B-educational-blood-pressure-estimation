package com.example.myapplication.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myapplication.data.DemoWindow
import com.example.myapplication.data.Metadata
import com.example.myapplication.data.ModelPackage
import com.example.myapplication.data.PredictionResult
import com.example.myapplication.signal.QualityCheckResult
import com.example.myapplication.ui.theme.MyApplicationTheme

@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    mainViewModel: MainViewModel = viewModel(),
    liveViewModel: LiveViewModel = viewModel(),
) {
    val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (uiState.captureMode == CaptureMode.LIVE) {
                LiveCameraScreen(mainViewModel = mainViewModel, liveViewModel = liveViewModel)
            } else {
                MainScreenContent(
                    uiState = uiState,
                    mainViewModel = mainViewModel,
                    onSelectModel = mainViewModel::selectModel,
                    onSelectDemoWindow = mainViewModel::selectDemoWindow,
                    onSelectRandomWindow = mainViewModel::selectRandomWindow,
                    onPredictNow = mainViewModel::predictNow,
                    modifier = modifier,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreenContent(
    uiState: MainUiState,
    mainViewModel: MainViewModel,
    onSelectModel: (String) -> Unit,
    onSelectDemoWindow: (String) -> Unit,
    onSelectRandomWindow: () -> Unit,
    onPredictNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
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
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Mode toggle chips - below the header, above content
            item {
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
                        selected = uiState.captureMode == CaptureMode.DEMO,
                        onClick = { mainViewModel.selectCaptureMode(CaptureMode.DEMO) },
                        label = { Text("Demo") }
                    )
                    FilterChip(
                        selected = uiState.captureMode == CaptureMode.LIVE,
                        onClick = { mainViewModel.selectCaptureMode(CaptureMode.LIVE) },
                        label = { Text("Live Camera") }
                    )
                }
            }

            // 1. Educational Disclaimer Banner Card
            item {
                DisclaimerBannerCard()
            }

            // 2. Model Loading Status Card (new - transparency)
            item {
                ModelLoadingCard(
                    isModelLoading = uiState.isModelLoading,
                    modelLoadStatus = uiState.modelLoadStatus
                )
            }

            // 3. Model Selector Card
            item {
                ModelSelectorCard(
                    availableModels = uiState.availableModels,
                    selectedModel = uiState.selectedModel,
                    onSelectModel = onSelectModel
                )
            }

            // 4. Demo Window Selector Card
            item {
                DemoWindowSelectorCard(
                    availableWindows = uiState.availableWindows,
                    selectedWindow = uiState.selectedWindow,
                    onSelectDemoWindow = onSelectDemoWindow,
                    onSelectRandomWindow = onSelectRandomWindow
                )
            }

            // 5. Waveform Card
            item {
                WaveformCard(
                    rawSignal = uiState.selectedWindow?.rawSignal ?: doubleArrayOf(),
                    hasSelectedWindow = uiState.selectedWindow != null,
                    onPredictNow = onPredictNow
                )
            }

            // 6. Results & Comparison Card
            item {
                ResultsComparisonCard(
                    predictionResult = uiState.predictionResult,
                    selectedWindow = uiState.selectedWindow,
                    qualityCheckResult = uiState.qualityCheckResult,
                    inferenceDurationMs = uiState.inferenceDurationMs
                )
            }

            // 7. Extracted Features Section
            item {
                ExtractedFeaturesCard(
                    features = uiState.extractedFeatures
                )
            }

            // 8. Data Attribution Footer
            item {
                DataAttributionFooter(isSyntheticData = uiState.isSyntheticData)
            }
        }
    }
}

@Composable
private fun ModelLoadingCard(
    isModelLoading: Boolean,
    modelLoadStatus: String?
) {
    if (modelLoadStatus.isNullOrBlank() && !isModelLoading) return

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isModelLoading) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isModelLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                )
            }
            Text(
                text = modelLoadStatus ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DisclaimerBannerCard() {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = "Educational Disclaimer",
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Educational demo. Not a medical device. Blood pressure estimates are for research and demonstration purposes only.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun ModelSelectorCard(
    availableModels: List<ModelPackage>,
    selectedModel: ModelPackage?,
    onSelectModel: (String) -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Memory,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Model Package",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (availableModels.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    availableModels.forEach { model ->
                        val isSelected = selectedModel?.id == model.id
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSelectModel(model.id) },
                            label = { Text(model.metadata.displayName) },
                            leadingIcon = if (isSelected) {
                                { Icon(Icons.Rounded.Check, contentDescription = null) }
                            } else null,
                        )
                    }
                }
            }

            selectedModel?.let { model ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val sbpMaeText = model.metadata.sbpMae?.let { String.format(java.util.Locale.US, "%.1f", it) } ?: "~12.5"
                        val dbpMaeText = model.metadata.dbpMae?.let { String.format(java.util.Locale.US, "%.1f", it) } ?: "~8.3"

                        Text(
                            text = "Model Type: ${model.metadata.modelType} | Feature Set: ${model.metadata.featureVersion}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Trained ONNX model package for blood pressure estimation.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Typical Test Error: MAE SBP $sbpMaeText mmHg | DBP $dbpMaeText mmHg",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DemoWindowSelectorCard(
    availableWindows: List<DemoWindow>,
    selectedWindow: DemoWindow?,
    onSelectDemoWindow: (String) -> Unit,
    onSelectRandomWindow: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Demo Window",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                FilledTonalButton(
                    onClick = onSelectRandomWindow,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Casino,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Random Window", style = MaterialTheme.typography.labelMedium)
                }
            }

            if (availableWindows.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(availableWindows) { window ->
                        val isSelected = selectedWindow?.id == window.id
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSelectDemoWindow(window.id) },
                            label = { Text(window.name) },
                            leadingIcon = if (isSelected) {
                                { Icon(Icons.Rounded.Check, contentDescription = null) }
                            } else null
                        )
                    }
                }
            }

            selectedWindow?.let { window ->
                Text(
                    text = "Ground Truth Reference: SBP ${window.trueSbp} mmHg / DBP ${window.trueDbp} mmHg",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun WaveformCard(
    rawSignal: DoubleArray,
    hasSelectedWindow: Boolean,
    onPredictNow: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PPG Waveform Signal",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(end = 12.dp)
                )
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    Text(
                        text = "625 samples @ 125Hz (5s)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            WaveformView(
                rawSignal = rawSignal,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedButton(
                onClick = onPredictNow,
                enabled = hasSelectedWindow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Predict Now")
            }
        }
    }
}

@Composable
private fun ResultsComparisonCard(
    predictionResult: PredictionResult?,
    selectedWindow: DemoWindow?,
    qualityCheckResult: QualityCheckResult?,
    inferenceDurationMs: Long? = null
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Results & Comparison",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            // Inference timing info (new - transparency)
            if (inferenceDurationMs != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Inference completed in ${inferenceDurationMs} ms",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Rejection Banner if QualityCheckResult != PASS
            if ((qualityCheckResult != null) && (qualityCheckResult != QualityCheckResult.PASS)) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Cancel,
                            contentDescription = "Signal Rejected",
                            tint = MaterialTheme.colorScheme.error
                        )
                        Column {
                            Text(
                                text = "Signal Rejected: ${qualityCheckResult.name}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            val explanation = when (qualityCheckResult) {
                                QualityCheckResult.FLAT -> "Constant signal amplitude detected (standard deviation == 0)."
                                QualityCheckResult.JUMP -> "Signal artifact detected (>5.0 std max jump)."
                                QualityCheckResult.BAD_INPUT -> "Invalid signal length or non-finite values."
                                else -> "Quality check failed."
                            }
                            Text(
                                text = explanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            // Model Not Loaded Notice
            if ((qualityCheckResult == QualityCheckResult.PASS) && ((predictionResult?.sbp == null) || (predictionResult.dbp == null))) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = "Model weights missing",
                            tint = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Column {
                            Text(
                                text = "Model Notice: ONNX Weights Not Loaded",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = "sbp.onnx / dbp.onnx missing in assets. Feature extraction pipeline computed 18 statistical features successfully.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }

            // Blood Pressure Cards (Predicted vs Ground Truth)
            if (selectedWindow != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BpMetricCard(
                        title = "Systolic (SBP)",
                        predictedVal = predictionResult?.sbp,
                        groundTruthVal = selectedWindow.trueSbp,
                        modifier = Modifier.weight(1f)
                    )

                    BpMetricCard(
                        title = "Diastolic (DBP)",
                        predictedVal = predictionResult?.dbp,
                        groundTruthVal = selectedWindow.trueDbp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun BpMetricCard(
    title: String,
    predictedVal: Double?,
    groundTruthVal: Double,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (predictedVal != null) String.format(java.util.Locale.US, "%.1f", predictedVal) else "N/A",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "mmHg",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(bottom = 4.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "Target: ${String.format(java.util.Locale.US, "%.1f", groundTruthVal)} mmHg",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (predictedVal != null) {
                val delta = predictedVal - groundTruthVal
                val signedDelta = String.format(java.util.Locale.US, "%+.1f", delta)
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "Δ $signedDelta mmHg",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ExtractedFeaturesCard(
    features: Map<String, Double>?,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(value = false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QueryStats,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Extracted Signal Features (${features?.size ?: 0})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Collapse features" else "Expand features"
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (features.isNullOrEmpty()) {
                        Text(
                            text = "No features extracted.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val featureList = features.toList()
                        val ppgGroup = featureList.filter { it.first.startsWith("ppg_") }
                        val vpgGroup = featureList.filter { it.first.startsWith("vpg_") }
                        val apgGroup = featureList.filter { it.first.startsWith("apg_") }

                        FeatureGroupSubsection("PPG Features (0-5)", ppgGroup)
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        FeatureGroupSubsection("VPG Features (6-11)", vpgGroup)
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        FeatureGroupSubsection("APG Features (12-17)", apgGroup)
                    }
                }
            }
        }
    }
}

@Composable
private fun FeatureGroupSubsection(
    groupTitle: String,
    items: List<Pair<String, Double>>
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = groupTitle,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        items.chunked(2).forEach { rowPairs ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowPairs.forEach { (name, value) ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = String.format(java.util.Locale.US, "%.4f", value),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                if (rowPairs.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun DataAttributionFooter(isSyntheticData: Boolean = false) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "CufflessAI • MIMIC-II/III PPG Dataset & Educational BP Estimation Pipeline • M3 Expressive UI",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        )
        if (isSyntheticData) {
            Text(
                text = "⚠ Synthetic demo data — not real patient recordings",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
            )
        } else {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Preview(showBackground = true)
@Composable
fun MainScreenPreview() {
    val sampleMetadata = Metadata(
        id = "linear_regression_v1",
        displayName = "Linear Regression Baseline V1",
        modelType = "linear_regression",
        inputType = "features",
        featureVersion = "group1_v1",
        featureNames = listOf("ppg_mean", "ppg_std"),
        sbpMae = 12.5,
        dbpMae = 8.3,
    )
    val sampleModel = ModelPackage("linear_regression_v1", sampleMetadata, "", "")
    val sampleWindow = DemoWindow("w1", "Subject 101 - Normal BP", DoubleArray(625) { 100.0 }, 118.5, 76.2)
    val sampleFeatures = mapOf(
        "ppg_mean" to 0.0, "ppg_std" to 1.0, "ppg_skew" to 0.12, "ppg_kurt" to -0.45,
        "ppg_iqr" to 1.2, "ppg_zcr" to 0.05
    )

    MyApplicationTheme {
        MainScreenContent(
            uiState = MainUiState(
                availableModels = listOf(sampleModel),
                selectedModel = sampleModel,
                availableWindows = listOf(sampleWindow),
                selectedWindow = sampleWindow,
                qualityCheckResult = QualityCheckResult.PASS,
                extractedFeatures = sampleFeatures,
                predictionResult = PredictionResult(QualityCheckResult.PASS, 120.1, 78.4, "Missing ONNX", DoubleArray(18)),
                inferenceDurationMs = 42,
                isSyntheticData = true
            ),
            onSelectModel = {},
            onSelectDemoWindow = {},
            onSelectRandomWindow = {},
            onPredictNow = {},
            mainViewModel = MainViewModel()
        )
    }
}
