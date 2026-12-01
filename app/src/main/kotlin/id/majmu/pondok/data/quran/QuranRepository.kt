package id.majmu.pondok.data.quran

import android.content.Context
import android.util.Log
import id.majmu.pondok.R
import id.majmu.pondok.data.MajmuJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

class QuranRepository(private val context: Context) {

    private val cacheDir = File(context.cacheDir, "equran_v2").apply { mkdirs() }
    private val json = MajmuJson.format

    @Volatile
    private var cachedSurahs: List<SurahSummary>? = null
    private val cachedDetails = mutableMapOf<Int, SurahDetail>()

    suspend fun getSurahList(forceRefresh: Boolean = false): Result<List<SurahSummary>> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (!forceRefresh) {
                    cachedSurahs?.let { return@runCatching it }
                }
                val cacheFile = File(cacheDir, "surat_list.json")
                if (!forceRefresh && cacheFile.isFile && cacheFile.length() > 0L) {
                    runCatching {
                        val decoded = json.decodeFromString(
                            EquranListResponse.serializer(),
                            cacheFile.readText(Charsets.UTF_8),
                        )
                        if (decoded.data.isNotEmpty()) {
                            cachedSurahs = decoded.data
                            return@runCatching decoded.data
                        }
                    }
                }

                val networkResult = runCatching {
                    val body = fetchUrl("$BASE_URL/surat")
                    val decoded = json.decodeFromString(EquranListResponse.serializer(), body)
                    if (decoded.data.isEmpty()) error("Daftar surat dari EQuran.id kosong.")
                    cacheFile.writeText(body, Charsets.UTF_8)
                    cachedSurahs = decoded.data
                    decoded.data
                }
                networkResult.getOrElse { err ->
                    Log.w(TAG, "Network surat list failed, falling back to bundled raw index", err)
                    loadBundledSurahList()
                }
            }
        }

    private fun loadBundledSurahList(): List<SurahSummary> {
        val rawText = context.resources.openRawResource(R.raw.equran_surat_list)
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        val decoded = json.decodeFromString(EquranListResponse.serializer(), rawText)
        cachedSurahs = decoded.data
        return decoded.data
    }

    suspend fun getSurahDetail(nomor: Int, forceRefresh: Boolean = false): Result<SurahDetail> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (!forceRefresh) {
                    synchronized(cachedDetails) { cachedDetails[nomor] }?.let { return@runCatching it }
                }
                val cacheFile = File(cacheDir, "surat_$nomor.json")
                if (!forceRefresh && cacheFile.isFile && cacheFile.length() > 0L) {
                    runCatching {
                        val decoded = json.decodeFromString(
                            EquranDetailResponse.serializer(),
                            cacheFile.readText(Charsets.UTF_8),
                        )
                        decoded.data?.let { detail ->
                            if (detail.ayat.isNotEmpty()) {
                                synchronized(cachedDetails) { cachedDetails[nomor] = detail }
                                return@runCatching detail
                            }
                        }
                    }
                }

                val body = fetchUrl("$BASE_URL/surat/$nomor")
                val decoded = json.decodeFromString(EquranDetailResponse.serializer(), body)
                val detail = decoded.data ?: error("Data surat ke-$nomor tidak ditemukan.")
                cacheFile.writeText(body, Charsets.UTF_8)
                synchronized(cachedDetails) { cachedDetails[nomor] = detail }
                detail
            }.onFailure { err ->
                Log.e(TAG, "Failed to load surah $nomor", err)
            }
        }

    private fun fetchUrl(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36",
            )
        }
        return try {
            val status = conn.responseCode
            if (status !in 200..299) {
                val errBody = conn.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                error("HTTP $status dari EQuran.id${if (!errBody.isNullOrBlank()) ": ${errBody.take(120)}" else ""}")
            }
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        private const val TAG = "QuranRepository"
        private const val BASE_URL = "https://equran.id/api/v2"
    }
}
