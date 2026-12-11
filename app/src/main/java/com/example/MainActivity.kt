package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.SavedSessionEntity
import com.example.data.local.SuperPlayDatabase
import com.example.data.repository.PlayerRepository
import com.example.ui.auth.AccountScreen
import com.example.ui.auth.LoginScreen
import com.example.ui.catalog.HomeScreen
import com.example.ui.catalog.MediaCatalogScreen
import com.example.ui.components.SeriesEpisodesSheet
import com.example.ui.player.SuperPlayPlayerScreen
import com.example.ui.theme.SuperObsidian
import com.example.ui.theme.SuperPlayTheme
import com.example.ui.theme.SuperSurface
import com.example.ui.theme.SuperTextSecondary
import com.example.ui.theme.SuperYellow
import com.example.ui.theme.SuperYellowContainer
import com.example.ui.viewmodel.SuperPlayViewModel
import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data object LiveTvRoute

@Serializable
data object MoviesRoute

@Serializable
data object SeriesRoute

@Serializable
data object AccountRoute

private data class PlayerNavItem(
    val route: Any,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(SuperObsidian.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(SuperSurface.toArgb())
        )
        setContent {
            SuperPlayTheme {
                SuperPlayPlayerApp()
            }
        }
    }
}

@Composable
fun SuperPlayPlayerApp() {
    val viewModel: SuperPlayViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = SuperPlayDatabase.getInstance(app)
                val repo = PlayerRepository(db.mediaDao(), db.sessionDao(), db.favoriteDao())
                SuperPlayViewModel(repo)
            }
        }
    )

    val activeSession by viewModel.activeSession.collectAsStateWithLifecycle()
    val savedSessions by viewModel.savedSessions.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()

    val session = activeSession
    if (session == null) {
        LoginScreen(
            savedSessions = savedSessions,
            isLoading = isLoading,
            errorMessage = authError,
            onLoginXuiOne = viewModel::loginXuiOne,
            onLoginM3uUrl = viewModel::loginM3uUrl,
            onLoginInlineM3u = viewModel::loginInlineM3u,
            onSelectSavedSession = viewModel::activateSavedSession,
            onDeleteSavedSession = viewModel::deleteSavedSession,
            onClearError = viewModel::clearAuthError
        )
    } else {
        SuperPlayPlayerShell(session = session, viewModel = viewModel)
    }
}

