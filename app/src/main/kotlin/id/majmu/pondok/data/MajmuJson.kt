package id.majmu.pondok.data

import kotlinx.serialization.json.Json

/**
 * Konfigurasi parsing dataset. Field opsional boleh absen; nilai yang tidak
 * dikenal diabaikan agar dataset versi lebih baru tidak membuat aplikasi gagal.
 */
object MajmuJson {

    val format: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
        coerceInputValues = true
    }

    fun decode(text: String): MajmuDataset = format.decodeFromString(MajmuDataset.serializer(), text)

    fun decode(bytes: ByteArray): MajmuDataset = decode(bytes.toString(Charsets.UTF_8))
}
