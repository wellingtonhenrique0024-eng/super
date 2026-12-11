package com.example.data.remote

import com.example.data.local.MediaItemEntity

object M3uParser {

    private val attrRegex = Regex("""([a-zA-Z0-9_-]+)="([^"]*)"""")
    private val episodeRegex = Regex("""[Ss](\d{1,2})\s*[Ee](\d{1,3})""")

    fun parse(content: String, sourceId: String): List<MediaItemEntity> {
        val lines = content.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()

        val items = ArrayList<MediaItemEntity>(lines.size / 2)
        var pendingExtInf: String? = null
        var pendingGroupOverride: String? = null
        var index = 0

        for (line in lines) {
            when {
                line.startsWith("#EXTM3U", ignoreCase = true) -> continue
                line.startsWith("#EXTINF:", ignoreCase = true) -> {
                    pendingExtInf = line
                }
                line.startsWith("#EXTGRP:", ignoreCase = true) -> {
                    pendingGroupOverride = line.substringAfter(":").trim()
                }
                line.startsWith("#") -> continue
                line.startsWith("http://", ignoreCase = true) ||
                    line.startsWith("https://", ignoreCase = true) ||
                    line.startsWith("rtmp://", ignoreCase = true) ||
                    line.startsWith("rtsp://", ignoreCase = true) -> {
                    val extInf = pendingExtInf ?: "#EXTINF:-1,Stream ${index + 1}"
                    val parsed = parseEntry(
                        extInf = extInf,
                        groupOverride = pendingGroupOverride,
                        streamUrl = line,
                        sourceId = sourceId,
                        index = index++
                    )
                    items.add(parsed)
                    pendingExtInf = null
                    pendingGroupOverride = null
                }
            }
        }
        return items
    }

    private fun parseEntry(
        extInf: String,
        groupOverride: String?,
        streamUrl: String,
        sourceId: String,
        index: Int
    ): MediaItemEntity {
        val header = extInf.substringBeforeLast(",")
        val rawTitle = extInf.substringAfterLast(",").trim()
            .ifBlank { "Canal ${index + 1}" }

        val attrs = HashMap<String, String>()
        attrRegex.findAll(header).forEach { match ->
            attrs[match.groupValues[1].lowercase()] = match.groupValues[2].trim()
        }

        val group = (attrs["group-title"]?.takeIf { it.isNotBlank() }
            ?: groupOverride?.takeIf { it.isNotBlank() }
            ?: "Geral")
        val logo = attrs["tvg-logo"].orEmpty()
        val tvgId = attrs["tvg-id"].orEmpty()
        val tvgName = attrs["tvg-name"].orEmpty()
        val title = rawTitle.ifBlank { tvgName.ifBlank { "Stream ${index + 1}" } }

        val mediaType = classifyMediaType(title, group, streamUrl)
        val epMatch = episodeRegex.find(title)
        val seasonNum = epMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
        val episodeNum = epMatch?.groupValues?.getOrNull(2)?.toIntOrNull() ?: 0
        val seriesName = if (mediaType == "series" && epMatch != null) {
            title.substring(0, epMatch.range.first).trim(' ', '-', '|', ':').ifBlank { title }
        } else if (mediaType == "series") {
            title
        } else {
            ""
        }

        val streamId = "m3u_${sourceId}_${index}_${streamUrl.hashCode().toUInt()}"
        return MediaItemEntity(
            id = streamId,
            sourceId = sourceId,
            streamId = streamId,
            title = title,
            mediaType = mediaType,
            category = group,
            streamUrl = streamUrl,
            posterUrl = logo,
            seriesName = seriesName,
            seasonNumber = seasonNum,
            episodeNumber = episodeNum,
            epgChannelId = tvgId
        )
    }

    internal fun classifyMediaType(title: String, group: String, url: String): String {
        val lowerUrl = url.lowercase()
        val lowerGroup = group.lowercase()

        if (lowerUrl.contains("/series/") ||
            episodeRegex.containsMatchIn(title) ||
            lowerGroup.contains("série") ||
            lowerGroup.contains("serie") ||
            lowerGroup.contains("novela") ||
            lowerGroup.contains("dorama") ||
            lowerGroup.contains("anime")
        ) {
            return "series"
        }

        if (lowerUrl.contains("/movie/") ||
            lowerUrl.endsWith(".mp4") ||
            lowerUrl.endsWith(".mkv") ||
            lowerUrl.endsWith(".avi") ||
            lowerGroup.contains("filme") ||
            lowerGroup.contains("movie") ||
            lowerGroup.contains("vod") ||
            lowerGroup.contains("cinema") ||
            lowerGroup.contains("lançamento") ||
            lowerGroup.contains("lancamento")
        ) {
            return "movie"
        }

        return "live"
    }
}
