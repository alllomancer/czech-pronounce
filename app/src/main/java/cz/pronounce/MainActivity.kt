package cz.pronounce

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { AppTheme { App() } }
    }
}

private enum class Tab { PRACTICE, DAILY, PROGRESS }

@Composable
fun App() {
    val context = LocalContext.current
    val speech = remember { Speech(context) }
    val recorder = remember { Recorder(context) }
    val progress = remember { Progress(context) }
    val daily = remember { DailyLog(context) }
    DisposableEffect(Unit) {
        onDispose {
            speech.release()
            recorder.release()
        }
    }

    var tab by remember { mutableStateOf(Tab.PRACTICE) }
    var level by remember { mutableStateOf(Level.WORD) }
    var focus by remember { mutableStateOf<Focus?>(null) }
    var topic by remember { mutableStateOf<String?>(null) }
    var word by remember { mutableStateOf(progress.pick(WORDS.filter { it.level == Level.WORD }, null)) }
    var result by remember { mutableStateOf<Assessment?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    fun pool() = WORDS.filter {
        it.level == level && (focus == null || it.focus == focus) && (topic == null || it.topic == topic)
    }

    fun show(w: Word) {
        speech.stopSpeaking()
        recorder.clear()
        word = w
        result = null
        error = null
    }

    fun nextWord() = show(progress.pick(pool(), word))

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = tab == Tab.PRACTICE,
                    onClick = { tab = Tab.PRACTICE },
                    icon = { Icon(Icons.Filled.RecordVoiceOver, null) },
                    label = { Text("Practice") },
                )
                NavigationBarItem(
                    selected = tab == Tab.DAILY,
                    onClick = { tab = Tab.DAILY },
                    icon = { Icon(Icons.Filled.CalendarMonth, null) },
                    label = { Text("Daily") },
                )
                NavigationBarItem(
                    selected = tab == Tab.PROGRESS,
                    onClick = { tab = Tab.PROGRESS },
                    icon = { Icon(Icons.Filled.BarChart, null) },
                    label = { Text("Progress") },
                )
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (tab) {
                Tab.PRACTICE -> PracticeScreen(
                    speech = speech,
                    recorder = recorder,
                    progress = progress,
                    level = level,
                    focus = focus,
                    topic = topic,
                    word = word,
                    result = result,
                    error = error,
                    onLevel = { l ->
                        level = l
                        if (topic != null && WORDS.none { it.level == l && it.topic == topic }) topic = null
                        if (focus != null && pool().isEmpty()) focus = null
                        nextWord()
                    },
                    onFocus = { f -> focus = f; nextWord() },
                    onTopic = { t ->
                        topic = t
                        if (pool().isEmpty()) focus = null
                        nextWord()
                    },
                    onNext = ::nextWord,
                    onResult = { a ->
                        result = a
                        // Nothing recognised is usually silence or a mis-tap, not a real attempt.
                        if (a.heard != null && word.level != Level.VOCAB) {
                            progress.record(word, a.score)
                            daily.record()
                        }
                    },
                    onRecord = { score ->
                        progress.record(word, score)
                        daily.record()
                    },
                    onError = { error = it; if (it != null) result = null },
                )
                Tab.DAILY -> DailyScreen(daily)
                Tab.PROGRESS -> ProgressScreen(
                    progress = progress,
                    onPractise = { w ->
                        level = w.level
                        focus = null
                        topic = null
                        show(w)
                        tab = Tab.PRACTICE
                    },
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Practice

@Composable
private fun PracticeScreen(
    speech: Speech,
    recorder: Recorder,
    progress: Progress,
    level: Level,
    focus: Focus?,
    topic: String?,
    word: Word,
    result: Assessment?,
    error: String?,
    onLevel: (Level) -> Unit,
    onFocus: (Focus?) -> Unit,
    onTopic: (String?) -> Unit,
    onNext: () -> Unit,
    onResult: (Assessment) -> Unit,
    onRecord: (Int) -> Unit,
    onError: (String?) -> Unit,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var hasMic by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }
    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasMic = granted
        if (granted) pending?.invoke() else onError("Microphone permission is needed to hear you.")
        pending = null
    }
    fun withMic(action: () -> Unit) {
        if (hasMic) action() else { pending = action; micPermission.launch(Manifest.permission.RECORD_AUDIO) }
    }

    // Vocabulary drill: say it → say what it means → use it in a sentence.
    var drill by remember(word.key) { mutableStateOf(VocabDrill()) }
    fun feel(ok: Boolean) =
        haptics.performHapticFeedback(if (ok) HapticFeedbackType.Confirm else HapticFeedbackType.Reject)
    fun finishDrill(d: VocabDrill) {
        drill = d.copy(step = VocabStep.DONE)
        onRecord(drill.score)
    }

    fun startListening() = withMic {
        onError(null)
        recorder.clear()
        val vocab = word.vocab
        if (vocab != null && drill.step == VocabStep.DONE) drill = VocabDrill()
        when {
            vocab != null && drill.step == VocabStep.MEANING -> speech.listen(
                language = "en-US",
                onResult = { hyps, _ ->
                    val m = VocabCheck.meaning(hyps, vocab.meanings)
                    feel(m.correct)
                    drill = drill.copy(meaning = m, step = if (m.correct) VocabStep.SENTENCE else VocabStep.MEANING)
                },
                onFail = { onError(it) },
            )
            vocab != null && drill.step == VocabStep.SENTENCE -> speech.listen(
                onResult = { hyps, _ ->
                    val r = VocabCheck.sentence(hyps, word)
                    feel(r.passed)
                    val d = drill.copy(sentence = r)
                    if (r.passed) finishDrill(d) else drill = d
                },
                onFail = { onError(it) },
            )
            else -> speech.listen(
                onResult = { hyps, conf ->
                    val a = Scoring.assess(word.cz, hyps, conf, word.contrast)
                    feel(a.score >= 60)
                    onResult(a)
                    if (vocab != null) {
                        drill = drill.copy(pron = a, step = if (a.score >= VocabDrill.PASS) VocabStep.MEANING else VocabStep.SAY)
                    }
                },
                onFail = { onError(it) },
            )
        }
    }

    fun checkTypedMeaning(text: String) {
        val vocab = word.vocab ?: return
        if (text.isBlank()) return
        onError(null)
        val m = VocabCheck.meaning(listOf(text), vocab.meanings).copy(typed = true)
        feel(m.correct)
        drill = drill.copy(meaning = m, step = if (m.correct) VocabStep.SENTENCE else VocabStep.MEANING)
    }

    fun skipStep() {
        onError(null)
        drill = when (drill.step) {
            VocabStep.SAY -> drill.copy(step = VocabStep.MEANING)
            VocabStep.MEANING -> drill.copy(meaningRevealed = true, step = VocabStep.SENTENCE)
            VocabStep.SENTENCE -> { finishDrill(drill); drill }
            VocabStep.DONE -> drill
        }
    }

    // Compare: record yourself, then hear the native version and yours back to back.
    var phase by remember(word.key) { mutableStateOf(ComparePhase.IDLE) }

    fun playNative(then: () -> Unit = { phase = ComparePhase.IDLE }) {
        phase = ComparePhase.NATIVE
        speech.say(word.cz) { then() }
    }
    fun playYours() {
        phase = ComparePhase.YOURS
        recorder.play { phase = ComparePhase.IDLE }
    }
    fun playBoth() = playNative { playYours() }

    fun compare() = withMic {
        onError(null)
        speech.stopSpeaking()
        val started = recorder.start(word.maxRecordMs, word.endSilenceMs) { ok, heardVoice ->
            when {
                !ok -> { phase = ComparePhase.IDLE; onError("Recording failed. Try again.") }
                !heardVoice -> {
                    phase = ComparePhase.IDLE
                    onError("Didn't hear you in the recording. Tap Compare, wait for the buzz, then say the word.")
                }
                else -> playBoth()
            }
        }
        if (started) {
            phase = ComparePhase.RECORDING
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        } else {
            onError("Couldn't start the microphone.")
        }
    }

    fun stopCompare() {
        when (phase) {
            ComparePhase.RECORDING -> recorder.stop() // continues to playback via the callback
            ComparePhase.NATIVE, ComparePhase.YOURS -> {
                speech.stopSpeaking()
                recorder.stopPlayback()
                phase = ComparePhase.IDLE
            }
            ComparePhase.IDLE -> {}
        }
    }

    val busy = speech.listening || phase != ComparePhase.IDLE

    Column(Modifier.fillMaxSize()) {
        // Level + sound filter
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Level.entries.forEach { l ->
                FilterChip(selected = level == l, onClick = { if (l != level) onLevel(l) }, label = { Text(l.label) }, enabled = !busy)
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SoundPicker(level, focus, topic, onFocus, enabled = !busy)
            Spacer(Modifier.width(8.dp))
            TopicPicker(level, topic, onTopic, enabled = !busy)
        }

        // The word
        val cardScroll = rememberScrollState()
        // In vocabulary drills, keep the current step and the result in view.
        LaunchedEffect(drill) {
            if (word.vocab != null && drill != VocabDrill()) cardScroll.animateScrollTo(cardScroll.maxValue)
        }
        Card(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            shape = MaterialTheme.shapes.extraLarge,
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(cardScroll)
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                progress.version // refresh when scores change
                progress.get(word)?.let {
                    Text(
                        "best ${it.best} · ${it.attempts} ${if (it.attempts == 1) "try" else "tries"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                WordCard(word, result, speech, hideMeaning = word.vocab != null && !drill.meaningShown)
                if (word.vocab != null) {
                    error?.let {
                        Text(
                            it, color = ScoreRed, textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                        )
                    }
                    VocabPanel(
                        word, drill, speech,
                        onTypedMeaning = ::checkTypedMeaning,
                        onSkip = ::skipStep,
                        onAgain = { drill = VocabDrill() },
                    )
                } else {
                    AnimatedVisibility(
                        visible = result != null || error != null,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically(),
                    ) {
                        Column(Modifier.padding(top = 20.dp)) {
                            error?.let {
                                Text(it, color = ScoreRed, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                            }
                            result?.let { ResultPanel(it, word, speech) }
                        }
                    }
                }
            }
        }

        CompareBar(
            phase = phase,
            level = recorder.level,
            word = word,
            canReplay = recorder.hasRecording,
            ttsReady = speech.ttsReady,
            onNative = { playNative() },
            onYours = ::playYours,
            onBoth = ::playBoth,
        )

        // Controls, in thumb reach
        Row(
            Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LabeledButton(
                label = when (phase) {
                    ComparePhase.RECORDING -> "Done"
                    ComparePhase.NATIVE, ComparePhase.YOURS -> "Stop"
                    ComparePhase.IDLE -> "Compare"
                },
            ) {
                if (phase == ComparePhase.IDLE) {
                    OutlinedIconButton(
                        onClick = ::compare,
                        enabled = !speech.listening,
                        modifier = Modifier.size(56.dp),
                    ) {
                        Icon(Icons.Filled.Compare, "Record yourself and compare")
                    }
                } else {
                    FilledIconButton(
                        onClick = ::stopCompare,
                        modifier = Modifier.size(56.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                    ) {
                        Icon(if (phase == ComparePhase.RECORDING) Icons.Filled.Check else Icons.Filled.Stop, "Stop")
                    }
                }
            }

            MicButton(
                listening = speech.listening,
                level = speech.level,
                label = if (word.vocab == null) "Say it" else when (drill.step) {
                    VocabStep.SAY -> "Say it"
                    VocabStep.MEANING -> "Meaning"
                    VocabStep.SENTENCE -> "Sentence"
                    VocabStep.DONE -> "Again"
                },
                enabled = phase == ComparePhase.IDLE,
                onClick = { if (speech.listening) speech.stopListening() else startListening() },
            )

            LabeledButton(label = "Next") {
                FilledTonalIconButton(onClick = onNext, enabled = !busy, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, "Next")
                }
            }
        }
    }
}

private enum class ComparePhase { IDLE, RECORDING, NATIVE, YOURS }

/** Says what Compare is doing right now, and offers replays afterwards. */
@Composable
private fun CompareBar(
    phase: ComparePhase,
    level: Float,
    word: Word,
    canReplay: Boolean,
    ttsReady: Boolean,
    onNative: () -> Unit,
    onYours: () -> Unit,
    onBoth: () -> Unit,
) {
    val visible = phase != ComparePhase.IDLE || canReplay
    AnimatedVisibility(visible, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 4.dp)
                .clip(MaterialTheme.shapes.large)
                .background(
                    if (phase == ComparePhase.RECORDING) MaterialTheme.colorScheme.tertiaryContainer
                    else MaterialTheme.colorScheme.secondaryContainer
                )
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            when (phase) {
                ComparePhase.RECORDING -> {
                    Text(
                        "Recording. Say “${word.cz}” now",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                    LinearProgressIndicator(
                        progress = { level },
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(6.dp).clip(CircleShape),
                    )
                    Text(
                        "Stops by itself when you finish.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                ComparePhase.NATIVE -> Text(
                    "▶  Native speaker…",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                ComparePhase.YOURS -> Text(
                    "▶  Your recording…",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                ComparePhase.IDLE -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Replay",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onNative, enabled = ttsReady) { Text("Native") }
                    TextButton(onClick = onYours) { Text("Yours") }
                    TextButton(onClick = onBoth) { Text("Both") }
                }
            }
        }
    }
}

@Composable
private fun SoundPicker(level: Level, focus: Focus?, topic: String?, onFocus: (Focus?) -> Unit, enabled: Boolean) {
    var open by remember { mutableStateOf(false) }
    val available = Focus.entries.filter { f ->
        WORDS.any { it.level == level && it.focus == f && (topic == null || it.topic == topic) }
    }
    Box {
        AssistChip(
            onClick = { open = true },
            enabled = enabled,
            label = { Text("Sound: ${focus?.label ?: "all"}") },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, null) },
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text("All sounds") }, onClick = { open = false; onFocus(null) })
            available.forEach { f ->
                DropdownMenuItem(text = { Text(f.label) }, onClick = { open = false; onFocus(f) })
            }
        }
    }
}

