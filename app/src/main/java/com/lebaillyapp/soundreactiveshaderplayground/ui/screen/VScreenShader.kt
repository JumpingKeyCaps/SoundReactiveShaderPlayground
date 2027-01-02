
package com.lebaillyapp.soundreactiveshaderplayground.ui.screen

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.unit.sp
import com.lebaillyapp.soundreactiveshaderplayground.audio.AudioAnalysis
import com.lebaillyapp.soundreactiveshaderplayground.shader.model.AudioModulationSource
import com.lebaillyapp.soundreactiveshaderplayground.viewmodel.PlaybackViewModel
import com.lebaillyapp.soundreactiveshaderplayground.viewmodel.ShaderViewModel

/**
 * Full-screen AGSL shader visualizer.
 *
 * Handles shader compilation, system uniforms,
 * audio uniforms and audio modulation.
 *
 * System uniforms:
 * - resolution: float2
 * - time: float
 * - deltaTime: float
 * - frame: float
 *
 * Audio uniforms:
 * - uAmplitude: float
 * - uPeak: float
 * - uLow: float
 * - uMid: float
 * - uHigh: float
 * - uTransient: float
 *
 * @param playbackViewModel Shared playback and audio analysis ViewModel.
 * @param shaderViewModel Shader preset and parameter ViewModel.
 * @param isActive Whether this page is the active pager page.
 * @param isVisible Whether this page is currently visible.
 * @param defaultPresetId Optional preset selected when no preset is active.
 */
