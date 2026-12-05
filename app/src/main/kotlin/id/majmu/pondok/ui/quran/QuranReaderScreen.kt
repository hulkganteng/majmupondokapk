package id.majmu.pondok.ui.quran

import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import id.majmu.pondok.data.quran.AyahItem
import id.majmu.pondok.data.quran.QuranReadingMode
import id.majmu.pondok.data.quran.SurahDetail
import id.majmu.pondok.ui.components.ErrorPanel
import id.majmu.pondok.ui.components.LoadingPanel
import id.majmu.pondok.ui.theme.arabicTextStyle
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val QURAN_SIZE_STEP = 2f
private const val MUSHAF_CHUNK_SIZE = 8

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranReaderRoute(
    container: AppContainer,
    surahNomor: Int,
    onBack: () -> Unit,
    onNavigateSurah: (Int) -> Unit,
) {
    val viewModel: QuranReaderViewModel = viewModel(
        key = "quran-$surahNomor",
        factory = QuranReaderViewModel.factory(container, surahNomor),
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    QuranReaderScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onModeChange = viewModel::onModeChange,
        onToggleLatin = viewModel::onToggleLatin,
        onTextSizeChange = viewModel::onArabicTextSizeChange,
        onNavigateSurah = onNavigateSurah,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranReaderScreen(
    state: QuranReaderUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onModeChange: (QuranReadingMode) -> Unit,
    onToggleLatin: () -> Unit,
    onTextSizeChange: (Float) -> Unit,
    onNavigateSurah: (Int) -> Unit,
) {
    val surah = state.surah
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    var showAyahJump by remember { mutableStateOf(false) }
    var showInfo by remember { mutableStateOf(false) }
    var showTextSettings by remember { mutableStateOf(false) }
    val jumpSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val infoSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val textSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var playingAyah by remember { mutableIntStateOf(-1) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    fun stopAudio() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        playingAyah = -1
    }

    fun playAudio(ayahNomor: Int, audioMap: Map<String, String>) {
        if (playingAyah == ayahNomor) {
            stopAudio()
            return
        }
        val url = audioMap["05"] ?: audioMap.values.firstOrNull() ?: return
        stopAudio()
        playingAyah = ayahNomor
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build(),
                )
                setDataSource(url)
                setOnPreparedListener { it.start() }
                setOnCompletionListener { stopAudio() }
                setOnErrorListener { _, _, _ ->
                    stopAudio()
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        }.onFailure {
            stopAudio()
        }
    }

    DisposableEffect(surah?.nomor) {
        onDispose { stopAudio() }
    }

    val showScrollToTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 2 }
    }
    val itemCount = remember(surah, state.mode) {
        if (surah == null) 1
        else if (state.mode == QuranReadingMode.TRANSLATION) surah.ayat.size
        else (surah.ayat.size + MUSHAF_CHUNK_SIZE - 1) / MUSHAF_CHUNK_SIZE
    }
    val scrollProgress by remember(itemCount) {
        derivedStateOf {
            if (itemCount <= 1) 0f
            else (listState.firstVisibleItemIndex.toFloat() / itemCount.toFloat()).coerceIn(0f, 1f)
        }
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = if (surah != null) "${surah.nomor}. ${surah.namaLatin}" else "Al-Qur'an",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Ltr),
                            )
                            if (surah != null) {
                                Text(
                                    text = "${surah.arti} • ${surah.jumlahAyat} ayat",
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
                        if (surah != null) {
                            TextButton(
                                onClick = { showTextSettings = true },
                                modifier = Modifier.semantics { contentDescription = "Atur ukuran huruf Arab" },
                            ) {
                                Text(
                                    text = "Aa",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            IconButton(
                                onClick = { showAyahJump = true },
                                modifier = Modifier.semantics { contentDescription = "Pilih ayat" },
                            ) {
                                Icon(Icons.AutoMirrored.Filled.List, contentDescription = null)
                            }
                            IconButton(
                                onClick = { showInfo = true },
                                modifier = Modifier.semantics { contentDescription = "Informasi surat" },
                            ) {
                                Icon(Icons.Filled.Info, contentDescription = null)
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                )
                if (surah != null) {
                    LinearProgressIndicator(
                        progress = { scrollProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp),
                        trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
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
                    modifier = Modifier.semantics { contentDescription = "Kembali ke awal surat" },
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
                state.isLoading -> LoadingPanel(
                    modifier = Modifier.fillMaxSize(),
                    message = "Memuat surat…",
                )

                state.errorMessage != null -> Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                ) {
                    ErrorPanel(
                        message = "Surat gagal dimuat.",
                        detail = state.errorMessage,
                        onRetry = onRetry,
                    )
                }

                surah != null -> QuranReaderContent(
                    surah = surah,
                    state = state,
                    listState = listState,
                    playingAyah = playingAyah,
                    onModeChange = onModeChange,
                    onToggleLatin = onToggleLatin,
                    onPlayAudio = ::playAudio,
                    onNavigateSurah = onNavigateSurah,
                )
            }
        }
    }

    if (showTextSettings) {
        ModalBottomSheet(
            onDismissRequest = { showTextSettings = false },
            sheetState = textSheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            QuranTextSizeSheet(
                currentSizeSp = state.arabicTextSizeSp,
                onTextSizeChange = onTextSizeChange,
            )
        }
    }

    if (showAyahJump && surah != null) {
        ModalBottomSheet(
            onDismissRequest = { showAyahJump = false },
            sheetState = jumpSheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            AyahJumpSheet(
                surah = surah,
                onSelectAyah = { ayahIndex ->
                    showAyahJump = false
                    val targetIndex = if (state.mode == QuranReadingMode.TRANSLATION) {
                        1 + ayahIndex
                    } else {
                        1 + (ayahIndex / MUSHAF_CHUNK_SIZE)
                    }
                    coroutineScope.launch { listState.animateScrollToItem(targetIndex) }
                },
            )
        }
    }

    if (showInfo && surah != null) {
        ModalBottomSheet(
            onDismissRequest = { showInfo = false },
            sheetState = infoSheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            SurahInfoSheet(surah = surah)
        }
    }
}

@Composable
private fun QuranReaderContent(
    surah: SurahDetail,
    state: QuranReaderUiState,
    listState: LazyListState,
    playingAyah: Int,
    onModeChange: (QuranReadingMode) -> Unit,
    onToggleLatin: () -> Unit,
    onPlayAudio: (Int, Map<String, String>) -> Unit,
    onNavigateSurah: (Int) -> Unit,
) {
    val mushafChunks = remember(surah.ayat) { surah.ayat.chunked(MUSHAF_CHUNK_SIZE) }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 84.dp),
    ) {
        item(key = "quran-header") {
            QuranHeaderAndControls(
                surah = surah,
                state = state,
                playingFull = playingAyah == 0,
                onPlayFull = { onPlayAudio(0, surah.audioFull) },
                onModeChange = onModeChange,
                onToggleLatin = onToggleLatin,
            )
        }

        if (state.mode == QuranReadingMode.TRANSLATION) {
            itemsIndexed(surah.ayat, key = { _, a -> "ayat-${a.nomorAyat}" }) { index, ayat ->
                AyahTranslationBlock(
                    ayat = ayat,
                    arabicSizeSp = state.arabicTextSizeSp,
                    showLatin = state.showLatin,
                    isPlaying = playingAyah == ayat.nomorAyat,
                    onPlayClick = { onPlayAudio(ayat.nomorAyat, ayat.audio) },
                    showDivider = index < surah.ayat.lastIndex,
                )
            }
        } else {
            itemsIndexed(mushafChunks, key = { idx, _ -> "mushaf-$idx" }) { _, chunk ->
                MushafChunkBlock(
                    ayatChunk = chunk,
                    arabicSizeSp = state.arabicTextSizeSp,
                )
            }
        }

        item(key = "surah-nav-footer") {
            SurahNavigationFooter(
                nomor = surah.nomor,
                onNavigateSurah = onNavigateSurah,
            )
        }
    }
}

