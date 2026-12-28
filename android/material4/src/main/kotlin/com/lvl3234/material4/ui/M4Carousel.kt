package com.lvl3234.material4.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * Carrossel: o cartão da frente fica inteiro e os vizinhos encolhem conforme se afastam.
 *
 * @param item desenho de um cartão. Já vem recortado e deve ocupar todo o espaço que recebe.
 */
@Composable
fun M4Carousel(
    count: Int,
    modifier: Modifier = Modifier,
    itemWidth: Dp = 220.dp,
    height: Dp = 160.dp,
    state: PagerState = rememberPagerState { count },
    item: @Composable (index: Int) -> Unit
) {
    HorizontalPager(
        state = state,
        modifier = modifier.fillMaxWidth().height(height),
        pageSize = PageSize.Fixed(itemWidth),
        contentPadding = PaddingValues(end = 48.dp),
        pageSpacing = 8.dp
    ) { page ->
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val away = abs(state.currentPage - page + state.currentPageOffsetFraction).coerceIn(0f, 1f)
                    scaleX = 1f - 0.06f * away
                    scaleY = 1f - 0.16f * away
                    alpha = 1f - 0.3f * away
                }
                .clip(m4Shape(32.dp)),
            propagateMinConstraints = true
        ) { item(page) }
    }
}
