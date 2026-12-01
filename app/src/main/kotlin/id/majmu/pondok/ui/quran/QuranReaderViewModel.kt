package id.majmu.pondok.ui.quran

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import id.majmu.pondok.AppContainer
import id.majmu.pondok.data.PreferencesStore
import id.majmu.pondok.data.UserPreferences
import id.majmu.pondok.data.quran.QuranReadingMode
import id.majmu.pondok.data.quran.QuranRepository
import id.majmu.pondok.data.quran.SurahDetail
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class QuranReaderUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val surah: SurahDetail? = null,
    val mode: QuranReadingMode = QuranReadingMode.TRANSLATION,
    val showLatin: Boolean = false,
    val arabicTextSizeSp: Float = UserPreferences.DEFAULT_ARABIC_TEXT_SIZE,
)

class QuranReaderViewModel(
    private val repository: QuranRepository,
    private val preferences: PreferencesStore,
    private val surahNomor: Int,
) : ViewModel() {

    private val isLoading = MutableStateFlow(true)
    private val error = MutableStateFlow<String?>(null)
    private val surah = MutableStateFlow<SurahDetail?>(null)
    private val mode = MutableStateFlow(QuranReadingMode.TRANSLATION)
    private val showLatin = MutableStateFlow(false)

    val uiState: StateFlow<QuranReaderUiState> = combine(
        isLoading,
        error,
        surah,
        mode,
        showLatin,
        preferences.preferences,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val loading = values[0] as Boolean
        val err = values[1] as String?
        val detail = values[2] as SurahDetail?
        val readingMode = values[3] as QuranReadingMode
        val latin = values[4] as Boolean
        val prefs = values[5] as UserPreferences
        QuranReaderUiState(
            isLoading = loading,
            errorMessage = err,
            surah = detail,
            mode = readingMode,
            showLatin = latin,
            arabicTextSizeSp = prefs.arabicTextSizeSp,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = QuranReaderUiState(),
    )

    init {
        load(forceRefresh = false)
    }

    fun onModeChange(newMode: QuranReadingMode) {
        mode.value = newMode
    }

    fun onToggleLatin() {
        showLatin.value = !showLatin.value
    }

    fun onArabicTextSizeChange(sizeSp: Float) {
        viewModelScope.launch { preferences.setArabicTextSize(sizeSp) }
    }

    fun retry() = load(forceRefresh = true)

    private fun load(forceRefresh: Boolean) {
        viewModelScope.launch {
            isLoading.value = true
            error.value = null
            repository.getSurahDetail(surahNomor, forceRefresh).fold(
                onSuccess = {
                    surah.value = it
                    isLoading.value = false
                },
                onFailure = { e ->
                    error.value = e.message ?: "Gagal memuat surat Al-Qur'an."
                    isLoading.value = false
                },
            )
        }
    }

    companion object {
        fun factory(container: AppContainer, surahNomor: Int): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    QuranReaderViewModel(
                        repository = container.quranRepository,
                        preferences = container.preferences,
                        surahNomor = surahNomor,
                    )
                }
            }
    }
}
