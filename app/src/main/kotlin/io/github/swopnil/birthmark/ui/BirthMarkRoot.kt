package io.github.swopnil.birthmark.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.github.swopnil.birthmark.core.data.PersonRepository
import io.github.swopnil.birthmark.core.data.UndoDeleteItem
import io.github.swopnil.birthmark.core.data.UndoDeleteStore
import io.github.swopnil.birthmark.feature.calendar.CalendarScreen
import io.github.swopnil.birthmark.feature.people.PeopleScreen
import io.github.swopnil.birthmark.feature.settings.SettingsScreen
import io.github.swopnil.birthmark.feature.settings.SettingsViewModel
import io.github.swopnil.birthmark.feature.today.TodayScreen
import io.github.swopnil.birthmark.feature.update.UpdateDialog
import io.github.swopnil.birthmark.feature.update.UpdateViewModel
import io.github.swopnil.birthmark.ui.components.BirthMarkNavigationBar
import io.github.swopnil.birthmark.ui.components.BirthMarkSnackbarHost
import io.github.swopnil.birthmark.ui.components.LocalBirthMarkSnackbarHostState
import io.github.swopnil.birthmark.ui.navigation.AddEventRoute
import io.github.swopnil.birthmark.ui.navigation.BirthMarkOverlayNavHost
import io.github.swopnil.birthmark.ui.navigation.ColorSchemeRoute
import io.github.swopnil.birthmark.ui.navigation.HomeRoute
import io.github.swopnil.birthmark.ui.navigation.PersonDetailRoute
import io.github.swopnil.birthmark.ui.navigation.TopLevelDestination
import io.github.swopnil.birthmark.ui.navigation.TrashRoute
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BirthMarkRoot(
    openPersonId: Long? = null,
    onOpenPersonHandled: () -> Unit = {},
) {
    val navController = rememberNavController()
    val settingsViewModel: SettingsViewModel = koinViewModel()
    val updateViewModel: UpdateViewModel = koinViewModel()
    val updateState by updateViewModel.uiState.collectAsStateWithLifecycle()
    val motionScheme = MaterialTheme.motionScheme
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showNavigationBar = currentDestination?.hasRoute(HomeRoute::class) != false

    LaunchedEffect(openPersonId) {
        if (openPersonId != null) {
            navController.navigate(PersonDetailRoute(openPersonId)) {
                launchSingleTop = true
            }
            onOpenPersonHandled()
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        updateViewModel.refreshInstallPermission()
    }

    val pagerState = rememberPagerState(
        initialPage = TopLevelDestination.Today.ordinal,
        pageCount = { TopLevelDestination.entries.size },
    )
    val selectedDestination by remember(pagerState) {
        derivedStateOf {
            TopLevelDestination.entries[
                pagerState.targetPage.coerceIn(TopLevelDestination.entries.indices)
            ]
        }
    }
    val showAddButton = showNavigationBar && selectedDestination != TopLevelDestination.Settings
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val undoDeleteStore: UndoDeleteStore = koinInject()
    val personRepository: PersonRepository = koinInject()
    val fabVisible = remember { mutableStateOf(true) }
    val density = LocalDensity.current
    val fabScrollThreshold = remember(density) { with(density) { 16.dp.toPx() } }
    val fabScrollConnection = remember(fabScrollThreshold) {
        object : NestedScrollConnection {
            private var accumulated = 0f
            private var lastDirection = 0

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (source != NestedScrollSource.UserInput || consumed.y == 0f) {
                    return Offset.Zero
                }
                val direction = if (consumed.y > 0f) 1 else -1
                if (direction != lastDirection) {
                    accumulated = 0f
                    lastDirection = direction
                }
                accumulated += consumed.y
                when {
                    accumulated > fabScrollThreshold -> {
                        fabVisible.value = true
                        accumulated = 0f
                    }

                    accumulated < -fabScrollThreshold -> {
                        fabVisible.value = false
                        accumulated = 0f
                    }
                }
                return Offset.Zero
            }
        }
    }

    LaunchedEffect(selectedDestination) {
        fabVisible.value = true
    }
    LaunchedEffect(showNavigationBar) {
        if (showNavigationBar) fabVisible.value = true
    }

    LaunchedEffect(undoDeleteStore, personRepository, snackbarHostState) {
        undoDeleteStore.items.collect { item ->
            val result = snackbarHostState.showSnackbar(
                message = item.message,
                actionLabel = "Undo",
                withDismissAction = true,
                duration = SnackbarDuration.Long,
            )
            if (result == SnackbarResult.ActionPerformed) {
                when (item) {
                    is UndoDeleteItem.DeletedPerson -> personRepository.restore(item.person.id)

                    is UndoDeleteItem.DeletedEvent -> {
                        val person = personRepository.getPerson(item.personId)
                        if (person != null && person.events.none { it.id == item.event.id }) {
                            personRepository.update(
                                person.copy(events = person.events + item.event),
                            )
                        }
                    }
                }
            }
        }
    }

    CompositionLocalProvider(LocalBirthMarkSnackbarHostState provides snackbarHostState) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(fabScrollConnection)
                .background(MaterialTheme.colorScheme.background),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 1,
                userScrollEnabled = showNavigationBar,
                key = { page -> TopLevelDestination.entries[page] },
            ) { page ->
                when (TopLevelDestination.entries[page]) {
                    TopLevelDestination.Today -> TodayScreen(
                        onAddEvent = { navController.navigate(AddEventRoute()) },
                        onSeeAll = {
                            scope.launch {
                                pagerState.animateScrollToPage(
                                    page = TopLevelDestination.People.ordinal,
                                    animationSpec = motionScheme.defaultSpatialSpec(),
                                )
                            }
                        },
                        onPersonClick = { personId ->
                            navController.navigate(PersonDetailRoute(personId))
                        },
                    )

                    TopLevelDestination.Calendar -> CalendarScreen()
                    TopLevelDestination.People -> PeopleScreen(
                        onAddEvent = { navController.navigate(AddEventRoute()) },
                        onPersonClick = { personId ->
                            navController.navigate(PersonDetailRoute(personId))
                        },
                    )

                    TopLevelDestination.Settings -> SettingsScreen(
                        onOpenColorScheme = { navController.navigate(ColorSchemeRoute) },
                        onOpenTrash = { navController.navigate(TrashRoute) },
                        viewModel = settingsViewModel,
                        updateViewModel = updateViewModel,
                    )
                }
            }

            AnimatedVisibility(
                visible = showNavigationBar,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = fadeIn(motionScheme.fastEffectsSpec()),
                exit = fadeOut(motionScheme.fastEffectsSpec()),
            ) {
                BirthMarkNavigationBar(
                    selectedDestination = selectedDestination,
                    onNavigate = { destination ->
                        if (pagerState.targetPage != destination.ordinal) {
                            scope.launch {
                                pagerState.animateScrollToPage(
                                    page = destination.ordinal,
                                    animationSpec = motionScheme.defaultSpatialSpec(),
                                )
                            }
                        }
                    },
                )
            }

            BirthMarkAddFab(
                visible = showAddButton,
                fabVisible = fabVisible,
                modifier = Modifier.align(Alignment.BottomEnd),
                onClick = { navController.navigate(AddEventRoute()) },
            )

            BirthMarkOverlayNavHost(
                navController = navController,
                settingsViewModel = settingsViewModel,
                modifier = Modifier.fillMaxSize(),
            )

            UpdateDialog(
                state = updateState,
                onDismiss = updateViewModel::dismiss,
                onCheckAgain = { updateViewModel.checkForUpdates(manual = true) },
                onDownload = updateViewModel::downloadUpdate,
                onInstall = updateViewModel::installDownloaded,
            )

            BirthMarkSnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = if (showAddButton) 148.dp else 96.dp,
                    ),
            )
        }
    }
}

@Composable
private fun BirthMarkAddFab(
    visible: Boolean,
    fabVisible: State<Boolean>,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible && fabVisible.value,
        modifier = modifier,
        enter = fadeIn(tween(160)) + scaleIn(
            animationSpec = tween(180),
            initialScale = 0.92f,
        ),
        exit = fadeOut(tween(120)) + scaleOut(
            animationSpec = tween(140),
            targetScale = 0.92f,
        ),
    ) {
        Box(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = 80.dp),
        ) {
            FloatingActionButton(
                onClick = onClick,
                shape = RoundedCornerShape(18.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add person")
            }
        }
    }
}