package org.futo.inputmethod.latin.inputlogic;

public class FakeWordDeleteEditor
        implements SwipeDeleteWordController.Editor, PreviousWordSelection.Host {
    public final StringBuilder mText;
    public int mSelectionStart;
    public int mSelectionEnd;
    public long mSessionId;
    public Object mConnectionIdentity = new Object();
    public boolean mCodeField;
    public boolean mFailSetSelection;
    public String mCachedText;
    public int mCursorStepCount;
    public int mLastCursorStep;
    public String mDeletedText;

    public FakeWordDeleteEditor(final String text, final int cursor) {
        mText = new StringBuilder(text);
        mSelectionStart = cursor;
        mSelectionEnd = cursor;
    }

    public void setSelectionRange(final int start, final int end) {
        mSelectionStart = start;
        mSelectionEnd = end;
    }

    @Override
    public long getEditorSessionId() {
        return mSessionId;
    }

    @Override
    public Object getConnectionIdentity() {
        return mConnectionIdentity;
    }

    @Override
    public boolean canSelectPreviousWord() {
        return PreviousWordSelection.canSelectPreviousWord(this);
    }

    @Override
    public CharSequence getPreviousWordText() {
        return PreviousWordSelection.getPreviousWordText(this);
    }

    @Override
    public boolean hasSelection() {
        return mSelectionStart != mSelectionEnd;
    }

    @Override
    public int getSelectionStart() {
        return mSelectionStart;
    }

    @Override
    public int getSelectionEnd() {
        return mSelectionEnd;
    }

    @Override
    public boolean selectPreviousWord() {
        return PreviousWordSelection.selectPreviousWord(this);
    }

    @Override
    public CharSequence getSelectedText() {
        return getSelectedText(0);
    }

    @Override
    public void restoreSelection(final int start, final int end) {
        setSelection(start, end);
    }

    @Override
    public void deleteSelectedWord() {
        final int start = Math.min(mSelectionStart, mSelectionEnd);
        final int end = Math.max(mSelectionStart, mSelectionEnd);
        mDeletedText = mText.substring(start, end);
        mText.delete(start, end);
        mSelectionStart = start;
        mSelectionEnd = start;
    }

    @Override
    public boolean hasCursorPosition() {
        return mSelectionStart >= 0 && mSelectionEnd >= 0;
    }

    @Override
    public boolean isCodeField() {
        return mCodeField;
    }

    @Override
    public CharSequence getTextBeforeCursor(final int length) {
        final int cursor = Math.min(mSelectionStart, mSelectionEnd);
        final String source = mCachedText != null ? mCachedText : mText.toString();
        final int end = Math.min(cursor, source.length());
        final int start = Math.max(0, end - length);
        return source.substring(start, end);
    }

    @Override
    public boolean setSelection(final int start, final int end) {
        if (mFailSetSelection) {
            return false;
        }
        mSelectionStart = start;
        mSelectionEnd = end;
        return true;
    }

    @Override
    public CharSequence getSelectedText(final int flags) {
        if (!hasSelection()) {
            return null;
        }
        final int start = Math.min(mSelectionStart, mSelectionEnd);
        final int end = Math.max(mSelectionStart, mSelectionEnd);
        return mText.substring(start, end);
    }

    @Override
    public void onCursorStepped(final int steps) {
        mCursorStepCount++;
        mLastCursorStep = steps;
    }
}
