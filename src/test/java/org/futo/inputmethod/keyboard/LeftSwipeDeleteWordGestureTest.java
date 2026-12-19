package org.futo.inputmethod.keyboard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class LeftSwipeDeleteWordGestureTest {
    private static final int THRESHOLD = 32;

    private static final class RecordingListener implements LeftSwipeDeleteWordGesture.Listener {
        boolean mAllowStart = true;
        int mStartCount;
        int mEndCount;
        Boolean mLastCommit;

        @Override
        public boolean onStart() {
            mStartCount++;
            return mAllowStart;
        }

        @Override
        public void onEnd(final boolean commit) {
            mEndCount++;
            mLastCommit = commit;
        }
    }

    @Test
    public void qualifyingMoveStartsGestureAndConsumesLaterMoves() {
        final LeftSwipeDeleteWordGesture gesture = new LeftSwipeDeleteWordGesture();
        final RecordingListener listener = new RecordingListener();

        assertTrue(gesture.onMove(-THRESHOLD, 0, THRESHOLD, false, true, listener));
        assertTrue(gesture.isActive());
        assertEquals(1, listener.mStartCount);

        assertTrue(gesture.onMove(100, 100, THRESHOLD, false, false, listener));
        assertEquals(1, listener.mStartCount);
    }

    @Test
    public void nonQualifyingMoveDoesNotStartOrConsume() {
        final LeftSwipeDeleteWordGesture gesture = new LeftSwipeDeleteWordGesture();
        final RecordingListener listener = new RecordingListener();

        assertFalse(gesture.onMove(THRESHOLD, 0, THRESHOLD, false, true, listener));
        assertFalse(gesture.isActive());
        assertFalse(gesture.onMove(-THRESHOLD, 0, THRESHOLD, false, false, listener));
        assertEquals(0, listener.mStartCount);
    }

    @Test
    public void unsupportedStartDoesNotConsumeMove() {
        final LeftSwipeDeleteWordGesture gesture = new LeftSwipeDeleteWordGesture();
        final RecordingListener listener = new RecordingListener();
        listener.mAllowStart = false;

        assertFalse(gesture.onMove(-THRESHOLD, 0, THRESHOLD, false, true, listener));
        assertFalse(gesture.isActive());
        assertEquals(1, listener.mStartCount);
    }

    @Test
    public void actualLiftCommitsWhenGestureIsActive() {
        final LeftSwipeDeleteWordGesture gesture = new LeftSwipeDeleteWordGesture();
        final RecordingListener listener = new RecordingListener();
        assertTrue(gesture.onMove(-THRESHOLD, 0, THRESHOLD, false, true, listener));

        gesture.onActualLift(listener);
        assertFalse(gesture.isActive());
        assertEquals(1, listener.mEndCount);
        assertTrue(listener.mLastCommit);

        gesture.onActualLift(listener);
        assertEquals(1, listener.mEndCount);
    }

    @Test
    public void cancelDoesNotCommitDeletion() {
        final LeftSwipeDeleteWordGesture gesture = new LeftSwipeDeleteWordGesture();
        final RecordingListener listener = new RecordingListener();
        assertTrue(gesture.onMove(-THRESHOLD, 0, THRESHOLD, false, true, listener));

        gesture.onCancel(listener);
        assertFalse(gesture.isActive());
        assertEquals(1, listener.mEndCount);
        assertFalse(listener.mLastCommit);

        gesture.onActualLift(listener);
        assertEquals(1, listener.mEndCount);
    }

    @Test
    public void syntheticLiftDoesNotCommitDeletion() {
        final LeftSwipeDeleteWordGesture gesture = new LeftSwipeDeleteWordGesture();
        final RecordingListener listener = new RecordingListener();
        assertTrue(gesture.onMove(-THRESHOLD, 0, THRESHOLD, false, true, listener));

        gesture.onSyntheticLift(listener);
        assertFalse(gesture.isActive());
        assertEquals(1, listener.mEndCount);
        assertFalse(listener.mLastCommit);

        gesture.onActualLift(listener);
        assertEquals(1, listener.mEndCount);
    }

    @Test
    public void swipeDirectionFollowsTextDirection() {
        assertTrue(LeftSwipeDeleteWordGesture.isQualifyingSwipe(
                -THRESHOLD, 0, THRESHOLD, false));
        assertTrue(LeftSwipeDeleteWordGesture.isQualifyingSwipe(
                -THRESHOLD - 8, 4, THRESHOLD, false));
        assertFalse(LeftSwipeDeleteWordGesture.isQualifyingSwipe(
                THRESHOLD, 0, THRESHOLD, false));
        assertFalse(LeftSwipeDeleteWordGesture.isQualifyingSwipe(
                -THRESHOLD + 1, 0, THRESHOLD, false));
        assertFalse(LeftSwipeDeleteWordGesture.isQualifyingSwipe(
                -THRESHOLD, THRESHOLD / 2, THRESHOLD, false));

        assertTrue(LeftSwipeDeleteWordGesture.isQualifyingSwipe(
                THRESHOLD, 0, THRESHOLD, true));
        assertFalse(LeftSwipeDeleteWordGesture.isQualifyingSwipe(
                -THRESHOLD, 0, THRESHOLD, true));
    }

    @Test
    public void liftClassificationHonorsCancellation() {
        assertEquals(LeftSwipeDeleteWordGesture.LiftKind.ACTUAL,
                LeftSwipeDeleteWordGesture.classifyLift(false, false));
        assertEquals(LeftSwipeDeleteWordGesture.LiftKind.SYNTHETIC,
                LeftSwipeDeleteWordGesture.classifyLift(true, false));
        assertEquals(LeftSwipeDeleteWordGesture.LiftKind.CANCELED,
                LeftSwipeDeleteWordGesture.classifyLift(false, true));
        assertEquals(LeftSwipeDeleteWordGesture.LiftKind.CANCELED,
                LeftSwipeDeleteWordGesture.classifyLift(true, true));
    }

    @Test
    public void releaseRoutingPrefersActiveWordSwipeOverBackspace() {
        assertEquals(LeftSwipeDeleteWordGesture.LiftAction.WORD_SWIPE_ACTUAL,
                LeftSwipeDeleteWordGesture.resolveLiftAction(true, true, true, true));
        assertEquals(LeftSwipeDeleteWordGesture.LiftAction.WORD_SWIPE_SYNTHETIC,
                LeftSwipeDeleteWordGesture.resolveLiftAction(true, false, true, true));
        assertEquals(LeftSwipeDeleteWordGesture.LiftAction.BACKSPACE_DELETE,
                LeftSwipeDeleteWordGesture.resolveLiftAction(false, true, true, true));
        assertEquals(LeftSwipeDeleteWordGesture.LiftAction.POINTER_ACTIVE,
                LeftSwipeDeleteWordGesture.resolveLiftAction(false, true, true, false));
        assertEquals(LeftSwipeDeleteWordGesture.LiftAction.NONE,
                LeftSwipeDeleteWordGesture.resolveLiftAction(false, true, false, true));
    }
}
