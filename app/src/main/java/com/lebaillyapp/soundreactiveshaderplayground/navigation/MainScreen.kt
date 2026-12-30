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


/**
 * Hosts the main application pages inside a horizontal pager.
 *
 * @param viewModel Shared playback and audio analysis ViewModel.
 */
@Composable
fun MainScreen(viewModel: PlaybackViewModel) {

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
                viewModel = viewModel,
                isActive = isActive,
                isVisible = isVisible
            )

            AppPages.VISUALIZER -> ShaderVisualizerPage(
                isActive = isActive
            )

            AppPages.EDITOR -> ShaderEditorPage(
                isActive = isActive
            )
        }
    }
}
