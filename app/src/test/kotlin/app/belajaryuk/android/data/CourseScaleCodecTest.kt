package app.belajaryuk.android.data

import app.belajaryuk.core.GradeScale
import app.belajaryuk.core.ScaleSpec
import app.belajaryuk.core.Track
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class CourseScaleCodecTest {
    private val start = LocalDate.of(2026, 7, 1)

    private fun course(id: String, track: Track = Track.OTHER, scale: ScaleSpec? = null) =
        Course(id, "Subject $id", track, null, start, start.plusMonths(5), null, 80.0, null, scale)

    private fun stored(scale: Any?, track: String = "OTHER"): String = JSONArray().put(
        JSONObject().put("id", "c").put("name", "Calculus").put("track", track)
            .put("periodStart", "2026-07-01").put("periodEnd", "2026-12-31").put("scale", scale),
    ).toString()

    @Test
    fun everyKindOfScaleRoundTrips() {
        val list = listOf(
            course("gpa", scale = ScaleSpec(0.0, 4.0, true)),
            course("german", scale = ScaleSpec(1.0, 6.0, false)),
            course("custom", scale = ScaleSpec(0.5, 9999.0, true)),
            course("letters", scale = ScaleSpec(labels = listOf("A+", "A", "A-", "B+", "B", "B-", "C+", "C", "C-", "D", "F"))),
            course("percent"),
        )
        assertEquals(list, Codec.decodeCourses(Codec.encodeCourses(list)))
        // Without a scale nothing is written, so a 0-100 subject is stored as before scales.
        assertFalse(JSONArray(Codec.encodeCourses(listOf(course("percent")))).getJSONObject(0).has("scale"))
    }

    @Test
    fun aBadScaleReadsAsPercentAndKeepsTheCourse() {
        val bad = listOf(
            "not an object", 4, JSONObject(), JSONObject().put("kind", "stars"),
            JSONObject().put("kind", "numeric").put("min", 0).put("max", 4),
            JSONObject().put("kind", "numeric").put("min", "0").put("max", 4).put("higherIsBetter", true),
            JSONObject().put("kind", "numeric").put("min", 4).put("max", 0).put("higherIsBetter", true),
            JSONObject().put("kind", "numeric").put("min", 0).put("max", 1e9).put("higherIsBetter", true),
            JSONObject().put("kind", "numeric").put("min", -1).put("max", 4).put("higherIsBetter", "yes"),
            JSONObject().put("kind", "labels").put("labels", "A,B"),
            JSONObject().put("kind", "labels").put("labels", JSONArray().put("A")),
            JSONObject().put("kind", "labels").put("labels", JSONArray().put("A").put(1)),
            JSONObject().put("kind", "labels").put("labels", JSONArray().put("A").put("A")),
        )
        for (scale in bad) {
            val course = Codec.decodeCourses(stored(scale)).single()
            assertNull(course.scale, scale.toString())
            assertEquals(GradeScale.PERCENT, course.gradeScale, scale.toString())
        }
    }

    @Test
    fun aScaleOnlyCountsOnOther() {
        val gpa = JSONObject().put("kind", "numeric").put("min", 0).put("max", 4).put("higherIsBetter", true)
        assertEquals(ScaleSpec(0.0, 4.0, true), Codec.decodeCourses(stored(gpa)).single().scale)
        assertNull(Codec.decodeCourses(stored(gpa, "MERDEKA")).single().scale)
        assertEquals(GradeScale.of(Track.IGCSE), Codec.decodeCourses(stored(gpa, "IGCSE")).single().gradeScale)
    }
}
