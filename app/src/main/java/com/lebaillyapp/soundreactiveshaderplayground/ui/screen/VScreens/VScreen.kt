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
fun VScreen(viewModel: PlaybackViewModel) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    val waveform = viewModel.waveform.collectAsState()
    val fft = viewModel.fft.collectAsState()
    val audioAnalysis = viewModel.audioAnalysis.collectAsState()

    var hasAudioPermission by rememberSaveable {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasAudioPermission = it }
    val audioLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let(viewModel::load) }
    LaunchedEffect(hasAudioPermission) { viewModel.onAudioCapturePermissionChanged(hasAudioPermission) }

    var activeTheme by rememberSaveable { mutableStateOf(com.lebaillyapp.soundreactiveshaderplayground.ui.screen.WorkbenchTheme.DONUT_AUBERGINE) }
    var masterGain by rememberSaveable { mutableFloatStateOf(100f) }
    val palette =
        _root_ide_package_.com.lebaillyapp.soundreactiveshaderplayground.ui.screen.paletteFor(
            activeTheme
        )
    val tilt = rememberGravityTilt()

    var themeDrawerExpanded by rememberSaveable { mutableStateOf(false) }
    var viewportExpanded by rememberSaveable { mutableStateOf(false) }
    var captureExpanded by rememberSaveable { mutableStateOf(true) }
    var rawDataExpanded by rememberSaveable { mutableStateOf(true) }
    var isSeeking by rememberSaveable { mutableStateOf(false) }
    var seekPosition by rememberSaveable { mutableFloatStateOf(0f) }
    val duration = max(state.durationMs.toFloat(), 1f)

    LaunchedEffect(state.positionMs, isSeeking) {
        if (!isSeeking) seekPosition = state.positionMs.toFloat()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .tactileBackdrop(tilt, palette)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .machinedPlate(palette, radiusDp = 0f)
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 9.dp)
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    GlowLabel("SRSP", palette.ink, 19, mono = true)
                    Text("SOUND REACTIVE / AUDIO ENGINE", color = palette.inkMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace, letterSpacing = 1.2.sp)
                }
                StatusDot("PLAY", state.isPlaying, palette.primary, palette)
                Spacer(Modifier.width(8.dp))
                StatusDot("CAP", state.isVisualizerRunning, palette.secondary, palette)
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(palette.well)
                        .border(1.dp, palette.border, RoundedCornerShape(6.dp))
                        .clickable { themeDrawerExpanded = !themeDrawerExpanded }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (themeDrawerExpanded) "SKIN −" else activeTheme.tag,
                        color = palette.primary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            if (themeDrawerExpanded) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    com.lebaillyapp.soundreactiveshaderplayground.ui.screen.WorkbenchTheme.entries.chunked(3).forEach { rowThemes ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowThemes.forEach { theme ->
                                val selected = theme == activeTheme
                                val bg by animateColorAsState(
                                    targetValue = if (selected) palette.primary else palette.well,
                                    animationSpec = tween(160),
                                    label = "skinSelect"
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(bg)
                                        .border(1.dp, if (selected) palette.primary else palette.border, RoundedCornerShape(8.dp))
                                        .clickable { activeTheme = theme }
                                        .padding(horizontal = 8.dp, vertical = 7.dp),
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Text(
                                        text = theme.tag,
                                        color = if (selected) palette.onPrimary else palette.ink,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = theme.label,
                                        color = if (selected) palette.onPrimary.copy(alpha = 0.8f) else palette.inkMuted,
                                        fontSize = 8.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            Isolate {
                TerrainGridSection(
                    trackKey = state.title,
                    isPlaying = state.isPlaying,
                    positionMs = state.positionMs,
                    durationMs = state.durationMs,
                    low = audioAnalysis.value.low,
                    mid = audioAnalysis.value.mid,
                    high = audioAnalysis.value.high,
                    amplitude = audioAnalysis.value.amplitude,
                    transient = audioAnalysis.value.transient,
                    palette = palette
                )
            }


            Isolate {
                ScopeWell(waveform.value, viewportExpanded, palette) { viewportExpanded = !viewportExpanded }
            }


            Isolate {
                SignalAnalysisSection(
                    low = audioAnalysis.value.low,
                    mid = audioAnalysis.value.mid,
                    high = audioAnalysis.value.high,
                    palette = palette
                )
            }

            Isolate {
                DynamicsMetricsSection(
                    transient = audioAnalysis.value.transient,
                    samplingRateHz = audioAnalysis.value.samplingRateHz,
                    amplitude = audioAnalysis.value.amplitude,
                    peak = audioAnalysis.value.peak,
                    palette = palette
                )
            }



            Isolate {
                OverviewWithKnobs(
                    trackKey = state.title,
                    waveform = waveform.value,
                    positionMs = state.positionMs,
                    durationMs = state.durationMs,
                    palette = palette
                )
            }



            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalAlignment = Alignment.Top
            ) {
                CapturePlate(
                    modifier = Modifier.weight(1f),
                    isPermissionGranted = hasAudioPermission,
                    isRunning = state.isVisualizerRunning,
                    expanded = captureExpanded,
                    sessionId = state.audioSessionId,
                    captureSize = state.captureSize,
                    captureRateHz = state.captureRateHz,
                    metrics = state.captureMetrics,
                    errorMessage = state.visualizerErrorMessage,
                    onToggle = { captureExpanded = !captureExpanded },
                    palette = palette
                )

                val inspectorModifier = Modifier.weight(1f)
                Isolate {
                    InspectorPlate(
                        modifier = inspectorModifier,
                        waveform = waveform.value,
                        fft = fft.value,
                        expanded = rawDataExpanded,
                        onToggle = { rawDataExpanded = !rawDataExpanded },
                        palette = palette
                    )
                }
            }


            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MasterGainTile(
                    value = masterGain,
                    onValueChange = { masterGain = it },
                    palette = palette,
                    modifier = Modifier.weight(1f)
                )
                CapturePermissionTile(
                    isPermissionGranted = hasAudioPermission,
                    isRunning = state.isVisualizerRunning,
                    onRequestPermission = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                    palette = palette,
                    modifier = Modifier.weight(1f)
                )
            }



            state.errorMessage?.let { message ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = palette.error.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, palette.error.copy(alpha = 0.6f))
                ) {
                    Text(message, color = palette.error, fontSize = 11.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(10.dp))
                }
            }
        }

        MergedTransportStrip(
            title = state.title,
            artist = state.artist ?: state.albumArtist ?: "Unknown artist",
            album = state.album ?: "Unknown album",
            artworkData = state.artworkData,
            isPlaying = state.isPlaying,
            hasMedia = state.hasMedia,
            position = seekPosition,
            duration = duration,
            positionMs = seekPosition.toLong(),
            durationMs = state.durationMs,
            onSeekChange = { seekPosition = it; isSeeking = true },
            onSeekFinished = { viewModel.seekTo(seekPosition.toLong()); isSeeking = false },
            onTogglePlayback = viewModel::togglePlayback,
            onChooseFile = { audioLauncher.launch(arrayOf("audio/*")) },
            palette = palette
        )
    }
}

