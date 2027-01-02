package com.lebaillyapp.soundreactiveshaderplayground.navigation.pages


import androidx.compose.runtime.Composable
import com.lebaillyapp.soundreactiveshaderplayground.ui.screen.VScreenShader
import com.lebaillyapp.soundreactiveshaderplayground.viewmodel.PlaybackViewModel
import com.lebaillyapp.soundreactiveshaderplayground.viewmodel.ShaderViewModel

/**
 * Temporary placeholder for the shader visualizer page.
 */
@Composable
fun ShaderVisualizerPage(
    playbackViewModel: PlaybackViewModel,
    shaderViewModel: ShaderViewModel,
    isActive: Boolean,
    isVisible: Boolean
) {
    VScreenShader(
        playbackViewModel = playbackViewModel,
        shaderViewModel = shaderViewModel,
        isActive = isActive,
        isVisible = isVisible,
        defaultPresetId = "audio_uniforms"
    )
}