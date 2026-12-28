package com.lebaillyapp.soundreactiveshaderplayground.ui.screen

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
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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

private enum class WorkbenchTheme(val tag: String, val label: String) {
    DONUT_AUBERGINE("DONUT", "Glaze & plum"),
    DUB_ACID("ACID", "Chartreuse & volt"),
    TAPE_CREAM("TAPE", "Warm deck & brick"),
    MIAMI_CRT("MIAMI", "Synthwave & chrome"),
    SOLAR_BRAUN("BRAUN", "Industrial & orange"),
    MATCHA_LAB("MATCHA", "Sage & copper"),
    COBALT_VFD("VFD", "Vacuum cyan & amber"),
    OXBLOOD_DUB("OXBLOOD", "Wine & brass"),
    ARCTIC_DAW("ARCTIC", "Slate & cobalt")
}

private data class ThemePalette(
    val bgTop: Color,
    val bgBottom: Color,
    val plateTop: Color,
    val plateBottom: Color,
    val well: Color,
    val border: Color,
    val primary: Color,
    val secondary: Color,
    val warn: Color,
    val error: Color,
    val ink: Color,
    val inkMuted: Color,
    val onPrimary: Color,
    val knobDark: Color,
    val knobLight: Color,
    val shaderTint: Triple<Float, Float, Float>
)

