plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kover)
    `java-test-fixtures`
}

kotlin { jvmToolchain(21) }

dependencies {
    api(project(":ncmc"))
    api(libs.coroutines.core)

    testFixturesApi(libs.junit)
}
