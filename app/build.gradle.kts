import com.android.build.api.artifact.SingleArtifact
import java.security.MessageDigest
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.roborazzi)
}

// Local builds read keystore.properties. CI passes the same four values as environment variables.
val signing = Properties().apply {
    rootProject.file("keystore.properties").takeIf { it.exists() }?.inputStream()?.use(::load)
}
fun secret(key: String, env: String): String? = signing.getProperty(key) ?: System.getenv(env)
val releaseKeystore = secret("storeFile", "TAPESTRY_KEYSTORE_FILE")

// The installed app that over-the-air patches build on. Its version only moves when a patch can't do the job.
val clientVersion: String = Properties().apply { rootProject.file("client/client.properties").inputStream().use(::load) }.getProperty("version")
val clientCode = clientVersion.split(".").map(String::toInt).let { (major, minor, patch) -> major * 10_000 + minor * 100 + patch }

android {
    namespace = "io.github.devnadeemashraf.tapestry"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = "io.github.devnadeemashraf.tapestry"
        minSdk = 26
        targetSdk = 37
        versionCode = providers.gradleProperty("tapestry.versionCode").getOrElse("$clientCode").toInt()
        versionName = providers.gradleProperty("tapestry.versionName").getOrElse("$clientVersion-dev")
        buildConfigField("int", "CLIENT_CODE", "$clientCode")
        manifestPlaceholders["client"] = "$clientCode"
    }

    signingConfigs {
        if (releaseKeystore != null) create("release") {
            storeFile = rootProject.file(releaseKeystore)
            storePassword = secret("storePassword", "TAPESTRY_KEYSTORE_PASSWORD")
            keyAlias = secret("keyAlias", "TAPESTRY_KEY_ALIAS")
            keyPassword = secret("keyPassword", "TAPESTRY_KEY_PASSWORD")
        }
    }

    buildTypes {
        debug { applicationIdSuffix = ".debug" }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("release")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions.unitTests.isIncludeAndroidResources = true
    packaging.resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
}

kotlin { jvmToolchain(21) }

dependencies {
    implementation(project(":core"))
    implementation(project(":data"))
    implementation(project(":updates"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.navigation.suite)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.runtime)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.core.ktx)
    implementation(libs.splashscreen)
    implementation(libs.coroutines.android)

    testImplementation(platform(libs.compose.bom))
    testImplementation(testFixtures(project(":core")))
    testImplementation(libs.archunit)
    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.compose.ui.test)
    debugImplementation(libs.compose.ui.test.manifest)
}

tasks.withType<Test>().configureEach {
    // Drawing screens is slow, so classes run side by side.
    maxParallelForks = (Runtime.getRuntime().availableProcessors() / 4).coerceIn(1, 3)
    maxHeapSize = "2g"
}

// ---- What a patch can't change. Android reads these from the installed APK, never from a patch.
//      ./gradlew :app:checkClient fails when one changed. :app:freezeClient records them for a new client version.

abstract class ClientContract : DefaultTask() {
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val manifest: RegularFileProperty

    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val symbols: RegularFileProperty

    @get:InputFiles @get:PathSensitive(PathSensitivity.RELATIVE) abstract val nativeLibs: DirectoryProperty

    @get:InputFiles @get:PathSensitive(PathSensitivity.RELATIVE) abstract val fixedFiles: ConfigurableFileCollection

    @get:Internal abstract val root: DirectoryProperty

    @get:Internal abstract val client: DirectoryProperty

    protected fun frozenManifestFile() = client.file("AndroidManifest.xml").get().asFile
    protected fun frozenFilesFile() = client.file("fixed-files.txt").get().asFile
    protected fun frozenIdsFile() = client.file("resource-ids.txt").get().asFile

