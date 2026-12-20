package org.futo.inputmethod.keyboard

import android.content.Context
import android.text.InputType
import android.view.MotionEvent
import android.view.inputmethod.EditorInfo
import androidx.test.InstrumentationRegistry
import androidx.test.filters.SmallTest
import androidx.test.runner.AndroidJUnit4
import org.futo.inputmethod.keyboard.internal.DrawingProxy
import org.futo.inputmethod.keyboard.internal.KeyboardLayoutElement
import org.futo.inputmethod.keyboard.internal.KeyboardParams
import org.futo.inputmethod.keyboard.internal.TimerProxy
import org.futo.inputmethod.latin.InputAttributes
import org.futo.inputmethod.latin.R
import org.futo.inputmethod.latin.settings.LongPressKeySettings
import org.futo.inputmethod.latin.settings.Settings
import org.futo.inputmethod.latin.settings.SettingsValues
import org.futo.inputmethod.v2keyboard.KeyVisualStyle
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale

@SmallTest
@RunWith(AndroidJUnit4::class)
class PointerTrackerSwipeMotionTest {
    private class RecordingListener : KeyboardActionListener.Adapter() {
        var swipeStartCount = 0
        var swipeEndCount = 0
        var lastCommit: Boolean? = null
        var codeInputCount = 0
        var swipeDownCloseCount = 0

        override fun onSwipeDeleteWordStart(): Boolean {
            swipeStartCount++
            return true
        }

        override fun onSwipeDeleteWordEnd(commit: Boolean) {
            swipeEndCount++
            lastCommit = commit
        }

        override fun onCodeInput(primaryCode: Int, x: Int, y: Int, isKeyRepeat: Boolean) {
            codeInputCount++
        }

        override fun onSwipeDownClose() {
            swipeDownCloseCount++
        }
    }

    private class FakeKeyDetector(
        private val keyboard: Keyboard,
        var key: Key?
    ) : KeyDetector() {
        override fun getKeyboard(): Keyboard = keyboard
        override fun detectHitKey(x: Int, y: Int): Key? = key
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

    private lateinit var context: Context
    private lateinit var listener: RecordingListener
    private lateinit var keyDetector: FakeKeyDetector
    private lateinit var tracker: PointerTracker
    private var threshold = 0
    private var savedSettingsValues: Any? = null
    private var savedTrackers: List<PointerTracker> = emptyList()
    private val savedStatics = HashMap<String, Any?>()

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getTargetContext()
        listener = RecordingListener()

        for (name in STATIC_FIELDS) {
            savedStatics[name] = getStaticField(name)
        }
        savedTrackers = getTrackers().toList()
        getTrackers().clear()
        val attrs = context.obtainStyledAttributes(R.styleable.MainKeyboardView)
        PointerTracker.init(attrs, TimerProxy.Adapter(), noOpDrawingProxy)
        attrs.recycle()
        PointerTracker.setKeyboardActionListener(listener)

        savedSettingsValues = getField(Settings.getInstance(), Settings::class.java,
            "mSettingsValues")
        setField(Settings.getInstance(), Settings::class.java, "mSettingsValues",
            createSettingsValues())

        val keyboard = createKeyboard()
        keyDetector = FakeKeyDetector(keyboard, createTestKey())
        tracker = PointerTracker.getPointerTracker(0)
        threshold = getStaticField("sPointerBigStep") as Int
    }

    @After
    fun tearDown() {
        try {
            PointerTracker.cancelAllPointerTrackers()
        } finally {
            val trackers = getTrackers()
            trackers.clear()
            trackers.addAll(savedTrackers)
            savedStatics.forEach { (name, value) -> setStaticField(name, value) }
            setField(Settings.getInstance(), Settings::class.java, "mSettingsValues",
                savedSettingsValues)
        }
    }

    @Test
    fun batchedMovementStartsSwipeDeleteWord() {
        val x = 500
        val y = 100
        val intermediate = x - threshold * 18 / 32
        val end = x - threshold * 36 / 32

        dispatch(motionEvent(MotionEvent.ACTION_DOWN, x, y, 1000L))
        dispatch(batchedMoveEvent(1010L, intermediate to y, end to y))
        assertEquals(1, listener.swipeStartCount)

        dispatch(motionEvent(MotionEvent.ACTION_UP, end, y, 1020L))
        assertEquals(1, listener.swipeEndCount)
        assertEquals(true, listener.lastCommit)
    }

    @Test
    fun singleJumpDoesNotStartSwipeDeleteWord() {
        val x = 500
        val y = 100
        val end = x - threshold

        dispatch(motionEvent(MotionEvent.ACTION_DOWN, x, y, 1000L))
        dispatch(motionEvent(MotionEvent.ACTION_MOVE, end, y, 1010L))
        assertEquals(0, listener.swipeStartCount)

        dispatch(motionEvent(MotionEvent.ACTION_UP, end, y, 1020L))
        assertEquals(0, listener.swipeStartCount)
        assertEquals(0, listener.swipeEndCount)
    }

    @Test
    fun separateTapsDoNotCombineIntoWordSwipe() {
        dispatch(motionEvent(MotionEvent.ACTION_DOWN, 500, 100, 1000L))
        dispatch(motionEvent(MotionEvent.ACTION_UP, 500, 100, 1010L))
        dispatch(motionEvent(MotionEvent.ACTION_DOWN, 450, 100, 1020L))
        dispatch(motionEvent(MotionEvent.ACTION_UP, 450, 100, 1030L))

        assertEquals(0, listener.swipeStartCount)
        assertEquals(2, listener.codeInputCount)
    }

