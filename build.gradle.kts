plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.roborazzi) apply false
    alias(libs.plugins.pitest) apply false
    alias(libs.plugins.spotless)
    alias(libs.plugins.detekt)
    alias(libs.plugins.kover)
}

// ---- Format: ./gradlew spotlessApply fixes, spotlessCheck verifies. Rules are in .editorconfig.

spotless {
    kotlin {
        target("*/src/**/*.kt")
        ktlint(libs.versions.ktlint.get())
    }
    kotlinGradle {
        target("*.gradle.kts", "*/*.gradle.kts")
        ktlint(libs.versions.ktlint.get())
    }
}

// ---- Static analysis: ./gradlew detekt. Rules are in config/detekt.yml.

detekt {
    source.setFrom(fileTree(rootDir) { include("*/src/**/*.kt") })
    config.setFrom("config/detekt.yml")
    buildUponDefaultConfig = true
    parallel = true
}

// ---- Coverage: ./gradlew koverHtmlReport. The rules and the reader are held to 90%.

dependencies {
    detektPlugins(libs.compose.rules)
    kover(project(":ncmc"))
    kover(project(":core"))
    kover(project(":updates"))
}

kover.reports {
    verify {
        rule("The card reader, the money rules and the updater stay tested") {
            minBound(90)
        }
    }
}

// ---- One command for everything a pull request must pass.

tasks.register("verify") {
    group = "verification"
    description = "Format, static analysis, every test, coverage and Android lint."
    dependsOn("spotlessCheck", "detekt", "koverVerify")
    dependsOn(":ncmc:test", ":core:test", ":updates:test", ":app:checkClient", ":data:testDebugUnitTest", ":app:testDebugUnitTest", ":app:lintRelease")
}
