package com.example.data.model

data class StreamSource(
    val id: String,
    val title: String,
    val url: String,
    val quality: String,
    val format: String,
    val addonName: String,
    val subtitleUrl: String? = null
)

data class MediaEpisode(
    val id: String,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val title: String,
    val overview: String,
    val runtime: String,
    val thumbnailUrl: String,
    val streamUrl: String,
    val introStartMs: Long = 10_000L,
    val introEndMs: Long = 45_000L
)

data class MediaItem(
    val id: String,
    val title: String,
    val tagline: String,
    val overview: String,
    val mediaType: String, // "movie", "series", "stream"
    val posterUrl: String,
    val backdropUrl: String,
    val year: String,
    val runtime: String,
    val rating: String,
    val genres: List<String>,
    val qualityBadge: String,
    val kidsFriendly: Boolean = false,
    val sourceAddon: String = "NARH Open Cinema",
    val introStartMs: Long = 10_000L,
    val introEndMs: Long = 42_000L,
    val streams: List<StreamSource> = emptyList(),
    val episodes: List<MediaEpisode> = emptyList()
)

data class CatalogRow(
    val id: String,
    val title: String,
    val subtitle: String,
    val items: List<MediaItem>
)

data class PlaybackRequest(
    val mediaId: String,
    val title: String,
    val mediaType: String,
    val posterUrl: String,
    val backdropUrl: String,
    val streamUrl: String,
    val streamLabel: String,
    val episodeId: String? = null,
    val episodeTitle: String? = null,
    val seasonNumber: Int = 0,
    val episodeNumber: Int = 0,
    val startPositionMs: Long = 0L,
    val introStartMs: Long = 10_000L,
    val introEndMs: Long = 42_000L,
    val subtitleUrl: String? = null
)
