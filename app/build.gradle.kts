import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.zip.ZipFile

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// ---------------------------------------------------------------------------
// Sumber data & daftar persetujuan pengampu
// ---------------------------------------------------------------------------
// majmu.json asli hanya dipakai build internal. Build publik mengemas turunan
// yang dihasilkan dari daftar persetujuan di bawah ini.
val sourceDataset: File = rootProject.file("majmu.json")
val approvalsFile: File = run {
    val override = providers.gradleProperty("majmuApprovalsFile").orNull
    if (override != null) rootProject.file(override) else rootProject.file("config/public_approvals.json")
}

/** Baca daftar persetujuan. Daftar kosong berarti belum ada izin rilis. */
fun readApprovals(file: File): Pair<String, List<String>> {
    if (!file.isFile) throw GradleException(
        "Daftar persetujuan tidak ditemukan: ${file.path}. " +
            "Buat config/public_approvals.json berisi dataset_version dan daftar ID entri yang disetujui."
    )
    val root = JsonSlurper().parse(file, "UTF-8") as Map<*, *>
    val version = root["dataset_version"] as? String
        ?: throw GradleException("${file.path}: field dataset_version wajib ada.")
    val entries = (root["entries"] as? List<*>)?.map {
        it as? String ?: throw GradleException("${file.path}: entries harus berisi ID entri (string).")
    } ?: throw GradleException("${file.path}: field entries wajib ada.")
    return version to entries
}

val approvals: Pair<String, List<String>> =
    if (approvalsFile.isFile) readApprovals(approvalsFile) else ("" to emptyList())

// ---------------------------------------------------------------------------
// Task derivasi dataset publik
// ---------------------------------------------------------------------------
abstract class DerivePublicDataset : DefaultTask() {

    @get:InputFile
    abstract val sourceJson: RegularFileProperty

    @get:InputFile
    abstract val approvalsJson: RegularFileProperty

    /** Direktori ini dipakai sebagai root aset, jadi berkasnya bernama majmu.json. */
    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun derive() {
        val slurper = JsonSlurper()
        val source = slurper.parse(sourceJson.get().asFile, "UTF-8") as Map<*, *>
        val approvalsRoot = slurper.parse(approvalsJson.get().asFile, "UTF-8") as Map<*, *>

        val datasetVersion = source["schema_version"] as? String
            ?: throw GradleException("majmu.json: schema_version tidak ditemukan.")
        val approvedVersion = approvalsRoot["dataset_version"] as? String
        val approvedIds = (approvalsRoot["entries"] as? List<*>).orEmpty().filterIsInstance<String>()

        if (approvedIds.isEmpty()) {
            throw GradleException(
                "Build publik diblokir: daftar persetujuan kosong untuk dataset $datasetVersion. " +
                    "Isi config/public_approvals.json dengan ID entri yang disetujui pengampu."
            )
        }
        if (approvedVersion != datasetVersion) {
            throw GradleException(
                "Build publik diblokir: daftar persetujuan berlaku untuk versi '${approvedVersion}', " +
                    "sedangkan dataset adalah '$datasetVersion'. Persetujuan harus diperbarui pengampu."
            )
        }

        val allEntries = (source["entries"] as? List<*>).orEmpty().filterIsInstance<Map<*, *>>()
        val knownIds = allEntries.mapNotNull { it["id"] as? String }.toSet()
        val unknown = approvedIds.filterNot { it in knownIds }
        if (unknown.isNotEmpty()) {
            throw GradleException("Build publik diblokir: ID entri tidak ada di dataset: ${unknown.joinToString()}.")
        }

        val approved = allEntries.filter { (it["id"] as? String) in approvedIds }
        val usedSourceIds = approved.flatMap { entry ->
            val entrySources = (entry["source_ids"] as? List<*>).orEmpty().filterIsInstance<String>()
            val segmentSources = (entry["segments"] as? List<*>).orEmpty()
                .filterIsInstance<Map<*, *>>()
                .flatMap { (it["source_ids"] as? List<*>).orEmpty().filterIsInstance<String>() }
            entrySources + segmentSources
        }.toSet()
        val approvedSources = (source["sources"] as? List<*>).orEmpty()
            .filterIsInstance<Map<*, *>>()
            .filter { (it["id"] as? String) in usedSourceIds }

        // Jejak berkas internal dibuang; teks Arab tidak disentuh.
        val cleanEntries = approved.map { entry ->
            val copy = LinkedHashMap<Any?, Any?>(entry)
            copy.remove("original_filename")
            copy
        }

        val statusCounts = LinkedHashMap<String, Int>()
        cleanEntries.forEach { entry ->
            val status = entry["status"] as? String ?: return@forEach
            statusCounts[status] = (statusCounts[status] ?: 0) + 1
        }
        val segmentCount = cleanEntries.sumOf { (it["segments"] as? List<*>)?.size ?: 0 }

        val derived = LinkedHashMap<String, Any?>()
        listOf("schema_version", "dataset", "language", "arabic_direction", "generated_date").forEach { key ->
            if (source.containsKey(key)) derived[key] = source[key]
        }
        derived["summary"] = linkedMapOf(
            "entry_count" to cleanEntries.size,
            "segment_count" to segmentCount,
            "entry_status_counts" to statusCounts,
        )
        if (source.containsKey("status_definitions_id")) {
            derived["status_definitions_id"] = source["status_definitions_id"]
        }
        if (source.containsKey("display_fields_id")) {
            derived["display_fields_id"] = source["display_fields_id"]
        }
        derived["sources"] = approvedSources
        derived["entries"] = cleanEntries

        val outFile = outputDir.get().asFile.resolve("majmu.json")
        outFile.parentFile.mkdirs()
        outFile.writeText(JsonOutput.prettyPrint(JsonOutput.toJson(derived)) + "\n", Charsets.UTF_8)
        logger.lifecycle(
            "Dataset publik dibuat: ${cleanEntries.size} entri, ${approvedSources.size} sumber, $segmentCount segmen."
        )
    }
}

