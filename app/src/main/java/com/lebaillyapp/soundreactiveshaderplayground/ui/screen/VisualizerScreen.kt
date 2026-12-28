package com.lebaillyapp.soundreactiveshaderplayground.ui.screen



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
import androidx.compose.ui.unit.dp
import com.lebaillyapp.soundreactiveshaderplayground.viewmodel.PlaybackViewModel
import java.util.Locale

/**
 * Minimal audio playback interface.
 *
 * @param viewModel Playback state and command provider.
 */
@Composable
fun VisualizerScreen(viewModel: PlaybackViewModel) {

    val state by viewModel.uiState.collectAsState()

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let(viewModel::load)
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
                launcher.launch(arrayOf("audio/*"))
            },
            modifier = Modifier.padding(top = 8.dp)
        ) {
            Text("Choose audio file")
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
