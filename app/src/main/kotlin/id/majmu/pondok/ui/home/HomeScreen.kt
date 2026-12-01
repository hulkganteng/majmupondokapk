package id.majmu.pondok.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import id.majmu.pondok.ui.components.CategoryVisual
import id.majmu.pondok.ui.components.ErrorPanel
import id.majmu.pondok.ui.components.LoadingPanel
import id.majmu.pondok.ui.components.categoryVisualFor
import kotlinx.coroutines.launch

private const val GRID_COLUMNS = 3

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
        label = "Doa-Doa",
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
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var favoritesOnly by remember { mutableStateOf(false) }
    var activeGroupId by remember { mutableStateOf<String?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val showScrollToTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 1 }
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
                            modifier = Modifier.size(40.dp),
                        )
                        Column {
                            Text("Majmu Pondok", fontWeight = FontWeight.SemiBold)
                            Text(
                                text = editionLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { favoritesOnly = !favoritesOnly },
                        modifier = Modifier.semantics {
                            contentDescription = if (favoritesOnly) {
                                "Tampilkan semua bacaan"
                            } else {
                                "Tampilkan bacaan favorit"
                            }
                        },
                    ) {
                        Icon(
                            imageVector = if (favoritesOnly) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = null,
                            tint = if (favoritesOnly) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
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
                    contentPadding = PaddingValues(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "search") {
                        OutlinedTextField(
                            value = state.query,
                            onValueChange = viewModel::onQueryChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 8.dp)
                                .semantics { contentDescription = "Cari judul bacaan" },
                            singleLine = true,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            trailingIcon = {
                                if (state.query.isNotEmpty()) {
                                    IconButton(
                                        onClick = { viewModel.onQueryChange("") },
                                        modifier = Modifier.semantics {
                                            contentDescription = "Hapus teks pencarian"
                                        },
                                    ) {
                                        Icon(Icons.Filled.Close, contentDescription = null)
                                    }
                                }
                            },
                            placeholder = { Text("Cari judul, mis. Duha, Yasin, Simthud Duror") },
                            shape = RoundedCornerShape(14.dp),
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
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (!favoritesOnly) {
                                            Icons.Filled.Check
                                        } else {
                                            Icons.AutoMirrored.Filled.List
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                label = { Text("Kelompok Majmu") },
                                modifier = Modifier.semantics {
                                    contentDescription = "Tampilkan kelompok bacaan"
                                },
                            )
                            FilterChip(
                                selected = favoritesOnly,
                                onClick = { favoritesOnly = true },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (favoritesOnly) {
                                            Icons.Filled.Favorite
                                        } else {
                                            Icons.Filled.FavoriteBorder
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                label = { Text("Favorit (${state.favorites.size})") },
                                modifier = Modifier.semantics {
                                    contentDescription = "Tampilkan bacaan favorit"
                                },
                            )
                        }
                    }

                    val continueReading = state.continueReading
                    if (continueReading != null && !isDirectEntryMode) {
                        item(key = "continue") {
                            ContinueReadingCard(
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
                            item(key = "compact-groups-grid") {
                                CompactGroupsGridCard(
                                    groups = homeGroups,
                                    onOpenQuran = onOpenQuran,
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
                                GroupGridCard(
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
private fun CompactGroupsGridCard(
    groups: List<HomeGroup>,
    onOpenQuran: () -> Unit,
    onGroupClick: (HomeGroup) -> Unit,
) {
    val quranTile = HomeGroup(
        id = "__quran_30_juz__",
        label = "Al-Qur'an 30 Juz",
        iconCategoryKey = "al-quran",
        sections = emptyList(),
    )
    val allTiles = remember(groups) { listOf(quranTile) + groups }
    val rows = remember(allTiles) { allTiles.chunked(GRID_COLUMNS) }

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = "Pilih Kelompok Bacaan",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                rows.forEach { rowGroups ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowGroups.forEach { group ->
                            if (group.id == "__quran_30_juz__") {
                                GroupFolderTile(
                                    group = group,
                                    badgeText = "114",
                                    onClick = onOpenQuran,
                                    modifier = Modifier.weight(1f),
                                )
                            } else {
                                GroupFolderTile(
                                    group = group,
                                    badgeText = "${group.totalEntries}",
                                    onClick = { onGroupClick(group) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        repeat(GRID_COLUMNS - rowGroups.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupFolderTile(
    group: HomeGroup,
    badgeText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val visual = categoryVisualFor(group.iconCategoryKey)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .semantics {
                contentDescription = "Buka ${group.label}"
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(66.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = visual.containerColor,
                modifier = Modifier.size(58.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = visual.icon,
                        contentDescription = null,
                        tint = visual.iconTint,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp),
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        Text(
            text = group.label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun GroupEntriesSheet(
    group: HomeGroup,
    favoriteIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onOpenEntry: (String) -> Unit,
) {
    val groupVisual = categoryVisualFor(group.iconCategoryKey)

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "sheet-header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = groupVisual.containerColor,
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = groupVisual.icon,
                            contentDescription = null,
                            tint = groupVisual.iconTint,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = group.label,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${group.totalEntries} bacaan tersedia",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
        }

        items(group.sections, key = { "sheet-sec-${it.categoryKey}" }) { section ->
            val secVisual = categoryVisualFor(section.categoryKey)
            val rows = remember(section.entries) { section.entries.chunked(GRID_COLUMNS) }

            Column(Modifier.fillMaxWidth()) {
                if (group.sections.size > 1) {
                    Text(
                        text = section.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { rowEntries ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowEntries.forEach { entry ->
                                EntryGridTile(
                                    entry = entry,
                                    visual = secVisual,
                                    isFavorite = entry.id in favoriteIds,
                                    onToggleFavorite = { onToggleFavorite(entry.id) },
                                    onClick = { onOpenEntry(entry.id) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            repeat(GRID_COLUMNS - rowEntries.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupGridCard(
    section: HomeSection,
    favoriteIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onOpenEntry: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val visual = categoryVisualFor(section.categoryKey)
    val rows = remember(section.entries) { section.entries.chunked(GRID_COLUMNS) }

    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = visual.containerColor,
                    modifier = Modifier.size(30.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = visual.icon,
                            contentDescription = null,
                            tint = visual.iconTint,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Text(
                    text = section.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(
                        text = "${section.entries.size}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                rows.forEach { rowEntries ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowEntries.forEach { entry ->
                            EntryGridTile(
                                entry = entry,
                                visual = visual,
                                isFavorite = entry.id in favoriteIds,
                                onToggleFavorite = { onToggleFavorite(entry.id) },
                                onClick = { onOpenEntry(entry.id) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(GRID_COLUMNS - rowEntries.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EntryGridTile(
    entry: Entry,
    visual: CategoryVisual,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val favColor by animateColorAsState(
        targetValue = if (isFavorite) {
            MaterialTheme.colorScheme.secondary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        },
        label = "tileFavoriteTint",
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .semantics { contentDescription = "Buka ${entry.titleId}, ${entry.segments.size} bagian" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(64.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = visual.containerColor,
                modifier = Modifier.size(56.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = visual.icon,
                        contentDescription = null,
                        tint = visual.iconTint,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleFavorite()
                    }
                    .semantics {
                        contentDescription = if (isFavorite) {
                            "Hapus ${entry.titleId} dari favorit"
                        } else {
                            "Simpan ${entry.titleId} ke favorit"
                        }
                    },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = null,
                        tint = favColor,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        Text(
            text = entry.titleId,
            style = MaterialTheme.typography.labelMedium.copy(textDirection = TextDirection.Ltr),
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Spacer(Modifier.height(2.dp))

        Text(
            text = "${entry.segments.size} bag.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ContinueReadingCard(
    continueReading: ContinueReading,
    onClick: () -> Unit,
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable(onClick = onClick)
            .semantics {
                contentDescription =
                    "Lanjut baca ${continueReading.title}. Ketuk untuk membuka posisi terakhir."
            },
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = "LANJUT BACA",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = continueReading.title,
                    style = MaterialTheme.typography.titleSmall.copy(textDirection = TextDirection.Ltr),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (continueReading.segmentLabel != null) {
                    Text(
                        text = continueReading.segmentLabel,
                        style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr),
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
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
            .padding(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = if (favoritesOnly) Icons.Filled.FavoriteBorder else Icons.Filled.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp),
            )
            Spacer(Modifier.height(12.dp))
            val message = when {
                !hasAnyEntry -> "Belum ada bacaan yang dapat ditampilkan pada build ini."
                favoritesOnly && query.isBlank() ->
                    "Belum ada bacaan favorit. Ketuk ikon hati pada bacaan untuk menyimpannya."
                query.isNotBlank() -> "Tidak ada judul yang cocok dengan \"$query\"."
                else -> "Tidak ada bacaan untuk ditampilkan."
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
            if (query.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Coba kata lain, misalnya Duha, Ratib, atau Simthud Duror.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = onClearQuery) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Reset pencarian")
                }
            } else if (favoritesOnly && hasAnyEntry) {
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = onShowAll) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.List,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Lihat kelompok bacaan")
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
) {
    val viewModel: HomeViewModel = viewModel(factory = HomeViewModel.factory(container))
    HomeScreen(
        viewModel = viewModel,
        showTashih = showTashih,
        editionLabel = editionLabel,
        onOpenEntry = onOpenEntry,
        onOpenQuran = onOpenQuran,
    )
}
