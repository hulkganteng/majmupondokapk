package id.majmu.pondok.data

/** Satu pilihan bacaan pada segmen bervarian. */
data class VariantOption(
    /** null berarti teks bawaan di level segmen. */
    val id: String?,
    val label: String,
    val arabic: String?,
)

/** Segmen yang siap ditampilkan beserta penanda dan pilihan variannya. */
data class SegmentDisplay(
    val segment: Segment,
    val repeatLabel: String?,
    val groupRepeatLabel: String?,
    val variantOptions: List<VariantOption>,
    /** Sumber segmen yang tidak sudah tercakup sumber entri. */
    val extraSourceIds: List<String>,
    val showTashih: Boolean,
) {
    val isGroupStart: Boolean get() = groupRepeatLabel != null
}

const val DEFAULT_VARIANT_LABEL = "Teks bawaan naskah"

/**
 * Bangun daftar tampilan dengan urutan segmen apa adanya.
 *
 * - `repeat` menandai jumlah bacaan segmen itu sendiri.
 * - `repeat_group` ditandai sekali di awal rangkaian; segmen tidak digandakan
 *   dan pengulangan tidak diterapkan per ayat.
 * - Varian bawaan memakai `arabic` level segmen; ID bawaan tidak wajib ada di
 *   `variants`, dan alternatif diambil apa adanya dari data.
 */
fun buildSegmentDisplays(entry: Entry, markTashih: Boolean): List<SegmentDisplay> {
    val groupRepeats = entry.repeatGroups.associate { it.id to it.repeat }
    val markedGroups = mutableSetOf<String>()
    val entrySourceIds = entry.sourceIds.toSet()

    return entry.segments.map { segment ->
        val groupId = segment.repeatGroup
        val groupLabel = when {
            groupId == null -> null
            markedGroups.add(groupId) -> groupRepeats[groupId]?.let { "Rangkaian dibaca $it kali" }
            else -> null
        }

        SegmentDisplay(
            segment = segment,
            repeatLabel = segment.repeat?.takeIf { it > 0 }?.let { "Dibaca $it kali" },
            groupRepeatLabel = groupLabel,
            variantOptions = buildVariantOptions(segment),
            extraSourceIds = segment.sourceIds.filterNot { it in entrySourceIds },
            showTashih = markTashih && needsTashih(segment.status),
        )
    }
}

/**
 * Pilihan varian: teks bawaan segmen lebih dulu, lalu alternatif yang benar-benar
 * tersedia. Kombinasi yang tidak ada pada data tidak pernah dibuat.
 */
fun buildVariantOptions(segment: Segment): List<VariantOption> {
    if (segment.defaultVariant == null || segment.variants.isEmpty()) return emptyList()

    val defaultLabel = segment.variants.firstOrNull { it.id == segment.defaultVariant }?.titleId
        ?: DEFAULT_VARIANT_LABEL
    val options = mutableListOf(VariantOption(id = null, label = defaultLabel, arabic = segment.arabic))
    segment.variants
        .filter { it.id != segment.defaultVariant }
        .forEach { options += VariantOption(id = it.id, label = it.titleId, arabic = it.arabic) }
    return options
}

/** Teks Arab yang dipakai untuk pilihan varian tertentu. */
fun arabicFor(segment: Segment, variantId: String?): String? =
    if (variantId == null) segment.arabic
    else segment.variants.firstOrNull { it.id == variantId }?.arabic ?: segment.arabic

/** Segmen atau entri berstatus review ditandai "Perlu Tashih" pada build internal. */
fun needsTashih(status: String?): Boolean = status == "review"

/** Segmen yang punya sesuatu untuk ditampilkan. */
fun Segment.isRenderable(): Boolean {
    val hasArabic = !arabic.isNullOrBlank() || !nameAr.isNullOrBlank()
    val text = textId?.trim()
    // text_id "." adalah penanda kosong pada data, bukan teks untuk dibaca.
    val hasIndonesianText = !text.isNullOrBlank() && text != "."
    return hasArabic || hasIndonesianText || !titleId.isNullOrBlank()
}