@Composable
private fun SuperPlayPlayerShell(
    session: SavedSessionEntity,
    viewModel: SuperPlayViewModel
) {
    val allMedia by viewModel.allMediaUnfiltered.collectAsStateWithLifecycle()
    val filteredCatalog by viewModel.catalogItems.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val activePlaybackItem by viewModel.activePlaybackItem.collectAsStateWithLifecycle()
    val selectedSeries by viewModel.selectedSeriesForEpisodes.collectAsStateWithLifecycle()
    val seriesEpisodesState by viewModel.seriesEpisodes.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val navItems = remember {
        listOf(
            PlayerNavItem(HomeRoute, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
            PlayerNavItem(LiveTvRoute, R.string.nav_live_tv, Icons.Rounded.LiveTv, Icons.Outlined.LiveTv, "nav_live"),
            PlayerNavItem(MoviesRoute, R.string.nav_movies, Icons.Rounded.Movie, Icons.Outlined.Movie, "nav_movies"),
            PlayerNavItem(SeriesRoute, R.string.nav_series, Icons.Rounded.Tv, Icons.Outlined.Tv, "nav_series"),
            PlayerNavItem(AccountRoute, R.string.nav_account, Icons.Rounded.AccountCircle, Icons.Outlined.AccountCircle, "nav_account")
        )
    }

    fun navigateTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = false
            }
            launchSingleTop = true
        }
    }

    val favIds = remember(favorites) { favorites.map { it.streamId }.toSet() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SuperObsidian)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = SuperObsidian,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = SuperSurface,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            navItems.forEach { item ->
                                val selected = when (item.route) {
                                    is HomeRoute -> currentDestination?.hasRoute<HomeRoute>() == true
                                    is LiveTvRoute -> currentDestination?.hasRoute<LiveTvRoute>() == true
                                    is MoviesRoute -> currentDestination?.hasRoute<MoviesRoute>() == true
                                    is SeriesRoute -> currentDestination?.hasRoute<SeriesRoute>() == true
                                    is AccountRoute -> currentDestination?.hasRoute<AccountRoute>() == true
                                    else -> false
                                }
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(item.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(item.labelRes), maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Color(0xFF171300),
                                        selectedTextColor = SuperYellow,
                                        indicatorColor = SuperYellow,
                                        unselectedIconColor = SuperTextSecondary,
                                        unselectedTextColor = SuperTextSecondary
                                    ),
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = SuperSurface,
                            modifier = Modifier.fillMaxHeight(),
                            header = {
                                Spacer(modifier = Modifier.height(12.dp))
                                Surface(
                                    color = SuperYellowContainer,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = "SuperPlay",
                                            tint = SuperYellow
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "SUPER",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SuperYellow,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        ) {
                            navItems.forEach { item ->
                                val selected = when (item.route) {
                                    is HomeRoute -> currentDestination?.hasRoute<HomeRoute>() == true
                                    is LiveTvRoute -> currentDestination?.hasRoute<LiveTvRoute>() == true
                                    is MoviesRoute -> currentDestination?.hasRoute<MoviesRoute>() == true
                                    is SeriesRoute -> currentDestination?.hasRoute<SeriesRoute>() == true
                                    is AccountRoute -> currentDestination?.hasRoute<AccountRoute>() == true
                                    else -> false
                                }
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(item.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(item.labelRes), maxLines = 1) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = Color(0xFF171300),
                                        selectedTextColor = SuperYellow,
                                        indicatorColor = SuperYellow,
                                        unselectedIconColor = SuperTextSecondary,
                                        unselectedTextColor = SuperTextSecondary
                                    ),
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        NavHost(
                            navController = navController,
                            startDestination = HomeRoute
                        ) {
                            composable<HomeRoute> {
                                HomeScreen(
                                    session = session,
                                    allMedia = allMedia,
                                    favorites = favorites,
                                    onPlayMedia = viewModel::startPlayback,
                                    onOpenSeries = viewModel::openSeriesEpisodes,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onNavigateToLive = { navigateTopLevel(LiveTvRoute) },
                                    onNavigateToMovies = { navigateTopLevel(MoviesRoute) },
                                    onNavigateToSeries = { navigateTopLevel(SeriesRoute) },
                                    onNavigateToAccount = { navigateTopLevel(AccountRoute) },
                                    onRefreshCatalog = viewModel::refreshCatalog
                                )
                            }

                            composable<LiveTvRoute> {
                                MediaCatalogScreen(
                                    mediaType = "live",
                                    title = "TV ao Vivo",
                                    allFilteredItems = filteredCatalog,
                                    favorites = favorites,
                                    searchQuery = searchQuery,
                                    selectedCategory = selectedCategory,
                                    onSearchQueryChange = viewModel::updateSearchQuery,
                                    onSelectCategory = viewModel::selectCategory,
                                    onItemClick = viewModel::startPlayback,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onRefresh = viewModel::refreshCatalog,
                                    onSwitchAccount = { navigateTopLevel(AccountRoute) }
                                )
                            }

                            composable<MoviesRoute> {
                                MediaCatalogScreen(
                                    mediaType = "movie",
                                    title = "Filmes",
                                    allFilteredItems = filteredCatalog,
                                    favorites = favorites,
                                    searchQuery = searchQuery,
                                    selectedCategory = selectedCategory,
                                    onSearchQueryChange = viewModel::updateSearchQuery,
                                    onSelectCategory = viewModel::selectCategory,
                                    onItemClick = viewModel::startPlayback,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onRefresh = viewModel::refreshCatalog,
                                    onSwitchAccount = { navigateTopLevel(AccountRoute) }
                                )
                            }

                            composable<SeriesRoute> {
                                MediaCatalogScreen(
                                    mediaType = "series",
                                    title = "Séries",
                                    allFilteredItems = filteredCatalog,
                                    favorites = favorites,
                                    searchQuery = searchQuery,
                                    selectedCategory = selectedCategory,
                                    onSearchQueryChange = viewModel::updateSearchQuery,
                                    onSelectCategory = viewModel::selectCategory,
                                    onItemClick = viewModel::openSeriesEpisodes,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onRefresh = viewModel::refreshCatalog,
                                    onSwitchAccount = { navigateTopLevel(AccountRoute) }
                                )
                            }

                            composable<AccountRoute> {
                                AccountScreen(
                                    session = session,
                                    liveCount = allMedia.count { it.mediaType == "live" },
                                    movieCount = allMedia.count { it.mediaType == "movie" },
                                    seriesCount = allMedia.count { it.mediaType == "series" },
                                    isLoading = isLoading,
                                    onRefreshCatalog = viewModel::refreshCatalog,
                                    onLogout = viewModel::logout
                                )
                            }
                        }
                    }
                }
            }
        }

        val series = selectedSeries
        if (series != null) {
            SeriesEpisodesSheet(
                seriesItem = series,
                episodesState = seriesEpisodesState,
                onDismiss = viewModel::closeSeriesEpisodes,
                onPlayEpisode = { episode ->
                    viewModel.closeSeriesEpisodes()
                    viewModel.startPlayback(episode)
                }
            )
        }

        val playing = activePlaybackItem
        if (playing != null) {
            SuperPlayPlayerScreen(
                item = playing,
                isFavorite = playing.streamId in favIds,
                onToggleFavorite = { viewModel.toggleFavorite(playing, playing.streamId in favIds) },
                onClose = viewModel::stopPlayback
            )
        }
    }
}
