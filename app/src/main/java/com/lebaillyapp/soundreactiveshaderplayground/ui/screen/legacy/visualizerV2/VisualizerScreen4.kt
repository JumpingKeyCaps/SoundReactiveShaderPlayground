package com.lebaillyapp.soundreactiveshaderplayground.ui.screen.legacy.visualizerV2

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.core.content.ContextCompat
import com.lebaillyapp.soundreactiveshaderplayground.audio.AudioCaptureMetrics
import com.lebaillyapp.soundreactiveshaderplayground.viewmodel.PlaybackViewModel
import java.util.Locale
import kotlin.math.*

private val Chassis = Color(0xFF0C0D0F)
private val Module = Color(0xFF15171B)
private val Well = Color(0xFF07080A)
private val Edge = Color(0xFF2A2E35)
private val Signal = Color(0xFF50E3CC)
private val Warn = Color(0xFFFFB547)
private val Clip = Color(0xFFFF5D5D)
val Ink = Color(0xFFECEEF1)
private val Dim = Color(0xFF8B929C)
private val Corner = RoundedCornerShape(4.dp)

/** Studio-rack workbench for playback and native audio inspection. */
@Composable
fun VisualizerScreen4(viewModel: PlaybackViewModel) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    // Not delegated on purpose: only the readers of these buffers get invalidated.
    val waveform = viewModel.waveform.collectAsState()
    val fft = viewModel.fft.collectAsState()

    var granted by rememberSaveable {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    val audioLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let(viewModel::load) }
    LaunchedEffect(granted) { viewModel.onAudioCapturePermissionChanged(granted) }

    var scopeExpanded by rememberSaveable { mutableStateOf(false) }
    var captureExpanded by rememberSaveable { mutableStateOf(true) }
    var rawExpanded by rememberSaveable { mutableStateOf(false) }
    var isSeeking by rememberSaveable { mutableStateOf(false) }
    var seekPosition by rememberSaveable { mutableFloatStateOf(0f) }
    val duration = max(state.durationMs.toFloat(), 1f)
    LaunchedEffect(state.positionMs, isSeeking) { if (!isSeeking) seekPosition = state.positionMs.toFloat() }

    val tilt = rememberTilt()
    Column(Modifier.fillMaxSize().brushed(tilt)) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(16.dp, 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Label("SRSP", Ink, 20, mono = true)
                Label("Sound reactive / audio engine", size = 10)
            }
            Led("Player", state.isPlaying)
            Spacer(Modifier.width(14.dp))
            Led("Capture", state.isVisualizerRunning)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Track strip
            val art = remember(state.artworkData) {
                state.artworkData?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
            }
            Row(Modifier.module(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(64.dp).clip(Corner).background(Well), contentAlignment = Alignment.Center) {
                    if (art != null) Image(art, "Album artwork", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    else Label("SRSP", Signal, mono = true)
                }
                Column(Modifier.padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Label(state.title, Ink, 16)
                    Label(state.artist ?: state.albumArtist ?: "Unknown artist", Signal, 12)
                    Label(state.album ?: "Unknown album")
                    val meta = listOfNotNull(
                        state.genre?.takeIf { it.isNotBlank() },
                        state.recordingYear?.toString(),
                        state.trackNumber?.let { n -> state.totalTrackCount?.let { "$n/$it" } ?: "Track $n" }
                    ).joinToString("   ")
                    if (meta.isNotBlank()) Label(meta, size = 10)
                }
            }
            Scope(waveform, scopeExpanded) { scopeExpanded = !scopeExpanded }
            Timeline(state.title, waveform, state.positionMs, state.durationMs)
            Capture(
                granted, state.isVisualizerRunning, captureExpanded, state.audioSessionId, state.captureSize,
                state.captureRateHz, state.captureMetrics, state.visualizerErrorMessage,
                onToggle = { captureExpanded = !captureExpanded },
                onRequest = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
            )
            Column(Modifier.module().animateContentSize()) {
                SectionHeader("Raw data inspector", "Native waveform / FFT buffers", rawExpanded) { rawExpanded = !rawExpanded }
                if (rawExpanded) {
                    HexDump("Waveform", waveform)
                    HexDump("FFT", fft)
                }
            }
            state.errorMessage?.let { Text(it, color = Clip, fontSize = 12.sp) }
            Spacer(Modifier.height(4.dp))
        }

        // Transport stays reachable whatever the scroll position.
        Column(Modifier.fillMaxWidth().plate().navigationBarsPadding().padding(16.dp, 8.dp)) {
            SeekBar(seekPosition, duration, state.hasMedia && state.durationMs > 0L,
                onChange = { seekPosition = it; isSeeking = true },
                onFinished = { viewModel.seekTo(seekPosition.toLong()); isSeeking = false })
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 10.dp).glass().padding(10.dp, 4.dp)) {
                    Label(formatTime(seekPosition.toLong()), Ink, 28, mono = true)
                    Label(formatTime(state.durationMs), size = 12, mono = true)
                }
                Key("Open audio", onClick = { audioLauncher.launch(arrayOf("audio/*")) })
                Spacer(Modifier.width(8.dp))
                Key(if (state.isPlaying) "Ⅱ  Pause" else "▶  Play", state.hasMedia, true, viewModel::togglePlayback)
            }
        }
    }
}

