package com.lebaillyapp.soundreactiveshaderplayground.ui.screen.legacy.visualizerV2

import android.content.Context
import android.graphics.RuntimeShader
import android.hardware.*
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlin.math.*

/** Low-passed gravity vector. Read it in draw scope only. Unregistered when paused. */
@Composable
internal fun rememberTilt(): State<Offset> {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val tilt = remember { mutableStateOf(Offset.Zero) }
    DisposableEffect(owner) {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = manager.getDefaultSensor(Sensor.TYPE_GRAVITY)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val next = tilt.value * .85f + Offset(e.values[0], e.values[1]) * (.15f / 9.81f)
                if ((next - tilt.value).getDistance() > .002f) tilt.value = next
            }
            override fun onAccuracyChanged(s: Sensor?, accuracy: Int) = Unit
        }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) sensor?.let { manager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
            if (event == Lifecycle.Event.ON_PAUSE) manager.unregisterListener(listener)
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer); manager.unregisterListener(listener) }
    }
    return tilt
}

private const val BRUSHED = """
uniform float2 res;
uniform float2 tilt;
float hash(float2 p) { return fract(sin(dot(p, float2(12.9898, 78.233))) * 43758.5453); }
half4 main(float2 p) {
    float2 uv = p / res;
    float c = floor(p.x / 120.0);
    float row = floor(p.y);
    float grain = mix(hash(float2(c, row)), hash(float2(c + 1.0, row)), fract(p.x / 120.0));
    float d = (uv.y - 0.35 + tilt.y * 0.35 + (uv.x - 0.5) * (tilt.x * 0.7 + 0.3)) * 3.0;
    float v = 0.07 + (grain - 0.5) * 0.04 + exp(-d * d) * 0.11;
    return half4(v * 0.96, v, v * 1.07, 1.0);
}
"""

internal fun Modifier.brushed(tilt: State<Offset>): Modifier =
    if (Build.VERSION.SDK_INT >= 33) agsl(tilt) else background(Color(0xFF121417))

private fun Modifier.background(color: Color) = drawBehind { drawRect(color) }

@RequiresApi(33)
private fun Modifier.agsl(tilt: State<Offset>) = drawWithCache {
    val shader = RuntimeShader(BRUSHED)
    shader.setFloatUniform("res", size.width, size.height)
    val brush = ShaderBrush(shader)
    onDrawBehind {
        shader.setFloatUniform("tilt", tilt.value.x, tilt.value.y)
        drawRect(brush)
    }
}

/** Raised, bevelled plate with two screws. */
internal fun Modifier.plate() = drawBehind {
    val r = CornerRadius(14.dp.toPx())
    drawRoundRect(Color.Black.copy(alpha = .55f), Offset(0f, 3.dp.toPx()), size, r)
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xE6262A31), Color(0xF0111317))), cornerRadius = r)
    drawRoundRect(
        Brush.verticalGradient(listOf(Color.White.copy(alpha = .28f), Color.Transparent, Color.Black)),
        cornerRadius = r, style = Stroke(1.dp.toPx())
    )
    for (x in listOf(7.dp.toPx(), size.width - 7.dp.toPx())) {
        val c = Offset(x, 7.dp.toPx())
        drawCircle(Brush.linearGradient(listOf(Color(0xFF9AA1AB), Color(0xFF24272C)), c - Offset(6f, 6f), c + Offset(6f, 6f)), 2.5.dp.toPx(), c)
        drawLine(Color.Black, c - Offset(1.6.dp.toPx(), 1.dp.toPx()), c + Offset(1.6.dp.toPx(), 1.dp.toPx()), 1.dp.toPx())
    }
}

/** Recessed glass: content, then inner shadow and reflection on top. */
internal fun Modifier.glass() = clip(RoundedCornerShape(8.dp)).drawWithContent {
    drawRect(Color(0xFF030506))
    drawContent()
    drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = .7f), Color.Transparent), endY = 14.dp.toPx()))
    drawRect(Brush.linearGradient(0f to Color.White.copy(alpha = .09f), .42f to Color.White.copy(alpha = .015f), .43f to Color.Transparent))
    drawRoundRect(
        Brush.verticalGradient(listOf(Color.Black, Color.White.copy(alpha = .22f))),
        cornerRadius = CornerRadius(8.dp.toPx()), style = Stroke(2.dp.toPx())
    )
}

/** Machined knob: value ring, knurled skirt, spun-metal cap. */
internal fun DrawScope.knobCap(turn: Float, accent: Color) {
    val r = size.minDimension / 2f
    val arc = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
    drawArc(Color.Black, 135f, 270f, false, style = arc)
    drawArc(accent.copy(alpha = .25f), 135f, 270f * turn, false, style = Stroke(8.dp.toPx(), cap = StrokeCap.Round))
    drawArc(accent, 135f, 270f * turn, false, style = arc)
    drawCircle(Brush.radialGradient(listOf(Color.Black, Color.Transparent), center + Offset(0f, r * .2f), r), r, center + Offset(0f, r * .2f))
    drawCircle(Color(0xFF1A1C20), r * .76f)
    val start = 135f + 270f * turn
    fun polar(deg: Float, radius: Float) = center + Offset(cos(deg * PI.toFloat() / 180f), sin(deg * PI.toFloat() / 180f)) * radius
    for (i in 0 until 40) drawLine(Color.White.copy(alpha = .22f), polar(start + i * 9f, r * .66f), polar(start + i * 9f, r * .75f), 1.dp.toPx())
    val dark = Color(0xFF4A4F57)
    val light = Color(0xFFD5DAE0)
    drawCircle(Brush.sweepGradient(listOf(dark, light, dark, light, dark)), r * .62f)
    for (i in 1..6) drawCircle(Color.Black.copy(alpha = .08f), r * .09f * i, style = Stroke(1f))
    drawLine(Color.Black, polar(start, r * .22f), polar(start, r * .56f), 3.dp.toPx(), StrokeCap.Round)
}