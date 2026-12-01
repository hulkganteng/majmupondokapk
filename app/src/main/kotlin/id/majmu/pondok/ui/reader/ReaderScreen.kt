package id.majmu.pondok.ui.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.majmu.pondok.AppContainer
import id.majmu.pondok.data.SegmentDisplay
import id.majmu.pondok.data.Source
import id.majmu.pondok.data.UserPreferences
import id.majmu.pondok.data.arabicFor
import id.majmu.pondok.ui.components.ErrorPanel
import id.majmu.pondok.ui.components.LoadingPanel
import id.majmu.pondok.ui.theme.arabicTextStyle
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val HEADER_KEY = "__header__"
private const val SOURCES_KEY = "__sources__"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderRoute(
    container: AppContainer,
    entryId: String,
    segmentId: String?,
    @Suppress("UNUSED_PARAMETER") showTashih: Boolean,
    onBack: () -> Unit,
) {
    val viewModel: ReaderViewModel = viewModel(
        key = "reader-$entryId",
        factory = ReaderViewModel.factory(container, entryId, segmentId, showTashih),
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    ReaderScreen(
        state = state,
        onBack = onBack,
        onToggleFavorite = viewModel::onToggleFavorite,
        onTextSizeChange = viewModel::onArabicTextSizeChange,
        onVariantSelected = viewModel::onVariantSelected,
        onSegmentVisible = viewModel::onSegmentVisible,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    state: ReaderUiState,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onTextSizeChange: (Float) -> Unit,
    onVariantSelected: (String, String?) -> Unit,
    onSegmentVisible: (String) -> Unit,
) {
    var showSources by remember { mutableStateOf(false) }
    var showToc by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tocSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val haptic = LocalHapticFeedback.current

    val entry = state.entry
    val tocItems = remember(state.segments) {
        state.segments.mapIndexedNotNull { index, display ->
            val label = display.segment.titleId ?: display.segment.nameAr
            if (label != null) index + 1 to label else null
        }
    }
    val showScrollToTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 2 }
    }
    val scrollProgress by remember(state.segments.size) {
        derivedStateOf {
            if (state.segments.isEmpty()) 0f
            else (listState.firstVisibleItemIndex.toFloat() / state.segments.size.toFloat()).coerceIn(0f, 1f)
        }
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = entry?.titleId ?: "Bacaan",
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Ltr),
                        )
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
                        if (tocItems.isNotEmpty()) {
                            IconButton(
                                onClick = { showToc = true },
                                modifier = Modifier.semantics { contentDescription = "Daftar bagian bacaan" },
                            ) {
                                Icon(Icons.AutoMirrored.Filled.List, contentDescription = null)
                            }
                        }
                        if (entry != null && entry.id.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleFavorite()
                                },
                                modifier = Modifier.semantics {
                                    contentDescription = if (state.isFavorite) {
                                        "Hapus ${entry.titleId} dari favorit"
                                    } else {
                                        "Simpan ${entry.titleId} ke favorit"
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = if (state.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = null,
                                    tint = if (state.isFavorite) {
                                        MaterialTheme.colorScheme.secondary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }
                        IconButton(
                            onClick = { showSources = true },
                            modifier = Modifier.semantics { contentDescription = "Info sumber dan catatan" },
                        ) {
                            Icon(Icons.Filled.Info, contentDescription = null)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                )
                if (entry != null && state.segments.isNotEmpty()) {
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
                    onClick = {
                        coroutineScope.launch { listState.animateScrollToItem(0) }
                    },
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.semantics { contentDescription = "Kembali ke awal bacaan" },
                ) {
                    Icon(Icons.Filled.KeyboardArrowUp, contentDescription = null)
                }
            }
        },
    ) { innerPadding ->
        Box(
            Modifier
                .padding(innerPadding)
                .fillMaxSize(),
        ) {
            when {
                state.isLoading -> LoadingPanel(Modifier.fillMaxSize())

                state.entryNotFound -> ErrorPanel(
                    message = "Bacaan ini tidak tersedia pada build aplikasi.",
                    detail = "Entri tidak ada atau belum disetujui untuk rilis publik.",
                )

                state.errorMessage != null -> ErrorPanel(message = state.errorMessage)

                entry != null -> ReaderContent(
                    state = state,
                    listState = listState,
                    onTextSizeChange = onTextSizeChange,
                    onVariantSelected = onVariantSelected,
                    onSegmentVisible = onSegmentVisible,
                    onOpenSources = { showSources = true },
                )
            }
        }
    }

    if (showToc && entry != null) {
        ModalBottomSheet(onDismissRequest = { showToc = false }, sheetState = tocSheetState) {
            TableOfContentsSheet(
                entryTitle = entry.titleId,
                items = tocItems,
                onSelectItem = { listIndex ->
                    showToc = false
                    coroutineScope.launch { listState.animateScrollToItem(listIndex) }
                },
            )
        }
    }

    if (showSources && entry != null) {
        ModalBottomSheet(onDismissRequest = { showSources = false }, sheetState = sheetState) {
            SourcesSheet(
                entryTitle = entry.titleId,
                entrySources = state.entrySources,
                editorialNotes = state.editorialNotes,
                onOpenUrl = { uriHandler.openUri(it) },
            )
        }
    }
}

