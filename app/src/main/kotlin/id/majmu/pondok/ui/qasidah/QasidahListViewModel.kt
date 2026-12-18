package id.majmu.pondok.ui.qasidah

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import id.majmu.pondok.AppContainer
import id.majmu.pondok.data.PreferencesStore
import id.majmu.pondok.data.qasidah.QasidahDataset
import id.majmu.pondok.data.qasidah.QasidahItem
import id.majmu.pondok.data.qasidah.QasidahRepository
import id.majmu.pondok.data.qasidah.QasidahTema
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class QasidahListUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val query: String = "",
    val selectedTemaSlug: String? = null,
    val favoritesOnly: Boolean = false,
    val totalCount: Int = 0,
    val temaList: List<QasidahTema> = emptyList(),
    val temaLabelsBySlug: Map<String, String> = emptyMap(),
    val favoriteIds: Set<Int> = emptySet(),
    val items: List<QasidahItem> = emptyList(),
)

private data class ListFilterState(
    val query: String,
    val selectedTemaSlug: String?,
    val favoritesOnly: Boolean,
)

class QasidahListViewModel(
    private val repository: QasidahRepository,
    private val preferences: PreferencesStore,
) : ViewModel() {

    private val isLoading = MutableStateFlow(true)
    private val error = MutableStateFlow<String?>(null)
    private val dataset = MutableStateFlow<QasidahDataset?>(null)
    private val query = MutableStateFlow("")
    private val selectedTemaSlug = MutableStateFlow<String?>(null)
    private val favoritesOnly = MutableStateFlow(false)

    private val filterState = combine(query, selectedTemaSlug, favoritesOnly) { q, tema, fav ->
        ListFilterState(query = q, selectedTemaSlug = tema, favoritesOnly = fav)
    }

    val uiState: StateFlow<QasidahListUiState> = combine(
        isLoading,
        error,
        dataset,
        filterState,
        preferences.preferences,
    ) { loading, err, data, filter, prefs ->
        val temaList = data?.tema.orEmpty()
        val temaMap = temaList.associate { it.slug to it.nama }
        val allItems = data?.qasidah.orEmpty()
        val filtered = QasidahRepository.filterQasidah(
            items = allItems,
            temaMap = temaMap,
            query = filter.query,
            selectedTemaSlug = filter.selectedTemaSlug,
            favoritesOnly = filter.favoritesOnly,
            favoriteIds = prefs.favoriteQasidahIds,
        )
        QasidahListUiState(
            isLoading = loading,
            errorMessage = err,
            query = filter.query,
            selectedTemaSlug = filter.selectedTemaSlug,
            favoritesOnly = filter.favoritesOnly,
            totalCount = allItems.size,
            temaList = temaList,
            temaLabelsBySlug = temaMap,
            favoriteIds = prefs.favoriteQasidahIds,
            items = filtered,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = QasidahListUiState(),
    )

    init {
        load()
    }

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun onSelectTema(slug: String?) {
        selectedTemaSlug.value = slug
        if (slug != null) {
            favoritesOnly.value = false
        }
    }

    fun onToggleFavoritesOnly(enabled: Boolean) {
        favoritesOnly.value = enabled
        if (enabled) {
            selectedTemaSlug.value = null
        }
    }

    fun onToggleFavorite(qasidahId: Int) {
        viewModelScope.launch {
            preferences.toggleQasidahFavorite(qasidahId)
        }
    }

    fun clearFilters() {
        query.value = ""
        selectedTemaSlug.value = null
        favoritesOnly.value = false
    }

    fun retry() = load()

    private fun load() {
        viewModelScope.launch {
            isLoading.value = true
            error.value = null
            repository.getDataset().fold(
                onSuccess = {
                    dataset.value = it
                    isLoading.value = false
                },
                onFailure = { e ->
                    error.value = e.message ?: "Gagal memuat dataset qasidah."
                    isLoading.value = false
                },
            )
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { QasidahListViewModel(container.qasidahRepository, container.preferences) }
        }
    }
}
