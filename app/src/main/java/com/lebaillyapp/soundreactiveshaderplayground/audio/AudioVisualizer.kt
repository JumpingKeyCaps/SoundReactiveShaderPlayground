
package com.lebaillyapp.soundreactiveshaderplayground.audio

import android.media.audiofx.Visualizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Native audio measurements exposed by Android Visualizer.
 *
 * @param samplingRateHz Captured audio sampling rate.
 * @param peakDb Peak level in dBFS.
 * @param rmsDb RMS level in dBFS.
 * @param measurementAvailable Whether Peak/RMS measurement is supported.
 */
data class AudioCaptureMetrics(
    val samplingRateHz: Int = 0,
    val peakDb: Float? = null,
    val rmsDb: Float? = null,
    val measurementAvailable: Boolean = false
)

/**
 * Captures waveform, FFT and native measurements from an audio session.
 *
 * Signal analysis remains outside this class.
 *
 * @param audioSessionId Audio session ID provided by the player.
 */
class AudioVisualizer(
    private val audioSessionId: Int
) : AutoCloseable {

    private var visualizer: Visualizer? = null
    private var measurementEnabled = false

    /** Native capture buffer size in bytes. */
    var captureSize: Int = 0
        private set

    /** Requested callback frequency in Hz. */
    var captureRateHz: Float = 0f
        private set

    private val _waveform = MutableStateFlow<ByteArray?>(null)

    /** Latest captured waveform data. */
    val waveform: StateFlow<ByteArray?> = _waveform.asStateFlow()

    private val _fft = MutableStateFlow<ByteArray?>(null)

    /** Latest captured FFT data. */
    val fft: StateFlow<ByteArray?> = _fft.asStateFlow()

    private val _fftSamplingRateHz = MutableStateFlow(0)

    /** Sampling rate associated with the latest FFT buffer. */
    val fftSamplingRateHz: StateFlow<Int> =
        _fftSamplingRateHz.asStateFlow()

    private val _metrics = MutableStateFlow(AudioCaptureMetrics())

    /** Latest native audio measurements. */
    val metrics: StateFlow<AudioCaptureMetrics> = _metrics.asStateFlow()

    private val captureListener = object : Visualizer.OnDataCaptureListener {

        override fun onWaveFormDataCapture(
            visualizer: Visualizer,
            waveform: ByteArray,
            samplingRate: Int
        ) {
            _waveform.value = waveform.copyOf()
            updateMeasurements(visualizer, samplingRate)
        }

        override fun onFftDataCapture(
            visualizer: Visualizer,
            fft: ByteArray,
            samplingRate: Int
        ) {
            _fft.value = fft.copyOf()
            _fftSamplingRateHz.value = samplingRate / 1000
        }
    }

    /**
     * Starts waveform and FFT capture.
     *
     * @throws IllegalArgumentException If the session ID is invalid.
     * @throws IllegalStateException If native capture initialization fails.
     * @throws SecurityException If audio recording permission is missing.
     */
    fun start() {
        if (visualizer != null) return

        require(audioSessionId > 0) {
            "Invalid audio session ID: $audioSessionId"
        }

        val instance = Visualizer(audioSessionId)

        try {
            val captureRange = Visualizer.getCaptureSizeRange()

            check(captureRange.size >= 2) {
                "Invalid Visualizer capture size range"
            }

            captureSize = captureRange[1]

            check(instance.setCaptureSize(captureSize) == Visualizer.SUCCESS) {
                "Unable to configure Visualizer capture size"
            }

            val maxRate = Visualizer.getMaxCaptureRate()

            check(maxRate > 0) {
                "Invalid Visualizer capture rate"
            }

            val captureRateMilliHz = minOf(
                DEFAULT_CAPTURE_RATE_MILLIHZ,
                maxRate
            )

            captureRateHz = captureRateMilliHz / 1000f

            measurementEnabled =
                instance.setMeasurementMode(
                    Visualizer.MEASUREMENT_MODE_PEAK_RMS
                ) == Visualizer.SUCCESS

            check(
                instance.setDataCaptureListener(
                    captureListener,
                    captureRateMilliHz,
                    true,
                    true
                ) == Visualizer.SUCCESS
            ) {
                "Unable to register Visualizer capture listener"
            }

            check(instance.setEnabled(true) == Visualizer.SUCCESS) {
                "Unable to enable Visualizer"
            }

            visualizer = instance

            _metrics.value = AudioCaptureMetrics(
                measurementAvailable = measurementEnabled
            )
        } catch (exception: Exception) {
            instance.release()
            resetCaptureState()
            throw exception
        }
    }

    /**
     * Retrieves native Peak/RMS measurements.
     *
     * @param instance Active Visualizer instance.
     * @param samplingRate Sampling rate expressed in milliHertz.
     */
    private fun updateMeasurements(
        instance: Visualizer,
        samplingRate: Int
    ) {
        if (!measurementEnabled) {
            _metrics.value = AudioCaptureMetrics(
                samplingRateHz = samplingRate / 1000
            )
            return
        }

        try {
            val measurement = Visualizer.MeasurementPeakRms()
            val result = instance.getMeasurementPeakRms(measurement)

            if (result == Visualizer.SUCCESS) {
                _metrics.value = AudioCaptureMetrics(
                    samplingRateHz = samplingRate / 1000,
                    peakDb = measurement.mPeak / 100f,
                    rmsDb = measurement.mRms / 100f,
                    measurementAvailable = true
                )
            } else {
                _metrics.value = AudioCaptureMetrics(
                    samplingRateHz = samplingRate / 1000
                )
            }
        } catch (_: IllegalStateException) {
            _metrics.value = AudioCaptureMetrics(
                samplingRateHz = samplingRate / 1000
            )
        }
    }

    /** Stops capture and releases the native Visualizer instance. */
    fun stop() {
        val instance = visualizer
        visualizer = null

        try {
            instance?.let {
                if (it.enabled) {
                    it.enabled = false
                }
            }
        } finally {
            instance?.release()
            resetCaptureState()
        }
    }

    private fun resetCaptureState() {
        captureSize = 0
        captureRateHz = 0f
        measurementEnabled = false

        _waveform.value = null
        _fft.value = null
        _fftSamplingRateHz.value = 0
        _metrics.value = AudioCaptureMetrics()
    }

    /** Releases all native resources. */
    override fun close() {
        stop()
    }

    private companion object {
        /** Requested capture frequency in milliHertz (20 Hz). */
        const val DEFAULT_CAPTURE_RATE_MILLIHZ = 20_000
    }
}
