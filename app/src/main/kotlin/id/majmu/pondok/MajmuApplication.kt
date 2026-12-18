package id.majmu.pondok

import android.app.Application
import android.content.Context
import id.majmu.pondok.data.MajmuRepository
import id.majmu.pondok.data.PreferencesStore
import id.majmu.pondok.data.ReleasePolicy
import id.majmu.pondok.data.qasidah.QasidahRepository
import id.majmu.pondok.data.quran.QuranRepository

class MajmuApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/** Wiring sederhana UI -> ViewModel -> Repository/DataStore. */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val releasePolicy: ReleasePolicy = ReleasePolicy(
        publicOnly = BuildConfig.PUBLIC_ONLY,
        approvedDatasetVersion = BuildConfig.APPROVED_DATASET_VERSION,
        approvedEntryIds = BuildConfig.APPROVED_ENTRY_IDS
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet(),
    )

    val repository: MajmuRepository = MajmuRepository(appContext, releasePolicy)

    val quranRepository: QuranRepository = QuranRepository(appContext)

    val qasidahRepository: QasidahRepository = QasidahRepository(appContext)

    val preferences: PreferencesStore = PreferencesStore(appContext)
}
