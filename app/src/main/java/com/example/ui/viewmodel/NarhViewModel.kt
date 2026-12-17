package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.catalog.BuiltInCinemaCatalog
import com.example.data.model.CatalogRow
import com.example.data.model.LibraryEntry
import com.example.data.model.MediaAddon
import com.example.data.model.MediaEpisode
import com.example.data.model.MediaItem
import com.example.data.model.PlaybackRequest
import com.example.data.model.StreamSource
import com.example.data.model.UserProfile
import com.example.data.model.WatchProgress
import com.example.data.remote.AddonApiClient
import com.example.data.repository.NarhDataSource
import com.example.data.repository.PreferencesRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class NarhViewModel(
    private val repository: NarhDataSource,
    private val preferences: PreferencesRepository,
    private val addonApiClient: AddonApiClient,
    private val currentUserId: String,
    private val userDisplayName: String?
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    val profilesState: StateFlow<UiState<List<UserProfile>>> = repository.observeProfiles(currentUserId)
        .toUiState("profiles")
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val activeProfile: StateFlow<UserProfile?> = combine(
        profilesState,
        preferences.activeProfileId
    ) { state, savedId ->
        val profiles = (state as? UiState.Success)?.data.orEmpty()
        profiles.firstOrNull { it.id == savedId } ?: profiles.firstOrNull()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = null
    )

    val libraryState: StateFlow<UiState<List<LibraryEntry>>> = activeProfile
        .flatMapLatest { profile ->
            if (profile == null) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeLibrary(currentUserId, profile.id).toUiState("library")
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val progressState: StateFlow<UiState<List<WatchProgress>>> = activeProfile
        .flatMapLatest { profile ->
            if (profile == null) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeWatchProgress(currentUserId, profile.id).toUiState("watch progress")
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val addonsState: StateFlow<UiState<List<MediaAddon>>> = repository.observeAddons(currentUserId)
        .toUiState("add-ons")
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val autoSkipIntro: StateFlow<Boolean> = preferences.autoSkipIntro.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = false
    )

    val defaultPlaybackSpeed: StateFlow<Float> = preferences.defaultPlaybackSpeed.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = 1.0f
    )

    private val _addonCatalogRows = MutableStateFlow<List<CatalogRow>>(emptyList())
    val addonCatalogRows: StateFlow<List<CatalogRow>> = _addonCatalogRows.asStateFlow()

    private val _isInstallingAddon = MutableStateFlow(false)
    val isInstallingAddon: StateFlow<Boolean> = _isInstallingAddon.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchFilter = MutableStateFlow("all")
    val searchFilter: StateFlow<String> = _searchFilter.asStateFlow()

    private val _addonSearchResults = MutableStateFlow<List<MediaItem>>(emptyList())
    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    val searchResults: StateFlow<List<MediaItem>> = combine(
        _searchQuery,
        _searchFilter,
        _addonSearchResults,
        activeProfile
    ) { query, filter, addonItems, profile ->
        val kidsOnly = profile?.kidsMode == true
        val builtIn = BuiltInCinemaCatalog.allItems.filter { !kidsOnly || it.kidsFriendly }
        val q = query.trim().lowercase()
        val combined = (builtIn + addonItems).distinctBy { it.id }
        combined.filter { item ->
            val matchesFilter = filter == "all" || item.mediaType == filter
            val matchesQuery = q.isEmpty() ||
                item.title.lowercase().contains(q) ||
                item.genres.any { it.lowercase().contains(q) } ||
                item.sourceAddon.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = BuiltInCinemaCatalog.allItems
    )

    private val _selectedMedia = MutableStateFlow<MediaItem?>(null)
    val selectedMedia: StateFlow<MediaItem?> = _selectedMedia.asStateFlow()

    private val _resolvedStreams = MutableStateFlow<List<StreamSource>>(emptyList())
    val resolvedStreams: StateFlow<List<StreamSource>> = _resolvedStreams.asStateFlow()

    private val _isResolvingMedia = MutableStateFlow(false)
    val isResolvingMedia: StateFlow<Boolean> = _isResolvingMedia.asStateFlow()

    private val _activePlayback = MutableStateFlow<PlaybackRequest?>(null)
    val activePlayback: StateFlow<PlaybackRequest?> = _activePlayback.asStateFlow()

    init {
        viewModelScope.launch {
            val result = repository.ensureDefaultProfile(currentUserId, userDisplayName)
            result.getOrNull()?.let { defaultId ->
                preferences.setActiveProfileId(defaultId)
            }
        }
        viewModelScope.launch {
            addonsState.collect { state ->
                if (state is UiState.Success) {
                    refreshAddonCatalogs(state.data)
                }
            }
        }
    }

    private fun refreshAddonCatalogs(addons: List<MediaAddon>) {
        val enabledCatalogAddons = addons.filter { it.enabled && it.supportsCatalog }
        if (enabledCatalogAddons.isEmpty()) {
            _addonCatalogRows.value = emptyList()
            return
        }
        viewModelScope.launch {
            val rows = mutableListOf<CatalogRow>()
            for (addon in enabledCatalogAddons.take(3)) {
                val items = addonApiClient.fetchCatalogFromAddon(addon)
                if (items.isNotEmpty()) {
                    rows.add(
                        CatalogRow(
                            id = "addon_${addon.addonId}",
                            title = addon.name,
                            subtitle = "Live Add-on Catalog",
                            items = items
                        )
                    )
                }
            }
            _addonCatalogRows.value = rows
        }
    }

    fun selectProfile(profileId: String) {
        viewModelScope.launch {
            preferences.setActiveProfileId(profileId)
        }
    }

    fun createProfile(
        name: String,
        avatarColor: String,
        kidsMode: Boolean,
        preferredQuality: String
    ) {
        viewModelScope.launch {
            val res = repository.createProfile(
                userId = currentUserId,
                name = name,
                avatarColor = avatarColor,
                avatarIcon = if (kidsMode) "child" else "movie",
                kidsMode = kidsMode,
                preferredQuality = preferredQuality
            )
            res.onSuccess { newId ->
                preferences.setActiveProfileId(newId)
                _events.tryEmit("Profile \"$name\" created")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Unable to create profile")
            }
        }
    }

    fun updateProfile(
        profile: UserProfile,
        name: String,
        avatarColor: String,
        kidsMode: Boolean,
        preferredQuality: String
    ) {
        viewModelScope.launch {
            val res = repository.updateProfile(
                userId = currentUserId,
                profileId = profile.id,
                name = name,
                avatarColor = avatarColor,
                kidsMode = kidsMode,
                preferredQuality = preferredQuality
            )
            res.onSuccess {
                _events.tryEmit("Profile updated")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Unable to update profile")
            }
        }
    }

    fun deleteProfile(profileId: String) {
        viewModelScope.launch {
            val profiles = (profilesState.value as? UiState.Success)?.data.orEmpty()
            if (profiles.size <= 1) {
                _events.tryEmit("Keep at least one active profile")
                return@launch
            }
            repository.deleteProfile(currentUserId, profileId)
                .onSuccess { _events.tryEmit("Profile removed") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to remove profile") }
        }
    }

    fun openMediaDetail(item: MediaItem) {
        _selectedMedia.value = item
        _resolvedStreams.value = item.streams
        if (item.id.contains("::")) {
            _isResolvingMedia.value = true
            viewModelScope.launch {
                val addons = (addonsState.value as? UiState.Success)?.data.orEmpty()
                val (meta, streams) = addonApiClient.fetchAddonMetaAndStreams(addons, item.id)
                if (meta != null) {
                    _selectedMedia.value = meta
                }
                _resolvedStreams.value = streams
                _isResolvingMedia.value = false
            }
        } else {
            _isResolvingMedia.value = false
        }
    }

    fun openMediaById(mediaId: String, fallbackEntry: LibraryEntry? = null, fallbackProgress: WatchProgress? = null) {
        val builtIn = BuiltInCinemaCatalog.findById(mediaId)
        if (builtIn != null) {
            openMediaDetail(builtIn)
            return
        }
        val fromAddonRow = _addonCatalogRows.value.flatMap { it.items }.firstOrNull { it.id == mediaId }
        if (fromAddonRow != null) {
            openMediaDetail(fromAddonRow)
            return
        }
        if (fallbackEntry != null) {
            openMediaDetail(
                MediaItem(
                    id = fallbackEntry.mediaId,
                    title = fallbackEntry.title,
                    tagline = "Saved to Library",
                    overview = "Stream saved in your synced NARH library.",
                    mediaType = fallbackEntry.mediaType,
                    posterUrl = fallbackEntry.posterUrl,
                    backdropUrl = fallbackEntry.backdropUrl,
                    year = fallbackEntry.year,
                    runtime = "",
                    rating = fallbackEntry.rating,
                    genres = listOf(fallbackEntry.mediaType.replaceFirstChar { it.uppercase() }),
                    qualityBadge = "SYNCED",
                    streams = if (fallbackEntry.streamUrl.isNotBlank()) {
                        listOf(
                            StreamSource(
                                id = "saved_stream",
                                title = "Synced Source",
                                url = fallbackEntry.streamUrl,
                                quality = "HD",
                                format = if (fallbackEntry.streamUrl.contains("m3u8")) "HLS" else "MP4",
                                addonName = "NARH Library"
                            )
                        )
                    } else emptyList()
                )
            )
        } else if (fallbackProgress != null) {
            openMediaDetail(
                MediaItem(
                    id = fallbackProgress.mediaId,
                    title = fallbackProgress.title,
                    tagline = "Continue Watching",
                    overview = "Resume playback right where you left off.",
                    mediaType = fallbackProgress.mediaType,
                    posterUrl = fallbackProgress.posterUrl,
                    backdropUrl = fallbackProgress.backdropUrl,
                    year = "",
                    runtime = "",
                    rating = "",
                    genres = emptyList(),
                    qualityBadge = "RESUME",
                    streams = if (fallbackProgress.streamUrl.isNotBlank()) {
                        listOf(
                            StreamSource(
                                id = "resume_stream",
                                title = "Resume Source",
                                url = fallbackProgress.streamUrl,
                                quality = "HD",
                                format = if (fallbackProgress.streamUrl.contains("m3u8")) "HLS" else "MP4",
                                addonName = "Continue Watching"
                            )
                        )
                    } else emptyList()
                )
            )
        }
    }

    fun closeMediaDetail() {
        _selectedMedia.value = null
        _resolvedStreams.value = emptyList()
    }

    fun toggleWatchlist(item: MediaItem) {
        val profile = activeProfile.value ?: return
        val existingList = (libraryState.value as? UiState.Success)?.data.orEmpty()
        val existing = existingList.firstOrNull { it.mediaId == item.id }
        viewModelScope.launch {
            if (existing != null) {
                repository.removeLibraryEntry(currentUserId, existing.id)
                    .onSuccess { _events.tryEmit("Removed from My List") }
                    .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to update list") }
            } else {
                repository.upsertLibraryEntry(currentUserId, profile.id, item, status = "watchlist")
                    .onSuccess { _events.tryEmit("Added to My List") }
                    .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to add to list") }
            }
        }
    }

    fun removeLibraryItem(docId: String) {
        viewModelScope.launch {
            repository.removeLibraryEntry(currentUserId, docId)
                .onSuccess { _events.tryEmit("Removed from library") }
        }
    }

    fun removeProgressItem(docId: String) {
        viewModelScope.launch {
            repository.removeWatchProgress(currentUserId, docId)
                .onSuccess { _events.tryEmit("Cleared from Continue Watching") }
        }
    }

    fun startPlayback(
        item: MediaItem,
        stream: StreamSource,
        episode: MediaEpisode? = null,
        resumePositionMs: Long = 0L
    ) {
        val progressList = (progressState.value as? UiState.Success)?.data.orEmpty()
        val savedPos = if (resumePositionMs > 0L) {
            resumePositionMs
        } else {
            val match = progressList.firstOrNull {
                it.mediaId == item.id && (episode == null || it.episodeId == episode.id)
            }
            if (match != null && !match.completed) match.positionMs else 0L
        }

        _activePlayback.value = PlaybackRequest(
            mediaId = item.id,
            title = item.title,
            mediaType = item.mediaType,
            posterUrl = item.posterUrl,
            backdropUrl = item.backdropUrl,
            streamUrl = episode?.streamUrl?.takeIf { it.isNotBlank() } ?: stream.url,
            streamLabel = "${stream.quality} · ${stream.format} · ${stream.addonName}",
            episodeId = episode?.id,
            episodeTitle = episode?.title,
            seasonNumber = episode?.seasonNumber ?: 0,
            episodeNumber = episode?.episodeNumber ?: 0,
            startPositionMs = savedPos,
            introStartMs = episode?.introStartMs ?: item.introStartMs,
            introEndMs = episode?.introEndMs ?: item.introEndMs,
            subtitleUrl = stream.subtitleUrl
        )
    }

    fun playCustomUrl(title: String, streamUrl: String) {
        val cleanUrl = streamUrl.trim()
        if (cleanUrl.isBlank()) {
            _events.tryEmit("Enter a valid stream URL")
            return
        }
        val cleanTitle = title.trim().ifBlank { "Custom Stream" }
        _activePlayback.value = PlaybackRequest(
            mediaId = "custom_${cleanUrl.hashCode()}",
            title = cleanTitle,
            mediaType = "stream",
            posterUrl = "",
            backdropUrl = "",
            streamUrl = cleanUrl,
            streamLabel = if (cleanUrl.contains("m3u8")) "HLS · Direct URL" else "Direct Stream",
            startPositionMs = 0L
        )
    }

    fun resumeFromProgress(progress: WatchProgress) {
        if (progress.streamUrl.isBlank()) {
            openMediaById(progress.mediaId, fallbackProgress = progress)
            return
        }
        _activePlayback.value = PlaybackRequest(
            mediaId = progress.mediaId,
            title = progress.title,
            mediaType = progress.mediaType,
            posterUrl = progress.posterUrl,
            backdropUrl = progress.backdropUrl,
            streamUrl = progress.streamUrl,
            streamLabel = "Resumed",
            episodeId = progress.episodeId,
            episodeTitle = progress.episodeTitle,
            seasonNumber = progress.seasonNumber.toInt(),
            episodeNumber = progress.episodeNumber.toInt(),
            startPositionMs = if (progress.completed) 0L else progress.positionMs
        )
    }

    fun savePlaybackProgress(request: PlaybackRequest, positionMs: Long, durationMs: Long) {
        val profile = activeProfile.value ?: return
        if (durationMs <= 0L && positionMs <= 0L) return
        viewModelScope.launch {
            repository.saveWatchProgress(
                userId = currentUserId,
                profileId = profile.id,
                request = request,
                positionMs = positionMs,
                durationMs = durationMs
            )
        }
    }

    fun closePlayer() {
        _activePlayback.value = null
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        val trimmed = query.trim()
        if (trimmed.length >= 2) {
            val addons = (addonsState.value as? UiState.Success)?.data.orEmpty()
                .filter { it.enabled && it.supportsCatalog }
            if (addons.isNotEmpty()) {
                _isSearching.value = true
                viewModelScope.launch {
                    val fetched = mutableListOf<MediaItem>()
                    for (addon in addons.take(2)) {
                        fetched.addAll(addonApiClient.fetchCatalogFromAddon(addon, searchQuery = trimmed))
                    }
                    _addonSearchResults.value = fetched
                    _isSearching.value = false
                }
            }
        } else {
            _addonSearchResults.value = emptyList()
        }
    }

    fun updateSearchFilter(filter: String) {
        _searchFilter.value = filter
    }

    fun installAddon(manifestUrlInput: String) {
        val normalized = addonApiClient.normalizeManifestUrl(manifestUrlInput)
        _isInstallingAddon.value = true
        viewModelScope.launch {
            val manifestResult = addonApiClient.fetchManifest(normalized)
            manifestResult.onSuccess { manifest ->
                val resourceNames = manifest.resources.orEmpty().map { res ->
                    when (res) {
                        is String -> res
                        is Map<*, *> -> (res["name"] as? String).orEmpty()
                        else -> res.toString()
                    }
                }
                val supportsCatalog = resourceNames.contains("catalog") || !manifest.catalogs.isNullOrEmpty()
                val supportsStream = resourceNames.contains("stream")
                val supportsSubtitles = resourceNames.contains("subtitles")

                repository.saveAddon(
                    userId = currentUserId,
                    addonId = manifest.id.ifBlank { manifest.name.lowercase().replace(" ", "_") },
                    name = manifest.name,
                    manifestUrl = normalized,
                    description = manifest.description ?: "Installed Stremio-protocol add-on",
                    version = manifest.version,
                    supportsCatalog = supportsCatalog,
                    supportsStream = supportsStream,
                    supportsSubtitles = supportsSubtitles,
                    types = manifest.types.orEmpty()
                ).onSuccess {
                    _events.tryEmit("Installed ${manifest.name}")
                }.onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Failed to save add-on")
                }
            }.onFailure { err ->
                _events.tryEmit("Manifest error: ${err.localizedMessage ?: "Invalid URL"}")
            }
            _isInstallingAddon.value = false
        }
    }

    fun toggleAddon(addon: MediaAddon, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleAddon(currentUserId, addon.id, enabled)
        }
    }

    fun deleteAddon(addonId: String) {
        viewModelScope.launch {
            repository.deleteAddon(currentUserId, addonId)
                .onSuccess { _events.tryEmit("Add-on removed") }
        }
    }

    fun setAutoSkipIntro(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setAutoSkipIntro(enabled)
        }
    }

    fun setDefaultPlaybackSpeed(speed: Float) {
        viewModelScope.launch {
            preferences.setDefaultPlaybackSpeed(speed)
        }
    }

    private fun <T> Flow<T>.toUiState(label: String): Flow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load $label"))
            }

    private companion object {
        const val TAG = "NarhViewModel"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
