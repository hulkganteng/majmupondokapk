package id.majmu.pondok.ui.qasidah

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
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
import id.majmu.pondok.data.qasidah.QasidahItem
import id.majmu.pondok.ui.components.ErrorPanel
import id.majmu.pondok.ui.components.LoadingPanel
import id.majmu.pondok.ui.theme.arabicTextStyle
import kotlinx.coroutines.launch

@Composable
fun QasidahListRoute(
    container: AppContainer,
    onBack: () -> Unit,
    onOpenQasidah: (Int) -> Unit,
) {
    val viewModel: QasidahListViewModel = viewModel(
        factory = QasidahListViewModel.factory(container),
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    QasidahListScreen(
        state = state,
        onBack = onBack,
        onQueryChange = viewModel::onQueryChange,
        onSelectTema = viewModel::onSelectTema,
        onToggleFavoritesOnly = viewModel::onToggleFavoritesOnly,
        onToggleFavorite = viewModel::onToggleFavorite,
        onClearFilters = viewModel::clearFilters,
        onRetry = viewModel::retry,
        onOpenQasidah = onOpenQasidah,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QasidahListScreen(
    state: QasidahListUiState,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSelectTema: (String?) -> Unit,
    onToggleFavoritesOnly: (Boolean) -> Unit,
    onToggleFavorite: (Int) -> Unit,
    onClearFilters: () -> Unit,
    onRetry: () -> Unit,
    onOpenQasidah: (Int) -> Unit,
) {
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val showScrollToTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 4 }
    }

    val isFiltered = state.query.isNotBlank() || state.selectedTemaSlug != null || state.favoritesOnly
    val subtitleText = when {
        state.isLoading -> "Memuat…"
        isFiltered -> "${state.items.size} dari ${state.totalCount} qasidah"
        else -> "${state.totalCount} qasidah & shalawat"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Kumpulan Qasidah",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.semantics { contentDescription = "Kembali" },
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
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
                    onClick = { coroutineScope.launch { listState.animateScrollToItem(0) } },
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.semantics { contentDescription = "Kembali ke atas" },
                ) {
                    Icon(Icons.Filled.KeyboardArrowUp, contentDescription = null)
                }
            }
        },
    ) { innerPadding ->
        when {
            state.isLoading -> LoadingPanel(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize(),
                message = "Memuat kumpulan qasidah…",
            )

            state.errorMessage != null -> Column(
                Modifier
                    .padding(innerPadding)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.Center,
            ) {
                ErrorPanel(
                    message = "Kumpulan qasidah gagal dimuat.",
                    detail = state.errorMessage,
                    onRetry = onRetry,
                )
            }

            else -> LazyColumn(
                state = listState,
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize(),
                contentPadding = PaddingValues(bottom = 80.dp),
            ) {
                item(key = "search") {
                    OutlinedTextField(
                        value = state.query,
                        onValueChange = onQueryChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .semantics { contentDescription = "Cari judul qasidah" },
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
                                    onClick = { onQueryChange("") },
                                    modifier = Modifier.semantics { contentDescription = "Hapus pencarian" },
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
                                text = "Cari qasidah, mis. Ya Lal Wathon, Busyro",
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

                item(key = "tema-filters") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item(key = "chip-all") {
                            FilterChip(
                                selected = state.selectedTemaSlug == null && !state.favoritesOnly,
                                onClick = {
                                    onToggleFavoritesOnly(false)
                                    onSelectTema(null)
                                },
                                label = { Text("Semua") },
                            )
                        }
                        item(key = "chip-fav") {
                            val favCount = state.favoriteIds.size
                            FilterChip(
                                selected = state.favoritesOnly,
                                onClick = { onToggleFavoritesOnly(!state.favoritesOnly) },
                                label = {
                                    Text(if (favCount > 0) "Favorit ($favCount)" else "Favorit")
                                },
                            )
                        }
                        items(state.temaList, key = { "tema-${it.slug}" }) { tema ->
                            FilterChip(
                                selected = state.selectedTemaSlug == tema.slug && !state.favoritesOnly,
                                onClick = {
                                    if (state.selectedTemaSlug == tema.slug) {
                                        onSelectTema(null)
                                    } else {
                                        onSelectTema(tema.slug)
                                    }
                                },
                                label = { Text("${tema.nama} (${tema.jumlah})") },
                            )
                        }
                    }
                }

                if (state.items.isEmpty()) {
                    item(key = "empty") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                            ),
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                val message = when {
                                    state.favoritesOnly && state.query.isBlank() ->
                                        "Belum ada qasidah favorit. Ketuk ikon hati untuk menyimpannya."
                                    state.query.isNotBlank() ->
                                        "Tidak ada qasidah yang cocok dengan \"${state.query}\"."
                                    else ->
                                        "Tidak ada qasidah untuk filter ini."
                                }
                                Text(
                                    text = message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(12.dp))
                                OutlinedButton(onClick = onClearFilters) {
                                    Text("Tampilkan semua")
                                }
                            }
                        }
                    }
                }

                itemsIndexed(state.items, key = { _, it -> it.id }) { index, item ->
                    val primaryTema = item.tema.firstOrNull()?.let { state.temaLabelsBySlug[it] }
                    QasidahRow(
                        item = item,
                        temaLabel = primaryTema,
                        isFavorite = item.id in state.favoriteIds,
                        onToggleFavorite = { onToggleFavorite(item.id) },
                        onClick = { onOpenQasidah(item.id) },
                    )
                    if (index < state.items.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 68.dp, end = 16.dp),
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QasidahRow(
    item: QasidahItem,
    temaLabel: String?,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val favColor by animateColorAsState(
        targetValue = if (isFavorite) {
            MaterialTheme.colorScheme.secondary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        },
        label = "qasidahFavoriteTint",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp)
            .semantics {
                contentDescription = "Buka qasidah ${item.judul}, ${item.jumlahBait} bait"
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
            modifier = Modifier.size(38.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "${item.id}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        Column(Modifier.weight(1f)) {
            Text(
                text = item.judul,
                style = MaterialTheme.typography.titleSmall.copy(textDirection = TextDirection.Ltr),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            val metaText = buildString {
                if (!temaLabel.isNullOrBlank()) {
                    append(temaLabel)
                    append(" • ")
                }
                append("${item.jumlahBait} bait")
            }
            Text(
                text = metaText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.judulArab.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = item.judulArab,
                    style = arabicTextStyle(18f).copy(textDirection = TextDirection.Rtl),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        IconButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggleFavorite()
            },
            modifier = Modifier.semantics {
                contentDescription = if (isFavorite) {
                    "Hapus ${item.judul} dari favorit"
                } else {
                    "Simpan ${item.judul} ke favorit"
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
}
