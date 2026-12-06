package br.com.falabrasil

import android.Manifest
import android.content.pm.PackageManager
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import br.com.falabrasil.audio.Recognizer
import br.com.falabrasil.audio.SpeechMatch
import br.com.falabrasil.audio.Speaker
import br.com.falabrasil.data.Block
import br.com.falabrasil.data.Content
import br.com.falabrasil.data.Progress
import br.com.falabrasil.data.Strings
import kotlin.math.ceil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonScreen(
    modifier: Modifier = Modifier,
    stageId: Int,
    lessonId: String,
    progress: Progress,
    speaker: Speaker,
    onBack: () -> Unit,
) {
    val lesson = Content.stageById(stageId)?.lessons?.firstOrNull { it.id == lessonId }
    val context = LocalContext.current
    val speechAvailable = remember { SpeechRecognizer.isRecognitionAvailable(context) }
    var resultsVersion by remember { mutableStateOf(0) }
    var attempt by remember { mutableStateOf(0) }
    var completed by remember(lessonId) { mutableStateOf(progress.isComplete(lessonId)) }

    Column(modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    lesson?.title ?: Strings.s("lesson.fallback"),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Bold,
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = Strings.s("common.back")) }
            },
        )
        if (lesson == null) {
            Text(Strings.s("lesson.unavailable"), Modifier.padding(16.dp))
            return@Column
        }
        // Which answers count toward the lesson: the quiz and the four drills.
        // Speaking is only scored when this device can actually recognise speech;
        // otherwise its items are left out of the total rather than faked.
        val expectedKeys = buildList {
            lesson.blocks.forEachIndexed { blockIndex, block ->
                when (block.type) {
                    "quiz" -> block.questions.indices.forEach { add("$blockIndex|$it") }
                    "fill", "translate" -> block.items.indices.forEach { add("$blockIndex|$it") }
                    "speak" -> if (speechAvailable) block.items.indices.forEach { add("$blockIndex|$it") }
                }
            }
        }
        val results = remember(lesson.id, resultsVersion) { progress.lessonResults(lesson.id) }
        val expected = expectedKeys.size
        val answered = expectedKeys.count { results.containsKey(it) }
        val correct = expectedKeys.count { results[it] == true }
        val needed = ceil(expected * 0.8).toInt()
        val passed = expected > 0 && answered == expected && correct >= needed
        val hasSpeak = lesson.blocks.any { it.type == "speak" }

        LaunchedEffect(passed) {
            if (passed && !completed) {
                progress.markComplete(lesson.id)
                completed = true
            }
        }

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (lesson.objectives.isNotEmpty()) {
                item {
                    Card {
                        Column(Modifier.padding(14.dp)) {
                            Text(Strings.s("lesson.objectives"), fontWeight = FontWeight.Bold)
                            lesson.objectives.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                }
            }
            items(lesson.blocks.size) { index ->
                val block = lesson.blocks[index]
                // `attempt` remounts the drills so "Try again" starts clean.
                key(attempt) {
                    BlockCard(block, index, speaker, progress, lesson.id) { blockIndex, itemIndex, ok ->
                        progress.recordResult(lesson.id, blockIndex, itemIndex, ok)
                        resultsVersion += 1
                    }
                }
            }
            item {
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (expected > 0 && (answered > 0 || !completed)) {
                        Text(
                            Strings.s("lesson.score") + " " +
                                Strings.s("lesson.scoreOf", "c" to correct, "t" to expected),
                            fontWeight = FontWeight.Bold,
                        )
                        LinearProgressIndicator(
                            progress = { if (expected == 0) 0f else correct.toFloat() / expected.toFloat() },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (passed || completed) {
                            Text(Strings.s("lesson.passed"), fontWeight = FontWeight.Bold)
                        } else if (answered < expected) {
                            Text(
                                Strings.s("lesson.answerAll"),
                                style = MaterialTheme.typography.labelSmall,
                            )
                            Text(
                                Strings.s("lesson.passMark", "n" to needed, "t" to expected),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        } else {
                            Text(
                                Strings.s("lesson.notPassed", "n" to needed, "t" to expected),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                        if (hasSpeak && !speechAvailable) {
                            Text(
                                Strings.s("lesson.speakUnscored"),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (expected == 0 && !completed) {
                                progress.markComplete(lesson.id)
                                completed = true
                            }
                            onBack()
                        },
                        enabled = completed || passed || expected == 0,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            if (expected == 0) Strings.s("lesson.markComplete")
                            else Strings.s("lesson.passedBack")
                        )
                    }

                    if (expected > 0 && !passed) {
                        OutlinedButton(
                            onClick = {
                                progress.clearLessonResults(lesson.id)
                                attempt += 1
                                resultsVersion += 1
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(Strings.s("lesson.tryAgain"))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BlockCard(
    block: Block,
    blockIndex: Int,
    speaker: Speaker,
    progress: Progress,
    lessonId: String,
    onResult: (Int, Int, Boolean) -> Unit,
) {
    when (block.type) {
        "note" -> SectionCard(block.title) {
            Text(block.text, style = MaterialTheme.typography.bodyMedium)
            if (block.text.isNotBlank()) TextButton(onClick = { speaker.speak(block.text) }) { Text(Strings.s("common.listen")) }
        }

        "phrases" -> SectionCard(block.title.ifBlank { Strings.s("section.phrases") }) {
            block.items.forEach { item ->
                PhraseRow(item.pt, item.en, item.note, speaker)
            }
        }

        "vocab" -> SectionCard(block.title.ifBlank { Strings.s("section.vocab") }) {
            block.items.forEach { item ->
                Column(Modifier.padding(vertical = 6.dp)) {
                    Row {
                        Text(item.pt, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        TextButton(onClick = { speaker.speak(item.pt) }) { Text(Strings.s("common.listen")) }
                    }
                    Text(
                        buildString {
                            append(item.en)
                            if (item.pos.isNotBlank()) append(" · ${item.pos}")
                            if (item.gender.isNotBlank()) append(" (${item.gender})")
                        },
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (item.example.isNotBlank()) {
                        Text(item.example, style = MaterialTheme.typography.bodySmall)
                        Text(item.exampleEn, style = MaterialTheme.typography.labelSmall)
                    }
                    if (item.note.isNotBlank()) {
                        Text(item.note, style = MaterialTheme.typography.labelSmall)
                    }
                }
                HorizontalDivider()
            }
        }

        "grammar" -> SectionCard(block.title) {
            Text(block.explain, style = MaterialTheme.typography.bodyMedium)
            block.table?.let { table ->
                Spacer(Modifier.height(8.dp))
                Text(table.head.joinToString("  |  "), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                table.rows.forEach { row ->
                    Text(row.joinToString("  |  "), style = MaterialTheme.typography.bodySmall)
                }
            }
            block.items.forEach { PhraseRow(it.pt, it.en, it.note, speaker) }
            if (block.text.isNotBlank()) Text(block.text, style = MaterialTheme.typography.bodySmall)
        }

        "sounds" -> SectionCard(block.title ?: Strings.s("nav.sounds")) {
            if (block.note.isNotBlank()) Text(block.note, style = MaterialTheme.typography.bodySmall)
            block.items.forEach { item ->
                Column(Modifier.padding(vertical = 6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                listOf(item.word.ifBlank { item.pt }, item.label).filter { it.isNotBlank() }.joinToString(" — "),
                                fontWeight = FontWeight.Bold,
                            )
                            if (item.ipa.isNotBlank()) Text("/${item.ipa}/", style = MaterialTheme.typography.labelSmall)
                            if (item.tip.isNotBlank()) Text(item.tip, style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = { speaker.speak(item.word.ifBlank { item.pt }) }) { Text(Strings.s("common.listen")) }
                        TextButton(onClick = { speaker.speak(item.word.ifBlank { item.pt }, slow = true) }) { Text(Strings.s("common.slow")) }
                    }
                    HorizontalDivider()
                }
            }
        }

        "minimalPairs" -> SectionCard(block.title ?: Strings.s("lab.minimalPairs")) {
            block.pairs.forEach { pair ->
                Column(Modifier.padding(vertical = 4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { speaker.speak(pair.a) }) { Text(pair.a) }
                        OutlinedButton(onClick = { speaker.speak(pair.b) }) { Text(pair.b) }
                    }
                    if (pair.hint.isNotBlank()) Text(pair.hint, style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        "listen" -> ListenBlock(block, speaker)

        "speak" -> SpeakBlock(block, blockIndex, speaker, onResult)

        "read" -> SectionCard(block.title) {
            Text(block.pt, style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = { speaker.speak(block.pt) }) { Text(Strings.s("lesson.listenToText")) }
            HorizontalDivider(Modifier.padding(vertical = 6.dp))
            Text(block.en, style = MaterialTheme.typography.bodySmall)
            if (block.glossary.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(Strings.s("lesson.glossary"), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                block.glossary.forEach { Text("${it.pt} — ${it.en}", style = MaterialTheme.typography.bodySmall) }
            }
            block.reading.forEach { q ->
                Spacer(Modifier.height(6.dp))
                Text(q.q, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                Text(q.a, style = MaterialTheme.typography.labelSmall)
            }
        }

        "write" -> WriteBlock(block, progress, lessonId)

        "quiz" -> QuizBlock(block, blockIndex, onResult)

        "fill" -> FillBlock(block, blockIndex, onResult)

        "translate" -> TranslateBlock(block, blockIndex, onResult)

        "checkpoint" -> SectionCard(block.title ?: Strings.s("lesson.checkpoint")) {
            block.checklist.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
        }

        else -> SectionCard(block.title) {
            Text(block.text.ifBlank { block.explain }, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun SectionCard(title: String?, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.padding(14.dp)) {
            if (!title.isNullOrBlank()) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
            }
            content()
        }
    }
}

@Composable
private fun PhraseRow(pt: String, en: String, note: String, speaker: Speaker) {
    Column(Modifier.padding(vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(pt, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(onClick = { speaker.speak(pt) }) { Text(Strings.s("common.listen")) }
            TextButton(onClick = { speaker.speak(pt, slow = true) }) { Text(Strings.s("common.slow")) }
        }
        Text(en, style = MaterialTheme.typography.bodySmall)
        if (note.isNotBlank()) Text(note, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun ListenBlock(block: Block, speaker: Speaker) {
    var revealed by remember { mutableStateOf(false) }
    SectionCard(block.title ?: Strings.s("type.listening")) {
        block.items.forEach { item ->
            Column(Modifier.padding(vertical = 6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { speaker.speak(item.pt) }) { Text(Strings.s("common.listen")) }
                    TextButton(onClick = { speaker.speak(item.pt, slow = true) }) { Text(Strings.s("common.slow")) }
                }
                if (revealed) {
                    Text(item.pt, fontWeight = FontWeight.Bold)
                    Text(item.en, style = MaterialTheme.typography.bodySmall)
                } else {
                    Text(Strings.s("lesson.transcriptHidden"), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        OutlinedButton(onClick = { revealed = !revealed }) {
            Text(if (revealed) Strings.s("lesson.hideTranscript") else Strings.s("lesson.showTranscript"))
        }
    }
}

@Composable
private fun WriteBlock(block: Block, progress: Progress, lessonId: String) {
    var text by remember { mutableStateOf(progress.draft(lessonId)) }
    SectionCard(block.title.ifBlank { Strings.s("lesson.writeTitle") }) {
        Text(block.prompt, style = MaterialTheme.typography.bodyMedium)
        if (block.hint.isNotBlank()) Text(block.hint, style = MaterialTheme.typography.labelSmall)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = text,
            onValueChange = {
                text = it
                progress.saveDraft(lessonId, it)
            },
            modifier = Modifier.fillMaxWidth(),
            minLines = 4,
        )
        Text(Strings.s("lesson.wordsCount", "n" to wordCount(text)), style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun QuizBlock(
    block: Block,
    blockIndex: Int,
    onResult: (Int, Int, Boolean) -> Unit,
) {
    val answers = remember(block) { mutableStateMapOf<Int, Int>() }
    SectionCard(block.title ?: Strings.s("lesson.quiz")) {
        block.questions.forEachIndexed { index, question ->
            Text("${index + 1}. ${question.q}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(4.dp))
            question.choices.forEachIndexed { choiceIndex, choice ->
                val chosen = answers[index]
                val isAnswer = choiceIndex == question.answer
                val prefix = when {
                    chosen == null -> "○"
                    isAnswer -> "✓"
                    chosen == choiceIndex -> "✗"
                    else -> "○"
                }
                OutlinedButton(
                    onClick = {
                        if (chosen == null) {
                            answers[index] = choiceIndex
                            onResult(blockIndex, index, choiceIndex == question.answer)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                ) {
                    Text("$prefix $choice", style = MaterialTheme.typography.bodySmall)
                }
            }
            if (answers[index] != null && question.why.isNotBlank()) {
                Text(
                    "${Strings.s("lesson.whyLabel")}: ${question.why}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun SpeakBlock(
    block: Block,
    blockIndex: Int,
    speaker: Speaker,
    onResult: (Int, Int, Boolean) -> Unit,
) {
    SectionCard(block.title.ifBlank { Strings.s("lesson.speakTitle") }) {
        block.items.forEachIndexed { index, item ->
            Column(Modifier.padding(vertical = 8.dp)) {
                Text(item.pt, fontWeight = FontWeight.Bold)
                if (item.en.isNotBlank()) Text(item.en, style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { speaker.speak(item.pt) }) { Text(Strings.s("common.listen")) }
                    TextButton(onClick = { speaker.speak(item.pt, slow = true) }) { Text(Strings.s("common.slow")) }
                }
                PracticeButton(target = item.pt) { ok -> onResult(blockIndex, index, ok) }
            }
        }
        Text(
            Strings.s("lesson.recognitionNote"),
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

@Composable
private fun PracticeButton(target: String, onResult: (Boolean) -> Unit) {
    val context = LocalContext.current
    val recognizer = remember { Recognizer(context) }
    DisposableEffect(recognizer) { onDispose { recognizer.destroy() } }
    var denied by remember { mutableStateOf<String?>(null) }

    if (!recognizer.available()) {
        Text(
            Strings.s("lesson.noSpeechDevice"),
            style = MaterialTheme.typography.labelSmall,
        )
        return
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) recognizer.start() else denied = Strings.s("lesson.micDenied")
    }

    OutlinedButton(onClick = {
        denied = null
        val allowed = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (allowed) recognizer.start() else permission.launch(Manifest.permission.RECORD_AUDIO)
    }) {
        Text(if (recognizer.listening) Strings.s("lesson.listening") else Strings.s("lesson.practice"))
    }

    val heard = recognizer.transcript
    LaunchedEffect(heard) {
        if (heard.isNotBlank()) {
            val matches = SpeechMatch.compare(target, heard)
            val ok = matches.isNotEmpty() &&
                SpeechMatch.matched(matches).toFloat() / matches.size >= 0.6f
            onResult(ok)
        }
    }
    if (heard.isNotBlank()) {
        val matches = SpeechMatch.compare(target, heard)
        val okColor = Color(0xFF3DD68C)
        val missColor = MaterialTheme.colorScheme.error
        Text(
            buildAnnotatedString {
                matches.forEachIndexed { index, match ->
                    if (index > 0) append(" ")
                    withStyle(SpanStyle(color = if (match.ok) okColor else missColor)) {
                        append(match.word)
                    }
                }
            },
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            Strings.s("lesson.recognised", "matched" to SpeechMatch.matched(matches), "total" to matches.size) +
                " · " + Strings.s("lesson.heard", "text" to heard),
            style = MaterialTheme.typography.labelSmall,
        )
        Text(
            if (matches.all { it.ok }) Strings.s("lesson.speakAllHeard")
            else Strings.s("lesson.speakMissing"),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    recognizer.error?.let { Text(it, style = MaterialTheme.typography.labelSmall) }
    denied?.let { Text(it, style = MaterialTheme.typography.labelSmall) }
}

@Composable
private fun FillBlock(
    block: Block,
    blockIndex: Int,
    onResult: (Int, Int, Boolean) -> Unit,
) {
    val values = remember { mutableStateMapOf<Int, String>() }
    val checked = remember { mutableStateMapOf<Int, Boolean>() }
    SectionCard(block.title.ifBlank { Strings.s("lesson.fillTitle") }) {
        block.items.forEachIndexed { index, item ->
            val value = values[index].orEmpty()
            val isChecked = checked[index] == true
            val accepted = (listOf(item.answer) + item.answers).filter { it.isNotBlank() }
            val correct = isChecked && accepted.any { SpeechMatch.sameText(it, value) }
            val (before, after) = splitBlank(item.pt)

            Column(Modifier.padding(vertical = 8.dp)) {
                Text(before, fontWeight = FontWeight.Bold)
                if (item.choices.isNotEmpty()) {
                    Column(Modifier.padding(top = 4.dp)) {
                        item.choices.forEach { choice ->
                            OutlinedButton(
                                onClick = { values[index] = choice },
                                enabled = !isChecked,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            ) { Text(choice, style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = value,
                        onValueChange = { values[index] = it },
                        singleLine = true,
                        enabled = !isChecked,
                        placeholder = { Text("___") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (after.isNotBlank()) Text(after, fontWeight = FontWeight.Bold)
                if (item.en.isNotBlank()) Text(item.en, style = MaterialTheme.typography.labelSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = {
                            checked[index] = true
                            onResult(blockIndex, index, accepted.any { SpeechMatch.sameText(it, value) })
                        },
                        enabled = !isChecked && value.isNotBlank(),
                    ) {
                        Text(Strings.s("common.check"))
                    }
                    if (isChecked) {
                        Text(
                            if (correct) Strings.s("lesson.correctShort")
                            else Strings.s("lesson.answerIs", "answer" to item.answer),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (correct) Color(0xFF3DD68C) else MaterialTheme.colorScheme.error,
                        )
                    }
                }
                if (isChecked && item.why.isNotBlank()) {
                    Text(
                        "${Strings.s("lesson.whyLabel")}: ${item.why}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (item.note.isNotBlank()) Text(item.note, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun TranslateBlock(
    block: Block,
    blockIndex: Int,
    onResult: (Int, Int, Boolean) -> Unit,
) {
    val drafts = remember { mutableStateMapOf<Int, String>() }
    val checked = remember { mutableStateMapOf<Int, Boolean>() }
    // Revealing the answer fills the box with the right text, so it must not
    // then read as a correct attempt.
    val revealed = remember { mutableStateMapOf<Int, Boolean>() }
    SectionCard(block.title.ifBlank { Strings.s("lesson.translateTitle") }) {
        block.items.forEachIndexed { index, item ->
            val toPortuguese = item.direction == "en-pt"
            val prompt = if (toPortuguese) item.en else item.pt
            val expected = if (toPortuguese) item.pt else item.en
            val isChecked = checked[index] == true
            val draft = drafts[index].orEmpty()

            Column(Modifier.padding(vertical = 8.dp)) {
                Text(
                    if (toPortuguese) Strings.s("lesson.translateToPt") else Strings.s("lesson.translateToEn"),
                    style = MaterialTheme.typography.labelSmall,
                )
                Text(prompt, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = draft,
                    onValueChange = { drafts[index] = it },
                    minLines = 2,
                    enabled = !isChecked,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            checked[index] = true
                            val matches = SpeechMatch.compare(expected, draft)
                            val ok = matches.isNotEmpty() &&
                                SpeechMatch.matched(matches).toFloat() / matches.size >= 0.6f
                            onResult(blockIndex, index, ok)
                        },
                        enabled = !isChecked && draft.isNotBlank(),
                    ) {
                        Text(Strings.s("common.check"))
                    }
                    TextButton(onClick = {
                        drafts[index] = expected
                        checked[index] = true
                        revealed[index] = true
                        // Revealing the answer is not an answer: it scores nothing.
                        onResult(blockIndex, index, false)
                    }) { Text(Strings.s("lesson.showAnswerBtn")) }
                }
                if (isChecked) {
                    val matches = SpeechMatch.compare(expected, draft)
                    val ok = revealed[index] != true && matches.isNotEmpty() &&
                        SpeechMatch.matched(matches).toFloat() / matches.size >= 0.6f
                    Text(
                        if (ok) Strings.s("lesson.correctShort") else Strings.s("lesson.notQuite"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (ok) Color(0xFF3DD68C) else MaterialTheme.colorScheme.error,
                    )
                    val okColor = Color(0xFF3DD68C)
                    val missColor = MaterialTheme.colorScheme.error
                    Text(
                        buildAnnotatedString {
                            matches.forEachIndexed { position, match ->
                                if (position > 0) append(" ")
                                withStyle(SpanStyle(color = if (match.ok) okColor else missColor)) {
                                    append(match.word)
                                }
                            }
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        Strings.s(
                            "lesson.wordsExpected",
                            "matched" to SpeechMatch.matched(matches),
                            "total" to matches.size,
                            "answer" to expected,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                    )
                    if (item.why.isNotBlank()) {
                        Text(
                            "${Strings.s("lesson.whyLabel")}: ${item.why}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

private fun splitBlank(text: String): Pair<String, String> {
    val index = text.indexOf("___")
    if (index < 0) return text to ""
    return text.substring(0, index).trimEnd() to text.substring(index + 3).trimStart()
}

private val WHITESPACE = Regex("\\s+")

private fun wordCount(text: String): Int =
    if (text.isBlank()) 0 else text.trim().split(WHITESPACE).size
