package app.belajaryuk.android.quiz

import android.content.Context
import app.belajaryuk.android.data.QuizAnswers
import app.belajaryuk.core.Bilingual
import app.belajaryuk.core.BreakPlan
import app.belajaryuk.core.Quiz
import app.belajaryuk.core.QuizOption
import app.belajaryuk.core.QuizQuestion
import app.belajaryuk.core.Suggestion
import app.belajaryuk.core.Technique
import app.belajaryuk.core.quizProblems
import app.belajaryuk.core.suggest
import org.json.JSONException
import org.json.JSONObject

private const val QUIZ_ASSET = "quiz.json"

private var loaded: Quiz? = null

/** The shipped quiz, parsed once per process. */
@Synchronized
fun loadQuiz(context: Context): Quiz =
    loaded ?: parseQuiz(context.assets.open(QUIZ_ASSET).bufferedReader().use { it.readText() }).also { loaded = it }

/** Null without stored answers, or when they were given to another version of the quiz. */
fun suggestionFor(quiz: Quiz, stored: QuizAnswers?): Suggestion? =
    stored?.takeIf { it.version == quiz.version }?.let { suggest(quiz, it.answers) }

/** Throws [IllegalArgumentException] listing the problems; a value of the wrong type is one, never a default. */
fun parseQuiz(json: String): Quiz {
    val root = try {
        JSONObject(json)
    } catch (e: JSONException) {
        throw IllegalArgumentException("$QUIZ_ASSET: ${e.message}", e)
    }
    val problems = mutableListOf<String>()
    val quiz = readQuiz(root, problems)
    // Content is only checked once every value could be read, or a skipped entry would raise false alarms.
    if (problems.isEmpty()) problems += quizProblems(quiz)
    require(problems.isEmpty()) { "$QUIZ_ASSET: ${problems.joinToString("; ")}" }
    return quiz
}

private fun readQuiz(o: JSONObject, problems: MutableList<String>): Quiz {
    fun <T> field(read: () -> T, fallback: T): T = try {
        read()
    } catch (e: JSONException) {
        problems += e.message.orEmpty()
        fallback
    }
    return Quiz(
        version = field({ typed(o, "version") }, 0),
        minAnswered = field({ typed(o, "min_answered") }, 0),
        tieOrder = field({ entries(o, "tie_order", problems) { it as? String ?: throw JSONException("not text") } }, emptyList()),
        questions = field({ entries(o, "questions", problems) { question(it as JSONObject) } }, emptyList()),
        techniques = field({ entries(o, "techniques", problems) { technique(it as JSONObject) } }, emptyList()),
    )
}

/** A broken element is reported and left out, so the ones after it are still checked. */
private fun <T> entries(o: JSONObject, key: String, problems: MutableList<String>, read: (Any) -> T): List<T> {
    val array = o.getJSONArray(key)
    return (0 until array.length()).mapNotNull { i ->
        // Besides JSONException: a failed cast, and the bounds BreakPlan refuses.
        runCatching { read(array.get(i)) }
            .onFailure { problems += "$key[$i]: ${it.message}" }
            .getOrNull()
    }
}

private fun question(o: JSONObject): QuizQuestion {
    val options = o.getJSONArray("options")
    return QuizQuestion(
        id = typed(o, "id"),
        text = text(o.getJSONObject("text")),
        options = (0 until options.length()).map { option(options.getJSONObject(it)) },
    )
}

private fun option(o: JSONObject): QuizOption {
    val points = o.getJSONObject("points")
    return QuizOption(
        id = typed(o, "id"),
        text = text(o.getJSONObject("text")),
        points = buildMap { for (technique in points.keys()) put(technique, typed<Int>(points, technique)) },
    )
}

private fun technique(o: JSONObject): Technique {
    val steps = o.getJSONArray("steps")
    val plan = if (o.has("break_plan")) o.getJSONObject("break_plan") else null
    return Technique(
        id = typed(o, "id"),
        name = text(o.getJSONObject("name")),
        why = text(o.getJSONObject("why")),
        steps = (0 until steps.length()).map { text(steps.getJSONObject(it)) },
        suggestedMinutes = typed(o, "minutes"),
        breakPlan = plan?.let { BreakPlan(typed(it, "study"), typed(it, "break")) },
    )
}

private fun text(o: JSONObject) = Bilingual(indonesian = typed(o, "id"), english = typed(o, "en"))

// Read with get and type-checked, as in Codec: getString and getInt coerce.
private inline fun <reified T> typed(o: JSONObject, key: String): T =
    o.get(key) as? T ?: throw JSONException("$key must be ${T::class.simpleName}")
