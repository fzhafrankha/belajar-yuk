package app.belajaryuk.core

private const val MIN_OPTIONS_PER_QUESTION = 2
private const val STEPS_PER_TECHNIQUE = 3
private const val STUDY_PLACEHOLDER = "{s}"
private const val BREAK_PLACEHOLDER = "{b}"

data class Bilingual(val indonesian: String, val english: String) {
    fun pick(language: String): String = if (language == "id") indonesian else english
}

data class QuizOption(val id: String, val text: Bilingual, val points: Map<String, Int>)

data class QuizQuestion(val id: String, val text: Bilingual, val options: List<QuizOption>)

data class Technique(
    val id: String,
    val name: Bilingual,
    val why: Bilingual,
    val steps: List<Bilingual>,
    val suggestedMinutes: Int,
    val breakPlan: BreakPlan?,
)

data class Quiz(
    val version: Int,
    val minAnswered: Int,
    val tieOrder: List<String>,
    val questions: List<QuizQuestion>,
    val techniques: List<Technique>,
) {
    fun technique(id: String?): Technique? = techniques.firstOrNull { it.id == id }
}

data class Suggestion(val main: Technique, val support: Technique)

/** [answers] maps question id to option id; pairs the quiz does not know are ignored. */
fun answeredCount(quiz: Quiz, answers: Map<String, String>): Int = chosenOptions(quiz, answers).size

/** Null when fewer than [Quiz.minAnswered] questions are answered. */
fun suggest(quiz: Quiz, answers: Map<String, String>): Suggestion? {
    val chosen = chosenOptions(quiz, answers)
    if (chosen.size < quiz.minAnswered) return null

    val scores = chosen
        .flatMap { it.points.entries }
        .groupingBy { it.key }
        .fold(0) { total, entry -> total + entry.value }
    val ranked = quiz.techniques.sortedWith(
        compareByDescending<Technique> { scores[it.id] ?: 0 }.thenBy { quiz.tieOrder.indexOf(it.id) },
    )
    return Suggestion(ranked.getOrNull(0) ?: return null, ranked.getOrNull(1) ?: return null)
}

/** One sentence per problem in the quiz data; empty when the data is usable. */
fun quizProblems(quiz: Quiz): List<String> = buildList {
    val techniqueIds = quiz.techniques.map { it.id }

    if (quiz.version < 1) add("version must be >= 1, was ${quiz.version}")
    if (quiz.minAnswered !in 1..quiz.questions.size) {
        add("minAnswered must be in 1..${quiz.questions.size}, was ${quiz.minAnswered}")
    }
    for (id in duplicates(quiz.questions.map { it.id })) add("question id $id is used twice")
    for (id in duplicates(techniqueIds)) add("technique id $id is used twice")
    if (quiz.tieOrder.sorted() != techniqueIds.distinct().sorted()) {
        add("tieOrder must list every technique id once, was ${quiz.tieOrder}")
    }

    for (question in quiz.questions) {
        val where = "question ${question.id}"
        if (question.options.size < MIN_OPTIONS_PER_QUESTION) {
            add("$where needs at least $MIN_OPTIONS_PER_QUESTION options")
        }
        for (id in duplicates(question.options.map { it.id })) add("$where uses option id $id twice")
        addAll(textProblems(where, question.text))
        for (option in question.options) {
            val whereOption = "$where option ${option.id}"
            addAll(textProblems(whereOption, option.text))
            for ((id, points) in option.points) {
                if (id !in techniqueIds) add("$whereOption gives points to unknown technique $id")
                if (points < 0) add("$whereOption gives negative points to $id")
            }
        }
    }

    for (technique in quiz.techniques) {
        val where = "technique ${technique.id}"
        val texts = listOf(technique.name, technique.why) + technique.steps
        for (text in texts) addAll(textProblems(where, text))
        if (technique.steps.size != STEPS_PER_TECHNIQUE) {
            add("$where needs exactly $STEPS_PER_TECHNIQUE steps, has ${technique.steps.size}")
        }
        if (technique.suggestedMinutes !in CoreConfig.MIN_DURATION_MINUTES..CoreConfig.MAX_DURATION_MINUTES) {
            add("$where suggestedMinutes is out of range: ${technique.suggestedMinutes}")
        }
        val usesPlaceholder = texts.any { text ->
            listOf(text.indonesian, text.english).any { STUDY_PLACEHOLDER in it || BREAK_PLACEHOLDER in it }
        }
        if (technique.breakPlan == null && usesPlaceholder) {
            add("$where uses a break placeholder but has no breakPlan")
        }
    }
}

fun fillBreakPlan(text: String, plan: BreakPlan?): String =
    if (plan == null) {
        text
    } else {
        text.replace(STUDY_PLACEHOLDER, plan.studyMinutes.toString())
            .replace(BREAK_PLACEHOLDER, plan.breakMinutes.toString())
    }

private fun chosenOptions(quiz: Quiz, answers: Map<String, String>): List<QuizOption> =
    answers.mapNotNull { (questionId, optionId) ->
        quiz.questions.firstOrNull { it.id == questionId }?.options?.firstOrNull { it.id == optionId }
    }

private fun duplicates(ids: List<String>): Set<String> =
    ids.groupingBy { it }.eachCount().filterValues { it > 1 }.keys

private fun textProblems(where: String, text: Bilingual): List<String> = buildList {
    if (text.indonesian.isBlank() || text.english.isBlank()) add("$where has an empty text")
    for (placeholder in listOf(STUDY_PLACEHOLDER, BREAK_PLACEHOLDER)) {
        if ((placeholder in text.indonesian) != (placeholder in text.english)) {
            add("$where has $placeholder in only one language")
        }
    }
}
