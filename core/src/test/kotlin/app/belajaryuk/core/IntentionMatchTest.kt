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
}
