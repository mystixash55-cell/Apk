package com.example.data.remote

import com.example.data.model.MediaAddon
import com.example.data.model.MediaEpisode
import com.example.data.model.MediaItem
import com.example.data.model.StreamSource
import com.example.data.model.StremioCatalogResponse
import com.example.data.model.StremioManifest
import com.example.data.model.StremioMetaResponse
import com.example.data.model.StremioStreamResponse
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class AddonApiClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val manifestAdapter = moshi.adapter(StremioManifest::class.java)
    private val catalogAdapter = moshi.adapter(StremioCatalogResponse::class.java)
    private val metaAdapter = moshi.adapter(StremioMetaResponse::class.java)
    private val streamAdapter = moshi.adapter(StremioStreamResponse::class.java)

    suspend fun fetchManifest(rawUrl: String): Result<StremioManifest> = withContext(Dispatchers.IO) {
        try {
            val normalizedUrl = normalizeManifestUrl(rawUrl)
            val body = executeGet(normalizedUrl)
            val parsed = manifestAdapter.fromJson(body)
                ?: return@withContext Result.failure(IllegalStateException("Invalid manifest JSON"))
            if (parsed.name.isBlank()) {
                return@withContext Result.failure(IllegalStateException("Manifest missing addon name"))
            }
            Result.success(parsed)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchCatalogFromAddon(
        addon: MediaAddon,
        searchQuery: String? = null
    ): List<MediaItem> = withContext(Dispatchers.IO) {
        if (!addon.enabled || !addon.supportsCatalog) return@withContext emptyList()
        val baseUrl = addon.manifestUrl.removeSuffix("/manifest.json").trimEnd('/')
        val manifest = fetchManifest(addon.manifestUrl).getOrNull() ?: return@withContext emptyList()
        val descriptors = manifest.catalogs.orEmpty().take(2)
        val collected = mutableListOf<MediaItem>()

        for (catalog in descriptors) {
            val url = if (!searchQuery.isNullOrBlank()) {
                val encoded = URLEncoder.encode(searchQuery.trim(), "UTF-8")
                "$baseUrl/catalog/${catalog.type}/${catalog.id}/search=$encoded.json"
            } else {
                "$baseUrl/catalog/${catalog.type}/${catalog.id}.json"
            }
            val parsed = runCatching {
                catalogAdapter.fromJson(executeGet(url))
            }.getOrNull()

            parsed?.metas.orEmpty().take(12).forEach { meta ->
                if (meta.id.isNotBlank() && !meta.name.isNullOrBlank()) {
                    collected.add(
                        MediaItem(
                            id = "${addon.addonId}::${meta.type}::${meta.id}",
                            title = meta.name,
                            tagline = catalog.name.ifBlank { addon.name },
                            overview = meta.description ?: "Catalog title resolved from ${addon.name}.",
                            mediaType = if (meta.type == "series") "series" else "movie",
                            posterUrl = meta.poster.orEmpty(),
                            backdropUrl = meta.background ?: meta.poster.orEmpty(),
                            year = meta.releaseInfo.orEmpty(),
                            runtime = "",
                            rating = meta.imdbRating.orEmpty(),
                            genres = meta.genres.orEmpty().take(4),
                            qualityBadge = "ADD-ON",
                            sourceAddon = addon.name,
                            streams = emptyList()
                        )
                    )
                }
            }
        }
        collected
    }

    suspend fun fetchAddonMetaAndStreams(
        addons: List<MediaAddon>,
        compositeId: String
    ): Pair<MediaItem?, List<StreamSource>> = withContext(Dispatchers.IO) {
        val parts = compositeId.split("::")
        if (parts.size < 3) return@withContext (null to emptyList())
        val sourceAddonId = parts[0]
        val mediaType = parts[1]
        val rawMediaId = parts[2]

        var resolvedMeta: MediaItem? = null
        val resolvedStreams = mutableListOf<StreamSource>()

        val matchingAddon = addons.firstOrNull { it.addonId == sourceAddonId && it.enabled }
        if (matchingAddon != null) {
            val baseUrl = matchingAddon.manifestUrl.removeSuffix("/manifest.json").trimEnd('/')
            runCatching {
                val metaResp = metaAdapter.fromJson(executeGet("$baseUrl/meta/$mediaType/$rawMediaId.json"))
                metaResp?.meta?.let { dto ->
                    val episodes = dto.videos.orEmpty().take(24).map { v ->
                        MediaEpisode(
                            id = v.id,
                            seasonNumber = v.season ?: 1,
                            episodeNumber = v.episode ?: 1,
                            title = v.title ?: "Episode ${v.episode ?: 1}",
                            overview = v.overview ?: "",
                            runtime = dto.runtime ?: "",
                            thumbnailUrl = v.thumbnail ?: dto.background ?: dto.poster.orEmpty(),
                            streamUrl = ""
                        )
                    }
                    resolvedMeta = MediaItem(
                        id = compositeId,
                        title = dto.name ?: rawMediaId,
                        tagline = matchingAddon.name,
                        overview = dto.description ?: "No synopsis available.",
                        mediaType = if (dto.type == "series") "series" else "movie",
                        posterUrl = dto.poster.orEmpty(),
                        backdropUrl = dto.background ?: dto.poster.orEmpty(),
                        year = dto.releaseInfo.orEmpty(),
                        runtime = dto.runtime.orEmpty(),
                        rating = dto.imdbRating.orEmpty(),
                        genres = dto.genres.orEmpty().take(5),
                        qualityBadge = "ADD-ON",
                        sourceAddon = matchingAddon.name,
                        episodes = episodes
                    )
                }
            }
        }

        addons.filter { it.enabled && it.supportsStream }.forEach { streamAddon ->
            val baseUrl = streamAddon.manifestUrl.removeSuffix("/manifest.json").trimEnd('/')
            runCatching {
                val streamResp = streamAdapter.fromJson(executeGet("$baseUrl/stream/$mediaType/$rawMediaId.json"))
                streamResp?.streams.orEmpty().forEachIndexed { idx, s ->
                    val streamUrl = s.url
                    if (!streamUrl.isNullOrBlank()) {
                        resolvedStreams.add(
                            StreamSource(
                                id = "${streamAddon.addonId}_$idx",
                                title = s.title ?: s.name ?: "Stream ${idx + 1}",
                                url = streamUrl,
                                quality = if (streamUrl.contains("m3u8")) "HLS" else "HD",
                                format = if (streamUrl.contains("m3u8")) "HLS" else "HTTP",
                                addonName = streamAddon.name
                            )
                        )
                    }
                }
            }
        }

        resolvedMeta to resolvedStreams
    }

    fun normalizeManifestUrl(raw: String): String {
        val trimmed = raw.trim()
        val withScheme = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "https://$trimmed"
        }
        return if (withScheme.endsWith("manifest.json")) withScheme
        else "${withScheme.trimEnd('/')}/manifest.json"
    }

    private fun executeGet(url: String): String {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "NARH-Android/1.0")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code} fetching $url")
            }
            return resp.body?.string() ?: throw IllegalStateException("Empty response body")
        }
    }
}
