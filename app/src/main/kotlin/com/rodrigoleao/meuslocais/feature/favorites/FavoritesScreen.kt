package com.rodrigoleao.meuslocais.feature.favorites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rodrigoleao.meuslocais.R
import com.rodrigoleao.meuslocais.core.designsystem.components.EmptyState
import com.rodrigoleao.meuslocais.core.designsystem.components.EmptyStarIllustration
import com.rodrigoleao.meuslocais.core.designsystem.components.LocationCard
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelToastHost
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelTopBar
import com.rodrigoleao.meuslocais.core.designsystem.components.cardSpacing
import com.rodrigoleao.meuslocais.core.designsystem.components.rememberPixelToastState
import com.rodrigoleao.meuslocais.feature.common.LocationUi
import com.rodrigoleao.meuslocais.feature.common.rememberRouteOpener

@Composable
fun FavoritesScreen(
    onDetails: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FavoritesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val toast = rememberPixelToastState()
    val openRoute = rememberRouteOpener(toast)

    Box(modifier.fillMaxSize()) {
        FavoritesContent(
            state = state,
            onOpenRoute = { openRoute(it.routeUrl) },
            onToggleFavorite = viewModel::onToggleFavorite,
            onDetails = onDetails,
        )
        PixelToastHost(toast, Modifier.align(Alignment.TopCenter))
    }
}

@Composable
fun FavoritesContent(
    state: FavoritesUiState,
    onOpenRoute: (LocationUi) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onDetails: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        PixelTopBar(title = stringResource(R.string.favorites_title))

        when {
            state.isLoading -> Unit

            state.locations.isEmpty() -> EmptyState(
                title = stringResource(R.string.favorites_empty_title),
                message = stringResource(R.string.favorites_empty_message),
            ) { EmptyStarIllustration() }

            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(state.columns.count),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(state.columns.cardSpacing),
                verticalArrangement = Arrangement.spacedBy(state.columns.cardSpacing),
            ) {
                items(state.locations, key = { it.id }) { location ->
                    LocationCard(
                        name = location.name,
                        iconId = location.iconId,
                        isFavorite = true,
                        onClick = { onOpenRoute(location) },
                        onToggleFavorite = { onToggleFavorite(location.id) },
                        onDetails = { onDetails(location.id) },
                    )
                }
            }
        }
    }
}
