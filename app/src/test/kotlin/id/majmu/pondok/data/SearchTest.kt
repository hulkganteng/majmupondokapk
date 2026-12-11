package id.majmu.pondok.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pencarian judul Indonesia dan alias terkurasi. */
class SearchTest {

    private val entries = TestDataset.dataset().entries

    private fun ids(query: String) = Search.entries(entries, query).map { it.id }

    @Test
    fun `pencarian tidak peka kapital`() {
        assertEquals(ids("yasin"), ids("YASIN"))
        assertEquals(ids("ratib"), ids("RaTiB"))
        assertTrue("yasin" in ids("YASIN"))
    }

    @Test
    fun `alias duha menemukan doa salat dhuha`() {
        assertTrue("dhuha" in ids("duha"))
        assertTrue("dhuha" in ids("Dhuha"))
        assertEquals("Doa Salat Dhuha", entries.first { it.id == "dhuha" }.titleId)
    }

    @Test
    fun `alias tidak mengganti judul asli`() {
        assertTrue("ratib-al-haddad" in ids("ratib haddad"))
        assertEquals("Ratib al-Haddad", entries.first { it.id == "ratib-al-haddad" }.titleId)
        // Judul tetap memakai ejaan dataset, bukan alias.
        assertFalse(entries.any { it.titleId == "Ratib Hadad" })
    }

    @Test
    fun `pencarian sebagian judul`() {
        assertTrue("salat-jenazah" in ids("jenazah"))
        assertTrue("doa-mayit" in ids("mayit"))
        assertTrue("qasidah-burdah" in ids("burdah"))
    }

    @Test
    fun `query kosong mengembalikan semua entri dengan urutan asli`() {
        assertEquals(entries.map { it.id }, ids(""))
        assertEquals(entries.map { it.id }, ids("   "))
    }

    @Test
    fun `query tanpa hasil mengembalikan daftar kosong`() {
        assertTrue(ids("zzzz-tidak-ada").isEmpty())
    }

    @Test
    fun `alias istighosah menemukan istighotsah`() {
        assertTrue("istighotsah" in ids("istighosah"))
        assertTrue("istighotsah" in ids("istighotsah"))
        assertEquals("Istighotsah", entries.first { it.id == "istighotsah" }.titleId)
    }

    @Test
    fun `pencarian tidak menyentuh isi teks Arab`() {
        // Cari potongan Arab tidak menemukan entri: pencarian hanya judul dan alias.
        assertTrue(ids("اللهم").isEmpty())
    }
}
