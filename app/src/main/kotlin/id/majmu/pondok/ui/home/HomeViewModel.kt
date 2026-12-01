package id.majmu.pondok.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import id.majmu.pondok.AppContainer
import id.majmu.pondok.data.Catalog
import id.majmu.pondok.data.CatalogState
import id.majmu.pondok.data.Entry
import id.majmu.pondok.data.MajmuRepository
import id.majmu.pondok.data.PreferencesStore
import id.majmu.pondok.data.ReadingPosition
import id.majmu.pondok.data.Search
import id.majmu.pondok.data.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Kartu Lanjut baca: entry dan segmen yang akan dibuka. */
data class ContinueReading(
    val entryId: String,
    val title: String,
    /** null berarti buka dari awal entri. */
    val segmentId: String?,
    val segmentLabel: String?,
)

data class HomeUiState(
    val catalogState: CatalogState = CatalogState.Loading,
    val query: String = "",
    val favorites: List<Entry> = emptyList(),
    val continueReading: ContinueReading? = null,
    val sections: List<HomeSection> = emptyList(),
    val isSearching: Boolean = false,
    val hasAnyEntry: Boolean = false,
)

data class HomeSection(
    val categoryKey: String,
    val label: String,
    val entries: List<Entry>,
)

class HomeViewModel(
    private val repository: MajmuRepository,
    private val preferences: PreferencesStore,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val catalogState = MutableStateFlow<CatalogState>(CatalogState.Loading)

    val uiState: StateFlow<HomeUiState> = combine(
        catalogState,
        query,
        preferences.preferences,
    ) { catalog, currentQuery, prefs ->
        buildState(catalog, currentQuery, prefs)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )

    init {
        loadCatalog()
    }

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun onToggleFavorite(entryId: String) {
        if (entryId.isBlank()) return
        viewModelScope.launch { preferences.toggleFavorite(entryId) }
    }

    fun retry() = loadCatalog()

    private fun loadCatalog() {
        viewModelScope.launch {
            catalogState.value = CatalogState.Loading
            val result = repository.catalog()
            catalogState.value = result.fold(
                onSuccess = { CatalogState.Ready(it) },
                onFailure = { error ->
                    CatalogState.Error(
                        message = "Data bacaan tidak dapat dibaca. Pastikan berkas majmu.json ada di aset aplikasi.",
                        detail = error.message,
                    )
                },
            )
        }
    }

    private fun buildState(
        state: CatalogState,
        currentQuery: String,
        prefs: UserPreferences,
    ): HomeUiState {
        val catalog = (state as? CatalogState.Ready)?.catalog
        if (catalog == null) {
            return HomeUiState(catalogState = state)
        }

        val visibleEntries = Search.entries(catalog.entries, currentQuery)
        val favorites = catalog.entries.filter { it.id in prefs.favoriteEntryIds }
        val sections = visibleEntries
            .groupBy { it.category }
            .map { (category, entries) ->
                HomeSection(
                    categoryKey = category,
                    label = id.majmu.pondok.data.CatalogLabels.categoryLabel(category),
                    entries = entries,
                )
            }

        return HomeUiState(
            catalogState = state,
            query = currentQuery,
            favorites = favorites,
            continueReading = resolveContinue(catalog, prefs.lastPosition),
            sections = sections,
            isSearching = currentQuery.isNotBlank(),
            hasAnyEntry = catalog.entries.isNotEmpty(),
        )
    }

    /**
     * Lanjut baca hanya untuk entri yang boleh tampil. Bila segmen tidak lagi
     * ada tetapi entri tersedia, posisi dikembalikan ke awal entri.
     */
    private fun resolveContinue(catalog: Catalog, position: ReadingPosition?): ContinueReading? {
        if (position == null) return null
        val entry = catalog.entry(position.entryId) ?: return null
        val segment = position.segmentId?.let { id -> entry.segments.firstOrNull { it.id == id } }
        return ContinueReading(
            entryId = entry.id,
            title = entry.titleId,
            segmentId = segment?.id,
            segmentLabel = segment?.titleId,
        )
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { HomeViewModel(container.repository, container.preferences) }
        }
    }
}
