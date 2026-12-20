package org.futo.inputmethod.latin;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import androidx.test.filters.SmallTest;
import androidx.test.runner.AndroidJUnit4;

import org.futo.inputmethod.event.Event;
import org.futo.inputmethod.latin.common.Constants;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Locale;

@SmallTest
@RunWith(AndroidJUnit4.class)
public class WordComposerCaseOverrideTest {
    private static void type(final WordComposer composer, final String text) {
        for (int index = 0; index < text.length(); index++) {
            final Event event = Event.createEventForCodePointFromUnknownSource(
                    text.charAt(index));
            composer.applyProcessedEvent(composer.processEvent(event));
        }
    }

    @Test
    public void firstOverrideAppliesToDisplayAndClearsOnEdit() {
        final WordComposer composer = new WordComposer();
        type(composer, "john");
        composer.setCaseOverride(WordComposer.CASE_OVERRIDE_FIRST);

        assertEquals("john", composer.getTypedWord());
        assertEquals("John", composer.getTypedWordWithCaseOverride(Locale.ENGLISH));
        assertTrue(composer.isOrWillBeOnlyFirstCharCapitalized());
        assertFalse(composer.isAllUpperCase());
        assertFalse(composer.isMostlyCaps());

        type(composer, "p");

        assertEquals("johnp", composer.getTypedWord());
        assertEquals("johnp", composer.getTypedWordWithCaseOverride(Locale.ENGLISH));
        assertFalse(composer.isOrWillBeOnlyFirstCharCapitalized());
        assertEquals(WordComposer.CASE_OVERRIDE_NONE, composer.getCaseOverride());
    }

    @Test
    public void allUpperOverrideSurvivesEditAndEndsOnReset() {
        final WordComposer composer = new WordComposer();
        type(composer, "hel");
        composer.setCaseOverride(WordComposer.CASE_OVERRIDE_ALL);

        type(composer, "l");

        assertEquals("hell", composer.getTypedWord());
        assertEquals("HELL", composer.getTypedWordWithCaseOverride(Locale.ENGLISH));
        assertTrue(composer.isAllUpperCase());
        assertFalse(composer.isMostlyCaps());

        composer.reset(true);

        assertEquals(WordComposer.CASE_OVERRIDE_NONE, composer.getCaseOverride());
        assertFalse(composer.isAllUpperCase());
    }

    @Test
    public void deleteClearsFirstOverride() {
        final WordComposer composer = new WordComposer();
        type(composer, "john");
        composer.setCaseOverride(WordComposer.CASE_OVERRIDE_FIRST);

        final Event delete = Event.createSoftwareKeypressEvent(Event.NOT_A_CODE_POINT,
                Constants.CODE_DELETE, 0, 0, false);
        composer.applyProcessedEvent(composer.processEvent(delete));

        assertEquals("joh", composer.getTypedWord());
        assertEquals(WordComposer.CASE_OVERRIDE_NONE, composer.getCaseOverride());
    }

    @Test
    public void deleteToEmptyClearsAnyOverride() {
        final WordComposer composer = new WordComposer();
        type(composer, "j");
        composer.setCaseOverride(WordComposer.CASE_OVERRIDE_ALL);

        final Event delete = Event.createSoftwareKeypressEvent(Event.NOT_A_CODE_POINT,
                Constants.CODE_DELETE, 0, 0, false);
        composer.applyProcessedEvent(composer.processEvent(delete));

        assertEquals("", composer.getTypedWord());
        assertEquals(WordComposer.CASE_OVERRIDE_NONE, composer.getCaseOverride());
    }

    @Test
    public void nonEditingEventDoesNotClearFirstOverride() {
        final WordComposer composer = new WordComposer();
        type(composer, "john");
        composer.setCaseOverride(WordComposer.CASE_OVERRIDE_FIRST);

        final Event shift = Event.createSoftwareKeypressEvent(Event.NOT_A_CODE_POINT,
                Constants.CODE_SHIFT, 0, 0, false);
        composer.processEvent(shift);

        assertEquals("john", composer.getTypedWord());
        assertEquals(WordComposer.CASE_OVERRIDE_FIRST, composer.getCaseOverride());
    }

    @Test
    public void combinerEditClearsFirstOverride() {
        final WordComposer composer = new WordComposer();
        type(composer, "a");
        composer.setCaseOverride(WordComposer.CASE_OVERRIDE_FIRST);

        final Event deadKey = Event.createDeadEvent(0x02C6, Event.NOT_A_KEY_CODE, null);
        composer.processEvent(deadKey);

        assertEquals(WordComposer.CASE_OVERRIDE_NONE, composer.getCaseOverride());
    }

    @Test
    public void commitStoresOverriddenWordAndClearsOverride() {
        final WordComposer composer = new WordComposer();
        type(composer, "helo");
        composer.setCaseOverride(WordComposer.CASE_OVERRIDE_FIRST);

        final LastComposedWord lastComposedWord = composer.commitWord(
                LastComposedWord.COMMIT_TYPE_DECIDED_WORD, "Hello", "",
                NgramContext.EMPTY_PREV_WORDS_INFO, Locale.ENGLISH);

        assertEquals("Helo", lastComposedWord.mTypedWord);
        assertEquals("Hello", lastComposedWord.mCommittedWord.toString());
        assertEquals(WordComposer.CASE_OVERRIDE_NONE, composer.getCaseOverride());
        assertFalse(composer.isComposingWord());
    }
}