@Composable
private fun ReaderContent(
    state: ReaderUiState,
    listState: LazyListState,
    onTextSizeChange: (Float) -> Unit,
    onVariantSelected: (String, String?) -> Unit,
    onSegmentVisible: (String) -> Unit,
    onOpenSources: () -> Unit,
) {
    val segments = state.segments
    val itemKeys = remember(segments) {
        buildList {
            add(HEADER_KEY)
            segments.forEach { add(it.segment.id) }
            add(SOURCES_KEY)
        }
    }

    LaunchedEffect(state.initialSegmentId, segments.size) {
        val target = state.initialSegmentId ?: return@LaunchedEffect
        val index = itemKeys.indexOf(target)
        if (index > 0) listState.scrollToItem(index)
    }

    LaunchedEffect(listState, itemKeys) {
        snapshotFlow { listState.firstVisibleItemIndex }.collect { index ->
            val key = itemKeys.getOrNull(index)
            if (key != null && key != HEADER_KEY && key != SOURCES_KEY) {
                onSegmentVisible(key)
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 80.dp),
    ) {
        item(key = HEADER_KEY) {
            ReaderHeader(
                state = state,
                onTextSizeChange = onTextSizeChange,
                onOpenSources = onOpenSources,
            )
        }

        itemsIndexed(segments, key = { _, display -> display.segment.id }) { index, display ->
            SegmentBlock(
                display = display,
                arabicSizeSp = state.arabicTextSizeSp,
                selectedVariantId = state.variantSelection[display.segment.id],
                onVariantSelected = { variantId -> onVariantSelected(display.segment.id, variantId) },
                showDivider = index < segments.lastIndex,
            )
        }

        item(key = SOURCES_KEY) {
            SourcesFooter(state = state, onOpenSources = onOpenSources)
        }
    }
}

@Composable
private fun ReaderHeader(
    state: ReaderUiState,
    onTextSizeChange: (Float) -> Unit,
    onOpenSources: () -> Unit,
) {
    val entry = state.entry ?: return
    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            shape = RoundedCornerShape(14.dp),
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Ukuran teks Arab",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.weight(1f),
                    )
                    FilledTonalIconButton(
                        onClick = { onTextSizeChange(state.arabicTextSizeSp - SIZE_STEP) },
                        enabled = state.arabicTextSizeSp > UserPreferences.MIN_ARABIC_TEXT_SIZE,
                        modifier = Modifier
                            .size(34.dp)
                            .semantics { contentDescription = "Perkecil ukuran teks Arab" },
                    ) {
                        Text("A−", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "${state.arabicTextSizeSp.toInt()} pt",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.semantics {
                            contentDescription = "Ukuran teks Arab ${state.arabicTextSizeSp.toInt()}"
                        },
                    )
                    FilledTonalIconButton(
                        onClick = { onTextSizeChange(state.arabicTextSizeSp + SIZE_STEP) },
                        enabled = state.arabicTextSizeSp < UserPreferences.MAX_ARABIC_TEXT_SIZE,
                        modifier = Modifier
                            .size(34.dp)
                            .semantics { contentDescription = "Perbesar ukuran teks Arab" },
                    ) {
                        Text("A+", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
                Slider(
                    value = state.arabicTextSizeSp,
                    onValueChange = { raw ->
                        onTextSizeChange((raw / SIZE_STEP).roundToInt() * SIZE_STEP)
                    },
                    valueRange = UserPreferences.MIN_ARABIC_TEXT_SIZE..UserPreferences.MAX_ARABIC_TEXT_SIZE,
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = "Geser untuk mengatur ukuran teks Arab" },
                )
            }
        }

        if (state.editorialNotes.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
            ) {
                Column(Modifier.padding(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Catatan penyunting",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    state.editorialNotes.forEach { note ->
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = note,
                            style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr),
                        )
                    }
                }
            }
        }

        if (entry.sourceIds.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            TextButton(
                onClick = onOpenSources,
                modifier = Modifier.semantics {
                    contentDescription = "Lihat sumber rujukan ${entry.titleId}"
                },
            ) {
                Icon(
                    imageVector = Icons.Filled.Info,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text("Sumber rujukan (${entry.sourceIds.size})")
            }
        }
    }
}