private fun paletteFor(theme: WorkbenchTheme): ThemePalette = when (theme) {
    WorkbenchTheme.DONUT_AUBERGINE -> ThemePalette(
        bgTop = Color(0xFF1D1022),
        bgBottom = Color(0xFF0B060D),
        plateTop = Color(0xFF2D1935),
        plateBottom = Color(0xFF140B18),
        well = Color(0xFF0A050C),
        border = Color(0xFF5D3A69),
        primary = Color(0xFFFF79C6),
        secondary = Color(0xFFFFD180),
        warn = Color(0xFFFFB86C),
        error = Color(0xFFFF5555),
        ink = Color(0xFFFDF5FA),
        inkMuted = Color(0xFFB596BD),
        onPrimary = Color(0xFF1C0818),
        knobDark = Color(0xFF473152),
        knobLight = Color(0xFFF5D8EC),
        shaderTint = Triple(0.14f, 0.06f, 0.16f)
    )

    WorkbenchTheme.DUB_ACID -> ThemePalette(
        bgTop = Color(0xFF10151C),
        bgBottom = Color(0xFF05070A),
        plateTop = Color(0xFF1E2632),
        plateBottom = Color(0xFF0D1117),
        well = Color(0xFF05070A),
        border = Color(0xFF344156),
        primary = Color(0xFFD9FF4E),
        secondary = Color(0xFFB388FF),
        warn = Color(0xFFFFAB40),
        error = Color(0xFFFF5252),
        ink = Color(0xFFF4F7EE),
        inkMuted = Color(0xFF8E9BB0),
        onPrimary = Color(0xFF0D1202),
        knobDark = Color(0xFF3B434E),
        knobLight = Color(0xFFE4EBD8),
        shaderTint = Triple(0.08f, 0.13f, 0.05f)
    )

    WorkbenchTheme.TAPE_CREAM -> ThemePalette(
        bgTop = Color(0xFFE6DEC9),
        bgBottom = Color(0xFFCBBFA8),
        plateTop = Color(0xFFF4EEE2),
        plateBottom = Color(0xFFD9CEBC),
        well = Color(0xFF161412),
        border = Color(0xFF9F917C),
        primary = Color(0xFFE05A47),
        secondary = Color(0xFF2B6CB0),
        warn = Color(0xFFD97706),
        error = Color(0xFFB91C1C),
        ink = Color(0xFF191715),
        inkMuted = Color(0xFF665D53),
        onPrimary = Color(0xFFFFFBF5),
        knobDark = Color(0xFF5A524A),
        knobLight = Color(0xFFFBF7F0),
        shaderTint = Triple(0.86f, 0.82f, 0.75f)
    )

    WorkbenchTheme.MIAMI_CRT -> ThemePalette(
        bgTop = Color(0xFF140D2B),
        bgBottom = Color(0xFF06040E),
        plateTop = Color(0xFF231747),
        plateBottom = Color(0xFF0E091F),
        well = Color(0xFF05030C),
        border = Color(0xFF56388A),
        primary = Color(0xFF38F8FF),
        secondary = Color(0xFFFF3EA5),
        warn = Color(0xFFFFC857),
        error = Color(0xFFFF4D6D),
        ink = Color(0xFFF5F8FF),
        inkMuted = Color(0xFF9D8EC7),
        onPrimary = Color(0xFF04181E),
        knobDark = Color(0xFF3A2C63),
        knobLight = Color(0xFFE3F9FF),
        shaderTint = Triple(0.08f, 0.06f, 0.19f)
    )

    WorkbenchTheme.SOLAR_BRAUN -> ThemePalette(
        bgTop = Color(0xFF1A1918),
        bgBottom = Color(0xFF0A0A09),
        plateTop = Color(0xFF292725),
        plateBottom = Color(0xFF141312),
        well = Color(0xFF080807),
        border = Color(0xFF4A4642),
        primary = Color(0xFFFF6B1A),
        secondary = Color(0xFFE8D5B7),
        warn = Color(0xFFF59E0B),
        error = Color(0xFFEF4444),
        ink = Color(0xFFF6F2EB),
        inkMuted = Color(0xFF9C948A),
        onPrimary = Color(0xFF1A0900),
        knobDark = Color(0xFF3F3B37),
        knobLight = Color(0xFFEAE3D7),
        shaderTint = Triple(0.11f, 0.10f, 0.09f)
    )

    WorkbenchTheme.MATCHA_LAB -> ThemePalette(
        bgTop = Color(0xFF111C16),
        bgBottom = Color(0xFF060B08),
        plateTop = Color(0xFF1B2E24),
        plateBottom = Color(0xFF0C1510),
        well = Color(0xFF050A07),
        border = Color(0xFF345744),
        primary = Color(0xFF9BE564),
        secondary = Color(0xFFE08E55),
        warn = Color(0xFFEAB308),
        error = Color(0xFFF87171),
        ink = Color(0xFFF1F7F2),
        inkMuted = Color(0xFF8AA896),
        onPrimary = Color(0xFF0C1A06),
        knobDark = Color(0xFF2E4739),
        knobLight = Color(0xFFE6F2D9),
        shaderTint = Triple(0.07f, 0.12f, 0.09f)
    )

    WorkbenchTheme.COBALT_VFD -> ThemePalette(
        bgTop = Color(0xFF0A1626),
        bgBottom = Color(0xFF040912),
        plateTop = Color(0xFF122640),
        plateBottom = Color(0xFF081220),
        well = Color(0xFF03070E),
        border = Color(0xFF294D7A),
        primary = Color(0xFF4CD7FF),
        secondary = Color(0xFFFFB74D),
        warn = Color(0xFFFFCA28),
        error = Color(0xFFFF5252),
        ink = Color(0xFFEFF8FF),
        inkMuted = Color(0xFF84A3C4),
        onPrimary = Color(0xFF041521),
        knobDark = Color(0xFF243D5C),
        knobLight = Color(0xFFDDF1FF),
        shaderTint = Triple(0.05f, 0.10f, 0.18f)
    )

    WorkbenchTheme.OXBLOOD_DUB -> ThemePalette(
        bgTop = Color(0xFF210E14),
        bgBottom = Color(0xFF0C0407),
        plateTop = Color(0xFF341620),
        plateBottom = Color(0xFF18090E),
        well = Color(0xFF090305),
        border = Color(0xFF663143),
        primary = Color(0xFFE5A93C),
        secondary = Color(0xFFFF7A90),
        warn = Color(0xFFF59E0B),
        error = Color(0xFFEF4444),
        ink = Color(0xFFFDF3F5),
        inkMuted = Color(0xFFC295A3),
        onPrimary = Color(0xFF211200),
        knobDark = Color(0xFF4F2836),
        knobLight = Color(0xFFF7E2C0),
        shaderTint = Triple(0.16f, 0.06f, 0.09f)
    )

    WorkbenchTheme.ARCTIC_DAW -> ThemePalette(
        bgTop = Color(0xFFDCE4EC),
        bgBottom = Color(0xFFB8C6D4),
        plateTop = Color(0xFFEDF2F7),
        plateBottom = Color(0xFFCBD5E1),
        well = Color(0xFF0E1621),
        border = Color(0xFF8599AE),
        primary = Color(0xFF2563EB),
        secondary = Color(0xFF0D9488),
        warn = Color(0xFFD97706),
        error = Color(0xFFDC2626),
        ink = Color(0xFF101824),
        inkMuted = Color(0xFF526375),
        onPrimary = Color(0xFFF8FAFC),
        knobDark = Color(0xFF475569),
        knobLight = Color(0xFFF8FAFC),
        shaderTint = Triple(0.81f, 0.86f, 0.91f)
    )
}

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

