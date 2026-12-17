package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.AuthScreen
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOut
import com.example.data.model.StreamSource
import com.example.data.remote.AddonApiClient
import com.example.data.repository.LocalGuestDataSource
import com.example.data.repository.NarhRepository
import com.example.data.repository.PreferencesRepository
import com.example.ui.screens.AddonsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.MediaDetailScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.ProfilesScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.theme.NarhTheme
import com.example.ui.viewmodel.NarhViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

const val ROUTE_HOME = "home"
const val ROUTE_SEARCH = "search"
const val ROUTE_LIBRARY = "library"
const val ROUTE_ADDONS = "addons"
const val ROUTE_PROFILES = "profiles"

private data class NarhDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NarhDestinations = listOf(
    NarhDestination(ROUTE_HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
    NarhDestination(ROUTE_SEARCH, R.string.nav_search, Icons.Rounded.Search, Icons.Outlined.Search),
    NarhDestination(ROUTE_LIBRARY, R.string.nav_library, Icons.Rounded.Bookmarks, Icons.Outlined.Bookmarks),
    NarhDestination(ROUTE_ADDONS, R.string.nav_addons, Icons.Rounded.Extension, Icons.Outlined.Extension),
    NarhDestination(ROUTE_PROFILES, R.string.nav_profiles, Icons.Rounded.Person, Icons.Outlined.Person)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NarhTheme {
                NarhRoot()
            }
        }
    }
}

@Composable
fun NarhRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isGuestMode by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                isGuestMode = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    when {
        user != null -> {
            key(user.uid) {
                NarhAppSession(
                    currentUserId = user.uid,
                    userDisplayName = user.displayName,
                    userEmail = user.email,
                    isGuestMode = false,
                    onExitGuest = { isGuestMode = false },
                    onGoogleSignedInFromGuest = { currentUser = Firebase.auth.currentUser }
                )
            }
        }
        isGuestMode -> {
            key("guest_local") {
                NarhAppSession(
                    currentUserId = "guest_local",
                    userDisplayName = "Guest",
                    userEmail = null,
                    isGuestMode = true,
                    onExitGuest = { isGuestMode = false },
                    onGoogleSignedInFromGuest = {
                        isGuestMode = false
                        currentUser = Firebase.auth.currentUser
                    }
                )
            }
        }
        else -> {
            AuthScreen(
                onAuthSuccess = {
                    isGuestMode = false
                    currentUser = Firebase.auth.currentUser
                },
                onContinueAsGuest = { isGuestMode = true }
            )
        }
    }
}

