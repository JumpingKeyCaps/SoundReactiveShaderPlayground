package com.lebaillyapp.soundreactiveshaderplayground.ui.screen

import android.Manifest
import android.annotation.SuppressLint
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.ColumnScope
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.lebaillyapp.soundreactiveshaderplayground.viewmodel.PlaybackViewModel
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.runtime.mutableIntStateOf
import com.lebaillyapp.soundreactiveshaderplayground.audio.AudioAnalysis
import kotlin.math.atan2



private fun Modifier.recessedWell(palette: ThemePalette, radiusDp: Float = 9f): Modifier =
    clip(RoundedCornerShape(radiusDp.dp)).drawWithCache {
        val shade = Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.68f), Color.Transparent), endY = 14.dp.toPx())
        val glare = Brush.linearGradient(0f to Color.White.copy(alpha = 0.12f), 0.42f to Color.White.copy(alpha = 0.02f), 0.43f to Color.Transparent)
        val rim = Brush.verticalGradient(listOf(Color.Black, palette.primary.copy(alpha = 0.35f)))
        onDrawWithContent {
            drawRect(palette.well)
            drawContent()
            drawRect(shade)
            drawRect(glare)
            drawRoundRect(rim, cornerRadius = CornerRadius(radiusDp.dp.toPx()), style = Stroke(1.6.dp.toPx()))
        }
    }


