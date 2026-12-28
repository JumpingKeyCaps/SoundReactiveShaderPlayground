
package com.lebaillyapp.soundreactiveshaderplayground.audio

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer

/**
 * Encapsulates Media3 audio playback.
 *
 * @param context Application context used to create the player.
 */
class AudioPlayer(context: Context) : AutoCloseable {

    private val player = ExoPlayer.Builder(context.applicationContext).build()

    /** Current ExoPlayer audio session identifier. */
    val audioSessionId: Int
        @OptIn(UnstableApi::class)
        get() = player.audioSessionId

    /** Current playback position in milliseconds. */
    val currentPosition: Long
        get() = player.currentPosition

    /** Current media duration in milliseconds, or zero if unknown. */
    val duration: Long
        get() = player.duration.takeIf { it >= 0L } ?: 0L

    /** Whether the player is currently playing. */
    val isPlaying: Boolean
        get() = player.isPlaying

    /** Current Media3 playback state. */
    val playbackState: Int
        get() = player.playbackState

    /** Whether a media item is currently loaded. */
    val hasMedia: Boolean
        get() = player.currentMediaItem != null

    /** Current media metadata. */
    val mediaMetadata
        get() = player.mediaMetadata

    /**
     * Registers a playback listener.
     */
    fun addListener(listener: Player.Listener) {
        player.addListener(listener)
    }

    /**
     * Removes a previously registered playback listener.
     */
    fun removeListener(listener: Player.Listener) {
        player.removeListener(listener)
    }

    /**
     * Loads and prepares an audio file.
     *
     * @param uri URI of the selected audio file.
     */
    fun load(uri: Uri) {
        player.setMediaItem(MediaItem.fromUri(uri))
        player.prepare()
        player.play()
    }

    /** Starts playback. */
    fun play() {
        player.play()
    }

    /** Pauses playback. */
    fun pause() {
        player.pause()
    }

    /**
     * Seeks to the requested playback position.
     *
     * @param positionMs Target position in milliseconds.
     */
    fun seekTo(positionMs: Long) {
        player.seekTo(positionMs.coerceAtLeast(0L))
    }

    /** Releases the underlying ExoPlayer instance. */
    override fun close() {
        player.release()
    }
}