@Composable
private fun Scope(waveform: State<ByteArray?>, expanded: Boolean, onToggle: () -> Unit) {
    val live by remember(waveform) { derivedStateOf { waveform.value != null } }
    Box(Modifier.fillMaxWidth().animateContentSize().height(if (expanded) 340.dp else 180.dp).glass()) {
        Canvas(Modifier.fillMaxSize()) {
            for (i in 1..9) (size.width * i / 10f).let { drawLine(Edge.copy(alpha = .5f), Offset(it, 0f), Offset(it, size.height)) }
            for (i in 1..7) (size.height * i / 8f).let { drawLine(if (i == 4) Edge else Edge.copy(alpha = .5f), Offset(0f, it), Offset(size.width, it)) }
            val data = waveform.value ?: return@Canvas
            if (data.size < 2) return@Canvas
            val path = Path()
            data.forEachIndexed { i, sample ->
                val x = i.toFloat() / (data.size - 1) * size.width
                val y = size.height / 2f - ((sample.toInt() and 0xFF) - 128) / 128f * size.height * .34f
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, Signal.copy(alpha = .07f), style = Stroke(16.dp.toPx(), cap = StrokeCap.Round))
            drawPath(path, Signal.copy(alpha = .18f), style = Stroke(6.dp.toPx(), cap = StrokeCap.Round))
            drawPath(path, Signal, style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round))
        }
        Column(Modifier.padding(10.dp)) {
            Label("AGSL / input viewport", Ink)
            Label(if (live) "Live waveform input" else "Waiting for signal", if (live) Signal else Dim, 10)
        }
        Box(Modifier.align(Alignment.BottomEnd).padding(8.dp)) { Key(if (expanded) "Collapse" else "Expand", onClick = onToggle) }
    }
}