//todo - Screen composition !
@Composable
fun VScreenHOpti(viewModel: PlaybackViewModel) {
    val context = LocalContext.current
    val state by viewModel.uiState.throttled(100L)
    val slow = viewModel.audioAnalysis.throttled(100L)
    val slowWave = viewModel.waveform.throttled(150L)
    val slowFft = viewModel.fft.throttled(150L)
    // Never read in composition here: visuals read them in draw scope.
    val wave = viewModel.waveform.collectAsState()
    val fft = viewModel.fft.collectAsState()
    val analysis = viewModel.audioAnalysis.collectAsState()

    var granted by rememberSaveable { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(viewModel::load) }
    LaunchedEffect(granted) { viewModel.onAudioCapturePermissionChanged(granted) }
    val askPermission = { permission.launch(Manifest.permission.RECORD_AUDIO) }
    var asked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.isPlaying) {
        if (state.isPlaying && !granted && !asked) { asked = true; askPermission() }
    }

    var theme by rememberSaveable { mutableStateOf(WorkbenchTheme.DONUT_AUBERGINE) }
    val p = paletteFor(theme)
    val resolution = rememberSaveable { mutableFloatStateOf(18f) }
    val relief = rememberSaveable { mutableFloatStateOf(1.5f) }
    val detail = rememberSaveable { mutableFloatStateOf(1f) }
    var gain by rememberSaveable { mutableFloatStateOf(100f) }
    var zoom by rememberSaveable { mutableFloatStateOf(1.0f) }
    var sens by rememberSaveable { mutableFloatStateOf(1.8f) }
    var response by rememberSaveable { mutableFloatStateOf(3.88f) }

    var seek by remember { mutableStateOf<Float?>(null) }
    val progress = seek ?: if (state.durationMs > 0) (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f

    // Track overview: one accumulation per captured buffer.
    val overview = remember(state.title, state.durationMs) { FloatArray(512) }
    val version = remember { mutableIntStateOf(0) }
    val position by rememberUpdatedState(state.positionMs)
    LaunchedEffect(overview) {
        val hits = IntArray(512)
        viewModel.waveform.collect { data ->
            if (data == null || data.isEmpty() || state.durationMs <= 0) return@collect
            var sq = 0f
            for (s in data) { val c = ((s.toInt() and 0xFF) - 128) / 128f; sq += c * c }
            val i = (position.toFloat() / state.durationMs * 511).toInt().coerceIn(0, 511)
            hits[i]++
            overview[i] += (sqrt(sq / data.size) - overview[i]) / hits[i]
            version.intValue++
        }
    }
    fun level(i: Int) = (overview[i] * sens).pow(response).coerceIn(0f, 1f)

    val peakHold = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(state.isPlaying) {
        if (!state.isPlaying) return@LaunchedEffect
        var last = 0L
        var hold = 0f
        while (true) withFrameNanos { now ->
            val peak = analysis.value.peak
            if (peak >= peakHold.floatValue) { peakHold.floatValue = peak; hold = 0.7f }
            else if (hold > 0f) hold -= (now - last) / 1e9f
            else if (last != 0L && peakHold.floatValue > 0f) peakHold.floatValue = max(peak, peakHold.floatValue - (now - last) / 1.2e9f)
            last = now
        }
    }


    Column(Modifier.fillMaxSize().crt().background(Color(0xFF050706)).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            T("sam@srsp:~$ analyze --live", p.primary, Modifier.weight(1f))
            T(if (state.isPlaying) "[PLAY]" else "[STOP]", if (state.isPlaying) p.primary else p.inkMuted)
            T(if (state.isVisualizerRunning) "[CAP]" else "[---]", if (state.isVisualizerRunning) p.secondary else p.inkMuted)
            T("[skin:${theme.tag}]", p.warn, Modifier.clickable { theme = WorkbenchTheme.entries[(theme.ordinal + 1) % WorkbenchTheme.entries.size] }.padding(6.dp))
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            state.errorMessage?.let { T("ERR: $it", p.error) }

            Pane("track", p) {
                val art = remember(state.artworkData) { state.artworkData?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
                Row {
                    Box(Modifier.size(46.dp).border(1.dp, p.border), contentAlignment = Alignment.Center) {
                        if (art != null) Image(art, "Album artwork", Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else T("n/a", p.inkMuted)
                    }
                    Column(Modifier.padding(start = 8.dp)) {
                        T(state.title, p.ink, Modifier.basicMarquee())
                        T("├─ ${state.artist ?: state.albumArtist ?: "Unknown artist"} / ${state.album ?: "Unknown album"}", p.primary)
                        T("└─ ${state.genre ?: "—"} · ${state.recordingYear ?: "—"} · trk ${state.trackNumber ?: "—"}/${state.totalTrackCount ?: "—"}", p.inkMuted)
                    }
                }
            }



            Pane("orb: timeline + terrain", p) {
                Box {
                    // THE ORB: full-track radial timeline (drag to seek) around the terrain.
                    val onSeek by rememberUpdatedState { f: Float -> seek = f }
                    val onSeekDone by rememberUpdatedState { seek?.let { viewModel.seekTo((it * state.durationMs).toLong()) }; seek = null }
                    Box(Modifier.height(270.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Box(
                            Modifier.fillMaxSize().padding(horizontal = 6.dp).pointerInput(state.hasMedia) {
                                if (!state.hasMedia) return@pointerInput
                                awaitEachGesture {
                                    val down = awaitFirstDown(pass = PointerEventPass.Initial)
                                    val c = Offset(size.width / 2f, size.height / 2f)
                                    val r = minOf(size.width, size.height) / 2f
                                    if ((down.position - c).getDistance() !in r * 0.78f..r * 1.08f) return@awaitEachGesture
                                    fun at(o: Offset) = (atan2(o.y - c.y, o.x - c.x) / (2f * PI.toFloat()) + 1.25f) % 1f
                                    down.consume(); onSeek(at(down.position))
                                    while (true) {
                                        val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                                        if (!change.pressed) break
                                        change.consume(); onSeek(at(change.position))
                                    }
                                    onSeekDone()
                                }
                            },
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(Modifier.graphicsLayer().fillMaxSize()) {
                                version.intValue
                                val r = size.minDimension / 2f
                                fun polar(f: Float, d: Float) = center + Offset(cos((f - 0.25f) * 2f * PI.toFloat()), sin((f - 0.25f) * 2f * PI.toFloat())) * d
                                for (i in 0 until 180) {
                                    val f = i / 180f
                                    val v = level((f * 511).toInt())
                                    val color = if (f <= progress) lerp(p.primary, p.secondary, f) else p.border
                                    drawLine(color, polar(f, r * 0.86f), polar(f, r * (0.885f + 0.105f * v)), 2.dp.toPx(), StrokeCap.Round)
                                }
                                drawCircle(p.ink, 6.dp.toPx(), polar(progress, r * 0.86f))
                                drawCircle(p.secondary.copy(alpha = 0.3f), 13.dp.toPx(), polar(progress, r * 0.86f))
                                val a = analysis.value
                                listOf(a.low to p.primary, a.mid to p.secondary, a.high to p.ink).forEachIndexed { i, (v, color) ->
                                    val d = r * (0.82f - i * 0.035f)
                                    val box = Size(d * 2, d * 2)
                                    val at = center - Offset(d, d)
                                    val stroke = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
                                    drawArc(p.border.copy(alpha = 0.3f), 135f, 270f, false, at, box, style = stroke)
                                    drawArc(color.copy(alpha = 0.2f), 135f, 270f * v, false, at, box, style = Stroke(9.dp.toPx(), cap = StrokeCap.Round))
                                    drawArc(color, 135f, 270f * v, false, at, box, style = stroke)
                                }
                            }
                            Box(Modifier.fillMaxSize(0.82f), contentAlignment = Alignment.Center) {
                                TerrainLens(state.title, state.isPlaying, state.positionMs, state.durationMs, analysis, resolution, relief, detail, p)
                            }
                        }
                    }
                    Isolate {
                        val a = slow.value
                        T(String.format(Locale.ROOT, "LO %3.0f\nMI %3.0f\nHI %3.0f", a.low * 100, a.mid * 100, a.high * 100), p.primary, Modifier.align(Alignment.TopStart))
                    }
                    val m = state.captureMetrics
                    T("PK ${db(m.peakDb)}\nRMS ${db(m.rmsDb)}", p.secondary, Modifier.align(Alignment.TopEnd))
                    T("${formatTime((progress * state.durationMs).toLong())}\n/${formatTime(state.durationMs)}", p.ink, Modifier.align(Alignment.BottomStart))
                    T("${(progress * 100).toInt()}%", p.warn, Modifier.align(Alignment.BottomEnd))
                }
            }

            Pane("analyzer · 48 log bands", p) { Analyzer(viewModel, analysis, p) }

            Pane("polar fft │ phase portrait", p) { PolarAndPhase(wave, fft, p) }

            Pane("hexdump", p) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) { Isolate { HexWell("WAVEFORM", slowWave.value, p) } }
                    Box(Modifier.weight(1f)) { Isolate { HexWell("FFT", slowFft.value, p) } }
                }
            }

            Pane("spectrogram · fft · log bins", p) { Spectrogram(viewModel, p) }

            Pane("track map · low/mid/high · tap = seek", p) { TrackMap(viewModel, state.title, state.durationMs, state.positionMs, progress, p) }

            Pane("ridges · fft history", p) { Ridges(viewModel, p) }

            Pane("history", p) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    History("LOW", analysis, { it.low }, p.primary, Modifier.weight(1f))
                    History("MID", analysis, { it.mid }, p.secondary, Modifier.weight(1f))
                    History("HIGH", analysis, { it.high }, p.ink, Modifier.weight(1f))
                }
            }

            Pane("tonal balance", p) { TonalTriangle(viewModel, slow, state.title, state.durationMs, state.positionMs, p) }

            Pane("spectrum + dynamics", p) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Isolate {
                            val a = slow.value
                            T("low  ${bar(a.low)}", p.primary)
                            T("mid  ${bar(a.mid)}", p.secondary)
                            T("high ${bar(a.high)}", p.ink)
                            T("vu   ${bar(a.amplitude)}", p.warn)
                        }
                        Isolate { T("hold ${bar(peakHold.floatValue)}", p.error) }
                        Isolate {
                            val a = slow.value
                            T((if (a.transient > 0.5f) "● TRANSIENT " else "○ transient ") + String.format(Locale.ROOT, "%.2f", a.transient), if (a.transient > 0.5f) p.warn else p.inkMuted)
                            T("fs ${if (a.samplingRateHz > 0) formatHz(a.samplingRateHz.toFloat()) else "—"}", p.inkMuted)
                        }
                    }
                    val clock = remember { mutableFloatStateOf(0f) }
                    LaunchedEffect(Unit) { while (true) { withFrameNanos { clock.floatValue = (it % 62_831_853_000L) / 1e9f }; delay(24L) } }
                    Canvas(Modifier.graphicsLayer().size(92.dp).border(1.dp, p.border)) {
                        val a = analysis.value
                        val t = clock.floatValue
                        listOf(Triple(a.low, p.primary, 0.30f), Triple(a.mid, p.secondary, 0.20f), Triple(a.high, p.ink, 0.11f)).forEachIndexed { n, (v, color, base) ->
                            val half = size.minDimension * base * (1f + v * 0.35f)
                            val ry = t * (1f + n) * if (n == 1) -1f else 1f
                            val rx = t * 0.4f * (n + 1)
                            val pts = Array(8) { i ->
                                val x = if (i and 1 == 0) -half else half
                                val y = if (i and 2 == 0) -half else half
                                val z = if (i and 4 == 0) -half else half
                                val zz = y * sin(rx) + z * cos(rx)
                                center + Offset(x * cos(ry) + zz * sin(ry), y * cos(rx) - z * sin(rx))
                            }
                            for (i in 0 until 8) for (bit in intArrayOf(1, 2, 4)) if (i and bit == 0) drawLine(color, pts[i], pts[i or bit], 1.4.dp.toPx())
                        }
                    }
                }
            }

            Pane("scope + zoom", p) {
                val path = remember { Path() }
                Canvas(Modifier.graphicsLayer().fillMaxWidth().height(72.dp).border(1.dp, p.border)) {
                    drawLine(p.border, Offset(0f, center.y), Offset(size.width, center.y))
                    val data = wave.value ?: return@Canvas
                    path.reset()
                    data.forEachIndexed { i, s ->
                        val x = i * size.width / (data.size - 1).coerceAtLeast(1)
                        val y = center.y - ((s.toInt() and 0xFF) - 128) / 128f * size.height * 0.4f
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(path, p.primary.copy(alpha = 0.18f), style = Stroke(8.dp.toPx()))
                    drawPath(path, p.primary, style = Stroke(1.6.dp.toPx()))
                }
                // Zoomed lane following the playhead.
                Canvas(Modifier.graphicsLayer().fillMaxWidth().height(40.dp).border(1.dp, p.border)) {
                    version.intValue
                    val span = 1f / zoom
                    val from = (progress - span * 0.72f).coerceIn(0f, max(0f, 1f - span))
                    for (i in 0 until 100) {
                        val f = from + span * i / 100f
                        if (f > 1f) break
                        val h = level((f * 511).toInt()) * size.height * 0.9f
                        drawRect(if (f <= progress) p.secondary else p.border, Offset(i * size.width / 100f, (size.height - h) / 2f), Size(size.width / 150f, h))
                    }
                }
            }

            Pane("signal stats", p) { Isolate { SignalStats(wave, p) } }

            Pane("capture", p) {
                val m = state.captureMetrics
                SpecRow("state", if (!granted) "NOPERM" else if (state.isVisualizerRunning) "ACTIVE" else "IDLE", p)
                SpecRow("session", state.audioSessionId?.toString() ?: "—", p)
                SpecRow("size", "${state.captureSize} B", p)
                SpecRow("rate", state.captureRateHz?.let(::formatHz) ?: "—", p)
                SpecRow("sample", if (m.samplingRateHz > 0) formatHz(m.samplingRateHz.toFloat()) else "—", p)
                SpecRow("measure", if (m.measurementAvailable) "OK" else "N/A", p)
                SpecRow("fft", if (state.isVisualizerRunning) "ACTIVE" else "IDLE", p)
                state.visualizerErrorMessage?.let { T(it, p.error) }
                if (!granted) T("[ enable capture ]", p.warn, Modifier.clickable { askPermission() }.padding(vertical = 10.dp))
                T("audiofx.Visualizer", p.inkMuted)
            }

            Pane("config (drag ←→)", p) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f)) {
                        Param("grid", resolution.floatValue, 17f..81f, "%.0f", p) { resolution.floatValue = it }
                        Param("relief", relief.floatValue, 0.5f..2.5f, "%.1f", p) { relief.floatValue = it }
                        Param("detail", detail.floatValue, 0.2f..2f, "%.1f", p) { detail.floatValue = it }
                        Param("gain", gain, 0f..100f, "%.0f", p) { gain = it }
                    }
                    Column(Modifier.weight(1f)) {
                        Param("zoom", zoom, 0.5f..6f, "%.1f", p) { zoom = it }
                        Param("sens", sens, 0.5f..5f, "%.1f", p) { sens = it }
                        Param("resp", response, 0.3f..10f, "%.1f", p) { response = it }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Cmd("⏏  OPEN", p.secondary, Modifier.weight(1f)) { picker.launch(arrayOf("audio/*")) }
            Cmd(if (state.isPlaying) "❚❚  PAUSE" else "▶  PLAY", if (state.hasMedia) p.primary else p.inkMuted, Modifier.weight(1f)) { if (state.hasMedia) viewModel.togglePlayback() }
        }
    }
}





