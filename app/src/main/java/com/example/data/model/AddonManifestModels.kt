package com.example.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class StremioCatalogDescriptor(
    val type: String = "movie",
    val id: String = "",
    val name: String = ""
)

@JsonClass(generateAdapter = true)
data class StremioManifest(
    val id: String = "",
    val name: String = "",
    val version: String = "1.0.0",
    val description: String? = null,
    val resources: List<Any>? = null,
    val types: List<String>? = null,
    val catalogs: List<StremioCatalogDescriptor>? = null
)

@JsonClass(generateAdapter = true)
data class StremioMetaPreview(
    val id: String = "",
    val type: String = "movie",
    val name: String? = null,
    val poster: String? = null,
    val background: String? = null,
    val description: String? = null,
    val releaseInfo: String? = null,
    val imdbRating: String? = null,
    val genres: List<String>? = null
)

@JsonClass(generateAdapter = true)
data class StremioCatalogResponse(
    val metas: List<StremioMetaPreview>? = null
)

@JsonClass(generateAdapter = true)
data class StremioVideoDto(
    val id: String = "",
    val title: String? = null,
    val season: Int? = null,
    val episode: Int? = null,
    val overview: String? = null,
    val thumbnail: String? = null
)

@JsonClass(generateAdapter = true)
data class StremioMetaDetail(
    val id: String = "",
    val type: String = "movie",
    val name: String? = null,
    val poster: String? = null,
    val background: String? = null,
    val description: String? = null,
    val releaseInfo: String? = null,
    val imdbRating: String? = null,
    val runtime: String? = null,
    val genres: List<String>? = null,
    val videos: List<StremioVideoDto>? = null
)

@JsonClass(generateAdapter = true)
data class StremioMetaResponse(
    val meta: StremioMetaDetail? = null
)

@JsonClass(generateAdapter = true)
data class StremioStreamDto(
    val name: String? = null,
    val title: String? = null,
    val url: String? = null
)

@JsonClass(generateAdapter = true)
data class StremioStreamResponse(
    val streams: List<StremioStreamDto>? = null
)
