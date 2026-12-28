package com.lebaillyapp.soundreactiveshaderplayground.ui.screen.legacy

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.lebaillyapp.soundreactiveshaderplayground.audio.AudioCaptureMetrics
import com.lebaillyapp.soundreactiveshaderplayground.viewmodel.PlaybackViewModel
import java.util.Locale
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sqrt

private val Background = Color(0xFF080C11)
private val Panel = Color(0xFF111923)
private val PanelRaised = Color(0xFF192632)
private val TrackColor = Color(0xFF293844)
private val Accent = Color(0xFF50E3CC)
private val TextPrimary = Color(0xFFE7EEF5)
private val TextSecondary = Color(0xFF8496A7)
private val ErrorColor = Color(0xFFFF7373)

/**
 * Premium audio workbench for playback and native audio inspection.
 *
 * @param viewModel Playback state and command provider.
 */
@Composable
fun VisualizerScreenV2(viewModel: PlaybackViewModel) {

    val context = LocalContext.current

    val state by viewModel.uiState.collectAsState()
    val waveform by viewModel.waveform.collectAsState()
    val fft by viewModel.fft.collectAsState()

    var hasAudioPermission by rememberSaveable {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
    }

    val audioLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let(viewModel::load)
    }

    LaunchedEffect(hasAudioPermission) {
        viewModel.onAudioCapturePermissionChanged(hasAudioPermission)
    }

    var viewportExpanded by rememberSaveable { mutableStateOf(false) }
    var captureExpanded by rememberSaveable { mutableStateOf(true) }
    var rawDataExpanded by rememberSaveable { mutableStateOf(false) }
    var isSeeking by rememberSaveable { mutableStateOf(false) }
    var seekPosition by rememberSaveable { mutableFloatStateOf(0f) }

    val duration = max(state.durationMs.toFloat(), 1f)

    LaunchedEffect(state.positionMs, isSeeking) {
        if (!isSeeking) {
            seekPosition = state.positionMs.toFloat()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Header(
                captureRunning = state.isVisualizerRunning,
                isPlaying = state.isPlaying
            )

            ShaderViewport(
                waveform = waveform,
                expanded = viewportExpanded,
                onToggle = {
                    viewportExpanded = !viewportExpanded
                }
            )

            TrackOverview(
                trackKey = state.title,
                waveform = waveform,
                positionMs = state.positionMs,
                durationMs = state.durationMs
            )

            TrackPanel(
                title = state.title,
                artist = state.artist,
                albumArtist = state.albumArtist,
                album = state.album,
                genre = state.genre,
                recordingYear = state.recordingYear,
                trackNumber = state.trackNumber,
                totalTrackCount = state.totalTrackCount,
                artworkData = state.artworkData
            )

            PlaybackPanel(
                isPlaying = state.isPlaying,
                hasMedia = state.hasMedia,
                position = seekPosition,
                duration = duration,
                durationMs = state.durationMs,
                onSeekChange = {
                    seekPosition = it
                    isSeeking = true
                },
                onSeekFinished = {
                    viewModel.seekTo(seekPosition.toLong())
                    isSeeking = false
                },
                onTogglePlayback = viewModel::togglePlayback,
                onChooseFile = {
                    audioLauncher.launch(arrayOf("audio/*"))
                }
            )

            CapturePanel(
                isPermissionGranted = hasAudioPermission,
                isRunning = state.isVisualizerRunning,
                expanded = captureExpanded,
                sessionId = state.audioSessionId,
                captureSize = state.captureSize,
                captureRateHz = state.captureRateHz,
                metrics = state.captureMetrics,
                onToggle = {
                    captureExpanded = !captureExpanded
                },
                onRequestPermission = {
                    permissionLauncher.launch(
                        Manifest.permission.RECORD_AUDIO
                    )
                },
                errorMessage = state.visualizerErrorMessage
            )

            ExpandablePanel(
                title = "RAW DATA INSPECTOR",
                subtitle = "Native waveform / FFT buffers",
                expanded = rawDataExpanded,
                onToggle = {
                    rawDataExpanded = !rawDataExpanded
                }
            ) {
                RawDataBlock("WAVEFORM", waveform)

                Spacer(modifier = Modifier.height(12.dp))

                RawDataBlock("FFT", fft)
            }

            state.errorMessage?.let { message ->
                Text(
                    text = message,
                    color = ErrorColor,
                    fontSize = 11.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

/**
 * Displays application identity and engine status.
 */
@Composable
private fun Header(
    captureRunning: Boolean,
    isPlaying: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "SRSP",
                color = TextPrimary,
                fontSize = 23.sp,
                fontFamily = FontFamily.Monospace
            )

            Text(
                text = "SOUND REACTIVE / AUDIO ENGINE",
                color = TextSecondary,
                fontSize = 9.sp,
                letterSpacing = 1.5.sp
            )
        }

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            StatusLine("PLAYER", isPlaying)
            StatusLine("CAPTURE", captureRunning)
        }
    }
}

