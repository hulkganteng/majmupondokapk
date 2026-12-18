package id.majmu.pondok.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import id.majmu.pondok.AppContainer
import id.majmu.pondok.ui.home.HomeRoute
import id.majmu.pondok.ui.qasidah.QasidahListRoute
import id.majmu.pondok.ui.qasidah.QasidahReaderRoute
import id.majmu.pondok.ui.quran.QuranReaderRoute
import id.majmu.pondok.ui.quran.QuranSurahListRoute
import id.majmu.pondok.ui.reader.ReaderRoute

object Routes {
    const val HOME = "home"
    const val READER = "reader/{entryId}?segmentId={segmentId}"
    const val QURAN_LIST = "quran"
    const val QURAN_READER = "quran/{nomor}"
    const val QASIDAH_LIST = "qasidah"
    const val QASIDAH_READER = "qasidah/{qasidahId}"
    const val ARG_ENTRY = "entryId"
    const val ARG_SEGMENT = "segmentId"
    const val ARG_SURAH_NOMOR = "nomor"
    const val ARG_QASIDAH_ID = "qasidahId"

    fun reader(entryId: String, segmentId: String? = null): String =
        "reader/${java.net.URLEncoder.encode(entryId, "UTF-8")}?segmentId=" +
            java.net.URLEncoder.encode(segmentId.orEmpty(), "UTF-8")

    fun quranReader(nomor: Int): String = "quran/$nomor"

    fun qasidahReader(qasidahId: Int): String = "qasidah/$qasidahId"
}

@Composable
fun MajmuNavHost(
    container: AppContainer,
    showTashih: Boolean,
    editionLabel: String,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
        modifier = modifier,
    ) {
        composable(Routes.HOME) {
            HomeRoute(
                container = container,
                showTashih = showTashih,
                editionLabel = editionLabel,
                onOpenEntry = { entryId, segmentId ->
                    navController.navigate(Routes.reader(entryId, segmentId))
                },
                onOpenQuran = {
                    navController.navigate(Routes.QURAN_LIST)
                },
                onOpenQasidah = {
                    navController.navigate(Routes.QASIDAH_LIST)
                },
            )
        }

        composable(Routes.QASIDAH_LIST) {
            QasidahListRoute(
                container = container,
                onBack = { navController.popBackStack() },
                onOpenQasidah = { qasidahId ->
                    navController.navigate(Routes.qasidahReader(qasidahId))
                },
            )
        }

        composable(
            route = Routes.QASIDAH_READER,
            arguments = listOf(navArgument(Routes.ARG_QASIDAH_ID) { type = NavType.IntType }),
        ) { backStackEntry ->
            val qasidahId = backStackEntry.arguments?.getInt(Routes.ARG_QASIDAH_ID) ?: 1
            QasidahReaderRoute(
                container = container,
                qasidahId = qasidahId,
                onBack = { navController.popBackStack() },
                onNavigateQasidah = { nextId ->
                    navController.navigate(Routes.qasidahReader(nextId)) {
                        popUpTo(Routes.QASIDAH_LIST)
                    }
                },
            )
        }

        composable(Routes.QURAN_LIST) {
            QuranSurahListRoute(
                container = container,
                onBack = { navController.popBackStack() },
                onOpenSurah = { nomor ->
                    navController.navigate(Routes.quranReader(nomor))
                },
            )
        }

        composable(
            route = Routes.QURAN_READER,
            arguments = listOf(navArgument(Routes.ARG_SURAH_NOMOR) { type = NavType.IntType }),
        ) { backStackEntry ->
            val nomor = backStackEntry.arguments?.getInt(Routes.ARG_SURAH_NOMOR) ?: 1
            QuranReaderRoute(
                container = container,
                surahNomor = nomor,
                onBack = { navController.popBackStack() },
                onNavigateSurah = { nextNomor ->
                    navController.navigate(Routes.quranReader(nextNomor)) {
                        popUpTo(Routes.QURAN_LIST)
                    }
                },
            )
        }

        composable(
            route = Routes.READER,
            arguments = listOf(
                navArgument(Routes.ARG_ENTRY) { type = NavType.StringType },
                navArgument(Routes.ARG_SEGMENT) {
                    type = NavType.StringType
                    defaultValue = ""
                    nullable = false
                },
            ),
        ) { backStackEntry ->
            val entryId = backStackEntry.arguments?.getString(Routes.ARG_ENTRY).orEmpty()
            val segmentId = backStackEntry.arguments
                ?.getString(Routes.ARG_SEGMENT)
                ?.takeIf { it.isNotBlank() }
            ReaderRoute(
                container = container,
                entryId = entryId,
                segmentId = segmentId,
                showTashih = showTashih,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
