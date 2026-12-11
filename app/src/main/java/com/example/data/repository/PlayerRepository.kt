package com.example.data.repository

import com.example.data.local.FavoriteDao
import com.example.data.local.FavoriteEntity
import com.example.data.local.MediaDao
import com.example.data.local.MediaItemEntity
import com.example.data.local.SavedSessionEntity
import com.example.data.local.SessionDao
import com.example.data.remote.M3uParser
import com.example.data.remote.XuiOneClient
import kotlinx.coroutines.flow.Flow
import java.util.UUID

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class PlayerRepository(
    private val mediaDao: MediaDao,
    private val sessionDao: SessionDao,
    private val favoriteDao: FavoriteDao,
    val xuiClient: XuiOneClient = XuiOneClient()
) {
    fun observeActiveSession(): Flow<SavedSessionEntity?> = sessionDao.observeActiveSession()

    fun observeSavedSessions(): Flow<List<SavedSessionEntity>> = sessionDao.observeSessions()

    fun observeAllMedia(): Flow<List<MediaItemEntity>> = mediaDao.observeAll()

    fun observeFavorites(): Flow<List<FavoriteEntity>> = favoriteDao.observeFavorites()

    suspend fun loginWithXuiOne(
        profileName: String,
        serverUrl: String,
        username: String,
        password: String,
        existingId: String? = null
    ): Result<SavedSessionEntity> {
        return try {
            val cleanServer = xuiClient.normalizeBaseUrl(serverUrl)
            val cleanUser = username.trim()
            val cleanPass = password.trim()
            require(cleanServer.isNotBlank()) { "Informe a URL do servidor XUI.one." }
            require(cleanUser.isNotBlank() && cleanPass.isNotBlank()) { "Informe login e senha." }

            val authInfo = xuiClient.authenticatePlayer(cleanServer, cleanUser, cleanPass).getOrThrow()
            val sessionId = existingId?.takeIf { it.isNotBlank() } ?: "xui_${UUID.randomUUID()}"

            val catalog = xuiClient.fetchAllPlayerCatalog(
                sourceId = sessionId,
                serverUrl = cleanServer,
                username = cleanUser,
                password = cleanPass
            ).getOrThrow()

            mediaDao.replaceAllItems(catalog)

            val session = SavedSessionEntity(
                id = sessionId,
                profileName = profileName.trim().ifBlank { cleanUser },
                authMode = "xui_one",
                serverUrl = cleanServer,
                username = cleanUser,
                password = cleanPass,
                accountStatus = authInfo.status,
                expiresAtEpochSec = authInfo.expDateEpochSec,
                maxConnections = authInfo.maxConnections,
                activeConnections = authInfo.activeConnections,
                isActive = true,
                lastSyncedAtMs = System.currentTimeMillis()
            )
            sessionDao.setActiveSession(session)
            Result.success(session)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun loginWithM3uUrl(
        profileName: String,
        m3uUrl: String,
        existingId: String? = null
    ): Result<SavedSessionEntity> {
        return try {
            val cleanUrl = xuiClient.normalizeBaseUrl(m3uUrl)
            require(cleanUrl.isNotBlank()) { "Informe o link da lista M3U / M3U8." }
            val rawText = xuiClient.downloadText(cleanUrl).getOrThrow()
            val sessionId = existingId?.takeIf { it.isNotBlank() } ?: "m3u_${UUID.randomUUID()}"
            val items = M3uParser.parse(rawText, sessionId)
            require(items.isNotEmpty()) { "Nenhum canal ou filme válido encontrado na lista M3U." }

            mediaDao.replaceAllItems(items)

            val session = SavedSessionEntity(
                id = sessionId,
                profileName = profileName.trim().ifBlank { "Lista M3U" },
                authMode = "m3u_url",
                m3uUrl = cleanUrl,
                accountStatus = "Ativo",
                isActive = true,
                lastSyncedAtMs = System.currentTimeMillis()
            )
            sessionDao.setActiveSession(session)
            Result.success(session)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun loginWithInlineM3u(
        profileName: String,
        m3uContent: String
    ): Result<SavedSessionEntity> {
        return try {
            require(m3uContent.isNotBlank()) { "Cole o conteúdo da lista M3U." }
            val sessionId = "m3u_txt_${UUID.randomUUID()}"
            val items = M3uParser.parse(m3uContent, sessionId)
            require(items.isNotEmpty()) { "Nenhuma mídia válida encontrada no texto M3U." }

            mediaDao.replaceAllItems(items)

            val session = SavedSessionEntity(
                id = sessionId,
                profileName = profileName.trim().ifBlank { "Lista M3U Local" },
                authMode = "m3u_text",
                accountStatus = "Ativo",
                isActive = true,
                lastSyncedAtMs = System.currentTimeMillis()
            )
            sessionDao.setActiveSession(session)
            Result.success(session)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun refreshActiveSession(session: SavedSessionEntity): Result<SavedSessionEntity> {
        return when (session.authMode) {
            "xui_one" -> loginWithXuiOne(
                profileName = session.profileName,
                serverUrl = session.serverUrl,
                username = session.username,
                password = session.password,
                existingId = session.id
            )
            "m3u_url" -> loginWithM3uUrl(
                profileName = session.profileName,
                m3uUrl = session.m3uUrl,
                existingId = session.id
            )
            else -> Result.failure(IllegalStateException("Lista colada manualmente não possui link remoto para atualizar."))
        }
    }

    suspend fun loadSeriesEpisodes(
        session: SavedSessionEntity?,
        seriesItem: MediaItemEntity
    ): Result<List<MediaItemEntity>> {
        if (session == null || session.authMode != "xui_one" || session.serverUrl.isBlank()) {
            return Result.success(listOf(seriesItem))
        }
        return xuiClient.fetchSeriesEpisodes(
            sourceId = session.id,
            serverUrl = session.serverUrl,
            username = session.username,
            password = session.password,
            seriesId = seriesItem.streamId,
            seriesTitle = seriesItem.title,
            posterUrl = seriesItem.posterUrl
        )
    }

    suspend fun toggleFavorite(item: MediaItemEntity, currentlyFavorite: Boolean) {
        if (currentlyFavorite) {
            favoriteDao.deleteFavorite(item.streamId)
        } else {
            favoriteDao.insertFavorite(
                FavoriteEntity(
                    streamId = item.streamId,
                    title = item.title,
                    mediaType = item.mediaType,
                    streamUrl = item.streamUrl,
                    posterUrl = item.posterUrl,
                    category = item.category
                )
            )
        }
    }

    suspend fun logout() {
        sessionDao.deactivateAll()
        mediaDao.clearAll()
    }

    suspend fun deleteSavedSession(sessionId: String) {
        sessionDao.deleteSession(sessionId)
    }
}