private fun Modifier.tactileBackdrop(tilt: State<Offset>, palette: ThemePalette): Modifier =
    if (Build.VERSION.SDK_INT >= 33) {
        agslBackdrop(tilt, palette)
    } else {
        drawBehind {
            drawRect(Brush.verticalGradient(listOf(palette.bgTop, palette.bgBottom)))
        }
    }

@RequiresApi(33)
private fun Modifier.agslBackdrop(tilt: State<Offset>, palette: ThemePalette): Modifier = drawWithCache {
    val shader = RuntimeShader(TACTILE_GRAIN_AGSL)
    shader.setFloatUniform("res", size.width, size.height)
    shader.setFloatUniform("tint", palette.shaderTint.first, palette.shaderTint.second, palette.shaderTint.third)
    val brush = ShaderBrush(shader)
    onDrawBehind {
        shader.setFloatUniform("tilt", tilt.value.x, tilt.value.y)
        drawRect(brush)
    }
}

private fun Modifier.machinedPlate(palette: ThemePalette, radiusDp: Float = 13f): Modifier = drawBehind {
    val r = CornerRadius(radiusDp.dp.toPx())
    drawRoundRect(Color.Black.copy(alpha = 0.55f), Offset(0f, 3.dp.toPx()), size, r)
    drawRoundRect(Brush.verticalGradient(listOf(palette.plateTop, palette.plateBottom)), cornerRadius = r)
    drawRoundRect(
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent, Color.Black.copy(alpha = 0.55f))),
        cornerRadius = r,
        style = Stroke(1.dp.toPx())
    )
}

private fun Modifier.recessedWell(palette: ThemePalette, radiusDp: Float = 9f): Modifier =
    clip(RoundedCornerShape(radiusDp.dp)).drawWithContent {
        drawRect(palette.well)
        drawContent()
        drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.68f), Color.Transparent), endY = 14.dp.toPx()))
        drawRect(
            Brush.linearGradient(
                0f to Color.White.copy(alpha = 0.10f),
                0.42f to Color.White.copy(alpha = 0.015f),
                0.44f to Color.Transparent
            )
        )
        drawRoundRect(
            Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.8f), Color.White.copy(alpha = 0.18f))),
            cornerRadius = CornerRadius(radiusDp.dp.toPx()),
            style = Stroke(1.6.dp.toPx())
        )
    }

