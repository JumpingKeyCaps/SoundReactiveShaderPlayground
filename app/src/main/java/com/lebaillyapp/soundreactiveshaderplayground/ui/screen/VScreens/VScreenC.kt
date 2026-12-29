package com.lebaillyapp.soundreactiveshaderplayground.ui.screen.VScreens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.graphics.RuntimeShader
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lebaillyapp.soundreactiveshaderplayground.audio.AudioCaptureMetrics
import com.lebaillyapp.soundreactiveshaderplayground.viewmodel.PlaybackViewModel
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.runtime.mutableIntStateOf
import com.lebaillyapp.soundreactiveshaderplayground.audio.AudioAnalysis
import kotlin.math.atan2

private const val TACTILE_GRAIN_AGSL = """
uniform float2 res;
uniform float2 tilt;
uniform float3 tint;
float hash(float2 p) { return fract(sin(dot(p, float2(12.9898, 78.233))) * 43758.5453); }
half4 main(float2 p) {
    float2 uv = p / res;
    float col = floor(p.x / 110.0);
    float row = floor(p.y);
    float grain = mix(hash(float2(col, row)), hash(float2(col + 1.0, row)), fract(p.x / 110.0));
    float d = (uv.y - 0.34 + tilt.y * 0.35 + (uv.x - 0.5) * (tilt.x * 0.75 + 0.25)) * 3.1;
    float sheen = exp(-d * d) * 0.11;
    float3 base = tint + (grain - 0.5) * 0.045 + sheen;
    return half4(clamp(base, 0.0, 1.0), 1.0);
}
"""

@Composable
private fun rememberGravityTilt(): State<Offset> {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val tilt = remember { mutableStateOf(Offset.Zero) }
    DisposableEffect(owner) {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = manager.getDefaultSensor(Sensor.TYPE_GRAVITY)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val next = tilt.value * 0.85f + Offset(e.values[0], e.values[1]) * (0.15f / 9.81f)
                if ((next - tilt.value).getDistance() > 0.002f) tilt.value = next
            }
            override fun onAccuracyChanged(s: Sensor?, accuracy: Int) = Unit
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> sensor?.let {
                    manager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
                }
                Lifecycle.Event.ON_PAUSE -> manager.unregisterListener(listener)
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            manager.unregisterListener(listener)
        }
    }
    return tilt
}

private fun Modifier.tactileBackdrop(tilt: State<Offset>, palette: com.lebaillyapp.soundreactiveshaderplayground.ui.screen.ThemePalette): Modifier =
    if (Build.VERSION.SDK_INT >= 33) {
        agslBackdrop(tilt, palette)
    } else {
        drawBehind {
            drawRect(Brush.verticalGradient(listOf(palette.bgTop, palette.bgBottom)))
        }
    }

@RequiresApi(33)
private fun Modifier.agslBackdrop(tilt: State<Offset>, palette: com.lebaillyapp.soundreactiveshaderplayground.ui.screen.ThemePalette): Modifier = drawWithCache {
    val shader = RuntimeShader(TACTILE_GRAIN_AGSL)
    shader.setFloatUniform("res", size.width, size.height)
    shader.setFloatUniform("tint", palette.shaderTint.first, palette.shaderTint.second, palette.shaderTint.third)
    val brush = ShaderBrush(shader)
    onDrawBehind {
        shader.setFloatUniform("tilt", tilt.value.x, tilt.value.y)
        drawRect(brush)
    }
}

