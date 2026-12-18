package id.majmu.pondok.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.majmu.pondok.AppContainer
import id.majmu.pondok.R
import id.majmu.pondok.data.CatalogLabels
import id.majmu.pondok.data.CatalogState
import id.majmu.pondok.data.Entry
import id.majmu.pondok.ui.components.ErrorPanel
import id.majmu.pondok.ui.components.LoadingPanel
import id.majmu.pondok.ui.components.categoryVisualFor
import kotlinx.coroutines.launch

private const val GROUP_COLUMNS = 2

private data class HomeGroupSpec(
    val id: String,
    val label: String,
    val iconCategoryKey: String,
    val categoryKeys: List<String>,
)

private val HOME_GROUP_SPECS = listOf(
    HomeGroupSpec(
        id = "yasin-tahlil",
        label = "Yasin & Tahlil",
        iconCategoryKey = "al-quran",
        categoryKeys = listOf("al-quran"),
    ),
    HomeGroupSpec(
        id = "doa",
        label = "Doa-doa",
        iconCategoryKey = "doa-salat",
        categoryKeys = listOf("doa-salat", "doa-waktu", "doa"),
    ),
    HomeGroupSpec(
        id = "wirid-zikir",
        label = "Wirid & Zikir",
        iconCategoryKey = "wirid",
        categoryKeys = listOf("wirid", "zikir"),
    ),
    HomeGroupSpec(
        id = "shalawat-maulid",
        label = "Maulid & Shalawat",
        iconCategoryKey = "maulid",
        categoryKeys = listOf("maulid", "shalawat"),
    ),
    HomeGroupSpec(
        id = "qasidah",
        label = "Kasidah",
        iconCategoryKey = "qasidah",
        categoryKeys = listOf("qasidah"),
    ),
    HomeGroupSpec(
        id = "asmaul-husna",
        label = "Asmaul Husna",
        iconCategoryKey = "asmaul-husna",
        categoryKeys = listOf("asmaul-husna"),
    ),
    HomeGroupSpec(
        id = "jenazah",
        label = "Jenazah",
        iconCategoryKey = "jenazah",
        categoryKeys = listOf("jenazah"),
    ),
)

