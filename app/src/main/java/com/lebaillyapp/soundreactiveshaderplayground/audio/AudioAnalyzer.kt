
package com.lebaillyapp.soundreactiveshaderplayground.audio

import kotlin.math.exp
import kotlin.math.sqrt

/**
 * Audio features extracted from the native Visualizer buffers.
 *
 * All normalized values are expressed in the 0..1 range.
 */
data class AudioAnalysis(
    val amplitude: Float = 0f,
    val peak: Float = 0f,
    val low: Float = 0f,
    val mid: Float = 0f,
    val high: Float = 0f,
    val transient: Float = 0f,
    val samplingRateHz: Int = 0
)

/**
 * Extracts normalized audio features from Android Visualizer buffers.
 *
 * This class is stateful because it maintains smoothing and transient history.
 * It must be called sequentially from a single execution context.
 */
class AudioAnalyzer {

    private var lastTimestampNs = 0L
    private var previousAmplitude = 0f

    private var smoothedAmplitude = 0f
    private var smoothedLow = 0f
    private var smoothedMid = 0f
    private var smoothedHigh = 0f
    private var smoothedTransient = 0f

    /**
     * Analyzes the latest waveform and FFT buffers.
     *
     * @param waveform Native waveform buffer, or null if unavailable.
     * @param fft Native FFT buffer, or null if unavailable.
     * @param samplingRateHz Audio sampling rate supplied by Android Visualizer.
     * @return Normalized audio analysis.
     */
    fun analyze(
        waveform: ByteArray?,
        fft: ByteArray?,
        samplingRateHz: Int
    ): AudioAnalysis {
        val now = System.nanoTime()

        val deltaTime = if (lastTimestampNs == 0L) {
            DEFAULT_DELTA_TIME_SECONDS
        } else {
            ((now - lastTimestampNs) / 1_000_000_000f)
                .coerceIn(MIN_DELTA_TIME_SECONDS, MAX_DELTA_TIME_SECONDS)
        }

        lastTimestampNs = now

        val waveformMetrics = analyzeWaveform(waveform)

        smoothedAmplitude = smooth(
            current = waveformMetrics.rms,
            previous = smoothedAmplitude,
            deltaTime = deltaTime,
            attack = AMPLITUDE_ATTACK_SECONDS,
            release = AMPLITUDE_RELEASE_SECONDS
        )

        val bands = analyzeFft(
            fft = fft,
            samplingRateHz = samplingRateHz
        )

        smoothedLow = smooth(
            bands.low,
            smoothedLow,
            deltaTime,
            BAND_ATTACK_SECONDS,
            BAND_RELEASE_SECONDS
        )

        smoothedMid = smooth(
            bands.mid,
            smoothedMid,
            deltaTime,
            BAND_ATTACK_SECONDS,
            BAND_RELEASE_SECONDS
        )

        smoothedHigh = smooth(
            bands.high,
            smoothedHigh,
            deltaTime,
            BAND_ATTACK_SECONDS,
            BAND_RELEASE_SECONDS
        )

        val amplitudeRise = waveformMetrics.rms - previousAmplitude
        previousAmplitude = waveformMetrics.rms

        val transientInput = (
                (amplitudeRise - TRANSIENT_THRESHOLD) /
                        TRANSIENT_RANGE
                ).coerceIn(0f, 1f)

        smoothedTransient = smooth(
            current = transientInput,
            previous = smoothedTransient,
            deltaTime = deltaTime,
            attack = TRANSIENT_ATTACK_SECONDS,
            release = TRANSIENT_RELEASE_SECONDS
        )

        return AudioAnalysis(
            amplitude = smoothedAmplitude,
            peak = waveformMetrics.peak,
            low = smoothedLow,
            mid = smoothedMid,
            high = smoothedHigh,
            transient = smoothedTransient,
            samplingRateHz = samplingRateHz
        )
    }

    /**
     * Clears all analysis history and smoothing state.
     */
    fun reset() {
        lastTimestampNs = 0L
        previousAmplitude = 0f

        smoothedAmplitude = 0f
        smoothedLow = 0f
        smoothedMid = 0f
        smoothedHigh = 0f
        smoothedTransient = 0f
    }

    /**
     * Computes RMS and peak amplitude from the unsigned waveform buffer.
     */
    private fun analyzeWaveform(
        waveform: ByteArray?
    ): WaveformMetrics {
        val samples = waveform ?: return WaveformMetrics()

        if (samples.isEmpty()) {
            return WaveformMetrics()
        }

        var sumSquares = 0.0
        var peak = 0f

        for (sample in samples) {
            val normalized = (sample.toInt() and 0xFF) - WAVEFORM_CENTER
            val amplitude = normalized / WAVEFORM_SCALE

            sumSquares += amplitude * amplitude
            peak = maxOf(peak, kotlin.math.abs(amplitude))
        }

        val rms = sqrt(sumSquares / samples.size).toFloat()
            .coerceIn(0f, 1f)

        return WaveformMetrics(
            rms = rms,
            peak = peak.coerceIn(0f, 1f)
        )
    }

