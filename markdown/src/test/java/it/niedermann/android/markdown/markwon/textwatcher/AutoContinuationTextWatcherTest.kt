package it.niedermann.android.markdown.markwon.textwatcher

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import androidx.test.core.app.ApplicationProvider
import it.niedermann.android.markdown.markwon.MarkwonMarkdownEditor
import it.niedermann.android.markdown.model.EListType
import junit.framework.TestCase
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AutoContinuationTextWatcherTest : TestCase() {
    private lateinit var editText: MarkwonMarkdownEditor

    @Before
    fun reset() {
        editText = MarkwonMarkdownEditor(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun `should continue simple lists`() {
        for (listType in EListType.values()) {
            editText.setText(listType.listSymbolWithTrailingSpace + "Test")
            pressEnter(6)
            assertText(
                """
                    ${listType.listSymbolWithTrailingSpace}Test
                    ${listType.listSymbolWithTrailingSpace}
                """.trimIndent(), 9)
        }
        for (listType in EListType.values()) {
            editText.setText(listType.checkboxUncheckedWithTrailingSpace + "Test")
            pressEnter(10)
            assertText(
                """
                    ${listType.checkboxUncheckedWithTrailingSpace}Test
                    ${listType.checkboxUncheckedWithTrailingSpace}
                """.trimIndent(), 17)
        }
        for (listType in EListType.values()) {
            editText.setText(listType.checkboxChecked + " Test")
            pressEnter(10)
            assertText(
                """
                    ${listType.checkboxChecked} Test
                    ${listType.checkboxUncheckedWithTrailingSpace}
                """.trimIndent(), 17)
        }
        editText.setText("1. Test")
        pressEnter(7)
        assertText("1. Test\n2. ", 11)
        editText.setText("11. Test")
        pressEnter(8)
        assertText("11. Test\n12. ", 13)
    }

    @Test
    fun `should continue lists with multiple items`() {
        val sample: CharSequence = "- [ ] Foo\n- [x] Bar\n- [ ] Baz\n\nQux"
        editText.setText(sample)
        pressEnter(0)
        assertText("\n- [ ] Foo\n- [x] Bar\n- [ ] Baz\n\nQux", 1)
        editText.setText(sample)
        pressEnter(9)
        assertText("- [ ] Foo\n- [ ] \n- [x] Bar\n- [ ] Baz\n\nQux", 16)
        editText.setText(sample)
        pressEnter(19)
        assertText("- [ ] Foo\n- [x] Bar\n- [ ] \n- [ ] Baz\n\nQux", 26)
    }

    @Test
    fun `should split item if cursor is not on end`() {
        editText.setText("- [ ] Foo\n- [x] Bar")
        pressEnter(8)
        assertText("- [ ] Fo\n- [ ] o\n- [x] Bar", 15)
    }

    @Test
    fun `should continue nested lists at the same indention`() {
        editText.setText("- [ ] Parent\n  - [x] Child\n    - [ ] Third")
        pressEnter(26)
        assertText("- [ ] Parent\n  - [x] Child\n  - [ ] \n    - [ ] Third", 35)
        editText.setText("- [ ] Parent\n  - [x] Child\n    - [ ] Third")
        pressEnter(42)
        assertText("- [ ] Parent\n  - [x] Child\n    - [ ] Third\n    - [ ] ", 53)
        editText.setText("1. Parent\n  1. Child")
        pressEnter(20)
        assertText("1. Parent\n  1. Child\n  2. ", 26)
    }

    @Test
    fun `should remove continued list item when pressing enter multiple times`() {
        editText.setText("- Foo")
        pressEnter(5)
        assertText("- Foo\n- ", 8)
        pressEnter(8)
        assertText("- Foo\n\n", 7)
        pressEnter(7)
        assertText("- Foo\n\n\n", 8)
        editText.setText("- Foo\n  - Bar")
        pressEnter(13)
        assertText("- Foo\n  - Bar\n  - ", 18)
        pressEnter(18)
        assertText("- Foo\n  - Bar\n\n", 15)
        pressEnter(15)
        assertText("- Foo\n  - Bar\n\n\n", 16)
    }

    @Test
    fun `should not continue if no list`() {
        editText.setText("Foo")
        pressEnter(3)
        assertText("Foo\n", 4)
        editText.setText(" Foo")
        pressEnter(4)
        assertText(" Foo\n", 5)
    }

    @Test
    fun `should not continue if blank`() {
        editText.setText("")
        pressEnter(0)
        assertText("\n", 1)
    }

    /**
     * [Issue #66](https://github.com/stefan-niedermann/nextcloud-commons/issues/66)
     */
    @Test
    fun `should end list auto continuation after pressing backspace and enter`() {
        editText.setText("- Foo")
        pressEnter(5)
        assertText("- Foo\n- ", 8)
        editText.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL))
        assertText("- Foo\n-", 7)
        editText.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
        assertText("- Foo\n\n", 7)
    }

    /**
     * [Issue #66](https://github.com/stefan-niedermann/nextcloud-commons/issues/66)
     */
    @Test
    fun `should end checkbox auto continuation after pressing backspace and enter`() {
        editText.setText("- [x] Foo")
        pressEnter(9)
        assertText("- [x] Foo\n- [ ] ", 16)
        editText.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL))
        assertText("- [x] Foo\n- [ ]", 15)
        editText.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
        assertText("- [x] Foo\n\n", 11)
    }

    /**
     * [Issue #66](https://github.com/stefan-niedermann/nextcloud-commons/issues/66)
     */
    @Test
    fun `should end list auto continuation after adding text, remove the space separator of the list item and then press enter`() {
        editText.setText("- Foo")
        pressEnter(5)
        assertText("- Foo\n- ", 8)
        editText.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_A))
        editText.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_B))
        editText.setSelection(8)
        editText.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL))
        assertText("- Foo\n-ab", 7)
        editText.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
        assertText("- Foo\n\nab", 7)
    }

    /**
     * [Issue #66](https://github.com/stefan-niedermann/nextcloud-commons/issues/66)
     */
    @Test
    fun `should end checkbox auto continuation after adding text, remove the space separator of the checkbox and then press enter`() {
        editText.setText("- [x] Foo")
        pressEnter(9)
        assertText("- [x] Foo\n- [ ] ", 16)
        editText.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_A))
        editText.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_B))
        editText.setSelection(16)
        editText.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL))
        assertText("- [x] Foo\n- [ ]ab", 15)
        editText.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
        assertText("- [x] Foo\n\nab", 11)
    }

    @Test
    fun `should continue if the keyboard commits the composed word together with the newline`() {
        editText.setText("- ")
        composeAndCommit("Foo", "Foo\n")
        assertText("- Foo\n- ", 8)
        editText.setText("- [x] Foo ")
        composeAndCommit("Bar", "Bar\n")
        assertText("- [x] Foo Bar\n- [ ] ", 20)
        editText.setText("1. ")
        composeAndCommit("Foo", "Foo\n")
        assertText("1. Foo\n2. ", 10)
    }

    @Test
    fun `should continue if autocorrection changes the length of the composed word when pressing enter`() {
        editText.setText("- ")
        composeAndCommit("Helo", "Hello\n")
        assertText("- Hello\n- ", 10)
        editText.setText("- ")
        composeAndCommit("Helllo", "Hello\n")
        assertText("- Hello\n- ", 10)
    }

    @Test
    fun `should remove empty list item if the keyboard commits the composed marker together with the newline`() {
        editText.setText("Foo\n")
        composeAndCommit("-", "-\n")
        assertText("Foo\n\n", 5)
    }

    @Test
    fun `should continue if pressing enter replaces a selection`() {
        editText.setText("- Foo Bar")
        editText.setSelection(5, 9)
        editText.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
        assertText("- Foo\n- ", 8)
    }

    /**
     * [Issue #1971](https://github.com/nextcloud/notes-android/issues/1971)
     */
    @Test
    fun `should not change text which is set and ends with a newline`() {
        val contents = listOf("* foo\n* bar\n", "- [ ] Foo\n", "1. Foo\n", "- Foo\n- \n", "- \n")
        val previousContents = listOf("", "Foo", "* foo\n* bar", "- ", "-", "- Foo\n- Bar\n- Baz\n- Qux")
        for (content in contents) {
            for (previousContent in previousContents + content.dropLast(1)) {
                editText.setText(previousContent)
                editText.setText(content)
                assertEquals(content, editText.text.toString())
                editText.setMarkdownString(previousContent)
                editText.setMarkdownString(content)
                assertEquals(content, editText.text.toString())
            }
        }
    }

    @Test
    fun `should not continue when pasting text`() {
        for (action in listOf(android.R.id.paste, android.R.id.pasteAsPlainText)) {
            for (clip in listOf("Bar\n", "- Bar\n", "- Bar\n- Baz\n", "\n")) {
                editText.setText("- Foo ")
                editText.setSelection(6)
                paste(action, clip)
                assertText("- Foo $clip", 6 + clip.length)

                editText.setText("- Foo old")
                editText.setSelection(6, 9)
                paste(action, clip)
                assertText("- Foo $clip", 6 + clip.length)
            }
        }
    }

    @Test
    fun `should not continue when pasting multiple clipboard items`() {
        editText.setText("- ")
        editText.setSelection(2)
        paste(android.R.id.paste, "Foo", "Bar")
        assertEquals("- Foo\nBar", editText.text.toString())
    }

    @Test
    fun `should continue when pressing enter after pasting text`() {
        editText.setText("")
        paste(android.R.id.paste, "- Foo")
        assertText("- Foo", 5)
        pressEnter(5)
        assertText("- Foo\n- ", 8)
    }

    @Test
    fun `should not continue when the keyboard inserts multiple characters at once`() {
        for (inserted in listOf("Bar\n", "- Bar\n", "- Bar\n- Baz\n", "\n\n")) {
            editText.setText("- Foo ")
            editText.setSelection(6)
            inputConnection().commitText(inserted, 1)
            assertText("- Foo $inserted", 6 + inserted.length)
        }
    }

    @Test
    fun `should not continue when the keyboard replaces a selection with multiple lines`() {
        editText.setText("- Foo old")
        editText.setSelection(6, 9)
        inputConnection().commitText("Bar\n- Baz\n", 1)
        assertText("- Foo Bar\n- Baz\n", 16)
    }

    @Test
    fun `should insert only a newline when pressing enter if list continuation is disabled`() {
        editText.setListContinuationEnabled(false)
        for (content in listOf("- Foo", "* Foo", "+ Foo", "- [ ] Foo", "- [x] Foo", "1. Foo", "  - Foo")) {
            editText.setText(content)
            pressEnter(content.length)
            assertText("$content\n", content.length + 1)
        }
        editText.setText("- ")
        composeAndCommit("Foo", "Foo\n")
        assertText("- Foo\n", 6)
    }

    @Test
    fun `should keep the marker of an empty list item when pressing enter if list continuation is disabled`() {
        editText.setListContinuationEnabled(false)
        for (content in listOf("- ", "- [ ] ", "1. ", "- Foo\n- ")) {
            editText.setText(content)
            pressEnter(content.length)
            assertText("$content\n", content.length + 1)
        }
    }

    @Test
    fun `should continue lists after list continuation has been enabled again`() {
        editText.setListContinuationEnabled(false)
        editText.setText("- Foo")
        pressEnter(5)
        assertText("- Foo\n", 6)
        editText.setListContinuationEnabled(true)
        editText.setText("- Foo")
        pressEnter(5)
        assertText("- Foo\n- ", 8)
    }

    @Test
    fun `should keep list continuation disabled after pasting text`() {
        editText.setListContinuationEnabled(false)
        editText.setText("")
        paste(android.R.id.paste, "- Foo")
        pressEnter(5)
        assertText("- Foo\n", 6)
    }

    @Test
    fun `should still lower indention on backspace if list continuation is disabled`() {
        editText.setListContinuationEnabled(false)
        editText.setText("- Foo\n  - ")
        editText.setSelection(10)
        editText.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL))
        assertText("- Foo\n- ", 8)
    }

    private fun inputConnection() = requireNotNull(editText.onCreateInputConnection(EditorInfo()))

    private fun composeAndCommit(composed: String, committed: String) {
        editText.setSelection(editText.length())
        inputConnection().run {
            setComposingText(composed, 1)
            commitText(committed, 1)
        }
    }

    private fun paste(action: Int, vararg items: String) {
        val clip = ClipData.newPlainText(null, items.first())
        items.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
        (editText.context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(clip)
        editText.onTextContextMenuItem(action)
    }

    private fun assertText(expected: String, cursorPosition: Int) {
        assertEquals(expected, editText.text.toString())
        assertEquals(cursorPosition, editText.selectionStart)
        assertEquals(cursorPosition, editText.selectionEnd)
    }

    private fun pressEnter(atPosition: Int) {
        editText.setSelection(atPosition)
        editText.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
    }
}