/** A restart scope of its own: state read inside only invalidates this block. */
@Composable
private fun Isolate(content: @Composable () -> Unit) = content()

@Composable
private fun StatusDot(label: String, active: Boolean, color: Color, palette: com.lebaillyapp.soundreactiveshaderplayground.ui.screen.ThemePalette) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(palette.well)
            .border(1.dp, if (active) color.copy(alpha = 0.7f) else palette.border, CircleShape)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(if (active) color else palette.border))
        Text(label, color = if (active) palette.ink else palette.inkMuted, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun ScopeWell(waveform: ByteArray?, expanded: Boolean, palette: com.lebaillyapp.soundreactiveshaderplayground.ui.screen.ThemePalette, onToggle: () -> Unit) {
    val tracePath = remember { Path() }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .height(if (expanded) 168.dp else 84.dp)
            .recessedWell(palette)
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val midY = h * 0.5f
            for (i in 1..3) {
                val y = h * i / 4f
                drawLine(
                    brush = Brush.horizontalGradient(listOf(Color.Transparent, palette.border.copy(alpha = 0.45f), Color.Transparent)),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx()
                )
            }
            drawLine(
                brush = Brush.horizontalGradient(listOf(palette.border.copy(alpha = 0.25f), palette.border, palette.border.copy(alpha = 0.25f))),
                start = Offset(0f, midY),
                end = Offset(w, midY),
                strokeWidth = 1.2.dp.toPx()
            )
            val data = waveform ?: return@Canvas
            if (data.size < 2) return@Canvas
            tracePath.reset()
            val amp = h * 0.35f
            data.forEachIndexed { i, sample ->
                val x = i.toFloat() / (data.size - 1) * w
                val norm = ((sample.toInt() and 0xFF) - 128) / 128f
                val y = midY - norm * amp
                if (i == 0) tracePath.moveTo(x, y) else tracePath.lineTo(x, y)
            }
            val traceBrush = Brush.horizontalGradient(
                listOf(palette.primary.copy(alpha = 0.72f), palette.secondary, palette.primary, palette.secondary.copy(alpha = 0.72f))
            )
            drawPath(
                path = tracePath,
                brush = Brush.verticalGradient(listOf(palette.secondary.copy(alpha = 0.35f), palette.primary.copy(alpha = 0.14f), palette.secondary.copy(alpha = 0.35f))),
                style = Stroke(7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                blendMode = BlendMode.Plus
            )
            drawPath(tracePath, brush = traceBrush, style = Stroke(1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        Column(Modifier.padding(12.dp)) {
            GlowLabel("AGSL / INPUT VIEWPORT", palette.primary, 10, mono = true)
            Text(if (waveform != null) "LIVE WAVEFORM INPUT" else "WAITING FOR SIGNAL", color = Color(0xFFB7C0CC), fontSize = 9.sp, fontFamily = FontFamily.Monospace)
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(palette.plateTop)
                .border(1.dp, palette.border, RoundedCornerShape(7.dp))
                .clickable(onClick = onToggle)
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text(if (expanded) "COLLAPSE" else "EXPAND", color = palette.primary, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
        }
    }
}

/**
 * Displays a slowly rotating 3D wireframe terrain mapped across the complete track timeline.
 * Low frequencies shape broad hills, mids add ridges and highs add fine surface detail.
 */
@Composable
private fun TerrainGridSection(
    trackKey: String,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    low: Float,
    mid: Float,
    high: Float,
    amplitude: Float,
    transient: Float,
    palette: com.lebaillyapp.soundreactiveshaderplayground.ui.screen.ThemePalette
) {
    val historyColumns = 96
    val history = remember(trackKey) {
        Array(historyColumns) { Array(17) { FloatArray(5) } }
    }
    val visited = remember(trackKey) { BooleanArray(historyColumns) }

    var autoRotation by remember(trackKey) { mutableFloatStateOf(0f) }
    var viewRotation by rememberSaveable(trackKey) { mutableFloatStateOf(0f) }
    var viewTilt by rememberSaveable(trackKey) { mutableFloatStateOf(1.48f) }
    var zoom by rememberSaveable(trackKey) { mutableFloatStateOf(1f) }

    // Topography controls.
    var gridResolution by rememberSaveable(trackKey) { mutableFloatStateOf(23f) }
    var relief by rememberSaveable(trackKey) { mutableFloatStateOf(1.5f) }
    var detail by rememberSaveable(trackKey) { mutableFloatStateOf(1f) }

    val playingState by rememberUpdatedState(isPlaying)
    val positionState by rememberUpdatedState(positionMs)
    val durationState by rememberUpdatedState(durationMs)
    val lowState by rememberUpdatedState(low)
    val midState by rememberUpdatedState(mid)
    val highState by rememberUpdatedState(high)
    val amplitudeState by rememberUpdatedState(amplitude)
    val transientState by rememberUpdatedState(transient)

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
                                lowState.coerceIn(0f, 1f),
                                midState.coerceIn(0f, 1f),
                                highState.coerceIn(0f, 1f),
                                amplitudeState.coerceIn(0f, 1f),
                                transientState.coerceIn(0f, 1f)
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

    val rows = gridResolution.roundToInt().coerceIn(17, 81)
    val mesh = remember { TerrainMesh() }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text("TERRAIN MAP", color = palette.ink, fontSize = 12.sp,
                    fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                Text("Full-track timeline / 3D wireframe", color = palette.inkMuted, fontSize = 9.sp)
            }
            GlowLabel(if (isPlaying) "LIVE TOPOGRAPHY" else "HISTORY HOLD", palette.primary, 9, mono = true)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(206.dp)
                .recessedWell(palette, 10f)
                .pointerInput(trackKey) {
                    detectTransformGestures { _, pan, zoomChange, _ ->
                        viewRotation = (viewRotation + pan.x * 0.008f) % (2f * PI.toFloat())
                        viewTilt = (viewTilt + pan.y * 0.004f).coerceIn(0.25f, 1.55f)
                        zoom = (zoom * zoomChange).coerceIn(0.65f, 1.85f)
                    }
                }
                .padding(horizontal = 8.dp, vertical = 7.dp)
        ) {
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

            Text(
                "DRAG: ROTATE / TILT     PINCH: ZOOM",
                modifier = Modifier.align(Alignment.BottomStart).padding(5.dp),
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 7.sp,
                fontFamily = FontFamily.Monospace
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().machinedPlate(palette).padding(horizontal = 5.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MachinedKnob(
                name = "Resolution", value = gridResolution, range = 17f..81f, steps = 63,
                default = 33f, format = "%.0f", accent = palette.primary, palette = palette,
                knobSize = 48.dp, itemWidth = 82.dp, onChange = { gridResolution = it }
            )
            MachinedKnob(
                name = "Relief", value = relief, range = 0.5f..2.5f, steps = 20,
                default = 1.5f, format = "%.1fx", accent = palette.secondary, palette = palette,
                knobSize = 48.dp, itemWidth = 82.dp, onChange = { relief = it }
            )
            MachinedKnob(
                name = "Detail", value = detail, range = 0.2f..2f, steps = 18,
                default = 1f, format = "%.1fx", accent = palette.ink, palette = palette,
                knobSize = 48.dp, itemWidth = 82.dp, onChange = { detail = it }
            )
        }
    }
}

/** Reused across frames: vertex buffers and one line batch per elevation band. */
private class TerrainMesh {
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

/**
 * Displays the analyzer's three frequency bands as a nested wireframe model
 * alongside their current numeric levels.
 */
@Composable
private fun SignalAnalysisSection(
    low: Float,
    mid: Float,
    high: Float,
    palette: com.lebaillyapp.soundreactiveshaderplayground.ui.screen.ThemePalette
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            CubicSignalTile(
                low = low,
                mid = mid,
                high = high,
                palette = palette,
                modifier = Modifier.weight(1f)
            )
            BandValuesTile(
                low = low,
                mid = mid,
                high = high,
                palette = palette,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * Renders three independently scaled wireframe cubes driven by their frequency bands.
 */
@Composable
private fun CubicSignalTile(
    low: Float,
    mid: Float,
    high: Float,
    palette: com.lebaillyapp.soundreactiveshaderplayground.ui.screen.ThemePalette,
    modifier: Modifier = Modifier
) {
    val animatedLow by animateFloatAsState(
        targetValue = low.coerceIn(0f, 1f),
        animationSpec = tween(90),
        label = "lowCubeScale"
    )
    val animatedMid by animateFloatAsState(
        targetValue = mid.coerceIn(0f, 1f),
        animationSpec = tween(90),
        label = "midCubeScale"
    )
    val animatedHigh by animateFloatAsState(
        targetValue = high.coerceIn(0f, 1f),
        animationSpec = tween(90),
        label = "highCubeScale"
    )

    // Keep the latest smoothed band values available to the frame loop.
    val lowValue by rememberUpdatedState(animatedLow)
    val midValue by rememberUpdatedState(animatedMid)
    val highValue by rememberUpdatedState(animatedHigh)

    // Each axis owns its own wrapped angle. Wrapping a shared base angle and
    // multiplying it for secondary axes caused discontinuities at 2π.
    var lowRotation by remember { mutableStateOf(Triple(0f, 0f, 0f)) }
    var midRotation by remember { mutableStateOf(Triple(0f, 0f, 0f)) }
    var highRotation by remember { mutableStateOf(Triple(0f, 0f, 0f)) }

    LaunchedEffect(Unit) {
        val fullTurn = 2f * PI.toFloat()
        var previousFrameNanos = 0L

        while (true) {
            withFrameNanos { frameNanos ->
                if (previousFrameNanos != 0L) {
                    val deltaSeconds =
                        ((frameNanos - previousFrameNanos) / 1_000_000_000f)
                            .coerceIn(0f, 0.05f)

                    // Energy controls angular velocity. Each axis has its own
                    // phase accumulator and direction, so no derived angle jumps.
                    val lowSpeed = 0.35f + lowValue * 5.2f
                    val midSpeed = 0.25f + midValue * 6.0f
                    val highSpeed = 0.20f + highValue * 6.8f

                    lowRotation = Triple(
                        (lowRotation.first + deltaSeconds * lowSpeed * 0.34f) % fullTurn,
                        (lowRotation.second + deltaSeconds * lowSpeed) % fullTurn,
                        (lowRotation.third + deltaSeconds * lowSpeed * 0.18f) % fullTurn
                    )
                    midRotation = Triple(
                        (midRotation.first - deltaSeconds * midSpeed) % fullTurn,
                        (midRotation.second + deltaSeconds * midSpeed * 0.22f) % fullTurn,
                        (midRotation.third + deltaSeconds * midSpeed * 0.58f) % fullTurn
                    )
                    highRotation = Triple(
                        (highRotation.first + deltaSeconds * highSpeed * 0.46f) % fullTurn,
                        (highRotation.second - deltaSeconds * highSpeed * 0.62f) % fullTurn,
                        (highRotation.third - deltaSeconds * highSpeed) % fullTurn
                    )
                }
                previousFrameNanos = frameNanos
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .machinedPlate(palette)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            "VOLUME MODEL",
            color = palette.inkMuted,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 2.dp, vertical = 1.dp)
        ) {
            val centerX = size.width * 0.5f
            val centerY = size.height * 0.53f
            val unit = size.minDimension * 0.39f
            val edges = arrayOf(
                0 to 1, 0 to 2, 0 to 4,
                1 to 3, 1 to 5,
                2 to 3, 2 to 6,
                3 to 7,
                4 to 5, 4 to 6,
                5 to 7,
                6 to 7
            )

            fun drawCube(
                scale: Float,
                color: Color,
                angleX: Float,
                angleY: Float,
                angleZ: Float
            ) {
                val half = unit * scale
                val cosX = cos(angleX)
                val sinX = sin(angleX)
                val cosY = cos(angleY)
                val sinY = sin(angleY)
                val cosZ = cos(angleZ)
                val sinZ = sin(angleZ)

                val points = Array(8) { index ->
                    val x = if ((index and 1) == 0) -half else half
                    val y = if ((index and 2) == 0) -half else half
                    val z = if ((index and 4) == 0) -half else half

                    val rotatedY = y * cosX - z * sinX
                    val rotatedZx = y * sinX + z * cosX
                    val rotatedXy = x * cosY + rotatedZx * sinY
                    val rotatedZy = -x * sinY + rotatedZx * cosY
                    val rotatedX = rotatedXy * cosZ - rotatedY * sinZ
                    val rotatedYz = rotatedXy * sinZ + rotatedY * cosZ

                    val perspective = 3.8f / (3.8f + rotatedZy / (unit * 2.2f))
                    Offset(
                        centerX + rotatedX * perspective,
                        centerY + rotatedYz * perspective
                    )
                }

                edges.forEach { (edgeStart, edgeEnd) ->
                    drawLine(
                        color = color.copy(alpha = 0.90f),
                        start = points[edgeStart],
                        end = points[edgeEnd],
                        strokeWidth = 1.45.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            drawCube(
                scale = 0.72f + animatedLow * 0.34f,
                color = palette.primary,
                angleX = lowRotation.first,
                angleY = lowRotation.second,
                angleZ = lowRotation.third
            )
            drawCube(
                scale = 0.42f + animatedMid * 0.28f,
                color = palette.secondary,
                angleX = midRotation.first,
                angleY = midRotation.second,
                angleZ = midRotation.third
            )
            drawCube(
                scale = 0.16f + animatedHigh * 0.24f,
                color = palette.ink,
                angleX = highRotation.first,
                angleY = highRotation.second,
                angleZ = highRotation.third
            )
        }
        Text(
            "LOW / MID / HIGH",
            color = palette.inkMuted,
            fontSize = 7.sp,
            fontFamily = FontFamily.Monospace
        )
    }
}
/**
 * Shows readable percentage values for the analyzer's low, mid and high bands.
 */
@Composable
private fun BandValuesTile(
    low: Float,
    mid: Float,
    high: Float,
    palette: com.lebaillyapp.soundreactiveshaderplayground.ui.screen.ThemePalette,
    modifier: Modifier = Modifier
) {
    val animatedLow by animateFloatAsState(low.coerceIn(0f, 1f), tween(110), label = "lowBandValue")
    val animatedMid by animateFloatAsState(mid.coerceIn(0f, 1f), tween(110), label = "midBandValue")
    val animatedHigh by animateFloatAsState(high.coerceIn(0f, 1f), tween(110), label = "highBandValue")

    Column(
        modifier = modifier
            .fillMaxHeight()
            .machinedPlate(palette)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            "BAND LEVEL",
            color = palette.inkMuted,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
        BandValueRow("LOW", animatedLow, palette.primary, palette)
        BandValueRow("MID", animatedMid, palette.secondary, palette)
        BandValueRow("HIGH", animatedHigh, palette.ink, palette)
    }
}

/**
 * Displays one smoothed band value with a compact level bar.
 */
@Composable
private fun BandValueRow(
    label: String,
    value: Float,
    accent: Color,
    palette: com.lebaillyapp.soundreactiveshaderplayground.ui.screen.ThemePalette
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                label,
                color = palette.inkMuted,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Text(
                String.format(Locale.ROOT, "%5.1f%%", value * 100f),
                color = palette.ink,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .recessedWell(palette, 3f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(value)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(accent)
            )
        }
    }
}

/**
 * Displays transient activity, analyzer sampling rate and live amplitude levels.
 */
@Composable
private fun DynamicsMetricsSection(
    transient: Float,
    samplingRateHz: Int,
    amplitude: Float,
    peak: Float,
    palette: com.lebaillyapp.soundreactiveshaderplayground.ui.screen.ThemePalette
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        DynamicsMetricsTile(
            transient = transient,
            samplingRateHz = samplingRateHz,
            amplitude = amplitude,
            peak = peak,
            palette = palette
        )
    }
}

/**
 * Combines a transient pulse indicator with a VU meter and peak-hold marker.
 */
@Composable
private fun DynamicsMetricsTile(
    transient: Float,
    samplingRateHz: Int,
    amplitude: Float,
    peak: Float,
    palette: com.lebaillyapp.soundreactiveshaderplayground.ui.screen.ThemePalette
) {
    val scope = rememberCoroutineScope()
    var peakHold by remember { mutableFloatStateOf(0f) }
    var peakDecayJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(peak) {
        val currentPeak = peak.coerceIn(0f, 1f)
        if (currentPeak > peakHold + 0.005f) {
            peakHold = currentPeak
            peakDecayJob?.cancel()
            peakDecayJob = scope.launch {
                delay(700L)
                while (peakHold > 0f) {
                    peakHold = (peakHold - 0.025f).coerceAtLeast(0f)
                    delay(30L)
                }
            }
        }
    }

    val isTransient = transient > 0.5f
    val ledAlpha = if (isTransient) 1f else 0.22f
    val animatedAmplitude by animateFloatAsState(
        targetValue = amplitude.coerceIn(0f, 1f),
        animationSpec = tween(70),
        label = "amplitudeVu"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .machinedPlate(palette)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(0.82f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(13.dp)
                        .clip(CircleShape)
                        .background(palette.primary.copy(alpha = ledAlpha))
                        .border(
                            1.dp,
                            if (isTransient) palette.primary else palette.border,
                            CircleShape
                        )
                )
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        "TRANSIENT",
                        color = if (isTransient) palette.primary else palette.inkMuted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        if (isTransient) "TRIGGERED" else "STANDBY",
                        color = palette.inkMuted,
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "ANALYZER RATE",
                    color = palette.inkMuted,
                    fontSize = 7.sp,
                    fontFamily = FontFamily.Monospace
                )
                GlowLabel(
                    if (samplingRateHz > 0) formatHz(samplingRateHz.toFloat()) else "—",
                    palette.ink,
                    13,
                    mono = true
                )
            }
        }

        Column(
            modifier = Modifier.weight(1.35f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "AMPLITUDE / VU",
                    color = palette.inkMuted,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    String.format(Locale.ROOT, "%5.1f%%", animatedAmplitude * 100f),
                    color = palette.ink,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(17.dp)
                    .recessedWell(palette, 4f)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedAmplitude)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(palette.primary, palette.secondary, palette.warn)
                            )
                        )
                )
                Canvas(Modifier.fillMaxSize()) {
                    val markerX = size.width * peakHold.coerceIn(0f, 1f)
                    drawLine(
                        color = palette.ink,
                        start = Offset(markerX, 0f),
                        end = Offset(markerX, size.height),
                        strokeWidth = 2.dp.toPx()
                    )
                    for (tick in 1..9) {
                        val x = size.width * tick / 10f
                        drawLine(
                            color = palette.ink.copy(alpha = 0.22f),
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "VU",
                    color = palette.inkMuted,
                    fontSize = 7.sp,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    String.format(Locale.ROOT, "PEAK %5.1f%%", peakHold * 100f),
                    color = palette.secondary,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

@Composable
private fun OverviewWithKnobs(
    trackKey: String,
    waveform: ByteArray?,
    positionMs: Long,
    durationMs: Long,
    palette: com.lebaillyapp.soundreactiveshaderplayground.ui.screen.ThemePalette
) {
    val bucketCount = 512
    val overview = remember(trackKey, durationMs) { mutableStateListOf<Float>().apply { repeat(bucketCount) { add(0f) } } }
    val sums = remember(trackKey, durationMs) { FloatArray(bucketCount) }
    val counts = remember(trackKey, durationMs) { IntArray(bucketCount) }

    var zoom by rememberSaveable(trackKey, durationMs) { mutableFloatStateOf(1.50f) }
    var sensitivity by rememberSaveable(trackKey, durationMs) { mutableFloatStateOf(1.80f) }
    var response by rememberSaveable(trackKey, durationMs) { mutableFloatStateOf(3.88f) }

    LaunchedEffect(waveform, positionMs, durationMs) {
        if (waveform != null && waveform.isNotEmpty() && durationMs > 0L) {
            val p = (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
            val idx = (p * (bucketCount - 1)).toInt().coerceIn(0, bucketCount - 1)
            var sq = 0f
            for (s in waveform) {
                val c = ((s.toInt() and 0xFF) - 128) / 128f
                sq += c * c
            }
            sums[idx] += sqrt(sq / waveform.size.toFloat())
            counts[idx]++
            overview[idx] = (sums[idx] / counts[idx]).coerceIn(0f, 1f)
        }
    }

    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    val window = 1f / zoom.coerceIn(0.5f, 6f)
    val start = (progress - window * 0.72f).coerceIn(0f, max(0f, 1f - window))

    fun DrawScope.bars(from: Float, span: Float) {
        val cols = max(1, (size.width / 3.dp.toPx()).toInt())
        val step = size.width / cols
        val activeBrush = Brush.verticalGradient(
            0.0f to palette.secondary,
            0.22f to palette.primary,
            0.50f to palette.primary.copy(alpha = 0.88f),
            0.78f to palette.secondary.copy(alpha = 0.55f),
            1.0f to palette.primary.copy(alpha = 0.14f)
        )
        val idleBrush = Brush.verticalGradient(
            0.0f to palette.border.copy(alpha = 0.85f),
            0.50f to palette.border.copy(alpha = 0.48f),
            1.0f to palette.border.copy(alpha = 0.12f)
        )
        val x = ((progress - from) / span).coerceIn(0f, 1f) * size.width
        drawRect(
            brush = Brush.horizontalGradient(
                0.0f to palette.secondary.copy(alpha = 0.06f),
                0.65f to palette.primary.copy(alpha = 0.18f),
                1.0f to palette.primary.copy(alpha = 0.28f),
                startX = 0f,
                endX = x.coerceAtLeast(1f)
            ),
            topLeft = Offset.Zero,
            size = Size(x.coerceAtLeast(0f), size.height)
        )
        for (c in 0 until cols) {
            val posFrac = from + span * c / cols
            val a = (posFrac * bucketCount).toInt().coerceIn(0, bucketCount - 1)
            val b = ((from + span * (c + 1) / cols) * bucketCount).toInt().coerceIn(a + 1, bucketCount)
            var sum = 0f
            var n = 0
            for (i in a until b) if (overview[i] > 0f) { sum += overview[i]; n++ }
            if (n == 0) continue
            val h = (sum / n * sensitivity).pow(response).coerceIn(0f, 1f) * size.height * 0.90f
            val top = (size.height - h) / 2f
            drawRoundRect(
                brush = if (posFrac <= progress) activeBrush else idleBrush,
                topLeft = Offset(c * step, top),
                size = Size(step * 0.70f, h),
                cornerRadius = CornerRadius(1.5.dp.toPx())
            )
        }
        drawLine(
            brush = Brush.verticalGradient(
                listOf(palette.secondary.copy(alpha = 0.25f), palette.secondary, palette.primary, palette.secondary.copy(alpha = 0.25f))
            ),
            start = Offset(x, 0f),
            end = Offset(x, size.height),
            strokeWidth = 2.dp.toPx()
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth().machinedPlate(palette).padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("TRACK OVERVIEW", color = palette.ink, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                Text("Progressive amplitude history", color = palette.inkMuted, fontSize = 9.sp)
            }
            GlowLabel("${(progress * 100f).toInt()}%", palette.primary, 12, mono = true)
        }

        Canvas(Modifier.fillMaxWidth().height(36.dp).recessedWell(palette, 6f)) {
            bars(0f, 1f)
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(palette.secondary.copy(alpha = 0.18f), palette.primary.copy(alpha = 0.08f), Color.Transparent)
                ),
                topLeft = Offset(start * size.width, 0f),
                size = Size(window * size.width, size.height)
            )
        }
        Canvas(Modifier.fillMaxWidth().height(92.dp).recessedWell(palette, 6f)) {
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(palette.border.copy(alpha = 0.15f), palette.primary.copy(alpha = 0.45f), palette.border.copy(alpha = 0.15f))
                ),
                start = Offset(0f, center.y),
                end = Offset(size.width, center.y),
                strokeWidth = 1.dp.toPx()
            )
            bars(start, window)
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            MachinedKnob("Zoom", zoom, 0.5f..6.0f, 20, 5.0f, "%.2fx", palette.primary, palette) { zoom = it }
            MachinedKnob("Sensitivity", sensitivity, 0.5f..5.0f, 20, 1.40f, "%.2fx", palette.secondary, palette) { sensitivity = it }
            MachinedKnob("Response", response, 0.3f..10.0f, 22, 5.0f, "%.2f", palette.primary, palette) { response = it }
        }
    }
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

@Composable
private fun MasterGainTile(
    value: Float,
    onValueChange: (Float) -> Unit,
    palette: com.lebaillyapp.soundreactiveshaderplayground.ui.screen.ThemePalette,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .machinedPlate(palette)
            .padding(9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "MASTER GAIN",
            color = palette.ink,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
        Spacer(Modifier.height(5.dp))
        MachinedKnob(
            name = "Volume",
            value = value,
            range = 0f..100f,
            steps = 20,
            default = 100f,
            format = "%.0f%%",
            accent = palette.secondary,
            palette = palette,
            knobSize = 70.dp,
            itemWidth = 88.dp,
            onChange = onValueChange
        )
    }
}

@Composable
private fun CapturePermissionTile(
    isPermissionGranted: Boolean,
    isRunning: Boolean,
    onRequestPermission: () -> Unit,
    palette: com.lebaillyapp.soundreactiveshaderplayground.ui.screen.ThemePalette,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .machinedPlate(palette)
            .padding(9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "AUDIO INPUT",
            color = palette.ink,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
        Spacer(Modifier.height(7.dp))
        if (isPermissionGranted) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                StatusDot("PERMISSION", true, palette.primary, palette)
                Text(
                    if (isRunning) "CAPTURE ACTIVE" else "READY",
                    color = if (isRunning) palette.primary else palette.inkMuted,
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        } else {
            PermissionActionBar(
                palette = palette,
                onClick = onRequestPermission
            )
        }
    }
}

@Composable
private fun CapturePlate(
    modifier: Modifier = Modifier,
    isPermissionGranted: Boolean,
    isRunning: Boolean,
    expanded: Boolean,
    sessionId: Int?,
    captureSize: Int,
    captureRateHz: Float?,
    metrics: AudioCaptureMetrics,
    errorMessage: String?,
    onToggle: () -> Unit,
    palette: com.lebaillyapp.soundreactiveshaderplayground.ui.screen.ThemePalette
) {
    Column(
        modifier = modifier
            .machinedPlate(palette)
            .padding(9.dp)
            .animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "NATIVE AUDIO CAPTURE",
                    color = palette.ink,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = when {
                        !isPermissionGranted -> "Permission required"
                        isRunning -> "Visualizer connected"
                        else -> "Waiting for playback"
                    },
                    color = if (isRunning) palette.primary else palette.inkMuted,
                    fontSize = 8.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Text(
                if (expanded) "−" else "+",
                color = palette.primary,
                fontSize = 18.sp,
                fontFamily = FontFamily.Monospace
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularMeter("PEAK", metrics.peakDb, palette)
            CircularMeter("RMS", metrics.rmsDb, palette)
        }

        SpecRow("FFT", if (isRunning) "ACTIVE" else "IDLE", palette)

        if (expanded) {
            SpecRow("SESSION", sessionId?.toString() ?: "—", palette)
            SpecRow("SIZE", if (captureSize > 0) "$captureSize B" else "—", palette)
            SpecRow("RATE", captureRateHz?.let(::formatHz) ?: "—", palette)
            SpecRow(
                "SAMPLE",
                metrics.samplingRateHz.takeIf { it > 0 }?.let { formatHz(it.toFloat()) } ?: "—",
                palette
            )
            SpecRow("MEASURE", if (metrics.measurementAvailable) "OK" else "N/A", palette)

            errorMessage?.let {
                Text(
                    it,
                    color = palette.error,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            Text(
                "android.media.audiofx.Visualizer",
                color = palette.inkMuted,
                fontSize = 7.sp,
                fontFamily = FontFamily.Monospace
            )

        }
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
private fun PermissionActionBar(
    palette: com.lebaillyapp.soundreactiveshaderplayground.ui.screen.ThemePalette,
    onClick: () -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current

    Column(horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .height(54.dp)
            .padding(top = if (pressed) 2.dp else 0.dp, bottom = if (pressed) 0.dp else 2.dp)
            .clickable(source, indication = null) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .padding(horizontal = 14.dp)
    ) {
        StatusDot("ENABLE CAPTURE", false, palette.primary, palette)
        Text(
            "PERMISSION REQUIRED" ,
            color = palette.primary,
            fontSize = 6.sp,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun InspectorPlate(
    modifier: Modifier = Modifier,
    waveform: ByteArray?,
    fft: ByteArray?,
    expanded: Boolean,
    onToggle: () -> Unit,
    palette: com.lebaillyapp.soundreactiveshaderplayground.ui.screen.ThemePalette
) {
    Column(
        modifier = modifier
            .machinedPlate(palette)
            .padding(9.dp)
            .animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "RAW DATA INSPECTOR",
                    color = palette.ink,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    "Waveform / FFT buffers",
                    color = palette.inkMuted,
                    fontSize = 8.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Text(
                if (expanded) "−" else "+",
                color = palette.primary,
                fontSize = 18.sp,
                fontFamily = FontFamily.Monospace
            )
        }

        if (expanded) {
            HexWell("WAVEFORM", waveform, palette)
            HexWell("FFT", fft, palette)
        } else {
            Text(
                "TAP TO INSPECT BUFFERS",
                color = palette.inkMuted,
                fontSize = 8.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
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
private fun MergedTransportStrip(
    title: String,
    artist: String,
    album: String,
    artworkData: ByteArray?,
    isPlaying: Boolean,
    hasMedia: Boolean,
    position: Float,
    duration: Float,
    positionMs: Long,
    durationMs: Long,
    onSeekChange: (Float) -> Unit,
    onSeekFinished: () -> Unit,
    onTogglePlayback: () -> Unit,
    onChooseFile: () -> Unit,
    palette: com.lebaillyapp.soundreactiveshaderplayground.ui.screen.ThemePalette
) {
    val safeDuration = max(duration, 1f)
    val artwork = remember(artworkData) {
        artworkData?.let { bytes -> BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .machinedPlate(palette, radiusDp = 0f)
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp)
                .pointerInput(hasMedia, safeDuration) {
                    if (!hasMedia) return@pointerInput
                    detectTapGestures { offset ->
                        onSeekChange((offset.x / size.width.toFloat()).coerceIn(0f, 1f) * safeDuration)
                        onSeekFinished()
                    }
                }
                .pointerInput(hasMedia, safeDuration) {
                    if (!hasMedia) return@pointerInput
                    detectDragGestures(
                        onDragStart = { offset -> onSeekChange((offset.x / size.width.toFloat()).coerceIn(0f, 1f) * safeDuration) },
                        onDragEnd = onSeekFinished,
                        onDragCancel = onSeekFinished
                    ) { change, _ ->
                        change.consume()
                        onSeekChange((change.position.x / size.width.toFloat()).coerceIn(0f, 1f) * safeDuration)
                    }
                }
        ) {
            val midY = size.height * 0.5f
            val frac = (position.coerceIn(0f, safeDuration) / safeDuration).coerceIn(0f, 1f)
            val x = frac * size.width
            drawLine(palette.border, Offset(0f, midY), Offset(size.width, midY), 2.5.dp.toPx())
            if (hasMedia && x > 0f) {
                drawLine(
                    brush = Brush.horizontalGradient(listOf(palette.primary, palette.secondary)),
                    start = Offset(0f, midY),
                    end = Offset(x, midY),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            drawCircle(if (hasMedia) palette.secondary else palette.inkMuted, 4.5.dp.toPx(), Offset(x, midY))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .recessedWell(palette, 6f)
                    .clickable(onClick = onChooseFile),
                contentAlignment = Alignment.Center
            ) {
                if (artwork != null) {
                    Image(artwork, "Album artwork", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Text("♪", color = palette.primary, fontSize = 26.sp, fontFamily = FontFamily.Monospace)
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onChooseFile),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    color = palette.ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .basicMarquee(
                            iterations = Int.MAX_VALUE,
                            repeatDelayMillis = 2800,
                            initialDelayMillis = 3400,
                            velocity = 18.dp
                        )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "$artist · $album",
                        color = palette.inkMuted,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .weight(1f)
                            .basicMarquee(
                                iterations = Int.MAX_VALUE,
                                repeatDelayMillis = 5800,
                                initialDelayMillis = 1400,
                                velocity = 28.dp
                            )
                    )
                    Text(
                        text = "${formatTime(positionMs)}/${formatTime(durationMs)}",
                        color = palette.primary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1
                    )
                }
            }

            MiniKey(
                text = if (isPlaying) "Ⅱ" else "▶",
                enabled = hasMedia,
                accent = true,
                palette = palette,
                modifier = Modifier.width(52.dp),
                onClick = onTogglePlayback
            )
        }
    }
}

@Composable
private fun MiniKey(
    text: String,
    enabled: Boolean = true,
    accent: Boolean = false,
    palette: com.lebaillyapp.soundreactiveshaderplayground.ui.screen.ThemePalette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val shape = CircleShape
    val face = if (accent && enabled) {
        listOf(palette.primary, palette.primary.copy(alpha = 0.76f))
    } else {
        listOf(palette.plateTop, palette.plateBottom)
    }

    Box(
        modifier = modifier
            .height(52.dp)
            .clip(shape)
            .background(Color.Black.copy(alpha = 0.6f))
            .padding(top = if (pressed) 2.dp else 0.dp, bottom = if (pressed) 0.dp else 2.dp)
            .clip(shape)
            .background(Brush.verticalGradient(face))
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.34f), Color.Transparent)), shape)
            .clickable(source, indication = null, enabled = enabled) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (!enabled) palette.inkMuted else if (accent) palette.onPrimary else palette.ink,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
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

private fun formatTime(milliseconds: Long): String {
    val totalSeconds = max(0L, milliseconds) / 1000L
    return String.format(Locale.ROOT, "%d:%02d", totalSeconds / 60L, totalSeconds % 60L)
}

private fun formatHz(value: Float): String = String.format(Locale.ROOT, "%.1f Hz", value)