@Composable
private fun Timeline(trackKey: String, waveform: State<ByteArray?>, positionMs: Long, durationMs: Long) {
    val count = 512
    val wave = waveform.value
    val overview = remember(trackKey, durationMs) { mutableStateListOf<Float>().apply { repeat(count) { add(0f) } } }
    val sums = remember(trackKey, durationMs) { FloatArray(count) }
    val hits = remember(trackKey, durationMs) { IntArray(count) }
    var zoom by rememberSaveable(trackKey, durationMs) { mutableFloatStateOf(1f) }
    var sensitivity by rememberSaveable(trackKey, durationMs) { mutableFloatStateOf(2.5f) }
    var response by rememberSaveable(trackKey, durationMs) { mutableFloatStateOf(0.7f) }
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

    LaunchedEffect(wave, positionMs, durationMs) {
        if (wave != null && wave.isNotEmpty() && durationMs > 0L) {
            val i = (progress * (count - 1)).toInt().coerceIn(0, count - 1)
            var square = 0f
            wave.forEach { val c = ((it.toInt() and 0xFF) - 128) / 128f; square += c * c }
            sums[i] += sqrt(square / wave.size)
            hits[i]++
            overview[i] = (sums[i] / hits[i]).coerceIn(0f, 1f)
        }
    }

    val window = 1f / zoom.coerceIn(1f, 8f)
    val start = (progress - window * .72f).coerceIn(0f, 1f - window)

    // One bar per 3 dp column, averaging the captured buckets it covers: no overlap.
    fun DrawScope.bars(from: Float, span: Float) {
        val columns = max(1, (size.width / 3.dp.toPx()).toInt())
        val step = size.width / columns
        for (c in 0 until columns) {
            val a = ((from + span * c / columns) * count).toInt().coerceIn(0, count - 1)
            val b = ((from + span * (c + 1) / columns) * count).toInt().coerceIn(a + 1, count)
            var sum = 0f
            var n = 0
            for (i in a until b) if (overview[i] > 0f) { sum += overview[i]; n++ }
            if (n == 0) continue
            val h = (sum / n * sensitivity).pow(response).coerceIn(0f, 1f) * size.height * .9f
            drawRect(
                if (from + span * c / columns <= progress) Signal else Edge,
                Offset(c * step, (size.height - h) / 2f), Size(step * .65f, h)
            )
        }
        val x = ((progress - from) / span).coerceIn(0f, 1f) * size.width
        drawLine(Ink, Offset(x, 0f), Offset(x, size.height), 1.5.dp.toPx())
    }

    Column(Modifier.module(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row {
            Column(Modifier.weight(1f)) {
                Label("Track overview", Ink, 13)
                Label("Progressive amplitude history", size = 10)
            }
            Label("${(progress * 100).toInt()}%", Signal, 13, mono = true)
        }
        Canvas(Modifier.fillMaxWidth().height(32.dp).glass()) {
            bars(0f, 1f)
            // Shows which part of the track the zoomed lane displays.
            drawRect(Ink.copy(alpha = .1f), Offset(start * size.width, 0f), Size(window * size.width, size.height))
        }
        Canvas(Modifier.fillMaxWidth().height(96.dp).glass()) {
            drawLine(Edge, Offset(0f, center.y), Offset(size.width, center.y))
            bars(start, window)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Label(formatTime(positionMs), mono = true)
            Label(formatTime(durationMs), mono = true)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Knob("Zoom", zoom, 1f..8f, 14, 1f, "%.1fx") { zoom = it }
            Knob("Sensitivity", sensitivity, 1f..8f, 28, 2.5f, "%.1fx") { sensitivity = it }
            Knob("Response", response, 0.3f..2.5f, 24, 0.7f, "%.2f") { response = it }
        }
    }
}

/** Drag vertically to turn, double tap to reset. Same ranges and steps as the former sliders. */
@Composable
private fun Knob(name: String, value: Float, range: ClosedFloatingPointRange<Float>, steps: Int, default: Float, format: String, onChange: (Float) -> Unit) {
    val span = range.endInclusive - range.start
    val current by rememberUpdatedState(value)
    val change by rememberUpdatedState(onChange)
    val haptic = LocalHapticFeedback.current
    fun snap(f: Float) = range.start + (f.coerceIn(0f, 1f) * steps).roundToInt() * span / steps
    Column(
        Modifier.width(88.dp)
            .semantics {
                contentDescription = name
                progressBarRangeInfo = ProgressBarRangeInfo(value, range)
                setProgress { change(snap((it - range.start) / span)); true }
            }
            .pointerInput(Unit) { detectTapGestures(onDoubleTap = { change(default) }) }
            .pointerInput(Unit) {
                var raw = 0f
                detectVerticalDragGestures(onDragStart = { raw = (current - range.start) / span }) { event, dy ->
                    event.consume()
                    raw = (raw - dy / 160.dp.toPx()).coerceIn(0f, 1f)
                    val next = snap(raw)
                    if (next != current) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        change(next)
                    }
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(Modifier.size(68.dp)) { knobCap((value - range.start) / span, Signal) }
        Label(String.format(Locale.ROOT, format, value), Ink, 12, mono = true)
        Label(name, size = 10)
    }
}

@Composable
private fun Capture(
    granted: Boolean, running: Boolean, expanded: Boolean, sessionId: Int?, captureSize: Int, rateHz: Float?,
    metrics: AudioCaptureMetrics, error: String?, onToggle: () -> Unit, onRequest: () -> Unit
) {
    Column(Modifier.module().animateContentSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val status = when {
            !granted -> "Permission required"
            running -> "Visualizer connected"
            else -> "Waiting for playback"
        }
        SectionHeader("Native audio capture", status, expanded, onToggle)
        Meter("Peak", metrics.peakDb)
        Meter("RMS", metrics.rmsDb)
        Field("FFT", if (running) "Active" else "Idle")
        if (expanded) {
            if (!granted) Key("Enable audio capture", accent = true, onClick = onRequest)
            Field("Session", sessionId?.toString() ?: "—")
            Field("Capture size", if (captureSize > 0) "$captureSize bytes" else "—")
            Field("Capture rate", rateHz?.let(::formatHz) ?: "—")
            Field("Sample rate", metrics.samplingRateHz.takeIf { it > 0 }?.let { formatHz(it.toFloat()) } ?: "—")
            Field("Measurement", if (metrics.measurementAvailable) "Peak / RMS" else "Unavailable")
            error?.let { Text(it, color = Clip, fontSize = 12.sp) }
            Label("Source: android.media.audiofx.Visualizer", size = 10)
        }
    }
}

/** Segmented meter, -60 to 0 dB display scale. The printed value is the raw one. */
@Composable
private fun Meter(name: String, db: Float?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Label(name, modifier = Modifier.width(40.dp))
        Canvas(Modifier.weight(1f).height(10.dp)) {
            val lit = (((db ?: -60f) + 60f) / 60f).coerceIn(0f, 1f) * 40
            val step = size.width / 40
            for (i in 0 until 40) {
                val color = if (i >= 38) Clip else if (i >= 32) Warn else Signal
                drawRect(if (i < lit) color else color.copy(alpha = .12f), Offset(i * step, 0f), Size(step * .7f, size.height))
            }
        }
        Label(db?.let { String.format(Locale.ROOT, "%+.1f dB", it) } ?: "—", Ink, mono = true, modifier = Modifier.padding(start = 8.dp).width(64.dp))
    }
}

@Composable
private fun HexDump(name: String, buffer: State<ByteArray?>) {
    val data = buffer.value
    val rows = (0 until 24).map { data?.getOrNull(it)?.let { b -> String.format(Locale.ROOT, "%02X", b.toInt() and 0xFF) } ?: "--" }.chunked(8)
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Label("$name: first 24 bytes of ${data?.size ?: 0}", size = 10)
        Column(Modifier.fillMaxWidth().glass().padding(8.dp)) {
            rows.forEach { row -> Label(row.joinToString("  "), Signal, 12, mono = true) }
        }
    }
}

