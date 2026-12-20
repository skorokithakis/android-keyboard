package org.futo.inputmethod.keyboard

import androidx.test.filters.SmallTest
import androidx.test.runner.AndroidJUnit4
import org.futo.inputmethod.keyboard.internal.DrawingProxy
import org.futo.inputmethod.keyboard.internal.GestureStrokeRecognitionParams
import org.futo.inputmethod.keyboard.internal.TimerProxy
import org.futo.inputmethod.latin.common.Constants
import org.futo.inputmethod.v2keyboard.KeyVisualStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@SmallTest
@RunWith(AndroidJUnit4::class)
class PointerTrackerSwipeReleaseTest {
    private class RecordingListener : KeyboardActionListener.Adapter() {
        var swipeStartCount = 0
        var swipeEndCount = 0
        var lastCommit: Boolean? = null
        var deleteActiveCount = 0
        var pointerActiveCount = 0

        override fun onSwipeDeleteWordStart(): Boolean {
            swipeStartCount++
            return true
        }

        override fun onSwipeDeleteWordEnd(commit: Boolean) {
            swipeEndCount++
            lastCommit = commit
        }

        override fun onUpWithDeletePointerActive() {
            deleteActiveCount++
        }

        override fun onUpWithPointerActive() {
            pointerActiveCount++
        }
    }

    private val noOpDrawingProxy = object : DrawingProxy {
        override fun onKeyPressed(key: Key, withPreview: Boolean) {}
        override fun onKeyReleased(key: Key, withAnimation: Boolean) {}
        override fun showMoreKeysKeyboard(key: Key, tracker: PointerTracker): MoreKeysPanel? = null
        override fun startWhileTypingAnimation(fadeInOrOut: Int) {}
        override fun showSlidingKeyInputPreview(tracker: PointerTracker?) {}
        override fun showGestureTrail(
            tracker: PointerTracker,
            showsFloatingPreviewText: Boolean
        ) {}
        override fun dismissGestureFloatingPreviewTextWithoutDelay() {}
    }

    private fun setStaticField(name: String, value: Any?) {
        val field = PointerTracker::class.java.getDeclaredField(name)
        field.isAccessible = true
        field.set(null, value)
    }

    private fun getStaticField(name: String): Any? {
        val field = PointerTracker::class.java.getDeclaredField(name)
        field.isAccessible = true
        return field.get(null)
    }

    private fun setField(target: Any, name: String, value: Any?) {
        val field = target.javaClass.getDeclaredField(name)
        field.isAccessible = true
        field.set(target, value)
    }

    private fun getField(target: Any, name: String): Any? {
        val field = target.javaClass.getDeclaredField(name)
        field.isAccessible = true
        return field.get(target)
    }

    @Test
    fun swipeUpQualifiesOnlyForUpwardDominantMotion() {
        assertTrue(PointerTracker.isQualifyingSwipeUp(0, -32, 32))
        assertFalse(PointerTracker.isQualifyingSwipeUp(0, -31, 32))
        assertFalse(PointerTracker.isQualifyingSwipeUp(0, 32, 32))
        assertFalse(PointerTracker.isQualifyingSwipeUp(16, -32, 32))
        assertFalse(PointerTracker.isQualifyingSwipeUp(-17, -32, 32))
    }

    @Test
    fun swipeDownQualifiesOnlyForDownwardDominantMotion() {
        assertTrue(PointerTracker.isQualifyingSwipeDown(0, 32, 32))
        assertFalse(PointerTracker.isQualifyingSwipeDown(0, 31, 32))
        assertFalse(PointerTracker.isQualifyingSwipeDown(0, -32, 32))
        assertFalse(PointerTracker.isQualifyingSwipeDown(16, 32, 32))
        assertFalse(PointerTracker.isQualifyingSwipeDown(-17, 32, 32))
    }

    @Test
    fun syntheticReleaseOverBackspaceDoesNotDeleteOrRemap() {
        val originalTimerProxy = getStaticField("sTimerProxy")
        val originalDrawingProxy = getStaticField("sDrawingProxy")
        val originalGestureParams = getStaticField("sGestureStrokeRecognitionParams")
        val originalListener = getStaticField("sListener")
        var tracker: PointerTracker? = null
        try {
            val listener = RecordingListener()
            setStaticField("sTimerProxy", TimerProxy.Adapter())
            setStaticField("sDrawingProxy", noOpDrawingProxy)
            setStaticField("sGestureStrokeRecognitionParams", GestureStrokeRecognitionParams.DEFAULT)
            PointerTracker.setKeyboardActionListener(listener)

            val trackerConstructor = PointerTracker::class.java
                .getDeclaredConstructor(Int::class.javaPrimitiveType!!)
            trackerConstructor.isAccessible = true
            tracker = trackerConstructor.newInstance(0) as PointerTracker
            val gesture = getField(tracker, "mLeftSwipeDeleteWord") as LeftSwipeDeleteWordGesture
            val gestureListener =
                getField(tracker, "mSwipeDeleteWordListener") as LeftSwipeDeleteWordGesture.Listener
            assertFalse(gesture.onMove(-16, 0, 32, false, true, gestureListener))
            assertTrue(gesture.onMove(-32, 0, 32, false, true, gestureListener))
            assertEquals(1, listener.swipeStartCount)

            val deleteKey = Key(
                code = Constants.CODE_DELETE,
                label = "",
                labelFlags = 0,
                width = 10,
                height = 10,
                horizontalGap = 0,
                verticalGap = 0,
                x = 0,
                y = 0,
                visualStyle = KeyVisualStyle.Normal,
                actionFlags = 0,
                isFastLongPress = false,
                row = 0,
                column = 0
            )
            setField(tracker, "mCursorMoved", true)
            setField(tracker, "mCurrentKey", deleteKey)
            setField(tracker, "mKeyboardLayoutHasBeenChanged", true)

            tracker.onPhantomUpEvent(1234L)

            assertEquals(1, listener.swipeEndCount)
            assertEquals(false, listener.lastCommit)
            assertEquals(0, listener.deleteActiveCount)
            assertEquals(0, listener.pointerActiveCount)
            assertEquals(true, getField(tracker, "mKeyboardLayoutHasBeenChanged"))
            assertEquals(null, getField(tracker, "mCurrentKey"))
            assertEquals(false, getField(tracker, "mCursorMoved"))
            assertEquals(true, getField(tracker, "mIsTrackingForActionDisabled"))
        } finally {
            tracker?.let {
                setField(it, "mCurrentKey", null)
                setField(it, "mCursorMoved", false)
                setField(it, "mKeyboardLayoutHasBeenChanged", false)
                setField(it, "mIsTrackingForActionDisabled", false)
                val gesture = getField(it, "mLeftSwipeDeleteWord") as LeftSwipeDeleteWordGesture
                gesture.reset()
            }
            setStaticField("sTimerProxy", originalTimerProxy)
            setStaticField("sDrawingProxy", originalDrawingProxy)
            setStaticField("sGestureStrokeRecognitionParams", originalGestureParams)
            setStaticField("sListener", originalListener)
        }
    }
}