private data class HomeGroup(
    val id: String,
    val label: String,
    val iconCategoryKey: String,
    val sections: List<HomeSection>,
) {
    val totalEntries: Int get() = sections.sumOf { it.entries.size }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    @Suppress("UNUSED_PARAMETER") showTashih: Boolean,
    editionLabel: String,
    onOpenEntry: (entryId: String, segmentId: String?) -> Unit,
    onOpenQuran: () -> Unit,
    onOpenQasidah: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var favoritesOnly by remember { mutableStateOf(false) }
    var activeGroupId by remember { mutableStateOf<String?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val showScrollToTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 2 }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.logo_pondok),
                            contentDescription = "Logo Pondok Pesantren Assyafiiyah",
                            modifier = Modifier.size(36.dp),
                        )
                        Column {
                            Text(
                                text = "Majmu Pondok",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = editionLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = showScrollToTop,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut(),
            ) {
                SmallFloatingActionButton(
                    onClick = {
                        coroutineScope.launch { listState.animateScrollToItem(0) }
                    },
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.semantics { contentDescription = "Kembali ke atas" },
                ) {
                    Icon(Icons.Filled.KeyboardArrowUp, contentDescription = null)
                }
            }
        },
    ) { innerPadding ->
        when (val catalogState = state.catalogState) {
            is CatalogState.Loading -> LoadingPanel(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize(),
            )

            is CatalogState.Error -> Column(
                Modifier
                    .padding(innerPadding)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.Center,
            ) {
                ErrorPanel(
                    message = catalogState.message,
                    detail = catalogState.detail,
                    onRetry = viewModel::retry,
                )
            }

            is CatalogState.Ready -> {
                val favoriteIds = remember(state.favorites) { state.favorites.map { it.id }.toSet() }
                val sectionsByKey = remember(state.sections) {
                    state.sections.associateBy { it.categoryKey }
                }

                val homeGroups = remember(sectionsByKey) {
                    val yasinEntries = sectionsByKey["al-quran"]?.entries.orEmpty()
                    val tahlilEntries = sectionsByKey["wirid"]?.entries
                        ?.filter { it.id == "tahlil" }
                        .orEmpty()

                    val grouped = HOME_GROUP_SPECS.mapNotNull { spec ->
                        when (spec.id) {
                            "yasin-tahlil" -> {
                                val combined = yasinEntries + tahlilEntries
                                if (combined.isEmpty()) null
                                else HomeGroup(
                                    id = spec.id,
                                    label = spec.label,
                                    iconCategoryKey = spec.iconCategoryKey,
                                    sections = listOf(HomeSection("al-quran", "Yasin & Tahlil", combined)),
                                )
                            }
                            "wirid-zikir" -> {
                                val matchedSections = spec.categoryKeys.mapNotNull { key ->
                                    val sec = sectionsByKey[key] ?: return@mapNotNull null
                                    val filtered = if (key == "wirid") {
                                        sec.entries.filterNot { it.id == "tahlil" }
                                    } else {
                                        sec.entries
                                    }
                                    if (filtered.isEmpty()) null else sec.copy(entries = filtered)
                                }
                                if (matchedSections.isEmpty()) null
                                else HomeGroup(spec.id, spec.label, spec.iconCategoryKey, matchedSections)
                            }
                            else -> {
                                val matchedSections = spec.categoryKeys.mapNotNull { sectionsByKey[it] }
                                if (matchedSections.isEmpty()) null
                                else HomeGroup(spec.id, spec.label, spec.iconCategoryKey, matchedSections)
                            }
                        }
                    }
                    val coveredKeys = HOME_GROUP_SPECS.flatMap { it.categoryKeys }.toSet()
                    val extras = state.sections
                        .filter { it.categoryKey !in coveredKeys }
                        .map { sec ->
                            HomeGroup(sec.categoryKey, sec.label, sec.categoryKey, listOf(sec))
                        }
                    grouped + extras
                }

                val favoriteSections = remember(state.favorites) {
                    state.favorites
                        .groupBy { it.category }
                        .map { (category, entries) ->
                            HomeSection(category, CatalogLabels.categoryLabel(category), entries)
                        }
                }

                val isDirectEntryMode = state.isSearching || favoritesOnly

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .padding(innerPadding)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "search") {
                        OutlinedTextField(
                            value = state.query,
                            onValueChange = viewModel::onQueryChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 4.dp)
                                .semantics { contentDescription = "Cari judul bacaan" },
                            singleLine = true,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            trailingIcon = {
                                if (state.query.isNotEmpty()) {
                                    IconButton(
                                        onClick = { viewModel.onQueryChange("") },
                                        modifier = Modifier.semantics {
                                            contentDescription = "Hapus pencarian"
                                        },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            },
                            placeholder = {
                                Text(
                                    text = "Cari bacaan, mis. Yasin, Duha, Ratib",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            ),
                        )
                    }

                    item(key = "filters") {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = !favoritesOnly,
                                onClick = { favoritesOnly = false },
                                label = { Text("Semua") },
                                modifier = Modifier.semantics {
                                    contentDescription = "Tampilkan semua kelompok bacaan"
                                },
                            )
                            FilterChip(
                                selected = favoritesOnly,
                                onClick = { favoritesOnly = true },
                                label = {
                                    val count = state.favorites.size
                                    Text(if (count > 0) "Favorit ($count)" else "Favorit")
                                },
                                modifier = Modifier.semantics {
                                    contentDescription = "Tampilkan bacaan favorit"
                                },
                            )
                        }
                    }

                    val continueReading = state.continueReading
                    if (continueReading != null && !isDirectEntryMode) {
                        item(key = "continue") {
                            ContinueReadingStrip(
                                continueReading = continueReading,
                                onClick = {
                                    onOpenEntry(continueReading.entryId, continueReading.segmentId)
                                },
                            )
                        }
                    }

                    if (!isDirectEntryMode) {
                        if (homeGroups.isEmpty()) {
                            item(key = "empty-groups") {
                                EmptyCatalogMessage(
                                    query = state.query,
                                    favoritesOnly = false,
                                    hasAnyEntry = state.hasAnyEntry,
                                    onClearQuery = { viewModel.onQueryChange("") },
                                    onShowAll = { favoritesOnly = false },
                                )
                            }
                        } else {
                            item(key = "groups-section") {
                                CategoryGroupsGrid(
                                    groups = homeGroups,
                                    onOpenQuran = onOpenQuran,
                                    onOpenQasidah = onOpenQasidah,
                                    onGroupClick = { group ->
                                        if (group.totalEntries == 1) {
                                            val single = group.sections.first().entries.first()
                                            onOpenEntry(single.id, null)
                                        } else {
                                            activeGroupId = group.id
                                        }
                                    },
                                )
                            }
                        }
                    } else {
                        val directSections = if (favoritesOnly) favoriteSections else state.sections
                        if (directSections.isEmpty()) {
                            item(key = "empty") {
                                EmptyCatalogMessage(
                                    query = state.query,
                                    favoritesOnly = favoritesOnly,
                                    hasAnyEntry = state.hasAnyEntry,
                                    onClearQuery = { viewModel.onQueryChange("") },
                                    onShowAll = { favoritesOnly = false },
                                )
                            }
                        } else {
                            items(directSections, key = { "group-${it.categoryKey}" }) { section ->
                                DirectEntrySection(
                                    section = section,
                                    favoriteIds = favoriteIds,
                                    onToggleFavorite = viewModel::onToggleFavorite,
                                    onOpenEntry = { entryId -> onOpenEntry(entryId, null) },
                                    modifier = Modifier.animateItem(),
                                )
                            }
                        }
                    }
                }

                val selectedGroup = activeGroupId?.let { gid ->
                    homeGroups.firstOrNull { it.id == gid }
                }
                if (selectedGroup != null) {
                    ModalBottomSheet(
                        onDismissRequest = { activeGroupId = null },
                        sheetState = sheetState,
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        GroupEntriesSheet(
                            group = selectedGroup,
                            favoriteIds = favoriteIds,
                            onToggleFavorite = viewModel::onToggleFavorite,
                            onOpenEntry = { entryId ->
                                activeGroupId = null
                                onOpenEntry(entryId, null)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryGroupsGrid(
    groups: List<HomeGroup>,
    onOpenQuran: () -> Unit,
    onOpenQasidah: () -> Unit,
    onGroupClick: (HomeGroup) -> Unit,
) {
    val quranTile = HomeGroup(
        id = "__quran_30_juz__",
        label = "Al-Qur'an 30 Juz",
        iconCategoryKey = "al-quran",
        sections = emptyList(),
    )
    val qasidahTile = HomeGroup(
        id = "__kumpulan_qasidah__",
        label = "Kumpulan Qasidah",
        iconCategoryKey = "qasidah",
        sections = emptyList(),
    )
    val allTiles = remember(groups) { listOf(quranTile, qasidahTile) + groups }
    val rows = remember(allTiles) { allTiles.chunked(GROUP_COLUMNS) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "Daftar bacaan",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
        )
        rows.forEach { rowGroups ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowGroups.forEach { group ->
                    when (group.id) {
                        "__quran_30_juz__" -> CategoryTile(
                            group = group,
                            subtitle = "114 surat",
                            onClick = onOpenQuran,
                            modifier = Modifier.weight(1f),
                        )
                        "__kumpulan_qasidah__" -> CategoryTile(
                            group = group,
                            subtitle = "459 qasidah",
                            onClick = onOpenQasidah,
                            modifier = Modifier.weight(1f),
                        )
                        else -> CategoryTile(
                            group = group,
                            subtitle = "${group.totalEntries} bacaan",
                            onClick = { onGroupClick(group) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                repeat(GROUP_COLUMNS - rowGroups.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CategoryTile(
    group: HomeGroup,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val visual = categoryVisualFor(group.iconCategoryKey)

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = "Buka ${group.label}, $subtitle"
            },
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = visual.containerColor,
                modifier = Modifier.size(38.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = visual.icon,
                        contentDescription = null,
                        tint = visual.iconTint,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = group.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun GroupEntriesSheet(
    group: HomeGroup,
    favoriteIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onOpenEntry: (String) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 36.dp),
    ) {
        item(key = "sheet-header") {
            Column(Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
                Text(
                    text = group.label,
                    style = MaterialTheme.typography.titleLarge,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${group.totalEntries} bacaan",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
            )
        }

        group.sections.forEach { section ->
            if (group.sections.size > 1) {
                item(key = "sheet-sec-header-${section.categoryKey}") {
                    Text(
                        text = section.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 6.dp),
                    )
                }
            }

            itemsIndexed(
                items = section.entries,
                key = { _, entry -> "sheet-entry-${entry.id}" },
            ) { index, entry ->
                EntryListRow(
                    entry = entry,
                    isFavorite = entry.id in favoriteIds,
                    onToggleFavorite = { onToggleFavorite(entry.id) },
                    onClick = { onOpenEntry(entry.id) },
                    showDivider = index < section.entries.lastIndex,
                )
            }
        }
    }
}

@Composable
private fun DirectEntrySection(
    section: HomeSection,
    favoriteIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onOpenEntry: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = section.label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "${section.entries.size}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        ) {
            Column {
                section.entries.forEachIndexed { index, entry ->
                    EntryListRow(
                        entry = entry,
                        isFavorite = entry.id in favoriteIds,
                        onToggleFavorite = { onToggleFavorite(entry.id) },
                        onClick = { onOpenEntry(entry.id) },
                        showDivider = index < section.entries.lastIndex,
                        horizontalPadding = 14.dp,
                    )
                }
            }
        }
    }
}

@Composable
private fun EntryListRow(
    entry: Entry,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    showDivider: Boolean,
    horizontalPadding: androidx.compose.ui.unit.Dp = 4.dp,
) {
    val haptic = LocalHapticFeedback.current
    val favColor by animateColorAsState(
        targetValue = if (isFavorite) {
            MaterialTheme.colorScheme.secondary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        },
        label = "entryFavoriteTint",
    )

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(start = horizontalPadding, end = horizontalPadding.coerceAtLeast(4.dp), top = 10.dp, bottom = 10.dp)
                .semantics {
                    contentDescription = "Buka ${entry.titleId}, ${entry.segments.size} bagian"
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = entry.titleId,
                    style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr),
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${entry.segments.size} bagian",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleFavorite()
                },
                modifier = Modifier.semantics {
                    contentDescription = if (isFavorite) {
                        "Hapus ${entry.titleId} dari favorit"
                    } else {
                        "Simpan ${entry.titleId} ke favorit"
                    }
                },
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = null,
                    tint = favColor,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = horizontalPadding),
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
            )
        }
    }
}

@Composable
private fun ContinueReadingStrip(
    continueReading: ContinueReading,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .semantics {
                contentDescription =
                    "Lanjutkan membaca ${continueReading.title}. Ketuk untuk membuka posisi terakhir."
            },
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Terakhir dibaca",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = continueReading.title,
                    style = MaterialTheme.typography.titleSmall.copy(textDirection = TextDirection.Ltr),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (continueReading.segmentLabel != null) {
                    Text(
                        text = continueReading.segmentLabel,
                        style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr),
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun EmptyCatalogMessage(
    query: String,
    favoritesOnly: Boolean,
    hasAnyEntry: Boolean,
    onClearQuery: () -> Unit,
    onShowAll: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = if (favoritesOnly) Icons.Filled.FavoriteBorder else Icons.Filled.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(28.dp),
            )
            Spacer(Modifier.height(10.dp))
            val message = when {
                !hasAnyEntry -> "Belum ada bacaan yang tersedia saat ini."
                favoritesOnly && query.isBlank() ->
                    "Belum ada favorit. Ketuk ikon hati pada bacaan untuk menyimpannya."
                query.isNotBlank() -> "Tidak ada bacaan yang cocok dengan \"$query\"."
                else -> "Tidak ada bacaan untuk ditampilkan."
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            if (query.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Coba kata lain seperti Yasin, Duha, atau Ratib.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(14.dp))
                OutlinedButton(onClick = onClearQuery) {
                    Text("Hapus pencarian")
                }
            } else if (favoritesOnly && hasAnyEntry) {
                Spacer(Modifier.height(14.dp))
                OutlinedButton(onClick = onShowAll) {
                    Text("Lihat semua bacaan")
                }
            }
        }
    }
}

@Composable
fun HomeRoute(
    container: AppContainer,
    showTashih: Boolean,
    editionLabel: String,
    onOpenEntry: (String, String?) -> Unit,
    onOpenQuran: () -> Unit,
    onOpenQasidah: () -> Unit,
) {
    val viewModel: HomeViewModel = viewModel(factory = HomeViewModel.factory(container))
    HomeScreen(
        viewModel = viewModel,
        showTashih = showTashih,
        editionLabel = editionLabel,
        onOpenEntry = onOpenEntry,
        onOpenQuran = onOpenQuran,
        onOpenQasidah = onOpenQasidah,
    )
}