@Composable
private fun QuranHeaderAndControls(
    surah: SurahDetail,
    state: QuranReaderUiState,
    playingFull: Boolean,
    onPlayFull: () -> Unit,
    onModeChange: (QuranReadingMode) -> Unit,
    onToggleLatin: () -> Unit,
) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = surah.nama,
                    style = arabicTextStyle(26f).copy(textDirection = TextDirection.Rtl),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${surah.namaLatin} • ${surah.arti}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${surah.tempatTurun} • ${surah.jumlahAyat} ayat",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                )
                if (surah.audioFull.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(onClick = onPlayFull) {
                        Icon(
                            imageVector = if (playingFull) Icons.Filled.Close else Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (playingFull) "Hentikan murottal" else "Putar murottal")
                    }
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            FilterChip(
                selected = state.mode == QuranReadingMode.TRANSLATION,
                onClick = { onModeChange(QuranReadingMode.TRANSLATION) },
                label = { Text("Terjemahan") },
            )
            FilterChip(
                selected = state.mode == QuranReadingMode.MUSHAF,
                onClick = { onModeChange(QuranReadingMode.MUSHAF) },
                label = { Text("Mode mushaf") },
            )
            if (state.mode == QuranReadingMode.TRANSLATION) {
                FilterChip(
                    selected = state.showLatin,
                    onClick = onToggleLatin,
                    label = { Text("Latin") },
                )
            }
        }

        if (surah.nomor != 1 && surah.nomor != 9) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيْمِ",
                    style = arabicTextStyle(state.arabicTextSizeSp * 1.04f)
                        .copy(textDirection = TextDirection.Rtl),
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun QuranTextSizeSheet(
    currentSizeSp: Float,
    onTextSizeChange: (Float) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Ukuran huruf Arab",
            style = MaterialTheme.typography.titleMedium,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            FilledTonalIconButton(
                onClick = { onTextSizeChange(currentSizeSp - QURAN_SIZE_STEP) },
                enabled = currentSizeSp > UserPreferences.MIN_ARABIC_TEXT_SIZE,
                modifier = Modifier
                    .size(40.dp)
                    .semantics { contentDescription = "Perkecil ukuran huruf Arab" },
            ) {
                Text("A−", style = MaterialTheme.typography.labelLarge)
            }
            Slider(
                value = currentSizeSp,
                onValueChange = { raw ->
                    onTextSizeChange((raw / QURAN_SIZE_STEP).roundToInt() * QURAN_SIZE_STEP)
                },
                valueRange = UserPreferences.MIN_ARABIC_TEXT_SIZE..UserPreferences.MAX_ARABIC_TEXT_SIZE,
                modifier = Modifier
                    .weight(1f)
                    .semantics { contentDescription = "Geser untuk mengatur ukuran huruf Arab" },
            )
            FilledTonalIconButton(
                onClick = { onTextSizeChange(currentSizeSp + QURAN_SIZE_STEP) },
                enabled = currentSizeSp < UserPreferences.MAX_ARABIC_TEXT_SIZE,
                modifier = Modifier
                    .size(40.dp)
                    .semantics { contentDescription = "Perbesar ukuran huruf Arab" },
            ) {
                Text("A+", style = MaterialTheme.typography.labelLarge)
            }
        }
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيْمِ",
                style = arabicTextStyle(currentSizeSp).copy(textDirection = TextDirection.Rtl),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            )
        }
    }
}

