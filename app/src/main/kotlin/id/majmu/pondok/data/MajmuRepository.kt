package id.majmu.pondok.data

import android.content.Context
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Hasil memuat katalog dari aset. */
sealed interface CatalogState {
    data object Loading : CatalogState
    data class Ready(val catalog: Catalog) : CatalogState
    data class Error(val message: String, val detail: String?) : CatalogState
}

/**
 * Katalog siap pakai: entri terurut seperti di dataset, sudah difilter
 * menurut kebijakan rilis, beserta indeks sumber.
 */
data class Catalog(
    val datasetVersion: String,
    val entries: List<Entry>,
    val sourcesById: Map<String, Source>,
    val categories: List<Pair<String, List<Entry>>>,
) {
    fun entry(entryId: String): Entry? = entries.firstOrNull { it.id == entryId }

    fun source(sourceId: String): Source? = sourcesById[sourceId]

    fun sourcesOf(entry: Entry): List<Source> = entry.sourceIds.mapNotNull { sourcesById[it] }

    fun sourcesOf(segment: Segment): List<Source> = segment.sourceIds.mapNotNull { sourcesById[it] }

    /** Sumber Tanzil wajib tampil utuh beserta copyright notice. */
    fun isTanzil(source: Source): Boolean = source.id == TANZIL_SOURCE_ID

    companion object {
        const val TANZIL_SOURCE_ID = "tanzil"
    }
}

/**
 * Sumber data tunggal untuk aplikasi. Parsing dilakukan sekali di dispatcher IO
 * lalu disimpan, sehingga berpindah layar tidak memicu parse ulang.
 */
class MajmuRepository(
    private val context: Context,
    private val policy: ReleasePolicy,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {

    private val loadLock = Mutex()

    @Volatile
    private var cache: Result<Catalog>? = null

    suspend fun catalog(): Result<Catalog> = loadLock.withLock {
        cache ?: withContext(ioDispatcher) { runCatching { buildCatalog() } }
            .also { cache = it }
    }

    /** Untuk pengujian: muat ulang dari aset. */
    suspend fun refresh(): Result<Catalog> = loadLock.withLock {
        cache = null
        withContext(ioDispatcher) { runCatching { buildCatalog() } }.also { cache = it }
    }

    private fun buildCatalog(): Catalog {
        val raw = context.assets.open(ASSET_NAME).use { it.readBytes() }
        val dataset = MajmuJson.decode(raw)

        val visibleEntries = policy.filter(dataset)
        val referencedSourceIds = buildSet {
            visibleEntries.forEach { entry ->
                addAll(entry.sourceIds)
                entry.segments.forEach { addAll(it.sourceIds) }
            }
        }
        val sourcesById = dataset.sources
            .filter { it.id in referencedSourceIds }
            .associateBy { it.id }

        return Catalog(
            datasetVersion = dataset.schemaVersion,
            entries = visibleEntries,
            sourcesById = sourcesById,
            categories = visibleEntries
                .groupBy { it.category }
                .map { (key, entries) -> key to entries },
        )
    }

    companion object {
        /** Build internal dan publik memakai nama aset yang sama. */
        const val ASSET_NAME = "majmu.json"
    }
}
