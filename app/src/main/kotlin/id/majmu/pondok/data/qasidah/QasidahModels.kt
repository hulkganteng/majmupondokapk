package id.majmu.pondok.data.qasidah

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class QasidahDataset(
    val metadata: QasidahMetadata,
    val tema: List<QasidahTema> = emptyList(),
    val qasidah: List<QasidahItem> = emptyList(),
)

@Serializable
data class QasidahMetadata(
    val judul: String = "",
    val sumber: String = "",
    @SerialName("url_sumber") val urlSumber: String = "",
    @SerialName("tanggal_ambil") val tanggalAmbil: String = "",
    @SerialName("total_qasidah") val totalQasidah: Int = 0,
    @SerialName("total_bait") val totalBait: Int = 0,
    val catatan: List<String> = emptyList(),
)

@Serializable
data class QasidahTema(
    val slug: String,
    val nama: String,
    val jumlah: Int = 0,
)

@Serializable
data class QasidahItem(
    val id: Int,
    val slug: String,
    val judul: String,
    @SerialName("judul_arab") val judulArab: String = "",
    val alias: List<String> = emptyList(),
    val tema: List<String> = emptyList(),
    val keterangan: String? = null,
    @SerialName("jumlah_bait") val jumlahBait: Int = 0,
    val bait: List<QasidahBait> = emptyList(),
)

@Serializable
data class QasidahBait(
    val no: Int,
    val jenis: String = "bait",
    val arab: String,
    val latin: String? = null,
    val terjemahan: String? = null,
)