private fun DrawScope.machinedKnobCap(turn: Float, accent: Color, palette: ThemePalette) {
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
fun VisualizerScreen3(viewModel: PlaybackViewModel) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    val waveform by viewModel.waveform.collectAsState()
    val fft by viewModel.fft.collectAsState()

    var hasAudioPermission by rememberSaveable {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasAudioPermission = it }
    val audioLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let(viewModel::load) }
    LaunchedEffect(hasAudioPermission) { viewModel.onAudioCapturePermissionChanged(hasAudioPermission) }

    var activeTheme by rememberSaveable { mutableStateOf(WorkbenchTheme.DONUT_AUBERGINE) }
    val palette = paletteFor(activeTheme)
    val tilt = rememberGravityTilt()

    var themeDrawerExpanded by rememberSaveable { mutableStateOf(false) }
    var viewportExpanded by rememberSaveable { mutableStateOf(false) }
    var captureExpanded by rememberSaveable { mutableStateOf(true) }
    var rawDataExpanded by rememberSaveable { mutableStateOf(false) }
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
                    WorkbenchTheme.entries.chunked(3).forEach { rowThemes ->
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
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            ScopeWell(waveform, viewportExpanded, palette) { viewportExpanded = !viewportExpanded }

            OverviewWithKnobs(
                trackKey = state.title,
                waveform = waveform,
                positionMs = state.positionMs,
                durationMs = state.durationMs,
                palette = palette
            )

            CapturePlate(
                isPermissionGranted = hasAudioPermission,
                isRunning = state.isVisualizerRunning,
                expanded = captureExpanded,
                sessionId = state.audioSessionId,
                captureSize = state.captureSize,
                captureRateHz = state.captureRateHz,
                metrics = state.captureMetrics,
                errorMessage = state.visualizerErrorMessage,
                onToggle = { captureExpanded = !captureExpanded },
                onRequestPermission = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                palette = palette
            )

            InspectorPlate(waveform, fft, rawDataExpanded, { rawDataExpanded = !rawDataExpanded }, palette)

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

@Composable
private fun StatusDot(label: String, active: Boolean, color: Color, palette: ThemePalette) {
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
private fun ScopeWell(waveform: ByteArray?, expanded: Boolean, palette: ThemePalette, onToggle: () -> Unit) {
    val tracePath = remember { Path() }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .height(if (expanded) 320.dp else 184.dp)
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

@Composable
private fun OverviewWithKnobs(
    trackKey: String,
    waveform: ByteArray?,
    positionMs: Long,
    durationMs: Long,
    palette: ThemePalette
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
    val window = 1f / zoom.coerceIn(0.5f, 3.5f)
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
    palette: ThemePalette,
    onChange: (Float) -> Unit
) {
    val span = range.endInclusive - range.start
    val current by rememberUpdatedState(value)
    val change by rememberUpdatedState(onChange)
    val haptic = LocalHapticFeedback.current
    fun snap(f: Float) = range.start + (f.coerceIn(0f, 1f) * steps).roundToInt() * span / steps

    Column(
        modifier = Modifier
            .width(90.dp)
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
        Canvas(Modifier.size(62.dp)) { machinedKnobCap((value - range.start) / span, accent, palette) }
        GlowLabel(String.format(Locale.ROOT, format, value), palette.ink, 11, mono = true)
        Text(name.uppercase(Locale.ROOT), color = palette.inkMuted, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun CapturePlate(
    isPermissionGranted: Boolean,
    isRunning: Boolean,
    expanded: Boolean,
    sessionId: Int?,
    captureSize: Int,
    captureRateHz: Float?,
    metrics: AudioCaptureMetrics,
    errorMessage: String?,
    onToggle: () -> Unit,
    onRequestPermission: () -> Unit,
    palette: ThemePalette
) {
    Column(
        modifier = Modifier.fillMaxWidth().machinedPlate(palette).padding(13.dp).animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(Modifier.fillMaxWidth().clickable(onClick = onToggle), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("NATIVE AUDIO CAPTURE", color = palette.ink, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                Text(
                    text = when {
                        !isPermissionGranted -> "Permission required"
                        isRunning -> "Visualizer connected"
                        else -> "Waiting for playback"
                    },
                    color = if (isRunning) palette.primary else palette.inkMuted,
                    fontSize = 10.sp
                )
            }
            Text(if (expanded) "−" else "+", color = palette.primary, fontSize = 20.sp, fontFamily = FontFamily.Monospace)
        }

        MeterBar("PEAK", metrics.peakDb, palette)
        MeterBar("RMS", metrics.rmsDb, palette)
        SpecRow("FFT", if (isRunning) "ACTIVE" else "IDLE", palette)

        if (expanded) {
            SpecRow("SESSION", sessionId?.toString() ?: "—", palette)
            SpecRow("CAPTURE SIZE", if (captureSize > 0) "$captureSize bytes" else "—", palette)
            SpecRow("CAPTURE RATE", captureRateHz?.let(::formatHz) ?: "—", palette)
            SpecRow("SAMPLE RATE", metrics.samplingRateHz.takeIf { it > 0 }?.let { formatHz(it.toFloat()) } ?: "—", palette)
            SpecRow("MEASUREMENT", if (metrics.measurementAvailable) "PEAK / RMS" else "UNAVAILABLE", palette)
            errorMessage?.let { Text(it, color = palette.error, fontSize = 11.sp, fontFamily = FontFamily.Monospace) }
            Text("SOURCE: android.media.audiofx.Visualizer", color = palette.inkMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)

            if (!isPermissionGranted) {
                PermissionActionBar(
                    palette = palette,
                    onClick = onRequestPermission
                )
            }
        }
    }
}

@Composable
private fun PermissionActionBar(
    palette: ThemePalette,
    onClick: () -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(8.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .height(44.dp)
            .clip(shape)
            .background(Color.Black.copy(alpha = 0.65f))
            .padding(top = if (pressed) 2.dp else 0.dp, bottom = if (pressed) 0.dp else 2.dp)
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    listOf(palette.primary, palette.secondary.copy(alpha = 0.85f))
                )
            )
            .border(
                1.dp,
                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.35f), Color.Transparent)),
                shape
            )
            .clickable(source, indication = null) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ENABLE AUDIO CAPTURE",
                color = palette.onPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 0.8.sp
            )
            Text(
                text = "RECORD_AUDIO",
                color = palette.onPrimary.copy(alpha = 0.78f),
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
private fun MeterBar(name: String, db: Float?, palette: ThemePalette) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(name, color = palette.inkMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.width(40.dp))
        Canvas(Modifier.weight(1f).height(11.dp)) {
            val segments = 36
            val lit = (((db ?: -60f) + 60f) / 60f).coerceIn(0f, 1f) * segments
            val step = size.width / segments
            val litBrush = Brush.horizontalGradient(
                0.0f to palette.primary.copy(alpha = 0.65f),
                0.55f to palette.primary,
                0.78f to palette.secondary,
                0.90f to palette.warn,
                1.0f to palette.error
            )
            val idleBrush = Brush.verticalGradient(
                listOf(palette.border.copy(alpha = 0.26f), palette.border.copy(alpha = 0.08f))
            )
            for (i in 0 until segments) {
                val frac = i.toFloat() / (segments - 1)
                val segTop = if (i < lit) {
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                        startY = 0f,
                        endY = size.height * 0.55f
                    )
                } else {
                    null
                }
                drawRoundRect(
                    brush = if (i < lit) litBrush else idleBrush,
                    topLeft = Offset(i * step, 0f),
                    size = Size(step * 0.72f, size.height),
                    cornerRadius = CornerRadius(1.5.dp.toPx()),
                    alpha = if (i < lit) (0.72f + 0.28f * frac) else 1f
                )
                if (segTop != null) {
                    drawRoundRect(
                        brush = segTop,
                        topLeft = Offset(i * step, 0f),
                        size = Size(step * 0.72f, size.height * 0.55f),
                        cornerRadius = CornerRadius(1.5.dp.toPx())
                    )
                }
            }
        }
        GlowLabel(db?.let { String.format(Locale.ROOT, "%+.1f dB", it) } ?: "—", palette.ink, 10, mono = true, modifier = Modifier.padding(start = 8.dp).width(64.dp))
    }
}