private fun Modifier.machinedPlate(palette: com.lebaillyapp.soundreactiveshaderplayground.ui.screen.ThemePalette, radiusDp: Float = 13f): Modifier = drawWithCache {
    val r = CornerRadius(radiusDp.dp.toPx())
    val body = Brush.verticalGradient(listOf(palette.plateTop, palette.plateBottom))
    val gloss = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.09f), Color.Transparent), endY = minOf(size.height * 0.4f, 40.dp.toPx()))
    val bevel = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.34f), Color.Transparent, Color.Black.copy(alpha = 0.7f)))
    val neon = Brush.horizontalGradient(listOf(Color.Transparent, palette.primary.copy(alpha = 0.8f), palette.secondary.copy(alpha = 0.8f), Color.Transparent))
    onDrawBehind {
        drawRoundRect(Color.Black.copy(alpha = 0.55f), Offset(0f, 3.dp.toPx()), size, r)
        drawRoundRect(body, cornerRadius = r)
        drawRoundRect(gloss, cornerRadius = r)
        drawRoundRect(bevel, cornerRadius = r, style = Stroke(1.dp.toPx()))
        drawLine(neon, Offset(size.width * 0.12f, 0.5f), Offset(size.width * 0.88f, 0.5f), 1.dp.toPx())
    }
}

private fun Modifier.recessedWell(palette: com.lebaillyapp.soundreactiveshaderplayground.ui.screen.ThemePalette, radiusDp: Float = 9f): Modifier =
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

private fun DrawScope.machinedKnobCap(turn: Float, accent: Color, palette: com.lebaillyapp.soundreactiveshaderplayground.ui.screen.ThemePalette) {
    val r = size.minDimension / 2f
    val clamped = turn.coerceIn(0f, 1f)
    val arc = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
    drawArc(Color.Black.copy(alpha = 0.75f), 135f, 270f, false, style = arc)
    drawArc(accent.copy(alpha = 0.24f), 135f, 270f * clamped, false, style = Stroke(8.dp.toPx(), cap = StrokeCap.Round))
    drawArc(accent, 135f, 270f * clamped, false, style = arc)
    drawCircle(Brush.radialGradient(listOf(Color.Black.copy(alpha = 0.7f), Color.Transparent), center + Offset(0f, r * 0.2f), r), r, center + Offset(0f, r * 0.2f))
    drawCircle(palette.well, r * 0.76f)
    val start = 135f + 270f * clamped
    fun polar(deg: Float, radius: Float) = center + Offset(cos(deg * PI.toFloat() / 180f), sin(deg * PI.toFloat() / 180f)) * radius
    for (i in 0 until 40) {
        drawLine(Color.White.copy(alpha = 0.22f), polar(start + i * 9f, r * 0.66f), polar(start + i * 9f, r * 0.75f), 1.dp.toPx())
    }
    drawCircle(
        Brush.sweepGradient(listOf(palette.knobDark, palette.knobLight, palette.knobDark, palette.knobLight, palette.knobDark)),
        r * 0.62f
    )
    for (i in 1..6) drawCircle(Color.Black.copy(alpha = 0.08f), r * 0.09f * i, style = Stroke(1f))
    drawLine(palette.well, polar(start, r * 0.22f), polar(start, r * 0.56f), 3.dp.toPx(), StrokeCap.Round)
}