@Composable
private fun SeekBar(value: Float, duration: Float, enabled: Boolean, onChange: (Float) -> Unit, onFinished: () -> Unit) {
    Canvas(
        Modifier.fillMaxWidth().height(28.dp)
            .pointerInput(enabled, duration) {
                if (enabled) detectTapGestures { onChange(positionFromOffset(it.x, size.width.toFloat(), duration)); onFinished() }
            }
            .pointerInput(enabled, duration) {
                if (enabled) detectDragGestures(
                    onDragStart = { onChange(positionFromOffset(it.x, size.width.toFloat(), duration)) },
                    onDragEnd = onFinished, onDragCancel = onFinished
                ) { event, _ -> event.consume(); onChange(positionFromOffset(event.position.x, size.width.toFloat(), duration)) }
            }
    ) {
        val x = value.coerceIn(0f, duration) / duration * size.width
        val color = if (enabled) Signal else Dim
        drawLine(Edge, Offset(0f, center.y), Offset(size.width, center.y), 4.dp.toPx())
        drawLine(color, Offset(0f, center.y), Offset(x, center.y), 4.dp.toPx())
        drawRect(Ink, Offset(x - 3.dp.toPx(), center.y - 9.dp.toPx()), Size(6.dp.toPx(), 18.dp.toPx()))
    }
}