@Composable
private fun SegmentBlock(
    display: SegmentDisplay,
    arabicSizeSp: Float,
    selectedVariantId: String?,
    onVariantSelected: (String?) -> Unit,
    showDivider: Boolean,
) {
    val segment = display.segment
    val isHeading = segment.kind == "heading"
    val isInstruction = segment.kind == "instruction"
    val isBasmalah = segment.kind == "formula" &&
        segment.titleId?.equals("Basmalah", ignoreCase = true) == true
    val isCenteredArabic = isHeading || isBasmalah
    val arabic = arabicFor(segment, selectedVariantId)?.trim()
    val indonesian = segment.textId?.trim()?.takeIf { it.isNotEmpty() && it != "." }
    val isCompactAyah = segment.kind == "ayah" && indonesian == null && segment.titleId == null

    Column(
        Modifier.padding(
            horizontal = 16.dp,
            vertical = if (isCompactAyah) 8.dp else 12.dp,
        ),
    ) {
        if (display.groupRepeatLabel != null) {
            RepeatMarker(
                label = display.groupRepeatLabel,
                targetCount = null,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }

        if ((segment.titleId != null && !isBasmalah) || display.repeatLabel != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 4.dp),
            ) {
                if (segment.titleId != null && !isBasmalah) {
                    Text(
                        text = segment.titleId,
                        style = MaterialTheme.typography.labelLarge.copy(textDirection = TextDirection.Ltr),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
                if (display.repeatLabel != null) {
                    RepeatMarker(
                        label = display.repeatLabel,
                        targetCount = segment.repeat,
                    )
                }
            }
        }

        if (segment.nameAr != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = segment.nameAr,
                style = arabicTextStyle(arabicSizeSp * 1.1f).copy(textDirection = TextDirection.Rtl),
                textAlign = TextAlign.Right,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = "Nama Arab" },
            )
        }

        if (!arabic.isNullOrEmpty()) {
            val ayahNumber = segment.ayah
            val primaryColor = MaterialTheme.colorScheme.primary
            val secondaryColor = MaterialTheme.colorScheme.secondary
            val isBait = segment.kind == "verse" && arabic.contains("۞")
            val annotatedArabic = remember(arabic, ayahNumber, isBait, primaryColor, secondaryColor) {
                buildAnnotatedString {
                    if (isBait) {
                        val parts = arabic.split("۞").map { it.trim() }.filter { it.isNotEmpty() }
                        parts.forEachIndexed { idx, part ->
                            append(part)
                            if (idx < parts.lastIndex) {
                                withStyle(
                                    SpanStyle(
                                        color = secondaryColor,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                ) {
                                    append("  ۞")
                                }
                                append("\n")
                            }
                        }
                    } else {
                        append(arabic)
                    }
                    if (ayahNumber != null && ayahNumber > 0) {
                        append("  ")
                        withStyle(
                            SpanStyle(
                                color = primaryColor,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        ) {
                            append("﴿${toArabicIndic(ayahNumber)}﴾")
                        }
                    }
                }
            }

            if (isCenteredArabic) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                ) {
                    Text(
                        text = annotatedArabic,
                        style = arabicTextStyle(arabicSizeSp * 1.05f)
                            .copy(textDirection = TextDirection.Rtl),
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            } else {
                Text(
                    text = annotatedArabic,
                    style = arabicTextStyle(arabicSizeSp).copy(textDirection = TextDirection.Rtl),
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (indonesian != null) {
            Spacer(Modifier.height(if (!arabic.isNullOrEmpty()) 8.dp else 4.dp))
            if (isInstruction) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(15.dp),
                        )
                        Text(
                            text = indonesian,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                textDirection = TextDirection.Ltr,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                            ),
                            textAlign = TextAlign.Start,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            } else {
                Text(
                    text = indonesian,
                    style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr),
                    textAlign = TextAlign.Start,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (display.variantOptions.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            VariantPicker(
                options = display.variantOptions,
                selectedVariantId = selectedVariantId,
                onSelected = onVariantSelected,
            )
        }

        if (display.extraSourceIds.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Rujukan: ${display.extraSourceIds.joinToString(", ")}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (showDivider) {
            Spacer(Modifier.height(if (isCompactAyah) 8.dp else 12.dp))
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.surfaceVariant,
            )
        }
    }
}

private fun toArabicIndic(number: Int): String {
    val digits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return number.toString().map { ch ->
        val idx = ch - '0'
        if (idx in 0..9) digits[idx] else ch
    }.joinToString("")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VariantPicker(
    options: List<id.majmu.pondok.data.VariantOption>,
    selectedVariantId: String?,
    onSelected: (String?) -> Unit,
) {
    Column {
        Text(
            text = "Pilihan bacaan",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            options.forEach { option ->
                val isSelected = option.id == selectedVariantId
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelected(option.id) },
                    leadingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    } else {
                        null
                    },
                    label = { Text(option.label) },
                    modifier = Modifier.semantics {
                        contentDescription = "Pilihan bacaan ${option.label}"
                    },
                )
            }
        }
    }
}

@Composable
private fun RepeatMarker(
    label: String,
    targetCount: Int?,
    modifier: Modifier = Modifier,
) {
    var count by remember(label, targetCount) { mutableIntStateOf(0) }
    val haptic = LocalHapticFeedback.current
    val isInteractive = targetCount != null && targetCount > 0
    val isDone = isInteractive && count >= targetCount

    val containerColor by animateColorAsState(
        targetValue = if (isDone) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        },
        label = "repeatContainer",
    )
    val contentColor by animateColorAsState(
        targetValue = if (isDone) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSecondaryContainer
        },
        label = "repeatContent",
    )

    Surface(
        modifier = modifier
            .then(
                if (isInteractive) {
                    Modifier
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            count = if (count >= targetCount!!) 0 else count + 1
                        }
                        .semantics {
                            contentDescription = "$label. Hitungan saat ini $count dari $targetCount. Ketuk untuk menghitung."
                        }
                } else {
                    Modifier
                },
            ),
        color = containerColor,
        shape = RoundedCornerShape(10.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = if (isDone) Icons.Filled.Check else Icons.Filled.Refresh,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = if (isInteractive && count > 0) {
                    if (isDone) "$label • Selesai" else "$label ($count/$targetCount)"
                } else {
                    label
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = contentColor,
            )
        }
    }
}

