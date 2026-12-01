package id.majmu.pondok.data

/**
 * Daftar persetujuan pengampu untuk build publik.
 *
 * Build publik hanya menampilkan entri yang tercantum di sini dan hanya bila
 * versi dataset cocok. Status "edited" atau "matched" bukan persetujuan.
 * Daftar bawaan kosong: belum ada izin rilis.
 */
data class ReleasePolicy(
    val publicOnly: Boolean,
    val approvedDatasetVersion: String,
    val approvedEntryIds: Set<String>,
) {

    fun allows(datasetVersion: String, entryId: String): Boolean =
        !publicOnly || (datasetVersion == approvedDatasetVersion && entryId in approvedEntryIds)

    fun filter(dataset: MajmuDataset): List<Entry> =
        dataset.entries.filter { allows(dataset.schemaVersion, it.id) }

    companion object {
        val INTERNAL = ReleasePolicy(
            publicOnly = false,
            approvedDatasetVersion = "",
            approvedEntryIds = emptySet(),
        )
    }
}
