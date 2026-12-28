
package com.lebaillyapp.soundreactiveshaderplayground

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.lebaillyapp.soundreactiveshaderplayground.ui.screen.VisualizerScreen3
import com.lebaillyapp.soundreactiveshaderplayground.ui.theme.SoundReactiveShaderPlaygroundTheme
import com.lebaillyapp.soundreactiveshaderplayground.viewmodel.PlaybackViewModel

/**
 * Main entry point of SRSP.
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        val viewModel = ViewModelProvider(this)[
            PlaybackViewModel::class.java
        ]

        setContent {
            SoundReactiveShaderPlaygroundTheme {
                VisualizerScreen3(viewModel)
            }
        }
    }
}