    /**
     * Decodes Android Visualizer's packed real FFT buffer and computes
     * the RMS magnitude of the LOW, MID and HIGH frequency bands.
     *
     * Android buffer layout:
     * - fft[0]: real component of DC.
     * - fft[1]: real component of Nyquist.
     * - fft[2*k], fft[2*k+1]: real and imaginary components of bin k.
     */
    private fun analyzeFft(
        fft: ByteArray?,
        samplingRateHz: Int
    ): FrequencyBands {
        if (
            fft == null ||
            fft.size < MIN_FFT_SIZE ||
            samplingRateHz <= 0
        ) {
            return FrequencyBands()
        }

        val fftSize = fft.size
        val binCount = fftSize / 2
        val binWidthHz = samplingRateHz.toFloat() / fftSize

        if (binWidthHz <= 0f) {
            return FrequencyBands()
        }

        val low = calculateBandRms(
            fft = fft,
            firstBin = frequencyToBin(LOW_MIN_HZ, binWidthHz),
            lastBin = frequencyToBin(LOW_MAX_HZ, binWidthHz),
            binCount = binCount
        )

        val mid = calculateBandRms(
            fft = fft,
            firstBin = frequencyToBin(MID_MIN_HZ, binWidthHz),
            lastBin = frequencyToBin(MID_MAX_HZ, binWidthHz),
            binCount = binCount
        )

        val high = calculateBandRms(
            fft = fft,
            firstBin = frequencyToBin(HIGH_MIN_HZ, binWidthHz),
            lastBin = frequencyToBin(
                minOf(HIGH_MAX_HZ, samplingRateHz / 2f),
                binWidthHz
            ),
            binCount = binCount
        )

        return FrequencyBands(
            low = low,
            mid = mid,
            high = high
        )
    }

    /**
     * Converts a frequency into its closest FFT bin index.
     */
    private fun frequencyToBin(
        frequencyHz: Float,
        binWidthHz: Float
    ): Int {
        return (frequencyHz / binWidthHz).toInt().coerceAtLeast(1)
    }

    /**
     * Computes the normalized RMS magnitude over a frequency range.
     */
    private fun calculateBandRms(
        fft: ByteArray,
        firstBin: Int,
        lastBin: Int,
        binCount: Int
    ): Float {
        val start = firstBin.coerceIn(1, binCount - 1)
        val end = lastBin.coerceIn(start, binCount - 1)

        if (end < start) return 0f

        var sumSquares = 0.0
        var count = 0

        for (bin in start..end) {
            val realIndex = bin * 2
            val imaginaryIndex = realIndex + 1

            if (imaginaryIndex >= fft.size) break

            val real = fft[realIndex].toInt()
            val imaginary = fft[imaginaryIndex].toInt()

            val magnitude = sqrt(
                (real * real + imaginary * imaginary).toDouble()
            )

            sumSquares += magnitude * magnitude
            count++
        }

        if (count == 0) return 0f

        return (sqrt(sumSquares / count) / FFT_NORMALIZATION)
            .toFloat()
            .coerceIn(0f, 1f)
    }

    /**
     * Applies exponential attack/release smoothing.
     */
    private fun smooth(
        current: Float,
        previous: Float,
        deltaTime: Float,
        attack: Float,
        release: Float
    ): Float {
        val timeConstant = if (current > previous) attack else release

        if (timeConstant <= 0f) return current

        val coefficient = 1f - exp(-deltaTime / timeConstant)

        return previous + (current - previous) * coefficient
    }

    private data class WaveformMetrics(
        val rms: Float = 0f,
        val peak: Float = 0f
    )

    private data class FrequencyBands(
        val low: Float = 0f,
        val mid: Float = 0f,
        val high: Float = 0f
    )

    private companion object {
        const val WAVEFORM_CENTER = 128
        const val WAVEFORM_SCALE = 128f
        const val FFT_NORMALIZATION = 128.0

        const val MIN_FFT_SIZE = 8

        const val LOW_MIN_HZ = 20f
        const val LOW_MAX_HZ = 250f

        const val MID_MIN_HZ = 250f
        const val MID_MAX_HZ = 2_000f

        const val HIGH_MIN_HZ = 2_000f
        const val HIGH_MAX_HZ = 12_000f

        const val AMPLITUDE_ATTACK_SECONDS = 0.06f
        const val AMPLITUDE_RELEASE_SECONDS = 0.30f

        const val BAND_ATTACK_SECONDS = 0.05f
        const val BAND_RELEASE_SECONDS = 0.25f

        const val TRANSIENT_THRESHOLD = 0.015f
        const val TRANSIENT_RANGE = 0.20f

        const val TRANSIENT_ATTACK_SECONDS = 0.025f
        const val TRANSIENT_RELEASE_SECONDS = 0.18f

        const val DEFAULT_DELTA_TIME_SECONDS = 0.05f
        const val MIN_DELTA_TIME_SECONDS = 0.001f
        const val MAX_DELTA_TIME_SECONDS = 0.25f
    }
}
