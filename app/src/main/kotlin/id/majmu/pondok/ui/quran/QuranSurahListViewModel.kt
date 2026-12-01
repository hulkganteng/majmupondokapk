package id.majmu.pondok.ui.quran

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import id.majmu.pondok.AppContainer
import id.majmu.pondok.data.quran.QuranRepository
import id.majmu.pondok.data.quran.SurahSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class QuranSurahListUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val query: String = "",
    val tempatFilter: String? = null, // null = semua, "Mekah", "Madinah"
    val surahs: List<SurahSummary> = emptyList(),
)

class QuranSurahListViewModel(
    private val repository: QuranRepository,
) : ViewModel() {

    private val isLoading = MutableStateFlow(true)
    private val error = MutableStateFlow<String?>(null)
    private val allSurahs = MutableStateFlow<List<SurahSummary>>(emptyList())
    private val query = MutableStateFlow("")
    private val tempatFilter = MutableStateFlow<String?>(null)

    val uiState: StateFlow<QuranSurahListUiState> = combine(
        isLoading,
        error,
        allSurahs,
        query,
        tempatFilter,
    ) { loading, err, list, q, filter ->
        val trimmed = q.trim().lowercase()
        val filtered = list.filter { surah ->
            val matchesFilter = filter == null || surah.tempatTurun.equals(filter, ignoreCase = true)
            val matchesQuery = trimmed.isEmpty() ||
                surah.namaLatin.lowercase().contains(trimmed) ||
                surah.arti.lowercase().contains(trimmed) ||
                surah.nomor.toString() == trimmed
            matchesFilter && matchesQuery
        }
        QuranSurahListUiState(
            isLoading = loading,
            errorMessage = err,
            query = q,
            tempatFilter = filter,
            surahs = filtered,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = QuranSurahListUiState(),
    )

    init {
        load(forceRefresh = false)
    }

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun onTempatFilterChange(filter: String?) {
        tempatFilter.value = filter
    }

    fun retry() = load(forceRefresh = true)

    private fun load(forceRefresh: Boolean) {
        viewModelScope.launch {
            isLoading.value = true
            error.value = null
            repository.getSurahList(forceRefresh).fold(
                onSuccess = {
                    allSurahs.value = it
                    isLoading.value = false
                },
                onFailure = { e ->
                    error.value = e.message ?: "Gagal memuat daftar surat Al-Qur'an."
                    isLoading.value = false
                },
            )
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { QuranSurahListViewModel(container.quranRepository) }
        }
    }
}
