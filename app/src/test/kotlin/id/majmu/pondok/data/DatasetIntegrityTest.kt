package id.majmu.pondok.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Keunikan ID dan integritas referensi silang. */
class DatasetIntegrityTest {

    private val dataset = TestDataset.dataset()

    @Test
    fun `ID entri unik`() {
        val ids = dataset.entries.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun `ID segmen unik di seluruh dataset`() {
        val ids = dataset.entries.flatMap { entry -> entry.segments.map { it.id } }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun `ID sumber unik`() {
        val ids = dataset.sources.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun `setiap source_ids entri dan segmen ada di sources`() {
        val known = dataset.sources.map { it.id }.toSet()
        val missing = buildList {
            dataset.entries.forEach { entry ->
                entry.sourceIds.filterNot { it in known }.forEach { add("${entry.id} -> $it") }
                entry.segments.forEach { segment ->
                    segment.sourceIds.filterNot { it in known }
                        .forEach { add("${segment.id} -> $it") }
                }
            }
        }
        assertTrue("Referensi sumber tidak dikenal: $missing", missing.isEmpty())
    }

    @Test
    fun `setiap sumber dirujuk minimal satu entri atau segmen`() {
        val referenced = buildSet {
            dataset.entries.forEach { entry ->
                addAll(entry.sourceIds)
                entry.segments.forEach { addAll(it.sourceIds) }
            }
        }
        val unused = dataset.sources.map { it.id }.filterNot { it in referenced }
        assertTrue("Sumber tidak pernah dirujuk: $unused", unused.isEmpty())
    }

    @Test
    fun `repeat_group menunjuk grup yang ada pada entri`() {
        val problems = buildList {
            dataset.entries.forEach { entry ->
                val groupIds = entry.repeatGroups.map { it.id }.toSet()
                entry.segments.forEach { segment ->
                    val groupId = segment.repeatGroup ?: return@forEach
                    if (groupId !in groupIds) add("${segment.id} -> $groupId")
                }
            }
        }
        assertTrue("repeat_group tidak ditemukan: $problems", problems.isEmpty())
    }

    @Test
    fun `setiap repeat_group dipakai oleh segmen`() {
        val problems = buildList {
            dataset.entries.forEach { entry ->
                val used = entry.segments.mapNotNull { it.repeatGroup }.toSet()
                entry.repeatGroups.filterNot { it.id in used }.forEach { add("${entry.id} -> ${it.id}") }
            }
        }
        assertTrue("Grup tanpa segmen: $problems", problems.isEmpty())
    }

    @Test
    fun `semua repeat positif`() {
        dataset.entries.forEach { entry ->
            entry.repeatGroups.forEach { group ->
                assertTrue("${entry.id}/${group.id} repeat=${group.repeat}", group.repeat > 0)
            }
            entry.segments.forEach { segment ->
                segment.repeat?.let { assertTrue("${segment.id} repeat=$it", it > 0) }
            }
        }
    }

    @Test
    fun `atribusi Tanzil lengkap dan tidak ditulis ulang`() {
        val tanzil = dataset.sources.first { it.id == Catalog.TANZIL_SOURCE_ID }
        assertEquals("Tanzil Project", tanzil.publisher)
        assertEquals("https://tanzil.net/", tanzil.url)
        assertEquals("https://tanzil.net/docs/Text_License", tanzil.licenseUrl)
        val notice = requireNotNull(tanzil.copyrightNotice)
        assertTrue(notice.startsWith("PLEASE DO NOT REMOVE OR CHANGE THIS COPYRIGHT BLOCK"))
        assertTrue(notice.contains("TERMS OF USE"))
        assertTrue(notice.contains("CHANGING IT IS NOT ALLOWED"))
        assertTrue(notice.contains("http://tanzil.net/updates/"))
    }

    @Test
    fun `sumber selalu punya judul penerbit dan tautan`() {
        dataset.sources.forEach { source ->
            assertTrue("${source.id} judul kosong", source.title.isNotBlank())
            assertTrue("${source.id} penerbit kosong", source.publisher.isNotBlank())
            assertTrue("${source.id} url kosong", source.url.startsWith("http"))
        }
    }
}
