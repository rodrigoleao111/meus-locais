package com.rodrigoleao.meuslocais.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.rodrigoleao.meuslocais.R
import com.rodrigoleao.meuslocais.core.designsystem.components.BottomBarItem
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelBottomBar
import com.rodrigoleao.meuslocais.core.designsystem.sprites.GlyphArt
import com.rodrigoleao.meuslocais.core.designsystem.theme.PixelTheme
import com.rodrigoleao.meuslocais.domain.model.Location
import com.rodrigoleao.meuslocais.feature.details.DetailsScreen
import com.rodrigoleao.meuslocais.feature.favorites.FavoritesScreen
import com.rodrigoleao.meuslocais.feature.form.IconSelectionScreen
import com.rodrigoleao.meuslocais.feature.form.LocationFormScreen
import com.rodrigoleao.meuslocais.feature.home.HomeScreen
import com.rodrigoleao.meuslocais.feature.settings.ManageLocationsScreen
import com.rodrigoleao.meuslocais.feature.settings.SettingsScreen
import com.rodrigoleao.meuslocais.feature.splash.SplashScreen

private val BottomBarItems = listOf(
    BottomBarItem(Routes.HOME, R.string.nav_home, GlyphArt.HOME),
    BottomBarItem(Routes.FAVORITES, R.string.nav_favorites, GlyphArt.STAR),
    BottomBarItem(Routes.SETTINGS, R.string.nav_settings, GlyphArt.GEAR),
)

/**
 * Raiz da interface: o grafo de telas e, nas três principais, a barra de navegação inferior.
 *
 * [sharedText] é o que outro app compartilhou: assim que a abertura termina, vira um cadastro já preenchido
 * e [onSharedTextHandled] avisa que ele foi usado.
 */
@Composable
fun AppRoot(sharedText: String? = null, onSharedTextHandled: () -> Unit = {}) {
    val navController = rememberNavController()
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route

    LaunchedEffect(sharedText, currentRoute) {
        if (sharedText != null && currentRoute != null && currentRoute != Routes.SPLASH) {
            // Volta à Home antes: se o usuário estava em outra tela ou num cadastro, o novo local tem prioridade.
            navController.navigate(Routes.add(sharedText)) { popUpTo(Routes.HOME) }
            onSharedTextHandled()
        }
    }

    Column(Modifier.fillMaxSize().background(PixelTheme.colors.background)) {
        AppNavHost(navController, Modifier.weight(1f))
        if (currentRoute in Routes.withBottomBar) {
            PixelBottomBar(
                items = BottomBarItems,
                selectedRoute = currentRoute,
                onSelect = { item ->
                    navController.navigate(item.route) {
                        popUpTo(Routes.HOME) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
            )
        }
    }
}

@Composable
private fun AppNavHost(navController: NavHostController, modifier: Modifier = Modifier) {
    val back: () -> Unit = { navController.popBackStack() }

    NavHost(
        navController = navController,
        startDestination = Routes.SPLASH,
        modifier = modifier,
        // Transições curtas: o padrão (700 ms) deixa a troca de tela arrastada.
        enterTransition = { fadeIn(tween(180)) },
        exitTransition = { fadeOut(tween(180)) },
        popEnterTransition = { fadeIn(tween(180)) },
        popExitTransition = { fadeOut(tween(180)) },
    ) {
        composable(Routes.SPLASH) {
            SplashScreen(
                onFinished = {
                    navController.navigate(Routes.HOME) { popUpTo(Routes.SPLASH) { inclusive = true } }
                },
            )
        }

        composable(Routes.HOME) { entry ->
            val unlocked by entry.savedStateHandle.getStateFlow(RESULT_UNLOCKED, false).collectAsStateWithLifecycle()
            HomeScreen(
                unlocked = unlocked,
                onUnlockedShown = { entry.savedStateHandle[RESULT_UNLOCKED] = false },
                onAdd = { navController.navigate(Routes.add()) },
                onDetails = { navController.navigate(Routes.details(it)) },
            )
        }

        composable(Routes.FAVORITES) {
            FavoritesScreen(onDetails = { navController.navigate(Routes.details(it)) })
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(onManage = { navController.navigate(Routes.MANAGE) })
        }

        composable(Routes.MANAGE) {
            ManageLocationsScreen(onBack = back, onEdit = { navController.navigate(Routes.edit(it)) })
        }

        composable(
            route = Routes.ADD,
            arguments = listOf(
                navArgument(ARG_SHARED) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) { entry ->
            FormDestination(navController, entry, resultKey = RESULT_UNLOCKED)
        }

        composable(
            route = Routes.EDIT,
            arguments = listOf(navArgument(ARG_ID) { type = NavType.LongType }),
        ) { entry ->
            FormDestination(navController, entry, resultKey = RESULT_UPDATED)
        }

        composable(
            route = Routes.DETAILS,
            arguments = listOf(navArgument(ARG_ID) { type = NavType.LongType }),
        ) { entry ->
            val updated by entry.savedStateHandle.getStateFlow(RESULT_UPDATED, false).collectAsStateWithLifecycle()
            DetailsScreen(
                updated = updated,
                onUpdatedShown = { entry.savedStateHandle[RESULT_UPDATED] = false },
                onBack = back,
                onEdit = { navController.navigate(Routes.edit(it)) },
            )
        }

        iconSelection(navController)
    }
}

/**
 * Cadastro e edição usam a mesma tela. Ao salvar, deixam um sinal ([resultKey]) para a tela anterior
 * mostrar o aviso certo; o ícone escolhido volta por [RESULT_ICON].
 */
@Composable
private fun FormDestination(navController: NavHostController, entry: NavBackStackEntry, resultKey: String) {
    val pickedIcon by entry.savedStateHandle.getStateFlow<String?>(RESULT_ICON, null).collectAsStateWithLifecycle()
    LocationFormScreen(
        pickedIcon = pickedIcon,
        onPickedIconConsumed = { entry.savedStateHandle[RESULT_ICON] = null },
        onBack = { navController.popBackStack() },
        onPickIcon = { navController.navigate(Routes.icons(it)) },
        onSaved = {
            navController.previousBackStackEntry?.savedStateHandle?.set(resultKey, true)
            navController.popBackStack()
        },
        onNotFound = { navController.popBackStack() },
    )
}

private fun NavGraphBuilder.iconSelection(navController: NavHostController) {
    composable(
        route = Routes.ICONS,
        arguments = listOf(navArgument(ARG_ICON) { type = NavType.StringType }),
    ) { entry ->
        IconSelectionScreen(
            selectedId = entry.arguments?.getString(ARG_ICON) ?: Location.DEFAULT_ICON_ID,
            onSelect = { iconId ->
                navController.previousBackStackEntry?.savedStateHandle?.set(RESULT_ICON, iconId)
                navController.popBackStack()
            },
            onBack = { navController.popBackStack() },
        )
    }
}
