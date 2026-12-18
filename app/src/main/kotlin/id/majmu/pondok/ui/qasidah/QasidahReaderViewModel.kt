package id.majmu.pondok.ui.qasidah

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import id.majmu.pondok.AppContainer
import id.majmu.pondok.data.PreferencesStore
import id.majmu.pondok.data.UserPreferences
import id.majmu.pondok.data.qasidah.QasidahDetailResult
import id.majmu.pondok.data.qasidah.QasidahRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class QasidahReaderUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val detail: QasidahDetailResult? = null,
    val showLatin: Boolean = true,
    val showTerjemahan: Boolean = true,
    val isFavorite: Boolean = false,
    val arabicTextSizeSp: Float = UserPreferences.DEFAULT_ARABIC_TEXT_SIZE,
)

class QasidahReaderViewModel(
    private val qasidahId: Int,
    private val repository: QasidahRepository,
    private val preferences: PreferencesStore,
) : ViewModel() {

    private val isLoading = MutableStateFlow(true)
    private val error = MutableStateFlow<String?>(null)
    private val detail = MutableStateFlow<QasidahDetailResult?>(null)
    private val showLatin = MutableStateFlow(true)
    private val showTerjemahan = MutableStateFlow(true)

    val uiState: StateFlow<QasidahReaderUiState> = combine(
        isLoading,
        error,
        detail,
        showLatin,
        showTerjemahan,
        preferences.preferences,
    ) { values ->
        val loading = values[0] as Boolean
        val err = values[1] as String?
        val det = values[2] as QasidahDetailResult?
        val latin = values[3] as Boolean
        val terj = values[4] as Boolean
        val prefs = values[5] as UserPreferences
        QasidahReaderUiState(
            isLoading = loading,
            errorMessage = err,
            detail = det,
            showLatin = latin,
            showTerjemahan = terj,
            isFavorite = qasidahId in prefs.favoriteQasidahIds,
            arabicTextSizeSp = prefs.arabicTextSizeSp,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = QasidahReaderUiState(),
    )

    init {
        load()
    }

    fun onToggleLatin() {
        showLatin.value = !showLatin.value
    }

    fun onToggleTerjemahan() {
        showTerjemahan.value = !showTerjemahan.value
    }

    fun onToggleFavorite() {
        viewModelScope.launch {
            preferences.toggleQasidahFavorite(qasidahId)
        }
    }

    fun onArabicTextSizeChange(sizeSp: Float) {
        viewModelScope.launch {
            preferences.setArabicTextSize(sizeSp)
        }
    }

    fun retry() = load()

    private fun load() {
        viewModelScope.launch {
            isLoading.value = true
            error.value = null
            repository.getQasidahById(qasidahId).fold(
                onSuccess = {
                    detail.value = it
                    isLoading.value = false
                },
                onFailure = { e ->
                    error.value = e.message ?: "Gagal memuat qasidah."
                    isLoading.value = false
                },
            )
        }
    }

    companion object {
        fun factory(container: AppContainer, qasidahId: Int): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                QasidahReaderViewModel(
                    qasidahId = qasidahId,
                    repository = container.qasidahRepository,
                    preferences = container.preferences,
                )
            }
        }
    }
}
