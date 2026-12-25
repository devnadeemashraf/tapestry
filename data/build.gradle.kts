plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.ksp)
}

android {
    namespace = "io.github.devnadeemashraf.tapestry.data"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    buildToolsVersion = "37.0.0"
    defaultConfig.minSdk = 26
    testOptions.unitTests.isIncludeAndroidResources = true
}

kotlin { jvmToolchain(21) }
ksp { arg("room.schemaLocation", "$projectDir/schemas") }

dependencies {
    api(project(":core"))
    implementation(libs.coroutines.android)
    implementation(libs.datastore)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    testImplementation(testFixtures(project(":core")))
    testImplementation(libs.test.core)
    testImplementation(libs.robolectric)
}
