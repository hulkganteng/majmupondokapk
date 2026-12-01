package id.majmu.pondok.ui.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import id.majmu.pondok.AppContainer
import id.majmu.pondok.data.Catalog
import id.majmu.pondok.data.Entry
import id.majmu.pondok.data.MajmuRepository
import id.majmu.pondok.data.PreferencesStore
import id.majmu.pondok.data.SegmentDisplay
import id.majmu.pondok.data.Source
import id.majmu.pondok.data.UserPreferences
import id.majmu.pondok.data.buildSegmentDisplays
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReaderUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    /** null bila entri tidak boleh dibuka (mis. belum disetujui pada build publik). */
    val entry: Entry? = null,
    val entryNotFound: Boolean = false,
    val segments: List<SegmentDisplay> = emptyList(),
    val entrySources: List<Source> = emptyList(),
    val editorialNotes: List<String> = emptyList(),
    val isFavorite: Boolean = false,
    val arabicTextSizeSp: Float = UserPreferences.DEFAULT_ARABIC_TEXT_SIZE,
    /** Pilihan varian per segmentId. */
    val variantSelection: Map<String, String?> = emptyMap(),
    val initialSegmentId: String? = null,
)

class ReaderViewModel(
    private val repository: MajmuRepository,
    private val preferences: PreferencesStore,
    private val entryId: String,
    private val requestedSegmentId: String?,
    private val markTashih: Boolean,
) : ViewModel() {

    private val loaded = MutableStateFlow<Loaded?>(null)
    private val loadError = MutableStateFlow<String?>(null)
    private val variantSelection = MutableStateFlow<Map<String, String?>>(emptyMap())

    val uiState: StateFlow<ReaderUiState> = combine(
        loaded,
        loadError,
        variantSelection,
        preferences.preferences,
    ) { current, error, variants, prefs ->
        val base = current
        if (base == null) {
            return@combine ReaderUiState(
                isLoading = error == null,
                errorMessage = error,
                arabicTextSizeSp = prefs.arabicTextSizeSp,
            )
        }
        ReaderUiState(
            isLoading = false,
            entry = base.entry,
            entryNotFound = base.entryNotFound,
            segments = base.segments,
            entrySources = base.entrySources,
            editorialNotes = base.entry.editorialNotes,
            isFavorite = base.entry.id in prefs.favoriteEntryIds,
            arabicTextSizeSp = prefs.arabicTextSizeSp,
            variantSelection = variants,
            initialSegmentId = base.initialSegmentId,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReaderUiState(),
    )

    init {
        load()
    }

    private fun load() {
        viewModelScope.launch {
            val result = repository.catalog()
            val catalog = result.getOrNull()
            if (catalog == null) {
                loadError.value = "Data bacaan tidak dapat dibaca dari aset aplikasi."
                return@launch
            }
            val entry = catalog.entry(entryId)
            if (entry == null) {
                // Entri tidak boleh tampil: jangan buka apa pun.
                loaded.value = Loaded(
                    entry = EMPTY_ENTRY,
                    segments = emptyList(),
                    entrySources = emptyList(),
                    entryNotFound = true,
                    initialSegmentId = null,
                )
                return@launch
            }
            loaded.value = Loaded(
                entry = entry,
                segments = buildSegmentDisplays(entry, markTashih),
                entrySources = catalog.sourcesOf(entry),
                entryNotFound = false,
                initialSegmentId = resolveStartSegment(catalog, entry),
            )
        }
    }

    /**
     * Segmen tersimpan dipakai bila masih ada; bila hilang, mulai dari awal entri.
     */
    private fun resolveStartSegment(catalog: Catalog, entry: Entry): String? {
        val requested = requestedSegmentId ?: return entry.segments.firstOrNull()?.id
        return entry.segments.firstOrNull { it.id == requested }?.id
            ?: entry.segments.firstOrNull()?.id
    }

    fun onToggleFavorite() {
        val current = loaded.value?.entry ?: return
        if (current.id.isBlank()) return
        viewModelScope.launch { preferences.toggleFavorite(current.id) }
    }

    fun onArabicTextSizeChange(sizeSp: Float) {
        viewModelScope.launch { preferences.setArabicTextSize(sizeSp) }
    }

    fun onVariantSelected(segmentId: String, variantId: String?) {
        variantSelection.update { it + (segmentId to variantId) }
    }

    fun onSegmentVisible(segmentId: String) {
        val entry = loaded.value?.entry ?: return
        if (entry.id.isBlank()) return
        viewModelScope.launch { preferences.savePosition(entry.id, segmentId) }
    }

    private data class Loaded(
        val entry: Entry,
        val segments: List<SegmentDisplay>,
        val entrySources: List<Source>,
        val entryNotFound: Boolean,
        val initialSegmentId: String?,
    )

    companion object {
        private val EMPTY_ENTRY = Entry(
            id = "",
            titleId = "",
            category = "",
            segments = emptyList(),
        )

        fun factory(
            container: AppContainer,
            entryId: String,
            segmentId: String?,
            markTashih: Boolean,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ReaderViewModel(container.repository, container.preferences, entryId, segmentId, markTashih)
            }
        }
    }
}
