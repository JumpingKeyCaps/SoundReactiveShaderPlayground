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
import androidx.compose.foundation.layout.width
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
import com.lebaillyapp.soundreactiveshaderplayground.viewmodel.VisualAnalysisSample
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
import com.lebaillyapp.soundreactiveshaderplayground.ui.screen.legacy.VScreens.compress
import com.lebaillyapp.soundreactiveshaderplayground.ui.screen.legacy.VScreens.magnitude
import com.lebaillyapp.soundreactiveshaderplayground.ui.theme.VScreenTheme.ThemePalette
import com.lebaillyapp.soundreactiveshaderplayground.ui.theme.VScreenTheme.WorkbenchTheme
import com.lebaillyapp.soundreactiveshaderplayground.ui.theme.VScreenTheme.paletteFor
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
fun VScreenAP(viewModel: PlaybackViewModel, isActive: Boolean, isVisible: Boolean) {
    val context = LocalContext.current
    val state by viewModel.uiState.throttled(100L, isActive)
    val slow = viewModel.audioAnalysis.throttled(100L, isActive)
    val slowWave = viewModel.waveform.throttled(150L, isActive)
    val slowFft = viewModel.fft.throttled(150L, isActive)
    // Never read in composition here: visuals read them in draw scope.
    val wave = viewModel.waveform.collectAsStateWhenActive(isActive)
    val fft = viewModel.fft.collectAsStateWhenActive(isActive)
    val analysis = viewModel.audioAnalysis.collectAsStateWhenActive(isActive)

    var granted by rememberSaveable { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(viewModel::load) }
    LaunchedEffect(granted) { viewModel.onAudioCapturePermissionChanged(granted) }
    val askPermission = { permission.launch(Manifest.permission.RECORD_AUDIO) }
    var asked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.isPlaying, isActive) {
        if (isActive && state.isPlaying && !granted && !asked) { asked = true; askPermission() }
    }

    var theme by rememberSaveable { mutableStateOf(WorkbenchTheme.DONUT_AUBERGINE) }
    var themePickerExpanded by rememberSaveable { mutableStateOf(false) }
    val p = paletteFor(theme)
    val resolution = rememberSaveable { mutableFloatStateOf(18f) }
    val relief = rememberSaveable { mutableFloatStateOf(1.4f) }
    val detail = rememberSaveable { mutableFloatStateOf(0.3f) }
    val worldDensity = rememberSaveable { mutableFloatStateOf(4f) }
    val worldColumnWidth = rememberSaveable { mutableFloatStateOf(1.0f) }
    val worldHeight = rememberSaveable { mutableFloatStateOf(1.0f) }
    var gain by rememberSaveable { mutableFloatStateOf(100f) }
    var zoom by rememberSaveable { mutableFloatStateOf(1.0f) }
    var sens by rememberSaveable { mutableFloatStateOf(1.8f) }
    var response by rememberSaveable { mutableFloatStateOf(3.88f) }
    val transientImpact = rememberSaveable { mutableFloatStateOf(1.6f) }
    val transientDecay = rememberSaveable { mutableFloatStateOf(2.4f) }
    val transientDetail = rememberSaveable { mutableFloatStateOf(24f) }
    val transientRadius = rememberSaveable { mutableFloatStateOf(1.0f) }
    val centroidSmoothing = rememberSaveable { mutableFloatStateOf(0.28f) }
    val centroidSensitivity = rememberSaveable { mutableFloatStateOf(1.0f) }
    val centroidTrailLength = rememberSaveable { mutableFloatStateOf(64f) }
    val centroidMarkerSize = rememberSaveable { mutableFloatStateOf(4f) }

    // Expensive visual sections can be removed from composition to stop their collectors/drawing.
    var terrainEnabled by rememberSaveable { mutableStateOf(true) }
    var orbEnabled by rememberSaveable { mutableStateOf(true) }
    var terrainWorldMode by rememberSaveable { mutableStateOf(true) }
    var analyzerEnabled by rememberSaveable { mutableStateOf(true) }
    var polarEnabled by rememberSaveable { mutableStateOf(false) }
    var hexEnabled by rememberSaveable { mutableStateOf(false) }
    var spectrogramEnabled by rememberSaveable { mutableStateOf(true) }
    var trackMapEnabled by rememberSaveable { mutableStateOf(true) }
    var ridgesEnabled by rememberSaveable { mutableStateOf(true) }
    var tonalEnabled by rememberSaveable { mutableStateOf(false) }
    var transientEnabled by rememberSaveable { mutableStateOf(true) }
    var centroidEnabled by rememberSaveable { mutableStateOf(true) }
    var signalStatsEnabled by rememberSaveable { mutableStateOf(true) }

    var analyzerBands by rememberSaveable { mutableFloatStateOf(48f) }
    var ridgeLines by rememberSaveable { mutableFloatStateOf(50f) }
    var ridgePoints by rememberSaveable { mutableFloatStateOf(84f) }
    var ridgeAmplification by rememberSaveable { mutableFloatStateOf(0.35f) }
    var spectrogramColumns by rememberSaveable { mutableFloatStateOf(160f) }
    var spectrogramRows by rememberSaveable { mutableFloatStateOf(64f) }

    var seek by remember { mutableStateOf<Float?>(null) }
    val progress = seek ?: if (state.durationMs > 0) (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f

    // Track overview: one accumulation per captured buffer.
    val overview = remember(state.title, state.durationMs) { FloatArray(512) }
    val version = remember { mutableIntStateOf(0) }
    val position by rememberUpdatedState(state.positionMs)
    val overviewHits = remember(state.title, state.durationMs) { IntArray(512) }
    fun appendOverview(samples: List<VisualAnalysisSample>) {
        if (state.durationMs <= 0L) return
        samples.forEach { sample ->
            val i = (sample.positionMs.toFloat() / state.durationMs * 511f).toInt().coerceIn(0, 511)
            overviewHits[i]++
            overview[i] += (sample.amplitude.coerceIn(0f, 1f) - overview[i]) / overviewHits[i]
        }
        version.intValue++
    }
    LaunchedEffect(overview, isVisible, state.durationMs) {
        if (!isVisible) return@LaunchedEffect
        overview.fill(0f)
        overviewHits.fill(0)
        appendOverview(viewModel.visualHistory.value.analysisSamples.sampleEvenly(96))
    }
    LaunchedEffect(overview, isActive, state.durationMs) {
        if (!isActive) return@LaunchedEffect
        overview.fill(0f)
        overviewHits.fill(0)
        val initialSamples = viewModel.visualHistory.value.analysisSamples
        appendOverview(initialSamples)
        var previousSamples = initialSamples
        viewModel.visualHistory.collect { snapshot ->
            val samples = snapshot.analysisSamples
            if (samples === previousSamples) return@collect
            if (samples.isNotEmpty()) appendOverview(samples.takeLast(1))
            previousSamples = samples
        }
    }
    fun level(i: Int) = (overview[i] * sens).pow(response).coerceIn(0f, 1f)

    val peakHold = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(state.isPlaying, isActive) {
        if (!isActive || !state.isPlaying) return@LaunchedEffect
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
            T("@srsp:~$ analyze --live", p.primary, Modifier.weight(1f))
            T(if (state.isPlaying) "[PLAY]" else "[STOP]", if (state.isPlaying) p.primary else p.inkMuted)
            T(if (state.isVisualizerRunning) "[CAP]" else "[---]", if (state.isVisualizerRunning) p.secondary else p.inkMuted)
            T(
                "[skin:${theme.tag}]",
                p.warn,
                Modifier.clickable { themePickerExpanded = !themePickerExpanded }.padding(6.dp)
            )
        }

        // Theme picker: hidden by default, toggled only from the [skin:...] command.
        if (themePickerExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 3.dp)
                    .drawBehind {
                        // Same thin CRT frame as the dashboard panes, without a filled surface.
                        drawRect(p.primary.copy(alpha = 0.04f))
                        drawRect(p.primary.copy(alpha = 0.28f), style = Stroke(1.dp.toPx()))
                        val cornerLength = 10.dp.toPx()
                        for (x in floatArrayOf(0f, size.width)) {
                            for (y in floatArrayOf(0f, size.height)) {
                                drawLine(
                                    p.primary,
                                    Offset(x, y),
                                    Offset(if (x == 0f) cornerLength else x - cornerLength, y),
                                    2.dp.toPx()
                                )
                                drawLine(
                                    p.primary,
                                    Offset(x, y),
                                    Offset(x, if (y == 0f) cornerLength else y - cornerLength),
                                    2.dp.toPx()
                                )
                            }
                        }
                    }
                    .padding(horizontal = 5.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                WorkbenchTheme.entries.chunked(4).forEach { themeRow ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        themeRow.forEach { candidate ->
                            val selected = candidate == theme
                            T(
                                text = "[${candidate.tag}]",
                                color = if (selected) p.primary else p.inkMuted,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        // Keep the picker open; only [skin:...] collapses it.
                                        theme = candidate
                                    }
                                    .padding(horizontal = 3.dp, vertical = 5.dp)
                            )
                        }
                        repeat(4 - themeRow.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            state.errorMessage?.let { T("ERR: $it", p.error) }

            //ORB + TIMELINE + WORLD TERRAIN
            Pane("orb: timeline + terrain", p) {
                SectionSwitch(orbEnabled, p) { orbEnabled = it }
                if (orbEnabled) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        T("[ GRID ]", if (!terrainWorldMode) p.primary else p.inkMuted,
                            Modifier.clickable { terrainWorldMode = false }.padding(horizontal = 4.dp, vertical = 2.dp))
                        T("[ WORLD ]", if (terrainWorldMode) p.primary else p.inkMuted,
                            Modifier.clickable { terrainWorldMode = true }.padding(horizontal = 4.dp, vertical = 2.dp))
                    }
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
                                if (terrainEnabled) {
                                    Box(Modifier.fillMaxSize(0.82f), contentAlignment = Alignment.Center) {
                                        TerrainLens(
                                            viewModel, state.title, state.isPlaying, state.positionMs, state.durationMs,
                                            analysis, resolution, relief, detail, worldDensity, worldColumnWidth,
                                            worldHeight, p, terrainWorldMode, isVisible, isActive
                                        )
                                    }
                                } else {
                                    T("[ terrain paused ]", p.inkMuted)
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
                } else {
                    T("[ orb paused ]", p.inkMuted)
                }
            }

            //ANALYZER ---
            Pane("analyzer · log bands", p) {
                SectionSwitch(analyzerEnabled, p) { analyzerEnabled = it }
                if (analyzerEnabled) Analyzer(viewModel, analysis, p, analyzerBands.roundToInt(), isVisible, isActive)
                else T("[ analyzer paused ]", p.inkMuted)
            }

            //POLAR FFT  AND PHASE PORTRAIT---
            Pane("polar fft │ phase portrait", p) {
                SectionSwitch(polarEnabled, p) { polarEnabled = it }
                if (polarEnabled) PolarAndPhase(wave, fft, p) else T("[ polar + phase paused ]", p.inkMuted)
            }

            //SPECTROGRAM ---
            Pane("spectrogram · fft · log bins", p) {
                SectionSwitch(spectrogramEnabled, p) { spectrogramEnabled = it }
                if (spectrogramEnabled) Spectrogram(viewModel, p, spectrogramColumns.roundToInt(), spectrogramRows.roundToInt(), isVisible, isActive)
                else T("[ spectrogram paused ]", p.inkMuted)
            }

            //TRACK MAP ---
            Pane("track map · low/mid/high · tap = seek", p) {
                SectionSwitch(trackMapEnabled, p) { trackMapEnabled = it }
                if (trackMapEnabled) TrackMap(viewModel, state.title, state.durationMs, state.positionMs, progress, p, isVisible, isActive)
                else T("[ track map paused ]", p.inkMuted)
            }

            //TONAL BALANCE ---
            Pane("tonal balance", p) {
                SectionSwitch(tonalEnabled, p) { tonalEnabled = it }
                if (tonalEnabled) TonalTriangle(viewModel, slow, state.title, state.durationMs, state.positionMs, p, isVisible, isActive)
                else T("[ tonal balance paused ]", p.inkMuted)
            }

            //RIDGES ---
            Pane("ridges · fft history", p) {
                SectionSwitch(ridgesEnabled, p) { ridgesEnabled = it }
                if (ridgesEnabled) Ridges(viewModel, p, ridgeLines.roundToInt(), ridgePoints.roundToInt(), ridgeAmplification, isVisible, isActive)
                else T("[ ridges paused ]", p.inkMuted)
            }





            //HISTORY ---
            Pane("history", p) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    History(viewModel, state.title, "LOW", analysis, { it.low }, p.primary, Modifier.weight(1f), isVisible, isActive)
                    History(viewModel, state.title, "MID", analysis, { it.mid }, p.secondary, Modifier.weight(1f), isVisible, isActive)
                    History(viewModel, state.title, "HIGH", analysis, { it.high }, p.ink, Modifier.weight(1f), isVisible, isActive)
                }
            }

            //TRANSIENT FIELD  AND CENTROID ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Pane("transient · radial impact field", p, Modifier.weight(1f)) {
                    SectionSwitch(transientEnabled, p) { transientEnabled = it }
                    if (transientEnabled) {
                        TransientField(
                            analysis = slow, trackKey = state.title, isPlaying = state.isPlaying,
                            impact = transientImpact.floatValue, decaySeconds = transientDecay.floatValue,
                            detail = transientDetail.floatValue.roundToInt(), radiusScale = transientRadius.floatValue,
                            palette = p, isActive = isActive
                        )
                    } else T("[ transient field paused ]", p.inkMuted)
                }

                Pane("centroid · spectral compass", p, Modifier.weight(1f)) {
                    SectionSwitch(centroidEnabled, p) { centroidEnabled = it }
                    if (centroidEnabled) {
                        CentroidCompass(
                            viewModel = viewModel, analysis = slow, palette = p,
                            smoothing = centroidSmoothing.floatValue,
                            sensitivity = centroidSensitivity.floatValue,
                            trailLength = centroidTrailLength.floatValue.roundToInt(),
                            markerSize = centroidMarkerSize.floatValue, isVisible = isVisible, isActive = isActive
                        )
                    } else T("[ centroid compass paused ]", p.inkMuted)
                }
            }

            //SPECTRUM + DYNAMICS ---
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
                    // Each cube owns three continuous angles. Audio bands drive both angular
                    // velocity and scale; when playback stops, all cubes return to a tiny idle state.
                    val lowX = remember { mutableFloatStateOf(0f) }
                    val lowY = remember { mutableFloatStateOf(0f) }
                    val lowZ = remember { mutableFloatStateOf(0f) }
                    val midX = remember { mutableFloatStateOf(0f) }
                    val midY = remember { mutableFloatStateOf(0f) }
                    val midZ = remember { mutableFloatStateOf(0f) }
                    val highX = remember { mutableFloatStateOf(0f) }
                    val highY = remember { mutableFloatStateOf(0f) }
                    val highZ = remember { mutableFloatStateOf(0f) }
                    val playing by rememberUpdatedState(state.isPlaying)
                    LaunchedEffect(isActive) {
                        if (!isActive) return@LaunchedEffect
                        var previousFrame = 0L
                        while (true) {
                            withFrameNanos { frame ->
                                if (previousFrame != 0L) {
                                    val dt = ((frame - previousFrame) / 1_000_000_000f).coerceIn(0f, 0.05f)
                                    val a = analysis.value
                                    val low = if (playing) a.low.coerceIn(0f, 1f) else 0f
                                    val mid = if (playing) a.mid.coerceIn(0f, 1f) else 0f
                                    val high = if (playing) a.high.coerceIn(0f, 1f) else 0f
                                    // Very slow idle drift, then a clearly visible audio-driven ramp.
                                    val lowSpeed = 0.045f + low * 2.80f
                                    val midSpeed = 0.040f + mid * 3.35f
                                    val highSpeed = 0.035f + high * 3.90f
                                    lowX.floatValue = (lowX.floatValue + dt * lowSpeed) % (2f * PI.toFloat())
                                    lowY.floatValue = (lowY.floatValue + dt * lowSpeed * 0.73f) % (2f * PI.toFloat())
                                    lowZ.floatValue = (lowZ.floatValue - dt * lowSpeed * 0.41f) % (2f * PI.toFloat())
                                    midX.floatValue = (midX.floatValue - dt * midSpeed * 0.67f) % (2f * PI.toFloat())
                                    midY.floatValue = (midY.floatValue + dt * midSpeed) % (2f * PI.toFloat())
                                    midZ.floatValue = (midZ.floatValue + dt * midSpeed * 0.48f) % (2f * PI.toFloat())
                                    highX.floatValue = (highX.floatValue + dt * highSpeed * 0.52f) % (2f * PI.toFloat())
                                    highY.floatValue = (highY.floatValue - dt * highSpeed * 0.79f) % (2f * PI.toFloat())
                                    highZ.floatValue = (highZ.floatValue + dt * highSpeed) % (2f * PI.toFloat())
                                }
                                previousFrame = frame
                            }
                        }
                    }
                    Canvas(Modifier.graphicsLayer().size(92.dp).border(1.dp, p.border)) {
                        val a = analysis.value
                        val values = listOf(
                            Triple(if (state.isPlaying) a.low.coerceIn(0f, 1f) else 0f, p.primary, 0.30f),
                            Triple(if (state.isPlaying) a.mid.coerceIn(0f, 1f) else 0f, p.secondary, 0.20f),
                            Triple(if (state.isPlaying) a.high.coerceIn(0f, 1f) else 0f, p.ink, 0.11f)
                        )
                        val rotations = listOf(
                            Triple(lowX.floatValue, lowY.floatValue, lowZ.floatValue),
                            Triple(midX.floatValue, midY.floatValue, midZ.floatValue),
                            Triple(highX.floatValue, highY.floatValue, highZ.floatValue)
                        )
                        values.forEachIndexed { n, (value, color, base) ->
                            // 0.58 = minimum idle size; audio can expand each cube to 1.53x.
                            val half = size.minDimension * base * (0.58f + value * 0.95f)
                            val (rx, ry, rz) = rotations[n]
                            val sx = sin(rx); val cx = cos(rx)
                            val sy = sin(ry); val cy = cos(ry)
                            val sz = sin(rz); val cz = cos(rz)
                            val pts = Array(8) { i ->
                                val x = if (i and 1 == 0) -half else half
                                val y = if (i and 2 == 0) -half else half
                                val z = if (i and 4 == 0) -half else half
                                val y1 = y * cx - z * sx
                                val z1 = y * sx + z * cx
                                val x2 = x * cy + z1 * sy
                                val z2 = -x * sy + z1 * cy
                                val x3 = x2 * cz - y1 * sz
                                val y3 = x2 * sz + y1 * cz
                                center + Offset(x3, y3)
                            }
                            for (i in 0 until 8) {
                                for (bit in intArrayOf(1, 2, 4)) {
                                    if (i and bit == 0) drawLine(color, pts[i], pts[i or bit], 1.4.dp.toPx())
                                }
                            }
                        }
                    }
                }
            }

            //SIGNAL STATS ---
            Pane("signal stats", p) {
                SectionSwitch(signalStatsEnabled, p) { signalStatsEnabled = it }
                if (signalStatsEnabled) Isolate { SignalStats(wave, p) } else T("[ signal stats paused ]", p.inkMuted)
            }

            //SCOPE + ZOOM ---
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



            //CAPTURE STATS ---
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

            //HEXDUMP ---
            Pane("hexdump", p) {
                SectionSwitch(hexEnabled, p) { hexEnabled = it }
                if (hexEnabled) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) { Isolate { HexWell("WAVEFORM", slowWave.value, p) } }
                    Box(Modifier.weight(1f)) { Isolate { HexWell("FFT", slowFft.value, p) } }
                } else T("[ hexdump paused ]", p.inkMuted)
            }

            // TUNING PANEL ---
            Pane("config · tuning", p) {
                ConfigSection("TERRAIN / ORB", "Mesh density and height response", p) {
                    Param("grid", resolution.floatValue, 17f..81f, "%.0f", p) { resolution.floatValue = it }
                    Param("relief", relief.floatValue, 0.5f..2.5f, "%.1f", p) { relief.floatValue = it }
                    Param("detail", detail.floatValue, 0.2f..2f, "%.1f", p) { detail.floatValue = it }
                }
                if (terrainWorldMode) {
                    ConfigSection("WORLD", "Vertical column field", p) {
                        Param("density", worldDensity.floatValue, 1f..4f, "%.0f", p) {
                            worldDensity.floatValue = it.roundToInt().toFloat()
                        }
                        Param("width", worldColumnWidth.floatValue, 0.5f..3f, "%.1f", p) {
                            worldColumnWidth.floatValue = it
                        }
                        Param("height", worldHeight.floatValue, 0.4f..2.5f, "%.1f", p) {
                            worldHeight.floatValue = it
                        }
                    }
                }
                ConfigSection("TRANSIENT", "Radial impact response and wave persistence", p) {
                    Param("impact", transientImpact.floatValue, 0.5f..3f, "%.1f", p) { transientImpact.floatValue = it }
                    Param("decay", transientDecay.floatValue, 0.8f..5f, "%.1f", p) { transientDecay.floatValue = it }
                    Param("detail", transientDetail.floatValue, 8f..48f, "%.0f", p) { transientDetail.floatValue = it }
                    Param("radius", transientRadius.floatValue, 0.5f..1.5f, "%.1f", p) { transientRadius.floatValue = it }
                }
                ConfigSection("CENTROID", "Spectral compass tracking and trail", p) {
                    Param("smooth", centroidSmoothing.floatValue, 0.05f..0.8f, "%.2f", p) { centroidSmoothing.floatValue = it }
                    Param("sens", centroidSensitivity.floatValue, 0.5f..2f, "%.1f", p) { centroidSensitivity.floatValue = it }
                    Param("trail", centroidTrailLength.floatValue, 16f..96f, "%.0f", p) { centroidTrailLength.floatValue = it }
                    Param("marker", centroidMarkerSize.floatValue, 2f..8f, "%.0f", p) { centroidMarkerSize.floatValue = it }
                }
                ConfigSection("RIDGES", "FFT history depth and spectral sampling", p) {
                    Param("lines", ridgeLines, 12f..100f, "%.0f", p) { ridgeLines = it }
                    Param("points", ridgePoints, 32f..192f, "%.0f", p) { ridgePoints = it }
                    Param("amp", ridgeAmplification, 0.05f..1.50f, "%.2f", p) { ridgeAmplification = it }
                }
                ConfigSection("SPECTROGRAM", "Waterfall bitmap dimensions", p) {
                    Param("columns", spectrogramColumns, 64f..512f, "%.0f", p) { spectrogramColumns = it }
                    Param("rows", spectrogramRows, 16f..1024f, "%.0f", p) { spectrogramRows = it }
                }
                ConfigSection("ANALYZER", "Number of logarithmic frequency bands", p) {
                    Param("bands", analyzerBands, 16f..96f, "%.0f", p) { analyzerBands = it }
                }
                ConfigSection("PLAYBACK / OVERVIEW", "Track overview response and scope zoom", p) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(Modifier.weight(1f)) {
                            Param("zoom", zoom, 0.5f..6f, "%.1f", p) { zoom = it }
                            Param("sens", sens, 0.5f..5f, "%.1f", p) { sens = it }
                        }
                        Column(Modifier.weight(1f)) {
                            Param("resp", response, 0.3f..10f, "%.1f", p) { response = it }
                            Param("gain", gain, 0f..100f, "%.0f", p) { gain = it }
                        }
                    }
                }
                T("TIP · drag a parameter horizontally · [ON]/[OFF] pauses its collector and renderer", p.inkMuted)
            }
            Spacer(Modifier.height(4.dp))
        }

        //FOOTER TRACK / PLAYBACK / LOADER CONTROLLER---
        Pane("track", p, Modifier.padding(horizontal = 6.dp).navigationBarsPadding().padding(bottom = 6.dp)) {
            val art = remember(state.artworkData) {
                state.artworkData?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
            }
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    Modifier.weight(1f).clickable { picker.launch(arrayOf("audio/*")) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(46.dp).border(1.dp, p.border),
                        contentAlignment = Alignment.Center
                    ) {
                        if (art != null) {
                            Image(art, "Album artwork", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        } else {
                            T("n/a", p.inkMuted)
                        }
                    }
                    Column(
                        Modifier.weight(1f).padding(start = 8.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        T(
                            state.title,
                            p.ink,
                            if (isActive) Modifier.fillMaxWidth().basicMarquee() else Modifier.fillMaxWidth()
                        )
                        T(
                            "├─ ${state.artist ?: state.albumArtist ?: "Unknown artist"} / ${state.album ?: "Unknown album"}",
                            p.primary,
                            if (isActive) Modifier.fillMaxWidth().basicMarquee() else Modifier.fillMaxWidth()
                        )
                        T(
                            "└─ ${state.genre ?: "—"} · ${state.recordingYear ?: "—"} · trk ${state.trackNumber ?: "—"}/${state.totalTrackCount ?: "—"}",
                            p.inkMuted,
                            Modifier.fillMaxWidth()
                        )
                    }
                }
                Cmd(
                    if (state.isPlaying) "❚❚  PAUSE" else "▶  PLAY",
                    if (state.hasMedia) p.primary else p.inkMuted,
                    Modifier.width(88.dp)
                ) {
                    if (state.hasMedia) viewModel.togglePlayback()
                }
            }
        }
    }
}





