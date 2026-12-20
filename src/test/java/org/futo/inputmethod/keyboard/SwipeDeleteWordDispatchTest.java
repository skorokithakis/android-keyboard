package org.futo.inputmethod.keyboard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.futo.inputmethod.latin.inputlogic.FakeWordDeleteEditor;
import org.futo.inputmethod.latin.inputlogic.SwipeDeleteWordController;
import org.junit.Test;

public class SwipeDeleteWordDispatchTest {
    private static final int THRESHOLD = 32;

    private static final class ControllerListener implements LeftSwipeDeleteWordGesture.Listener {
        final SwipeDeleteWordController mController;
        final FakeWordDeleteEditor mEditor;

        ControllerListener(final FakeWordDeleteEditor editor) {
            mEditor = editor;
            mController = new SwipeDeleteWordController();
        }

        @Override
        public boolean onStart() {
            return mController.onStart(mEditor);
        }

        @Override
        public void onEnd(final boolean commit) {
            mController.onEnd(mEditor, commit);
        }
    }

    private static void startLeftSwipe(final LeftSwipeDeleteWordGesture gesture,
            final ControllerListener listener) {
        assertFalse(gesture.onMove(-THRESHOLD / 2, 0, THRESHOLD, false, true, listener));
        assertTrue(gesture.onMove(-THRESHOLD, 0, THRESHOLD, false, true, listener));
    }

    @Test
    public void ltrSwipeDeletesWordOnlyOnActualLift() {
        final FakeWordDeleteEditor editor = new FakeWordDeleteEditor("hello world", 11);
        final ControllerListener listener = new ControllerListener(editor);
        final LeftSwipeDeleteWordGesture gesture = new LeftSwipeDeleteWordGesture();

        startLeftSwipe(gesture, listener);
        assertEquals("hello world", editor.mText.toString());
        gesture.onActualLift(listener);
        assertEquals("hello ", editor.mText.toString());
    }

    @Test
    public void rtlSwipeDeletesPreviousWordInTextOrder() {
        final String text = "مرحبا بالعالم";
        final FakeWordDeleteEditor editor = new FakeWordDeleteEditor(text, text.length());
        final ControllerListener listener = new ControllerListener(editor);
        final LeftSwipeDeleteWordGesture gesture = new LeftSwipeDeleteWordGesture();

        assertFalse(gesture.onMove(-THRESHOLD / 2, 0, THRESHOLD, true, true, listener));
        assertFalse(gesture.onMove(-THRESHOLD, 0, THRESHOLD, true, true, listener));
        gesture.reset();
        assertFalse(gesture.onMove(THRESHOLD / 2, 0, THRESHOLD, true, true, listener));
        assertTrue(gesture.onMove(THRESHOLD, 0, THRESHOLD, true, true, listener));
        gesture.onActualLift(listener);
        assertEquals("مرحبا ", editor.mText.toString());
    }

    @Test
    public void canceledSwipeLeavesEditorTextUntouched() {
        final FakeWordDeleteEditor editor = new FakeWordDeleteEditor("hello world", 11);
        final ControllerListener listener = new ControllerListener(editor);
        final LeftSwipeDeleteWordGesture gesture = new LeftSwipeDeleteWordGesture();

        startLeftSwipe(gesture, listener);
        gesture.onCancel(listener);
        gesture.onActualLift(listener);

        assertEquals("hello world", editor.mText.toString());
        assertFalse(editor.hasSelection());
    }

    @Test
    public void syntheticLiftLeavesEditorTextUntouched() {
        final FakeWordDeleteEditor editor = new FakeWordDeleteEditor("hello world", 11);
        final ControllerListener listener = new ControllerListener(editor);
        final LeftSwipeDeleteWordGesture gesture = new LeftSwipeDeleteWordGesture();

        startLeftSwipe(gesture, listener);
        gesture.onSyntheticLift(listener);
        gesture.onActualLift(listener);

        assertEquals("hello world", editor.mText.toString());
        assertFalse(editor.hasSelection());
    }

    @Test
    public void selectionChangedDuringSwipePreventsDeletion() {
        final FakeWordDeleteEditor editor = new FakeWordDeleteEditor("hello world", 11);
        final ControllerListener listener = new ControllerListener(editor);
        final LeftSwipeDeleteWordGesture gesture = new LeftSwipeDeleteWordGesture();

        startLeftSwipe(gesture, listener);
        editor.setSelectionRange(5, 5);
        gesture.onActualLift(listener);

        assertEquals("hello world", editor.mText.toString());
        assertEquals(5, editor.mSelectionStart);
        assertEquals(5, editor.mSelectionEnd);
    }

    @Test
    public void sameLengthReplacementDuringSwipePreventsDeletion() {
        final FakeWordDeleteEditor editor = new FakeWordDeleteEditor("hello world", 11);
        final ControllerListener listener = new ControllerListener(editor);
        final LeftSwipeDeleteWordGesture gesture = new LeftSwipeDeleteWordGesture();

        startLeftSwipe(gesture, listener);
        editor.mText.replace(0, editor.mText.length(), "hello earth");
        gesture.onActualLift(listener);

        assertEquals("hello earth", editor.mText.toString());
        assertFalse(editor.hasSelection());
    }
}
