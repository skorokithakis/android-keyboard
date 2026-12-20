package org.futo.inputmethod.keyboard;

/**
 * Dispatches the swipe-to-delete-word gesture so deletion is only requested by an actual pointer
 * lift after a supported gesture started.
 */
final class LeftSwipeDeleteWordGesture {
    enum LiftKind {
        ACTUAL,
        SYNTHETIC,
        CANCELED
    }

    enum LiftAction {
        WORD_SWIPE_ACTUAL,
        WORD_SWIPE_SYNTHETIC,
        BACKSPACE_DELETE,
        POINTER_ACTIVE,
        NONE
    }

    interface Listener {
        boolean onStart();
        void onEnd(boolean commit);
    }

    private boolean mActive;
    private boolean mHasIntermediatePoint;
    private int mIntermediateDeltaX;

    boolean isActive() {
        return mActive;
    }

    static LiftKind classifyLift(final boolean isSynthetic, final boolean isCanceled) {
        if (isCanceled) {
            return LiftKind.CANCELED;
        }
        return isSynthetic ? LiftKind.SYNTHETIC : LiftKind.ACTUAL;
    }

    static LiftAction resolveLiftAction(final boolean wordSwipeActive,
            final boolean actualPointerLift, final boolean cursorMoved,
            final boolean deleteKeyActive) {
        if (wordSwipeActive) {
            return actualPointerLift
                    ? LiftAction.WORD_SWIPE_ACTUAL
                    : LiftAction.WORD_SWIPE_SYNTHETIC;
        }
        if (cursorMoved && deleteKeyActive) {
            return LiftAction.BACKSPACE_DELETE;
        }
        if (cursorMoved) {
            return LiftAction.POINTER_ACTIVE;
        }
        return LiftAction.NONE;
    }

    static boolean isQualifyingSwipe(final int deltaX, final int deltaY, final int threshold,
            final boolean isRtl) {
        final int adjustedDeltaX = isRtl ? -deltaX : deltaX;
        return adjustedDeltaX <= -threshold && Math.abs(deltaX) > 2 * Math.abs(deltaY);
    }

    boolean onMove(final int deltaX, final int deltaY, final int threshold,
            final boolean isRtl, final boolean canStart, final Listener listener) {
        if (mActive) {
            return true;
        }
        if (!canStart) {
            return false;
        }
        final int meaningfulMovement = Math.max(1, threshold / 4);
        final int directionalX = isRtl ? -deltaX : deltaX;
        if (directionalX > -meaningfulMovement) {
            mHasIntermediatePoint = false;
            return false;
        }
        // Require an intermediate sample with meaningful movement on both sides so a single
        // jump between taps, including jitter at either endpoint, cannot qualify.
        if (mHasIntermediatePoint) {
            final int intermediateDirectionalX = isRtl ? -mIntermediateDeltaX : mIntermediateDeltaX;
            final boolean hasMovementOnBothSides =
                    directionalX <= intermediateDirectionalX - meaningfulMovement;
            if (hasMovementOnBothSides
                    && isQualifyingSwipe(deltaX, deltaY, threshold, isRtl)) {
                if (!listener.onStart()) {
                    return false;
                }
                mActive = true;
                return true;
            }
        }
        if (!mHasIntermediatePoint && directionalX <= -meaningfulMovement) {
            mHasIntermediatePoint = true;
            mIntermediateDeltaX = deltaX;
        }
        return false;
    }

    void onActualLift(final Listener listener) {
        if (!mActive) {
            return;
        }
        mActive = false;
        listener.onEnd(true);
    }

    void onSyntheticLift(final Listener listener) {
        if (!mActive) {
            return;
        }
        mActive = false;
        listener.onEnd(false);
    }

    void onCancel(final Listener listener) {
        if (!mActive) {
            return;
        }
        mActive = false;
        listener.onEnd(false);
    }

    void reset() {
        mActive = false;
        mHasIntermediatePoint = false;
        mIntermediateDeltaX = 0;
    }
}