//todo - component elements.
@Composable
private fun T(text: String, color: Color, modifier: Modifier = Modifier) {
    Text(text, modifier, color = color, fontSize = 10.sp, lineHeight = 13.sp, fontFamily = FontFamily.Monospace, maxLines = 3, softWrap = false)
}

/** Waterfall built from the raw FFT: newest column on the right, log-spaced bins. */
@Composable
private fun Spectrogram(viewModel: PlaybackViewModel, p: ThemePalette) {
    val columns = 160
    val rows = 64
    val bitmap = remember { android.graphics.Bitmap.createBitmap(columns, rows, android.graphics.Bitmap.Config.ARGB_8888) }
    val image = remember { bitmap.asImageBitmap() }
    val head = remember { mutableIntStateOf(0) }
    LaunchedEffect(p) {
        val ramp = IntArray(256) {
            val t = it / 255f
            (if (t < 0.45f) lerp(Color.Black, p.primary, t / 0.45f) else if (t < 0.8f) lerp(p.primary, p.warn, (t - 0.45f) / 0.35f) else lerp(p.warn, Color.White, (t - 0.8f) * 5f)).toArgb()
        }
        val column = IntArray(rows)
        viewModel.fft.collect { fft ->
            if (fft == null || fft.size < 8) return@collect
            val bins = fft.size / 2
            for (y in 0 until rows) {
                val from = bins.toFloat().pow(y / rows.toFloat()).toInt().coerceIn(1, bins - 1)
                val to = bins.toFloat().pow((y + 1) / rows.toFloat()).toInt().coerceIn(from + 1, bins)
                var top = 0f
                for (k in from until to) {
                    val re = fft[2 * k].toFloat()
                    val im = fft[2 * k + 1].toFloat()
                    top = max(top, sqrt(re * re + im * im))
                }
                // Display curve only: log compression of the raw magnitude.
                column[rows - 1 - y] = ramp[(kotlin.math.ln(1f + top) / kotlin.math.ln(129f) * 255).toInt().coerceIn(0, 255)]
            }
            bitmap.setPixels(column, 0, 1, head.intValue % columns, 0, 1, rows)
            head.intValue++
        }
    }
    Canvas(Modifier.graphicsLayer().fillMaxWidth().height(96.dp).background(Color.Black)) {
        val split = head.intValue % columns
        val step = size.width / columns
        fun part(src: Int, count: Int, x: Float) {
            if (count > 0) drawImage(
                image, srcOffset = IntOffset(src, 0), srcSize = IntSize(count, rows),
                dstOffset = IntOffset(x.toInt(), 0), dstSize = IntSize((count * step).toInt() + 1, size.height.toInt()),
                filterQuality = FilterQuality.None
            )
        }
        part(split, columns - split, 0f)
        part(0, split, (columns - split) * step)
    }
}

