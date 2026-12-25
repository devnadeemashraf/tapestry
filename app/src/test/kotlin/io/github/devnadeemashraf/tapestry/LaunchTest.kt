package io.github.devnadeemashraf.tapestry

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Starts the real activity with its real database and walks through the app. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-440dpi")
class LaunchTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun `first run, samples, every tab, then back to empty`() {
        compose.waitUntilAtLeastOneExists(hasText("Tap your metro card to begin"), 10_000)
        compose.onNodeWithText("Try sample cards").performClick()
        compose.waitUntilAtLeastOneExists(hasText("Scan your card"), 10_000)

        compose.onNodeWithText("Trips").performClick()
        compose.waitUntilAtLeastOneExists(hasText("Top-ups"), 5_000)
        compose.onNodeWithText("Top-ups").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Insights").performClick()
        compose.waitUntilAtLeastOneExists(hasText("saved so far", substring = true), 5_000)

        compose.onNodeWithText("Card").performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Settings").performClick()
        compose.onNodeWithText("Remove sample cards").performScrollTo().performClick()
        compose.waitUntilDoesNotExist(hasText("Your cards"), 5_000)
        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitUntilAtLeastOneExists(hasText("Tap your metro card to begin"), 5_000)
    }
}
