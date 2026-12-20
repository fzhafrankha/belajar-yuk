package app.belajaryuk.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MathTextTest {
    @Test fun aLineThatIsOneEquationGivesItsLatex() {
        assertEquals("""F = m \times a""", latexLine("""${'$'}F = m \times a${'$'}"""))
        assertEquals("""\int_0^1 x\,dx""", latexLine("""  ${'$'}${'$'}\int_0^1 x\,dx${'$'}${'$'} """))
    }

    @Test fun wordsAroundAnEquationStayWords() {
        assertEquals("""\text{maka }a = 5\text{ m/s, 50\% }""", latexLine("maka ${'$'}a = 5${'$'} m/s, 50% "))
    }

    @Test fun moneyAndLoneDollarsAreNotEquations() {
        assertNull(latexLine("Harga ${'$'}5"))
        assertNull(latexLine("antara ${'$'}5 dan ${'$'}10"))
        assertNull(latexLine("x ${'$'} y ${'$'} z"))
        assertNull(latexLine("""\${'$'}x\${'$'}"""))
        assertNull(latexLine("""${'$'}${'$'}"""))
        assertNull(latexLine("teks biasa"))
    }
}
