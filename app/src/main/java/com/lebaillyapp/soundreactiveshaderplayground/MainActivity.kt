package com.lebaillyapp.soundreactiveshaderplayground

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.lebaillyapp.soundreactiveshaderplayground.navigation.MainScreen
import com.lebaillyapp.soundreactiveshaderplayground.shader.data.ResourceShaderPresetRepository
import com.lebaillyapp.soundreactiveshaderplayground.ui.screen.VScreenHOpti
import com.lebaillyapp.soundreactiveshaderplayground.ui.theme.SoundReactiveShaderPlaygroundTheme
import com.lebaillyapp.soundreactiveshaderplayground.viewmodel.PlaybackViewModel
import com.lebaillyapp.soundreactiveshaderplayground.viewmodel.ShaderViewModel


/**
 * Main entry point of SRSP.
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        val playbackViewModel = ViewModelProvider(this)[
            PlaybackViewModel::class.java
        ]

        val shaderFactory = object : ViewModelProvider.Factory {

            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(ShaderViewModel::class.java)) {
                    @Suppress("UNCHECKED_CAST")
                    return ShaderViewModel(
                        repository = ResourceShaderPresetRepository(applicationContext)
                    ) as T
                }

                throw IllegalArgumentException(
                    "Unknown ViewModel class: ${modelClass.name}"
                )
            }
        }

        val shaderViewModel = ViewModelProvider(this, shaderFactory)[
            ShaderViewModel::class.java
        ]

        setContent {
            SoundReactiveShaderPlaygroundTheme {
                MainScreen(
                    playbackViewModel = playbackViewModel,
                    shaderViewModel = shaderViewModel
                )
            }
        }
    }
}