@Composable
private fun NarhAppSession(
    currentUserId: String,
    userDisplayName: String?,
    userEmail: String?,
    isGuestMode: Boolean,
    onExitGuest: () -> Unit,
    onGoogleSignedInFromGuest: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModelKey = if (isGuestMode) "guest_local" else currentUserId
    val viewModel: NarhViewModel = viewModel(
        key = viewModelKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val dataSource = if (isGuestMode) {
                    LocalGuestDataSource(app.applicationContext)
                } else {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    NarhRepository(db)
                }
                NarhViewModel(
                    repository = dataSource,
                    preferences = PreferencesRepository(app.applicationContext),
                    addonApiClient = AddonApiClient(),
                    currentUserId = currentUserId,
                    userDisplayName = userDisplayName
                )
            }
        }
    )

    val profilesState by viewModel.profilesState.collectAsStateWithLifecycle()
    val activeProfile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val libraryState by viewModel.libraryState.collectAsStateWithLifecycle()
    val progressState by viewModel.progressState.collectAsStateWithLifecycle()
    val addonsState by viewModel.addonsState.collectAsStateWithLifecycle()
    val addonCatalogRows by viewModel.addonCatalogRows.collectAsStateWithLifecycle()
    val isInstallingAddon by viewModel.isInstallingAddon.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchFilter by viewModel.searchFilter.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val isSearching by viewModel.isSearching.collectAsStateWithLifecycle()
    val selectedMedia by viewModel.selectedMedia.collectAsStateWithLifecycle()
    val resolvedStreams by viewModel.resolvedStreams.collectAsStateWithLifecycle()
    val isResolvingMedia by viewModel.isResolvingMedia.collectAsStateWithLifecycle()
    val activePlayback by viewModel.activePlayback.collectAsStateWithLifecycle()
    val autoSkipIntro by viewModel.autoSkipIntro.collectAsStateWithLifecycle()
    val defaultSpeed by viewModel.defaultPlaybackSpeed.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_HOME

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useRail && selectedMedia == null && activePlayback == null) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        NarhDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val label = stringResource(dest.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("nav_${dest.route}")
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
                if (useRail && selectedMedia == null && activePlayback == null) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        NarhDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val label = stringResource(dest.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("rail_${dest.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_HOME
                    ) {
                        composable(ROUTE_HOME) {
                            HomeScreen(
                                activeProfile = activeProfile,
                                libraryState = libraryState,
                                progressState = progressState,
                                addonCatalogRows = addonCatalogRows,
                                onMediaClick = { viewModel.openMediaDetail(it) },
                                onPlayFeatured = { item ->
                                    val stream = item.streams.firstOrNull()
                                    if (stream != null) {
                                        viewModel.startPlayback(item, stream)
                                    } else {
                                        viewModel.openMediaDetail(item)
                                    }
                                },
                                onToggleLibrary = { viewModel.toggleWatchlist(it) },
                                onResumeProgress = { viewModel.resumeFromProgress(it) },
                                onRemoveProgress = { viewModel.removeProgressItem(it) },
                                onPlayDirectUrl = { title, url -> viewModel.playCustomUrl(title, url) },
                                onOpenProfiles = { navigateToTab(ROUTE_PROFILES) }
                            )
                        }

                        composable(ROUTE_SEARCH) {
                            SearchScreen(
                                query = searchQuery,
                                activeFilter = searchFilter,
                                results = searchResults,
                                isSearching = isSearching,
                                onQueryChange = { viewModel.updateSearchQuery(it) },
                                onFilterChange = { viewModel.updateSearchFilter(it) },
                                onMediaClick = { viewModel.openMediaDetail(it) }
                            )
                        }

                        composable(ROUTE_LIBRARY) {
                            LibraryScreen(
                                activeProfile = activeProfile,
                                libraryState = libraryState,
                                progressState = progressState,
                                onOpenLibraryEntry = { entry ->
                                    viewModel.openMediaById(entry.mediaId, fallbackEntry = entry)
                                },
                                onRemoveLibraryEntry = { viewModel.removeLibraryItem(it) },
                                onResumeProgress = { viewModel.resumeFromProgress(it) },
                                onRemoveProgress = { viewModel.removeProgressItem(it) }
                            )
                        }

                        composable(ROUTE_ADDONS) {
                            AddonsScreen(
                                addonsState = addonsState,
                                isInstalling = isInstallingAddon,
                                onInstallAddon = { viewModel.installAddon(it) },
                                onToggleAddon = { addon, enabled -> viewModel.toggleAddon(addon, enabled) },
                                onDeleteAddon = { viewModel.deleteAddon(it) }
                            )
                        }

                        composable(ROUTE_PROFILES) {
                            ProfilesScreen(
                                userEmail = userEmail,
                                isGuestMode = isGuestMode,
                                profilesState = profilesState,
                                activeProfile = activeProfile,
                                autoSkipIntro = autoSkipIntro,
                                defaultSpeed = defaultSpeed,
                                onSelectProfile = { viewModel.selectProfile(it) },
                                onCreateProfile = { name, color, kids, quality ->
                                    viewModel.createProfile(name, color, kids, quality)
                                },
                                onUpdateProfile = { profile, name, color, kids, quality ->
                                    viewModel.updateProfile(profile, name, color, kids, quality)
                                },
                                onDeleteProfile = { viewModel.deleteProfile(it) },
                                onToggleAutoSkip = { viewModel.setAutoSkipIntro(it) },
                                onSelectDefaultSpeed = { viewModel.setDefaultPlaybackSpeed(it) },
                                onSignInWithGoogle = {
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = onGoogleSignedInFromGuest,
                                        onAuthError = { msg ->
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        },
                                        scope = scope
                                    )
                                },
                                onSignOut = {
                                    if (isGuestMode) onExitGuest()
                                    else signOut(credentialManager, scope)
                                }
                            )
                        }
                    }

                    selectedMedia?.let { media ->
                        val libraryIds = (libraryState as? UiState.Success)?.data
                            ?.map { it.mediaId }?.toSet().orEmpty()
                        MediaDetailScreen(
                            media = media,
                            streams = resolvedStreams,
                            isResolving = isResolvingMedia,
                            inLibrary = libraryIds.contains(media.id),
                            onBack = { viewModel.closeMediaDetail() },
                            onToggleLibrary = { viewModel.toggleWatchlist(media) },
                            onPlayStream = { stream: StreamSource, ep ->
                                viewModel.startPlayback(media, stream, ep)
                            }
                        )
                    }

                    activePlayback?.let { playbackReq ->
                        PlayerScreen(
                            request = playbackReq,
                            autoSkipIntro = autoSkipIntro,
                            defaultSpeed = defaultSpeed,
                            onSaveProgress = { pos, dur ->
                                viewModel.savePlaybackProgress(playbackReq, pos, dur)
                            },
                            onClose = { viewModel.closePlayer() }
                        )
                    }
                }
            }
        }
    }
}
