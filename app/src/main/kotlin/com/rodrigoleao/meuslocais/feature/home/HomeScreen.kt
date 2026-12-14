package com.rodrigoleao.meuslocais.feature.home

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rodrigoleao.meuslocais.R
import com.rodrigoleao.meuslocais.core.designsystem.components.EmptyMapIllustration
import com.rodrigoleao.meuslocais.core.designsystem.components.EmptyState
import com.rodrigoleao.meuslocais.core.designsystem.components.LocationCard
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelFab
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelSearchField
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelSprite
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelText
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelToastHost
import com.rodrigoleao.meuslocais.core.designsystem.components.ScenicBanner
import com.rodrigoleao.meuslocais.core.designsystem.components.ToastKind
import com.rodrigoleao.meuslocais.core.designsystem.components.cardSpacing
import com.rodrigoleao.meuslocais.core.designsystem.components.pixelBob
import com.rodrigoleao.meuslocais.core.designsystem.components.rememberPixelToastState
import com.rodrigoleao.meuslocais.core.designsystem.sprites.GlyphArt
import com.rodrigoleao.meuslocais.core.designsystem.theme.PixelTheme
import com.rodrigoleao.meuslocais.domain.model.CityGrowth
import com.rodrigoleao.meuslocais.domain.model.CityPiece
import com.rodrigoleao.meuslocais.domain.model.CityStage
import com.rodrigoleao.meuslocais.feature.common.LocationUi
import com.rodrigoleao.meuslocais.feature.common.rememberRouteOpener
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyGridState

/**
 * @param unlocked `true` logo depois de salvar um local novo (resultado da tela de cadastro);
 * mostra "Novo destino desbloqueado!" e chama [onUnlockedShown] para o sinal ser consumido.
 */
@Composable
fun HomeScreen(
    unlocked: Boolean,
    onUnlockedShown: () -> Unit,
    onAdd: () -> Unit,
    onDetails: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val toast = rememberPixelToastState()
    val openRoute = rememberRouteOpener(toast)
    val unlockedText = stringResource(R.string.home_unlocked)
    var celebrateNewest by remember { mutableStateOf(false) }

    LaunchedEffect(unlocked) {
        if (unlocked) {
            celebrateNewest = true
            toast.show(unlockedText, ToastKind.Reward)
            onUnlockedShown()
        }
    }

    Box(modifier.fillMaxSize()) {
        HomeContent(
            state = state,
            query = query,
            onQueryChange = viewModel::onQueryChange,
            onAdd = onAdd,
            onOpenRoute = { openRoute(it.routeUrl) },
            onToggleFavorite = viewModel::onToggleFavorite,
            onDetails = onDetails,
            onReorder = viewModel::onReorder,
            celebrateNewest = celebrateNewest,
        )
        PixelToastHost(toast, Modifier.align(Alignment.TopCenter))
    }
}

/**
 * Conteúdo da Home sem dependência de ViewModel, para poder ser testado e visualizado isoladamente.
 *
 * @param celebrateNewest `true` logo depois de salvar um local: a peça que ele acrescentou ao cenário
 * cai do céu em vez de simplesmente aparecer.
 */
