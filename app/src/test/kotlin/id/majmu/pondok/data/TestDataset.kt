package id.majmu.pondok.data

import java.io.File

/** Akses berkas dataset nyata untuk pengujian regresi. */
object TestDataset {

    val projectRoot: File = File(
        requireNotNull(System.getProperty("majmu.project.dir")) {
            "System property majmu.project.dir belum diset oleh Gradle."
        },
    )

    val rootJson: File = File(projectRoot, "majmu.json")

    val assetJson: File = File(projectRoot, "app/src/internal/assets/majmu.json")

    val approvalsJson: File = File(projectRoot, "config/public_approvals.json")

    fun dataset(): MajmuDataset {
        check(rootJson.isFile) { "majmu.json tidak ditemukan di ${rootJson.path}" }
        return MajmuJson.decode(rootJson.readBytes())
    }

    fun entry(id: String): Entry = dataset().entries.first { it.id == id }
}