@Composable
private fun TableOfContentsSheet(
    entryTitle: String,
    items: List<Pair<Int, String>>,
    onSelectItem: (Int) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 36.dp),
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.List,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column {
                    Text("Daftar bagian", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = entryTitle,
                        style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
        }

        itemsIndexed(items, key = { idx, pair -> "toc-$idx-${pair.first}" }) { _, (listIndex, label) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectItem(listIndex) }
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
        }
    }
}

@Composable
private fun SourcesFooter(state: ReaderUiState, onOpenSources: () -> Unit) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .clickable(onClick = onOpenSources),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(14.dp),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Column(Modifier.weight(1f)) {
                Text("Sumber dan atribusi", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = state.entrySources.joinToString(", ") { it.publisher }.ifBlank {
                        "Belum ada sumber tercatat untuk bacaan ini."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SourcesSheet(
    entryTitle: String,
    entrySources: List<Source>,
    editorialNotes: List<String>,
    onOpenUrl: (String) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 40.dp),
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column {
                    Text("Sumber bacaan", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = entryTitle,
                        style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        items(entrySources.size, key = { entrySources[it].id }) { index ->
            val source = entrySources[index]
            Column(Modifier.padding(vertical = 8.dp)) {
                Text(
                    text = source.title,
                    style = MaterialTheme.typography.titleSmall.copy(textDirection = TextDirection.Ltr),
                )
                Text(
                    text = source.publisher,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .clickable { onOpenUrl(source.url) }
                        .padding(vertical = 2.dp)
                        .semantics { contentDescription = "Buka tautan ${source.title} di peramban" },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = source.url,
                        style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                }
                source.licenseUrl?.let { license ->
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Lisensi: $license",
                        style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clickable { onOpenUrl(license) }
                            .semantics { contentDescription = "Buka lisensi ${source.title}" },
                    )
                }
                source.usageId?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(text = it, style = MaterialTheme.typography.bodySmall)
                }
                source.copyrightNotice?.let { notice ->
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(
                            text = notice,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                textDirection = TextDirection.Ltr,
                            ),
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                )
            }
        }

        if (editorialNotes.isNotEmpty()) {
            item {
                Spacer(Modifier.height(8.dp))
                Text("Catatan penyunting", style = MaterialTheme.typography.titleSmall)
                editorialNotes.forEach { note ->
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr),
                    )
                }
            }
        }
    }
}

private const val SIZE_STEP = 2f
