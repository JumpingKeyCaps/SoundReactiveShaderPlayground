package com.lebaillyapp.soundreactiveshaderplayground.navigation.pages


import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp

/**
 * Temporary placeholder for the shader visualizer page.
 */
@Composable
fun ShaderVisualizerPage(isActive: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF263D2D)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "PAGE 1\nSHADER VISUALIZER",
            color = Color.White,
            fontSize = 24.sp
        )
    }
}