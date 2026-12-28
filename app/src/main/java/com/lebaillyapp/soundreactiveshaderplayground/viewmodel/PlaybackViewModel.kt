
package com.lebaillyapp.soundreactiveshaderplayground.viewmodel

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.Player
import com.lebaillyapp.soundreactiveshaderplayground.audio.AudioPlayer
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * UI state exposed by the audio playback layer.
 */
data class PlaybackUiState(
    val title: String = "No track selected",
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val hasMedia: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val errorMessage: String? = null
)

/**
 * Coordinates audio playback and exposes observable playback state.
 *
 * @param application Application context.
 */
class PlaybackViewModel(application: Application) :
    AndroidViewModel(application) {

    private val audioPlayer = AudioPlayer(application)

    private val _uiState = MutableStateFlow(PlaybackUiState())

    /** Observable playback state. */
    val uiState: StateFlow<PlaybackUiState> = _uiState.asStateFlow()

    private val playerListener = object : Player.Listener {

        override fun onEvents(
            player: Player,
            events: Player.Events
        ) {
            refreshState()
        }

        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            _uiState.update {
                it.copy(errorMessage = error.message ?: "Playback failed")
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
     * Loads and starts the selected audio file.
     *
     * @param uri URI of the selected audio document.
     */
    fun load(uri: Uri) {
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
                        cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME)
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
                errorMessage = null,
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
     * Seeks to the requested position.
     *
     * @param positionMs Target position in milliseconds.
     */
    fun seekTo(positionMs: Long) {
        audioPlayer.seekTo(
            positionMs.coerceIn(0L, audioPlayer.duration)
        )
        refreshState()
    }

    private fun refreshState() {
        val duration = audioPlayer.duration
        val metadataTitle = audioPlayer.mediaMetadata.title
            ?.toString()
            ?.takeIf { it.isNotBlank() }

        _uiState.update {
            it.copy(
                title = metadataTitle
                    ?: it.title,
                isPlaying = audioPlayer.isPlaying,
                isBuffering = audioPlayer.playbackState ==
                        Player.STATE_BUFFERING,
                hasMedia = audioPlayer.hasMedia,
                positionMs = audioPlayer.currentPosition.coerceAtLeast(0L),
                durationMs = duration,
            )
        }
    }

    override fun onCleared() {
        audioPlayer.removeListener(playerListener)
        audioPlayer.close()
        super.onCleared()
    }
}
