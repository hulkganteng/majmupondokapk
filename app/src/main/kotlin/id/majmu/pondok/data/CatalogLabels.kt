package id.majmu.pondok.data

/** Label kategori dan alias pencarian. Judul asli tidak pernah diubah. */
object CatalogLabels {

    private val categoryLabels = mapOf(
        "al-quran" to "Al-Qur'an",
        "wirid" to "Wirid",
        "zikir" to "Zikir",
        "doa-salat" to "Doa Salat",
        "doa-waktu" to "Doa Waktu",
        "doa" to "Doa",
        "jenazah" to "Jenazah",
        "asmaul-husna" to "Asmaul Husna",
        "shalawat" to "Shalawat",
        "maulid" to "Maulid",
        "qasidah" to "Kasidah",
    )

    /**
     * Alias terkurasi per ID entri. Hanya dipakai untuk pencarian,
     * tidak pernah menggantikan judul yang ditampilkan.
     */
    private val searchAliases = mapOf(
        "dhuha" to listOf("duha", "dhuha"),
        "istikharah" to listOf("istikhoroh"),
        "tahajud" to listOf("tahajjud"),
        "nisfu-syaban" to listOf("nisfu sya'ban", "nisfu syakban", "nisfu syaban"),
        "maulid-dibai" to listOf("diba'i", "dibai", "maulid diba"),
        "maulid-simthud-duror" to listOf("simthud duror", "simtud duror", "simtudduror", "habsyi", "maulid habsyi"),
        "maulid-syaroful-anam" to listOf("syaroful anam", "syarafal anam", "syaraful anam", "maulid syaroful anam"),
        "mahallul-qiyam-dibai" to listOf("mahallul qiyam dibai", "mahalul qiyam diba", "ya nabi salam alaika"),
        "mahallul-qiyam-simthud-duror" to listOf("mahallul qiyam simthud duror", "mahalul qiyam habsyi", "asyraqal kaunu"),
        "qasidah-burdah" to listOf("burdah", "burdah al-bushiri"),
        "al-munfarijah" to listOf("munfarijah"),
        "ratib-al-haddad" to listOf("ratib", "ratib haddad", "ratib al haddad"),
        "amaliyah-pondok" to listOf("hizib sakran", "amaliyah"),
        "asmaul-husna" to listOf("asmaul husna", "asma"),
        "nadzam-asmaul-husna" to listOf("nazam asmaul husna", "nadzam"),
        "sayyidul-istighfar" to listOf("istighfar"),
        "salat-jenazah" to listOf("sholat jenazah", "jenazah"),
        "doa-mayit" to listOf("doa mayit", "doa untuk mayit"),
        "tahlil" to listOf("tahlilan"),
        "istighotsah" to listOf("istighosah", "istighasah", "istighatsah", "romli tamim", "kh romli tamim"),
        "asyura" to listOf("asyuro", "ashyura"),
        "akhir-tahun" to listOf("doa akhir tahun"),
        "awal-tahun" to listOf("doa awal tahun"),
        "doa-burdah" to listOf("doa burdah"),
        "shalawat" to listOf("selawat", "sholawat"),
        "tarawih-witir" to listOf("tarawih", "witir", "kamilin"),
        "yasin" to listOf("yaseen", "yasien"),
    )

    fun categoryLabel(key: String): String = categoryLabels[key] ?: key

    fun aliasesFor(entryId: String): List<String> = searchAliases[entryId].orEmpty()

    /** Normalisasi ringan: huruf kecil, tanpa apostrof, spasi dirapatkan. */
    fun normalize(text: String): String = text
        .lowercase()
        .replace('’', ' ')
        .replace('\'', ' ')
        .replace('`', ' ')
        .replace(Regex("\\s+"), " ")
        .trim()
}
