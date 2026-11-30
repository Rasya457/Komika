package com.example.ui.navigation

import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.firebase.UserLibraryRepository
import com.example.data.firebase.onGoogleSignInClicked
import com.example.data.firebase.signOut
import com.example.data.local.LocalMangaDatabase
import com.example.data.repository.MangaRepository
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.MangaDetailScreen
import com.example.ui.screens.ReaderScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.viewmodel.HomeViewModel
import com.example.ui.viewmodel.LibraryViewModel
import com.example.ui.viewmodel.MangaDetailViewModel
import com.example.ui.viewmodel.ReaderViewModel
import com.example.ui.viewmodel.SearchViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_HOME = "home"
const val ROUTE_SEARCH = "search"
const val ROUTE_LIBRARY = "library"
const val ROUTE_DETAIL = "detail/{mangaId}"
const val ROUTE_READER = "reader/{mangaId}/{chapterId}"

private data class TopDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

private val TopDestinations = listOf(
    TopDestination(ROUTE_HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    TopDestination(ROUTE_SEARCH, R.string.nav_search, Icons.Rounded.Search, Icons.Outlined.Search, "nav_search"),
    TopDestination(ROUTE_LIBRARY, R.string.nav_library, Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder, "nav_library")
)

@Composable
fun KomikNusaApp(
    darkTheme: Boolean,
    onToggleTheme: () -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val sessionKey = currentUser?.uid ?: "guest"
    key(sessionKey) {
        KomikNusaMainShell(
            user = currentUser,
            sessionKey = sessionKey,
            darkTheme = darkTheme,
            onToggleTheme = onToggleTheme
        )
    }
}

@Composable
private fun KomikNusaMainShell(
    user: FirebaseUser?,
    sessionKey: String,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val navController = rememberNavController()
    val mangaRepository = remember { MangaRepository() }

    val homeViewModel: HomeViewModel = viewModel(
        key = "home_$sessionKey",
        factory = viewModelFactory {
            initializer { HomeViewModel(mangaRepository) }
        }
    )

    val searchViewModel: SearchViewModel = viewModel(
        key = "search_$sessionKey",
        factory = viewModelFactory {
            initializer { SearchViewModel(mangaRepository) }
        }
    )

    val libraryViewModel: LibraryViewModel = viewModel(
        key = "library_$sessionKey",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val localDao = LocalMangaDatabase.getInstance(app).localMangaDao()
                LibraryViewModel(UserLibraryRepository(db, localDao), user?.uid)
            }
        }
    )

    val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val searchState by searchViewModel.uiState.collectAsStateWithLifecycle()
    val libraryState by libraryViewModel.libraryState.collectAsStateWithLifecycle()
    val historyState by libraryViewModel.historyState.collectAsStateWithLifecycle()
    val libraryStatusFilter by libraryViewModel.selectedStatusFilter.collectAsStateWithLifecycle()

    val libraryIds = remember(libraryState) {
        (libraryState as? UiState.Success)?.data?.map { it.mangaId }?.toSet().orEmpty()
    }
    val historyList = remember(historyState) {
        (historyState as? UiState.Success)?.data.orEmpty()
    }
    val historyByMangaId = remember(historyList) {
        historyList.associateBy { it.mangaId }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showTopLevelNav = currentRoute in TopDestinations.map { it.route }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun navigateToDetail(mangaId: String) {
        navController.navigate("detail/${Uri.encode(mangaId)}")
    }

    fun navigateToReader(mangaId: String, chapterId: String) {
        navController.navigate("reader/${Uri.encode(mangaId)}/${Uri.encode(chapterId)}")
    }

    fun navigateToSearchWithGenre(genreId: String) {
        searchViewModel.applyGenreShortcut(genreId)
        navigateTopLevel(ROUTE_SEARCH)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showTopLevelNav && !useNavigationRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        TopDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.tag)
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
                if (showTopLevelNav && useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.statusBarsPadding()
                    ) {
                        TopDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.tag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_HOME,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(ROUTE_HOME) {
                            HomeScreen(
                                homeState = homeState,
                                readingHistory = historyList,
                                libraryIds = libraryIds,
                                onRetry = homeViewModel::loadHomeFeed,
                                onOpenManga = ::navigateToDetail,
                                onContinueReading = ::navigateToReader,
                                onOpenSearch = { navigateTopLevel(ROUTE_SEARCH) },
                                onSelectGenreShortcut = ::navigateToSearchWithGenre,
                                modifier = Modifier.statusBarsPadding()
                            )
                        }

                        composable(ROUTE_SEARCH) {
                            SearchScreen(
                                uiState = searchState,
                                libraryIds = libraryIds,
                                onQueryChanged = searchViewModel::onQueryChanged,
                                onSearchSubmitted = searchViewModel::onSearchSubmitted,
                                onRecentQuerySelected = searchViewModel::onRecentQuerySelected,
                                onClearQuery = searchViewModel::clearQuery,
                                onStatusSelected = searchViewModel::onStatusSelected,
                                onToggleGenre = searchViewModel::toggleGenre,
                                onApplyFilterSheet = searchViewModel::applyFilterSheet,
                                onSortSelected = searchViewModel::onSortSelected,
                                onGenreMatchModeChanged = searchViewModel::onGenreMatchModeChanged,
                                onToggleViewMode = searchViewModel::toggleViewMode,
                                onResetFilters = searchViewModel::resetFilters,
                                onRetry = searchViewModel::retry,
                                onLoadMore = searchViewModel::loadNextPage,
                                onOpenManga = ::navigateToDetail,
                                modifier = Modifier.statusBarsPadding()
                            )
                        }

                        composable(ROUTE_LIBRARY) {
                            LibraryScreen(
                                isSignedIn = user != null,
                                userName = user?.displayName.orEmpty(),
                                userEmail = user?.email.orEmpty(),
                                userPhotoUrl = user?.photoUrl?.toString(),
                                darkTheme = darkTheme,
                                libraryState = libraryState,
                                historyState = historyState,
                                selectedStatusFilter = libraryStatusFilter,
                                onStatusFilterSelected = libraryViewModel::setStatusFilter,
                                onToggleTheme = onToggleTheme,
                                onSignInClick = {
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {
                                            Toast.makeText(
                                                context,
                                                "Berhasil masuk dengan akun Google",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                        onAuthError = { msg ->
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        },
                                        scope = scope
                                    )
                                },
                                onSignOut = {
                                    signOut(credentialManager = credentialManager, scope = scope)
                                },
                                onOpenManga = ::navigateToDetail,
                                onContinueReading = ::navigateToReader,
                                onRemoveHistory = libraryViewModel::removeHistory,
                                onExploreManga = { navigateTopLevel(ROUTE_SEARCH) },
                                modifier = Modifier.statusBarsPadding()
                            )
                        }

                        composable(
                            route = ROUTE_DETAIL,
                            arguments = listOf(navArgument("mangaId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val mangaId = backStackEntry.arguments?.getString("mangaId").orEmpty()
                            val detailViewModel: MangaDetailViewModel = viewModel(
                                key = "detail_${sessionKey}_$mangaId",
                                factory = viewModelFactory {
                                    initializer {
                                        val app = checkNotNull(this[APPLICATION_KEY])
                                        val dbId = app.getString(R.string.firestore_database_id)
                                        val db = FirebaseFirestore.getInstance(dbId)
                                        val localDao = LocalMangaDatabase.getInstance(app).localMangaDao()
                                        MangaDetailViewModel(
                                            mangaId = mangaId,
                                            mangaRepository = mangaRepository,
                                            userLibraryRepository = UserLibraryRepository(db, localDao)
                                        )
                                    }
                                }
                            )
                            val detailState by detailViewModel.uiState.collectAsStateWithLifecycle()
                            val isSavingBookmark by detailViewModel.isSavingBookmark.collectAsStateWithLifecycle()
                            val bookmarkMessage by detailViewModel.bookmarkMessage.collectAsStateWithLifecycle()
                            val inLibrary = mangaId in libraryIds

                            MangaDetailScreen(
                                detailState = detailState,
                                inLibrary = inLibrary,
                                isSavingBookmark = isSavingBookmark,
                                bookmarkMessage = bookmarkMessage,
                                readingHistory = historyByMangaId[mangaId],
                                onConsumeMessage = detailViewModel::consumeMessage,
                                onBack = { navController.popBackStack() },
                                onRetry = detailViewModel::loadDetail,
                                onToggleLibrary = { manga -> detailViewModel.toggleLibrary(manga, inLibrary) },
                                onToggleChapterSort = detailViewModel::toggleChapterOrder,
                                onOpenChapter = { chapterId -> navigateToReader(mangaId, chapterId) },
                                onSelectGenre = ::navigateToSearchWithGenre,
                                resolveStartChapter = detailViewModel::resolveStartChapter
                            )
                        }

                        composable(
                            route = ROUTE_READER,
                            arguments = listOf(
                                navArgument("mangaId") { type = NavType.StringType },
                                navArgument("chapterId") { type = NavType.StringType }
                            )
                        ) { backStackEntry ->
                            val mangaId = backStackEntry.arguments?.getString("mangaId").orEmpty()
                            val chapterId = backStackEntry.arguments?.getString("chapterId").orEmpty()
                            val readerViewModel: ReaderViewModel = viewModel(
                                key = "reader_${sessionKey}_${mangaId}_$chapterId",
                                factory = viewModelFactory {
                                    initializer {
                                        val app = checkNotNull(this[APPLICATION_KEY])
                                        val dbId = app.getString(R.string.firestore_database_id)
                                        val db = FirebaseFirestore.getInstance(dbId)
                                        val localDao = LocalMangaDatabase.getInstance(app).localMangaDao()
                                        ReaderViewModel(
                                            mangaId = mangaId,
                                            initialChapterId = chapterId,
                                            mangaRepository = mangaRepository,
                                            userLibraryRepository = UserLibraryRepository(db, localDao)
                                        )
                                    }
                                }
                            )
                            val readerState by readerViewModel.uiState.collectAsStateWithLifecycle()

                            ReaderScreen(
                                uiState = readerState,
                                onBack = { navController.popBackStack() },
                                onPageChanged = readerViewModel::onPageChanged,
                                onSelectReaderMode = readerViewModel::setReaderMode,
                                onToggleQuickMode = readerViewModel::toggleQuickReaderMode,
                                onSelectBackdrop = readerViewModel::setBackdrop,
                                onZoomScaleChanged = readerViewModel::setZoomScale,
                                onZoomIn = readerViewModel::zoomIn,
                                onZoomOut = readerViewModel::zoomOut,
                                onResetZoom = readerViewModel::resetZoom,
                                onToggleDataSaver = readerViewModel::setDataSaverEnabled,
                                onOpenChapterByIndex = readerViewModel::openChapterByIndex,
                                onRetry = readerViewModel::retryCurrentChapter
                            )
                        }
                    }
                }
            }
        }
    }
}
