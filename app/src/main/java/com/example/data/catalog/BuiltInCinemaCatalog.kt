package com.example.data.catalog

import com.example.data.model.CatalogRow
import com.example.data.model.MediaEpisode
import com.example.data.model.MediaItem
import com.example.data.model.StreamSource

object BuiltInCinemaCatalog {
    val allItems: List<MediaItem> = listOf(
        MediaItem(
            id = "sintel_2010",
            title = "Sintel",
            tagline = "A lonely wanderer searches for her lost dragon.",
            overview = "A young woman named Sintel embarks on a perilous quest across frozen peaks and ancient ruins to reunite with Scales, a baby dragon she befriended.",
            mediaType = "movie",
            posterUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/Sintel.jpg",
            backdropUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/Sintel.jpg",
            year = "2010",
            runtime = "14m",
            rating = "8.4",
            genres = listOf("Fantasy", "Animation", "Adventure"),
            qualityBadge = "1080p",
            kidsFriendly = false,
            introStartMs = 8_000L,
            introEndMs = 38_000L,
            streams = listOf(
                StreamSource(
                    id = "sintel_mp4_hd",
                    title = "Blender Studio Master",
                    url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
                    quality = "1080p",
                    format = "MP4",
                    addonName = "NARH Open Cinema"
                ),
                StreamSource(
                    id = "sintel_hls_adaptive",
                    title = "Adaptive Bitrate Stream",
                    url = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
                    quality = "Adaptive",
                    format = "HLS",
                    addonName = "Mux Edge CDN"
                )
            )
        ),
        MediaItem(
            id = "tears_of_steel_2012",
            title = "Tears of Steel",
            tagline = "Memories collide in a cybernetic Amsterdam.",
            overview = "In a dystopian future, a team of warriors and scientists gathers at the Oude Kerk in Amsterdam to stage a desperate technological reversal against robotic invaders.",
            mediaType = "movie",
            posterUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/TearsOfSteel.jpg",
            backdropUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/TearsOfSteel.jpg",
            year = "2012",
            runtime = "12m",
            rating = "8.1",
            genres = listOf("Sci-Fi", "Action", "Cyberpunk"),
            qualityBadge = "4K",
            kidsFriendly = false,
            introStartMs = 6_000L,
            introEndMs = 32_000L,
            streams = listOf(
                StreamSource(
                    id = "tos_mp4",
                    title = "4K Master Remux",
                    url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
                    quality = "4K",
                    format = "MP4",
                    addonName = "NARH Open Cinema"
                )
            )
        ),
        MediaItem(
            id = "big_buck_bunny_2008",
            title = "Big Buck Bunny",
            tagline = "Peaceful forest giant meets mischievous woodland bullies.",
            overview = "A gentle, oversized rabbit tries to enjoy a quiet morning in the meadow until three relentless rodents push his patience past its breaking point.",
            mediaType = "movie",
            posterUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/BigBuckBunny.jpg",
            backdropUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/BigBuckBunny.jpg",
            year = "2008",
            runtime = "10m",
            rating = "7.9",
            genres = listOf("Animation", "Comedy", "Family"),
            qualityBadge = "1080p",
            kidsFriendly = true,
            introStartMs = 12_000L,
            introEndMs = 42_000L,
            streams = listOf(
                StreamSource(
                    id = "bbb_hls",
                    title = "Adaptive HLS Multi-Quality",
                    url = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
                    quality = "1080p",
                    format = "HLS",
                    addonName = "NARH Open Cinema"
                ),
                StreamSource(
                    id = "bbb_mp4",
                    title = "Direct MP4 Mirror",
                    url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
                    quality = "1080p",
                    format = "MP4",
                    addonName = "Google Open Bucket"
                )
            )
        ),
        MediaItem(
            id = "elephants_dream_2006",
            title = "Elephants Dream",
            tagline = "Inside an endless mechanical labyrinth of thought.",
            overview = "Two travelers, Proog and Emo, navigate a surreal, shifting machine-world where memory and architecture bend to their fears.",
            mediaType = "movie",
            posterUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/ElephantsDream.jpg",
            backdropUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/ElephantsDream.jpg",
            year = "2006",
            runtime = "11m",
            rating = "7.6",
            genres = listOf("Sci-Fi", "Animation", "Avant-Garde"),
            qualityBadge = "1080p",
            kidsFriendly = false,
            introStartMs = 5_000L,
            introEndMs = 30_000L,
            streams = listOf(
                StreamSource(
                    id = "ed_mp4",
                    title = "HD Archive Stream",
                    url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
                    quality = "1080p",
                    format = "MP4",
                    addonName = "NARH Open Cinema"
                )
            )
        ),
        MediaItem(
            id = "blender_anthology_series",
            title = "Open Studio Anthology",
            tagline = "Episodic showcases from independent digital cinema pioneers.",
            overview = "A curated multi-episode anthology uniting breakthrough open-source short films, visual effects experiments, and high-framerate cinematography.",
            mediaType = "series",
            posterUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/ForBiggerBlazes.jpg",
            backdropUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/ForBiggerEscapes.jpg",
            year = "2024",
            runtime = "4 Episodes",
            rating = "8.7",
            genres = listOf("Anthology", "Sci-Fi", "Action"),
            qualityBadge = "HLS",
            kidsFriendly = true,
            introStartMs = 4_000L,
            introEndMs = 15_000L,
            streams = listOf(
                StreamSource(
                    id = "anthology_ep1",
                    title = "Series Pilot HLS",
                    url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
                    quality = "1080p",
                    format = "MP4",
                    addonName = "NARH Series Hub"
                )
            ),
            episodes = listOf(
                MediaEpisode(
                    id = "anthology_s1e1",
                    seasonNumber = 1,
                    episodeNumber = 1,
                    title = "Ignition Sequence",
                    overview = "Opening chapter exploring high-contrast fire simulations and dynamic range.",
                    runtime = "1m",
                    thumbnailUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/ForBiggerBlazes.jpg",
                    streamUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
                    introStartMs = 2_000L,
                    introEndMs = 10_000L
                ),
                MediaEpisode(
                    id = "anthology_s1e2",
                    seasonNumber = 1,
                    episodeNumber = 2,
                    title = "Horizon Escape",
                    overview = "Kinetic chase sequence engineered for rapid camera pans and crisp motion.",
                    runtime = "1m",
                    thumbnailUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/ForBiggerEscapes.jpg",
                    streamUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4",
                    introStartMs = 2_000L,
                    introEndMs = 10_000L
                ),
                MediaEpisode(
                    id = "anthology_s1e3",
                    seasonNumber = 1,
                    episodeNumber = 3,
                    title = "Midnight Joyride",
                    overview = "Night-time city textures and neon reflections tested at high bitrates.",
                    runtime = "1m",
                    thumbnailUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/ForBiggerJoy.jpg",
                    streamUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerJoyruns.mp4",
                    introStartMs = 2_000L,
                    introEndMs = 10_000L
                ),
                MediaEpisode(
                    id = "anthology_s2e1",
                    seasonNumber = 2,
                    episodeNumber = 1,
                    title = "Meltdown Protocol",
                    overview = "Season 2 premiere featuring multi-track audio and adaptive HLS delivery.",
                    runtime = "1m",
                    thumbnailUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/ForBiggerMeltdowns.jpg",
                    streamUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerMeltdowns.mp4",
                    introStartMs = 2_000L,
                    introEndMs = 10_000L
                )
            )
        ),
        MediaItem(
            id = "apple_bipbop_hls",
            title = "Cinema Reference Feed",
            tagline = "Multi-track HLS reference stream with live audio & caption tracks.",
            overview = "Adaptive HTTP Live Streaming test feed featuring selectable audio tracks and closed captions for calibrating your NARH playback engine.",
            mediaType = "stream",
            posterUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/ForBiggerFun.jpg",
            backdropUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/ForBiggerFun.jpg",
            year = "2025",
            runtime = "Live / 30m",
            rating = "9.0",
            genres = listOf("Reference", "HLS", "Multi-Track"),
            qualityBadge = "HLS",
            kidsFriendly = true,
            introStartMs = 5_000L,
            introEndMs = 20_000L,
            streams = listOf(
                StreamSource(
                    id = "bipbop_fmp4",
                    title = "Multi-Audio fMP4 HLS",
                    url = "https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8",
                    quality = "Adaptive",
                    format = "HLS",
                    addonName = "Reference Stream Lab"
                )
            )
        ),
        MediaItem(
            id = "subaru_outback_doc",
            title = "Pacific Ridge Drive",
            tagline = "Open-road documentary from coast to alpine pass.",
            overview = "Follow an overland route across rugged coastal highways and forest trails captured in natural daylight.",
            mediaType = "movie",
            posterUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/SubaruOutbackOnStreetAndDirt.jpg",
            backdropUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/SubaruOutbackOnStreetAndDirt.jpg",
            year = "2021",
            runtime = "10m",
            rating = "7.4",
            genres = listOf("Documentary", "Travel", "Family"),
            qualityBadge = "1080p",
            kidsFriendly = true,
            introStartMs = 5_000L,
            introEndMs = 20_000L,
            streams = listOf(
                StreamSource(
                    id = "outback_mp4",
                    title = "Direct HD Stream",
                    url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/SubaruOutbackOnStreetAndDirt.mp4",
                    quality = "1080p",
                    format = "MP4",
                    addonName = "NARH Open Cinema"
                )
            )
        )
    )

    fun buildRows(kidsOnly: Boolean): List<CatalogRow> {
        val pool = if (kidsOnly) allItems.filter { it.kidsFriendly } else allItems
        return listOf(
            CatalogRow(
                id = "trending_cinema",
                title = "Trending Open Cinema",
                subtitle = "Ready to stream in HD & 4K",
                items = pool.filter { it.mediaType == "movie" }
            ),
            CatalogRow(
                id = "series_anthologies",
                title = "Series & Episodic",
                subtitle = "Multi-season playback with Smart Skip",
                items = pool.filter { it.mediaType == "series" || it.genres.contains("Sci-Fi") }
            ),
            CatalogRow(
                id = "reference_streams",
                title = "Adaptive HLS & Feeds",
                subtitle = "Multi-track audio and subtitle ready",
                items = pool.filter { it.mediaType == "stream" || it.streams.any { s -> s.format == "HLS" } }
            )
        ).filter { it.items.isNotEmpty() }
    }

    fun findById(id: String): MediaItem? = allItems.find { it.id == id }
}