    @Test
    fun verticalActionExcludesHistoricalWordSwipe() {
        val x = 500
        val y = 100
        val intermediate = x - threshold * 18 / 32
        val end = x - threshold * 36 / 32

        dispatch(motionEvent(MotionEvent.ACTION_DOWN, x, y, 1000L))
        dispatch(motionEvent(MotionEvent.ACTION_MOVE, x, y + threshold, 1010L))
        dispatch(batchedMoveEvent(1020L, intermediate to y, end to y,
            (end - threshold / 8) to y))
        assertEquals(0, listener.swipeStartCount)

        dispatch(motionEvent(MotionEvent.ACTION_UP, end, y, 1030L))
        assertEquals(0, listener.swipeStartCount)
        assertEquals(1, listener.swipeDownCloseCount)
    }

    @Test
    fun nullKeyContactResetsSwipeDeleteContinuity() {
        val gesture = getField(tracker, "mLeftSwipeDeleteWord") as LeftSwipeDeleteWordGesture
        val gestureListener =
            getField(tracker, "mSwipeDeleteWordListener") as LeftSwipeDeleteWordGesture.Listener

        assertFalse(gesture.onMove(-threshold * 18 / 32, 0, threshold, false, true,
            gestureListener))
        assertEquals(true, getField(gesture, "mHasIntermediatePoint"))

        keyDetector.key = null
        dispatch(motionEvent(MotionEvent.ACTION_DOWN, 500, 100, 1000L))

        assertEquals(false, getField(gesture, "mHasIntermediatePoint"))
        assertEquals(true, getField(tracker, "mStartedOnSwipeDeleteExemptKey"))
        dispatch(motionEvent(MotionEvent.ACTION_UP, 500, 100, 1010L))
    }

    private fun createTestKey(): Key = Key(
        code = 'a'.code,
        label = "a",
        labelFlags = 0,
        width = 100,
        height = 100,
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

    private fun createKeyboard(): Keyboard {
        val editorInfo = EditorInfo()
        editorInfo.inputType = InputType.TYPE_CLASS_TEXT
        val keyboardId = KeyboardId(
            "qwerty",
            Locale.US,
            0,
            400,
            KeyboardId.MODE_TEXT,
            KeyboardId.ELEMENT_ALPHABET,
            editorInfo,
            false,
            false,
            0,
            null,
            false,
            false,
            false,
            0,
            false,
            false,
            false,
            LongPressKeySettings.forTest(),
            KeyboardLayoutElement.fromElementId(KeyboardId.ELEMENT_ALPHABET)
        )
        val params = KeyboardParams()
        params.mId = keyboardId
        params.mOccupiedWidth = 0
        params.mOccupiedHeight = 400
        params.mMostCommonKeyWidth = 100
        params.mMostCommonKeyHeight = 100
        params.mVerticalGap = 0
        return Keyboard(params)
    }

    private fun createSettingsValues(): SettingsValues {
        val prefs = context.getSharedPreferences("sym590_test", 0)
        prefs.edit()
            .clear()
            .putBoolean(Settings.PREF_GESTURE_INPUT, false)
            .putBoolean(Settings.PREF_DELETE_WORD_SWIPE, true)
            .putBoolean(Settings.PREF_SWIPE_DOWN_CLOSE, true)
            .putBoolean(Settings.PREF_SWIPE_UP_SHIFT, true)
            .commit()
        val editorInfo = EditorInfo()
        editorInfo.inputType = InputType.TYPE_CLASS_TEXT
        editorInfo.privateImeOptions = "org.futo.inputmethod.latin.ForceLocale=en-US"
        return SettingsValues(context, prefs, context.resources,
            InputAttributes(editorInfo, false, ""))
    }

    private fun motionEvent(action: Int, x: Int, y: Int, eventTime: Long): MotionEvent =
        MotionEvent.obtain(0L, eventTime, action, x.toFloat(), y.toFloat(), 0)

    private fun batchedMoveEvent(eventTime: Long, vararg samples: Pair<Int, Int>): MotionEvent {
        val startTime = eventTime - (samples.size - 1)
        val event = MotionEvent.obtain(0L, startTime, MotionEvent.ACTION_MOVE,
            samples[0].first.toFloat(), samples[0].second.toFloat(), 0)
        for (index in 1 until samples.size) {
            event.addBatch(startTime + index, samples[index].first.toFloat(),
                samples[index].second.toFloat(), 1.0f, 1.0f, 0)
        }
        return event
    }

    @Suppress("UNCHECKED_CAST")
    private fun getTrackers(): ArrayList<PointerTracker> =
        getStaticField("sTrackers") as ArrayList<PointerTracker>

    private fun dispatch(event: MotionEvent) {
        try {
            tracker.processMotionEvent(event, keyDetector)
        } finally {
            event.recycle()
        }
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

    private fun setField(target: Any, declaringClass: Class<*>, name: String, value: Any?) {
        val field = declaringClass.getDeclaredField(name)
        field.isAccessible = true
        field.set(target, value)
    }

    private fun getField(target: Any, declaringClass: Class<*>, name: String): Any? {
        val field = declaringClass.getDeclaredField(name)
        field.isAccessible = true
        return field.get(target)
    }

    private fun getField(target: Any, name: String): Any? =
        getField(target, target.javaClass, name)

    companion object {
        private val STATIC_FIELDS = listOf(
            "sTimerProxy",
            "sDrawingProxy",
            "sListener",
            "sParams",
            "sTypingTimeRecorder",
            "sGestureStrokeRecognitionParams",
            "sGestureStrokeDrawingParams",
            "sNeedsPhantomSuddenMoveEventHack"
        )
    }
}
