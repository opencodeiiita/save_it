package com.phi.nance.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/** WCAG AA asks for a contrast of 4.5 for normal text. */
class LedgerColorsTest {

    private fun contrast(a: Color, b: Color): Float {
        val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
        return (light + 0.05f) / (dark + 0.05f)
    }

    private fun check(name: String, text: Color, background: Color) {
        val ratio = contrast(text, background)
        assertTrue("$name has contrast $ratio", ratio >= 4.5f)
    }

    @Test
    fun `every text colour is readable in both themes`() {
        mapOf("notebook" to NotebookColors, "blueprint" to BlueprintColors).forEach { (theme, c) ->
            listOf("paper" to c.paper, "sheet" to c.sheet).forEach { (place, background) ->
                check("$theme ink on $place", c.ink, background)
                check("$theme inkMuted on $place", c.inkMuted, background)
                check("$theme accent on $place", c.accent, background)
                check("$theme income on $place", c.income, background)
                check("$theme warning on $place", c.warning, background)
                check("$theme danger on $place", c.danger, background)
            }
            check("$theme ink on highlight", c.ink, c.highlight)
            check("$theme onAccent", c.onAccent, c.accent)
            check("$theme onDanger", c.onDanger, c.danger)
        }
    }
}
