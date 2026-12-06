package br.com.falabrasil

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.Slider
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.falabrasil.audio.Speaker
import br.com.falabrasil.audio.SpeechMatch
import br.com.falabrasil.data.Content
import br.com.falabrasil.data.Mistake
import br.com.falabrasil.data.Lang
import br.com.falabrasil.data.Progress
import br.com.falabrasil.data.Stage
import br.com.falabrasil.data.Strings

@Composable
fun LoadingScreen(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(Strings.s("loading"))
    }
}

@Composable
private fun LevelBadge(level: String) {
    Box(
        Modifier
            .background(MaterialTheme.colorScheme.secondary, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(level, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    progress: Progress,
    speaker: Speaker,
    onOpen: (Screen) -> Unit,
) {
    val done = progress.completedLessons().size
    val totalLessons = Content.index.stages.filter { it.isReady }
        .sumOf { ref -> Content.stageCount(ref.id) }

    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(Content.index.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(Content.index.subtitle, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(
                    Strings.s("home.streak"),
                    Strings.s("home.streakValue", "n" to progress.streak()),
                    Modifier.weight(1f),
                )
                StatCard(Strings.s("home.minutes"), "${progress.minutes()}", Modifier.weight(1f))
                StatCard(Strings.s("home.words"), "${progress.learnedCount()}", Modifier.weight(1f))
            }
        }
        if (speaker.ready && !speaker.hasBrazilian) {
            item {
                Card {
                    Column(Modifier.padding(14.dp)) {
                        Text(Strings.s("home.noVoiceTitle"), fontWeight = FontWeight.Bold)
                        Text(
                            Strings.s("home.noVoiceBody"),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
        item {
            Card {
                Column(Modifier.padding(14.dp)) {
                    Text(Strings.s("home.progress"), fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        Strings.s("home.progressLine", "done" to done, "total" to totalLessons),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Spacer(Modifier.height(6.dp))
                    val fraction = if (totalLessons == 0) 0f else done.toFloat() / totalLessons
                    LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
        item {
            val homework = Content.assignments.firstOrNull { !progress.isAssignmentDone(it.id) }
            if (homework != null) {
                Card(onClick = { onOpen(Screen.AssignmentView(homework.id)) }) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(Strings.s("hw.title"), fontWeight = FontWeight.Bold)
                            Spacer(Modifier.size(8.dp))
                            Text(
                                Strings.s("hw.stage", "n" to homework.stage),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            homework.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(homework.by, style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            Strings.s("hw.start"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
        item {
            Button(onClick = { onOpen(Screen.CourseMap) }, modifier = Modifier.fillMaxWidth()) {
                Text(Strings.s("home.continue"))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { onOpen(Screen.Review) }, modifier = Modifier.weight(1f)) {
                    Text(Strings.s("home.reviewWords"))
                }
                OutlinedButton(onClick = { onOpen(Screen.ProgressView) }, modifier = Modifier.weight(1f)) {
                    Text(Strings.s("progress.title"))
                }
            }
        }
        item {
            Text(Strings.s("home.howTo"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                listOf("home.howTo1", "home.howTo2", "home.howTo3").joinToString(" ") { Strings.s(it) },
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseMapScreen(
    modifier: Modifier = Modifier,
    progress: Progress,
    onOpenStage: (Int) -> Unit,
) {
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(Strings.s("course.title"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(Strings.s("course.subtitle"), style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(6.dp))
        }
        items(Content.index.stages) { stage ->
            Card(onClick = { onOpenStage(stage.id) }) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LevelBadge(stage.level)
                        Spacer(Modifier.size(8.dp))
                        Text(
                            "${stage.id}. ${stage.title}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(stage.blurb, style = MaterialTheme.typography.bodySmall)
                    if (stage.isReady) {
                        val total = Content.stageCount(stage.id)
                        val done = Content.completedInStage(stage.id, progress)
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { if (total == 0) 0f else done.toFloat() / total },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            Strings.s("course.lessonCount", "done" to done, "total" to total),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    } else {
                        Spacer(Modifier.height(6.dp))
                        Text(Strings.s("course.outline"), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StageScreen(
    modifier: Modifier = Modifier,
    stageId: Int,
    progress: Progress,
    onBack: () -> Unit,
    onOpenLesson: (String) -> Unit,
) {
    val ref = Content.index.stages.firstOrNull { it.id == stageId }
    val stage: Stage? = ref?.let { Content.stageById(stageId) }
    val lessons = stage?.lessons ?: emptyList()

    Column(modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(Strings.s("course.stageFallback", "id" to stageId), fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = Strings.s("common.back")) }
            },
        )
        if (stage == null || lessons.isEmpty()) {
            Column(Modifier.padding(16.dp)) {
                Text(stage?.title ?: ref?.title.orEmpty(), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    ref?.goal ?: Strings.s("course.stageMissing"),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    Text(stage.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(stage.goal, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(4.dp))
                }
                items(lessons) { lesson ->
                    val complete = progress.isComplete(lesson.id)
                    Card(onClick = { onOpenLesson(lesson.id) }) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(lesson.title, fontWeight = FontWeight.Bold)
                                Text(
                                    "${Strings.lessonType(lesson.type)} · ${lesson.minutes} " +
                                        Strings.s("common.minutesShort"),
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                            if (complete) Text("✓", style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewScreen(modifier: Modifier = Modifier, progress: Progress, speaker: Speaker) {
    var tab by remember { mutableStateOf(0) }
    var resultsVersion by remember { mutableStateOf(0) }
    val mistakes = remember(resultsVersion) { Content.mistakes(progress.allResults()) }
    // Hoisted so flipping to Mistakes and back keeps the same deck of cards.
    val due = remember { progress.dueCards(20) }

    Column(modifier.fillMaxSize().padding(16.dp)) {
        Text(
            Strings.s("review.title"),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(8.dp))
        TabRow(selectedTabIndex = tab) {
            Tab(
                selected = tab == 0,
                onClick = { tab = 0 },
                text = { Text(Strings.s("review.tabWords")) },
            )
            Tab(
                selected = tab == 1,
                onClick = { tab = 1 },
                text = {
                    Text(
                        if (mistakes.isEmpty()) Strings.s("review.tabMistakes")
                        else Strings.s("review.tabMistakes") + " · " + mistakes.size,
                    )
                },
            )
        }
        Spacer(Modifier.height(12.dp))
        if (tab == 0) {
            WordsReview(due, progress, speaker)
        } else {
            MistakesReview(mistakes, progress, onChanged = { resultsVersion += 1 })
        }
    }
}

/** The vocabulary deck: SM-2 cards, Portuguese in, English revealed. */
@Composable
private fun WordsReview(due: List<String>, progress: Progress, speaker: Speaker) {
    var index by remember { mutableStateOf(0) }
    var revealed by remember { mutableStateOf(false) }
    var correct by remember { mutableStateOf(0) }

    // Seeded homework cards live outside the vocabulary list, so resolve from both.
    val pool = remember { Content.vocabulary + Content.assignmentWords }
    val byKey = remember(pool) { pool.associateBy { it.key } }
    val entries = remember(due) { due.mapNotNull { byKey[it] } }

    // fillMaxWidth, not fillMaxSize: the tab row above already owns part of the column.
    Column(Modifier.fillMaxWidth()) {
        Text(
            "${Strings.s("progress.deck")}: ${progress.learnedCount()} · ${entries.size}",
            style = MaterialTheme.typography.bodySmall,
        )
        Spacer(Modifier.height(12.dp))

        if (entries.isEmpty()) {
            Text(Strings.s("review.emptyBody"))
            return@Column
        }

        if (index >= entries.size) {
            Text(
                "${Strings.s("review.doneTitle")} · $correct / ${entries.size}",
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { index = 0; correct = 0; revealed = false },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(Strings.s("home.continue")) }
            return@Column
        }

        val entry = entries[index]
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(entry.pt, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                if (entry.gender.isNotBlank()) Text("(${entry.gender})", style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.height(6.dp))
                TextButton(onClick = { speaker.speak(entry.pt) }) { Text(Strings.s("common.listen")) }
                if (revealed) {
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    Text(entry.en, style = MaterialTheme.typography.titleMedium)
                    if (entry.example.isNotBlank()) {
                        Text(entry.example, style = MaterialTheme.typography.bodyMedium)
                        Text(entry.exampleEn, style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = { speaker.speak(entry.example) }) { Text(Strings.s("lesson.listenToSentence")) }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        if (!revealed) {
            Button(onClick = { revealed = true }, modifier = Modifier.fillMaxWidth()) {
                Text(Strings.s("common.showAnswer"))
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = {
                    progress.grade(entry.key, 0)
                    revealed = false
                    index++
                }, modifier = Modifier.weight(1f)) { Text(Strings.s("review.again")) }
                OutlinedButton(onClick = {
                    progress.grade(entry.key, 2)
                    revealed = false
                    index++
                    correct++
                }, modifier = Modifier.weight(1f)) { Text(Strings.s("review.good")) }
                Button(onClick = {
                    progress.grade(entry.key, 3)
                    revealed = false
                    index++
                    correct++
                }, modifier = Modifier.weight(1f)) { Text(Strings.s("review.easy")) }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("$correct ${Strings.s("review.correct")}", style = MaterialTheme.typography.labelSmall)
    }
}

/**
 * The quiz, fill and translate items the learner got wrong, asked again.
 * Getting one right writes `true` for it, so it leaves the list for good.
 */
@Composable
private fun MistakesReview(
    mistakes: List<Mistake>,
    progress: Progress,
    onChanged: () -> Unit,
) {
    // Freeze the queue for this sitting: fixing one must not reshuffle the rest.
    val session = remember { mistakes }
    var index by remember { mutableStateOf(0) }
    var solved by remember { mutableStateOf(0) }
    var verdict by remember { mutableStateOf<Boolean?>(null) }

    if (session.isEmpty()) {
        Text(Strings.s("review.mistakesEmpty"), style = MaterialTheme.typography.bodyMedium)
        return
    }

    Text(
        Strings.s("review.mistakesTitle"),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
    )
    Text(Strings.s("review.mistakesNote"), style = MaterialTheme.typography.labelSmall)
    Spacer(Modifier.height(10.dp))

    val mistake = session.getOrNull(index)
    if (mistake == null) {
        Text(Strings.s("review.mistakeDone"), style = MaterialTheme.typography.titleMedium)
        Text(
            "$solved / ${session.size} ${Strings.s("review.correct")}",
            style = MaterialTheme.typography.labelSmall,
        )
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = { index = 0; solved = 0; verdict = null }) {
            Text(Strings.s("home.continue"))
        }
        return
    }

    Text(
        "${Strings.s("course.stageFallback", "id" to mistake.stageId)} · ${mistake.lessonTitle}",
        style = MaterialTheme.typography.labelSmall,
    )
    Spacer(Modifier.height(6.dp))

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                mistake.prompt,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            if (mistake.hint.isNotBlank()) {
                Text(mistake.hint, style = MaterialTheme.typography.labelSmall)
            }

            if (verdict == null) {
                MistakeAnswer(mistake) { ok ->
                    if (ok) {
                        progress.recordResult(mistake.lessonId, mistake.blockIndex, mistake.itemIndex, true)
                    }
                    verdict = ok
                }
            } else {
                Text(
                    if (verdict == true) Strings.s("review.fixed") else Strings.s("review.stillWrong"),
                    color = if (verdict == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (mistake.why.isNotBlank()) {
                    Text(
                        "${Strings.s("lesson.whyLabel")}: ${mistake.why}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Button(
                    onClick = {
                        if (verdict == true) solved += 1
                        verdict = null
                        index += 1
                        onChanged()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(Strings.s("home.continue")) }
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    Text("${index + 1} / ${session.size}", style = MaterialTheme.typography.labelSmall)
}

/** The right control for the kind of item: choices, a blank, or a translation. */
@Composable
private fun MistakeAnswer(mistake: Mistake, onResolved: (Boolean) -> Unit) {
    when (mistake.kind) {
        "quiz" -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            mistake.choices.forEach { choice ->
                OutlinedButton(
                    onClick = { onResolved(choice == mistake.answer) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(choice, style = MaterialTheme.typography.bodySmall) }
            }
        }

        "fill" -> if (mistake.choices.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                mistake.choices.forEach { choice ->
                    OutlinedButton(
                        onClick = {
                            val accepted = (listOf(mistake.answer) + mistake.accepted)
                                .filter { it.isNotBlank() }
                            onResolved(accepted.any { SpeechMatch.sameText(it, choice) })
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(choice, style = MaterialTheme.typography.bodySmall) }
                }
            }
        } else {
            var draft by remember(mistake.key) { mutableStateOf("") }
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                singleLine = true,
                placeholder = { Text("___") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedButton(
                onClick = {
                    val accepted = (listOf(mistake.answer) + mistake.accepted).filter { it.isNotBlank() }
                    onResolved(accepted.any { SpeechMatch.sameText(it, draft) })
                },
                enabled = draft.isNotBlank(),
            ) { Text(Strings.s("common.check")) }
        }

        "translate" -> {
            var draft by remember(mistake.key) { mutableStateOf("") }
            Text(
                if (mistake.direction == "en-pt") Strings.s("lesson.translateToPt")
                else Strings.s("lesson.translateToEn"),
                style = MaterialTheme.typography.labelSmall,
            )
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedButton(
                onClick = {
                    val matches = SpeechMatch.compare(mistake.answer, draft)
                    onResolved(
                        matches.isNotEmpty() &&
                            SpeechMatch.matched(matches).toFloat() / matches.size >= 0.6f,
                    )
                },
                enabled = draft.isNotBlank(),
            ) { Text(Strings.s("common.check")) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LabScreen(modifier: Modifier = Modifier, speaker: Speaker) {
    val library = Content.pronunciation
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(Strings.s("lab.title"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(library?.intro ?: Strings.s("lab.noLibrary"), style = MaterialTheme.typography.bodySmall)
        }
        library?.sections?.forEach { section ->
            item {
                Text(section.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (section.blurb.isNotBlank()) Text(section.blurb, style = MaterialTheme.typography.bodySmall)
            }
            section.groups.forEach { group ->
                item {
                    Text(group.title, style = MaterialTheme.typography.titleSmall)
                }
                items(group.rows) { row ->
                    SoundRow(row.label, row.word, row.ipa, row.tip, speaker)
                }
            }
        }
        if (!library?.minimalPairs.isNullOrEmpty()) {
            item {
                Text(
                    Strings.s("lab.minimalPairs"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            items(library!!.minimalPairs) { pair ->
                Card {
                    Column(Modifier.padding(12.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            TextButton(onClick = { speaker.speak(pair.a) }) { Text(pair.a, fontWeight = FontWeight.Bold) }
                            TextButton(onClick = { speaker.speak(pair.b) }) { Text(pair.b, fontWeight = FontWeight.Bold) }
                        }
                        Text(pair.hint, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun SoundRow(label: String, word: String, ipa: String, tip: String, speaker: Speaker) {
    Card {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(word, fontWeight = FontWeight.Bold)
                if (label.isNotBlank()) Text(label, style = MaterialTheme.typography.labelSmall)
                if (ipa.isNotBlank()) Text("/$ipa/", style = MaterialTheme.typography.labelSmall)
                if (tip.isNotBlank()) Text(tip, style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = { speaker.speak(word) }) { Text(Strings.s("common.listen")) }
            TextButton(onClick = { speaker.speak(word, slow = true) }) { Text(Strings.s("common.slow")) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(modifier: Modifier = Modifier, speaker: Speaker) {
    var tab by remember { mutableStateOf(0) }
    Column(modifier.fillMaxSize()) {
        Text(
            Strings.s("library.title"),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(16.dp),
        )
        TabRow(selectedTabIndex = tab) {
            listOf("library.music", "library.films", "library.reading").forEachIndexed { i, key ->
                Tab(selected = tab == i, onClick = { tab = i }, text = { Text(Strings.s(key)) })
            }
        }
        when (tab) {
            0 -> MusicTab(speaker)
            1 -> FilmTab()
            else -> ReadingTab(speaker)
        }
    }
}

@Composable
private fun MusicTab(speaker: Speaker) {
    val music = Content.music ?: return
    LazyColumn(contentPadding = PaddingValues(16.dp)) {
        item { Text(music.intro, style = MaterialTheme.typography.bodySmall) }
        items(music.tracks) { track ->
            Card(Modifier.padding(vertical = 4.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text("${track.song} — ${track.artist}", fontWeight = FontWeight.Bold)
                    Text(
                        "${track.genre} · ${track.difficulty} · ${track.tempo}",
                        style = MaterialTheme.typography.labelSmall,
                    )
                    Text(track.focus, style = MaterialTheme.typography.bodySmall)
                    Text(track.note, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun FilmTab() {
    val films = Content.films ?: return
    LazyColumn(contentPadding = PaddingValues(16.dp)) {
        item { Text(films.intro, style = MaterialTheme.typography.bodySmall) }
        items(films.films) { film ->
            Card(Modifier.padding(vertical = 4.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text("${film.title} (${film.year})", fontWeight = FontWeight.Bold)
                    Text("${film.genre} · ${film.difficulty} · ${film.accent}", style = MaterialTheme.typography.labelSmall)
                    Text(film.note, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun ReadingTab(speaker: Speaker) {
    val reading = Content.reading ?: return
    LazyColumn(contentPadding = PaddingValues(16.dp)) {
        item { Text(reading.intro, style = MaterialTheme.typography.bodySmall) }
        items(reading.texts) { text ->
            Card(Modifier.padding(vertical = 4.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text(text.title, fontWeight = FontWeight.Bold)
                    Text("${text.level} · ${text.kind} · ${text.minutes} min", style = MaterialTheme.typography.labelSmall)
                    if (text.pt.isNotBlank()) {
                        Text(text.pt, style = MaterialTheme.typography.bodyMedium)
                        TextButton(onClick = { speaker.speak(text.pt) }) {
                            Text(Strings.s("lesson.listenToText"))
                        }
                    } else {
                        Text(text.notes.joinToString(" "), style = MaterialTheme.typography.bodySmall)
                    }
                    if (text.en.isNotBlank()) Text(text.en, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressScreen(
    modifier: Modifier = Modifier,
    progress: Progress,
    speaker: Speaker,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(Strings.s("progress.title"), fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = Strings.s("common.back")) }
            },
        )
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(
                    Strings.s("progress.streak"),
                    Strings.s("home.streakValue", "n" to progress.streak()),
                    Modifier.weight(1f),
                )
                StatCard(Strings.s("home.minutes"), "${progress.minutes()}", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(
                    Strings.s("progress.lessonsDone"),
                    "${progress.completedLessons().size}",
                    Modifier.weight(1f),
                )
                StatCard(Strings.s("home.words"), "${progress.learnedCount()}", Modifier.weight(1f))
            }
            Text(Strings.s("progress.voice"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                Strings.s("settings.dailyGoal", "n" to progress.goalMinutes()),
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                if (speaker.hasBrazilian) "${Strings.s("progress.voice")}: ${speaker.voiceCount}"
                else Strings.s("progress.noVoice"),
                style = MaterialTheme.typography.bodySmall,
            )
            OutlinedButton(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) {
                Text(Strings.s("common.settings"))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(modifier: Modifier = Modifier, progress: Progress, speaker: Speaker, onBack: () -> Unit) {
    val context = LocalContext.current
    var rate by remember { mutableStateOf(speaker.speechRate) }
    var goal by remember { mutableStateOf(progress.goalMinutes()) }

    Column(modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(Strings.s("settings.title"), fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = Strings.s("common.back")) }
            },
        )
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(Strings.s("settings.voiceSpeed", "rate" to "%.2f".format(rate)))
            Slider(
                value = rate,
                onValueChange = { rate = it; speaker.setRate(it) },
                valueRange = 0.4f..1.4f,
            )
            Text(Strings.s("settings.dailyGoal", "n" to goal))
            Slider(
                value = goal.toFloat(),
                onValueChange = { goal = it.toInt() },
                onValueChangeFinished = { progress.setGoalMinutes(goal) },
                valueRange = 5f..60f,
            )
            Button(onClick = { speaker.speak("Olá! Eu estou aprendendo português brasileiro.") }) {
                Text(Strings.s("settings.testVoice"))
            }
            Text(
                Strings.s("settings.audioNote"),
                style = MaterialTheme.typography.bodySmall,
            )

            Text(
                Strings.s("settings.language"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (Strings.lang == Lang.EN) {
                    Button(onClick = { Strings.setLang(context, Lang.EN) }, modifier = Modifier.weight(1f)) {
                        Text(Strings.s("settings.english"))
                    }
                } else {
                    OutlinedButton(onClick = { Strings.setLang(context, Lang.EN) }, modifier = Modifier.weight(1f)) {
                        Text(Strings.s("settings.english"))
                    }
                }
                if (Strings.lang == Lang.PT) {
                    Button(onClick = { Strings.setLang(context, Lang.PT) }, modifier = Modifier.weight(1f)) {
                        Text(Strings.s("settings.portuguese"))
                    }
                } else {
                    OutlinedButton(onClick = { Strings.setLang(context, Lang.PT) }, modifier = Modifier.weight(1f)) {
                        Text(Strings.s("settings.portuguese"))
                    }
                }
            }
            Text(Strings.s("settings.languageNote"), style = MaterialTheme.typography.labelSmall)
        }
    }
}

/**
 * Homework: consume the media elsewhere (or in the library), then answer three
 * questions from memory. A missed question seeds its word into the review deck;
 * finishing the check counts as the day's activity.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssignmentScreen(
    modifier: Modifier = Modifier,
    assignmentId: String,
    progress: Progress,
    speaker: Speaker,
    onBack: () -> Unit,
    onOpenLibrary: () -> Unit,
) {
    val context = LocalContext.current
    val assignment = remember(assignmentId) { Content.assignmentById(assignmentId) }
    var picks by remember(assignmentId) { mutableStateOf<Map<Int, Int>>(emptyMap()) }
    var done by remember(assignmentId) { mutableStateOf(progress.isAssignmentDone(assignmentId)) }

    Column(modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    assignment?.title ?: Strings.s("hw.title"),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = Strings.s("common.back"))
                }
            },
        )

        if (assignment == null) {
            Column(Modifier.padding(16.dp)) {
                Text(Strings.s("hw.empty"), style = MaterialTheme.typography.bodyMedium)
            }
            return@Column
        }

        val questions = assignment.questions
        val answered = questions.isNotEmpty() && picks.size == questions.size
        val correct = questions.indices.count { picks[it] == questions[it].answer }
        val missed = questions.indices.count { picks[it] != null && picks[it] != questions[it].answer }

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                if (done) {
                    Text(
                        Strings.s("hw.done"),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        Strings.s("hw.finished"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(8.dp))
                }
                Text(Strings.s("hw.stage", "n" to assignment.stage), style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.height(4.dp))
                Text(
                    assignment.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(assignment.by, style = MaterialTheme.typography.bodySmall)
            }

            item {
                Card {
                    Column(Modifier.padding(14.dp)) {
                        Text(Strings.s("hw.task"), fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(assignment.task, style = MaterialTheme.typography.bodyMedium)
                        if (assignment.focus.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(Strings.s("hw.focus"), style = MaterialTheme.typography.labelSmall)
                            Text(assignment.focus, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            item {
                Card {
                    Column(Modifier.padding(14.dp)) {
                        if (assignment.source.kind == "app") {
                            Button(onClick = onOpenLibrary, modifier = Modifier.fillMaxWidth()) {
                                Text(assignment.source.label.ifBlank { Strings.s("hw.open") })
                            }
                        } else {
                            Button(
                                onClick = {
                                    val url = assignment.source.url
                                    if (url.isNotBlank()) {
                                        try {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                        } catch (e: Exception) {
                                            Toast.makeText(context, url, Toast.LENGTH_LONG).show()
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(assignment.source.label.ifBlank { Strings.s("hw.open") })
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(Strings.s("hw.rights"), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            if (done) {
                item {
                    Text(Strings.s("hw.streak"), style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                        Text(Strings.s("common.back"))
                    }
                }
            } else {
                item {
                    Text(
                        Strings.s("hw.check"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(Strings.s("hw.checkHint"), style = MaterialTheme.typography.bodySmall)
                }

                questions.forEachIndexed { qi, question ->
                    item {
                        val chosen = picks[qi]
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp)) {
                                Text(question.q, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(6.dp))
                                question.choices.forEachIndexed { ci, choice ->
                                    if (chosen == null) {
                                        OutlinedButton(
                                            onClick = {
                                                picks = picks + (qi to ci)
                                                if (ci != question.answer) {
                                                    val word = question.word
                                                    if (word.pt.isNotBlank()) progress.seedCard("hw:${word.pt}")
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                        ) { Text(choice) }
                                    } else {
                                        val marker = when (ci) {
                                            question.answer -> "✓"
                                            chosen -> "✗"
                                            else -> "·"
                                        }
                                        Text("$marker $choice", style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                                if (chosen != null) {
                                    Spacer(Modifier.height(6.dp))
                                    val wasRight = chosen == question.answer
                                    Text(
                                        if (wasRight) Strings.s("lesson.correctShort") else Strings.s("lesson.answerIs"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (wasRight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                    )
                                    if (question.why.isNotBlank()) {
                                        Text(question.why, style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (question.word.pt.isNotBlank()) {
                                        TextButton(onClick = { speaker.speak(question.word.pt) }) {
                                            Text(Strings.s("common.listen"))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (answered) {
                    item {
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp)) {
                                Text(
                                    Strings.s("hw.result", "n" to correct, "total" to questions.size),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    if (missed > 0) Strings.s("hw.missed", "n" to missed) else Strings.s("hw.perfect"),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Text(Strings.s("hw.streak"), style = MaterialTheme.typography.bodySmall)
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        progress.markAssignmentDone(assignment.id, assignment.minutes)
                                        done = true
                                        onBack()
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) { Text(Strings.s("hw.finish")) }
                            }
                        }
                    }
                }
            }
        }
    }
}
