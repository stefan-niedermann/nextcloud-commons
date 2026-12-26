package it.niedermann.android.markdown.markwon.textwatcher;

import static it.niedermann.android.markdown.MarkdownUtil.getEndOfLine;
import static it.niedermann.android.markdown.MarkdownUtil.getListItemIfIsEmpty;
import static it.niedermann.android.markdown.MarkdownUtil.getOrderedListNumber;
import static it.niedermann.android.markdown.MarkdownUtil.getStartOfLine;
import static it.niedermann.android.markdown.MarkdownUtil.lineStartsWithCheckbox;

import android.text.Editable;
import android.text.TextWatcher;

import androidx.annotation.NonNull;

import java.util.regex.Pattern;

import it.niedermann.android.markdown.markwon.MarkwonMarkdownEditor;
import it.niedermann.android.markdown.model.EListType;

/**
 * Automatically continues lists and checkbox lists when pressing enter
 */
public class AutoContinuationTextWatcher extends InterceptorTextWatcher {

    @NonNull
    private final MarkwonMarkdownEditor editText;

    private CharSequence customText = null;
    private CharSequence oldText = null;
    private boolean isInsert = true;
    private boolean enabled = true;
    private boolean paused = false;
    private int sequenceStart = 0;
    private static final Pattern REGEX_WHITESPACES = Pattern.compile("^\\s*");

    public AutoContinuationTextWatcher(@NonNull TextWatcher originalWatcher, @NonNull MarkwonMarkdownEditor editText) {
        super(originalWatcher);
        this.editText = editText;
    }

    /**
     * @see it.niedermann.android.markdown.MarkdownEditor#setListContinuationEnabled(boolean)
     */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /**
     * @param paused whether text changes should be ignored because they are not caused by typing
     */
    public void setPaused(boolean paused) {
        this.paused = paused;
    }

    @Override
    public void onTextChanged(CharSequence s, int start, int before, int count) {
        if (enabled && !paused && isEnter(s, start, before, count)) {
            handleNewlineInserted(s, start, count);
        }
        oldText = s.toString();
        originalWatcher.onTextChanged(s, start, before, count);
    }

    @Override
    public void afterTextChanged(Editable s) {
        if (customText != null) {
            final var customText = this.customText;
            this.customText = null;
            if (isInsert) {
                insertCustomText(s, customText);
            } else {
                deleteCustomText(s, customText);
            }
        } else {
            originalWatcher.afterTextChanged(s);
        }
        editText.setMarkdownStringModel(s);
    }

    /**
     * Keyboards either insert a single newline or replace the currently composed word with the (maybe corrected) word
     * and a newline. Replacing the whole text is not considered as <kbd>Enter</kbd> because this is what
     * {@link MarkwonMarkdownEditor#setText(CharSequence)} does.
     */
    private boolean isEnter(@NonNull CharSequence s, int start, int before, int count) {
        final var inserted = s.subSequence(start, start + count).toString();
        if (inserted.equals("\n")) {
            return true;
        }
        final boolean replacesPartOfText = before > 0 && count < s.length();
        return replacesPartOfText && inserted.endsWith("\n") && inserted.indexOf('\n') == count - 1;
    }

    private void deleteCustomText(Editable s, CharSequence customText) {
        int cutPosition = sequenceStart;
        for (int i = 0; i < customText.length(); i++) {
            if (oldText.charAt(cutPosition) == customText.charAt(i)) {
                cutPosition++;
            } else break;
        }
        s.replace(sequenceStart, cutPosition + 1, "\n");
        editText.setSelection(sequenceStart + 1);
    }

    private void insertCustomText(Editable s, CharSequence customText) {
        s.insert(sequenceStart, customText);
    }

    private void handleNewlineInserted(CharSequence originalSequence, int start, int count) {
        final var s = originalSequence.subSequence(0, originalSequence.length());
        final int startOfLine = getStartOfLine(s, start);
        final String line = s.subSequence(startOfLine, getEndOfLine(s, start)).toString();

        final var emptyListString = getListItemIfIsEmpty(line);
        if (emptyListString.isPresent()) {
            customText = emptyListString.get();
            isInsert = false;
            sequenceStart = startOfLine;
        } else {
            final var builder = new StringBuilder();
            final var matcher = REGEX_WHITESPACES.matcher(line);
            if (matcher.find()) {
                builder.append(matcher.group());
            }
            final String trimmedLine = line.trim();
            for (final var listType : EListType.values()) {
                final boolean isCheckboxList = lineStartsWithCheckbox(trimmedLine, listType);
                final boolean isPlainList = !isCheckboxList && trimmedLine.startsWith(listType.listSymbolWithTrailingSpace);
                if (isPlainList || isCheckboxList) {
                    builder.append(isPlainList ? listType.listSymbolWithTrailingSpace : listType.checkboxUncheckedWithTrailingSpace);
                    customText = builder;
                    isInsert = true;
                    sequenceStart = start + count;
                    return;
                }
            }

            final var orderedListNumber = getOrderedListNumber(trimmedLine);
            if (orderedListNumber.isPresent()) {
                customText = builder.append(orderedListNumber.get() + 1).append(". ");
                isInsert = true;
                sequenceStart = start + count;
            }
        }
    }
}