/**
 * Displays one compact engine status indicator.
 */
@Composable
private fun StatusLine(
    label: String,
    active: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(if (active) Accent else TrackColor)
        )

        Text(
            text = label,
            color = if (active) Accent else TextSecondary,
            fontSize = 9.sp,
            letterSpacing = 1.sp
        )
    }
}

/**
 * Displays the future shader viewport with a live raw waveform.
 */
@Composable
private fun ShaderViewport(
    waveform: ByteArray?,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        color = Color(0xFF05090D),
        shape = RoundedCornerShape(14.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (expanded) 340.dp else 190.dp)
        ) {
            WaveformScope(
                waveform = waveform,
                modifier = Modifier.fillMaxSize()
            )

            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "AGSL / INPUT VIEWPORT",
                    color = Accent,
                    fontSize = 10.sp,
                    letterSpacing = 1.4.sp
                )

                Text(
                    text = if (waveform != null) {
                        "LIVE WAVEFORM INPUT"
                    } else {
                        "WAITING FOR SIGNAL"
                    },
                    color = TextSecondary,
                    fontSize = 9.sp
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(PanelRaised)
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 11.dp, vertical = 7.dp)
            ) {
                Text(
                    text = if (expanded) "COLLAPSE" else "EXPAND",
                    color = Accent,
                    fontSize = 9.sp,
                    letterSpacing = 1.sp
                )
            }
        }
    }
}

/**
 * Draws the native waveform buffer as an oscilloscope trace.
 *
 * @param waveform Latest native waveform buffer.
 * @param modifier Drawing area modifier.
 */
