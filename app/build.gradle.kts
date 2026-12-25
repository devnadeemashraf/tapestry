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

android {
    namespace = "io.github.devnadeemashraf.tapestry"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = "io.github.devnadeemashraf.tapestry"
        minSdk = 26
        targetSdk = 37
        versionCode = providers.gradleProperty("tapestry.versionCode").getOrElse("1").toInt()
        versionName = providers.gradleProperty("tapestry.versionName").getOrElse("0.1.0-dev")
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