val derivePublicDataset = tasks.register<DerivePublicDataset>("derivePublicDataset") {
    description = "Menghasilkan turunan majmu.json hanya dari entri yang disetujui pengampu."
    group = "majmu"
    sourceJson.set(sourceDataset)
    approvalsJson.set(approvalsFile)
    outputDir.set(layout.buildDirectory.dir("generated/majmuPublicAssets"))
}

android {
    namespace = "id.majmu.pondok"
    compileSdk = 36

    defaultConfig {
        applicationId = "id.majmu.pondok"
        minSdk = 24
        targetSdk = 36
        versionCode = 2
        versionName = "1.1.0"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    flavorDimensions += "edition"
    productFlavors {
        create("internal") {
            dimension = "edition"
            applicationIdSuffix = ".internal"
            versionNameSuffix = "-internal"
            buildConfigField("boolean", "PUBLIC_ONLY", "false")
            buildConfigField("String", "APPROVED_DATASET_VERSION", "\"\"")
            buildConfigField("String", "APPROVED_ENTRY_IDS", "\"\"")
        }
        create("public") {
            dimension = "edition"
            buildConfigField("boolean", "PUBLIC_ONLY", "true")
            buildConfigField("String", "APPROVED_DATASET_VERSION", "\"${approvals.first}\"")
            buildConfigField("String", "APPROVED_ENTRY_IDS", "\"${approvals.second.joinToString(",")}\"")
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.isIncludeAndroidResources = false
        unitTests.all { test ->
            test.systemProperty("majmu.project.dir", rootProject.projectDir.absolutePath)
        }
    }

    packaging {
        resources.excludes += setOf("/META-INF/{AL2.0,LGPL2.1}")
    }

    // Build publik hanya mengemas turunan yang dihasilkan derivePublicDataset.
    sourceSets["public"].assets.srcDir(layout.buildDirectory.dir("generated/majmuPublicAssets"))
    sourceSets["testPublic"].kotlin.srcDir("src/testPublic/kotlin")
}

tasks.matching { it.name.startsWith("merge") && it.name.contains("Assets") }.configureEach {
    if (name.contains("Public")) dependsOn(derivePublicDataset)
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

// Test unit publik memeriksa artefak turunan bila sudah dibuat (lihat verifyPublicApk).
tasks.withType<Test>().configureEach {
    if (name.contains("Public", ignoreCase = true)) {
        systemProperty(
            "majmu.public.dataset",
            derivePublicDataset.get().outputDir.get().asFile.resolve("majmu.json").absolutePath,
        )
        systemProperty("majmu.approvals.file", approvalsFile.absolutePath)
    }
}

/** Verifikasi isi APK publik: hanya turunan disetujui, tanpa original_documents. */
val verifyPublicApk = tasks.register("verifyPublicApk") {
    group = "majmu"
    description = "Memeriksa isi APK publik agar tidak memuat aset internal atau entri belum disetujui."
    dependsOn("assemblePublicDebug", derivePublicDataset)

    val apkDir = layout.buildDirectory.dir("outputs/apk/public/debug")
    val derivedFile = derivePublicDataset.get().outputDir.get().asFile.resolve("majmu.json")
    val approvedIds = approvals.second

    doLast {
        val apks = apkDir.get().asFile.listFiles { f -> f.name.endsWith(".apk") }.orEmpty()
        if (apks.isEmpty()) throw GradleException("APK publik tidak ditemukan di ${apkDir.get().asFile}.")
        val apk = apks.first()
        val datasetText = ZipFile(apk).use { zip ->
            val names = zip.entries().toList().map { it.name }
            val jsonAssets = names.filter { it.startsWith("assets/") && it.endsWith(".json") }
            if (jsonAssets != listOf("assets/majmu.json")) {
                throw GradleException(
                    "Aset JSON di APK publik harus hanya assets/majmu.json, ditemukan: $jsonAssets."
                )
            }
            zip.getInputStream(zip.getEntry("assets/majmu.json")).use { it.readBytes().toString(Charsets.UTF_8) }
        }
        val datasetRoot = JsonSlurper().parseText(datasetText) as Map<*, *>
        if (datasetRoot.containsKey("original_documents")) {
            throw GradleException("APK publik memuat original_documents.")
        }
        if ((datasetRoot["entries"] as? List<*>)?.isEmpty() != false) {
            throw GradleException("APK publik tidak memuat entri apa pun.")
        }
        if (datasetText != derivedFile.readText(Charsets.UTF_8)) {
            throw GradleException("Aset di APK publik berbeda dari turunan yang disetujui.")
        }
        val packagedIds = Regex("\"id\"\\s*:\\s*\"([^\"]+)\"").findAll(datasetText)
            .map { it.groupValues[1] }.toSet()
        val approved = approvedIds.toSet()
        if (!packagedIds.containsAll(approved)) {
            throw GradleException("APK publik kehilangan entri yang disetujui: ${approved - packagedIds}.")
        }
        logger.lifecycle("APK publik OK: ${apk.name}, ${approved.size} entri disetujui, tanpa original_documents.")
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.core)
    debugImplementation(libs.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.serialization.json)
    testImplementation(libs.kotlinx.coroutines.test)
}