/** btop-like dotted history of one analyzer value. */
@Composable
private fun History(name: String, analysis: State<AudioAnalysis>, pick: (AudioAnalysis) -> Float, color: Color, modifier: Modifier) {
    val values = remember { FloatArray(48) }
    val head = remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        snapshotFlow { analysis.value }.collect {
            values[head.intValue % values.size] = pick(it)
            head.intValue++
        }
    }
    Column(modifier) {
        Isolate { T("$name ${String.format(Locale.ROOT, "%3.0f", pick(analysis.value) * 100)}%", color) }
        Canvas(Modifier.graphicsLayer().fillMaxWidth().height(34.dp)) {
            val start = head.intValue
            val w = size.width / values.size
            val h = size.height / 9
            for (i in values.indices) {
                val lit = (values[(start + i) % values.size] * 9).roundToInt().coerceIn(0, 9)
                for (d in 0 until max(1, lit)) drawRect(
                    color.copy(alpha = if (lit == 0) 0.15f else 0.35f + 0.65f * (d + 1) / lit),
                    Offset(i * w, size.height - (d + 1) * h), Size(w * 0.6f, h * 0.6f)
                )
            }
        }
    }
}

/** Static CRT veil: a tiled 1x4 scanline bitmap plus a vignette, two draw calls. */
private fun Modifier.crt(): Modifier = drawWithCache {
    val line = android.graphics.Bitmap.createBitmap(1, 4, android.graphics.Bitmap.Config.ARGB_8888)
    line.setPixel(0, 0, 0x29000000)
    val scan = ShaderBrush(ImageShader(line.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
    val vignette = Brush.radialGradient(0.6f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.55f), radius = size.maxDimension * 0.65f)
    onDrawWithContent {
        drawContent()
        drawRect(scan)
        drawRect(vignette)
    }
}

/** Keeps the latest value, published at most once per [periodMs]. */
// The direct .value read only seeds the initial state; updates come from collect.
@SuppressLint("StateFlowValueCalledInComposition")
@Composable
private fun <T> StateFlow<T>.throttled(periodMs: Long): State<T> = produceState(this.value, this) {
    this@throttled.collect { value = it; delay(periodMs) }
}

/** Accepts a rate expressed in Hz or in mHz (Android's native unit). */
private fun toHz(rate: Int) = if (rate > 1_000_000) rate / 1000f else rate.toFloat()

/** Whole-track map: height = amplitude, colour = low (red) / mid (green) / high (blue). Tap to seek. */
@Composable
private fun TrackMap(viewModel: PlaybackViewModel, title: String, durationMs: Long, positionMs: Long, progress: Float, p: ThemePalette) {
    val n = 160
    val data = remember(title, durationMs) { Array(5) { FloatArray(n) } } // low, mid, high, amplitude, transient
    val version = remember { mutableIntStateOf(0) }
    val position by rememberUpdatedState(positionMs)
    LaunchedEffect(data) {
        viewModel.audioAnalysis.collect { a ->
            if (durationMs <= 0 || a.amplitude <= 0f) return@collect
            val i = (position.toFloat() / durationMs * (n - 1)).toInt().coerceIn(0, n - 1)
            data[0][i] = a.low; data[1][i] = a.mid; data[2][i] = a.high
            data[3][i] = a.amplitude
            data[4][i] = max(data[4][i], a.transient)
            version.intValue++
        }
    }
    Canvas(
        Modifier.graphicsLayer().fillMaxWidth().height(64.dp).background(Color.Black).pointerInput(durationMs) {
            detectTapGestures { if (durationMs > 0) viewModel.seekTo((it.x / size.width * durationMs).toLong()) }
        }
    ) {
        version.intValue
        val w = size.width / n
        for (i in 0 until n) {
            val top = maxOf(data[0][i], data[1][i], data[2][i])
            if (top <= 0f) continue
            val h = data[3][i].coerceIn(0.04f, 1f) * size.height * 0.85f
            drawRect(Color(data[0][i] / top, data[1][i] / top, data[2][i] / top), Offset(i * w, size.height - h), Size(w * 0.8f, h))
            if (data[4][i] > 0.5f) drawRect(p.warn, Offset(i * w, 0f), Size(w * 0.8f, 4.dp.toPx()))
        }
        drawLine(Color.White, Offset(progress * size.width, 0f), Offset(progress * size.width, size.height), 2.dp.toPx())
    }
}

/** 48 log bands with falling peak caps, plus dominant frequency and spectral centroid. */
@Composable
private fun Analyzer(viewModel: PlaybackViewModel, analysis: State<AudioAnalysis>, p: ThemePalette) {
    val bands = 48
    val level = remember { FloatArray(bands) }
    val caps = remember { FloatArray(bands) }
    val version = remember { mutableIntStateOf(0) }
    var readout by remember { mutableStateOf("dom —   centroid —") }
    LaunchedEffect(Unit) {
        viewModel.fft.collect { fft ->
            if (fft == null || fft.size < 8) return@collect
            val bins = fft.size / 2
            for (b in 0 until bands) {
                val from = bins.toFloat().pow(b / bands.toFloat()).toInt().coerceIn(1, bins - 1)
                val to = bins.toFloat().pow((b + 1) / bands.toFloat()).toInt().coerceIn(from + 1, bins)
                var top = 0f
                for (k in from until to) top = max(top, magnitude(fft, k))
                level[b] = compress(top)
                caps[b] = max(level[b], caps[b] - 0.025f)
            }
            var sum = 0f; var weighted = 0f; var best = 1
            for (k in 1 until bins) {
                val m = magnitude(fft, k)
                sum += m; weighted += m * k
                if (m > magnitude(fft, best)) best = k
            }
            val step = toHz(analysis.value.samplingRateHz) / fft.size
            readout = if (sum > 0f && step > 0f) String.format(Locale.ROOT, "dom %.0f Hz   centroid %.0f Hz   Δf %.0f Hz", best * step, weighted / sum * step, step) else "dom —   centroid —"
            version.intValue++
        }
    }
    val barBrush = remember(p) { Brush.verticalGradient(listOf(p.error, p.warn, p.primary), startY = 0f, endY = 1f) }
    Canvas(Modifier.graphicsLayer().fillMaxWidth().height(80.dp).background(Color.Black)) {
        version.intValue
        val w = size.width / bands
        for (b in 0 until bands) {
            val h = level[b] * size.height
            withTransform({ translate(b * w, size.height - h); scale(1f, h, Offset.Zero) }) { drawRect(barBrush, Offset.Zero, Size(w * 0.7f, 1f)) }
            drawRect(p.ink, Offset(b * w, size.height - caps[b] * (size.height - 3f) - 3f), Size(w * 0.7f, 3f))
        }
    }
    Isolate { T(readout, p.ink) }
}

/** Left: circular spectrum. Right: phase portrait, sample n against sample n+8. */
@Composable
private fun PolarAndPhase(wave: State<ByteArray?>, fft: State<ByteArray?>, p: ThemePalette) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(Modifier.graphicsLayer().weight(1f).height(150.dp).background(Color.Black)) {
            val data = fft.value ?: return@Canvas
            val bins = data.size / 2
            if (bins < 8) return@Canvas
            val r = size.minDimension / 2f
            for (i in 0 until 96) {
                val k = bins.toFloat().pow(i / 96f).toInt().coerceIn(1, bins - 1)
                val v = compress(magnitude(data, k))
                val angle = i / 96f * 2f * PI.toFloat() - PI.toFloat() / 2f
                val dir = Offset(cos(angle), sin(angle))
                drawLine(lerp(p.primary, p.warn, v), center + dir * (r * 0.3f), center + dir * (r * (0.32f + 0.66f * v)), 2.dp.toPx(), StrokeCap.Round)
            }
            drawCircle(p.border, r * 0.28f, style = Stroke(1f))
        }
        Canvas(Modifier.graphicsLayer().weight(1f).height(150.dp).background(Color.Black)) {
            val r = size.minDimension * 0.48f
            drawLine(p.border, center - Offset(r, 0f), center + Offset(r, 0f))
            drawLine(p.border, center - Offset(0f, r), center + Offset(0f, r))
            val data = wave.value ?: return@Canvas
            fun v(i: Int) = ((data[i].toInt() and 0xFF) - 128) / 128f
            var last = Offset.Unspecified
            for (i in 0 until data.size - 8 step 2) {
                val point = center + Offset(v(i), -v(i + 8)) * r
                if (i > 0) drawLine(p.secondary.copy(alpha = 0.45f), last, point, 1.dp.toPx())
                last = point
            }
        }
    }
}

