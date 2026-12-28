package com.lebaillyapp.soundreactiveshaderplayground.ui.screen.legacy

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.lebaillyapp.soundreactiveshaderplayground.viewmodel.PlaybackViewModel
import java.util.Locale

/**
 * Minimal audio playback and visualization interface.
 *
 * @param viewModel Playback state and command provider.
 */
@Composable
fun VisualizerScreen(viewModel: PlaybackViewModel) {

    val context = LocalContext.current

    val state by viewModel.uiState.collectAsState()
    val waveform by viewModel.waveform.collectAsState()
    val fft by viewModel.fft.collectAsState()

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
    }

    val audioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let(viewModel::load)
    }

    LaunchedEffect(hasAudioPermission) {
        viewModel.onAudioCapturePermissionChanged(hasAudioPermission)
    }

    var isSeeking by remember { mutableStateOf(false) }
    var seekPosition by remember { mutableFloatStateOf(0f) }

    val duration = maxOf(state.durationMs.toFloat(), 1f)

    LaunchedEffect(state.positionMs, isSeeking) {
        if (!isSeeking) {
            seekPosition = state.positionMs.toFloat()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Text(
            text = "SRSP",
            style = MaterialTheme.typography.headlineLarge
        )

        Text(
            text = "Sound Reactive Shader Playground",
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = state.title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 40.dp)
        )

        Slider(
            value = seekPosition.coerceIn(0f, duration),
            onValueChange = {
                seekPosition = it
                isSeeking = true
            },
            onValueChangeFinished = {
                viewModel.seekTo(seekPosition.toLong())
                isSeeking = false
            },
            valueRange = 0f..duration,
            enabled = state.hasMedia && state.durationMs > 0L
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(formatTime(seekPosition.toLong()))
            Text(formatTime(state.durationMs))
        }

        Button(
            onClick = viewModel::togglePlayback,
            enabled = state.hasMedia,
            modifier = Modifier.padding(top = 16.dp)
        ) {
            Text(if (state.isPlaying) "Pause" else "Play")
        }

        Button(
            onClick = {
                audioLauncher.launch(arrayOf("audio/*"))
            },
            modifier = Modifier.padding(top = 8.dp)
        ) {
            Text("Choose audio file")
        }

        Button(
            onClick = {
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            },
            enabled = !hasAudioPermission,
            modifier = Modifier.padding(top = 8.dp)
        ) {
            Text(
                if (hasAudioPermission) {
                    "Audio capture permission granted"
                } else {
                    "Enable audio capture"
                }
            )
        }

        if (state.isBuffering) {
            Text(
                text = "Buffering...",
                modifier = Modifier.padding(top = 12.dp)
            )
        }

        state.errorMessage?.let { error ->
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 12.dp)
            )
        }

        state.visualizerErrorMessage?.let { error ->
            Text(
                text = "Visualizer: $error",
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 12.dp)
            )
        }

        // Temporary audio capture diagnostics.

        Text(
            text = "AUDIO CAPTURE DIAGNOSTICS",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 28.dp)
        )

        Text(
            text = "Permission: ${if (hasAudioPermission) "GRANTED" else "DENIED"}"
        )

        Text(
            text = "Visualizer: ${
                when {
                    state.visualizerErrorMessage != null -> "ERROR"
                    state.isVisualizerRunning -> "RUNNING"
                    else -> "STOPPED"
                }
            }"
        )

        Text(
            text = "Playback: ${if (state.isPlaying) "PLAYING" else "PAUSED"}"
        )

        Text(
            text = "Waveform buffer: ${waveform?.size ?: 0} bytes"
        )

        Text(
            text = "FFT buffer: ${fft?.size ?: 0} bytes"
        )

        Text(
            text = "Waveform samples: ${
                waveform?.take(12)?.joinToString(", ") ?: "No data"
            }"
        )

        Text(
            text = "FFT samples: ${
                fft?.take(12)?.joinToString(", ") ?: "No data"
            }"
        )
    }
}

/**
 * Formats a playback duration as minutes and seconds.
 *
 * @param milliseconds Duration in milliseconds.
 */
private fun formatTime(milliseconds: Long): String {
    val totalSeconds = milliseconds / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L

    return String.format(
        Locale.getDefault(),
        "%d:%02d",
        minutes,
        seconds
    )
}
