package app.belajaryuk.android.data

import app.belajaryuk.core.Bilingual
import app.belajaryuk.core.Track
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class SubjectDataTest {
    private fun subject(id: String = "math", id2: String = "Matematika", en: String = "Mathematics", practice: Any = true) =
        JSONObject().put("id", id).put("name", JSONObject().put("id", id2).put("en", en)).put("punyaLatihan", practice)

    private fun file(vararg curricula: JSONObject, version: Int = 1) =
        JSONObject().put("version", version).put("curricula", JSONArray(curricula.toList())).toString()

    private fun curriculum(track: String = "IGCSE", vararg subjects: JSONObject) =
        JSONObject().put("track", track).put("subjects", JSONArray((subjects.ifEmpty { arrayOf(subject()) }).toList()))

    @Test
    fun shippedSubjectsAreValidAndMatchTheSpecLists() {
        val all = parseSubjects(File("src/main/assets/subjects.json").readText())
        assertEquals(listOf(Track.MERDEKA, Track.IGCSE, Track.ALEVEL), all.map { it.track })
        assertEquals(listOf(13, 11, 11), all.map { it.subjects.size })
        // Only the four core subjects get practice packs, in every curriculum.
        for (c in all) assertEquals(listOf("mathematics", "physics", "chemistry", "biology"), c.subjects.filter { it.hasPractice }.map { it.id })
        assertEquals(Bilingual("Matematika", "Mathematics"), all.first().subjects.first().name)
    }

    @Test
    fun goodFileParses() {
        val parsed = parseSubjects(file(curriculum()))
        assertEquals(listOf(Subject("math", Bilingual("Matematika", "Mathematics"), true)), parsed.single().subjects)
    }

    @Test
    fun brokenFilesAreRefused() {
        val broken = listOf(
            "{}",
            "nope",
            file(curriculum(), version = 2),
            file(curriculum("OTHER")),
            file(curriculum("Nope")),
            file(curriculum(), curriculum()),
            file(curriculum("IGCSE", subject(), subject())),
            file(curriculum("IGCSE", subject(id = "Math"))),
            file(curriculum("IGCSE", subject(en = ""))),
            file(curriculum("IGCSE", subject(id2 = " "))),
            file(curriculum("IGCSE", subject(practice = "yes"))),
            file(curriculum("IGCSE", subject(en = "x".repeat(61)))),
        )
        for (json in broken) assertFailsWith<IllegalArgumentException>(json) { parseSubjects(json) }
    }

    @Test
    fun aBrokenFileGivesNoSubjectsInsteadOfThrowing() {
        assertEquals(emptyList(), subjectsOrEmpty("nope"))
        assertEquals(emptyList(), subjectsOrEmpty(null))
        assertTrue(subjectsOrEmpty(file(curriculum())).isNotEmpty())
    }
}