/** Stacked spectra receding in depth: newest at the front, hiding the older ones. */
@Composable
private fun Ridges(viewModel: PlaybackViewModel, p: ThemePalette) {
    val lines = 30
    val points = 64
    val history = remember { Array(lines) { FloatArray(points) } }
    val head = remember { mutableIntStateOf(0) }
    val path = remember { Path() }
    LaunchedEffect(Unit) {
        var skip = false
        viewModel.fft.collect { fft ->
            skip = !skip
            if (skip || fft == null || fft.size < 8) return@collect
            val bins = fft.size / 2
            val row = history[head.intValue % lines]
            for (i in 0 until points) {
                val from = bins.toFloat().pow(i / points.toFloat()).toInt().coerceIn(1, bins - 1)
                val to = bins.toFloat().pow((i + 1) / points.toFloat()).toInt().coerceIn(from + 1, bins)
                var top = 0f
                for (k in from until to) top = max(top, magnitude(fft, k))
                row[i] = compress(top)
            }
            head.intValue++
        }
    }
    Canvas(Modifier.graphicsLayer().fillMaxWidth().height(200.dp).background(Color.Black)) {
        val start = head.intValue
        for (n in 0 until lines) {
            val row = history[(start + n) % lines]
            val near = n / (lines - 1f)
            val width = size.width * (0.6f + 0.4f * near)
            val left = (size.width - width) / 2f
            val base = size.height * (0.28f + 0.70f * near)
            path.reset()
            path.moveTo(left, base)
            for (i in 0 until points) path.lineTo(left + width * i / (points - 1), base - row[i] * size.height * 0.26f * (0.5f + 0.5f * near))
            path.lineTo(left + width, base)
            drawPath(path, Color.Black)
            drawPath(path, lerp(p.secondary, p.primary, near).copy(alpha = 0.25f + 0.75f * near), style = Stroke(1.2.dp.toPx()))
        }
    }
}

