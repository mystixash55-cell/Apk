package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val avatarColor: String = "#FF4D6D",
    val avatarIcon: String = "movie",
    val kidsMode: Boolean = false,
    val preferredQuality: String = "1080p",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LibraryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val profileId: String = "",
    val mediaId: String = "",
    val title: String = "",
    val mediaType: String = "movie",
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val year: String = "",
    val rating: String = "",
    val streamUrl: String = "",
    val status: String = "watchlist",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WatchProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val profileId: String = "",
    val mediaId: String = "",
    val title: String = "",
    val mediaType: String = "movie",
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val streamUrl: String = "",
    val episodeId: String? = null,
    val episodeTitle: String? = null,
    val seasonNumber: Long = 0L,
    val episodeNumber: Long = 0L,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MediaAddon(
    @DocumentId val id: String = "",
    val userId: String = "",
    val addonId: String = "",
    val name: String = "",
    val manifestUrl: String = "",
    val description: String = "",
    val version: String = "1.0.0",
    val enabled: Boolean = true,
    val supportsCatalog: Boolean = false,
    val supportsStream: Boolean = false,
    val supportsSubtitles: Boolean = false,
    val types: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
