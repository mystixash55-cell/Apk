package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.LibraryEntry
import com.example.data.model.MediaAddon
import com.example.data.model.MediaItem
import com.example.data.model.PlaybackRequest
import com.example.data.model.UserProfile
import com.example.data.model.WatchProgress
import com.google.firebase.Timestamp
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.guestDataStore: DataStore<Preferences> by preferencesDataStore(name = "narh_guest_store")

@JsonClass(generateAdapter = true)
data class GuestStoreSnapshot(
    val profiles: List<GuestProfileDto> = emptyList(),
    val library: List<GuestLibraryDto> = emptyList(),
    val progress: List<GuestProgressDto> = emptyList(),
    val addons: List<GuestAddonDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class GuestProfileDto(
    val id: String,
    val name: String,
    val avatarColor: String,
    val avatarIcon: String,
    val kidsMode: Boolean,
    val preferredQuality: String,
    val createdAtSec: Long,
    val updatedAtSec: Long
)

@JsonClass(generateAdapter = true)
data class GuestLibraryDto(
    val id: String,
    val profileId: String,
    val mediaId: String,
    val title: String,
    val mediaType: String,
    val posterUrl: String,
    val backdropUrl: String,
    val year: String,
    val rating: String,
    val streamUrl: String,
    val status: String,
    val createdAtSec: Long,
    val updatedAtSec: Long
)

@JsonClass(generateAdapter = true)
data class GuestProgressDto(
    val id: String,
    val profileId: String,
    val mediaId: String,
    val title: String,
    val mediaType: String,
    val posterUrl: String,
    val backdropUrl: String,
    val streamUrl: String,
    val episodeId: String? = null,
    val episodeTitle: String? = null,
    val seasonNumber: Long,
    val episodeNumber: Long,
    val positionMs: Long,
    val durationMs: Long,
    val completed: Boolean,
    val createdAtSec: Long,
    val updatedAtSec: Long
)

@JsonClass(generateAdapter = true)
data class GuestAddonDto(
    val id: String,
    val addonId: String,
    val name: String,
    val manifestUrl: String,
    val description: String,
    val version: String,
    val enabled: Boolean,
    val supportsCatalog: Boolean,
    val supportsStream: Boolean,
    val supportsSubtitles: Boolean,
    val types: List<String>,
    val createdAtSec: Long,
    val updatedAtSec: Long
)

class LocalGuestDataSource(private val context: Context) : NarhDataSource {
    private val snapshotKey = stringPreferencesKey("guest_snapshot_json")
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val adapter = moshi.adapter(GuestStoreSnapshot::class.java)

    private fun nowSec(): Long = System.currentTimeMillis() / 1000L

    private fun readSnapshot(prefs: Preferences): GuestStoreSnapshot {
        val raw = prefs[snapshotKey] ?: return GuestStoreSnapshot()
        return runCatching { adapter.fromJson(raw) }.getOrNull() ?: GuestStoreSnapshot()
    }

    private suspend fun updateSnapshot(transform: (GuestStoreSnapshot) -> GuestStoreSnapshot) {
        context.guestDataStore.edit { prefs ->
            val current = readSnapshot(prefs)
            val updated = transform(current)
            prefs[snapshotKey] = adapter.toJson(updated)
        }
    }

    private fun sanitizeDocId(raw: String): String {
        return raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .trim('_')
            .ifBlank { UUID.randomUUID().toString().replace("-", "_") }
            .take(120)
    }

    override fun observeProfiles(userId: String): Flow<List<UserProfile>> =
        context.guestDataStore.data.map { prefs ->
            readSnapshot(prefs).profiles
                .sortedBy { it.createdAtSec }
                .map { dto ->
                    UserProfile(
                        id = dto.id,
                        userId = userId,
                        name = dto.name,
                        avatarColor = dto.avatarColor,
                        avatarIcon = dto.avatarIcon,
                        kidsMode = dto.kidsMode,
                        preferredQuality = dto.preferredQuality,
                        createdAt = Timestamp(dto.createdAtSec, 0),
                        updatedAt = Timestamp(dto.updatedAtSec, 0)
                    )
                }
        }

    override fun observeLibrary(userId: String, profileId: String): Flow<List<LibraryEntry>> =
        context.guestDataStore.data.map { prefs ->
            readSnapshot(prefs).library
                .filter { it.profileId == profileId }
                .sortedByDescending { it.updatedAtSec }
                .map { dto ->
                    LibraryEntry(
                        id = dto.id,
                        userId = userId,
                        profileId = dto.profileId,
                        mediaId = dto.mediaId,
                        title = dto.title,
                        mediaType = dto.mediaType,
                        posterUrl = dto.posterUrl,
                        backdropUrl = dto.backdropUrl,
                        year = dto.year,
                        rating = dto.rating,
                        streamUrl = dto.streamUrl,
                        status = dto.status,
                        createdAt = Timestamp(dto.createdAtSec, 0),
                        updatedAt = Timestamp(dto.updatedAtSec, 0)
                    )
                }
        }

    override fun observeWatchProgress(userId: String, profileId: String): Flow<List<WatchProgress>> =
        context.guestDataStore.data.map { prefs ->
            readSnapshot(prefs).progress
                .filter { it.profileId == profileId }
                .sortedByDescending { it.updatedAtSec }
                .map { dto ->
                    WatchProgress(
                        id = dto.id,
                        userId = userId,
                        profileId = dto.profileId,
                        mediaId = dto.mediaId,
                        title = dto.title,
                        mediaType = dto.mediaType,
                        posterUrl = dto.posterUrl,
                        backdropUrl = dto.backdropUrl,
                        streamUrl = dto.streamUrl,
                        episodeId = dto.episodeId,
                        episodeTitle = dto.episodeTitle,
                        seasonNumber = dto.seasonNumber,
                        episodeNumber = dto.episodeNumber,
                        positionMs = dto.positionMs,
                        durationMs = dto.durationMs,
                        completed = dto.completed,
                        createdAt = Timestamp(dto.createdAtSec, 0),
                        updatedAt = Timestamp(dto.updatedAtSec, 0)
                    )
                }
        }

    override fun observeAddons(userId: String): Flow<List<MediaAddon>> =
        context.guestDataStore.data.map { prefs ->
            readSnapshot(prefs).addons
                .sortedBy { it.name.lowercase() }
                .map { dto ->
                    MediaAddon(
                        id = dto.id,
                        userId = userId,
                        addonId = dto.addonId,
                        name = dto.name,
                        manifestUrl = dto.manifestUrl,
                        description = dto.description,
                        version = dto.version,
                        enabled = dto.enabled,
                        supportsCatalog = dto.supportsCatalog,
                        supportsStream = dto.supportsStream,
                        supportsSubtitles = dto.supportsSubtitles,
                        types = dto.types,
                        createdAt = Timestamp(dto.createdAtSec, 0),
                        updatedAt = Timestamp(dto.updatedAtSec, 0)
                    )
                }
        }

    override suspend fun ensureDefaultProfile(userId: String, displayName: String?): Result<String> {
        val current = readSnapshot(context.guestDataStore.data.first())
        if (current.profiles.isNotEmpty()) {
            return Result.success(current.profiles.first().id)
        }
        val now = nowSec()
        val id = "guest_main"
        val profile = GuestProfileDto(
            id = id,
            name = (displayName?.trim()?.takeIf { it.isNotBlank() } ?: "Guest").take(30),
            avatarColor = "#7C5CFF",
            avatarIcon = "movie",
            kidsMode = false,
            preferredQuality = "1080p",
            createdAtSec = now,
            updatedAtSec = now
        )
        updateSnapshot { snap ->
            if (snap.profiles.isNotEmpty()) snap
            else snap.copy(profiles = listOf(profile))
        }
        return Result.success(id)
    }

    override suspend fun createProfile(
        userId: String,
        name: String,
        avatarColor: String,
        avatarIcon: String,
        kidsMode: Boolean,
        preferredQuality: String
    ): Result<String> {
        val cleanName = name.trim().take(30)
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Profile name is required"))
        val profileId = sanitizeDocId("guest_${System.currentTimeMillis()}_${cleanName.lowercase()}")
        val now = nowSec()
        updateSnapshot { snap ->
            val created = GuestProfileDto(
                id = profileId,
                name = cleanName,
                avatarColor = avatarColor.take(16).ifBlank { "#7C5CFF" },
                avatarIcon = avatarIcon.take(30).ifBlank { "movie" },
                kidsMode = kidsMode,
                preferredQuality = preferredQuality.take(16).ifBlank { "1080p" },
                createdAtSec = now,
                updatedAtSec = now
            )
            snap.copy(profiles = snap.profiles + created)
        }
        return Result.success(profileId)
    }

    override suspend fun updateProfile(
        userId: String,
        profileId: String,
        name: String,
        avatarColor: String,
        kidsMode: Boolean,
        preferredQuality: String
    ): Result<Unit> {
        val cleanName = name.trim().take(30)
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Profile name is required"))
        val now = nowSec()
        updateSnapshot { snap ->
            snap.copy(
                profiles = snap.profiles.map {
                    if (it.id == profileId) {
                        it.copy(
                            name = cleanName,
                            avatarColor = avatarColor.take(16),
                            kidsMode = kidsMode,
                            preferredQuality = preferredQuality.take(16),
                            updatedAtSec = now
                        )
                    } else it
                }
            )
        }
        return Result.success(Unit)
    }

    override suspend fun deleteProfile(userId: String, profileId: String): Result<Unit> {
        updateSnapshot { snap ->
            snap.copy(profiles = snap.profiles.filterNot { it.id == profileId })
        }
        return Result.success(Unit)
    }

    override suspend fun upsertLibraryEntry(
        userId: String,
        profileId: String,
        media: MediaItem,
        status: String
    ): Result<Unit> {
        val docId = sanitizeDocId("${profileId}_${sanitizeDocId(media.id)}")
        val now = nowSec()
        val streamUrl = media.streams.firstOrNull()?.url
            ?: media.episodes.firstOrNull()?.streamUrl
            ?: ""
        updateSnapshot { snap ->
            val existing = snap.library.firstOrNull { it.id == docId }
            val entry = GuestLibraryDto(
                id = docId,
                profileId = profileId,
                mediaId = media.id,
                title = media.title.take(200).ifBlank { "Untitled" },
                mediaType = if (media.mediaType in listOf("movie", "series", "stream")) media.mediaType else "movie",
                posterUrl = media.posterUrl.take(1000),
                backdropUrl = media.backdropUrl.take(1000),
                year = media.year.take(16),
                rating = media.rating.take(16),
                streamUrl = streamUrl.take(1000),
                status = if (status in listOf("watchlist", "completed")) status else "watchlist",
                createdAtSec = existing?.createdAtSec ?: now,
                updatedAtSec = now
            )
            snap.copy(library = snap.library.filterNot { it.id == docId } + entry)
        }
        return Result.success(Unit)
    }

    override suspend fun removeLibraryEntry(userId: String, docId: String): Result<Unit> {
        updateSnapshot { snap ->
            snap.copy(library = snap.library.filterNot { it.id == docId })
        }
        return Result.success(Unit)
    }

    override suspend fun saveWatchProgress(
        userId: String,
        profileId: String,
        request: PlaybackRequest,
        positionMs: Long,
        durationMs: Long
    ): Result<Unit> {
        val docId = sanitizeDocId("${profileId}_${sanitizeDocId(request.mediaId)}")
        val now = nowSec()
        val safeDur = durationMs.coerceAtLeast(0L)
        val safePos = positionMs.coerceAtLeast(0L)
        val isCompleted = safeDur > 0L && safePos >= (safeDur * 0.92).toLong()
        updateSnapshot { snap ->
            val existing = snap.progress.firstOrNull { it.id == docId }
            val dto = GuestProgressDto(
                id = docId,
                profileId = profileId,
                mediaId = request.mediaId,
                title = request.title.take(200).ifBlank { "Untitled" },
                mediaType = if (request.mediaType in listOf("movie", "series", "stream")) request.mediaType else "movie",
                posterUrl = request.posterUrl.take(1000),
                backdropUrl = request.backdropUrl.take(1000),
                streamUrl = request.streamUrl.take(1000),
                episodeId = request.episodeId?.take(128),
                episodeTitle = request.episodeTitle?.take(200),
                seasonNumber = request.seasonNumber.coerceIn(0, 1000).toLong(),
                episodeNumber = request.episodeNumber.coerceIn(0, 10000).toLong(),
                positionMs = safePos,
                durationMs = safeDur,
                completed = isCompleted,
                createdAtSec = existing?.createdAtSec ?: now,
                updatedAtSec = now
            )
            snap.copy(progress = snap.progress.filterNot { it.id == docId } + dto)
        }
        return Result.success(Unit)
    }

    override suspend fun removeWatchProgress(userId: String, docId: String): Result<Unit> {
        updateSnapshot { snap ->
            snap.copy(progress = snap.progress.filterNot { it.id == docId })
        }
        return Result.success(Unit)
    }

    override suspend fun saveAddon(
        userId: String,
        addonId: String,
        name: String,
        manifestUrl: String,
        description: String,
        version: String,
        supportsCatalog: Boolean,
        supportsStream: Boolean,
        supportsSubtitles: Boolean,
        types: List<String>
    ): Result<Unit> {
        val docId = sanitizeDocId(addonId)
        val now = nowSec()
        updateSnapshot { snap ->
            val existing = snap.addons.firstOrNull { it.id == docId }
            val dto = GuestAddonDto(
                id = docId,
                addonId = addonId.take(128).ifBlank { docId },
                name = name.take(100).ifBlank { "Add-on" },
                manifestUrl = manifestUrl.take(1000),
                description = description.take(500),
                version = version.take(32).ifBlank { "1.0.0" },
                enabled = true,
                supportsCatalog = supportsCatalog,
                supportsStream = supportsStream,
                supportsSubtitles = supportsSubtitles,
                types = types.map { it.take(30) }.filter { it.isNotBlank() }.take(10),
                createdAtSec = existing?.createdAtSec ?: now,
                updatedAtSec = now
            )
            snap.copy(addons = snap.addons.filterNot { it.id == docId } + dto)
        }
        return Result.success(Unit)
    }

    override suspend fun toggleAddon(userId: String, docId: String, enabled: Boolean): Result<Unit> {
        val now = nowSec()
        updateSnapshot { snap ->
            snap.copy(
                addons = snap.addons.map {
                    if (it.id == docId) it.copy(enabled = enabled, updatedAtSec = now) else it
                }
            )
        }
        return Result.success(Unit)
    }

    override suspend fun deleteAddon(userId: String, docId: String): Result<Unit> {
        updateSnapshot { snap ->
            snap.copy(addons = snap.addons.filterNot { it.id == docId })
        }
        return Result.success(Unit)
    }
}