/** Tonal balance: a dot and its trail between the LOW, MID and HIGH corners. */
@Composable
private fun TonalTriangle(
    viewModel: PlaybackViewModel, analysis: State<AudioAnalysis>, title: String, durationMs: Long, positionMs: Long, p: ThemePalette
) {
    // One slot per slice of the track: the whole journey, in time order, whatever the seeks.
    val slots = 600
    val path = remember(title, durationMs) { Array(slots) { Offset.Unspecified } }
    var live by remember(title, durationMs) { mutableStateOf(Offset.Unspecified) }
    val version = remember { mutableIntStateOf(0) }
    val position by rememberUpdatedState(positionMs)
    LaunchedEffect(path) {
        var lastSlot = -1
        viewModel.audioAnalysis.collect { a ->
            val sum = a.low + a.mid + a.high
            if (durationMs <= 0 || sum <= 0.001f) return@collect
            // Barycentric position inside a unit triangle.
            val point = Offset((a.mid * 0.5f + a.high) / sum, 1f - a.mid / sum)
            val slot = (position.toFloat() / durationMs * (slots - 1)).toInt().coerceIn(0, slots - 1)
            path[slot] = if (path[slot] == Offset.Unspecified) point else (path[slot] + point) / 2f
            live = point
            if (slot != lastSlot) { lastSlot = slot; version.intValue++ }
        }
    }
    Box {
        Canvas(Modifier.graphicsLayer().fillMaxWidth().height(220.dp).background(Color.Black)) {
            version.intValue
            val h = size.height - 16.dp.toPx()
            val w = minOf(size.width, h * 1.155f)
            val origin = Offset((size.width - w) / 2f, 8.dp.toPx())
            fun at(u: Offset) = origin + Offset(u.x * w, u.y * h)
            val corners = listOf(at(Offset(0f, 1f)), at(Offset(0.5f, 0f)), at(Offset(1f, 1f)))
            for (i in 0..2) {
                drawLine(p.border, corners[i], corners[(i + 1) % 3], 1.dp.toPx())
                drawLine(p.border.copy(alpha = 0.3f), corners[i], at(Offset(0.5f, 0.667f)))
            }
            var last = Offset.Unspecified
            for (i in 0 until slots) {
                val u = path[i]
                if (u == Offset.Unspecified) { last = u; continue }
                val t = i / (slots - 1f)
                val color = lerp(p.secondary, p.warn, t).copy(alpha = 0.55f)
                if (last != Offset.Unspecified) drawLine(color, at(last), at(u), 1.dp.toPx())
                drawCircle(color, 1.3.dp.toPx(), at(u))
                last = u
            }
        }
        Canvas(Modifier.graphicsLayer().fillMaxWidth().height(220.dp)) {
            val h = size.height - 16.dp.toPx()
            val w = minOf(size.width, h * 1.155f)
            val origin = Offset((size.width - w) / 2f, 8.dp.toPx())
            fun at(u: Offset) = origin + Offset(u.x * w, u.y * h)
            if (live != Offset.Unspecified) {
                drawCircle(p.primary.copy(alpha = 0.3f), 11.dp.toPx(), at(live))
                drawCircle(p.primary, 4.dp.toPx(), at(live))
            }
        }
    }
    Isolate {
        val a = analysis.value
        T(String.format(Locale.ROOT, "◣ LOW %3.0f   ▲ MID %3.0f   ◢ HIGH %3.0f", a.low * 100, a.mid * 100, a.high * 100), p.ink)
    }
}

/** Sample distribution and figures computed from the current waveform buffer. */
@Composable
private fun SignalStats(wave: State<ByteArray?>, p: ThemePalette) {
    val data = wave.value ?: return T("waiting for signal", p.inkMuted)
    if (data.isEmpty()) return
    val histogram = IntArray(32)
    var sum = 0f; var square = 0f; var peak = 0f; var crossings = 0; var rails = 0
    var positive = (data[0].toInt() and 0xFF) >= 128
    for (byte in data) {
        val raw = byte.toInt() and 0xFF
        val v = (raw - 128) / 128f
        histogram[raw / 8]++
        sum += v; square += v * v; peak = max(peak, kotlin.math.abs(v))
        if (raw == 0 || raw == 255) rails++
        if ((raw >= 128) != positive) { crossings++; positive = !positive }
    }
    val rms = sqrt(square / data.size)
    Canvas(Modifier.graphicsLayer().fillMaxWidth().height(40.dp).background(Color.Black)) {
        val most = histogram.max().coerceAtLeast(1)
        val w = size.width / 32
        for (i in 0 until 32) {
            val h = sqrt(histogram[i] / most.toFloat()) * size.height
            drawRect(if (i == 0 || i == 31) p.error else p.secondary, Offset(i * w, size.height - h), Size(w * 0.8f, h))
        }
    }
    T(String.format(Locale.ROOT, "crest %.1f dB   zcr %.1f%%", if (rms > 0f) 20f * kotlin.math.log10(peak / rms) else 0f, crossings * 100f / data.size), p.ink)
    T(String.format(Locale.ROOT, "dc %+.3f   rails %d/%d", sum / data.size, rails, data.size), if (rails > 0) p.warn else p.inkMuted)
}

/** Terminal pane: thin frame, bright corner brackets, title cut into the top edge. */
@Composable
private fun Pane(title: String, p: ThemePalette, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Box(modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().padding(top = 6.dp).drawBehind {
                drawRect(p.primary.copy(alpha = 0.04f))
                drawRect(p.primary.copy(alpha = 0.28f), style = Stroke(1.dp.toPx()))
                val l = 10.dp.toPx()
                for (x in floatArrayOf(0f, size.width)) for (y in floatArrayOf(0f, size.height)) {
                    drawLine(p.primary, Offset(x, y), Offset(if (x == 0f) l else x - l, y), 2.dp.toPx())
                    drawLine(p.primary, Offset(x, y), Offset(x, if (y == 0f) l else y - l), 2.dp.toPx())
                }
            }.padding(start = 7.dp, end = 7.dp, top = 9.dp, bottom = 7.dp),
            content = content
        )
        T("┤ $title ├", p.primary, Modifier.padding(start = 12.dp).background(Color(0xFF050706)))
    }
}

private fun bar(value: Float): String {
    val n = (value.coerceIn(0f, 1f) * 18).roundToInt()
    return "■".repeat(n) + "·".repeat(18 - n) + " " + String.format(Locale.ROOT, "%3.0f%%", value * 100)
}

private fun db(value: Float?): String = value?.let { String.format(Locale.ROOT, "%.1f", it) } ?: "—"

@Composable
private fun Param(name: String, value: Float, range: ClosedFloatingPointRange<Float>, format: String, p: ThemePalette, onChange: (Float) -> Unit) {
    val span = range.endInclusive - range.start
    val current by rememberUpdatedState(value)
    val change by rememberUpdatedState(onChange)
    val n = ((value - range.start) / span * 8).roundToInt().coerceIn(0, 8)
    T(
        name.padEnd(6) + "=".repeat(n) + "●" + "-".repeat(8 - n) + " " + String.format(Locale.ROOT, format, value), p.ink,
        Modifier.fillMaxWidth().semantics {
            progressBarRangeInfo = ProgressBarRangeInfo(value, range)
            setProgress { change(it.coerceIn(range.start, range.endInclusive)); true }
        }.pointerInput(Unit) {
            var raw = 0f
            detectHorizontalDragGestures(onDragStart = { raw = current }) { event, dx ->
                event.consume()
                raw = (raw + dx / size.width * span).coerceIn(range.start, range.endInclusive)
                change(raw)
            }
        }.padding(vertical = 7.dp)
    )
}

