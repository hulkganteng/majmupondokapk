package id.majmu.pondok.data.qasidah

import android.content.Context
import id.majmu.pondok.R
import id.majmu.pondok.data.MajmuJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Normalizer

class QasidahRepository(private val context: Context) {

    @Volatile
    private var cachedDataset: QasidahDataset? = null

    suspend fun getDataset(): Result<QasidahDataset> = withContext(Dispatchers.IO) {
        runCatching {
            cachedDataset?.let { return@runCatching it }
            val rawText = context.resources.openRawResource(R.raw.qasidah_nu_rapi)
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
            val parsed = parseQasidahDataset(rawText)
            cachedDataset = parsed
            parsed
        }
    }

    suspend fun getQasidahById(id: Int): Result<QasidahDetailResult> = getDataset().mapCatching { dataset ->
        val index = dataset.qasidah.indexOfFirst { it.id == id }
        if (index < 0) error("Qasidah dengan ID $id tidak ditemukan.")
        val item = dataset.qasidah[index]
        val prevId = dataset.qasidah.getOrNull(index - 1)?.id
        val nextId = dataset.qasidah.getOrNull(index + 1)?.id
        val temaMap = dataset.tema.associateBy { it.slug }
        val temaLabels = item.tema.map { slug -> temaMap[slug]?.nama ?: slug }
        QasidahDetailResult(
            item = item,
            temaLabels = temaLabels,
            metadata = dataset.metadata,
            prevId = prevId,
            nextId = nextId,
        )
    }

    companion object {
        fun parseQasidahDataset(rawJson: String): QasidahDataset =
            MajmuJson.format.decodeFromString(QasidahDataset.serializer(), rawJson)

        fun filterQasidah(
            items: List<QasidahItem>,
            temaMap: Map<String, String>,
            query: String,
            selectedTemaSlug: String?,
            favoritesOnly: Boolean,
            favoriteIds: Set<Int>,
        ): List<QasidahItem> {
            val normalizedQuery = normalizeSearchText(query)
            return items.filter { item ->
                val matchesFavorite = !favoritesOnly || item.id in favoriteIds
                val matchesTema = selectedTemaSlug == null || selectedTemaSlug in item.tema
                val matchesQuery = normalizedQuery.isEmpty() || matchesQasidahQuery(item, temaMap, normalizedQuery)
                matchesFavorite && matchesTema && matchesQuery
            }
        }

        private fun matchesQasidahQuery(
            item: QasidahItem,
            temaMap: Map<String, String>,
            normalizedQuery: String,
        ): Boolean {
            if (normalizeSearchText(item.judul).contains(normalizedQuery)) return true
            if (item.judulArab.contains(normalizedQuery)) return true
            if (item.alias.any { normalizeSearchText(it).contains(normalizedQuery) }) return true
            if (item.tema.any { slug -> normalizeSearchText(temaMap[slug] ?: slug).contains(normalizedQuery) }) {
                return true
            }
            if (item.id.toString() == normalizedQuery) return true
            return false
        }

        internal fun normalizeSearchText(input: String): String {
            val trimmed = input.trim().lowercase()
            if (trimmed.isEmpty()) return ""
            val decomposed = Normalizer.normalize(trimmed, Normalizer.Form.NFD)
            return decomposed
                .replace(Regex("\\p{Mn}+"), "")
                .replace(Regex("['’‘`´-]"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
        }
    }
}

data class QasidahDetailResult(
    val item: QasidahItem,
    val temaLabels: List<String>,
    val metadata: QasidahMetadata,
    val prevId: Int?,
    val nextId: Int?,
)