@Composable
fun VScreenShader(
    playbackViewModel: PlaybackViewModel,
    shaderViewModel: ShaderViewModel,
    isActive: Boolean,
    isVisible: Boolean,
    defaultPresetId: String? = null
) {
    val shaderState by shaderViewModel.state.collectAsState()
    val selectedPreset = shaderState.selectedPreset

    /**
     * Selects the requested default preset when none is selected.
     * Falls back to the first available preset.
     */
    LaunchedEffect(shaderState.presets, selectedPreset, defaultPresetId) {
        if (selectedPreset == null && shaderState.presets.isNotEmpty()) {
            val defaultPreset = defaultPresetId
                ?.let { presetId ->
                    shaderState.presets.firstOrNull { it.id == presetId }
                }
                ?: shaderState.presets.first()

            shaderViewModel.selectPreset(defaultPreset.id)
        }
    }

    /**
     * Keeps the last audio analysis when P1 becomes inactive.
     */
    val audioAnalysisState = remember {
        mutableStateOf(AudioAnalysis())
    }

    val audioAnalysis by audioAnalysisState

    LaunchedEffect(isActive) {
        if (isActive) {
            playbackViewModel.audioAnalysis.collect { analysis ->
                audioAnalysisState.value = analysis
            }
        }
    }

    val isRuntimeShaderSupported =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    val shaderSource = selectedPreset?.source

    /**
     * Compiles the shader only when its source changes.
     */
    val shaderCompileResult = remember(
        shaderSource,
        isRuntimeShaderSupported
    ) {
        if (isRuntimeShaderSupported && !shaderSource.isNullOrBlank()) {
            runCatching {
                RuntimeShader(shaderSource)
            }
        } else {
            null
        }
    }

    val runtimeShader = shaderCompileResult?.getOrNull()

    val shaderBrush = remember(runtimeShader) {
        runtimeShader?.let { ShaderBrush(it) }
    }

    /**
     * System uniform state.
     */
    var frameIndex by remember(runtimeShader) {
        mutableLongStateOf(0L)
    }

    var uniformError by remember(runtimeShader) {
        mutableStateOf<String?>(null)
    }

    /**
     * Updates time-related system uniforms at display frame rate.
     *
     * The loop is cancelled automatically when P1 becomes inactive,
     * invisible or when the RuntimeShader changes.
     */
    LaunchedEffect(runtimeShader, isActive, isVisible) {
        val shader = runtimeShader ?: return@LaunchedEffect

        if (!isActive || !isVisible) {
            return@LaunchedEffect
        }

        var startTimeNanos = 0L
        var previousFrameNanos = 0L
        var currentFrame = 0L

        try {
            while (true) {
                val frameTimeNanos = withFrameNanos { it }

                if (startTimeNanos == 0L) {
                    startTimeNanos = frameTimeNanos
                    previousFrameNanos = frameTimeNanos
                }

                val elapsedSeconds =
                    (frameTimeNanos - startTimeNanos) / 1_000_000_000f

                val deltaSeconds =
                    (frameTimeNanos - previousFrameNanos) / 1_000_000_000f

                previousFrameNanos = frameTimeNanos
                currentFrame++

                shader.setFloatUniform(
                    "time",
                    elapsedSeconds
                )

                shader.setFloatUniform(
                    "deltaTime",
                    deltaSeconds
                )

                shader.setFloatUniform(
                    "frame",
                    currentFrame.toFloat()
                )

                frameIndex = currentFrame
            }
        } catch (exception: Exception) {
            uniformError = exception.message
                ?: "Unable to update system uniforms."
        }
    }

    /**
     * Applies preset values, raw audio uniforms and audio modulation.
     */
    LaunchedEffect(
        runtimeShader,
        selectedPreset,
        shaderState.uniformValues,
        audioAnalysis,
        isActive
    ) {
        uniformError = null

        val shader = runtimeShader ?: return@LaunchedEffect
        val preset = selectedPreset ?: return@LaunchedEffect

        try {
            // Apply base preset uniform values.
            preset.uniforms.forEach { uniform ->
                val values = shaderState.uniformValues[uniform.name]
                    ?: uniform.defaultValue

                shader.setFloatUniform(
                    uniform.name,
                    values.toFloatArray()
                )
            }

            // Apply raw audio analysis values.
            if (isActive) {
                shader.setFloatUniform(
                    "uAmplitude",
                    audioAnalysis.amplitude
                )

                shader.setFloatUniform(
                    "uPeak",
                    audioAnalysis.peak
                )

                shader.setFloatUniform(
                    "uLow",
                    audioAnalysis.low
                )

                shader.setFloatUniform(
                    "uMid",
                    audioAnalysis.mid
                )

                shader.setFloatUniform(
                    "uHigh",
                    audioAnalysis.high
                )

                shader.setFloatUniform(
                    "uTransient",
                    audioAnalysis.transient
                )
            }

            // Apply audio modulation on top of raw audio values.
            if (isActive && preset.modulation.enabled) {
                val enabledMappings = preset.modulation.mappings
                    .filter { it.enabled }
                    .groupBy { it.targetUniform }

                enabledMappings.forEach { (targetUniform, mappings) ->

                    // No implicit combination of multiple mappings.
                    if (mappings.size != 1) return@forEach

                    val mapping = mappings.first()

                    val sourceValue = when (mapping.source) {
                        AudioModulationSource.AMPLITUDE ->
                            audioAnalysis.amplitude

                        AudioModulationSource.PEAK ->
                            audioAnalysis.peak

                        AudioModulationSource.LOW ->
                            audioAnalysis.low

                        AudioModulationSource.MID ->
                            audioAnalysis.mid

                        AudioModulationSource.HIGH ->
                            audioAnalysis.high

                        AudioModulationSource.TRANSIENT ->
                            audioAnalysis.transient
                    }

                    val effectiveValue =
                        sourceValue * mapping.control.value

                    shader.setFloatUniform(
                        targetUniform,
                        effectiveValue
                    )
                }
            }
        } catch (exception: Exception) {
            uniformError = exception.message
                ?: "Unable to update shader uniforms."
        }
    }

    if (!isVisible) return

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        when {
            !isRuntimeShaderSupported -> {
                Text(
                    text = "AGSL requires Android 13 or later.",
                    color = Color.White,
                    fontSize = 16.sp
                )
            }

            selectedPreset == null -> {
                Text(
                    text = shaderState.errorMessage
                        ?: "Loading shader preset...",
                    color = Color.White,
                    fontSize = 16.sp
                )
            }

            shaderCompileResult?.isFailure == true -> {
                Text(
                    text = "Shader compilation failed:\n" +
                            (
                                    shaderCompileResult.exceptionOrNull()?.message
                                        ?: "Unknown AGSL error"
                                    ),
                    color = Color.White,
                    fontSize = 14.sp
                )
            }

            shaderBrush != null -> {
                Canvas(
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Read frameIndex to invalidate the Canvas each frame.
                    @Suppress("UNUSED_VARIABLE")
                    val currentFrame = frameIndex

                    // Resolution is supplied in physical pixels.
                    runtimeShader?.setFloatUniform(
                        "resolution",
                        floatArrayOf(
                            size.width,
                            size.height
                        )
                    )

                    drawRect(
                        brush = shaderBrush
                    )
                }

                if (uniformError != null) {
                    Text(
                        text = "Uniform error: $uniformError",
                        color = Color.White,
                        fontSize = 12.sp
                    )
                }
            }

            else -> {
                Text(
                    text = "Shader unavailable.",
                    color = Color.White,
                    fontSize = 16.sp
                )
            }
        }
    }
}