@Composable
private fun Cmd(text: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.height(48.dp).border(1.dp, color).background(color.copy(alpha = 0.1f)).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        T(text, color)
    }
}

@Composable
private fun TerrainLens(
    trackKey: String, isPlaying: Boolean, positionMs: Long, durationMs: Long, analysis: State<AudioAnalysis>,
    resolution: State<Float>, reliefState: State<Float>, detailState: State<Float>, palette: ThemePalette
) {
    val historyColumns = 96
    val history = remember(trackKey) { Array(historyColumns) { Array(17) { FloatArray(5) } } }
    val visited = remember(trackKey) { BooleanArray(historyColumns) }
    val mesh = remember { TerrainMeshOpti() }
    var onScreen by remember { mutableStateOf(true) }
    var autoRotation by remember(trackKey) { mutableFloatStateOf(0f) }
    var viewRotation by rememberSaveable(trackKey) { mutableFloatStateOf(0f) }
    var viewTilt by rememberSaveable(trackKey) { mutableFloatStateOf(1.1f) }
    var zoom by rememberSaveable(trackKey) { mutableFloatStateOf(1f) }
    val rows = resolution.value.roundToInt().coerceIn(17, 81)
    val relief = reliefState.value
    val detail = detailState.value
    val playingState by rememberUpdatedState(isPlaying)
    val positionState by rememberUpdatedState(positionMs)
    val durationState by rememberUpdatedState(durationMs)

    LaunchedEffect(trackKey) {
        var previousFrameNanos = 0L
        var sampleAccumulator = 0f
        val fullTurn = 2f * PI.toFloat()
        while (true) {
            withFrameNanos { frameNanos ->
                if (frameNanos - previousFrameNanos < 32_000_000L) return@withFrameNanos
                if (previousFrameNanos != 0L) {
                    val deltaSeconds = ((frameNanos - previousFrameNanos) / 1_000_000_000f)
                        .coerceIn(0f, 0.05f)
                    if (onScreen) autoRotation = (autoRotation + deltaSeconds * 0.16f) % fullTurn

                    if (playingState && durationState > 0L) {
                        sampleAccumulator += deltaSeconds
                        if (sampleAccumulator >= 0.10f) {
                            sampleAccumulator %= 0.10f
                            val progress = (positionState.toFloat() / durationState.toFloat()).coerceIn(0f, 1f)
                            val column = (progress * (history.size - 1)).roundToInt()
                            val incoming = floatArrayOf(
                                analysis.value.low.coerceIn(0f, 1f),
                                analysis.value.mid.coerceIn(0f, 1f),
                                analysis.value.high.coerceIn(0f, 1f),
                                analysis.value.amplitude.coerceIn(0f, 1f),
                                analysis.value.transient.coerceIn(0f, 1f)
                            )
                            val lateralRows = history[column].size
                            for (row in 0 until lateralRows) {
                                val lateral = row.toFloat() / (lateralRows - 1) * 2f - 1f
                                val lateralWeight = (0.58f + 0.42f * cos(lateral * PI.toFloat() * 0.5f))
                                    .coerceIn(0.16f, 1f)
                                val rowSample = floatArrayOf(
                                    incoming[0] * lateralWeight,
                                    incoming[1] * (0.72f + 0.28f * sin(lateral * PI.toFloat() + 0.6f)),
                                    incoming[2] * (0.55f + 0.45f * cos(lateral * PI.toFloat() * 2f)),
                                    incoming[3] * lateralWeight,
                                    incoming[4] * (1f - kotlin.math.abs(lateral) * 0.55f)
                                )
                                val previous = history[column][row]
                                history[column][row] = if (visited[column]) {
                                    FloatArray(rowSample.size) { index ->
                                        previous[index] * 0.72f + rowSample[index] * 0.28f
                                    }
                                } else {
                                    rowSample
                                }
                            }
                            visited[column] = true
                        }
                    }
                }
                previousFrameNanos = frameNanos
            }
        }
    }


    Box(Modifier.fillMaxSize().onGloballyPositioned { onScreen = !it.boundsInWindow().isEmpty }.pointerInput(trackKey) {
        detectTransformGestures { _, pan, zoomChange, _ ->
            viewRotation = (viewRotation + pan.x * 0.008f) % (2f * PI.toFloat())
            viewTilt = (viewTilt + pan.y * 0.004f).coerceIn(0.25f, 1.55f)
            zoom = (zoom * zoomChange).coerceIn(0.65f, 1.85f)
        }
    }) {
        Canvas(Modifier.graphicsLayer().fillMaxSize()) {
            val columns = historyColumns
            val yaw = autoRotation + viewRotation
            val diameter = size.minDimension * 0.94f
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val radius = 1.65f
            drawCircle(Brush.radialGradient(listOf(palette.primary.copy(alpha = 0.16f), palette.well), center, diameter * 0.5f), diameter * 0.5f)
            drawCircle(palette.border, diameter * 0.5f, style = Stroke(1.2.dp.toPx()))
            val cosY = cos(yaw); val sinY = sin(yaw)
            val cosX = cos(viewTilt); val sinX = sin(viewTilt)
            val scale = diameter * 0.43f * zoom * 4.6f
            var px = 0f; var py = 0f
            fun project(x: Float, y: Float, z: Float) {
                val rx = x * cosY - z * sinY
                val rz = x * sinY + z * cosY
                val k = scale / (6f - y * sinX + rz * cosX).coerceAtLeast(2.5f)
                px = cx + rx * k
                py = cy - (y * cosX + rz * sinX) * k
            }
            var lowest = Float.MAX_VALUE
            var highest = -Float.MAX_VALUE
            for (c in 0 until columns) {
                val nx = c.toFloat() / (columns - 1) * 2f - 1f
                val lon = nx * PI.toFloat()
                for (r in 0 until rows) {
                    val i = c * rows + r
                    val nz = r.toFloat() / (rows - 1) * 2f - 1f
                    val d2 = nx * nx + nz * nz
                    mesh.inside[i] = d2 <= 1f
                    if (d2 > 1f) continue
                    val t = ((sqrt(d2) - 0.65f) / 0.35f).coerceIn(0f, 1f)
                    val mask = 1f - t * t * (3f - 2f * t)
                    val at = (nz * 0.5f + 0.5f) * 16f
                    val lowRow = at.toInt().coerceIn(0, 16)
                    val f = at - lowRow
                    val a = history[c][lowRow]
                    val b = history[c][(lowRow + 1).coerceAtMost(16)]
                    val lat = nz * PI.toFloat()
                    val hill = ((a[0] + (b[0] - a[0]) * f) * 0.68f + (a[3] + (b[3] - a[3]) * f) * 0.32f) *
                            relief * (0.78f + 0.22f * cos(lon * 0.75f))
                    val ridge = (a[1] + (b[1] - a[1]) * f) * 0.30f * relief * cos(lat * 1.25f + lon * 1.7f)
                    val fine = (a[2] + (b[2] - a[2]) * f) * 0.18f * detail * sin(lat * 3.8f + lon * 2.4f)
                    val hit = (a[4] + (b[4] - a[4]) * f) * 0.14f * relief * (1f - kotlin.math.abs(nz)) * (0.65f + 0.35f * cos(lon * 2f))
                    val h = (hill + ridge + fine + hit) * mask * 1.05f
                    project(nx * radius, h, nz * radius)
                    mesh.x[i] = px; mesh.y[i] = py; mesh.h[i] = h
                    lowest = minOf(lowest, h); highest = maxOf(highest, h)
                }
            }
            val range = (highest - lowest).coerceAtLeast(0.0001f)
            mesh.count.fill(0)
            fun edge(i: Int, j: Int) {
                if (!mesh.inside[i] || !mesh.inside[j]) return
                val band = (((mesh.h[i] + mesh.h[j]) * 0.5f - lowest) / range * 7.99f).toInt().coerceIn(0, 7)
                val out = mesh.lines[band]
                var n = mesh.count[band]
                out[n++] = mesh.x[i]; out[n++] = mesh.y[i]; out[n++] = mesh.x[j]; out[n++] = mesh.y[j]
                mesh.count[band] = n
            }
            for (c in 0 until columns - 1) for (r in 0 until rows) edge(c * rows + r, (c + 1) * rows + r)
            for (c in 0 until columns step 2) for (r in 0 until rows - 1) edge(c * rows + r, c * rows + r + 1)
            drawIntoCanvas { canvas ->
                for (band in 0 until 8) {
                    val color = elevationColor(band / 7f)
                    if (band >= 6) {
                        mesh.paint.color = color.copy(alpha = 0.22f).toArgb()
                        mesh.paint.strokeWidth = 4.dp.toPx()
                        canvas.nativeCanvas.drawLines(mesh.lines[band], 0, mesh.count[band], mesh.paint)
                    }
                    mesh.paint.color = color.copy(alpha = 0.85f).toArgb()
                    mesh.paint.strokeWidth = 0.8.dp.toPx()
                    canvas.nativeCanvas.drawLines(mesh.lines[band], 0, mesh.count[band], mesh.paint)
                }
            }
            var lastX = 0f; var lastY = 0f
            for (n in 0..72) {
                val angle = n / 72f * 2f * PI.toFloat()
                project(cos(angle) * radius, 0f, sin(angle) * radius)
                if (n > 0) drawLine(palette.primary.copy(alpha = 0.72f), Offset(lastX, lastY), Offset(px, py), 1.1.dp.toPx())
                lastX = px; lastY = py
            }
            val progress = if (durationState > 0L) (positionState.toFloat() / durationState).coerceIn(0f, 1f) else 0f
            val head = (progress * (columns - 1)).roundToInt() * rows
            for (i in head until head + rows - 1) if (mesh.inside[i] && mesh.inside[i + 1]) {
                drawLine(palette.ink, Offset(mesh.x[i], mesh.y[i]), Offset(mesh.x[i + 1], mesh.y[i + 1]), 1.8.dp.toPx(), StrokeCap.Round)
            }
        }
    }
}

