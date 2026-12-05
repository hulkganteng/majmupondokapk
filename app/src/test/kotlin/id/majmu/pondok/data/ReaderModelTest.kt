package id.majmu.pondok.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Penanda pengulangan dan varian pada layar baca. */
class ReaderModelTest {

    @Test
    fun `yasin punya 83 ayat plus basmalah terpisah`() {
        val yasin = TestDataset.entry("yasin")
        val basmalah = yasin.segments.first { it.kind == "formula" }
        assertEquals("Basmalah", basmalah.titleId)
        assertNull(basmalah.ayah)

        val ayahs = yasin.segments.filter { it.kind == "ayah" }
        assertEquals(83, ayahs.size)
        assertEquals((1..83).toList(), ayahs.map { it.ayah })
        assertEquals("yasin-001", yasin.segments.first().id)
        assertEquals("yasin-084", yasin.segments.last().id)
    }

    @Test
    fun `repeat segmen ditandai tanpa menggandakan segmen`() {
        val tahlil = TestDataset.entry("tahlil")
        val displays = buildSegmentDisplays(tahlil, markTashih = false)

        assertEquals(tahlil.segments.size, displays.size)
        val tahlil100 = displays.first { it.segment.id == "tahlil-027" }
        assertEquals("Dibaca 100 kali", tahlil100.repeatLabel)
        assertEquals(1, displays.count { it.segment.id == "tahlil-027" })
    }

    @Test
    fun `rangkaian ayat bertanda grup ditandai sekali di awal`() {
        val amaliyah = TestDataset.entry("amaliyah-pondok")
        assertEquals(
            listOf(RepeatGroup(id = "amaliyah-laqodja", repeat = 7), RepeatGroup(id = "amaliyah-anam", repeat = 3)),
            amaliyah.repeatGroups,
        )

        val displays = buildSegmentDisplays(amaliyah, markTashih = false)
        val laqodja = displays.filter { it.segment.repeatGroup == "amaliyah-laqodja" }

        assertEquals(2, laqodja.size)
        assertEquals("Rangkaian dibaca 7 kali", laqodja.first().groupRepeatLabel)
        // Penanda hanya di awal rangkaian, tidak diulang pada tiap ayat.
        assertTrue(laqodja.drop(1).all { it.groupRepeatLabel == null })
        // Pengulangan grup tidak diterapkan per ayat.
        assertTrue(laqodja.all { it.repeatLabel == null })
        // Segmen tidak digandakan.
        assertEquals(1, displays.count { it.segment.id == "amaliyah-pondok-001" })
        assertEquals("amaliyah-pondok-001", laqodja.first().segment.id)
        assertEquals("amaliyah-pondok-002", laqodja.last().segment.id)
    }

    @Test
    fun `salat jenazah memakai teks segmen sebagai bawaan dan alternatif apa adanya`() {
        val salatJenazah = TestDataset.entry("salat-jenazah")
        val niat = salatJenazah.segments.first { it.id == "salat-jenazah-001" }
        assertEquals("male-follower", niat.defaultVariant)
        assertEquals(3, niat.variants.size)

        val options = buildVariantOptions(niat)
        assertEquals(4, options.size)
        assertNull(options.first().id)
        assertEquals(niat.arabic, options.first().arabic)

        // ID bawaan tidak wajib ada di array variants.
        assertFalse(niat.variants.any { it.id == niat.defaultVariant })

        val female = options.first { it.id == "female-follower" }
        assertEquals(
            niat.variants.first { it.id == "female-follower" }.arabic,
            female.arabic,
        )
        assertEquals("Jenazah perempuan, makmum", female.label)

        assertEquals(female.arabic, arabicFor(niat, "female-follower"))
        assertEquals(niat.arabic, arabicFor(niat, null))
        // Varian tidak dikenal kembali ke teks bawaan, tidak dikarang.
        assertEquals(niat.arabic, arabicFor(niat, "tidak-ada"))
    }

    @Test
    fun `doa untuk mayit bisa berganti varian`() {
        val mayit = TestDataset.entry("doa-mayit")
        val variansSegments = mayit.segments.filter { it.defaultVariant != null }
        assertEquals(listOf("doa-mayit-003", "doa-mayit-004"), variansSegments.map { it.id })

        variansSegments.forEach { segment ->
            assertEquals("male", segment.defaultVariant)
            val options = buildVariantOptions(segment)
            assertEquals(2, options.size)
            assertEquals("Jenazah perempuan", options.last().label)
            assertNotNull(segment.arabic)
            assertTrue(segment.arabic != options.last().arabic)
            // Teks alternatif dipakai apa adanya, tanpa perubahan.
            assertEquals(segment.variants.single().arabic, options.last().arabic)
        }
    }

    @Test
    fun `segmen tanpa default_variant tidak menampilkan pemilih`() {
        val dhuha = TestDataset.entry("dhuha")
        val displays = buildSegmentDisplays(dhuha, markTashih = false)
        assertTrue(displays.all { it.variantOptions.isEmpty() })
        assertTrue(displays.all { it.repeatLabel == null })
        assertTrue(displays.all { it.groupRepeatLabel == null })
    }

    @Test
    fun `status review ditandai hanya pada build internal`() {
        val hajat = TestDataset.entry("hajat")
        val internal = buildSegmentDisplays(hajat, markTashih = true)
        val publik = buildSegmentDisplays(hajat, markTashih = false)

        val reviewIds = hajat.segments.filter { it.status == "review" }.map { it.id }.toSet()
        assertTrue(reviewIds.isNotEmpty())
        assertEquals(reviewIds, internal.filter { it.showTashih }.map { it.segment.id }.toSet())
        assertTrue(publik.none { it.showTashih })
    }

    @Test
    fun `blok struktural tanpa status bukan tanda persetujuan`() {
        val burdah = TestDataset.entry("qasidah-burdah")
        val withoutStatus = burdah.segments.filter { it.status == null }
        assertTrue(withoutStatus.isNotEmpty())
        assertTrue(withoutStatus.none { needsTashih(it.status) })

        val displays = buildSegmentDisplays(burdah, markTashih = true)
        assertTrue(displays.filter { it.segment.status == null }.none { it.showTashih })
    }

    @Test
    fun `segmen tanpa teks tetap dipertahankan sebagai penanda struktural`() {
        val placeholder = Segment(
            id = "placeholder-dot",
            kind = "translation",
            textId = ".",
        )
        val entry = Entry(
            id = "test-entry",
            titleId = "Uji",
            category = "qasidah",
            segments = listOf(placeholder),
        )
        val displays = buildSegmentDisplays(entry, markTashih = false)
        assertEquals(1, displays.size)
        // Segmen kosong tidak dirender sebagai teks, tapi urutan tidak berubah.
        assertFalse(placeholder.isRenderable())
    }

    @Test
    fun `teks Arab tidak diubah saat dipilih varian`() {
        val salat = TestDataset.entry("salat-jenazah")
        salat.segments.forEach { segment ->
            segment.arabic?.let { arabic ->
                assertEquals(arabic, arabicFor(segment, null))
            }
            segment.variants.forEach { variant ->
                assertEquals(variant.arabic, arabicFor(segment, variant.id))
            }
        }
    }
}
