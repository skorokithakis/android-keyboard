/*
 * Copyright (C) 2013 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.futo.inputmethod.keyboard.internal;

import android.util.Log;
import android.view.MotionEvent;

import org.futo.inputmethod.keyboard.Key;
import org.futo.inputmethod.keyboard.KeyDetector;
import org.futo.inputmethod.keyboard.PointerTracker;
import org.futo.inputmethod.latin.common.CoordinateUtils;

public final class NonDistinctMultitouchHelper {
    private static final String TAG = NonDistinctMultitouchHelper.class.getSimpleName();

    private static final int MAIN_POINTER_TRACKER_ID = 0;
    private int mOldPointerCount = 1;
    private Key mOldKey;
    private int[] mLastCoords = CoordinateUtils.newInstance();

    public void processMotionEvent(final MotionEvent me, final KeyDetector keyDetector) {
        final PointerTracker mainTracker = PointerTracker.getPointerTracker(
                MAIN_POINTER_TRACKER_ID);
        final int action = me.getActionMasked();
        final int index = me.getActionIndex();
        final long eventTime = me.getEventTime();
        final long downTime = me.getDownTime();

        if ((me.getFlags() & MotionEvent.FLAG_CANCELED) != 0) {
            mOldPointerCount = 1;
            injectMotionEvent(me, MotionEvent.ACTION_CANCEL, me.getX(index), me.getY(index),
                    downTime, eventTime, mainTracker, keyDetector, false /* isSynthetic */);
            return;
        }

        final int pointerCount = me.getPointerCount();
        final int oldPointerCount = mOldPointerCount;
        mOldPointerCount = pointerCount;
        // Ignore continuous multi-touch events because we can't trust the coordinates
        // in multi-touch events.
        if (pointerCount > 1 && oldPointerCount > 1) {
            return;
        }

        // In single-touch.
        if (oldPointerCount == 1 && pointerCount == 1) {
            if (me.getPointerId(index) == mainTracker.mPointerId) {
                mainTracker.processMotionEvent(me, keyDetector);
                return;
            }
            // Inject a copied event.
            injectMotionEvent(me, action, me.getX(index), me.getY(index), downTime, eventTime,
                    mainTracker, keyDetector, false /* isSynthetic */);
            return;
        }

        // Single-touch to multi-touch transition.
        if (oldPointerCount == 1 && pointerCount == 2) {
            // Send an up event for the last pointer, be cause we can't trust the coordinates of
            // this multi-touch event.
            mainTracker.getLastCoordinates(mLastCoords);
            final int x = CoordinateUtils.x(mLastCoords);
            final int y = CoordinateUtils.y(mLastCoords);
            mOldKey = mainTracker.getKeyOn(x, y);
            // Inject an artifact up event for the old key.
            injectMotionEvent(null, MotionEvent.ACTION_UP, x, y, downTime, eventTime,
                    mainTracker, keyDetector, true /* isSynthetic */);
            return;
        }

        // Multi-touch to single-touch transition.
        if (oldPointerCount == 2 && pointerCount == 1) {
            // Send a down event for the latest pointer if the key is different from the previous
            // key.
            final int x = (int)me.getX(index);
            final int y = (int)me.getY(index);
            final Key newKey = mainTracker.getKeyOn(x, y);
            if (mOldKey != newKey) {
                // Inject an artifact down event for the new key.
                // An artifact up event for the new key will usually be injected as a single-touch.
                injectMotionEvent(null, MotionEvent.ACTION_DOWN, x, y, downTime, eventTime,
                        mainTracker, keyDetector, true /* isSynthetic */);
                if (action == MotionEvent.ACTION_UP) {
                    // Inject an artifact up event for the new key also.
                    injectMotionEvent(null, MotionEvent.ACTION_UP, x, y, downTime, eventTime,
                            mainTracker, keyDetector, true /* isSynthetic */);
                }
            }
            return;
        }

        Log.w(TAG, "Unknown touch panel behavior: pointer count is "
                + pointerCount + " (previously " + oldPointerCount + ")");
    }

    private static void injectMotionEvent(final MotionEvent sourceEvent, final int action,
            final float x, final float y, final long downTime, final long eventTime,
            final PointerTracker tracker, final KeyDetector keyDetector,
            final boolean isSynthetic) {
        final MotionEvent.PointerProperties[] pointerProperties =
                new MotionEvent.PointerProperties[1];
        pointerProperties[0] = new MotionEvent.PointerProperties();
        pointerProperties[0].id = tracker.mPointerId;
        pointerProperties[0].toolType = MotionEvent.TOOL_TYPE_FINGER;
        final MotionEvent.PointerCoords[] pointerCoords = new MotionEvent.PointerCoords[1];
        pointerCoords[0] = new MotionEvent.PointerCoords();
        pointerCoords[0].x = x;
        pointerCoords[0].y = y;
        pointerCoords[0].pressure = 1.0f;
        pointerCoords[0].size = 1.0f;
        final int metaState = sourceEvent != null ? sourceEvent.getMetaState() : 0;
        final int buttonState = sourceEvent != null ? sourceEvent.getButtonState() : 0;
        final float xPrecision = sourceEvent != null ? sourceEvent.getXPrecision() : 1.0f;
        final float yPrecision = sourceEvent != null ? sourceEvent.getYPrecision() : 1.0f;
        final int deviceId = sourceEvent != null ? sourceEvent.getDeviceId() : 0;
        final int edgeFlags = sourceEvent != null ? sourceEvent.getEdgeFlags() : 0;
        final int source = sourceEvent != null ? sourceEvent.getSource() : 0;
        final int flags = (!isSynthetic && sourceEvent != null) ? sourceEvent.getFlags() : 0;
        final MotionEvent me = MotionEvent.obtain(downTime, eventTime, action, 1,
                pointerProperties, pointerCoords, metaState, buttonState, xPrecision, yPrecision,
                deviceId, edgeFlags, source, flags);
        try {
            tracker.processMotionEvent(me, keyDetector, isSynthetic);
        } finally {
            me.recycle();
        }
    }
}
