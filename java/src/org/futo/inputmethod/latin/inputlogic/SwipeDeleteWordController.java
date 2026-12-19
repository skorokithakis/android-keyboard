package org.futo.inputmethod.latin.inputlogic;

public final class SwipeDeleteWordController {
    public interface Editor {
        long getEditorSessionId();
        Object getConnectionIdentity();
        boolean canSelectPreviousWord();
        CharSequence getPreviousWordText();
        boolean hasSelection();
        int getSelectionStart();
        int getSelectionEnd();
        boolean selectPreviousWord();
        CharSequence getSelectedText();
        void restoreSelection(int start, int end);
        void deleteSelectedWord();
    }

    private static final class PendingGesture {
        final long sessionId;
        final Object connectionIdentity;
        final int selectionStart;
        final int selectionEnd;
        final String targetWord;

        PendingGesture(final long sessionId, final Object connectionIdentity,
                final int selectionStart, final int selectionEnd, final String targetWord) {
            this.sessionId = sessionId;
            this.connectionIdentity = connectionIdentity;
            this.selectionStart = selectionStart;
            this.selectionEnd = selectionEnd;
            this.targetWord = targetWord;
        }
    }

    private PendingGesture mPending;

    public boolean onStart(final Editor editor) {
        if (mPending != null) {
            return false;
        }
        if (!editor.canSelectPreviousWord()) {
            return false;
        }
        final CharSequence targetWord = editor.getPreviousWordText();
        if (targetWord == null || targetWord.length() == 0) {
            return false;
        }
        final Object connectionIdentity = editor.getConnectionIdentity();
        if (connectionIdentity == null) {
            return false;
        }
        mPending = new PendingGesture(editor.getEditorSessionId(), connectionIdentity,
                editor.getSelectionStart(), editor.getSelectionEnd(), targetWord.toString());
        return true;
    }

    public void onEnd(final Editor editor, final boolean commit) {
        final PendingGesture pending = mPending;
        mPending = null;
        if (!commit || pending == null) {
            return;
        }
        if (editor.getEditorSessionId() != pending.sessionId) {
            return;
        }
        if (editor.getConnectionIdentity() != pending.connectionIdentity) {
            return;
        }
        if (editor.hasSelection()) {
            return;
        }
        if (editor.getSelectionStart() != pending.selectionStart
                || editor.getSelectionEnd() != pending.selectionEnd) {
            return;
        }
        final CharSequence targetWord = editor.getPreviousWordText();
        if (targetWord == null || !pending.targetWord.contentEquals(targetWord)) {
            return;
        }
        if (!editor.selectPreviousWord() || !editor.hasSelection()) {
            return;
        }
        final CharSequence selectedText = editor.getSelectedText();
        if (selectedText == null || !pending.targetWord.contentEquals(selectedText)) {
            editor.restoreSelection(pending.selectionStart, pending.selectionEnd);
            return;
        }
        editor.deleteSelectedWord();
    }

    public void reset() {
        mPending = null;
    }
}
