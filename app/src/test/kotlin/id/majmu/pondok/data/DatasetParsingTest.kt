package id.majmu.pondok.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Parsing aset nyata: skema, jumlah, dan kelengkapan model. */
class DatasetParsingTest {

    private val dataset = TestDataset.dataset()

    @Test
    fun `skema dan jumlah sesuai dataset v1_0_0`() {
        assertEquals("1.0.0", dataset.schemaVersion)
        assertEquals(27, dataset.entries.size)
        assertEquals(1348, dataset.entries.sumOf { it.segments.size })
        assertEquals(35, dataset.sources.size)
        assertEquals("rtl", dataset.arabicDirection)
    }

    @Test
    fun `ringkasan dataset cocok dengan isi`() {
        val summary = requireNotNull(dataset.summary)
        assertEquals(dataset.entries.size, summary.entryCount)
        assertEquals(dataset.entries.sumOf { it.segments.size }, summary.segmentCount)
        assertEquals(
            dataset.entries.groupingBy { it.status ?: "tanpa-status" }.eachCount(),
            summary.entryStatusCounts,
        )
    }

    @Test
    fun `seluruh kind pada data terbaca`() {
        val kinds = dataset.entries.flatMap { entry -> entry.segments.map { it.kind } }.toSet()
        assertEquals(
            setOf(
                "verse", "ayah", "recitation", "name", "formula", "heading",
                "translation", "ayah_excerpt", "instruction", "related_ayah",
            ),
            kinds,
        )
    }

    @Test
    fun `field opsional boleh absen`() {
        val ratib = TestDataset.entry("ratib-al-haddad")
        val instruction = ratib.segments.first { it.kind == "instruction" }
        assertEquals(null, instruction.arabic)
        assertEquals(null, instruction.status)
        assertEquals(null, instruction.repeat)

        val burdahHeading = TestDataset.entry("qasidah-burdah").segments
            .first { it.id == "qasidah-burdah-004" }
        assertEquals(null, burdahHeading.arabic)
        assertEquals(null, burdahHeading.status)

        val noRepeatGroups = TestDataset.entry("yasin")
        assertTrue(noRepeatGroups.repeatGroups.isEmpty())
    }

    @Test
    fun `teks tampilan selalu berasal dari segmen entri`() {
        // original_documents hanya untuk audit: tidak ada jalur tampilan yang membacanya.
        val dataset = TestDataset.dataset()
        assertTrue(dataset.originalDocuments.isNotEmpty())
        dataset.entries.forEach { entry ->
            buildSegmentDisplays(entry, markTashih = true).forEach { display ->
                assertEquals(entry.segments.first { it.id == display.segment.id }, display.segment)
            }
        }
    }

    @Test
    fun `aset internal identik dengan majmu json di root`() {
        assertTrue("Aset internal hilang: ${TestDataset.assetJson.path}", TestDataset.assetJson.isFile)
        assertEquals(
            TestDataset.rootJson.readText(Charsets.UTF_8),
            TestDataset.assetJson.readText(Charsets.UTF_8),
        )
    }

    @Test
    fun `urutan entries dan segments dipertahankan`() {
        assertEquals(
            listOf(
                "dhuha", "hajat", "istikharah", "tahajud", "tarawih-witir",
                "nadzam-asmaul-husna", "maulid-dibai", "maulid-simthud-duror",
                "maulid-syaroful-anam", "mahallul-qiyam-dibai", "mahallul-qiyam-simthud-duror",
                "al-munfarijah", "qasidah-burdah",
                "ratib-al-haddad", "sayyidul-istighfar", "salat-jenazah", "yasin",
                "amaliyah-pondok", "asmaul-husna", "shalawat", "tahlil", "akhir-tahun",
                "awal-tahun", "doa-burdah", "asyura", "doa-mayit", "nisfu-syaban",
            ),
            dataset.entries.map { it.id },
        )
        val yasin = TestDataset.entry("yasin")
        assertEquals(
            (1..84).map { "yasin-%03d".format(it) },
            yasin.segments.map { it.id },
        )
    }
}
