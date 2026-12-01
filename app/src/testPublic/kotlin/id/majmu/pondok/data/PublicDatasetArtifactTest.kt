package id.majmu.pondok.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Memeriksa artefak turunan yang benar-benar dihasilkan derivePublicDataset.
 * Dijalankan hanya pada varian publik; path diberikan Gradle lewat system property.
 */
class PublicDatasetArtifactTest {

    private val derivedFile: File? = System.getProperty("majmu.public.dataset")
        ?.let { File(it) }
        ?.takeIf { it.isFile }

    private fun derived(): MajmuDataset {
        val file = requireNotNull(derivedFile) {
            "Artefak publik belum dibuat. Jalankan dengan varian public dan daftar persetujuan yang sah."
        }
        return MajmuJson.decode(file.readBytes())
    }

    private fun approvalsFile(): File {
        // Gradle meneruskan berkas persetujuan yang benar-benar dipakai build.
        val fromProperty = System.getProperty("majmu.approvals.file")?.let { File(it) }
        return fromProperty?.takeIf { it.isFile } ?: TestDataset.approvalsJson
    }

    @Test
    fun `turunan hanya memuat entri yang disetujui`() {
        val dataset = derived()
        val approved = Approvals.read(approvalsFile()).entries.toSet()
        assertTrue("Daftar persetujuan kosong", approved.isNotEmpty())
        assertEquals(approved, dataset.entries.map { it.id }.toSet())
    }

    @Test
    fun `turunan tidak memuat original_documents`() {
        assertTrue(derived().originalDocuments.isEmpty())
        val text = requireNotNull(derivedFile).readText(Charsets.UTF_8)
        val obj = kotlinx.serialization.json.Json.parseToJsonElement(text)
            as kotlinx.serialization.json.JsonObject
        assertFalse(obj.containsKey("original_documents"))
    }

    @Test
    fun `ringkasan turunan sesuai isinya`() {
        val dataset = derived()
        val summary = requireNotNull(dataset.summary)
        assertEquals(dataset.entries.size, summary.entryCount)
        assertEquals(dataset.entries.sumOf { it.segments.size }, summary.segmentCount)
        assertEquals(
            dataset.entries.groupingBy { it.status ?: "tanpa-status" }.eachCount(),
            summary.entryStatusCounts,
        )
    }

    @Test
    fun `sumber hanya yang relevan beserta atribusinya`() {
        val dataset = derived()
        val referenced = buildSet {
            dataset.entries.forEach { entry ->
                addAll(entry.sourceIds)
                entry.segments.forEach { addAll(it.sourceIds) }
            }
        }
        assertEquals(referenced, dataset.sources.map { it.id }.toSet())
        dataset.sources.forEach { source ->
            assertTrue(source.title.isNotBlank())
            assertTrue(source.url.startsWith("http"))
        }
        if (Catalog.TANZIL_SOURCE_ID in referenced) {
            val tanzil = dataset.sources.first { it.id == Catalog.TANZIL_SOURCE_ID }
            assertNotNull(tanzil.copyrightNotice)
            assertTrue(tanzil.copyrightNotice!!.contains("PLEASE DO NOT REMOVE OR CHANGE THIS COPYRIGHT BLOCK"))
        }
    }

    @Test
    fun `teks Arab entri disetujui identik dengan sumber`() {
        val source = TestDataset.dataset()
        val derived = derived()
        derived.entries.forEach { entry ->
            val original = source.entries.first { it.id == entry.id }
            assertEquals(original.segments.size, entry.segments.size)
            original.segments.zip(entry.segments).forEach { (expected, actual) ->
                assertEquals(expected.id, actual.id)
                assertEquals(expected.arabic, actual.arabic)
                assertEquals(expected.nameAr, actual.nameAr)
                assertEquals(expected.variants, actual.variants)
            }
        }
    }

    @Test
    fun `versi dataset dipertahankan`() {
        assertEquals("1.0.0", derived().schemaVersion)
    }
}

/** Pembaca daftar persetujuan sederhana untuk pengujian. */
private object Approvals {
    data class Value(val datasetVersion: String, val entries: List<String>)

    fun read(file: File): Value {
        val text = file.readText(Charsets.UTF_8)
        val version = Regex("\"dataset_version\"\\s*:\\s*\"([^\"]*)\"").find(text)!!.groupValues[1]
        val entriesBlock = Regex("\"entries\"\\s*:\\s*\\[(.*?)]", RegexOption.DOT_MATCHES_ALL)
            .find(text)!!.groupValues[1]
        val entries = Regex("\"([^\"]+)\"").findAll(entriesBlock).map { it.groupValues[1] }.toList()
        return Value(version, entries)
    }
}
