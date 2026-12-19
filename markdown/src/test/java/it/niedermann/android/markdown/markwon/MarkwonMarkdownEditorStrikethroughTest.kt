package it.niedermann.android.markdown.markwon

import android.app.Activity
import android.os.Looper
import android.text.style.StrikethroughSpan
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class MarkwonMarkdownEditorStrikethroughTest {

    private val editor = MarkwonMarkdownEditor(ApplicationProvider.getApplicationContext())

    @Before
    fun attachEditorToWindow() {
        Robolectric.buildActivity(Activity::class.java).setup().get().setContentView(editor)
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun `should strike through only the delimited text after a single line break`() {
        assertStruckThrough(
            "first\n~~second~~ (cancelled)\nthird\n~~fourth~~\nfifth",
            "~~second~~", "~~fourth~~"
        )
    }

    @Test
    fun `should strike through the only delimited text after a single line break`() {
        assertStruckThrough("first\n~~second~~\nthird", "~~second~~")
    }

    @Test
    fun `should strike through delimited text at the start and after a blank line`() {
        assertStruckThrough("~~first~~\n\n~~second~~ third", "~~first~~", "~~second~~")
    }

    private fun assertStruckThrough(markdown: String, vararg expected: String) {
        editor.setMarkdownString(markdown)
        val deadline = System.currentTimeMillis() + RENDER_TIMEOUT_MS
        while (struckThrough().isEmpty() && System.currentTimeMillis() < deadline) {
            Thread.sleep(POLL_INTERVAL_MS)
            shadowOf(Looper.getMainLooper()).idle()
        }
        assertEquals(expected.toList(), struckThrough())
    }

    private fun struckThrough(): List<String> {
        val text = editor.text!!
        return text.getSpans(0, text.length, StrikethroughSpan::class.java)
            .sortedBy(text::getSpanStart)
            .map { text.substring(text.getSpanStart(it), text.getSpanEnd(it)) }
    }

    private companion object {
        const val RENDER_TIMEOUT_MS = 5_000L
        const val POLL_INTERVAL_MS = 20L
    }
}
