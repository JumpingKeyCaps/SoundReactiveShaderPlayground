package com.lebaillyapp.soundreactiveshaderplayground.navigation.pages


import androidx.compose.runtime.Composable
import com.lebaillyapp.soundreactiveshaderplayground.ui.screen.VScreenAP
import com.lebaillyapp.soundreactiveshaderplayground.ui.screen.VScreenHOpti
import com.lebaillyapp.soundreactiveshaderplayground.viewmodel.PlaybackViewModel


/**
 * Hosts the audio player screen.
 *
 * @param viewModel Shared playback and audio analysis ViewModel.
 * @param isActive Whether this page is currently selected.
 * @param isVisible Whether this page currently intersects the pager viewport.
 */
@Composable
fun AudioPlayerPage(
    viewModel: PlaybackViewModel,
    isActive: Boolean,
    isVisible: Boolean
) {
    VScreenAP(
        viewModel = viewModel,
        isActive = isActive,
        isVisible = isVisible
    )
}