//todo - component elements.
@Composable
private fun T(text: String, color: Color, modifier: Modifier = Modifier) {
    Text(text, modifier, color = color, fontSize = 10.sp, lineHeight = 13.sp, fontFamily = FontFamily.Monospace, maxLines = 3, softWrap = false)
}

/**
 * Selects evenly spaced entries from an existing history snapshot.
 * This keeps full-track visual coverage while limiting entry-time reconstruction work.
 */
private fun <T> List<T>.sampleEvenly(maxCount: Int): List<T> {
    if (maxCount <= 0 || isEmpty()) return emptyList()
    if (size <= maxCount) return this
    if (maxCount == 1) return listOf(last())
    val lastIndex = this.lastIndex
    return List(maxCount) { index ->
        this[(index.toLong() * lastIndex / (maxCount - 1)).toInt()]
    }
}

/** Waterfall built from the raw FFT: newest column on the right, log-spaced bins. */
@Composable
private fun Spectrogram(viewModel: PlaybackViewModel, p: ThemePalette, columns: Int, rows: Int, isVisible: Boolean, isActive: Boolean) {
    val bitmap = remember(columns, rows) { android.graphics.Bitmap.createBitmap(columns, rows, android.graphics.Bitmap.Config.ARGB_8888) }
    val image = remember(bitmap) { bitmap.asImageBitmap() }
    val head = remember(columns, rows) { mutableIntStateOf(0) }
    val ramp = remember(p) { IntArray(256) {
        val t = it / 255f
        (if (t < 0.45f) lerp(Color.Black, p.primary, t / 0.45f) else if (t < 0.8f) lerp(p.primary, p.warn, (t - 0.45f) / 0.35f) else lerp(p.warn, Color.White, (t - 0.8f) * 5f)).toArgb()
    } }
    val column = remember(rows) { IntArray(rows) }
    fun appendFrame(fft: ByteArray) {
        if (fft.size < 8) return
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
            column[rows - 1 - y] = ramp[(kotlin.math.ln(1f + top) / kotlin.math.ln(129f) * 255).toInt().coerceIn(0, 255)]
        }
        bitmap.setPixels(column, 0, 1, head.intValue % columns, 0, 1, rows)
        head.intValue++
    }
    LaunchedEffect(p, columns, rows, isVisible) {
        if (!isVisible) return@LaunchedEffect
        bitmap.eraseColor(android.graphics.Color.BLACK)
        head.intValue = 0
        viewModel.visualHistory.value.fftFrames.takeLast(1).forEach(::appendFrame)
    }
    LaunchedEffect(p, columns, rows, isActive) {
        if (!isActive) return@LaunchedEffect
        bitmap.eraseColor(android.graphics.Color.BLACK)
        head.intValue = 0
        val initialFrames = viewModel.visualHistory.value.fftFrames
        initialFrames.takeLast(columns).forEach(::appendFrame)
        var previousFrames = initialFrames
        viewModel.visualHistory.collect { snapshot ->
            val frames = snapshot.fftFrames
            if (frames === previousFrames) return@collect
            frames.lastOrNull()?.let(::appendFrame)
            previousFrames = frames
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
private fun History(viewModel: PlaybackViewModel, trackKey: String, name: String, analysis: State<AudioAnalysis>, pick: (AudioAnalysis) -> Float, color: Color, modifier: Modifier, isVisible: Boolean, isActive: Boolean) {
    val values = remember(trackKey) { FloatArray(48) }
    val head = remember(trackKey) { mutableIntStateOf(0) }
    fun appendSamples(samples: List<VisualAnalysisSample>) {
        samples.forEach { sample ->
            val value = when (name) {
                "LOW" -> sample.low
                "MID" -> sample.mid
                "HIGH" -> sample.high
                else -> pick(analysis.value)
            }
            values[head.intValue % values.size] = value
            head.intValue++
        }
    }
    LaunchedEffect(viewModel, trackKey, isVisible) {
        if (!isVisible) return@LaunchedEffect
        values.fill(0f)
        head.intValue = 0
        appendSamples(viewModel.visualHistory.value.analysisSamples.takeLast(1))
    }
    LaunchedEffect(viewModel, trackKey, isActive) {
        if (!isActive) return@LaunchedEffect
        values.fill(0f)
        head.intValue = 0
        val initialSamples = viewModel.visualHistory.value.analysisSamples
        appendSamples(initialSamples.takeLast(values.size))
        var previousSamples = initialSamples
        viewModel.visualHistory.collect { snapshot ->
            val samples = snapshot.analysisSamples
            if (samples === previousSamples) return@collect
            if (samples.isNotEmpty()) appendSamples(samples.takeLast(1))
            previousSamples = samples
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
private fun <T> StateFlow<T>.throttled(periodMs: Long, enabled: Boolean): State<T> =
    produceState(this.value, this, enabled) {
        if (!enabled) return@produceState
        this@throttled.collect { value = it; delay(periodMs) }
    }

/** Collects a StateFlow only while the owning page is active. */
@SuppressLint("StateFlowValueCalledInComposition")
@Composable
private fun <T> StateFlow<T>.collectAsStateWhenActive(enabled: Boolean): State<T> =
    produceState(this.value, this, enabled) {
        if (!enabled) return@produceState
        this@collectAsStateWhenActive.collect { value = it }
    }

/** Accepts a rate expressed in Hz or in mHz (Android's native unit). */
private fun toHz(rate: Int) = if (rate > 1_000_000) rate / 1000f else rate.toFloat()

/** Whole-track map: height = amplitude, colour = low (red) / mid (green) / high (blue). Tap to seek. */
@Composable
private fun TrackMap(viewModel: PlaybackViewModel, title: String, durationMs: Long, positionMs: Long, progress: Float, p: ThemePalette, isVisible: Boolean, isActive: Boolean) {
    val n = 160
    val data = remember(title, durationMs) { Array(5) { FloatArray(n) } } // low, mid, high, amplitude, transient
    val version = remember { mutableIntStateOf(0) }
    val position by rememberUpdatedState(positionMs)
    fun appendSamples(samples: List<VisualAnalysisSample>) {
        samples.forEach { sample ->
            if (durationMs > 0L && sample.amplitude > 0f) {
                val i = (sample.positionMs.toFloat() / durationMs * (n - 1)).toInt().coerceIn(0, n - 1)
                data[0][i] = sample.low; data[1][i] = sample.mid; data[2][i] = sample.high
                data[3][i] = sample.amplitude
                data[4][i] = max(data[4][i], sample.transient)
            }
        }
        version.intValue++
    }
    LaunchedEffect(data, durationMs, isVisible) {
        if (!isVisible) return@LaunchedEffect
        data.forEach { it.fill(0f) }
        appendSamples(viewModel.visualHistory.value.analysisSamples.sampleEvenly(n))
    }
    LaunchedEffect(data, durationMs, isActive) {
        if (!isActive) return@LaunchedEffect
        data.forEach { it.fill(0f) }
        val initialSamples = viewModel.visualHistory.value.analysisSamples
        appendSamples(initialSamples)
        var previousSamples = initialSamples
        viewModel.visualHistory.collect { snapshot ->
            val samples = snapshot.analysisSamples
            if (samples === previousSamples) return@collect
            if (samples.isNotEmpty()) appendSamples(samples.takeLast(1))
            previousSamples = samples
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
private fun Analyzer(
    viewModel: PlaybackViewModel,
    analysis: State<AudioAnalysis>,
    p: ThemePalette,
    bands: Int,
    isVisible: Boolean,
    isActive: Boolean
) {
    val level = remember(bands) { FloatArray(bands) }
    val caps = remember(bands) { FloatArray(bands) }
    val version = remember { mutableIntStateOf(0) }
    var readout by remember { mutableStateOf("dom —   centroid —") }

    fun process(fft: ByteArray) {
        if (fft.size < 8) return
        val bins = fft.size / 2
        for (b in 0 until bands) {
            val from = bins.toFloat().pow(b / bands.toFloat()).toInt().coerceIn(1, bins - 1)
            val to = bins.toFloat().pow((b + 1) / bands.toFloat()).toInt().coerceIn(from + 1, bins)
            var top = 0f
            for (k in from until to) top = max(top, magnitude(fft, k))
            level[b] = compress(top)
            caps[b] = max(level[b], caps[b] - 0.025f)
        }
        var sum = 0f
        var weighted = 0f
        var best = 1
        for (k in 1 until bins) {
            val binMagnitude = magnitude(fft, k)
            sum += binMagnitude
            weighted += binMagnitude * k
            if (binMagnitude > magnitude(fft, best)) best = k
        }
        val step = toHz(analysis.value.samplingRateHz) / fft.size
        readout = if (sum > 0f && step > 0f) {
            String.format(Locale.ROOT, "dom %.0f Hz   centroid %.0f Hz   Δf %.0f Hz", best * step, weighted / sum * step, step)
        } else {
            "dom —   centroid —"
        }
        version.intValue++
    }

    LaunchedEffect(bands, isVisible) {
        if (!isVisible) return@LaunchedEffect
        level.fill(0f)
        caps.fill(0f)
        viewModel.visualHistory.value.fftFrames.takeLast(1).forEach(::process)
        version.intValue++
    }

    LaunchedEffect(bands, isActive) {
        if (!isActive) return@LaunchedEffect
        level.fill(0f)
        caps.fill(0f)
        val initialFrames = viewModel.visualHistory.value.fftFrames
        initialFrames.lastOrNull()?.let(::process)
        var previousFrames = initialFrames
        viewModel.visualHistory.collect { snapshot ->
            val frames = snapshot.fftFrames
            if (frames === previousFrames) return@collect
            frames.lastOrNull()?.let(::process)
            previousFrames = frames
        }
    }

    val barBrush = remember(p) { Brush.verticalGradient(listOf(p.error, p.warn, p.primary), startY = 0f, endY = 1f) }
    Canvas(Modifier.graphicsLayer().fillMaxWidth().height(80.dp).background(Color.Black)) {
        version.intValue
        val w = size.width / bands
        for (b in 0 until bands) {
            val h = level[b] * size.height
            withTransform({ translate(b * w, size.height - h); scale(1f, h, Offset.Zero) }) {
                drawRect(barBrush, Offset.Zero, Size(w * 0.7f, 1f))
            }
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
private fun Ridges(
    viewModel: PlaybackViewModel,
    p: ThemePalette,
    lines: Int,
    points: Int,
    amplification: Float,
    isVisible: Boolean,
    isActive: Boolean
) {
    val history = remember(lines, points) { Array(lines) { FloatArray(points) } }
    val head = remember(lines, points) { mutableIntStateOf(0) }
    val path = remember { Path() }

    fun append(fft: ByteArray) {
        if (fft.size < 8) return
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

    LaunchedEffect(lines, points, isVisible) {
        if (!isVisible) return@LaunchedEffect
        history.forEach { it.fill(0f) }
        head.intValue = 0
        viewModel.visualHistory.value.fftFrames.takeLast(lines * 2).forEachIndexed { index, frame ->
            if (index % 2 == 1) append(frame)
        }
    }

    LaunchedEffect(lines, points, isActive) {
        if (!isActive) return@LaunchedEffect
        history.forEach { it.fill(0f) }
        head.intValue = 0
        val initialFrames = viewModel.visualHistory.value.fftFrames
        initialFrames.takeLast(lines * 2).forEachIndexed { index, frame ->
            if (index % 2 == 1) append(frame)
        }
        var previousFrames = initialFrames
        viewModel.visualHistory.collect { snapshot ->
            val frames = snapshot.fftFrames
            if (frames === previousFrames) return@collect
            frames.lastOrNull()?.let(::append)
            previousFrames = frames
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
            for (i in 0 until points) {
                path.lineTo(
                    left + width * i / (points - 1),
                    base - row[i].pow(1.8f) * size.height * amplification * (0.5f + 0.5f * near)
                )
            }
            path.lineTo(left + width, base)
            drawPath(path, Color.Black)
            drawPath(path, lerp(p.secondary, p.primary, near).copy(alpha = 0.25f + 0.75f * near), style = Stroke(1.2.dp.toPx()))
        }
    }
}

/** Tonal balance: a dot and its trail between the LOW, MID and HIGH corners. */
@Composable
private fun TonalTriangle(
    viewModel: PlaybackViewModel, analysis: State<AudioAnalysis>, title: String, durationMs: Long, positionMs: Long, p: ThemePalette, isVisible: Boolean, isActive: Boolean
) {
    // One slot per slice of the track: the whole journey, in time order, whatever the seeks.
    val slots = 600
    val path = remember(title, durationMs) { Array(slots) { Offset.Unspecified } }
    var live by remember(title, durationMs) { mutableStateOf(Offset.Unspecified) }
    val version = remember { mutableIntStateOf(0) }
    val position by rememberUpdatedState(positionMs)
    fun appendSamples(samples: List<VisualAnalysisSample>) {
        samples.forEach { sample ->
            val sum = sample.low + sample.mid + sample.high
            if (durationMs > 0L && sum > 0.001f) {
                val point = Offset((sample.mid * 0.5f + sample.high) / sum, 1f - sample.mid / sum)
                val slot = (sample.positionMs.toFloat() / durationMs * (slots - 1)).toInt().coerceIn(0, slots - 1)
                path[slot] = if (path[slot] == Offset.Unspecified) point else (path[slot] + point) / 2f
                live = point
                version.intValue++
            }
        }
    }
    LaunchedEffect(path, durationMs, isVisible) {
        if (!isVisible) return@LaunchedEffect
        path.fill(Offset.Unspecified)
        live = Offset.Unspecified
        appendSamples(viewModel.visualHistory.value.analysisSamples.takeLast(1))
    }
    LaunchedEffect(path, durationMs, isActive) {
        if (!isActive) return@LaunchedEffect
        path.fill(Offset.Unspecified)
        live = Offset.Unspecified
        val initialSamples = viewModel.visualHistory.value.analysisSamples
        appendSamples(initialSamples.takeLast(96))
        var previousSamples = initialSamples
        viewModel.visualHistory.collect { snapshot ->
            val samples = snapshot.analysisSamples
            if (samples === previousSamples) return@collect
            if (samples.isNotEmpty()) appendSamples(samples.takeLast(1))
            previousSamples = samples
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
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            T(
                String.format(
                    Locale.ROOT,
                    "◣ LOW %3.0f   ▲ MID %3.0f   ◢ HIGH %3.0f",
                    a.low * 100,
                    a.mid * 100,
                    a.high * 100
                ),
                p.ink
            )
        }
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

/** Small visual switch used by expensive dashboard panes. */
@Composable
private fun SectionSwitch(enabled: Boolean, p: ThemePalette, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        T(
            if (enabled) "[ON]" else "[OFF]",
            if (enabled) p.secondary else p.inkMuted,
            Modifier.clickable { onChange(!enabled) }.padding(start = 8.dp, bottom = 3.dp)
        )
    }
}

/** Groups related tuning controls and lets the user collapse their content. */
@Composable
private fun ConfigSection(
    title: String,
    description: String,
    p: ThemePalette,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by rememberSaveable(title) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 5.dp)
            .border(1.dp, p.inkMuted.copy(alpha = 0.35f), RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            T("< $title >", p.primary)
            T(
                if (expanded) "[V]" else "[>]",
                if (expanded) p.secondary else p.inkMuted,
                Modifier.clickable { expanded = !expanded }.padding(start = 8.dp)
            )
        }
        if (expanded) {
            T(description, p.inkMuted, Modifier.padding(bottom = 3.dp))
            content()
        }
    }
}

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

/** One detected transient, retained while its radial wave expands and fades. */
private data class ImpactWaveB(val ageSeconds: Float, val strength: Float, val phase: Float)

/** Radial membrane driven directly by the analyser's existing transient envelope. */
@Composable
private fun TransientField(
    analysis: State<AudioAnalysis>,
    trackKey: String,
    isPlaying: Boolean,
    impact: Float,
    decaySeconds: Float,
    detail: Int,
    radiusScale: Float,
    palette: ThemePalette,
    isActive: Boolean
) {
    var waves by remember(trackKey) { mutableStateOf(emptyList<ImpactWaveB>()) }
    val decayState by rememberUpdatedState(decaySeconds.coerceAtLeast(0.1f))
    val playingState by rememberUpdatedState(isPlaying)

    LaunchedEffect(trackKey, isActive) {
        if (!isActive) return@LaunchedEffect
        var armed = true
        snapshotFlow { analysis.value.transient.coerceIn(0f, 1f) }.collect { value ->
            if (playingState && value >= 0.52f && armed) {
                val phase = (waves.size * 1.618f) % (2f * PI.toFloat())
                waves = (waves + ImpactWaveB(0f, value, phase)).takeLast(14)
                armed = false
            } else if (value < 0.24f) {
                armed = true
            }
        }
    }

    LaunchedEffect(trackKey, isActive) {
        if (!isActive) return@LaunchedEffect
        var previousFrame = 0L
        while (true) {
            withFrameNanos { frame ->
                if (previousFrame != 0L && waves.isNotEmpty()) {
                    val dt = ((frame - previousFrame) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    val lifetime = decayState
                    waves = waves.mapNotNull { wave ->
                        val age = wave.ageSeconds + dt
                        if (age >= lifetime) null else wave.copy(ageSeconds = age)
                    }
                }
                previousFrame = frame
            }
        }
    }

    Canvas(Modifier.graphicsLayer().fillMaxWidth().height(190.dp).background(Color.Black)) {
        val maxRadius = size.minDimension * 0.43f * radiusScale
        val centerRadius = maxRadius * 0.18f
        drawCircle(palette.border.copy(alpha = 0.5f), maxRadius, style = Stroke(1.dp.toPx()))
        drawCircle(palette.border.copy(alpha = 0.22f), maxRadius * 0.5f, style = Stroke(1.dp.toPx()))
        drawCircle(palette.primary.copy(alpha = 0.16f), centerRadius * 1.8f)
        drawCircle(palette.primary, centerRadius, style = Stroke(1.4.dp.toPx()))
        drawCircle(palette.ink, 2.dp.toPx())

        val segments = detail.coerceIn(8, 48)
        waves.forEach { wave ->
            val progress = (wave.ageSeconds / decaySeconds.coerceAtLeast(0.1f)).coerceIn(0f, 1f)
            val envelope = (1f - progress).pow(1.35f) * wave.strength
            val radius = maxRadius * (0.08f + progress * 0.92f)
            val amplitude = maxRadius * 0.012f * impact * wave.strength * (1f - progress)
            val path = Path()
            for (i in 0..segments) {
                val angle = i.toFloat() / segments * 2f * PI.toFloat()
                val harmonic = sin(angle * 5f + wave.phase + progress * 5f) * 0.55f +
                        sin(angle * 9f - wave.phase * 0.7f - progress * 3f) * 0.3f +
                        cos(angle * 3f + wave.phase * 1.3f) * 0.15f
                val r = radius + amplitude * harmonic
                val point = center + Offset(cos(angle), sin(angle)) * r
                if (i == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
            }
            path.close()
            drawPath(path, palette.secondary.copy(alpha = (envelope * 0.2f).coerceIn(0f, 0.3f)))
            drawPath(path, palette.primary.copy(alpha = envelope.coerceIn(0f, 0.95f)), style = Stroke((0.8f + wave.strength * impact).dp.toPx()))
        }
    }
    Isolate {
        val value = analysis.value.transient.coerceIn(0f, 1f)
        T("impact ${String.format(Locale.ROOT, "%.2f", value)}   active waves ${waves.size}", if (value >= 0.52f) palette.warn else palette.inkMuted)
    }
}

/** Circular spectral compass: centroid angle is recorded as a persistent movement trail. */
@Composable
private fun CentroidCompass(
    viewModel: PlaybackViewModel,
    analysis: State<AudioAnalysis>,
    palette: ThemePalette,
    smoothing: Float,
    sensitivity: Float,
    trailLength: Int,
    markerSize: Float,
    isVisible: Boolean,
    isActive: Boolean
) {
    var centroid by remember { mutableFloatStateOf(0f) }
    var centroidHz by remember { mutableFloatStateOf(0f) }
    var trail by remember { mutableStateOf(emptyList<Float>()) }
    var filtered by remember(viewModel, smoothing, trailLength) { mutableFloatStateOf(0f) }
    var initialized by remember(viewModel, smoothing, trailLength) { mutableStateOf(false) }
    fun process(fft: ByteArray) {
        if (fft.size < 8) return
        val bins = fft.size / 2
        var sum = 0f; var weighted = 0f
        for (k in 1 until bins) {
            val value = magnitude(fft, k); sum += value; weighted += value * k
        }
        if (sum <= 0.0001f) return
        val raw = (weighted / sum / (bins - 1).coerceAtLeast(1)).coerceIn(0f, 1f)
        filtered = if (initialized) filtered + (raw - filtered) * smoothing.coerceIn(0.01f, 1f) else raw
        initialized = true
        centroid = filtered
        val sampleRate = toHz(analysis.value.samplingRateHz)
        centroidHz = if (sampleRate > 0f) filtered * sampleRate * 0.5f else 0f
        trail = (trail + filtered).takeLast(trailLength.coerceIn(2, 96))
    }
    LaunchedEffect(viewModel, smoothing, trailLength, isVisible) {
        if (!isVisible) return@LaunchedEffect
        filtered = 0f
        initialized = false
        trail = emptyList()
        viewModel.visualHistory.value.fftFrames.takeLast(1).forEach(::process)
    }
    LaunchedEffect(viewModel, smoothing, trailLength, isActive) {
        if (!isActive) return@LaunchedEffect
        filtered = 0f
        initialized = false
        trail = emptyList()
        val initialFrames = viewModel.visualHistory.value.fftFrames
        initialFrames.takeLast(trailLength.coerceIn(2, 96)).forEach(::process)
        var previousFrames = initialFrames
        viewModel.visualHistory.collect { snapshot ->
            val frames = snapshot.fftFrames
            if (frames === previousFrames) return@collect
            frames.lastOrNull()?.let(::process)
            previousFrames = frames
        }
    }

    Canvas(Modifier.graphicsLayer().fillMaxWidth().height(190.dp).background(Color.Black)) {
        val radius = size.minDimension * 0.42f
        drawCircle(palette.border, radius, style = Stroke(1.4.dp.toPx()))
        for (ring in 1..3) drawCircle(palette.border.copy(alpha = 0.24f), radius * ring / 4f, style = Stroke(0.8.dp.toPx()))
        drawLine(palette.border.copy(alpha = 0.35f), center - Offset(radius, 0f), center + Offset(radius, 0f), 0.8.dp.toPx())
        drawLine(palette.border.copy(alpha = 0.35f), center - Offset(0f, radius), center + Offset(0f, radius), 0.8.dp.toPx())

        fun pointFor(value: Float): Offset {
            val normalized = (value * sensitivity).coerceIn(0f, 1f)
            val angle = normalized * 2f * PI.toFloat() - PI.toFloat() * 0.5f
            return center + Offset(cos(angle), sin(angle)) * (radius * 0.78f)
        }
        var previous = Offset.Unspecified
        trail.forEachIndexed { index, value ->
            val point = pointFor(value)
            if (previous != Offset.Unspecified) {
                val age = (index + 1f) / trail.size.coerceAtLeast(1)
                drawLine(palette.secondary.copy(alpha = 0.12f + age * 0.55f), previous, point, (0.7f + age).dp.toPx(), StrokeCap.Round)
            }
            previous = point
        }
        val marker = pointFor(centroid)
        drawLine(palette.primary.copy(alpha = 0.22f), center, marker, 1.dp.toPx())
        drawCircle(palette.primary.copy(alpha = 0.22f), (markerSize * 2.4f).dp.toPx(), marker)
        drawCircle(palette.primary, markerSize.dp.toPx(), marker)
        drawCircle(palette.ink, 1.2.dp.toPx(), marker)
        drawCircle(palette.secondary, 2.dp.toPx(), center)
    }
    Isolate {
        val readout = if (centroidHz > 0f) String.format(Locale.ROOT, "centroid %4.0f Hz   norm %.3f", centroidHz, centroid) else "centroid —"
        T(readout, palette.ink)
    }
}

@Composable
private fun TerrainLens(
    viewModel: PlaybackViewModel,
    trackKey: String, isPlaying: Boolean, positionMs: Long, durationMs: Long, analysis: State<AudioAnalysis>,
    resolution: State<Float>, reliefState: State<Float>, detailState: State<Float>,
    worldDensityState: State<Float>, worldColumnWidthState: State<Float>, worldHeightState: State<Float>,
    palette: ThemePalette, worldMode: Boolean, isVisible: Boolean, isActive: Boolean
) {
    val historyColumns = 96
    val historyRows = 96
    val history = remember(trackKey) { Array(historyColumns) { Array(historyRows) { FloatArray(5) } } }
    val visited = remember(trackKey) { BooleanArray(historyColumns) }
    val mesh = remember { TerrainMeshOptiB() }
    var onScreen by remember { mutableStateOf(true) }
    var autoRotation by remember(trackKey) { mutableFloatStateOf(0f) }
    var viewRotation by rememberSaveable(trackKey) { mutableFloatStateOf(0f) }
    var viewTilt by rememberSaveable(trackKey) { mutableFloatStateOf(1.1f) }
    var zoom by rememberSaveable(trackKey) { mutableFloatStateOf(1f) }
    // WORLD uses a square 96 × 96 topology; GRID keeps its configurable density.
    val rows = if (worldMode) historyRows else resolution.value.roundToInt().coerceIn(17, 81)
    val relief = reliefState.value
    val detail = detailState.value
    val worldDensity = worldDensityState.value.roundToInt().coerceIn(1, 4)
    val worldColumnWidth = worldColumnWidthState.value
    val worldHeight = worldHeightState.value
    val playingState by rememberUpdatedState(isPlaying)
    val positionState by rememberUpdatedState(positionMs)
    val durationState by rememberUpdatedState(durationMs)

    fun appendSamples(samples: List<VisualAnalysisSample>) {
        val columnValues = Array(historyColumns) { FloatArray(5) }
        val columnVisited = BooleanArray(historyColumns)

        // Aggregate samples per timeline column before expanding them across the terrain rows.
        samples.forEach { sample ->
            val column = (sample.positionMs.toFloat() / durationMs * (historyColumns - 1))
                .roundToInt().coerceIn(0, historyColumns - 1)
            val values = columnValues[column]
            val incoming = floatArrayOf(sample.low, sample.mid, sample.high, sample.amplitude, sample.transient)
            for (i in values.indices) {
                values[i] = if (columnVisited[column]) {
                    values[i] * 0.72f + incoming[i] * 0.28f
                } else {
                    incoming[i]
                }
            }
            columnVisited[column] = true
        }

        for (column in 0 until historyColumns) {
            if (!columnVisited[column]) continue
            val incoming = columnValues[column]
            for (row in 0 until historyRows) {
                val lateral = row.toFloat() / (historyRows - 1) * 2f - 1f
                val lateralWeight = (0.58f + 0.42f * cos(lateral * PI.toFloat() * 0.5f))
                    .coerceIn(0.16f, 1f)
                history[column][row][0] = incoming[0] * lateralWeight
                history[column][row][1] = incoming[1] * (0.72f + 0.28f * sin(lateral * PI.toFloat() + 0.6f))
                history[column][row][2] = incoming[2] * (0.55f + 0.45f * cos(lateral * PI.toFloat() * 2f))
                history[column][row][3] = incoming[3] * lateralWeight
                history[column][row][4] = incoming[4] * (1f - kotlin.math.abs(lateral) * 0.55f)
            }
            visited[column] = true
        }
    }
    LaunchedEffect(trackKey, durationMs, isVisible) {
        if (!isVisible || durationMs <= 0L) return@LaunchedEffect
        history.forEach { column -> column.forEach { it.fill(0f) } }
        visited.fill(false)
        appendSamples(viewModel.visualHistory.value.analysisSamples.sampleEvenly(historyColumns))
    }

    LaunchedEffect(trackKey, isActive) {
        if (!isActive) return@LaunchedEffect
        if (durationMs > 0L) {
            history.forEach { column -> column.forEach { it.fill(0f) } }
            visited.fill(false)
            appendSamples(viewModel.visualHistory.value.analysisSamples)
        }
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


    Box(Modifier.fillMaxSize().onGloballyPositioned { onScreen = isActive && !it.boundsInWindow().isEmpty }.pointerInput(trackKey) {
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
                    val at = (nz * 0.5f + 0.5f) * (historyRows - 1)
                    val lowRow = at.toInt().coerceIn(0, historyRows - 1)
                    val f = at - lowRow
                    val a = history[c][lowRow]
                    val b = history[c][(lowRow + 1).coerceAtMost(historyRows - 1)]
                    val lat = nz * PI.toFloat()
                    val hill = ((a[0] + (b[0] - a[0]) * f) * 0.68f + (a[3] + (b[3] - a[3]) * f) * 0.32f) *
                            relief * (0.78f + 0.22f * cos(lon * 0.75f))
                    val ridge = (a[1] + (b[1] - a[1]) * f) * 0.30f * relief * cos(lat * 1.25f + lon * 1.7f)
                    val fine = (a[2] + (b[2] - a[2]) * f) * 0.18f * detail * sin(lat * 3.8f + lon * 2.4f)
                    val hit = (a[4] + (b[4] - a[4]) * f) * 0.14f * relief * (1f - kotlin.math.abs(nz)) * (0.65f + 0.35f * cos(lon * 2f))
                    val worldHeightFactor = if (worldMode) worldHeight else 1f
                    val h = (hill + ridge + fine + hit) * mask * 1.05f * worldHeightFactor
                    project(nx * radius, h, nz * radius)
                    mesh.x[i] = px; mesh.y[i] = py; mesh.h[i] = h
                    lowest = minOf(lowest, h); highest = maxOf(highest, h)
                }
            }
            val range = (highest - lowest).coerceAtLeast(0.0001f)
            if (worldMode) {
                // WORLD: render the same circular height field as a field of vertical columns.
                // Density controls the spacing of the vertical columns on both axes.
                for (c in 0 until columns step worldDensity) {
                    val nx = c.toFloat() / (columns - 1) * 2f - 1f
                    for (r in 0 until rows step worldDensity) {
                        val i = c * rows + r
                        if (!mesh.inside[i]) continue
                        val nz = r.toFloat() / (rows - 1) * 2f - 1f
                        val h = mesh.h[i]
                        val elevation = ((h - lowest) / range).coerceIn(0f, 1f)
                        project(nx * radius, 0f, nz * radius)
                        val baseX = px
                        val baseY = py
                        val top = Offset(mesh.x[i], mesh.y[i])
                        val base = Offset(baseX, baseY)
                        val color = elevationColor(elevation)
                        val columnWidth = (worldColumnWidth * (0.65f + elevation * 1.35f)).dp.toPx()
                        drawLine(
                            color.copy(alpha = 0.24f), base, top,
                            strokeWidth = columnWidth + 2.2.dp.toPx(), cap = StrokeCap.Round
                        )
                        drawLine(
                            color.copy(alpha = 0.92f), base, top,
                            strokeWidth = columnWidth, cap = StrokeCap.Round
                        )
                        drawCircle(color, (0.8f + elevation * 1.15f).dp.toPx(), top)
                    }
                }
            } else {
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
private class TerrainMeshOptiB {
    val x = FloatArray(96 * 96)
    val y = FloatArray(96 * 96)
    val h = FloatArray(96 * 96)
    val inside = BooleanArray(96 * 96)
    val lines = Array(8) { FloatArray(96 * 96 * 6) }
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