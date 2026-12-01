package id.majmu.pondok.data

import id.majmu.pondok.data.quran.EquranListResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class QuranParsingTest {

    @Test
    fun `daftar 114 surat equran v2 terurai dengan benar`() {
        val projectDir = File(System.getProperty("majmu.project.dir") ?: ".")
        val rawFile = File(projectDir, "app/src/main/res/raw/equran_surat_list.json")
        assertTrue("equran_surat_list.json harus ada", rawFile.isFile)

        val decoded = MajmuJson.format.decodeFromString(
            EquranListResponse.serializer(),
            rawFile.readText(Charsets.UTF_8),
        )
        assertEquals(114, decoded.data.size)
        assertEquals("Al-Fatihah", decoded.data.first().namaLatin)
        assertEquals("An-Nas", decoded.data.last().namaLatin)
    }
}
