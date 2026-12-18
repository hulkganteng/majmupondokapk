package id.majmu.pondok.data

import id.majmu.pondok.data.qasidah.QasidahRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class QasidahParsingTest {

    private fun loadBundledDataset() = run {
        val projectDir = File(System.getProperty("majmu.project.dir") ?: ".")
        val rawFile = File(projectDir, "app/src/main/res/raw/qasidah_nu_rapi.json")
        assertTrue("qasidah_nu_rapi.json harus ada", rawFile.isFile)
        QasidahRepository.parseQasidahDataset(rawFile.readText(Charsets.UTF_8))
    }

    @Test
    fun `dataset 459 qasidah terurai lengkap dengan tema dan bait`() {
        val dataset = loadBundledDataset()
        assertEquals(459, dataset.metadata.totalQasidah)
        assertEquals(459, dataset.qasidah.size)
        assertEquals(12, dataset.tema.size)
        assertEquals(4704, dataset.qasidah.sumOf { it.bait.size })

        val first = dataset.qasidah.first()
        assertEquals(1, first.id)
        assertEquals("Abatah", first.judul)
        assertEquals(16, first.bait.size)

        val jenisSet = dataset.qasidah.flatMap { it.bait }.map { it.jenis }.toSet()
        assertTrue("bait" in jenisSet)
        assertTrue("prosa" in jenisSet)
        assertTrue("subjudul" in jenisSet)
    }

    @Test
    fun `pencarian qasidah mendukung judul, alias, tema, dan favorit`() {
        val dataset = loadBundledDataset()
        val temaMap = dataset.tema.associate { it.slug to it.nama }

        val byAlias = QasidahRepository.filterQasidah(
            items = dataset.qasidah,
            temaMap = temaMap,
            query = "Abatahu",
            selectedTemaSlug = null,
            favoritesOnly = false,
            favoriteIds = emptySet(),
        )
        assertTrue(byAlias.any { it.slug == "abatah" })

        val byTema = QasidahRepository.filterQasidah(
            items = dataset.qasidah,
            temaMap = temaMap,
            query = "",
            selectedTemaSlug = "keluarga",
            favoritesOnly = false,
            favoriteIds = emptySet(),
        )
        assertEquals(12, byTema.size)

        val byFav = QasidahRepository.filterQasidah(
            items = dataset.qasidah,
            temaMap = temaMap,
            query = "",
            selectedTemaSlug = null,
            favoritesOnly = true,
            favoriteIds = setOf(1, 4),
        )
        assertEquals(listOf(1, 4), byFav.map { it.id })
    }
}
