package id.majmu.pondok.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Kebijakan rilis: penyaringan berdasarkan versi dataset dan ID entri. */
class ReleasePolicyTest {

    private val dataset = TestDataset.dataset()

    @Test
    fun `build internal menampilkan semua entri`() {
        assertEquals(28, ReleasePolicy.INTERNAL.filter(dataset).size)
        assertTrue(ReleasePolicy.INTERNAL.allows(dataset.schemaVersion, "yasin"))
        assertTrue(ReleasePolicy.INTERNAL.allows("versi-lain", "apa-saja"))
    }

    @Test
    fun `build publik tanpa persetujuan tidak menampilkan entri`() {
        val policy = ReleasePolicy(
            publicOnly = true,
            approvedDatasetVersion = "1.0.0",
            approvedEntryIds = emptySet(),
        )
        assertTrue(policy.filter(dataset).isEmpty())
        assertFalse(policy.allows("1.0.0", "yasin"))
    }

    @Test
    fun `hanya entri yang disetujui yang tampil`() {
        val policy = ReleasePolicy(
            publicOnly = true,
            approvedDatasetVersion = "1.0.0",
            approvedEntryIds = setOf("yasin", "dhuha"),
        )
        val visible = policy.filter(dataset)
        assertEquals(listOf("dhuha", "yasin"), visible.map { it.id })
        // Urutan dataset dipertahankan, bukan urutan daftar persetujuan.
        assertEquals(dataset.entries.filter { it.id in setOf("yasin", "dhuha") }, visible)
    }

    @Test
    fun `persetujuan untuk versi lain tidak berlaku`() {
        val policy = ReleasePolicy(
            publicOnly = true,
            approvedDatasetVersion = "0.9.0",
            approvedEntryIds = setOf("yasin"),
        )
        assertTrue(policy.filter(dataset).isEmpty())
        assertFalse(policy.allows(dataset.schemaVersion, "yasin"))
    }

    @Test
    fun `status edited dan matched bukan persetujuan`() {
        val policy = ReleasePolicy(
            publicOnly = true,
            approvedDatasetVersion = "1.0.0",
            approvedEntryIds = emptySet(),
        )
        val editedOrMatched = dataset.entries.filter { it.status == "edited" || it.status == "matched" }
        assertTrue(editedOrMatched.size >= 11)
        assertTrue(editedOrMatched.none { policy.allows(dataset.schemaVersion, it.id) })
    }

    @Test
    fun `entri review pun harus disetujui eksplisit`() {
        val reviewEntry = dataset.entries.first { it.status == "review" }
        val policy = ReleasePolicy(
            publicOnly = true,
            approvedDatasetVersion = "1.0.0",
            approvedEntryIds = setOf(reviewEntry.id),
        )
        assertEquals(listOf(reviewEntry.id), policy.filter(dataset).map { it.id })
    }

    @Test
    fun `sumber tidak relevan tidak ikut pada katalog terfilter`() {
        // Meniru pembentukan katalog: hanya sumber yang dirujuk entri terlihat.
        val policy = ReleasePolicy(
            publicOnly = true,
            approvedDatasetVersion = "1.0.0",
            approvedEntryIds = setOf("dhuha"),
        )
        val visible = policy.filter(dataset)
        val referenced = buildSet {
            visible.forEach { entry ->
                addAll(entry.sourceIds)
                entry.segments.forEach { addAll(it.sourceIds) }
            }
        }
        assertEquals(setOf("dhuha"), referenced)
        assertNull(dataset.sources.firstOrNull { it.id == "dhuha" }?.copyrightNotice)
    }
}
