package id.majmu.pondok.data

/** Pencarian judul Indonesia tanpa peka kapital, dengan alias terkurasi. */
object Search {

    fun entries(entries: List<Entry>, query: String): List<Entry> {
        val needle = CatalogLabels.normalize(query)
        if (needle.isEmpty()) return entries
        return entries.filter { entry ->
            CatalogLabels.normalize(entry.titleId).contains(needle) ||
                CatalogLabels.aliasesFor(entry.id).any { CatalogLabels.normalize(it).contains(needle) }
        }
    }

    fun categoryMatches(categoryLabel: String, query: String): Boolean {
        val needle = CatalogLabels.normalize(query)
        return needle.isNotEmpty() && CatalogLabels.normalize(categoryLabel).contains(needle)
    }
}
