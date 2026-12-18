package id.majmu.pondok.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Posisi terakhir yang disimpan: entryId dan segmentId. */
data class ReadingPosition(
    val entryId: String,
    val segmentId: String?,
)

data class UserPreferences(
    val favoriteEntryIds: Set<String> = emptySet(),
    val favoriteQasidahIds: Set<Int> = emptySet(),
    val arabicTextSizeSp: Float = DEFAULT_ARABIC_TEXT_SIZE,
    val lastPosition: ReadingPosition? = null,
) {
    companion object {
        const val MIN_ARABIC_TEXT_SIZE = 22f
        const val MAX_ARABIC_TEXT_SIZE = 52f
        const val DEFAULT_ARABIC_TEXT_SIZE = 30f
    }
}

private val Context.preferencesDataStore: DataStore<Preferences> by preferencesDataStore(name = "majmu_preferences")

class PreferencesStore(private val context: Context) {

    private object Keys {
        val favorites = stringSetPreferencesKey("favorite_entry_ids")
        val qasidahFavorites = stringSetPreferencesKey("favorite_qasidah_ids")
        val arabicTextSize = floatPreferencesKey("arabic_text_size_sp")
        val lastEntryId = stringPreferencesKey("last_entry_id")
        val lastSegmentId = stringPreferencesKey("last_segment_id")
    }

    val preferences: Flow<UserPreferences> = context.preferencesDataStore.data.map { prefs ->
        val entryId = prefs[Keys.lastEntryId]
        UserPreferences(
            favoriteEntryIds = prefs[Keys.favorites].orEmpty(),
            favoriteQasidahIds = prefs[Keys.qasidahFavorites].orEmpty()
                .mapNotNull { it.toIntOrNull() }
                .toSet(),
            arabicTextSizeSp = prefs[Keys.arabicTextSize]
                ?.coerceIn(UserPreferences.MIN_ARABIC_TEXT_SIZE, UserPreferences.MAX_ARABIC_TEXT_SIZE)
                ?: UserPreferences.DEFAULT_ARABIC_TEXT_SIZE,
            lastPosition = entryId?.let { ReadingPosition(it, prefs[Keys.lastSegmentId]) },
        )
    }

    suspend fun toggleFavorite(entryId: String) {
        context.preferencesDataStore.edit { prefs ->
            val current = prefs[Keys.favorites].orEmpty()
            prefs[Keys.favorites] = if (entryId in current) current - entryId else current + entryId
        }
    }

    suspend fun toggleQasidahFavorite(qasidahId: Int) {
        val key = qasidahId.toString()
        context.preferencesDataStore.edit { prefs ->
            val current = prefs[Keys.qasidahFavorites].orEmpty()
            prefs[Keys.qasidahFavorites] = if (key in current) current - key else current + key
        }
    }

    suspend fun setArabicTextSize(sizeSp: Float) {
        val clamped = sizeSp.coerceIn(UserPreferences.MIN_ARABIC_TEXT_SIZE, UserPreferences.MAX_ARABIC_TEXT_SIZE)
        context.preferencesDataStore.edit { prefs -> prefs[Keys.arabicTextSize] = clamped }
    }

    suspend fun savePosition(entryId: String, segmentId: String?) {
        context.preferencesDataStore.edit { prefs ->
            prefs[Keys.lastEntryId] = entryId
            if (segmentId == null) {
                prefs.remove(Keys.lastSegmentId)
            } else {
                prefs[Keys.lastSegmentId] = segmentId
            }
        }
    }
}