    protected fun currentManifest() = manifest.get().asFile.readText().replace("\r\n", "\n")
        .replace(Regex("""\s+android:version(Code|Name)="[^"]*""""), "")

    protected fun currentFiles(): String {
        fun hash(file: File): String {
            val bytes = if (file.extension in setOf("xml", "json", "kt")) file.readText().replace("\r\n", "\n").toByteArray() else file.readBytes()
            return MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        }
        val libs = nativeLibs.get().asFile.let { dir -> dir.walk().filter { it.isFile }.map { it.relativeTo(dir).invariantSeparatorsPath to it } }
        val files = fixedFiles.files.asSequence().map { it.relativeTo(root.get().asFile).invariantSeparatorsPath to it }
        return (libs + files).sortedBy { it.first }.joinToString("") { (path, file) -> "${hash(file)}  $path\n" }
    }

    /** "type/name" to id. R.txt writes dots in style names as underscores, so the frozen names do too. */
    protected fun currentIds() = symbols.get().asFile.readLines().map { it.split(' ') }
        .filter { it.size == 4 && it[0] == "int" && it[1] != "styleable" }.associate { "${it[1]}/${it[2]}" to it[3].lowercase() }

    protected fun frozenIds() = frozenIdsFile().readLines().filter { " = " in it }.associate {
        val (name, id) = it.split(" = ")
        name.substringAfter(':').replace('.', '_') to id.trim().lowercase()
    }
}

abstract class CheckClient : ClientContract() {
    @TaskAction fun check() {
        val problems = buildList {
            if (frozenManifestFile().readText().replace("\r\n", "\n") != currentManifest()) add("the merged manifest")
            val old = frozenFilesFile().readText().replace("\r\n", "\n").lines().toSet()
            currentFiles().lines().filter { it !in old }.forEach { add(it.substringAfter("  ")) }
            old.map {
                it.substringAfter("  ")
            }.filter { name -> name.isNotEmpty() && currentFiles().lines().none { it.endsWith("  $name") } }.forEach { add("$it (removed)") }
        }
        if (problems.isNotEmpty()) throw GradleException(
            "This change can't reach phones over the air:\n" + problems.joinToString("\n") { "  - $it" } +
                "\nEither undo it, or make it a new client: raise the version in client/client.properties and run ./gradlew :app:freezeClient",
        )
        val frozen = frozenIds()
        val moved = currentIds().filter { (name, id) -> frozen[name] != id }.keys
        if (moved.isNotEmpty()) throw GradleException(
            "New resources need a fixed ID: ${moved.take(5)}${if (moved.size > 5) " and ${moved.size - 5} more" else ""}. " +
                "Run ./gradlew :app:freezeIds and commit client/resource-ids.txt. This can still go out over the air.",
        )
    }
}

abstract class FreezeClient : ClientContract() {
    @get:Internal abstract val emittedIds: RegularFileProperty

    @get:Input abstract val idsOnly: Property<Boolean>

    @TaskAction fun freeze() {
        if (!idsOnly.get()) {
            frozenManifestFile().writeText(currentManifest())
            frozenFilesFile().writeText(currentFiles())
        }
        frozenIdsFile().writeText(emittedIds.get().asFile.readLines().filter { it.isNotBlank() }.sorted().joinToString("\n", postfix = "\n"))
    }
}

val frozenIdsFile = rootProject.file("client/resource-ids.txt")

androidComponents.onVariants(androidComponents.selector().withBuildType("release")) { variant ->
    // set(), because addAll() on this property is ignored without a word.
    if (frozenIdsFile.exists()) variant.androidResources.aaptAdditionalParameters.set(listOf("--stable-ids", frozenIdsFile.path))

    fun ClientContract.read() {
        group = "verification"
        manifest = variant.artifacts.get(SingleArtifact.MERGED_MANIFEST)
        symbols = variant.artifacts.get(SingleArtifact.RUNTIME_SYMBOL_LIST)
        nativeLibs = variant.artifacts.get(SingleArtifact.MERGED_NATIVE_LIBS)
        fixedFiles.from(
            fileTree("src/main/res") {
                include(
                    "layout/**",
                    "xml/**",
                    "mipmap*/**",
                    "values*/themes.xml",
                    "drawable/ic_launcher*",
                    "drawable/ic_notification.xml",
                    "drawable-nodpi/widget_preview.png",
                )
            },
            "src/main/kotlin/io/github/devnadeemashraf/tapestry/update/PatchFactory.kt",
            rootProject.file("updates/src/main/kotlin/io/github/devnadeemashraf/tapestry/updates/PatchFolder.kt"),
            // A patch that changed the database could not be rolled back.
            rootProject.fileTree("data/schemas"),
        )
        root = rootProject.layout.projectDirectory
        client = rootProject.layout.projectDirectory.dir("client")
    }
    tasks.register<CheckClient>("checkClient") {
        description = "Fails when a change needs a new client version."
        read()
        outputs.upToDateWhen { false }
    }
    fun freeze(name: String, ids: Boolean) = tasks.register<FreezeClient>(name) {
        description = if (ids) "Gives new resources a fixed ID." else "Records everything a patch can't change."
        read()
        // The Android plugin writes this list while linking, but doesn't offer it as an artifact.
        emittedIds = layout.buildDirectory.file("intermediates/stable_resource_ids_file/release/processReleaseResources/stableIds.txt")
        idsOnly = ids
        outputs.upToDateWhen { false }
    }
    freeze("freezeClient", false)
    freeze("freezeIds", true)
}
