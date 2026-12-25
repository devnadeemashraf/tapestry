package io.github.devnadeemashraf.tapestry

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import io.github.devnadeemashraf.tapestry.ui.card.Kite
import io.github.devnadeemashraf.tapestry.ui.theme.LightSky
import io.github.devnadeemashraf.tapestry.ui.theme.Paper
import org.junit.Assert.assertTrue
import org.junit.Test

/** WCAG AA: 4.5 for text, 3 for marks on a chart. */
class ContrastTest {
    private fun contrast(a: Color, b: Color): Float {
        val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
        return (light + .05f) / (dark + .05f)
    }

    @Test fun `text is readable on both sides of every kite`() = Kite.entries.forEach {
        assertTrue("${it.title} front", contrast(it.ink, it.ground) >= 4.5f)
        assertTrue("${it.title} back", contrast(it.ink, it.edge) >= 4.5f)
    }

    @Test fun `both chart lines stand out from the page`() {
        assertTrue(contrast(LightSky.thread, Paper) >= 3f)
        assertTrue(contrast(LightSky.threadFaint, Paper) >= 3f)
    }
}