/** Situation filter (Weather, Café…), shown only for levels that have topics. */
@Composable
private fun TopicPicker(level: Level, topic: String?, onTopic: (String?) -> Unit, enabled: Boolean) {
    val topics = WORDS.filter { it.level == level }.mapNotNull { it.topic }.distinct()
    if (topics.isEmpty()) return
    var open by remember { mutableStateOf(false) }
    Box {
        AssistChip(
            onClick = { open = true },
            enabled = enabled,
            label = { Text("Topic: ${topic ?: "all"}", maxLines = 1) },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, null) },
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text("All topics") }, onClick = { open = false; onTopic(null) })
            topics.forEach { t ->
                DropdownMenuItem(text = { Text(t) }, onClick = { open = false; onTopic(t) })
            }
        }
    }
}

@Composable
private fun WordCard(word: Word, result: Assessment?, speech: Speech, hideMeaning: Boolean = false) {
    var tipOpen by remember(word.focus) { mutableStateOf(false) }
    val size = when (word.level) {
        Level.WORD, Level.PAIR, Level.VOCAB -> 48.sp
        Level.PHRASE -> 34.sp
        Level.SENTENCE, Level.TWISTER -> 28.sp
    }
    word.topic?.let {
        Text(
            it.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp),
        )
    }
    Text(
        coloredWord(word.cz, result),
        fontSize = size,
        lineHeight = size * 1.2f,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
    )
    Text(
        if (hideMeaning) "meaning hidden" else word.en,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (hideMeaning) 0.5f else 1f),
        textAlign = TextAlign.Center,
    )

    word.contrast?.let { other ->
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.tertiaryContainer)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                buildAnnotatedString {
                    append("not ")
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(other.cz) }
                    append(" · ${other.en}")
                },
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }

    Spacer(Modifier.height(16.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilledTonalIconButton(onClick = { speech.say(word.cz) }, enabled = speech.ttsReady) {
            Icon(Icons.AutoMirrored.Filled.VolumeUp, "Listen")
        }
        FilledTonalIconButton(onClick = { speech.say(word.cz, slow = true) }, enabled = speech.ttsReady) {
            Icon(Icons.Filled.SlowMotionVideo, "Listen slowly")
        }
        word.contrast?.let { other ->
            TextButton(onClick = { speech.sayPair(word.cz, other.cz) }, enabled = speech.ttsReady) {
                Text("Hear both")
            }
        }
    }
    if (speech.ttsChecked && !speech.ttsReady) {
        Text(
            "No Czech voice on this phone. Settings → System → Languages → Text-to-speech → install Čeština.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp),
        )
    }

    Spacer(Modifier.height(12.dp))
    Row(
        Modifier
            .clip(MaterialTheme.shapes.small)
            .clickable { tipOpen = !tipOpen }
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "How to say ${word.focus.label}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Icon(
            if (tipOpen) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
            null,
            tint = MaterialTheme.colorScheme.primary,
        )
    }
    AnimatedVisibility(tipOpen) {
        Text(
            word.focus.tip,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun MicButton(listening: Boolean, level: Float, label: String, enabled: Boolean, onClick: () -> Unit) {
    val ring by animateFloatAsState(if (listening) 1f + level * 0.35f else 1f, label = "ring")
    LabeledButton(if (listening) "Listening…" else label) {
        Box(contentAlignment = Alignment.Center) {
            if (listening) {
                Box(
                    Modifier
                        .size(88.dp)
                        .scale(ring)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                )
            }
            FilledIconButton(
                onClick = onClick,
                enabled = enabled,
                modifier = Modifier.size(84.dp),
                colors = if (listening) IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.tertiary,
                ) else IconButtonDefaults.filledIconButtonColors(),
            ) {
                Icon(
                    if (listening) Icons.Filled.Stop else Icons.Filled.Mic,
                    if (listening) "Stop listening" else "Say it",
                    modifier = Modifier.size(40.dp),
                )
            }
        }
    }
}

@Composable
private fun LabeledButton(label: String, button: @Composable () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // Same height for all three so their labels line up.
        Box(Modifier.size(112.dp), contentAlignment = Alignment.Center) { button() }
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun ResultPanel(a: Assessment, word: Word, speech: Speech) {
    val color = scoreColor(a.score)
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { a.score / 100f },
                    color = color,
                    trackColor = color.copy(alpha = 0.15f),
                    strokeWidth = 6.dp,
                    modifier = Modifier.size(64.dp),
                )
                Text("${a.score}", fontWeight = FontWeight.Bold, fontSize = 20.sp)
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text(
                    when (a.verdict) {
                        Verdict.PERFECT -> "Perfect"
                        Verdict.GOOD -> "Good"
                        Verdict.CLOSE -> "Close"
                        Verdict.MISS -> "Not quite"
                    },
                    color = color,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(a.message, style = MaterialTheme.typography.bodyMedium)
            }
        }

        // What it actually sounded like, when that wasn't the target.
        val heard = a.heard
        if (heard != null && a.verdict != Verdict.PERFECT) {
            Spacer(Modifier.height(16.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(16.dp),
            ) {
                Text(
                    "It sounded like",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        heard,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = color,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(Modifier.width(4.dp))
                    IconButton(onClick = { speech.say(heard) }, enabled = speech.ttsReady) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, "Hear what it sounded like")
                    }
                }
                TextButton(
                    onClick = { speech.sayPair(heard, word.cz) },
                    enabled = speech.ttsReady,
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Text("Hear yours, then the right one")
                }
                if (a.soundNotes.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    a.soundNotes.forEach { note ->
                        Row(Modifier.padding(vertical = 2.dp)) {
                            Text("•  ", style = MaterialTheme.typography.bodyMedium, color = color)
                            Text(note, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                if (a.alternatives.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Could also have been: ${a.alternatives.joinToString(", ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** The target, with letters the recognizer got wrong shown in red. */
private fun coloredWord(word: String, result: Assessment?) = buildAnnotatedString {
    val wrong = Scoring.toDisplayIndices(word, result?.wrongLetters.orEmpty())
    word.forEachIndexed { i, c ->
        if (i in wrong) withStyle(SpanStyle(color = ScoreRed)) { append(c) } else append(c)
    }
}

// ---------------------------------------------------------------- Progress

@Composable
private fun ProgressScreen(progress: Progress, onPractise: (Word) -> Unit) {
    progress.version // refresh when scores change
    val stats = WORDS.associateWith { progress.get(it) }
    val tried = stats.filterValues { it != null }.mapValues { it.value!! }
    var confirmReset by remember { mutableStateOf(false) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Your progress", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceAround) {
                    BigStat("${tried.size}/${WORDS.size}", "practised")
                    BigStat(if (tried.isEmpty()) "–" else "${tried.values.sumOf { it.total } / tried.values.sumOf { it.attempts }}", "avg score")
                    BigStat("${tried.values.sumOf { it.attempts }}", "attempts")
                }
            }
        }
        item {
            Text("By sound", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
        }
        items(Focus.entries) { f ->
            val s = tried.filterKeys { it.focus == f }.values
            val attempts = s.sumOf { it.attempts }
            val avg = if (attempts == 0) null else s.sumOf { it.total } / attempts
            Column {
                Row {
                    Text(f.label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.weight(1f))
                    Text(
                        if (avg == null) "not practised" else "$avg avg · $attempts tries",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                LinearProgressIndicator(
                    progress = { (avg ?: 0) / 100f },
                    color = avg?.let(::scoreColor) ?: MaterialTheme.colorScheme.outline,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp).height(8.dp).clip(CircleShape),
                )
            }
        }

        val weak = tried.entries.filter { it.value.avg < 80 }.sortedBy { it.value.avg }.take(8)
        if (weak.isNotEmpty()) {
            item {
                Text("Needs work", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            }
            items(weak, key = { it.key.key }) { (w, s) ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onPractise(w) }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(w.cz, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                        Text("${w.en} · ${w.level.label.lowercase()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("${s.avg}", color = scoreColor(s.avg), fontWeight = FontWeight.Bold)
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, "Practise", Modifier.padding(start = 8.dp).size(18.dp))
                }
                HorizontalDivider()
            }
        }

        if (tried.isNotEmpty()) {
            item {
                TextButton(onClick = { confirmReset = true }) { Text("Reset progress") }
            }
        } else {
            item {
                Text(
                    "Practise a few words and your scores will show up here. Words you find hard come up more often.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset progress?") },
            text = { Text("This deletes all your saved scores.") },
            confirmButton = { TextButton(onClick = { progress.reset(); confirmReset = false }) { Text("Reset") } },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun BigStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}
