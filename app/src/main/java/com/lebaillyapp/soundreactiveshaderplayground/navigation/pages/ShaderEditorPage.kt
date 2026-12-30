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
 * Temporary placeholder for the shader editor page.
 */
@Composable
fun ShaderEditorPage(isActive: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF493044)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "PAGE 2\nSHADER EDITOR",
            color = Color.White,
            fontSize = 24.sp
        )
    }
}