@Composable
private fun InspectorPlate(waveform: ByteArray?, fft: ByteArray?, expanded: Boolean, onToggle: () -> Unit, palette: ThemePalette) {
    Column(
        modifier = Modifier.fillMaxWidth().machinedPlate(palette).padding(13.dp).animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(Modifier.fillMaxWidth().clickable(onClick = onToggle), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("RAW DATA INSPECTOR", color = palette.ink, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                Text("Native waveform / FFT buffers", color = palette.inkMuted, fontSize = 9.sp)
            }
            Text(if (expanded) "−" else "+", color = palette.primary, fontSize = 20.sp, fontFamily = FontFamily.Monospace)
        }
        if (expanded) {
            HexWell("WAVEFORM", waveform, palette)
            HexWell("FFT", fft, palette)
        }
    }
}

@Composable
private fun HexWell(name: String, buffer: ByteArray?, palette: ThemePalette) {
    val rows = remember(buffer) {
        (0 until 24).map { idx -> buffer?.getOrNull(idx)?.let { String.format(Locale.ROOT, "%02X", it.toInt() and 0xFF) } ?: "--" }.chunked(8)
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("$name: first 24 bytes of ${buffer?.size ?: 0}", color = palette.inkMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
        Column(Modifier.fillMaxWidth().recessedWell(palette, 6f).padding(8.dp)) {
            rows.forEach { row -> GlowLabel(row.joinToString("  "), palette.primary, 11, mono = true) }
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
    palette: ThemePalette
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
                    .recessedWell(palette, 6f),
                contentAlignment = Alignment.Center
            ) {
                if (artwork != null) {
                    Image(artwork, "Album artwork", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Text("♪", color = palette.primary, fontSize = 26.sp, fontFamily = FontFamily.Monospace)
                }
            }

            Column(
                modifier = Modifier.weight(1f),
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
                text = "OPEN",
                enabled = true,
                accent = false,
                palette = palette,
                modifier = Modifier.width(68.dp),
                onClick = onChooseFile
            )
            MiniKey(
                text = if (isPlaying) "Ⅱ" else "▶",
                enabled = hasMedia,
                accent = true,
                palette = palette,
                modifier = Modifier.width(56.dp),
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
    palette: ThemePalette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(8.dp)
    val face = if (accent && enabled) {
        listOf(palette.primary, palette.primary.copy(alpha = 0.76f))
    } else {
        listOf(palette.plateTop, palette.plateBottom)
    }

    Box(
        modifier = modifier
            .height(46.dp)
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
private fun SpecRow(label: String, value: String, palette: ThemePalette) {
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