@Composable
fun HomeContent(
    state: HomeUiState,
    query: String,
    onQueryChange: (String) -> Unit,
    onAdd: () -> Unit,
    onOpenRoute: (LocationUi) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onDetails: (Long) -> Unit,
    onReorder: (List<Long>) -> Unit,
    modifier: Modifier = Modifier,
    celebrateNewest: Boolean = false,
) {
    val colors = PixelTheme.colors
    val haptics = LocalHapticFeedback.current
    val gridState = rememberLazyGridState()

    // O cenário depende do total de locais, não do que a busca está mostrando.
    val city = remember(state.totalCount) { CityGrowth.stageFor(state.totalCount) }
    val highlight = if (celebrateNewest && !state.isLoading) city.newest else null

    // Ordem exibida durante o arraste; só vai para o banco quando o dedo solta o card.
    var ordered by remember(state.locations) { mutableStateOf(state.locations) }
    val canReorder = query.isBlank() && ordered.size > 1
    val reorderState = rememberReorderableLazyGridState(gridState) { from, to ->
        val fromId = from.key as? Long ?: return@rememberReorderableLazyGridState
        val toId = to.key as? Long ?: return@rememberReorderableLazyGridState // cabeçalho não é alvo
        val fromIndex = ordered.indexOfFirst { it.id == fromId }
        val toIndex = ordered.indexOfFirst { it.id == toId }
        if (fromIndex >= 0 && toIndex >= 0) {
            ordered = ordered.toMutableList().apply { add(toIndex, removeAt(fromIndex)) }
            haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
        }
    }

    Box(modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(state.columns.count),
            state = gridState,
            modifier = Modifier.fillMaxSize(),
            // O espaço de baixo deixa o último card passar por cima do botão flutuante.
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = FabClearance),
            horizontalArrangement = Arrangement.spacedBy(state.columns.cardSpacing),
            verticalArrangement = Arrangement.spacedBy(state.columns.cardSpacing),
        ) {
            fullSpanItem("header") { Header(city, highlight) }

            if (!state.isLoading && state.totalCount > 0) {
                fullSpanItem("search") {
                    PixelSearchField(
                        value = query,
                        onValueChange = onQueryChange,
                        placeholder = stringResource(R.string.home_search_hint),
                        clearLabel = stringResource(R.string.home_search_clear),
                    )
                }
            }

            when {
                state.isLoading -> Unit

                state.totalCount == 0 -> fullSpanItem("empty") {
                    EmptyState(
                        title = stringResource(R.string.home_empty_title),
                        message = stringResource(R.string.home_empty_message),
                    ) { EmptyMapIllustration() }
                }

                ordered.isEmpty() -> fullSpanItem("no-results") {
                    EmptyState(
                        title = stringResource(R.string.home_search_empty_title),
                        message = stringResource(R.string.home_search_empty_message, query.trim()),
                    ) {
                        PixelSprite(
                            GlyphArt.SEARCH,
                            width = 72.dp,
                            tint = colors.textSecondary,
                            modifier = Modifier.pixelBob(distance = 6.dp),
                        )
                    }
                }

                else -> {
                    items(ordered, key = { it.id }) { location ->
                        ReorderableItem(reorderState, key = location.id, enabled = canReorder) { isDragging ->
                            val dragModifier = if (canReorder) {
                                Modifier.longPressDraggableHandle(
                                    onDragStarted = { haptics.performHapticFeedback(HapticFeedbackType.LongPress) },
                                    onDragStopped = { onReorder(ordered.map { it.id }) },
                                )
                            } else {
                                Modifier
                            }
                            LocationCard(
                                name = location.name,
                                iconId = location.iconId,
                                isFavorite = location.isFavorite,
                                modifier = Modifier.scale(if (isDragging) 1.06f else 1f).then(dragModifier),
                                onClick = { onOpenRoute(location) },
                                onToggleFavorite = { onToggleFavorite(location.id) },
                                onDetails = { onDetails(location.id) },
                            )
                        }
                    }
                    if (canReorder) {
                        fullSpanItem("hint") {
                            PixelText(
                                stringResource(R.string.home_reorder_hint),
                                style = PixelTheme.type.small,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            )
                        }
                    }
                }
            }
        }

        PixelFab(
            glyph = GlyphArt.PLUS,
            contentDescription = stringResource(R.string.home_add),
            onClick = onAdd,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 16.dp),
        )
    }
}

/** Altura que o botão flutuante ocupa no canto de baixo (64dp do botão + 16dp de margem + folga). */
private val FabClearance = 104.dp

@Composable
private fun Header(city: CityStage, highlight: CityPiece?) {
    val colors = PixelTheme.colors
    Column(
        modifier = Modifier.statusBarsPadding().padding(top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PixelText(
            stringResource(R.string.app_name).uppercase(),
            style = PixelTheme.type.title,
            color = colors.title,
        )
        PixelText(
            stringResource(R.string.slogan),
            style = PixelTheme.type.bodyStrong,
            color = colors.textSecondary,
        )
        ScenicBanner(
            modifier = Modifier.border(3.dp, colors.panelBorder),
            stage = city,
            highlight = highlight,
            contentDescription = stringResource(R.string.home_scene_description, city.pieces.size, CityGrowth.MAX_LOCATIONS),
        )
    }
}

private fun LazyGridScope.fullSpanItem(key: Any, content: @Composable LazyGridItemScope.() -> Unit) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }, content = content)
}
