package com.example.myapplication.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Target sampling rate for PPG windows (125 Hz = 625 samples per 5-second window).
 */
const val TARGET_FS = 125.0
const val WINDOW_SAMPLES = 625

/**
 * State of the live capture session.
 */
enum class CaptureState {
    IDLE,
    COUNTDOWN,   // 3-second countdown before capture starts
    CAPTURING,   // actively collecting samples
    COMPLETE,    // 625 samples collected, ready for prediction
}

/**
 * Repository that buffers raw PPG samples from camera frames and emits
 * completed 625-sample windows for inference.
 *
 * Thread-safe: all state updates happen via StateFlow updates on the main dispatcher.
 */
class LivePpGRepository {

    private val _captureState = MutableStateFlow(CaptureState.IDLE)
    val captureState: StateFlow<CaptureState> = _captureState.asStateFlow()

    private val _samples = MutableStateFlow(DoubleArray(0))
    val samples: StateFlow<DoubleArray> = _samples.asStateFlow()

    private val _sampleCount = MutableStateFlow(0)
    val sampleCount: StateFlow<Int> = _sampleCount.asStateFlow()

    private val _countdownSeconds = MutableStateFlow(0)
    val countdownSeconds: StateFlow<Int> = _countdownSeconds.asStateFlow()

    private var sampleBuffer = DoubleArray(WINDOW_SAMPLES)
    private var bufferIndex = 0
    private var lastSampleTimeNs: Long? = null
    private var captureStartTimeNs: Long = 0

    /**
     * Start a 3-second countdown. After it completes, automatically enters CAPTURING state.
     */
    fun startCountdown() {
        _captureState.update { CaptureState.COUNTDOWN }
        _countdownSeconds.update { 3 }
        bufferIndex = 0
        lastSampleTimeNs = null
    }

    /**
     * Skip the countdown and immediately enter CAPTURING state.
     */
    fun skipCountdown() {
        _captureState.update { CaptureState.CAPTURING }
        _countdownSeconds.update { 0 }
        bufferIndex = 0
        lastSampleTimeNs = null
        captureStartTimeNs = System.nanoTime()
    }

    /**
     * Cancel any in-progress capture and return to IDLE.
     */
    fun cancelCapture() {
        _captureState.update { CaptureState.IDLE }
        _countdownSeconds.update { 0 }
        _samples.update { DoubleArray(0) }
        _sampleCount.update { 0 }
        bufferIndex = 0
        lastSampleTimeNs = null
    }

    /**
     * Feed a new PPG sample into the buffer. Should be called from the camera
     * ImageAnalysis analyzer on the main dispatcher (or marshalled there).
     *
     * @param intensity Raw green channel intensity (0-255).
     * @param timestampNs Frame timestamp in nanoseconds.
     */
    fun addSample(intensity: Double, timestampNs: Long) {
        val state = _captureState.value
        if (state != CaptureState.CAPTURING) return

        // Resample to 125 Hz: only accept a sample if enough time has elapsed
        // since the last accepted sample (8 ms per sample at 125 Hz).
        val sampleIntervalNs = (1_000_000_000L / TARGET_FS.toLong()) // 8,000,000 ns
        if (lastSampleTimeNs != null && timestampNs - lastSampleTimeNs!! < sampleIntervalNs) {
            return // too soon, skip this frame
        }

        lastSampleTimeNs = timestampNs

        // Store the sample
        if (bufferIndex < WINDOW_SAMPLES) {
            sampleBuffer[bufferIndex] = intensity
            bufferIndex++
        }

        // Update state flows
        val currentSamples = sampleBuffer.copyOf(bufferIndex)
        _samples.update { currentSamples }
        _sampleCount.update { bufferIndex }

        // Check if window is complete
        if (bufferIndex >= WINDOW_SAMPLES) {
            _captureState.update { CaptureState.COMPLETE }
        }
    }

    /**
     * Get the completed window (625 samples) if capture is complete.
     */
    fun getCompletedWindow(): DoubleArray? {
        return if (_captureState.value == CaptureState.COMPLETE) {
            sampleBuffer.copyOf(WINDOW_SAMPLES)
        } else null
    }

    /**
     * Reset after a completed capture, returning to IDLE.
     */
    fun reset() {
        _captureState.update { CaptureState.IDLE }
        _countdownSeconds.update { 0 }
        _samples.update { DoubleArray(0) }
        _sampleCount.update { 0 }
        bufferIndex = 0
        lastSampleTimeNs = null
    }
}
