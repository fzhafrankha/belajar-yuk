package app.belajaryuk.core

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IntentionMatchTest {
    @Test fun ignoresCaseAndExtraSpaces() {
        assertTrue(intentionMatches("Aku mau paham bab ini.", "  aku  MAU paham\u00A0bab ini. "))
    }
    @Test fun differentTextFails() {
        assertFalse(intentionMatches("Aku mau paham bab ini.", "aku mau paham bab"))
        assertFalse(intentionMatches("", ""))
        assertFalse(intentionMatches("   ", ""))
    }
    @Test fun composedAndDecomposedAccents() {
        assertTrue(intentionMatches("caf\u00E9", "cafe\u0301"))
    }
    @Test fun arabicHarakatOrderAndDirectionMarks() {
        // ba + shadda + fatha, diketik dengan urutan terbalik, plus tanda arah RTL
        assertTrue(intentionMatches("\u0628\u0651\u064E", "\u200F\u0628\u064E\u0651"))
    }
    @Test fun formatCharBetweenLetterAndMarkDoesNotBlockComposition() {
        assertTrue(intentionMatches("caf\u00E9", "cafe\u200C\u0301"))
    }

    @Test fun emptyTypedTextNeverMatches() {
        assertFalse(intentionMatches("Aku mau paham bab ini.", ""))
    }
    @Test fun apostropheShapesAreTheSame() {
        for (a in listOf("'", "\u2018", "\u2019", "\u02BC"))
            assertTrue(intentionMatches("hafal Al-Qur'an", "hafal al-qur${a}an"), a)
        assertFalse(intentionMatches("don't", "dont"))
    }
    @Test fun oneTrailingPeriodIsForgiven() {
        assertTrue(intentionMatches("paham bab ini.", "paham bab ini"))
        assertTrue(intentionMatches("paham bab ini", "paham bab ini ."))
        assertFalse(intentionMatches("paham bab ini", "paham bab ini.."))
        assertFalse(intentionMatches("paham bab 1.5", "paham bab 15"))
        assertFalse(intentionMatches(".", "."))
    }
    @Test fun standaloneHarakahLeavesNoDoubleSpace() {
        assertTrue(intentionMatches("\u0628 \u0628", "\u0628 \u064E \u0628"))
    }
    @Test fun arabicHarakatAreOptionalButLettersAreNot() {
        assertTrue(intentionMatches("\u0642\u064E\u0631\u064E\u0623\u064E", "\u0642\u0631\u0623"))
        assertTrue(intentionMatches("\u0647\u0670\u0630\u0627", "\u0647\u0630\u0627"))
        assertFalse(intentionMatches("\u0623\u0643\u0644", "\u0627\u0643\u0644")) // hamza bagian dari huruf
        assertFalse(intentionMatches("\u0642\u0631\u0623", "\u0643\u0631\u0623"))
        assertFalse(intentionMatches("caf\u00E9", "cafe"))
    }
}
