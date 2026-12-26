package it.niedermann.android.markdown

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowBuild

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CheckboxEmojiTest {

    @Test
    fun openTaskIsAnEmptyBoxOnEveryDevice() {
        listOf("Google", "samsung").forEach { manufacturer ->
            ShadowBuild.setManufacturer(manufacturer)

            assertEquals(manufacturer, "☐", MarkdownUtil.getCheckboxEmoji(false).get())
        }
    }

    @Test
    fun doneTaskKeepsItsSymbol() {
        ShadowBuild.setManufacturer("Google")
        assertEquals("☒", MarkdownUtil.getCheckboxEmoji(true).get())

        ShadowBuild.setManufacturer("samsung")
        assertEquals("✅", MarkdownUtil.getCheckboxEmoji(true).get())
    }
}
