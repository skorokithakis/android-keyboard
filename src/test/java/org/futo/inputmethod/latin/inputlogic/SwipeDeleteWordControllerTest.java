package org.futo.inputmethod.latin.inputlogic;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SwipeDeleteWordControllerTest {
    @Test
    public void commitDeletesPreviousWordInLtrText() {
        final FakeWordDeleteEditor editor = new FakeWordDeleteEditor("hello world", 11);
        final SwipeDeleteWordController controller = new SwipeDeleteWordController();

        assertTrue(controller.onStart(editor));
        controller.onEnd(editor, true);

        assertEquals("world", editor.mDeletedText);
        assertEquals("hello ", editor.mText.toString());
        assertEquals(6, editor.mSelectionStart);
        assertEquals(6, editor.mSelectionEnd);
    }

    @Test
    public void commitDeletesPreviousWordInTextOrderForRtlText() {
        final String text = "مرحبا بالعالم";
        final FakeWordDeleteEditor editor = new FakeWordDeleteEditor(text, text.length());
        final SwipeDeleteWordController controller = new SwipeDeleteWordController();

        assertTrue(controller.onStart(editor));
        controller.onEnd(editor, true);

        assertEquals("بالعالم", editor.mDeletedText);
        assertEquals("مرحبا ", editor.mText.toString());
    }

    @Test
    public void cancellationDoesNotDeleteOrLeaveSelection() {
        final FakeWordDeleteEditor editor = new FakeWordDeleteEditor("hello world", 11);
        final SwipeDeleteWordController controller = new SwipeDeleteWordController();

        assertTrue(controller.onStart(editor));
        controller.onEnd(editor, false);
        controller.onEnd(editor, true);

        assertEquals("hello world", editor.mText.toString());
        assertFalse(editor.hasSelection());
        assertEquals(11, editor.mSelectionStart);
        assertEquals(11, editor.mSelectionEnd);
        assertEquals(0, editor.mCursorStepCount);
    }

    @Test
    public void editorSessionChangePreventsDeletion() {
        final FakeWordDeleteEditor editor = new FakeWordDeleteEditor("hello world", 11);
        final SwipeDeleteWordController controller = new SwipeDeleteWordController();

        assertTrue(controller.onStart(editor));
        editor.mSessionId++;
        controller.onEnd(editor, true);

        assertEquals("hello world", editor.mText.toString());
        assertFalse(editor.hasSelection());
    }

    @Test
    public void connectionIdentityChangePreventsDeletion() {
        final FakeWordDeleteEditor editor = new FakeWordDeleteEditor("hello world", 11);
        final SwipeDeleteWordController controller = new SwipeDeleteWordController();

        assertTrue(controller.onStart(editor));
        editor.mConnectionIdentity = new Object();
        controller.onEnd(editor, true);

        assertEquals("hello world", editor.mText.toString());
        assertFalse(editor.hasSelection());
    }

    @Test
    public void cursorChangePreventsDeletion() {
        final FakeWordDeleteEditor editor = new FakeWordDeleteEditor("hello world", 11);
        final SwipeDeleteWordController controller = new SwipeDeleteWordController();

        assertTrue(controller.onStart(editor));
        editor.setSelectionRange(5, 5);
        controller.onEnd(editor, true);

        assertEquals("hello world", editor.mText.toString());
        assertFalse(editor.hasSelection());
    }

    @Test
    public void existingSelectionIsNotConsumedOrDeleted() {
        final FakeWordDeleteEditor editor = new FakeWordDeleteEditor("hello world", 11);
        editor.setSelectionRange(0, 5);
        final SwipeDeleteWordController controller = new SwipeDeleteWordController();

        assertFalse(controller.onStart(editor));
        controller.onEnd(editor, true);

        assertEquals("hello world", editor.mText.toString());
        assertEquals(0, editor.mSelectionStart);
        assertEquals(5, editor.mSelectionEnd);
    }

    @Test
    public void noPreviousWordIsNotSupported() {
        final FakeWordDeleteEditor editor = new FakeWordDeleteEditor("hello", 0);
        final SwipeDeleteWordController controller = new SwipeDeleteWordController();

        assertFalse(controller.onStart(editor));
        controller.onEnd(editor, true);

        assertEquals("hello", editor.mText.toString());
    }

    @Test
    public void competingStartDoesNotClearPendingSwipe() {
        final FakeWordDeleteEditor editor = new FakeWordDeleteEditor("hello world", 11);
        final FakeWordDeleteEditor otherEditor = new FakeWordDeleteEditor("foo bar", 7);
        final SwipeDeleteWordController controller = new SwipeDeleteWordController();

        assertTrue(controller.onStart(editor));
        assertFalse(controller.onStart(otherEditor));
        controller.onEnd(editor, true);

        assertEquals("world", editor.mDeletedText);
        assertEquals("hello ", editor.mText.toString());
        assertEquals("foo bar", otherEditor.mText.toString());
    }

    @Test
    public void sameLengthReplacementPreventsDeletion() {
        final FakeWordDeleteEditor editor = new FakeWordDeleteEditor("hello world", 11);
        final SwipeDeleteWordController controller = new SwipeDeleteWordController();

        assertTrue(controller.onStart(editor));
        editor.mText.replace(0, editor.mText.length(), "hello earth");
        controller.onEnd(editor, true);

        assertEquals("hello earth", editor.mText.toString());
        assertFalse(editor.hasSelection());
    }

    @Test
    public void staleCacheWithChangedLiveEditorRestoresSelectionAndAborts() {
        final FakeWordDeleteEditor editor = new FakeWordDeleteEditor("hello world", 11);
        editor.mCachedText = "hello world";
        final SwipeDeleteWordController controller = new SwipeDeleteWordController();

        assertTrue(controller.onStart(editor));
        editor.mText.replace(0, editor.mText.length(), "hello earth");
        controller.onEnd(editor, true);

        assertEquals("hello earth", editor.mText.toString());
        assertFalse(editor.hasSelection());
        assertEquals(11, editor.mSelectionStart);
        assertEquals(11, editor.mSelectionEnd);
    }
}
