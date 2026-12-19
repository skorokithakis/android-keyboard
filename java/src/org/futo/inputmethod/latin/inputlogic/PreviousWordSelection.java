package org.futo.inputmethod.latin.inputlogic;

public final class PreviousWordSelection {
    private PreviousWordSelection() {}

    public interface Host {
        boolean hasCursorPosition();
        boolean hasSelection();
        boolean isCodeField();
        int getSelectionStart();
        int getSelectionEnd();
        CharSequence getTextBeforeCursor(int length);
        boolean setSelection(int start, int end);
        CharSequence getSelectedText(int flags);
        void onCursorStepped(int steps);
    }

    public static boolean canSelectPreviousWord(final Host host) {
        if (!host.hasCursorPosition() || host.hasSelection() || host.isCodeField()) {
            return false;
        }
        final CharSequence textBeforeCursor = host.getTextBeforeCursor(64);
        return textBeforeCursor != null
                && WordBoundaryUtils.getWordBoundaryStepsBeforeCursor(textBeforeCursor, false) != 0;
    }

    public static CharSequence getPreviousWordText(final Host host) {
        if (!host.hasCursorPosition() || host.hasSelection() || host.isCodeField()) {
            return null;
        }
        final CharSequence textBeforeCursor = host.getTextBeforeCursor(64);
        if (textBeforeCursor == null) {
            return null;
        }
        final int steps = WordBoundaryUtils.getWordBoundaryStepsBeforeCursor(textBeforeCursor, false);
        if (steps == 0) {
            return null;
        }
        final int start = Math.max(0, textBeforeCursor.length() + steps);
        return textBeforeCursor.subSequence(start, textBeforeCursor.length());
    }

    public static boolean selectPreviousWord(final Host host) {
        if (!host.hasCursorPosition() || host.hasSelection() || host.isCodeField()) {
            return false;
        }
        final CharSequence textBeforeCursor = host.getTextBeforeCursor(64);
        if (textBeforeCursor == null) {
            return false;
        }
        final int steps = WordBoundaryUtils.getWordBoundaryStepsBeforeCursor(textBeforeCursor, false);
        if (steps == 0) {
            return false;
        }

        final int originalStart = host.getSelectionStart();
        final int originalEnd = host.getSelectionEnd();
        final int start = Math.max(0, originalStart + steps);
        final int end = Math.max(0, originalEnd);
        if (!host.setSelection(start, end) || !host.hasSelection()) {
            host.setSelection(originalStart, originalEnd);
            return false;
        }
        final CharSequence selectedText = host.getSelectedText(0);
        if (selectedText == null || selectedText.length() == 0) {
            host.setSelection(originalStart, originalEnd);
            return false;
        }
        host.onCursorStepped(steps);
        return true;
    }
}