private fun positionFromOffset(x: Float, width: Float, duration: Float): Float =
    if (width <= 0f) 0f else (x / width).coerceIn(0f, 1f) * duration

private fun Modifier.module() = fillMaxWidth().plate().padding(14.dp)

@Composable
private fun Label(text: String, color: Color = Dim, size: Int = 11, mono: Boolean = false, modifier: Modifier = Modifier) {
    Text(
        text, modifier, color = color, fontSize = size.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
        style = if (mono && color != Dim) TextStyle(shadow = Shadow(color.copy(alpha = .6f), blurRadius = 14f)) else TextStyle.Default,
        fontFamily = if (mono) FontFamily.Monospace else FontFamily.SansSerif,
        fontWeight = if (size >= 13) FontWeight.SemiBold else FontWeight.Normal
    )
}

@Composable
private fun Led(name: String, on: Boolean) {
    Canvas(Modifier.size(9.dp)) {
        if (on) drawCircle(Brush.radialGradient(listOf(Signal.copy(alpha = .7f), Color.Transparent), radius = size.width * 1.4f), size.width * 1.4f)
        drawCircle(if (on) Signal else Edge, size.width * .4f)
        drawCircle(Color.White.copy(alpha = .6f), size.width * .1f, center - Offset(1.5f, 1.5f))
    }
    Spacer(Modifier.width(5.dp))
    Label(name, if (on) Ink else Dim)
}

@Composable
private fun Key(text: String, enabled: Boolean = true, accent: Boolean = false, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(10.dp)
    val face = if (accent && enabled) listOf(Color(0xFF8CF5E4), Color(0xFF2FB8A4)) else listOf(Color(0xFF3A3F48), Color(0xFF1B1E23))
    Box(
        Modifier.height(52.dp).clip(shape).background(Color.Black)
            .padding(top = if (pressed) 3.dp else 0.dp, bottom = if (pressed) 1.dp else 4.dp)
            .clip(shape).background(Brush.verticalGradient(face))
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = .45f), Color.Transparent)), shape)
            .clickable(source, indication = null, enabled = enabled) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) { Label(text, if (!enabled) Dim else if (accent) Chassis else Ink, 13) }
}

@Composable
private fun SectionHeader(title: String, subtitle: String, expanded: Boolean, onToggle: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onToggle), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Label(title, Ink, 13)
            Label(subtitle, size = 10)
        }
        Label(if (expanded) "−" else "+", Signal, 22)
    }
}

@Composable
private fun Field(name: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Label(name, modifier = Modifier.weight(1f))
        Label(value, Ink, mono = true)
    }
}

private fun formatTime(milliseconds: Long): String {
    val seconds = milliseconds / 1000L
    return String.format(Locale.ROOT, "%d:%02d", seconds / 60L, seconds % 60L)
}

private fun formatHz(value: Float): String = String.format(Locale.ROOT, "%.1f Hz", value)