package io.github.swopnil.birthmark.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import io.github.swopnil.birthmark.feature.addedit.AddEventScreen
import io.github.swopnil.birthmark.feature.event.EventEditorScreen
import io.github.swopnil.birthmark.feature.settings.ColorSchemeScreen
import io.github.swopnil.birthmark.feature.settings.SettingsViewModel
import io.github.swopnil.birthmark.feature.trash.TrashScreen
import io.github.swopnil.birthmark.feature.persondetail.PersonDetailScreen

private const val DETAIL_ENTER_MILLIS = 200
private const val DETAIL_EXIT_MILLIS = 110

@Composable
fun BirthMarkOverlayNavHost(
    navController: NavHostController,
    settingsViewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = HomeRoute,
        modifier = modifier,
        enterTransition = { detailEnter() },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { detailExit() },
        predictivePopEnterTransition = { EnterTransition.None },
        predictivePopExitTransition = { detailPredictiveExit() },
    ) {
        composable<HomeRoute> {
            Box(Modifier.fillMaxSize())
        }
        composable<PersonDetailRoute> { entry ->
            val route = entry.toRoute<PersonDetailRoute>()
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
            ) {
                PersonDetailScreen(
                    personId = route.personId,
                    onBack = { navController.popBackStack() },
                    onEdit = {
                        navController.navigate(AddEventRoute(route.personId))
                    },
                    onAddEvent = {
                        navController.navigate(PersonEventRoute(route.personId))
                    },
                    onEditEvent = { eventId ->
                        navController.navigate(PersonEventRoute(route.personId, eventId))
                    },
                )
            }
        }
        composable<ColorSchemeRoute> {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
            ) {
                ColorSchemeScreen(
                    onBack = { navController.popBackStack() },
                    viewModel = settingsViewModel,
                )
            }
        }
        composable<TrashRoute> {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
            ) {
                TrashScreen(
                    onBack = { navController.popBackStack() },
                )
            }
        }
        composable<PersonEventRoute> { entry ->
            val route = entry.toRoute<PersonEventRoute>()
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
            ) {
                EventEditorScreen(
                    personId = route.personId,
                    eventId = route.eventId,
                    onBack = { navController.popBackStack() },
                )
            }
        }
        composable<AddEventRoute> { entry ->
            val route = entry.toRoute<AddEventRoute>()
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
            ) {
                AddEventScreen(
                    personId = route.personId,
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}

private fun androidx.compose.animation.AnimatedContentTransitionScope<*>.detailEnter() =
    fadeIn(tween(DETAIL_ENTER_MILLIS)) + slideInHorizontally(
        animationSpec = tween(DETAIL_ENTER_MILLIS, easing = FastOutSlowInEasing),
    ) { width -> width / 3 }

private fun androidx.compose.animation.AnimatedContentTransitionScope<*>.detailExit() =
    fadeOut(tween(DETAIL_EXIT_MILLIS)) + slideOutHorizontally(
        animationSpec = tween(DETAIL_EXIT_MILLIS, easing = FastOutSlowInEasing),
    ) { width -> width / 8 }

private fun androidx.compose.animation.AnimatedContentTransitionScope<*>.detailPredictiveExit() =
    fadeOut(tween(DETAIL_EXIT_MILLIS)) + slideOutHorizontally(
        animationSpec = tween(DETAIL_EXIT_MILLIS, easing = FastOutSlowInEasing),
    ) { width -> width / 3 }
