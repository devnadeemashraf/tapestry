package io.github.devnadeemashraf.tapestry

import com.tngtech.archunit.core.domain.JavaClasses
import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.lang.ArchRule
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses
import com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices
import org.junit.Assert.assertTrue
import org.junit.Test

/** The rules in docs/EDD.md section 3. Gradle modules stop most violations. These catch the rest. */
class ArchitectureTest {
    private val root = "io.github.devnadeemashraf.tapestry"
    private fun check(rule: ArchRule) = rule.check(classes)

    @Test fun `every layer is being looked at`() {
        for (layer in listOf("ncmc", "domain", "mood", "wallet", "data", "nfc", "presentation", "ui", "updates", "update", "mascot", "companion")) {
            assertTrue(layer, classes.any { it.packageName.startsWith("$root.$layer") })
        }
    }

    @Test fun `the card reader knows nothing about the app`() = check(
        noClasses().that().resideInAPackage("$root.ncmc..").should().dependOnClassesThat()
            .resideInAnyPackage("$root.domain..", "$root.wallet..", "android..", "androidx..", "kotlinx.."),
    )

    @Test fun `rules do not depend on use cases or on Android`() = check(
        noClasses().that().resideInAPackage("$root.domain..").should().dependOnClassesThat()
            .resideInAnyPackage("$root.wallet..", "android..", "androidx..", "kotlinx.coroutines.."),
    )

    @Test fun `use cases do not depend on Android`() = check(
        noClasses().that().resideInAPackage("$root.wallet..").should().dependOnClassesThat()
            .resideInAnyPackage("android..", "androidx.."),
    )

    @Test fun `only the composition root touches storage`() = check(
        noClasses().that().resideInAnyPackage("$root.ui..", "$root.presentation..", "$root.nfc..", "$root.wallet..", "$root.domain..")
            .should().dependOnClassesThat().resideInAnyPackage("$root.data..", "androidx.room..", "androidx.datastore.."),
    )

    @Test fun `presentation does not know the screens or the hardware`() = check(
        noClasses().that().resideInAPackage("$root.presentation..").should().dependOnClassesThat()
            .resideInAnyPackage("$root.ui..", "$root.nfc..", "android..", "androidx.compose.ui..", "androidx.compose.material3.."),
    )

    @Test fun `screens do not talk to the hardware`() = check(
        noClasses().that().resideInAPackage("$root.ui..").should().dependOnClassesThat()
            .resideInAnyPackage("$root.nfc..", "android.nfc.."),
    )

    @Test fun `layers have no cycles`() = check(slices().matching("$root.(*)..").should().beFreeOfCycles())

    @Test fun `screens have no cycles`() = check(slices().matching("$root.ui.(*)..").should().beFreeOfCycles())

    @Test fun `only the update source goes online`() = check(
        noClasses().that().resideInAPackage("$root..").and().doNotHaveFullyQualifiedName("$root.updates.GitHubReleases").should().dependOnClassesThat()
            .resideInAnyPackage("java.net..", "javax.net..", "okhttp3..", "android.webkit.."),
    )

    @Test fun `updates know nothing about cards`() = check(
        noClasses().that().resideInAnyPackage("$root.updates..", "$root.update..").should().dependOnClassesThat()
            .resideInAnyPackage("$root.wallet..", "$root.domain..", "$root.ncmc..", "$root.data..", "$root.mood.."),
    )

    @Test fun `moods do not depend on Android`() = check(
        noClasses().that().resideInAPackage("$root.mood..").should().dependOnClassesThat().resideInAnyPackage("android..", "androidx.."),
    )

    private companion object {
        val classes: JavaClasses = ClassFileImporter()
            .withImportOption(ImportOption.DoNotIncludeTests())
            .withImportOption { !it.contains("/test") && !it.contains("Test") }
            .importPackages("io.github.devnadeemashraf.tapestry")
    }
}
