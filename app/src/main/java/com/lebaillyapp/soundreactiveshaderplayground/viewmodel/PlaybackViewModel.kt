
package com.lebaillyapp.soundreactiveshaderplayground.viewmodel

import android.app.Application
import android.net.Uri
import android.os.SystemClock
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import com.lebaillyapp.soundreactiveshaderplayground.audio.AudioAnalysis
import com.lebaillyapp.soundreactiveshaderplayground.audio.AudioAnalyzer
import com.lebaillyapp.soundreactiveshaderplayground.audio.AudioCaptureMetrics
import com.lebaillyapp.soundreactiveshaderplayground.audio.AudioPlayer
import com.lebaillyapp.soundreactiveshaderplayground.audio.AudioVisualizer
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * UI state exposed by the playback and capture layer.
 */
data class PlaybackUiState(
    val title: String = "No track selected",
    val artist: String? = null,
    val albumArtist: String? = null,
    val album: String? = null,
    val genre: String? = null,
    val recordingYear: Int? = null,
    val trackNumber: Int? = null,
    val totalTrackCount: Int? = null,
    val artworkData: ByteArray? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val hasMedia: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val errorMessage: String? = null,
    val visualizerErrorMessage: String? = null,
    val isVisualizerRunning: Boolean = false,
    val audioSessionId: Int? = null,
    val captureSize: Int = 0,
    val captureRateHz: Float? = null,
    val captureMetrics: AudioCaptureMetrics = AudioCaptureMetrics()
)

/**
 * One timestamped audio-analysis sample retained for visual history rendering.
 *
 * @property positionMs Playback position when the sample was captured.
 * @property low Normalized low-frequency energy.
 * @property mid Normalized mid-frequency energy.
 * @property high Normalized high-frequency energy.
 * @property amplitude Normalized signal amplitude.
 * @property transient Normalized transient intensity.
 */
data class VisualAnalysisSample(
    val positionMs: Long,
    val low: Float,
    val mid: Float,
    val high: Float,
    val amplitude: Float,
    val transient: Float
)

/**
 * Bounded visual history retained independently from the lifetime of UI pages.
 *
 * FFT frames are stored newest-last. Analysis samples are stored in capture order;
 * their playback positions allow visualizations to rebuild track-oriented timelines.
 *
 * @property revision Incremented whenever either history buffer changes.
 * @property fftFrames Recent raw FFT frames, newest last.
 * @property analysisSamples Timestamped analysis samples, oldest first.
 */
data class VisualHistorySnapshot(
    val revision: Long = 0L,
    val fftFrames: List<ByteArray> = emptyList(),
    val analysisSamples: List<VisualAnalysisSample> = emptyList()
)

/**
 * Coordinates audio playback, native audio capture and signal analysis.
 *
 * @param application Application context.
 */