@Composable
fun VScreenC(viewModel: PlaybackViewModel) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    // Never read in composition here: visuals read them in draw scope.
    val wave = viewModel.waveform.collectAsState()
    val fft = viewModel.fft.collectAsState()
    val analysis = viewModel.audioAnalysis.collectAsState()

    var granted by rememberSaveable { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(viewModel::load) }
    LaunchedEffect(granted) { viewModel.onAudioCapturePermissionChanged(granted) }
    val askPermission = { permission.launch(Manifest.permission.RECORD_AUDIO) }

    var theme by rememberSaveable { mutableStateOf(_root_ide_package_.com.lebaillyapp.soundreactiveshaderplayground.ui.screen.WorkbenchTheme.DONUT_AUBERGINE) }
    val p =
        _root_ide_package_.com.lebaillyapp.soundreactiveshaderplayground.ui.screen.paletteFor(theme)
    val tilt = rememberGravityTilt()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val resolution = rememberSaveable { mutableFloatStateOf(23f) }
    val relief = rememberSaveable { mutableFloatStateOf(1.5f) }
    val detail = rememberSaveable { mutableFloatStateOf(1f) }
    var gain by rememberSaveable { mutableFloatStateOf(100f) }
    var zoom by rememberSaveable { mutableFloatStateOf(1.5f) }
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
    LaunchedEffect(Unit) {
        var last = 0L
        var hold = 0f
        while (true) withFrameNanos { now ->
            val peak = analysis.value.peak
            if (peak >= peakHold.floatValue) { peakHold.floatValue = peak; hold = 0.7f }
            else if (hold > 0f) hold -= (now - last) / 1e9f
            else if (peakHold.floatValue > 0f) peakHold.floatValue = max(peak, peakHold.floatValue - (now - last) / 1.2e9f)
            last = now
        }
    }

    Column(Modifier.fillMaxSize().tactileBackdrop(tilt, p).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                GlowLabel("SRSP", p.ink, 20, mono = true)
                GlowLabel(state.errorMessage ?: "SOUND REACTIVE / AUDIO ENGINE", if (state.errorMessage != null) p.error else p.inkMuted, 9)
            }
            Chip("PLAY", state.isPlaying, p) {}
            Spacer(Modifier.width(6.dp))
            Chip(if (granted) "CAP" else "ENABLE CAPTURE", state.isVisualizerRunning, p) { if (!granted) askPermission() }
        }

        // THE ORB: full-track radial timeline (drag to seek) around the terrain.
        val onSeek by rememberUpdatedState { f: Float -> seek = f }
        val onSeekDone by rememberUpdatedState { seek?.let { viewModel.seekTo((it * state.durationMs).toLong()) }; seek = null }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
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
                Canvas(Modifier.fillMaxSize()) {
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
            GlowLabel(formatTime((progress * state.durationMs).toLong()), p.ink, 22, mono = true, modifier = Modifier.align(Alignment.BottomCenter))
        }

        // DECK: four pages instead of one long scroll.
        Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp).machinedPlate(p, 18f).padding(10.dp)) {
            Row(Modifier.fillMaxWidth().recessedWell(p, 10f).padding(3.dp)) {
                listOf("SIGNAL", "BANDS", "DATA", "TUNE").forEachIndexed { i, name ->
                    Box(Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(if (tab == i) p.primary else Color.Transparent).clickable { tab = i }.padding(vertical = 7.dp), contentAlignment = Alignment.Center) {
                        GlowLabel(name, if (tab == i) p.onPrimary else p.inkMuted, 10)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Column(Modifier.fillMaxWidth().height(212.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (tab) {
                    0 -> {
                        val path = remember { Path() }
                        Canvas(Modifier.fillMaxWidth().height(100.dp).recessedWell(p)) {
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
                        Canvas(Modifier.fillMaxWidth().height(56.dp).recessedWell(p)) {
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
                        Canvas(Modifier.fillMaxWidth().height(14.dp).recessedWell(p, 4f)) {
                            val a = analysis.value
                            drawRect(Brush.horizontalGradient(listOf(p.primary, p.secondary, p.warn)), size = Size(size.width * a.amplitude, size.height))
                            for (i in 1..29) drawLine(p.well, Offset(size.width * i / 30f, 0f), Offset(size.width * i / 30f, size.height), 2.dp.toPx())
                            drawRect(p.ink, Offset(size.width * peakHold.floatValue - 3f, 0f), Size(3f, size.height))
                        }
                        Isolate {
                            val a = analysis.value
                            SpecRow("VU / PEAK", String.format(Locale.ROOT, "%5.1f%% / %5.1f%%", a.amplitude * 100, peakHold.floatValue * 100), p)
                            SpecRow(if (a.transient > 0.5f) "● TRANSIENT" else "○ TRANSIENT", if (a.samplingRateHz > 0) formatHz(a.samplingRateHz.toFloat()) else "—", p)
                        }
                    }
                    1 -> Row(Modifier.fillMaxWidth().height(212.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Canvas(Modifier.weight(1f).fillMaxHeight().recessedWell(p)) {
                            val a = analysis.value
                            listOf(a.low to p.primary, a.mid to p.secondary, a.high to p.ink).forEachIndexed { b, (v, color) ->
                                val w = size.width / 3f
                                for (s in 0 until 20) drawRect(
                                    color.copy(alpha = if (s < v * 20) 1f else 0.1f),
                                    Offset(b * w + w * 0.18f, size.height * (19 - s) / 20f + 3f), Size(w * 0.64f, size.height / 20f - 5f)
                                )
                            }
                        }
                        // Nested wireframe cubes, one per band.
                        val clock = remember { mutableFloatStateOf(0f) }
                        LaunchedEffect(Unit) { while (true) withFrameNanos { clock.floatValue = (it % 62_831_853_000L) / 1e9f } }
                        Canvas(Modifier.weight(1f).fillMaxHeight().recessedWell(p)) {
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
                    2 -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            val m = state.captureMetrics
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                CircularMeter("PEAK", m.peakDb, p); CircularMeter("RMS", m.rmsDb, p)
                            }
                            SpecRow("STATE", if (!granted) "NO PERM" else if (state.isVisualizerRunning) "ACTIVE" else "IDLE", p)
                            SpecRow("SESSION", state.audioSessionId?.toString() ?: "—", p)
                            SpecRow("SIZE", if (state.captureSize > 0) "${state.captureSize} B" else "—", p)
                            SpecRow("RATE", state.captureRateHz?.let(::formatHz) ?: "—", p)
                            SpecRow("SAMPLE", if (m.samplingRateHz > 0) formatHz(m.samplingRateHz.toFloat()) else "—", p)
                            SpecRow("MEASURE", if (m.measurementAvailable) "OK" else "N/A", p)
                            state.visualizerErrorMessage?.let { GlowLabel(it, p.error, 9) }
                            GlowLabel("audiofx.Visualizer", p.inkMuted, 8)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Isolate { HexWell("WAVEFORM", wave.value, p) }
                            Isolate { HexWell("FFT", fft.value, p) }
                        }
                    }
                    else -> {
                        @Composable fun knob(name: String, v: Float, range: ClosedFloatingPointRange<Float>, steps: Int, def: Float, fmt: String, set: (Float) -> Unit) =
                            MachinedKnob(name, v, range, steps, def, fmt, p.primary, p, 44.dp, 76.dp, set)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            knob("Resolution", resolution.floatValue, 17f..81f, 64, 33f, "%.0f") { resolution.floatValue = it }
                            knob("Relief", relief.floatValue, 0.5f..2.5f, 20, 1.5f, "%.1fx") { relief.floatValue = it }
                            knob("Detail", detail.floatValue, 0.2f..2f, 18, 1f, "%.1fx") { detail.floatValue = it }
                            knob("Volume", gain, 0f..100f, 20, 100f, "%.0f%%") { gain = it }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            knob("Zoom", zoom, 0.5f..6f, 22, 1.5f, "%.2fx") { zoom = it }
                            knob("Sensitivity", sens, 0.5f..5f, 18, 1.8f, "%.2fx") { sens = it }
                            knob("Response", response, 0.3f..10f, 97, 3.9f, "%.1f") { response = it }
                        }
                        _root_ide_package_.com.lebaillyapp.soundreactiveshaderplayground.ui.screen.WorkbenchTheme.entries.chunked(3).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                row.forEach { Chip(it.tag, it == theme, p, Modifier.weight(1f)) { theme = it } }
                            }
                        }
                    }
                }
            }
        }

        // TRANSPORT
        val art = remember(state.artworkData) { state.artworkData?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(52.dp).recessedWell(p, 12f).clickable { picker.launch(arrayOf("audio/*")) }, contentAlignment = Alignment.Center) {
                if (art != null) Image(art, "Open audio", Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else GlowLabel("+", p.primary, 26)
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(state.title, color = p.ink, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.basicMarquee())
                GlowLabel("${state.artist ?: state.albumArtist ?: "Unknown artist"} · ${state.album ?: "Unknown album"}", p.inkMuted, 10)
                GlowLabel(formatTime(state.durationMs), p.primary, 10, mono = true)
            }
            Canvas(
                Modifier.size(68.dp).clip(CircleShape).semantics { contentDescription = if (state.isPlaying) "Pause" else "Play" }
                    .clickable(enabled = state.hasMedia, onClick = viewModel::togglePlayback)
            ) {
                drawCircle(Brush.radialGradient(listOf(p.primary.copy(alpha = 0.5f), Color.Transparent)))
                drawCircle(Brush.verticalGradient(listOf(p.knobLight, p.knobDark)), size.width * 0.42f)
                drawCircle(if (state.hasMedia) p.primary else p.border, size.width * 0.34f)
                val u = size.width * 0.11f
                if (state.isPlaying) for (dx in floatArrayOf(-u, u * 0.3f)) drawRect(p.onPrimary, center + Offset(dx, -u), Size(u * 0.7f, u * 2))
                else drawPath(Path().apply { moveTo(center.x - u * 0.6f, center.y - u); lineTo(center.x + u, center.y); lineTo(center.x - u * 0.6f, center.y + u); close() }, p.onPrimary)
            }
        }
    }
}

@Composable
private fun Chip(text: String, on: Boolean, p: com.lebaillyapp.soundreactiveshaderplayground.ui.screen.ThemePalette, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.clip(CircleShape).background(p.well).border(1.dp, if (on) p.primary else p.border, CircleShape)
            .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) { GlowLabel(text, if (on) p.primary else p.inkMuted, 9, mono = true) }
}

