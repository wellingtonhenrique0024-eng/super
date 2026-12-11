package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.FavoriteEntity
import com.example.data.local.MediaItemEntity
import com.example.data.local.SavedSessionEntity
import com.example.data.repository.PlayerRepository
import com.example.data.repository.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SuperPlayViewModel(
    private val repository: PlayerRepository
) : ViewModel() {

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("Todas")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _activePlaybackItem = MutableStateFlow<MediaItemEntity?>(null)
    val activePlaybackItem: StateFlow<MediaItemEntity?> = _activePlaybackItem.asStateFlow()

    private val _selectedSeriesForEpisodes = MutableStateFlow<MediaItemEntity?>(null)
    val selectedSeriesForEpisodes: StateFlow<MediaItemEntity?> = _selectedSeriesForEpisodes.asStateFlow()

    private val _seriesEpisodes = MutableStateFlow<UiState<List<MediaItemEntity>>>(UiState.Success(emptyList()))
    val seriesEpisodes: StateFlow<UiState<List<MediaItemEntity>>> = _seriesEpisodes.asStateFlow()

    val activeSession: StateFlow<SavedSessionEntity?> =
        repository.observeActiveSession()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = null
            )

    val savedSessions: StateFlow<List<SavedSessionEntity>> =
        repository.observeSavedSessions()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList()
            )

    val favorites: StateFlow<List<FavoriteEntity>> =
        repository.observeFavorites()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList()
            )

    val allMediaUnfiltered: StateFlow<List<MediaItemEntity>> =
        repository.observeAllMedia()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList()
            )

    val catalogItems: StateFlow<List<MediaItemEntity>> =
        combine(
            repository.observeAllMedia(),
            _searchQuery,
            _selectedCategory
        ) { items, query, category ->
            val q = query.trim().lowercase()
            items.filter { item ->
                val matchesQuery = q.isEmpty() ||
                    item.title.lowercase().contains(q) ||
                    item.category.lowercase().contains(q)
                val matchesCategory = category == "Todas" || item.category == category
                matchesQuery && matchesCategory
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    fun clearAuthError() {
        _authError.value = null
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun loginXuiOne(profileName: String, serverUrl: String, username: String, password: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null
            repository.loginWithXuiOne(profileName, serverUrl, username, password)
                .onSuccess { session ->
                    _feedbackMessage.value = "Bem-vindo, ${session.profileName}!"
                }
                .onFailure { err ->
                    _authError.value = err.localizedMessage ?: "Falha ao autenticar no servidor XUI.one."
                }
            _isLoading.value = false
        }
    }

    fun loginM3uUrl(profileName: String, m3uUrl: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null
            repository.loginWithM3uUrl(profileName, m3uUrl)
                .onSuccess { session ->
                    _feedbackMessage.value = "Lista ${session.profileName} carregada!"
                }
                .onFailure { err ->
                    _authError.value = err.localizedMessage ?: "Erro ao carregar lista M3U."
                }
            _isLoading.value = false
        }
    }

    fun loginInlineM3u(profileName: String, m3uText: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null
            repository.loginWithInlineM3u(profileName, m3uText)
                .onSuccess { session ->
                    _feedbackMessage.value = "Lista ${session.profileName} carregada!"
                }
                .onFailure { err ->
                    _authError.value = err.localizedMessage ?: "Erro ao importar texto M3U."
                }
            _isLoading.value = false
        }
    }

    fun activateSavedSession(session: SavedSessionEntity) {
        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null
            repository.refreshActiveSession(session)
                .onSuccess { _feedbackMessage.value = "Conectado como ${session.profileName}" }
                .onFailure { err -> _authError.value = err.localizedMessage ?: "Falha ao reconectar perfil." }
            _isLoading.value = false
        }
    }

    fun deleteSavedSession(sessionId: String) {
        viewModelScope.launch {
            repository.deleteSavedSession(sessionId)
        }
    }

    fun refreshCatalog() {
        val current = activeSession.value ?: return
        viewModelScope.launch {
            _isLoading.value = true
            repository.refreshActiveSession(current)
                .onSuccess { _feedbackMessage.value = "Catálogo atualizado com sucesso!" }
                .onFailure { err -> _feedbackMessage.value = err.localizedMessage ?: "Erro ao atualizar catálogo." }
            _isLoading.value = false
        }
    }

    fun logout() {
        viewModelScope.launch {
            _activePlaybackItem.value = null
            _selectedSeriesForEpisodes.value = null
            _searchQuery.value = ""
            _selectedCategory.value = "Todas"
            repository.logout()
        }
    }

    fun startPlayback(item: MediaItemEntity) {
        _activePlaybackItem.value = item
    }

    fun stopPlayback() {
        _activePlaybackItem.value = null
    }

    fun openSeriesEpisodes(seriesItem: MediaItemEntity) {
        _selectedSeriesForEpisodes.value = seriesItem
        val current = activeSession.value
        viewModelScope.launch {
            if (current?.authMode == "xui_one") {
                _seriesEpisodes.value = UiState.Loading
                repository.loadSeriesEpisodes(current, seriesItem)
                    .onSuccess { eps -> _seriesEpisodes.value = UiState.Success(eps) }
                    .onFailure { err ->
                        _seriesEpisodes.value = UiState.Error(err.localizedMessage ?: "Erro ao carregar episódios.")
                    }
            } else {
                val localEps = allMediaUnfiltered.value.filter {
                    it.mediaType == "series" &&
                        (it.seriesName.equals(seriesItem.seriesName.ifBlank { seriesItem.title }, ignoreCase = true) ||
                            it.id == seriesItem.id)
                }.sortedWith(compareBy({ it.seasonNumber }, { it.episodeNumber }))
                _seriesEpisodes.value = UiState.Success(localEps.ifEmpty { listOf(seriesItem) })
            }
        }
    }

    fun closeSeriesEpisodes() {
        _selectedSeriesForEpisodes.value = null
    }

    fun toggleFavorite(item: MediaItemEntity, currentlyFavorite: Boolean) {
        viewModelScope.launch {
            repository.toggleFavorite(item, currentlyFavorite)
            _feedbackMessage.value = if (currentlyFavorite) "Removido dos favoritos." else "Salvo nos favoritos."
        }
    }
}
