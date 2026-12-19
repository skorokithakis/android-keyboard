package org.futo.inputmethod.latin.inputlogic;

public final class WordBoundaryUtils {
    private WordBoundaryUtils() {}

    private static int getCharacterClass(final char c) {
        if (Character.isLetter(c) || c == '_' || Character.isDigit(c) || c == '\'') {
            return 1;
        } else if (Character.isWhitespace(c)) {
            return 2;
        } else {
            return 3;
        }
    }

    public static int getWordBoundaryStepsBeforeCursor(final CharSequence charsBeforeCursor,
            final boolean skipInitialWhitespace) {
        int steps = 0;
        int i = charsBeforeCursor.length() - 1;

        while (i >= 0 && Character.isWhitespace(charsBeforeCursor.charAt(i))) {
            i--;
            steps--;
        }

        final int charClass = i >= 0 ? getCharacterClass(charsBeforeCursor.charAt(i)) : -1;
        while (i >= 0 && getCharacterClass(charsBeforeCursor.charAt(i)) == charClass) {
            i--;
            steps--;
        }

        if (skipInitialWhitespace) {
            while (i >= 0 && Character.isWhitespace(charsBeforeCursor.charAt(i))) {
                i--;
                steps--;
            }
        }
        return steps;
    }

    public static int getWordBoundaryStepsAfterCursor(final CharSequence charsAfterCursor,
            final boolean skipTrailingWhitespace) {
        int steps = 0;
        int i = 0;

        while (i < charsAfterCursor.length() && Character.isWhitespace(charsAfterCursor.charAt(i))) {
            i++;
            steps++;
        }

        final int charClass = i < charsAfterCursor.length()
                ? getCharacterClass(charsAfterCursor.charAt(i)) : -1;
        while (i < charsAfterCursor.length()
                && getCharacterClass(charsAfterCursor.charAt(i)) == charClass) {
            i++;
            steps++;
        }

        if (skipTrailingWhitespace) {
            while (i < charsAfterCursor.length()
                    && Character.isWhitespace(charsAfterCursor.charAt(i))) {
                i++;
                steps++;
            }
        }
        return steps;
    }
}