class PlaybackViewModel(application: Application) :
    AndroidViewModel(application) {

    private val audioPlayer = AudioPlayer(application)
    private val audioAnalyzer = AudioAnalyzer()

    private var audioVisualizer: AudioVisualizer? = null
    private var visualizerSessionId: Int? = null
    private var lastVisualizerAttemptSessionId: Int? = null

    private var waveformJob: Job? = null
    private var fftJob: Job? = null
    private var metricsJob: Job? = null
    private var analysisJob: Job? = null

    private var audioCapturePermissionGranted = false

    private val _uiState = MutableStateFlow(PlaybackUiState())

    /** Observable playback and capture state. */
    val uiState: StateFlow<PlaybackUiState> = _uiState.asStateFlow()

    private val _waveform = MutableStateFlow<ByteArray?>(null)

    /** Latest captured waveform data. */
    val waveform: StateFlow<ByteArray?> = _waveform.asStateFlow()

    private val _fft = MutableStateFlow<ByteArray?>(null)

    /** Latest captured FFT data. */
    val fft: StateFlow<ByteArray?> = _fft.asStateFlow()

    private val _audioAnalysis = MutableStateFlow(AudioAnalysis())

    /** Latest analyzed audio signal data. */
    val audioAnalysis: StateFlow<AudioAnalysis> =
        _audioAnalysis.asStateFlow()

    private val visualHistoryLock = Any()
    private var lastAnalysisHistorySampleTimeMs = 0L

    private val _visualHistory = MutableStateFlow(VisualHistorySnapshot())

    /**
     * Bounded visual history used by VScreenAP.
     *
     * This flow is additive: existing screens can continue consuming waveform,
     * fft and audioAnalysis without any API changes.
     */
    val visualHistory: StateFlow<VisualHistorySnapshot> =
        _visualHistory.asStateFlow()

    private companion object {
        const val MAX_FFT_HISTORY_FRAMES = 512
        const val MAX_ANALYSIS_HISTORY_SAMPLES = 8192
        const val ANALYSIS_HISTORY_INTERVAL_MS = 100L
    }

    private val playerListener = object : Player.Listener {

        override fun onEvents(
            player: Player,
            events: Player.Events
        ) {
            refreshState()
        }

        override fun onPlayerError(error: PlaybackException) {
            _uiState.update {
                it.copy(
                    errorMessage = error.message ?: "Playback failed"
                )
            }
        }
    }

    init {
        audioPlayer.addListener(playerListener)

        viewModelScope.launch {
            while (isActive) {
                refreshState()
                delay(250L)
            }
        }
    }

    /**
     * Updates the audio capture permission state.
     *
     * @param granted Whether RECORD_AUDIO permission is granted.
     */
    fun onAudioCapturePermissionChanged(granted: Boolean) {
        audioCapturePermissionGranted = granted

        if (!granted) {
            stopAudioVisualizer()
            lastVisualizerAttemptSessionId = null
        } else {
            lastVisualizerAttemptSessionId = null
            refreshState()
        }
    }

    /**
     * Loads and starts the selected audio file.
     *
     * @param uri URI of the selected audio document.
     */
    fun load(uri: Uri) {
        resetVisualHistory()

        val contentResolver = getApplication<Application>().contentResolver

        val fallbackTitle = try {
            contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getString(
                        cursor.getColumnIndexOrThrow(
                            OpenableColumns.DISPLAY_NAME
                        )
                    )
                } else {
                    null
                }
            }
        } catch (_: Exception) {
            null
        }?.substringBeforeLast('.', missingDelimiterValue = "")
            ?.takeIf { it.isNotBlank() }
            ?: "Unknown track"

        _uiState.update {
            it.copy(
                title = fallbackTitle,
                artist = null,
                albumArtist = null,
                album = null,
                genre = null,
                recordingYear = null,
                trackNumber = null,
                totalTrackCount = null,
                artworkData = null,
                errorMessage = null,
                visualizerErrorMessage = null,
                isVisualizerRunning = false,
                audioSessionId = null,
                captureSize = 0,
                captureRateHz = null,
                captureMetrics = AudioCaptureMetrics(),
                positionMs = 0L,
                durationMs = 0L,
                isPlaying = false,
                isBuffering = true,
                hasMedia = false
            )
        }

        try {
            contentResolver.takePersistableUriPermission(
                uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: SecurityException) {
            // A temporary document grant may still be sufficient.
        }

        stopAudioVisualizer()
        lastVisualizerAttemptSessionId = null

        try {
            audioPlayer.load(uri)
            refreshState()
        } catch (exception: Exception) {
            _uiState.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    hasMedia = false,
                    errorMessage = exception.message
                        ?: "Unable to load audio file"
                )
            }
        }
    }

    /** Toggles playback between playing and paused states. */
    fun togglePlayback() {
        if (!audioPlayer.hasMedia) return

        if (audioPlayer.isPlaying) {
            audioPlayer.pause()
        } else {
            if (audioPlayer.playbackState == Player.STATE_ENDED) {
                audioPlayer.seekTo(0L)
            }
            audioPlayer.play()
        }

        refreshState()
    }

    /**
     * Seeks to the requested playback position.
     *
     * @param positionMs Target position in milliseconds.
     */
    fun seekTo(positionMs: Long) {
        audioPlayer.seekTo(
            positionMs.coerceIn(0L, audioPlayer.duration)
        )
        refreshState()
    }

    /**
     * Synchronizes playback state, metadata and audio capture.
     */
    private fun refreshState() {
        val metadata = audioPlayer.mediaMetadata
        val duration = audioPlayer.duration
        val sessionId = audioPlayer.audioSessionId

        val metadataTitle = metadata.title
            ?.toString()
            ?.takeIf { it.isNotBlank() }

        val isPlaying = audioPlayer.isPlaying
        val hasMedia = audioPlayer.hasMedia

        _uiState.update {
            it.copy(
                title = metadataTitle ?: it.title,
                artist = metadata.artist?.toString(),
                albumArtist = metadata.albumArtist?.toString(),
                album = metadata.albumTitle?.toString(),
                genre = metadata.genre?.toString(),
                recordingYear = metadata.recordingYear,
                trackNumber = metadata.trackNumber,
                totalTrackCount = metadata.totalTrackCount,
                artworkData = metadata.artworkData,
                isPlaying = isPlaying,
                isBuffering = audioPlayer.playbackState ==
                        Player.STATE_BUFFERING,
                hasMedia = hasMedia,
                positionMs = audioPlayer.currentPosition.coerceAtLeast(0L),
                durationMs = duration,
                audioSessionId = sessionId.takeIf { it > 0 }
            )
        }

        updateAudioVisualizer(
            shouldCapture = hasMedia && isPlaying,
            sessionId = sessionId
        )
    }

    /**
     * Starts or stops native capture according to playback state.
     *
     * @param shouldCapture Whether capture should be active.
     * @param sessionId Current ExoPlayer audio session ID.
     */
    private fun updateAudioVisualizer(
        shouldCapture: Boolean,
        sessionId: Int
    ) {
        if (!shouldCapture || !audioCapturePermissionGranted || sessionId <= 0) {
            stopAudioVisualizer()

            if (!shouldCapture) {
                lastVisualizerAttemptSessionId = null
            }

            return
        }

        if (visualizerSessionId == sessionId) return
        if (lastVisualizerAttemptSessionId == sessionId) return

        stopAudioVisualizer()
        lastVisualizerAttemptSessionId = sessionId

        try {
            val visualizer = AudioVisualizer(sessionId)
            visualizer.start()

            audioVisualizer = visualizer
            visualizerSessionId = sessionId

            _waveform.value = null
            _fft.value = null
            audioAnalyzer.reset()
            _audioAnalysis.value = AudioAnalysis()

            _uiState.update {
                it.copy(
                    isVisualizerRunning = true,
                    visualizerErrorMessage = null,
                    captureSize = visualizer.captureSize,
                    captureRateHz = visualizer.captureRateHz,
                    captureMetrics = AudioCaptureMetrics()
                )
            }

            waveformJob = viewModelScope.launch {
                visualizer.waveform.collect { data ->
                    if (audioVisualizer === visualizer) {
                        _waveform.value = data
                    }
                }
            }

            fftJob = viewModelScope.launch {
                visualizer.fft.collect { data ->
                    if (audioVisualizer === visualizer) {
                        _fft.value = data
                        data?.let(::recordFftFrame)
                    }
                }
            }

            metricsJob = viewModelScope.launch {
                visualizer.metrics.collect { metrics ->
                    if (audioVisualizer === visualizer) {
                        _uiState.update {
                            it.copy(captureMetrics = metrics)
                        }
                    }
                }
            }

            analysisJob = viewModelScope.launch {
                combine(
                    visualizer.waveform,
                    visualizer.fft,
                    visualizer.fftSamplingRateHz
                ) { waveform, fft, samplingRateHz ->
                    audioAnalyzer.analyze(
                        waveform = waveform,
                        fft = fft,
                        samplingRateHz = samplingRateHz
                    )
                }.collect { analysis ->
                    if (audioVisualizer === visualizer) {
                        _audioAnalysis.value = analysis
                        recordAnalysisSample(analysis)
                    }
                }
            }
        } catch (exception: Exception) {
            stopAudioVisualizer()

            _uiState.update {
                it.copy(
                    isVisualizerRunning = false,
                    visualizerErrorMessage = exception.message
                        ?: "Unable to initialize audio capture"
                )
            }
        }
    }

    /**
     * Appends a defensive copy of the latest FFT frame to the bounded history.
     *
     * @param data Raw FFT frame emitted by the active visualizer.
     */
    private fun recordFftFrame(data: ByteArray) {
        if (data.size < 8) return

        synchronized(visualHistoryLock) {
            val current = _visualHistory.value
            val frames = if (current.fftFrames.size >= MAX_FFT_HISTORY_FRAMES) {
                current.fftFrames.drop(1) + data.copyOf()
            } else {
                current.fftFrames + data.copyOf()
            }

            _visualHistory.value = current.copy(
                revision = current.revision + 1L,
                fftFrames = frames
            )
        }
    }

    /**
     * Samples the current analysis at a bounded interval for track-oriented views.
     *
     * @param analysis Latest analyzed audio frame.
     */
    private fun recordAnalysisSample(analysis: AudioAnalysis) {
        val now = SystemClock.elapsedRealtime()

        synchronized(visualHistoryLock) {
            if (now - lastAnalysisHistorySampleTimeMs < ANALYSIS_HISTORY_INTERVAL_MS) {
                return
            }
            lastAnalysisHistorySampleTimeMs = now

            val sample = VisualAnalysisSample(
                positionMs = audioPlayer.currentPosition.coerceAtLeast(0L),
                low = analysis.low.coerceIn(0f, 1f),
                mid = analysis.mid.coerceIn(0f, 1f),
                high = analysis.high.coerceIn(0f, 1f),
                amplitude = analysis.amplitude.coerceIn(0f, 1f),
                transient = analysis.transient.coerceIn(0f, 1f)
            )

            val current = _visualHistory.value
            val samples = if (current.analysisSamples.size >= MAX_ANALYSIS_HISTORY_SAMPLES) {
                current.analysisSamples.drop(1) + sample
            } else {
                current.analysisSamples + sample
            }

            _visualHistory.value = current.copy(
                revision = current.revision + 1L,
                analysisSamples = samples
            )
        }
    }

    /**
     * Clears visual history when a new track is selected.
     *
     * Capture interruptions and page changes deliberately do not clear these buffers.
     */
    private fun resetVisualHistory() {
        synchronized(visualHistoryLock) {
            lastAnalysisHistorySampleTimeMs = 0L
            _visualHistory.value = VisualHistorySnapshot()
        }
    }

    /** Stops collectors and releases native capture resources. */
    private fun stopAudioVisualizer() {
        waveformJob?.cancel()
        fftJob?.cancel()
        metricsJob?.cancel()
        analysisJob?.cancel()

        waveformJob = null
        fftJob = null
        metricsJob = null
        analysisJob = null

        val currentVisualizer = audioVisualizer

        audioVisualizer = null
        visualizerSessionId = null

        try {
            currentVisualizer?.close()
        } catch (_: Exception) {
            // Native capture cleanup must not prevent player cleanup.
        } finally {
            _waveform.value = null
            _fft.value = null

            audioAnalyzer.reset()
            _audioAnalysis.value = AudioAnalysis()

            _uiState.update {
                it.copy(
                    isVisualizerRunning = false,
                    captureSize = 0,
                    captureRateHz = null,
                    captureMetrics = AudioCaptureMetrics()
                )
            }
        }
    }

    override fun onCleared() {
        audioPlayer.removeListener(playerListener)
        stopAudioVisualizer()
        audioPlayer.close()

        super.onCleared()
    }
}
