plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kover)
    alias(libs.plugins.pitest)
}

kotlin { jvmToolchain(21) }

dependencies {
    testImplementation(libs.junit)
}

// Changes the reader in small ways and fails if the tests don't notice: ./gradlew :ncmc:pitest
pitest {
    pitestVersion = libs.versions.pitest
    targetClasses = setOf("io.github.devnadeemashraf.tapestry.ncmc.*")
    excludedTestClasses = setOf("*.HostileCardTest")
    // Null checks that the Kotlin compiler adds are not ours to test.
    avoidCallsTo = setOf("kotlin.jvm.internal", "kotlin.ResultKt")
    threads = 3
    mutationThreshold = 80
    outputFormats = setOf("HTML", "XML")
    timestampedReports = false
}
