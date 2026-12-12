# Project Plan

Build an on-device, completely offline educational Android app ('CufflessAI') using Kotlin and Jetpack Compose (Material 3). The app processes pre-recorded 5-second PPG optical pulse windows (625 samples @ 125 Hz), performs quality checks and z-score normalization, extracts 18 statistical features (group1_v1 across PPG, VPG, APG waveforms), runs ONNX Runtime inference using dynamically loaded model packages (e.g. sbp.onnx and dbp.onnx), and displays predicted Systolic (SBP) and Diastolic (DBP) blood pressure alongside ground truth labels and errors. Includes animated waveform visualization, dynamic model swapping from assets/models, zero INTERNET permission, pure JVM Kotlin signal math for unit testing, and robust error handling for quality check failures (FLAT, JUMP, BAD_INPUT).

## Project Brief

# Project Brief: CufflessAI

## Features
1. **Signal Validation & Feature Extraction**: Validates pre-recorded 5-second PPG optical pulse windows (625 samples @ 125 Hz) against signal quality errors (`FLAT`, `JUMP`, `BAD_INPUT`), applies z-score normalization, and extracts 18 statistical features across PPG, VPG, and APG derivative waveforms.
2. **On-Device Machine Learning Inference**: Dynamically loads ONNX model files (e.g., `sbp.onnx`, `dbp.onnx`) from assets to run local inference and predict Systolic (SBP) and Diastolic (DBP) blood pressure offline with zero `INTERNET` permission required.
3. **Animated Waveform Visualization**: Renders animated PPG pulse signal visualizers alongside calculated derivative metrics for intuitive visual inspection of optical pulse data.
4. **Model Swapping & Accuracy Comparison**: Provides controls to dynamically switch active ONNX model packages and displays predicted SBP/DBP against ground truth labels with error calculations.

## High-Level Tech Stack
- **Language**: Kotlin
- **UI Framework**: Jetpack Compose with Material 3 components
- **Navigation & Adaptive Strategy**: Jetpack Navigation 3 (state-driven navigation) paired with the Compose Material Adaptive library for multi-pane layouts across screen sizes
- **Machine Learning Engine**: ONNX Runtime Android SDK for local model inference
- **Concurrency & Architecture**: Kotlin Coroutines & Flow, structured under MVVM / Unidirectional Data Flow architecture using ViewModel and StateFlow
- **Signal Math**: Pure JVM Kotlin math for windowing, quality checks, feature extraction, and isolated unit testing

## Implementation Steps
**Total Duration:** 11m 46s

### Task_1_SignalProcessingAndMLCore: Implement pure Kotlin PPG signal processing (validation for FLAT/JUMP/BAD_INPUT, z-score normalization, PPG/VPG/APG derivatives, 18 statistical features) and ONNX Runtime inference engine for loading asset models (sbp.onnx, dbp.onnx) to predict SBP and DBP.
- **Status:** COMPLETED
- **Updates:** Successfully implemented signal processing package (Stats, Preprocessor, Group1V1Extractor), Data Layer (ModelRepository, DemoRepository, assets/models, assets/demo), ONNX Inference Engine (OnnxModelRunner, PredictionPipeline), and unit tests. Gradle build and unit tests pass cleanly.
- **Acceptance Criteria:**
  - PPG signal validation and feature extraction implemented
  - ONNX Runtime integrated and model inference working offline
  - build pass
- **Duration:** 7m 47s

### Task_2_ViewModelAndStateManagement: Implement ViewModel, UI state management using StateFlow, Demo Window Player with pre-recorded PPG pulse window dataset, ground truth data, and active ONNX model swapping capability.
- **Status:** COMPLETED
- **Updates:** MainUiState, MainViewModel with StateFlow state management, playback animation state machine, dynamic model swapping, random window selection, and ViewModel unit tests fully implemented and verified. All unit tests pass cleanly.
- **Acceptance Criteria:**
  - ViewModel and state management implemented
  - Demo window playback state machine functional
  - Model swapping logic functional
  - build pass
- **Duration:** 3m 59s

### Task_3_ComposeUIAndWaveformVisualization: Implement Jetpack Compose Material 3 UI including animated PPG pulse visualizer canvas, derivative metrics display, model selector, prediction & ground truth error comparison views, and demo player controls.
- **Status:** IN_PROGRESS
- **Acceptance Criteria:**
  - Compose M3 UI screens implemented
  - Animated PPG waveform rendering working
  - Model selector and comparison UI working
  - build pass
- **StartTime:** 2026-11-18 13:42:11 PST

### Task_4_RunAndVerify: Run the CufflessAI application, verify end-to-end signal processing, ONNX model inference, state transitions, waveform animation, and overall app stability without crashes.
- **Status:** PENDING
- **Acceptance Criteria:**
  - make sure all existing tests pass
  - build pass
  - app does not crash
  - instruct critic_agent to verify application stability (no crashes), confirm alignment with user requirements, and report critical UI issues

