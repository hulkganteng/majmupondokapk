package id.majmu.pondok.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Uji posisi lanjut baca tanpa Android (meniru aturan resolveContinue). */
class ReadingPositionTest {

    private val catalogEntries = TestDataset.dataset().entries

    private fun resolve(entryId: String, segmentId: String?): Pair<Entry, String?>? {
        val entry = catalogEntries.firstOrNull { it.id == entryId } ?: return null
        val segment = segmentId?.let { id -> entry.segments.firstOrNull { it.id == id } }
        return entry to (segment?.id ?: entry.segments.firstOrNull()?.id)
    }

    @Test
    fun `posisi valid membuka segmen tersimpan`() {
        val result = resolve("ratib-al-haddad", "ratib-al-haddad-020")
        assertNotNull(result)
        assertEquals("ratib-al-haddad-020", result!!.second)
    }

    @Test
    fun `segmen hilang membuka dari awal entri`() {
        val result = resolve("ratib-al-haddad", "segmen-yang-tidak-ada")
        assertEquals("ratib-al-haddad-001", result!!.second)
    }

    @Test
    fun `entri tidak boleh tampil tidak dibuka`() {
        assertNull(resolve("entri-tidak-ada", null))
    }

    @Test
    fun `posisi tanpa segmen membuka segmen pertama`() {
        val result = resolve("yasin", null)
        assertEquals("yasin-001", result!!.second)
    }

    @Test
    fun `posisi pada entri yang tidak disetujui publik ditolak`() {
        val policy = ReleasePolicy(
            publicOnly = true,
            approvedDatasetVersion = "1.0.0",
            approvedEntryIds = setOf("dhuha"),
        )
        // Ratib ada di dataset tetapi belum disetujui.
        assertTrue(policy.allows("1.0.0", "dhuha"))
        assertTrue(!policy.allows("1.0.0", "ratib-al-haddad"))
        val visibleCatalog = policy.filter(TestDataset.dataset())
        assertNull(visibleCatalog.firstOrNull { it.id == "ratib-al-haddad" })
    }
}
