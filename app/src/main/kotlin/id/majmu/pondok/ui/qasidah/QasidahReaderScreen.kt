package id.majmu.pondok.ui.qasidah

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.majmu.pondok.AppContainer
import id.majmu.pondok.data.UserPreferences
import id.majmu.pondok.data.qasidah.QasidahBait
import id.majmu.pondok.data.qasidah.QasidahDetailResult
import id.majmu.pondok.ui.components.ErrorPanel
import id.majmu.pondok.ui.components.LoadingPanel
import id.majmu.pondok.ui.theme.arabicTextStyle
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val QASIDAH_SIZE_STEP = 2f

@Composable
fun QasidahReaderRoute(
    container: AppContainer,
    qasidahId: Int,
    onBack: () -> Unit,
    onNavigateQasidah: (Int) -> Unit,
) {
    val viewModel: QasidahReaderViewModel = viewModel(
        key = "qasidah-$qasidahId",
        factory = QasidahReaderViewModel.factory(container, qasidahId),
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    QasidahReaderScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onToggleLatin = viewModel::onToggleLatin,
        onToggleTerjemahan = viewModel::onToggleTerjemahan,
        onToggleFavorite = viewModel::onToggleFavorite,
        onTextSizeChange = viewModel::onArabicTextSizeChange,
        onNavigateQasidah = onNavigateQasidah,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QasidahReaderScreen(
    state: QasidahReaderUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onToggleLatin: () -> Unit,
    onToggleTerjemahan: () -> Unit,
    onToggleFavorite: () -> Unit,
    onTextSizeChange: (Float) -> Unit,
    onNavigateQasidah: (Int) -> Unit,
) {
    val detail = state.detail
    val item = detail?.item
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    var showTextSettings by remember { mutableStateOf(false) }
    var showInfo by remember { mutableStateOf(false) }
    val textSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val infoSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val showScrollToTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 2 }
    }
    val baitCount = item?.bait?.size ?: 1
    val scrollProgress by remember(baitCount) {
        derivedStateOf {
            if (baitCount <= 1) 0f
            else (listState.firstVisibleItemIndex.toFloat() / baitCount.toFloat()).coerceIn(0f, 1f)
        }
    }

    val favColor by animateColorAsState(
        targetValue = if (state.isFavorite) {
            MaterialTheme.colorScheme.secondary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "qasidahReaderFavTint",
    )

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = item?.judul ?: "Qasidah",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    textDirection = TextDirection.Ltr,
                                ),
                            )
                            if (item != null) {
                                val temaText = detail.temaLabels.firstOrNull()
                                val sub = if (temaText != null) {
                                    "${item.jumlahBait} bait • $temaText"
                                } else {
                                    "${item.jumlahBait} bait"
                                }
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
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
                    actions = {
                        if (item != null) {
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleFavorite()
                                },
                                modifier = Modifier.semantics {
                                    contentDescription = if (state.isFavorite) {
                                        "Hapus dari favorit"
                                    } else {
                                        "Simpan ke favorit"
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = if (state.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = null,
                                    tint = favColor,
                                )
                            }
                            TextButton(
                                onClick = { showTextSettings = true },
                                modifier = Modifier.semantics {
                                    contentDescription = "Atur ukuran huruf Arab"
                                },
                            ) {
                                Text(
                                    text = "Aa",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            IconButton(
                                onClick = { showInfo = true },
                                modifier = Modifier.semantics {
                                    contentDescription = "Info qasidah"
                                },
                            ) {
                                Icon(Icons.Filled.Info, contentDescription = null)
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                )
                if (item != null && baitCount > 1) {
                    LinearProgressIndicator(
                        progress = { scrollProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp),
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                }
            }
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
                message = "Memuat qasidah…",
            )

            state.errorMessage != null || detail == null || item == null -> Column(
                Modifier
                    .padding(innerPadding)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.Center,
            ) {
                ErrorPanel(
                    message = "Qasidah gagal dimuat.",
                    detail = state.errorMessage,
                    onRetry = onRetry,
                )
            }

            else -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .padding(innerPadding)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "header") {
                        QasidahHeaderCard(detail = detail)
                    }

                    item(key = "display-toggles") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = state.showLatin,
                                onClick = onToggleLatin,
                                label = { Text("Latin") },
                            )
                            FilterChip(
                                selected = state.showTerjemahan,
                                onClick = onToggleTerjemahan,
                                label = { Text("Terjemahan") },
                            )
                        }
                    }

                    itemsIndexed(
                        items = item.bait,
                        key = { index, bait -> "bait-${bait.no}-$index" },
                    ) { _, bait ->
                        when (bait.jenis) {
                            "subjudul" -> QasidahSubjudulCard(
                                bait = bait,
                                arabicTextSizeSp = state.arabicTextSizeSp,
                            )
                            else -> QasidahBaitCard(
                                bait = bait,
                                arabicTextSizeSp = state.arabicTextSizeSp,
                                showLatin = state.showLatin,
                                showTerjemahan = state.showTerjemahan,
                            )
                        }
                    }

                    item(key = "footer-nav") {
                        Spacer(Modifier.height(4.dp))
                        QasidahFooterNav(
                            prevId = detail.prevId,
                            nextId = detail.nextId,
                            sumber = detail.metadata.sumber,
                            onNavigateQasidah = onNavigateQasidah,
                        )
                        Spacer(Modifier.height(48.dp))
                    }
                }
            }
        }
    }

    if (showTextSettings) {
        ModalBottomSheet(
            onDismissRequest = { showTextSettings = false },
            sheetState = textSheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            QasidahTextSettingsSheet(
                arabicTextSizeSp = state.arabicTextSizeSp,
                onTextSizeChange = onTextSizeChange,
            )
        }
    }

    if (showInfo && detail != null) {
        ModalBottomSheet(
            onDismissRequest = { showInfo = false },
            sheetState = infoSheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            QasidahInfoSheet(detail = detail)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QasidahHeaderCard(detail: QasidahDetailResult) {
    val item = detail.item
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (item.judulArab.isNotBlank()) {
                Text(
                    text = item.judulArab,
                    style = arabicTextStyle(28f).copy(textDirection = TextDirection.Rtl),
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Text(
                text = item.judul,
                style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Ltr),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                textAlign = TextAlign.Center,
            )
            if (detail.temaLabels.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    detail.temaLabels.forEach { label ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(
                                0.5.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                            ),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }
            if (!item.keterangan.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = item.keterangan,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun QasidahSubjudulCard(
    bait: QasidahBait,
    arabicTextSizeSp: Float,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
    ) {
        Text(
            text = bait.arab,
            style = arabicTextStyle((arabicTextSizeSp * 0.8f).coerceAtLeast(20f))
                .copy(textDirection = TextDirection.Rtl),
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun QasidahBaitCard(
    bait: QasidahBait,
    arabicTextSizeSp: Float,
    showLatin: Boolean,
    showTerjemahan: Boolean,
) {
    val ornamentColor = MaterialTheme.colorScheme.secondary
    val styledArabic = remember(bait.arab, ornamentColor) {
        buildAnnotatedString {
            val parts = bait.arab.split("۞")
            parts.forEachIndexed { idx, part ->
                append(part)
                if (idx < parts.lastIndex) {
                    withStyle(SpanStyle(color = ornamentColor)) {
                        append("۞")
                    }
                }
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        0.5.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                    ),
                ) {
                    Text(
                        text = "${bait.no}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                if (bait.jenis == "prosa") {
                    Text(
                        text = "Prosa",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Text(
                text = styledArabic,
                style = arabicTextStyle(arabicTextSizeSp).copy(textDirection = TextDirection.Rtl),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Right,
                modifier = Modifier.fillMaxWidth(),
            )

            val hasLatin = showLatin && !bait.latin.isNullOrBlank()
            val hasTerjemahan = showTerjemahan && !bait.terjemahan.isNullOrBlank()

            if (hasLatin || hasTerjemahan) {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                )
            }

            if (hasLatin) {
                Text(
                    text = bait.latin.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontStyle = FontStyle.Italic,
                        textDirection = TextDirection.Ltr,
                    ),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                )
            }

            if (hasTerjemahan) {
                Text(
                    text = bait.terjemahan.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        textDirection = TextDirection.Ltr,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun QasidahFooterNav(
    prevId: Int?,
    nextId: Int?,
    sumber: String,
    onNavigateQasidah: (Int) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (prevId != null) {
                OutlinedButton(
                    onClick = { onNavigateQasidah(prevId) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Sebelumnya", maxLines = 1)
                }
            } else {
                Spacer(Modifier.weight(1f))
            }

            if (nextId != null) {
                OutlinedButton(
                    onClick = { onNavigateQasidah(nextId) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text("Berikutnya", maxLines = 1)
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
            } else {
                Spacer(Modifier.weight(1f))
            }
        }

        if (sumber.isNotBlank()) {
            Text(
                text = "Sumber: $sumber",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun QasidahTextSettingsSheet(
    arabicTextSizeSp: Float,
    onTextSizeChange: (Float) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = "Ukuran teks Arab",
            style = MaterialTheme.typography.titleMedium,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(
                onClick = { onTextSizeChange(arabicTextSizeSp - QASIDAH_SIZE_STEP) },
                enabled = arabicTextSizeSp > UserPreferences.MIN_ARABIC_TEXT_SIZE,
            ) {
                Text("A-")
            }
            Slider(
                value = arabicTextSizeSp,
                onValueChange = onTextSizeChange,
                valueRange = UserPreferences.MIN_ARABIC_TEXT_SIZE..UserPreferences.MAX_ARABIC_TEXT_SIZE,
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(
                onClick = { onTextSizeChange(arabicTextSizeSp + QASIDAH_SIZE_STEP) },
                enabled = arabicTextSizeSp < UserPreferences.MAX_ARABIC_TEXT_SIZE,
            ) {
                Text("A+")
            }
        }
        Text(
            text = "${arabicTextSizeSp.roundToInt()} sp",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.End),
        )
    }
}

@Composable
private fun QasidahInfoSheet(detail: QasidahDetailResult) {
    val item = detail.item
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = item.judul,
            style = MaterialTheme.typography.titleLarge,
        )
        if (item.judulArab.isNotBlank()) {
            Text(
                text = item.judulArab,
                style = arabicTextStyle(22f).copy(textDirection = TextDirection.Rtl),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Right,
            )
        }
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        if (detail.temaLabels.isNotEmpty()) {
            InfoRow(label = "Tema", value = detail.temaLabels.joinToString(", "))
        }
        InfoRow(label = "Jumlah bait", value = "${item.jumlahBait} bait")
        if (item.alias.isNotEmpty()) {
            InfoRow(label = "Nama lain", value = item.alias.joinToString(", "))
        }
        if (!item.keterangan.isNullOrBlank()) {
            InfoRow(label = "Keterangan", value = item.keterangan)
        }
        if (detail.metadata.sumber.isNotBlank()) {
            InfoRow(
                label = "Sumber",
                value = "${detail.metadata.sumber} (${detail.metadata.urlSumber}${item.slug})",
            )
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
