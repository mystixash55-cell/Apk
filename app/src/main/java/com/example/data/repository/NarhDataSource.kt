package com.example.data.repository

import com.example.data.model.LibraryEntry
import com.example.data.model.MediaAddon
import com.example.data.model.MediaItem
import com.example.data.model.PlaybackRequest
import com.example.data.model.UserProfile
import com.example.data.model.WatchProgress
import kotlinx.coroutines.flow.Flow

interface NarhDataSource {
    fun observeProfiles(userId: String): Flow<List<UserProfile>>
    fun observeLibrary(userId: String, profileId: String): Flow<List<LibraryEntry>>
    fun observeWatchProgress(userId: String, profileId: String): Flow<List<WatchProgress>>
    fun observeAddons(userId: String): Flow<List<MediaAddon>>

    suspend fun ensureDefaultProfile(userId: String, displayName: String?): Result<String>
    suspend fun createProfile(
        userId: String,
        name: String,
        avatarColor: String,
        avatarIcon: String,
        kidsMode: Boolean,
        preferredQuality: String
    ): Result<String>

    suspend fun updateProfile(
        userId: String,
        profileId: String,
        name: String,
        avatarColor: String,
        kidsMode: Boolean,
        preferredQuality: String
    ): Result<Unit>

    suspend fun deleteProfile(userId: String, profileId: String): Result<Unit>

    suspend fun upsertLibraryEntry(
        userId: String,
        profileId: String,
        media: MediaItem,
        status: String = "watchlist"
    ): Result<Unit>

    suspend fun removeLibraryEntry(userId: String, docId: String): Result<Unit>

    suspend fun saveWatchProgress(
        userId: String,
        profileId: String,
        request: PlaybackRequest,
        positionMs: Long,
        durationMs: Long
    ): Result<Unit>

    suspend fun removeWatchProgress(userId: String, docId: String): Result<Unit>

    suspend fun saveAddon(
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
    ): Result<Unit>

    suspend fun toggleAddon(userId: String, docId: String, enabled: Boolean): Result<Unit>
    suspend fun deleteAddon(userId: String, docId: String): Result<Unit>
}
