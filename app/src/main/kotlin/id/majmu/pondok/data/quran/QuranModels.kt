package id.majmu.pondok.data.quran

import kotlinx.serialization.Serializable

@Serializable
data class EquranListResponse(
    val code: Int = 200,
    val message: String = "",
    val data: List<SurahSummary> = emptyList(),
)

@Serializable
data class EquranDetailResponse(
    val code: Int = 200,
    val message: String = "",
    val data: SurahDetail? = null,
)

@Serializable
data class SurahSummary(
    val nomor: Int,
    val nama: String,
    val namaLatin: String,
    val jumlahAyat: Int,
    val tempatTurun: String,
    val arti: String,
    val deskripsi: String = "",
    val audioFull: Map<String, String> = emptyMap(),
)

@Serializable
data class SurahDetail(
    val nomor: Int,
    val nama: String,
    val namaLatin: String,
    val jumlahAyat: Int,
    val tempatTurun: String,
    val arti: String,
    val deskripsi: String = "",
    val audioFull: Map<String, String> = emptyMap(),
    val ayat: List<AyahItem> = emptyList(),
)

@Serializable
data class AyahItem(
    val nomorAyat: Int,
    val teksArab: String,
    val teksLatin: String = "",
    val teksIndonesia: String = "",
    val audio: Map<String, String> = emptyMap(),
)

enum class QuranReadingMode {
    TRANSLATION,
    MUSHAF,
}
