package com.example.data.remote

import com.example.data.local.MediaItemEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class XuiAuthInfo(
    val status: String,
    val expDateEpochSec: Long,
    val maxConnections: Int,
    val activeConnections: Int,
    val isTrial: Boolean,
    val serverTimezone: String
)

data class XuiSyncedLine(
    val lineId: String,
    val username: String,
    val password: String,
    val expDateEpochMs: Long,
    val maxConnections: Long,
    val status: String,
    val notes: String
)

data class XuiSyncedReseller(
    val memberId: String,
    val username: String,
    val email: String,
    val credits: Long,
    val status: String
)

class XuiOneClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    fun normalizeBaseUrl(rawUrl: String): String {
        var trimmed = rawUrl.trim().trimEnd('/')
        if (trimmed.isNotEmpty() && !trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            trimmed = "http://$trimmed"
        }
        return trimmed
    }

    fun buildM3uPlusUrl(serverUrl: String, username: String, password: String): String {
        val base = normalizeBaseUrl(serverUrl)
        if (base.isBlank()) return ""
        return "$base/get.php?username=${enc(username)}&password=${enc(password)}&type=m3u_plus&output=ts"
    }

    suspend fun downloadText(url: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val normalized = normalizeBaseUrl(url)
            val req = Request.Builder()
                .url(normalized)
                .header("User-Agent", "SuperPlay/1.0 (Android; XUI.one Compatible)")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("HTTP ${resp.code}: ${resp.message}"))
                }
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) {
                    return@withContext Result.failure(IllegalStateException("Resposta vazia do servidor."))
                }
                Result.success(body)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun authenticatePlayer(
        serverUrl: String,
        username: String,
        password: String
    ): Result<XuiAuthInfo> = withContext(Dispatchers.IO) {
        try {
            val base = normalizeBaseUrl(serverUrl)
            val url = "$base/player_api.php?username=${enc(username)}&password=${enc(password)}"
            val body = downloadText(url).getOrThrow()
            val json = JSONObject(body)
            val userInfo = json.optJSONObject("user_info")
                ?: return@withContext Result.failure(IllegalStateException("Credenciais inválidas ou servidor incompatível com XUI.one."))
            val authFlag = userInfo.optInt("auth", 0)
            if (authFlag == 0) {
                return@withContext Result.failure(IllegalStateException("Autenticação recusada pelo XUI.one (auth=0)."))
            }
            val serverInfo = json.optJSONObject("server_info")
            Result.success(
                XuiAuthInfo(
                    status = userInfo.optString("status", "Active"),
                    expDateEpochSec = userInfo.optString("exp_date", "0").toLongOrNull() ?: 0L,
                    maxConnections = userInfo.optString("max_connections", "1").toIntOrNull() ?: 1,
                    activeConnections = userInfo.optString("active_cons", "0").toIntOrNull() ?: 0,
                    isTrial = userInfo.optString("is_trial", "0") == "1",
                    serverTimezone = serverInfo?.optString("timezone", "America/Sao_Paulo").orEmpty()
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchAllPlayerCatalog(
        sourceId: String,
        serverUrl: String,
        username: String,
        password: String
    ): Result<List<MediaItemEntity>> = withContext(Dispatchers.IO) {
        try {
            val base = normalizeBaseUrl(serverUrl)
            val items = ArrayList<MediaItemEntity>()

            // 1. Live Categories & Streams
            val liveCats = fetchCategoriesMap("$base/player_api.php?username=${enc(username)}&password=${enc(password)}&action=get_live_categories")
            val liveJson = fetchJsonArray("$base/player_api.php?username=${enc(username)}&password=${enc(password)}&action=get_live_streams")
            for (i in 0 until liveJson.length()) {
                val obj = liveJson.optJSONObject(i) ?: continue
                val streamId = obj.optString("stream_id").ifBlank { obj.optInt("stream_id", 0).toString() }
                val catId = obj.optString("category_id")
                items.add(
                    MediaItemEntity(
                        id = "xui_${sourceId}_live_$streamId",
                        sourceId = sourceId,
                        streamId = streamId,
                        title = obj.optString("name", "Canal $streamId"),
                        mediaType = "live",
                        category = liveCats[catId] ?: "TV ao Vivo",
                        streamUrl = "$base/live/${enc(username)}/${enc(password)}/$streamId.m3u8",
                        posterUrl = obj.optString("stream_icon", ""),
                        epgChannelId = obj.optString("epg_channel_id", "")
                    )
                )
            }

            // 2. VOD Categories & Movies
            val vodCats = fetchCategoriesMap("$base/player_api.php?username=${enc(username)}&password=${enc(password)}&action=get_vod_categories")
            val vodJson = fetchJsonArray("$base/player_api.php?username=${enc(username)}&password=${enc(password)}&action=get_vod_streams")
            for (i in 0 until vodJson.length()) {
                val obj = vodJson.optJSONObject(i) ?: continue
                val streamId = obj.optString("stream_id").ifBlank { obj.optInt("stream_id", 0).toString() }
                val ext = obj.optString("container_extension", "mp4").ifBlank { "mp4" }
                val catId = obj.optString("category_id")
                items.add(
                    MediaItemEntity(
                        id = "xui_${sourceId}_movie_$streamId",
                        sourceId = sourceId,
                        streamId = streamId,
                        title = obj.optString("name", "Filme $streamId"),
                        mediaType = "movie",
                        category = vodCats[catId] ?: "Filmes",
                        streamUrl = "$base/movie/${enc(username)}/${enc(password)}/$streamId.$ext",
                        posterUrl = obj.optString("stream_icon", ""),
                        rating = obj.optString("rating", "")
                    )
                )
            }

            // 3. Series Categories & Series
            val seriesCats = fetchCategoriesMap("$base/player_api.php?username=${enc(username)}&password=${enc(password)}&action=get_series_categories")
            val seriesJson = fetchJsonArray("$base/player_api.php?username=${enc(username)}&password=${enc(password)}&action=get_series")
            for (i in 0 until seriesJson.length()) {
                val obj = seriesJson.optJSONObject(i) ?: continue
                val seriesId = obj.optString("series_id").ifBlank { obj.optInt("series_id", 0).toString() }
                val catId = obj.optString("category_id")
                val seriesName = obj.optString("name", "Série $seriesId")
                items.add(
                    MediaItemEntity(
                        id = "xui_${sourceId}_series_$seriesId",
                        sourceId = sourceId,
                        streamId = seriesId,
                        title = seriesName,
                        mediaType = "series",
                        category = seriesCats[catId] ?: "Séries",
                        streamUrl = "$base/player_api.php?username=${enc(username)}&password=${enc(password)}&action=get_series_info&series_id=$seriesId",
                        posterUrl = obj.optString("cover", ""),
                        seriesName = seriesName,
                        rating = obj.optString("rating", ""),
                        plot = obj.optString("plot", "")
                    )
                )
            }

            Result.success(items)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchSeriesEpisodes(
        sourceId: String,
        serverUrl: String,
        username: String,
        password: String,
        seriesId: String,
        seriesTitle: String,
        posterUrl: String
    ): Result<List<MediaItemEntity>> = withContext(Dispatchers.IO) {
        try {
            val base = normalizeBaseUrl(serverUrl)
            val infoUrl = "$base/player_api.php?username=${enc(username)}&password=${enc(password)}&action=get_series_info&series_id=$seriesId"
            val body = downloadText(infoUrl).getOrThrow()
            val json = JSONObject(body)
            val episodesObj = json.optJSONObject("episodes") ?: JSONObject()
            val result = ArrayList<MediaItemEntity>()
            val keys = episodesObj.keys()
            while (keys.hasNext()) {
                val seasonKey = keys.next()
                val arr = episodesObj.optJSONArray(seasonKey) ?: continue
                for (i in 0 until arr.length()) {
                    val ep = arr.optJSONObject(i) ?: continue
                    val epId = ep.optString("id")
                    val ext = ep.optString("container_extension", "mp4").ifBlank { "mp4" }
                    val epNum = ep.optInt("episode_num", i + 1)
                    val epTitle = ep.optString("title", "Episódio $epNum")
                    val info = ep.optJSONObject("info")
                    val thumb = info?.optString("movie_image").takeUnless { it.isNullOrBlank() } ?: posterUrl
                    result.add(
                        MediaItemEntity(
                            id = "xui_${sourceId}_ep_${seriesId}_$epId",
                            sourceId = sourceId,
                            streamId = epId,
                            title = epTitle,
                            mediaType = "series",
                            category = "Temporada $seasonKey",
                            streamUrl = "$base/series/${enc(username)}/${enc(password)}/$epId.$ext",
                            posterUrl = thumb,
                            seriesName = seriesTitle,
                            seasonNumber = seasonKey.toIntOrNull() ?: 1,
                            episodeNumber = epNum,
                            plot = info?.optString("plot", "").orEmpty(),
                            duration = info?.optString("duration", "").orEmpty()
                        )
                    )
                }
            }
            Result.success(result.sortedWith(compareBy({ it.seasonNumber }, { it.episodeNumber })))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // XUI.one Admin Panel API Integration (api.php / ?api_key=...)
    suspend fun adminFetchLines(serverUrl: String, adminApiKey: String): Result<List<XuiSyncedLine>> =
        withContext(Dispatchers.IO) {
            try {
                val base = normalizeBaseUrl(serverUrl)
                val url = "$base/api.php?api_key=${enc(adminApiKey)}&action=get_lines"
                val body = downloadText(url).getOrThrow()
                val json = JSONObject(body)
                if (json.optString("status") == "STATUS_FAILURE") {
                    return@withContext Result.failure(IllegalStateException(json.optString("message", "Falha na API Admin XUI.one")))
                }
                val data = json.optJSONArray("data") ?: JSONArray()
                val list = ArrayList<XuiSyncedLine>(data.length())
                for (i in 0 until data.length()) {
                    val row = data.optJSONObject(i) ?: continue
                    val enabled = row.optInt("enabled", 1) == 1
                    val adminEnabled = row.optInt("admin_enabled", 1) == 1
                    val expSec = row.optString("exp_date", "0").toLongOrNull() ?: 0L
                    val expMs = expSec * 1000L
                    val status = when {
                        !enabled || !adminEnabled -> "blocked"
                        expMs > 0L && expMs < System.currentTimeMillis() -> "expired"
                        row.optInt("is_trial", 0) == 1 -> "trial"
                        else -> "active"
                    }
                    list.add(
                        XuiSyncedLine(
                            lineId = row.optString("id"),
                            username = row.optString("username"),
                            password = row.optString("password"),
                            expDateEpochMs = expMs,
                            maxConnections = (row.optInt("max_connections", 1)).toLong().coerceAtLeast(1L),
                            status = status,
                            notes = row.optString("admin_notes", "")
                        )
                    )
                }
                Result.success(list)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun adminCreateLine(
        serverUrl: String,
        adminApiKey: String,
        username: String,
        password: String,
        maxConnections: Long,
        expDateEpochSec: Long
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val base = normalizeBaseUrl(serverUrl)
            val url = "$base/api.php?api_key=${enc(adminApiKey)}&action=create_line" +
                "&username=${enc(username)}&password=${enc(password)}" +
                "&max_connections=$maxConnections&exp_date=$expDateEpochSec"
            val body = downloadText(url).getOrThrow()
            val json = JSONObject(body)
            if (json.optString("status") == "STATUS_FAILURE") {
                return@withContext Result.failure(IllegalStateException(json.optString("message", "Erro ao criar linha no XUI.one")))
            }
            val data = json.optJSONObject("data")
            Result.success(data?.optString("id").orEmpty())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun adminFetchResellers(serverUrl: String, adminApiKey: String): Result<List<XuiSyncedReseller>> =
        withContext(Dispatchers.IO) {
            try {
                val base = normalizeBaseUrl(serverUrl)
                val url = "$base/api.php?api_key=${enc(adminApiKey)}&action=get_reg_users"
                val body = downloadText(url).getOrThrow()
                val json = JSONObject(body)
                if (json.optString("status") == "STATUS_FAILURE") {
                    return@withContext Result.failure(IllegalStateException(json.optString("message", "Falha ao listar revendedores XUI.one")))
                }
                val data = json.optJSONArray("data") ?: JSONArray()
                val list = ArrayList<XuiSyncedReseller>(data.length())
                for (i in 0 until data.length()) {
                    val row = data.optJSONObject(i) ?: continue
                    val statusInt = row.optInt("status", 1)
                    list.add(
                        XuiSyncedReseller(
                            memberId = row.optString("id"),
                            username = row.optString("username"),
                            email = row.optString("email", ""),
                            credits = row.optDouble("credits", 0.0).toLong().coerceAtLeast(0L),
                            status = if (statusInt == 1) "active" else "suspended"
                        )
                    )
                }
                Result.success(list)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun fetchCategoriesMap(url: String): Map<String, String> {
        return try {
            val req = Request.Builder().url(url).build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyMap()
                val arr = JSONArray(resp.body?.string().orEmpty())
                val map = HashMap<String, String>(arr.length())
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    map[obj.optString("category_id")] = obj.optString("category_name", "Geral")
                }
                map
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun fetchJsonArray(url: String): JSONArray {
        val req = Request.Builder().url(url).build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code} ao consultar XUI.one")
            val text = resp.body?.string().orEmpty().trim()
            if (text.isEmpty() || !text.startsWith("[")) return JSONArray()
            return JSONArray(text)
        }
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")
}