/** Reused across frames: vertex buffers and one line batch per elevation band. */
private class TerrainMeshOpti {
    val x = FloatArray(96 * 81)
    val y = FloatArray(96 * 81)
    val h = FloatArray(96 * 81)
    val inside = BooleanArray(96 * 81)
    val lines = Array(8) { FloatArray(96 * 81 * 6) }
    val count = IntArray(8)
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        strokeCap = android.graphics.Paint.Cap.ROUND
    }
}

private fun elevationColor(t: Float): Color {
    val stops = listOf(Color(0xFF20B8C8), Color(0xFF4D83D8), Color(0xFFE0B34C), Color(0xFFE45D4F))
    val i = (t * 3f).toInt().coerceIn(0, 2)
    return lerp(stops[i], stops[i + 1], (t * 3f - i).coerceIn(0f, 1f))
}

@Composable
private fun HexWell(name: String, buffer: ByteArray?, palette: ThemePalette) {
    val rows = remember(buffer) {
        (0 until 24)
            .map { idx ->
                buffer?.getOrNull(idx)?.let {
                    String.format(Locale.ROOT, "%02X", it.toInt() and 0xFF)
                } ?: "--"
            }
            .chunked(6)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            "$name · ${buffer?.size ?: 0} B",
            color = palette.inkMuted,
            fontSize = 8.sp,
            fontFamily = FontFamily.Monospace,
            textAlign = TextAlign.Center,
            maxLines = 1
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .recessedWell(palette, 6f)
                .padding(horizontal = 4.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            rows.forEach { row ->
                Text(
                    row.joinToString("  "),
                    modifier = Modifier.fillMaxWidth(),
                    color = palette.primary,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun SpecRow(label: String, value: String, palette: ThemePalette) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, color = palette.inkMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
        Text(value, color = palette.ink, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
    }
}

/** A restart scope of its own: state read inside only invalidates this block. */
@Composable
private fun Isolate(content: @Composable () -> Unit) = content()

private fun formatTime(milliseconds: Long): String {
    val totalSeconds = max(0L, milliseconds) / 1000L
    return String.format(Locale.ROOT, "%d:%02d", totalSeconds / 60L, totalSeconds % 60L)
}

private fun formatHz(value: Float): String = String.format(Locale.ROOT, "%.1f Hz", value)