@Composable
private fun AyahTranslationBlock(
    ayat: AyahItem,
    arabicSizeSp: Float,
    showLatin: Boolean,
    isPlaying: Boolean,
    onPlayClick: () -> Unit,
    showDivider: Boolean,
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val annotatedArabic = remember(ayat.teksArab, ayat.nomorAyat, primaryColor) {
        buildAnnotatedString {
            append(ayat.teksArab.trim())
            append("  ")
            withStyle(SpanStyle(color = primaryColor, fontWeight = FontWeight.SemiBold)) {
                append("﴿${toArabicIndicNumber(ayat.nomorAyat)}﴾")
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.size(30.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "${ayat.nomorAyat}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            if (ayat.audio.isNotEmpty()) {
                IconButton(
                    onClick = onPlayClick,
                    modifier = Modifier
                        .size(36.dp)
                        .semantics {
                            contentDescription = if (isPlaying) {
                                "Hentikan audio ayat ${ayat.nomorAyat}"
                            } else {
                                "Putar audio ayat ${ayat.nomorAyat}"
                            }
                        },
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Close else Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = annotatedArabic,
            style = arabicTextStyle(arabicSizeSp).copy(textDirection = TextDirection.Rtl),
            textAlign = TextAlign.Right,
            modifier = Modifier.fillMaxWidth(),
        )

        if (showLatin && ayat.teksLatin.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = ayat.teksLatin.trim(),
                style = MaterialTheme.typography.bodySmall.copy(
                    textDirection = TextDirection.Ltr,
                    fontStyle = FontStyle.Italic,
                ),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (ayat.teksIndonesia.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = ayat.teksIndonesia.trim(),
                style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.86f),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (showDivider) {
            Spacer(Modifier.height(14.dp))
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
            )
        }
    }
}

@Composable
private fun MushafChunkBlock(
    ayatChunk: List<AyahItem>,
    arabicSizeSp: Float,
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val mushafText = remember(ayatChunk, primaryColor) {
        buildAnnotatedString {
            ayatChunk.forEachIndexed { idx, ayat ->
                append(ayat.teksArab.trim())
                append(" ")
                withStyle(SpanStyle(color = primaryColor, fontWeight = FontWeight.SemiBold)) {
                    append("﴿${toArabicIndicNumber(ayat.nomorAyat)}﴾")
                }
                if (idx < ayatChunk.lastIndex) append("  ")
            }
        }
    }

    Text(
        text = mushafText,
        style = arabicTextStyle(arabicSizeSp).copy(textDirection = TextDirection.Rtl),
        textAlign = TextAlign.Right,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 6.dp),
    )
}

@Composable
private fun SurahNavigationFooter(
    nomor: Int,
    onNavigateSurah: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (nomor > 1) {
            OutlinedButton(
                onClick = { onNavigateSurah(nomor - 1) },
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Surat ${nomor - 1}")
            }
        } else {
            Spacer(Modifier.weight(1f))
        }

        if (nomor < 114) {
            OutlinedButton(
                onClick = { onNavigateSurah(nomor + 1) },
                modifier = Modifier.weight(1f),
            ) {
                Text("Surat ${nomor + 1}")
                Spacer(Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
            }
        } else {
            Spacer(Modifier.weight(1f))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AyahJumpSheet(
    surah: SurahDetail,
    onSelectAyah: (Int) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 36.dp),
    ) {
        item {
            Text("Pilih ayat", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${surah.namaLatin} • ${surah.jumlahAyat} ayat",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                surah.ayat.forEachIndexed { idx, ayat ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .size(width = 52.dp, height = 40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectAyah(idx) },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${ayat.nomorAyat}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SurahInfoSheet(surah: SurahDetail) {
    val cleanDesc = remember(surah.deskripsi) {
        surah.deskripsi.replace(Regex("<[^>]*>"), "").trim()
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(
                text = "${surah.nomor}. ${surah.namaLatin} (${surah.nama})",
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${surah.arti} • ${surah.tempatTurun} • ${surah.jumlahAyat} ayat",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        if (cleanDesc.isNotBlank()) {
            item {
                Text(
                    text = cleanDesc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Teks dan terjemahan bersumber dari Kementerian Agama RI melalui EQuran.id.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }
    }
}

private fun toArabicIndicNumber(number: Int): String {
    val digits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return number.toString().map { ch ->
        val idx = ch - '0'
        if (idx in 0..9) digits[idx] else ch
    }.joinToString("")
}
