package cz.pronounce

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** The three steps of a vocabulary drill, with feedback on each. */
@Composable
fun VocabPanel(
    word: Word,
    drill: VocabDrill,
    speech: Speech,
    onTypedMeaning: (String) -> Unit,
    onSkip: () -> Unit,
    onAgain: () -> Unit,
) {
    val info = word.vocab ?: return
    Column(Modifier.fillMaxWidth().padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {

        // 1. Say it
        Step(
            number = 1,
            title = "Say it",
            state = when {
                drill.step == VocabStep.SAY -> StepState.CURRENT
                (drill.pron?.score ?: 0) >= VocabDrill.PASS -> StepState.DONE
                else -> StepState.SKIPPED
            },
            detail = drill.pron?.takeIf { drill.step != VocabStep.SAY }?.let { "Pronunciation ${it.score}" },
        )
        if (drill.step == VocabStep.SAY) {
            drill.pron?.let {
                ResultPanel(it, word, speech)
                Hint("Get ${VocabDrill.PASS}+ to move on, or skip.")
            } ?: Hint("Tap the mic and say “${word.cz}”.")
        }

        // 2. Meaning
        Step(
            number = 2,
            title = "Give the meaning in English",
            state = when {
                drill.step == VocabStep.MEANING -> StepState.CURRENT
                drill.meaning?.correct == true -> StepState.DONE
                drill.meaningShown -> StepState.SKIPPED
                else -> StepState.LATER
            },
            detail = when {
                drill.meaning?.correct == true -> "“${drill.meaning.heard}”, correct"
                drill.meaningRevealed -> "It means: ${info.meanings.joinToString(", ")}"
                else -> null
            },
        )
        if (drill.step == VocabStep.MEANING) {
            val m = drill.meaning
            when {
                m == null -> Hint("Type it below, or tap the mic and say it.")
                m.heard == null -> Feedback("Didn't catch that. Try again, in English.")
                else -> Feedback("${if (m.typed) "You wrote" else "Heard"} “${m.heard}”. That's not it. Try again, or skip to see the answer.")
            }
            MeaningInput(word.key, onTypedMeaning)
        }

        // 3. Sentence
        Step(
            number = 3,
            title = "Use it in a Czech sentence",
            state = when {
                drill.step == VocabStep.SENTENCE -> StepState.CURRENT
                drill.sentence?.passed == true -> StepState.DONE
                drill.step == VocabStep.DONE -> StepState.SKIPPED
                else -> StepState.LATER
            },
            detail = drill.sentence?.takeIf { it.passed }?.let { "“${it.heard}”" },
        )
        if (drill.step == VocabStep.SENTENCE) {
            val r = drill.sentence
            val someForms = info.forms.filter { it != word.cz }.take(2)
            val formsHint = if (someForms.isEmpty()) "" else " (or a form like ${someForms.joinToString(", ")})"
            when {
                r == null -> Hint("Make up any short sentence with “${word.cz}”$formsHint.")
                r.heard == null -> Feedback("Didn't catch a sentence. Try again.")
                !r.usedWord -> Feedback("Heard “${r.heard}”, but not “${word.cz}”$formsHint in it.")
                !r.longEnough -> Feedback("You used “${r.formUsed}”. Now make it a full sentence, three words or more.")
            }
        }

        // Example sentence: shown once you've tried, as a model to copy.
        if (drill.step == VocabStep.DONE || drill.sentence != null) {
            Example(info, speech)
        }

        if (drill.step == VocabStep.DONE) {
            val color = scoreColor(drill.score)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Word score ${drill.score}", color = color, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onAgain) { Text("Practise again") }
            }
        } else {
            TextButton(onClick = onSkip, modifier = Modifier.align(Alignment.End)) {
                Text(if (drill.step == VocabStep.MEANING) "Skip and show meaning" else "Skip this step")
            }
        }
    }
}

private enum class StepState { LATER, CURRENT, DONE, SKIPPED }

@Composable
private fun Step(number: Int, title: String, state: StepState, detail: String?) {
    val (bg, fg, mark) = when (state) {
        StepState.DONE -> Triple(ScoreGreen, Color.White, "✓")
        StepState.SKIPPED -> Triple(MaterialTheme.colorScheme.outline, Color.White, "–")
        StepState.CURRENT -> Triple(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary, "$number")
        StepState.LATER -> Triple(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, "$number")
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(28.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
            Text(mark, color = fg, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (state == StepState.CURRENT) FontWeight.Bold else FontWeight.Medium,
                color = if (state == StepState.LATER) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )
            detail?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Lets you type the meaning instead of saying it. */
@Composable
private fun MeaningInput(key: String, onSubmit: (String) -> Unit) {
    var text by remember(key) { mutableStateOf("") }
    Row(Modifier.padding(start = 40.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            placeholder = { Text("Meaning in English") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { onSubmit(text) }),
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Button(onClick = { onSubmit(text) }, enabled = text.isNotBlank()) { Text("Check") }
    }
}

@Composable
private fun Hint(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 40.dp),
    )
}

@Composable
private fun Feedback(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = ScoreAmber,
        modifier = Modifier.padding(start = 40.dp),
    )
}

@Composable
private fun Example(info: VocabInfo, speech: Speech) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text("Example", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                info.example,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { speech.say(info.example) }, enabled = speech.ttsReady) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, "Hear the example")
            }
        }
        Text(info.exampleEn, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic, textAlign = TextAlign.Start)
        Spacer(Modifier.height(2.dp))
    }
}
