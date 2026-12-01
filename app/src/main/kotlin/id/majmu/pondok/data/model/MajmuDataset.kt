package id.majmu.pondok.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Model dataset Majmu, mengikuti struktur majmu.json v1.0.0.
 * Semua field opsional diberi nilai bawaan agar blok struktural yang tidak
 * memiliki status/sumber tetap dapat dibaca.
 */
@Serializable
data class MajmuDataset(
    @SerialName("schema_version") val schemaVersion: String,
    val dataset: String? = null,
    val language: String? = null,
    @SerialName("arabic_direction") val arabicDirection: String? = null,
    @SerialName("generated_date") val generatedDate: String? = null,
    @SerialName("input_archive") val inputArchive: String? = null,
    val summary: DatasetSummary? = null,
    @SerialName("status_definitions_id") val statusDefinitions: Map<String, String> = emptyMap(),
    @SerialName("display_fields_id") val displayFields: Map<String, String> = emptyMap(),
    val sources: List<Source> = emptyList(),
    val entries: List<Entry> = emptyList(),
    /** Hanya untuk audit internal; tidak pernah ditampilkan dan tidak ikut build publik. */
    @SerialName("original_documents") val originalDocuments: Map<String, List<String>> = emptyMap(),
)

@Serializable
data class DatasetSummary(
    @SerialName("entry_count") val entryCount: Int = 0,
    @SerialName("segment_count") val segmentCount: Int = 0,
    @SerialName("entry_status_counts") val entryStatusCounts: Map<String, Int> = emptyMap(),
)

@Serializable
data class Source(
    val id: String,
    val publisher: String,
    val title: String,
    val url: String,
    @SerialName("license_url") val licenseUrl: String? = null,
    @SerialName("download_url") val downloadUrl: String? = null,
    @SerialName("copyright_notice") val copyrightNotice: String? = null,
    @SerialName("usage_id") val usageId: String? = null,
)

@Serializable
data class Entry(
    val id: String,
    @SerialName("title_id") val titleId: String,
    val category: String,
    @SerialName("original_filename") val originalFilename: String? = null,
    @SerialName("source_ids") val sourceIds: List<String> = emptyList(),
    val status: String? = null,
    val segments: List<Segment> = emptyList(),
    @SerialName("editorial_notes_id") val editorialNotes: List<String> = emptyList(),
    @SerialName("repeat_groups") val repeatGroups: List<RepeatGroup> = emptyList(),
)

@Serializable
data class RepeatGroup(
    val id: String,
    val repeat: Int,
)

@Serializable
data class Segment(
    val id: String,
    val kind: String,
    val arabic: String? = null,
    @SerialName("name_ar") val nameAr: String? = null,
    @SerialName("title_id") val titleId: String? = null,
    @SerialName("text_id") val textId: String? = null,
    val status: String? = null,
    @SerialName("source_ids") val sourceIds: List<String> = emptyList(),
    val repeat: Int? = null,
    @SerialName("repeat_group") val repeatGroup: String? = null,
    @SerialName("default_variant") val defaultVariant: String? = null,
    val variants: List<Variant> = emptyList(),
    val surah: Int? = null,
    val ayah: Int? = null,
    @SerialName("original_location") val originalLocation: String? = null,
    @SerialName("excerpt_position") val excerptPosition: String? = null,
    @SerialName("editorial_note_id") val editorialNote: String? = null,
)

@Serializable
data class Variant(
    val id: String,
    @SerialName("title_id") val titleId: String,
    val arabic: String,
)
