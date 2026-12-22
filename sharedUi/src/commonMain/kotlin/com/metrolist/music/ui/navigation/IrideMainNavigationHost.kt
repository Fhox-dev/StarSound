package com.metrolist.music.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.metrolist.music.navigation.AppRoutes

/**
 * Multiplatform root for the four primary destinations. Platform hosts provide the original
 * destination composables and can add the rest of the app graph without duplicating this root.
 */
@Composable
fun IrideMainNavigationHost(
    home: @Composable (NavHostController, NavBackStackEntry) -> Unit,
    library: @Composable (NavHostController, NavBackStackEntry) -> Unit,
    account: @Composable (NavHostController, NavBackStackEntry) -> Unit,
    search: @Composable (NavHostController, NavBackStackEntry) -> Unit,
    modifier: Modifier = Modifier,
    startDestination: String = AppRoutes.Home,
    navController: NavHostController? = null,
    enterTransition: (AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition)? = null,
    exitTransition: (AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition)? = null,
    popEnterTransition: (AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition)? = enterTransition,
    popExitTransition: (AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition)? = exitTransition,
    onControllerReady: (NavHostController) -> Unit = {},
    screenContent: @Composable (AnimatedVisibilityScope, String, NavBackStackEntry, @Composable () -> Unit) -> Unit =
        { _, _, _, content -> content() },
    additionalDestinations: NavGraphBuilder.() -> Unit = {},
) {
    val activeNavController = navController ?: rememberNavController()

    LaunchedEffect(activeNavController) {
        onControllerReady(activeNavController)
    }

    val graph: NavGraphBuilder.() -> Unit = {
        composable(AppRoutes.Home) { entry ->
            screenContent(this, AppRoutes.Home, entry) { home(activeNavController, entry) }
        }
        composable(AppRoutes.Library) { entry ->
            screenContent(this, AppRoutes.Library, entry) { library(activeNavController, entry) }
        }
        composable(AppRoutes.Account) { entry ->
            screenContent(this, AppRoutes.Account, entry) { account(activeNavController, entry) }
        }
        composable(AppRoutes.Search) { entry ->
            screenContent(this, AppRoutes.Search, entry) { search(activeNavController, entry) }
        }
        additionalDestinations()
    }

    if (enterTransition == null && exitTransition == null && popEnterTransition == null && popExitTransition == null) {
        NavHost(
            navController = activeNavController,
            startDestination = startDestination,
            modifier = modifier,
            builder = graph,
        )
    } else {
        NavHost(
            navController = activeNavController,
            startDestination = startDestination,
            modifier = modifier,
            enterTransition = requireNotNull(enterTransition),
            exitTransition = requireNotNull(exitTransition),
            popEnterTransition = requireNotNull(popEnterTransition),
            popExitTransition = requireNotNull(popExitTransition),
            builder = graph,
        )
    }
}