@Composable
private fun TerrainLens(
    trackKey: String, isPlaying: Boolean, positionMs: Long, durationMs: Long, analysis: State<AudioAnalysis>,
    resolution: State<Float>, reliefState: State<Float>, detailState: State<Float>, palette: com.lebaillyapp.soundreactiveshaderplayground.ui.screen.ThemePalette
) {
    val historyColumns = 96
    val history = remember(trackKey) { Array(historyColumns) { Array(17) { FloatArray(5) } } }
    val visited = remember(trackKey) { BooleanArray(historyColumns) }
    val mesh = remember { TerrainMeshC() }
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
                if (previousFrameNanos != 0L) {
                    val deltaSeconds = ((frameNanos - previousFrameNanos) / 1_000_000_000f)
                        .coerceIn(0f, 0.05f)
                    autoRotation = (autoRotation + deltaSeconds * 0.16f) % fullTurn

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


    Box(Modifier.fillMaxSize().pointerInput(trackKey) {
        detectTransformGestures { _, pan, zoomChange, _ ->
            viewRotation = (viewRotation + pan.x * 0.008f) % (2f * PI.toFloat())
            viewTilt = (viewTilt + pan.y * 0.004f).coerceIn(0.25f, 1.55f)
            zoom = (zoom * zoomChange).coerceIn(0.65f, 1.85f)
        }
    }) {
        Canvas(Modifier.fillMaxSize()) {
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
private class TerrainMeshC {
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
private fun MachinedKnob(
    name: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    default: Float,
    format: String,
    accent: Color,
    palette: com.lebaillyapp.soundreactiveshaderplayground.ui.screen.ThemePalette,
    knobSize: androidx.compose.ui.unit.Dp = 56.dp,
    itemWidth: androidx.compose.ui.unit.Dp = 76.dp,
    onChange: (Float) -> Unit
) {
    val span = range.endInclusive - range.start
    val current by rememberUpdatedState(value)
    val change by rememberUpdatedState(onChange)
    val haptic = LocalHapticFeedback.current
    fun snap(f: Float) = range.start + (f.coerceIn(0f, 1f) * steps).roundToInt() * span / steps

    Column(
        modifier = Modifier
            .width(itemWidth)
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
        Canvas(Modifier.size(knobSize)) { machinedKnobCap((value - range.start) / span, accent, palette) }
        GlowLabel(String.format(Locale.ROOT, format, value), palette.ink, 11, mono = true)
        Text(name.uppercase(Locale.ROOT), color = palette.inkMuted, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
    }
}

/**
 * Draws a compact circular dB meter inspired by classic hardware level indicators.
 */
@Composable
private fun CircularMeter(name: String, db: Float?, palette: com.lebaillyapp.soundreactiveshaderplayground.ui.screen.ThemePalette) {
    val level = (((db ?: -60f) + 60f) / 60f).coerceIn(0f, 1f)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier.size(66.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val radius = size.minDimension * 0.37f
                val stroke = 4.dp.toPx()
                val startAngle = 135f
                val sweepAngle = 270f

                drawArc(
                    color = palette.border.copy(alpha = 0.48f),
                    startAngle = startAngle,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )

                if (level > 0f) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(
                                palette.primary,
                                palette.secondary,
                                palette.warn,
                                palette.error
                            )
                        ),
                        startAngle = startAngle,
                        sweepAngle = sweepAngle * level,
                        useCenter = false,
                        style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                }

                for (tick in 0..20) {
                    val angle = (startAngle + sweepAngle * tick / 20f) * PI.toFloat() / 180f
                    val outer = Offset(
                        center.x + cos(angle) * (radius + 5.dp.toPx()),
                        center.y + sin(angle) * (radius + 5.dp.toPx())
                    )
                    val inner = Offset(
                        center.x + cos(angle) * (radius + 1.dp.toPx()),
                        center.y + sin(angle) * (radius + 1.dp.toPx())
                    )
                    drawLine(
                        color = palette.inkMuted.copy(alpha = 0.7f),
                        start = inner,
                        end = outer,
                        strokeWidth = if (tick % 5 == 0) 1.4.dp.toPx() else 0.8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                val needleAngle = (startAngle + sweepAngle * level) * PI.toFloat() / 180f
                drawLine(
                    color = palette.ink,
                    start = center,
                    end = Offset(
                        center.x + cos(needleAngle) * radius * 0.78f,
                        center.y + sin(needleAngle) * radius * 0.78f
                    ),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(palette.primary, radius = 2.4.dp.toPx())
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    db?.let { String.format(Locale.ROOT, "%.0f", it) } ?: "—",
                    color = palette.ink,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    "dB",
                    color = palette.inkMuted,
                    fontSize = 7.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        Text(
            name,
            color = palette.inkMuted,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun HexWell(name: String, buffer: ByteArray?, palette: com.lebaillyapp.soundreactiveshaderplayground.ui.screen.ThemePalette) {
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
private fun SpecRow(label: String, value: String, palette: com.lebaillyapp.soundreactiveshaderplayground.ui.screen.ThemePalette) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, color = palette.inkMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
        Text(value, color = palette.ink, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun GlowLabel(text: String, color: Color, size: Int, mono: Boolean = false, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = size.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = if (mono) TextStyle(shadow = Shadow(color.copy(alpha = 0.5f), blurRadius = 10f)) else TextStyle.Default,
        fontFamily = if (mono) FontFamily.Monospace else FontFamily.SansSerif,
        fontWeight = FontWeight.Bold
    )
}

/** A restart scope of its own: state read inside only invalidates this block. */
@Composable
private fun Isolate(content: @Composable () -> Unit) = content()

private fun formatTime(milliseconds: Long): String {
    val totalSeconds = max(0L, milliseconds) / 1000L
    return String.format(Locale.ROOT, "%d:%02d", totalSeconds / 60L, totalSeconds % 60L)
}

private fun formatHz(value: Float): String = String.format(Locale.ROOT, "%.1f Hz", value)