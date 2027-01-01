package com.lebaillyapp.soundreactiveshaderplayground.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.lebaillyapp.soundreactiveshaderplayground.navigation.pages.AudioPlayerPage
import com.lebaillyapp.soundreactiveshaderplayground.navigation.pages.ShaderEditorPage
import com.lebaillyapp.soundreactiveshaderplayground.navigation.pages.ShaderVisualizerPage
import com.lebaillyapp.soundreactiveshaderplayground.viewmodel.PlaybackViewModel
import com.lebaillyapp.soundreactiveshaderplayground.viewmodel.ShaderViewModel


/**
 * Hosts the main application pages inside a horizontal pager.
 *
 * @param playbackViewModel Shared playback and audio analysis ViewModel.
 * @param shaderViewModel Shared shader configuration ViewModel.
 */
@Composable
fun MainScreen(
    playbackViewModel: PlaybackViewModel,
    shaderViewModel: ShaderViewModel
) {

    val pagerState = rememberPagerState(
        initialPage = AppPages.PLAYER,
        pageCount = { AppPages.COUNT }
    )

    // Page selected after the pager has settled.
    val activePage by remember(pagerState) {
        derivedStateOf { pagerState.settledPage }
    }

    // Pages currently intersecting the pager viewport.
    val visiblePages by remember(pagerState) {
        derivedStateOf {
            pagerState.layoutInfo.visiblePagesInfo
                .map { it.index }
                .toSet()
        }
    }

    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize(),
        beyondViewportPageCount = 0,
        key = { page -> page }
    ) { page ->

        val isActive = activePage == page
        val isVisible = page in visiblePages

        when (page) {
            AppPages.PLAYER -> AudioPlayerPage(
                viewModel = playbackViewModel,
                isActive = isActive,
                isVisible = isVisible
            )

            AppPages.VISUALIZER -> ShaderVisualizerPage(
                playbackViewModel = playbackViewModel,
                shaderViewModel = shaderViewModel,
                isActive = isActive,
                isVisible = isVisible
            )

            AppPages.EDITOR -> ShaderEditorPage(
                isActive = isActive
            )
        }
    }
}
