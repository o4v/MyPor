package br.com.falabrasil

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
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

    Column(modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    lesson?.title ?: "Lição",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Bold,
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Voltar") }
            },
        )
        if (lesson == null) {
            Text("Esta lição ainda não está disponível.", Modifier.padding(16.dp))
            return@Column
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
                            Text("Objetivos", fontWeight = FontWeight.Bold)
                            lesson.objectives.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                }
            }
            items(lesson.blocks) { block ->
                BlockCard(block, speaker, progress, lesson.id)
            }
            item {
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        progress.markComplete(lesson.id)
                        onBack()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (progress.isComplete(lesson.id)) "Concluída — voltar" else "Marcar como concluída")
                }
            }
        }
    }
}

@Composable
private fun BlockCard(block: Block, speaker: Speaker, progress: Progress, lessonId: String) {
    when (block.type) {
        "note" -> SectionCard(block.title) {
            Text(block.text, style = MaterialTheme.typography.bodyMedium)
            if (block.text.isNotBlank()) TextButton(onClick = { speaker.speak(block.text) }) { Text("Ouvir") }
        }

        "phrases" -> SectionCard(block.title ?: "Frases") {
            block.items.forEach { item ->
                PhraseRow(item.pt, item.en, item.note, speaker)
            }
        }

        "vocab" -> SectionCard(block.title ?: "Vocabulário") {
            block.items.forEach { item ->
                Column(Modifier.padding(vertical = 6.dp)) {
                    Row {
                        Text(item.pt, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        TextButton(onClick = { speaker.speak(item.pt) }) { Text("Ouvir") }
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

        "sounds" -> SectionCard(block.title ?: "Sons") {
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
                        TextButton(onClick = { speaker.speak(item.word.ifBlank { item.pt }) }) { Text("Ouvir") }
                        TextButton(onClick = { speaker.speak(item.word.ifBlank { item.pt }, slow = true) }) { Text("Lento") }
                    }
                    HorizontalDivider()
                }
            }
        }

        "minimalPairs" -> SectionCard(block.title ?: "Pares mínimos") {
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

        "speak" -> SpeakBlock(block, speaker)

        "read" -> SectionCard(block.title) {
            Text(block.pt, style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = { speaker.speak(block.pt) }) { Text("Ouvir o texto") }
            HorizontalDivider(Modifier.padding(vertical = 6.dp))
            Text(block.en, style = MaterialTheme.typography.bodySmall)
            if (block.glossary.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("Glossário", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                block.glossary.forEach { Text("${it.pt} — ${it.en}", style = MaterialTheme.typography.bodySmall) }
            }
            block.reading.forEach { q ->
                Spacer(Modifier.height(6.dp))
                Text(q.q, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                Text(q.a, style = MaterialTheme.typography.labelSmall)
            }
        }

        "write" -> WriteBlock(block, progress, lessonId)

        "quiz" -> QuizBlock(block)

        "fill" -> FillBlock(block)

        "translate" -> TranslateBlock(block)

        "checkpoint" -> SectionCard(block.title ?: "Checkpoint") {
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
            TextButton(onClick = { speaker.speak(pt) }) { Text("Ouvir") }
            TextButton(onClick = { speaker.speak(pt, slow = true) }) { Text("Lento") }
        }
        Text(en, style = MaterialTheme.typography.bodySmall)
        if (note.isNotBlank()) Text(note, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun ListenBlock(block: Block, speaker: Speaker) {
    var revealed by remember { mutableStateOf(false) }
    SectionCard(block.title ?: "Escuta") {
        block.items.forEach { item ->
            Column(Modifier.padding(vertical = 6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { speaker.speak(item.pt) }) { Text("Ouvir") }
                    TextButton(onClick = { speaker.speak(item.pt, slow = true) }) { Text("Lento") }
                }
                if (revealed) {
                    Text(item.pt, fontWeight = FontWeight.Bold)
                    Text(item.en, style = MaterialTheme.typography.bodySmall)
                } else {
                    Text("Transcrição escondida — ouça primeiro.", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        OutlinedButton(onClick = { revealed = !revealed }) {
            Text(if (revealed) "Esconder transcrição" else "Mostrar transcrição")
        }
    }
}

@Composable
private fun WriteBlock(block: Block, progress: Progress, lessonId: String) {
    var text by remember { mutableStateOf(progress.draft(lessonId)) }
    SectionCard(block.title.ifBlank { "Escreva" }) {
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
        Text("${wordCount(text)} palavras", style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun QuizBlock(block: Block) {
    val answers = remember(block) { mutableStateMapOf<Int, Int>() }
    SectionCard(block.title ?: "Quiz") {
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
                    onClick = { if (chosen == null) answers[index] = choiceIndex },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                ) {
                    Text("$prefix $choice", style = MaterialTheme.typography.bodySmall)
                }
            }
            if (answers[index] != null && question.why.isNotBlank()) {
                Text(question.why, style = MaterialTheme.typography.labelSmall)
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun SpeakBlock(block: Block, speaker: Speaker) {
    SectionCard(block.title.ifBlank { "Fale em voz alta" }) {
        block.items.forEach { item ->
            Column(Modifier.padding(vertical = 8.dp)) {
                Text(item.pt, fontWeight = FontWeight.Bold)
                if (item.en.isNotBlank()) Text(item.en, style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { speaker.speak(item.pt) }) { Text("Ouvir") }
                    TextButton(onClick = { speaker.speak(item.pt, slow = true) }) { Text("Lento") }
                }
                PracticeButton(target = item.pt)
            }
        }
        Text(
            "O microfone mostra quais palavras foram reconhecidas: isso mede se o reconhecedor entendeu você, " +
                "não é uma nota de sotaque.",
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

@Composable
private fun PracticeButton(target: String) {
    val context = LocalContext.current
    val recognizer = remember { Recognizer(context) }
    DisposableEffect(recognizer) { onDispose { recognizer.destroy() } }
    var denied by remember { mutableStateOf<String?>(null) }

    if (!recognizer.available()) {
        Text(
            "Sem reconhecimento de fala em pt-BR neste aparelho. Use Ouvir e repita em voz alta.",
            style = MaterialTheme.typography.labelSmall,
        )
        return
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) recognizer.start() else denied = "Permissão do microfone negada."
    }

    OutlinedButton(onClick = {
        denied = null
        val allowed = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (allowed) recognizer.start() else permission.launch(Manifest.permission.RECORD_AUDIO)
    }) {
        Text(if (recognizer.listening) "Ouvindo…" else "Praticar")
    }

    val heard = recognizer.transcript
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
            "${SpeechMatch.matched(matches)} de ${matches.size} palavras reconhecidas · ouvi: “$heard”",
            style = MaterialTheme.typography.labelSmall,
        )
    }
    recognizer.error?.let { Text(it, style = MaterialTheme.typography.labelSmall) }
    denied?.let { Text(it, style = MaterialTheme.typography.labelSmall) }
}

@Composable
private fun FillBlock(block: Block) {
    val values = remember { mutableStateMapOf<Int, String>() }
    val checked = remember { mutableStateMapOf<Int, Boolean>() }
    SectionCard(block.title.ifBlank { "Complete as frases" }) {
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
                    OutlinedButton(onClick = { checked[index] = true }, enabled = !isChecked && value.isNotBlank()) {
                        Text("Conferir")
                    }
                    if (isChecked) {
                        Text(
                            if (correct) "Certo!" else "Resposta: ${item.answer}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (correct) Color(0xFF3DD68C) else MaterialTheme.colorScheme.error,
                        )
                    }
                }
                if (item.note.isNotBlank()) Text(item.note, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun TranslateBlock(block: Block) {
    val drafts = remember { mutableStateMapOf<Int, String>() }
    val checked = remember { mutableStateMapOf<Int, Boolean>() }
    SectionCard(block.title.ifBlank { "Traduza" }) {
        block.items.forEachIndexed { index, item ->
            val toPortuguese = item.direction == "en-pt"
            val prompt = if (toPortuguese) item.en else item.pt
            val expected = if (toPortuguese) item.pt else item.en
            val isChecked = checked[index] == true
            val draft = drafts[index].orEmpty()

            Column(Modifier.padding(vertical = 8.dp)) {
                Text(
                    if (toPortuguese) "Traduza para o português" else "Traduza para o inglês",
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
                    OutlinedButton(onClick = { checked[index] = true }, enabled = !isChecked && draft.isNotBlank()) {
                        Text("Conferir")
                    }
                    TextButton(onClick = { drafts[index] = expected; checked[index] = true }) { Text("Ver resposta") }
                }
                if (isChecked) {
                    val matches = SpeechMatch.compare(expected, draft)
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
                        "${SpeechMatch.matched(matches)} de ${matches.size} palavras esperadas · resposta: “$expected”",
                        style = MaterialTheme.typography.labelSmall,
                    )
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
