package app.belajaryuk.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.belajaryuk.android.R
import app.belajaryuk.android.quiz.loadQuiz
import app.belajaryuk.core.BreakPlan
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.Technique

private val PHASE_BOUNDS = CoreConfig.MIN_PHASE_MINUTES..CoreConfig.MAX_PHASE_MINUTES

/** Null when [technique] has no break plan, or when the typed minutes are not a valid plan. */
internal fun breakPlanFrom(technique: Technique?, study: String, rest: String): BreakPlan? {
    if (technique?.breakPlan == null) return null
    // Checked here because BreakPlan throws outside its bounds.
    val studyMinutes = study.toIntOrNull()?.takeIf { it in PHASE_BOUNDS } ?: return null
    val breakMinutes = rest.toIntOrNull()?.takeIf { it in PHASE_BOUNDS } ?: return null
    return BreakPlan(studyMinutes, breakMinutes)
}

/**
 * "No technique" or one of the quiz's techniques; an unknown id shows as none. Choosing a technique
 * with breaks fills the two minute fields with its own plan.
 */
@Composable
fun TechniqueField(
    technique: String?,
    study: String,
    rest: String,
    enabled: Boolean,
    onTechnique: (String?) -> Unit,
    onStudy: (String) -> Unit,
    onRest: (String) -> Unit,
) {
    val context = LocalContext.current
    val quiz = remember { loadQuiz(context) }
    val language = stringResource(R.string.quiz_content_language)
    val chosen = quiz.technique(technique)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle(R.string.technique_title)
        RadioCard {
            RadioOption(stringResource(R.string.technique_none), chosen == null, enabled) { onTechnique(null) }
            for (option in quiz.techniques) {
                RadioOption(option.name.pick(language), option == chosen, enabled) {
                    // Tapping the chosen one again must not undo typed minutes.
                    if (option != chosen) {
                        onTechnique(option.id)
                        option.breakPlan?.let {
                            onStudy(it.studyMinutes.toString())
                            onRest(it.breakMinutes.toString())
                        }
                    }
                }
            }
        }
        if (chosen?.breakPlan != null) {
            val invalid = breakPlanFrom(chosen, study, rest) == null
            PhaseMinutes(R.string.technique_study_minutes, study, invalid, enabled, ImeAction.Next, onStudy)
            PhaseMinutes(R.string.technique_break_minutes, rest, invalid, enabled, ImeAction.Done, onRest)
            Muted(R.string.technique_break_note)
        }
    }
}

@Composable
private fun PhaseMinutes(
    label: Int,
    value: String,
    invalid: Boolean,
    enabled: Boolean,
    imeAction: ImeAction,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value,
        { onChange(it.filter(Char::isDigit).take(4)) },
        Modifier.fillMaxWidth(),
        enabled = enabled,
        label = { Text(stringResource(label)) },
        supportingText = {
            Text(stringResource(R.string.start_now_minutes_range, PHASE_BOUNDS.first, PHASE_BOUNDS.last))
        },
        isError = invalid,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = imeAction),
    )
}