@Composable
private fun WaveformScope(
    waveform: ByteArray?,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val centerY = size.height / 2f
        val amplitude = size.height * 0.34f

        for (index in 1..3) {
            val y = size.height * index / 4f

            drawLine(
                color = TrackColor.copy(alpha = 0.5f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        drawLine(
            color = TrackColor,
            start = Offset(0f, centerY),
            end = Offset(size.width, centerY),
            strokeWidth = 1.dp.toPx()
        )

        if (waveform == null || waveform.size < 2) {
            return@Canvas
        }

        val path = Path()

        waveform.forEachIndexed { index, sample ->
            val x = index.toFloat() / (waveform.size - 1) * size.width
            val normalized = ((sample.toInt() and 0xFF) - 128) / 128f
            val y = centerY - normalized * amplitude

            if (index == 0) {
                path.moveTo(x, y)
            } else {
                path.lineTo(x, y)
            }
        }

        drawPath(
            path = path,
            color = Accent,
            style = Stroke(
                width = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )
        )
    }
}

/**
 * Builds a progressive, track-length amplitude overview from native Visualizer callbacks.
 *
 * The native waveform remains untouched. Each callback contributes an RMS amplitude
 * sample to the time bucket matching the current playback position. Multiple captures
 * in the same bucket are averaged to avoid peak-driven, uniformly tall bars.
 *
 * @param trackKey Track identity used to reset the accumulated overview.
 * @param waveform Latest native waveform buffer.
 * @param positionMs Current playback position in milliseconds.
 * @param durationMs Current track duration in milliseconds.
 */
@Composable
private fun TrackOverview(
    trackKey: String,
    waveform: ByteArray?,
    positionMs: Long,
    durationMs: Long
) {
    val bucketCount = 512
    val overview = remember(trackKey, durationMs) {
        mutableStateListOf<Float>().apply {
            repeat(bucketCount) { add(0f) }
        }
    }
    val bucketAmplitudeSums = remember(trackKey, durationMs) {
        FloatArray(bucketCount)
    }
    val bucketCaptureCounts = remember(trackKey, durationMs) {
        IntArray(bucketCount)
    }
    var zoom by rememberSaveable(trackKey, durationMs) {
        mutableFloatStateOf(1f)
    }
    var sensitivity by rememberSaveable(trackKey, durationMs) {
        mutableFloatStateOf(2.5f)
    }
    var response by rememberSaveable(trackKey, durationMs) {
        mutableFloatStateOf(0.7f)
    }

    LaunchedEffect(waveform, positionMs, durationMs) {
        if (waveform != null && waveform.isNotEmpty() && durationMs > 0L) {
            val progress = (positionMs.toFloat() / durationMs.toFloat())
                .coerceIn(0f, 1f)
            val bucketIndex = (progress * (bucketCount - 1))
                .toInt()
                .coerceIn(0, bucketCount - 1)

            // Visualizer waveform samples are unsigned 8-bit values centered on 128.
            var squareSum = 0f
            waveform.forEach { sample ->
                val centered = ((sample.toInt() and 0xFF) - 128) / 128f
                squareSum += centered * centered
            }
            val rms = sqrt(squareSum / waveform.size.toFloat())

            // Average captures in this time bucket instead of retaining a single peak.
            bucketAmplitudeSums[bucketIndex] += rms
            bucketCaptureCounts[bucketIndex]++
            val averageRms = bucketAmplitudeSums[bucketIndex] /
                    bucketCaptureCounts[bucketIndex].toFloat()

            // Keep the measured RMS untouched. Display gain/response are applied only while drawing.
            overview[bucketIndex] = averageRms.coerceIn(0f, 1f)
        }
    }

    val progress = if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        color = Panel,
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    PanelEyebrow("TRACK OVERVIEW")

                    Text(
                        text = "Progressive amplitude history",
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                }

                Text(
                    text = "${(progress * 100f).toInt()}%",
                    color = Accent,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            // Full-track mini-map remains visible at every zoom level.
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
            ) {
                val centerY = size.height / 2f
                val barStep = size.width / bucketCount.toFloat()
                val barWidth = max(1.dp.toPx(), barStep * 0.72f)

                drawLine(
                    color = TrackColor,
                    start = Offset(0f, centerY),
                    end = Offset(size.width, centerY),
                    strokeWidth = 1.dp.toPx()
                )

                overview.forEachIndexed { index, value ->
                    val x = (index + 0.5f) * barStep
                    val displayedAmplitude = (value * sensitivity)
                        .coerceAtLeast(0f)
                        .pow(response)
                        .coerceIn(0f, 1f)
                    val amplitude = displayedAmplitude * size.height * 0.44f
                    val color = if (index.toFloat() / bucketCount <= progress) {
                        Accent
                    } else {
                        TrackColor
                    }

                    if (amplitude > 0f) {
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(x - barWidth / 2f, centerY - amplitude),
                            size = Size(barWidth, amplitude * 2f),
                            cornerRadius = CornerRadius(barWidth / 2f)
                        )
                    }
                }

                val playheadX = progress * size.width
                drawLine(
                    color = TextPrimary,
                    start = Offset(playheadX, 0f),
                    end = Offset(playheadX, size.height),
                    strokeWidth = 1.dp.toPx()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Text(
                    text = "ZOOM",
                    color = TextSecondary,
                    fontSize = 9.sp,
                    letterSpacing = 0.8.sp
                )

                Slider(
                    value = zoom,
                    onValueChange = { zoom = it },
                    valueRange = 1f..8f,
                    steps = 13,
                    modifier = Modifier.weight(1f)
                )

                Text(
                    text = String.format(Locale.ROOT, "%.1fx", zoom),
                    color = Accent,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Text(
                    text = "SENSITIVITY",
                    color = TextSecondary,
                    fontSize = 9.sp,
                    letterSpacing = 0.5.sp
                )

                Slider(
                    value = sensitivity,
                    onValueChange = { sensitivity = it },
                    valueRange = 1f..8f,
                    steps = 27,
                    modifier = Modifier.weight(1f)
                )

                Text(
                    text = String.format(Locale.ROOT, "%.1fx", sensitivity),
                    color = Accent,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Text(
                    text = "RESPONSE",
                    color = TextSecondary,
                    fontSize = 9.sp,
                    letterSpacing = 0.5.sp
                )

                Slider(
                    value = response,
                    onValueChange = { response = it },
                    valueRange = 0.3f..2.5f,
                    steps = 23,
                    modifier = Modifier.weight(1f)
                )

                Text(
                    text = String.format(Locale.ROOT, "%.2f", response),
                    color = Accent,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            // Zoomed view follows the playhead while the mini-map keeps the full track visible.
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(76.dp)
            ) {
                val centerY = size.height / 2f
                val windowFraction = 1f / zoom.coerceIn(1f, 8f)
                val playheadAnchor = 0.72f
                val windowStart = (progress - windowFraction * playheadAnchor)
                    .coerceIn(0f, 1f - windowFraction)
                val windowEnd = windowStart + windowFraction
                val visibleBucketCount = max(
                    1,
                    ((windowEnd - windowStart) * bucketCount).toInt()
                )
                val barStep = size.width / visibleBucketCount.toFloat()
                val barWidth = max(1.dp.toPx(), barStep * 0.68f)

                drawLine(
                    color = TrackColor,
                    start = Offset(0f, centerY),
                    end = Offset(size.width, centerY),
                    strokeWidth = 1.dp.toPx()
                )

                overview.forEachIndexed { index, value ->
                    val time = index.toFloat() / (bucketCount - 1)
                    if (time in windowStart..windowEnd) {
                        val x = ((time - windowStart) / windowFraction) * size.width
                        val displayedAmplitude = (value * sensitivity)
                            .coerceAtLeast(0f)
                            .pow(response)
                            .coerceIn(0f, 1f)
                        val amplitude = displayedAmplitude * size.height * 0.42f
                        val color = if (time <= progress) Accent else TrackColor

                        if (amplitude > 0f) {
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(x - barWidth / 2f, centerY - amplitude),
                                size = Size(barWidth, amplitude * 2f),
                                cornerRadius = CornerRadius(barWidth / 2f)
                            )
                        }
                    }
                }

                val playheadX = ((progress - windowStart) / windowFraction)
                    .coerceIn(0f, 1f) * size.width
                drawLine(
                    color = TextPrimary,
                    start = Offset(playheadX, 0f),
                    end = Offset(playheadX, size.height),
                    strokeWidth = 1.5.dp.toPx()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MonoValue(formatTime(positionMs))
                MonoValue(formatTime(durationMs))
            }
        }
    }
}

/**
 * Displays media metadata and available artwork.
 */
@Composable
private fun TrackPanel(
    title: String,
    artist: String?,
    albumArtist: String?,
    album: String?,
    genre: String?,
    recordingYear: Int?,
    trackNumber: Int?,
    totalTrackCount: Int?,
    artworkData: ByteArray?
) {
    val artwork = remember(artworkData) {
        artworkData?.let { bytes ->
            BitmapFactory.decodeByteArray(
                bytes,
                0,
                bytes.size
            )?.asImageBitmap()
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Panel,
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.padding(13.dp),
            horizontalArrangement = Arrangement.spacedBy(13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(PanelRaised),
                contentAlignment = Alignment.Center
            ) {
                if (artwork != null) {
                    Image(
                        bitmap = artwork,
                        contentDescription = "Album artwork",
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = "SRSP",
                        color = Accent,
                        fontSize = 13.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = title,
                    color = TextPrimary,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = artist ?: albumArtist ?: "Unknown artist",
                    color = Accent,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = album ?: "Unknown album",
                    color = TextSecondary,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                val metadataLine = listOfNotNull(
                    genre?.takeIf { it.isNotBlank() },
                    recordingYear?.toString(),
                    trackNumber?.let {
                        if (totalTrackCount != null) {
                            "$it/$totalTrackCount"
                        } else {
                            "Track $it"
                        }
                    }
                ).joinToString("  ·  ")

                if (metadataLine.isNotBlank()) {
                    Text(
                        text = metadataLine,
                        color = TextSecondary,
                        fontSize = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Displays custom playback controls and seek track.
 */
@Composable
private fun PlaybackPanel(
    isPlaying: Boolean,
    hasMedia: Boolean,
    position: Float,
    duration: Float,
    durationMs: Long,
    onSeekChange: (Float) -> Unit,
    onSeekFinished: () -> Unit,
    onTogglePlayback: () -> Unit,
    onChooseFile: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Panel,
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            PanelEyebrow("TRANSPORT")

            CustomSeekBar(
                value = position,
                duration = duration,
                enabled = hasMedia && durationMs > 0L,
                onValueChange = onSeekChange,
                onSeekFinished = onSeekFinished
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MonoValue(formatTime(position.toLong()))
                MonoValue(formatTime(durationMs))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ActionControl(
                    label = if (isPlaying) "PAUSE" else "PLAY",
                    symbol = if (isPlaying) "Ⅱ" else "▶",
                    enabled = hasMedia,
                    accent = true,
                    modifier = Modifier.weight(1f),
                    onClick = onTogglePlayback
                )

                ActionControl(
                    label = "OPEN AUDIO",
                    symbol = "+",
                    enabled = true,
                    accent = false,
                    modifier = Modifier.weight(1f),
                    onClick = onChooseFile
                )
            }
        }
    }
}

/**
 * Custom canvas-based playback seek control.
 */
@Composable
private fun CustomSeekBar(
    value: Float,
    duration: Float,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    onSeekFinished: () -> Unit
) {
    val safeDuration = max(duration, 1f)

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
            .pointerInput(enabled, safeDuration) {
                if (enabled) {
                    detectTapGestures { offset ->
                        onValueChange(
                            positionFromOffset(
                                offset.x,
                                size.width.toFloat(),
                                safeDuration
                            )
                        )
                        onSeekFinished()
                    }
                }
            }
            .pointerInput(enabled, safeDuration) {
                if (enabled) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            onValueChange(
                                positionFromOffset(
                                    offset.x,
                                    size.width.toFloat(),
                                    safeDuration
                                )
                            )
                        },
                        onDragEnd = onSeekFinished,
                        onDragCancel = onSeekFinished
                    ) { change, _ ->
                        change.consume()

                        onValueChange(
                            positionFromOffset(
                                change.position.x,
                                size.width.toFloat(),
                                safeDuration
                            )
                        )
                    }
                }
            }
    ) {
        val centerY = size.height / 2f
        val horizontalPadding = 2.dp.toPx()
        val trackWidth = size.width - horizontalPadding * 2f

        val progress = value.coerceIn(0f, safeDuration) / safeDuration
        val progressWidth = trackWidth * progress

        drawRoundRect(
            color = TrackColor,
            topLeft = Offset(horizontalPadding, centerY - 2.dp.toPx()),
            size = Size(trackWidth, 4.dp.toPx()),
            cornerRadius = CornerRadius(4.dp.toPx())
        )

        if (progressWidth > 0f) {
            drawRoundRect(
                color = if (enabled) Accent else TextSecondary,
                topLeft = Offset(horizontalPadding, centerY - 2.dp.toPx()),
                size = Size(progressWidth, 4.dp.toPx()),
                cornerRadius = CornerRadius(4.dp.toPx())
            )
        }

        drawCircle(
            color = if (enabled) Accent else TextSecondary,
            radius = 6.dp.toPx(),
            center = Offset(
                horizontalPadding + progressWidth,
                centerY
            )
        )
    }
}

/**
 * Converts a horizontal pointer position into playback time.
 */
private fun positionFromOffset(
    x: Float,
    width: Float,
    duration: Float
): Float {
    if (width <= 0f) return 0f
    return (x / width).coerceIn(0f, 1f) * duration
}

/**
 * Displays a custom interactive action surface.
 */
@Composable
private fun ActionControl(
    label: String,
    symbol: String,
    enabled: Boolean,
    accent: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val background = when {
        !enabled -> PanelRaised
        accent -> Accent
        else -> PanelRaised
    }

    val foreground = when {
        !enabled -> TextSecondary
        accent -> Background
        else -> TextPrimary
    }

    Row(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(background)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = symbol,
            color = foreground,
            fontSize = 16.sp
        )

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = label,
            color = foreground,
            fontSize = 10.sp,
            letterSpacing = 1.sp
        )
    }
}

/**
 * Displays native capture state and technical measurements.
 */
@Composable
private fun CapturePanel(
    isPermissionGranted: Boolean,
    isRunning: Boolean,
    expanded: Boolean,
    sessionId: Int?,
    captureSize: Int,
    captureRateHz: Float?,
    metrics: AudioCaptureMetrics,
    onToggle: () -> Unit,
    onRequestPermission: () -> Unit,
    errorMessage: String?
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        color = Panel,
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    PanelEyebrow("NATIVE AUDIO CAPTURE")

                    Text(
                        text = when {
                            !isPermissionGranted -> "Permission required"
                            isRunning -> "Visualizer connected"
                            else -> "Waiting for playback"
                        },
                        color = if (isRunning) Accent else TextPrimary,
                        fontSize = 12.sp
                    )
                }

                Text(
                    text = if (expanded) "−" else "+",
                    color = Accent,
                    fontSize = 22.sp
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricTile(
                    label = "PEAK",
                    value = formatDb(metrics.peakDb),
                    modifier = Modifier.weight(1f)
                )

                MetricTile(
                    label = "RMS",
                    value = formatDb(metrics.rmsDb),
                    modifier = Modifier.weight(1f)
                )

                MetricTile(
                    label = "FFT",
                    value = if (isRunning) "ACTIVE" else "IDLE",
                    modifier = Modifier.weight(1f)
                )
            }

            if (expanded) {
                if (!isPermissionGranted) {
                    ActionControl(
                        label = "ENABLE AUDIO CAPTURE",
                        symbol = "◉",
                        enabled = true,
                        accent = true,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onRequestPermission
                    )
                }

                TechnicalGrid(
                    items = listOf(
                        "SESSION" to (sessionId?.toString() ?: "—"),
                        "CAPTURE SIZE" to if (captureSize > 0) {
                            "$captureSize bytes"
                        } else {
                            "—"
                        },
                        "CAPTURE RATE" to captureRateHz
                            ?.let(::formatHz)
                            .orDash(),
                        "SAMPLE RATE" to metrics.samplingRateHz
                            .takeIf { it > 0 }
                            ?.let { formatHz(it.toFloat()) }
                            .orDash(),
                        "MEASUREMENT" to if (metrics.measurementAvailable) {
                            "PEAK / RMS"
                        } else {
                            "UNAVAILABLE"
                        }
                    )
                )

                errorMessage?.let { message ->
                    Text(
                        text = message,
                        color = ErrorColor,
                        fontSize = 11.sp
                    )
                }

                Text(
                    text = "SOURCE / android.media.audiofx.Visualizer",
                    color = TextSecondary,
                    fontSize = 9.sp,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

/**
 * Displays a compact technical metric tile.
 */
@Composable
private fun MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(PanelRaised)
            .padding(horizontal = 9.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = label,
            color = TextSecondary,
            fontSize = 9.sp,
            letterSpacing = 1.sp
        )

        Text(
            text = value,
            color = Accent,
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Displays technical key-value information in a compact grid.
 */
@Composable
private fun TechnicalGrid(
    items: List<Pair<String, String>>
) {
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        items.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowItems.forEach { (label, value) ->
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = label,
                            color = TextSecondary,
                            fontSize = 9.sp,
                            letterSpacing = 0.8.sp
                        )

                        Text(
                            text = value,
                            color = TextPrimary,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * Displays an expandable technical data panel.
 */
@Composable
private fun ExpandablePanel(
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        color = Panel,
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    PanelEyebrow(title)

                    Text(
                        text = subtitle,
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                }

                Text(
                    text = if (expanded) "−" else "+",
                    color = Accent,
                    fontSize = 22.sp
                )
            }

            if (expanded) {
                content()
            }
        }
    }
}

/**
 * Displays a fixed-size hexadecimal sample from a native buffer.
 *
 * @param title Buffer name.
 * @param data Captured native buffer.
 */
@Composable
private fun RawDataBlock(
    title: String,
    data: ByteArray?
) {
    val sampleCount = 24

    val samples = remember(data) {
        buildString {
            repeat(sampleCount) { index ->
                if (index > 0) append(' ')

                val value = data?.getOrNull(index)

                if (value == null) {
                    append("--")
                } else {
                    append(
                        String.format(
                            Locale.ROOT,
                            "%02X",
                            value.toInt() and 0xFF
                        )
                    )
                }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = title,
            color = TextSecondary,
            fontSize = 9.sp,
            letterSpacing = 1.2.sp
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(PanelRaised)
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = samples,
                color = Accent,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                maxLines = 1,
                softWrap = false
            )
        }

        Text(
            text = "FIRST $sampleCount BYTES / ${data?.size ?: 0} TOTAL",
            color = TextSecondary,
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace
        )
    }
}

/**
 * Displays a small uppercase section label.
 */
@Composable
private fun PanelEyebrow(text: String) {
    Text(
        text = text,
        color = TextSecondary,
        fontSize = 9.sp,
        letterSpacing = 1.4.sp
    )
}

/**
 * Displays a compact monospace value.
 */
@Composable
private fun MonoValue(value: String) {
    Text(
        text = value,
        color = TextSecondary,
        fontSize = 10.sp,
        fontFamily = FontFamily.Monospace
    )
}

/**
 * Formats a playback duration as minutes and seconds.
 *
 * @param milliseconds Duration in milliseconds.
 */
private fun formatTime(milliseconds: Long): String {
    val totalSeconds = milliseconds / 1000L

    return String.format(
        Locale.ROOT,
        "%d:%02d",
        totalSeconds / 60L,
        totalSeconds % 60L
    )
}

/**
 * Formats a level measurement in dBFS.
 */
private fun formatDb(value: Float?): String {
    return value?.let {
        String.format(Locale.ROOT, "%+.1f dB", it)
    } ?: "—"
}

/**
 * Formats a frequency value in Hz.
 */
private fun formatHz(value: Float): String {
    return String.format(Locale.ROOT, "%.1f Hz", value)
}

/**
 * Returns a dash when a nullable string is absent.
 */
private fun String?.orDash(): String {
    return this ?: "—"
}