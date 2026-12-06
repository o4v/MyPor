package br.com.falabrasil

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.falabrasil.audio.Speaker
import br.com.falabrasil.data.Content
import br.com.falabrasil.data.Progress
import br.com.falabrasil.data.Stage

@Composable
fun LoadingScreen(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("Carregando o curso…")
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
                StatCard("Sequência", "${progress.streak()} d", Modifier.weight(1f))
                StatCard("Minutos", "${progress.minutes()}", Modifier.weight(1f))
                StatCard("Palavras", "${progress.learnedCount()}", Modifier.weight(1f))
            }
        }
        if (speaker.ready && !speaker.hasBrazilian) {
            item {
                Card {
                    Column(Modifier.padding(14.dp)) {
                        Text("Voz pt-BR não encontrada", fontWeight = FontWeight.Bold)
                        Text(
                            "Instale uma voz de português do Brasil em Configurações do Android → Idioma e entrada → Saída de texto para ouvir o áudio.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
        item {
            Card {
                Column(Modifier.padding(14.dp)) {
                    Text("Seu progresso", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text("$done de $totalLessons lições concluídas", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(6.dp))
                    val fraction = if (totalLessons == 0) 0f else done.toFloat() / totalLessons
                    LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
        item {
            Button(onClick = { onOpen(Screen.CourseMap) }, modifier = Modifier.fillMaxWidth()) {
                Text("Continuar o curso")
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { onOpen(Screen.Review) }, modifier = Modifier.weight(1f)) {
                    Text("Revisar palavras")
                }
                OutlinedButton(onClick = { onOpen(Screen.ProgressView) }, modifier = Modifier.weight(1f)) {
                    Text("Progresso")
                }
            }
        }
        item {
            Text("Como usar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Toque em qualquer frase em português para ouvi-la. Use o botão lento quando um som parecer rápido. " +
                    "Faça a revisão de vocabulário todos os dias: é ela que move as palavras para a memória longa.",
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
            Text("O curso", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                "${Content.index.stages.size} etapas, de A1 a C2 · " +
                    "${Content.index.stages.count { it.isReady }} com conteúdo pronto.",
                style = MaterialTheme.typography.bodySmall,
            )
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
                        Text("$done / $total lições", style = MaterialTheme.typography.labelSmall)
                    } else {
                        Spacer(Modifier.height(6.dp))
                        Text("Roteiro pronto — conteúdo em produção", style = MaterialTheme.typography.labelSmall)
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
            title = { Text("Etapa $stageId", fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Voltar") }
            },
        )
        if (stage == null || lessons.isEmpty()) {
            Column(Modifier.padding(16.dp)) {
                Text(stage?.title ?: ref?.title.orEmpty(), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    ref?.goal ?: "Esta etapa está sendo escrita. O roteiro completo está no mapa do curso.",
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
                                    "${lesson.type} · ${lesson.minutes} min",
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
    val due = remember { progress.dueCards(20) }
    var index by remember { mutableStateOf(0) }
    var revealed by remember { mutableStateOf(false) }
    var correct by remember { mutableStateOf(0) }

    val entries = remember(due) { Content.vocabulary.filter { due.contains(it.key) } }

    Column(modifier.fillMaxSize().padding(16.dp)) {
        Text("Revisão", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("${progress.learnedCount()} palavras no baralho · ${entries.size} para hoje", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(12.dp))

        if (entries.isEmpty()) {
            Text("Nada para revisar agora. Conclua uma lição para adicionar palavras.")
            return@Column
        }

        if (index >= entries.size) {
            Text("Sessão concluída: $correct de ${entries.size} corretas.", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { index = 0; correct = 0; revealed = false },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Recomeçar") }
            return@Column
        }

        val entry = entries[index]
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(entry.pt, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                if (entry.gender.isNotBlank()) Text("(${entry.gender})", style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.height(6.dp))
                TextButton(onClick = { speaker.speak(entry.pt) }) { Text("Ouvir") }
                if (revealed) {
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    Text(entry.en, style = MaterialTheme.typography.titleMedium)
                    if (entry.example.isNotBlank()) {
                        Text(entry.example, style = MaterialTheme.typography.bodyMedium)
                        Text(entry.exampleEn, style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = { speaker.speak(entry.example) }) { Text("Ouvir a frase") }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        if (!revealed) {
            Button(onClick = { revealed = true }, modifier = Modifier.fillMaxWidth()) { Text("Mostrar resposta") }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = {
                    progress.grade(entry.key, 0)
                    revealed = false
                    index++
                }, modifier = Modifier.weight(1f)) { Text("Errei") }
                OutlinedButton(onClick = {
                    progress.grade(entry.key, 2)
                    revealed = false
                    index++
                    correct++
                }, modifier = Modifier.weight(1f)) { Text("Acertei") }
                Button(onClick = {
                    progress.grade(entry.key, 3)
                    revealed = false
                    index++
                    correct++
                }, modifier = Modifier.weight(1f)) { Text("Fácil") }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("$correct acertos nesta sessão", style = MaterialTheme.typography.labelSmall)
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
            Text("Laboratório de sons", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(library?.intro ?: "A biblioteca de pronúncia está sendo carregada.", style = MaterialTheme.typography.bodySmall)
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
            item { Text("Pares mínimos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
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
            TextButton(onClick = { speaker.speak(word) }) { Text("Ouvir") }
            TextButton(onClick = { speaker.speak(word, slow = true) }) { Text("Lento") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(modifier: Modifier = Modifier, speaker: Speaker) {
    var tab by remember { mutableStateOf(0) }
    Column(modifier.fillMaxSize()) {
        Text(
            "Bibliotecas",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(16.dp),
        )
        TabRow(selectedTabIndex = tab) {
            listOf("Música", "Filmes", "Leitura").forEachIndexed { i, label ->
                Tab(selected = tab == i, onClick = { tab = i }, text = { Text(label) })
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
                        TextButton(onClick = { speaker.speak(text.pt) }) { Text("Ouvir o texto") }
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
            title = { Text("Progresso", fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Voltar") }
            },
        )
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("Sequência", "${progress.streak()} dias", Modifier.weight(1f))
                StatCard("Minutos", "${progress.minutes()}", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("Lições", "${progress.completedLessons().size}", Modifier.weight(1f))
                StatCard("Palavras", "${progress.learnedCount()}", Modifier.weight(1f))
            }
            Text("Metas e voz", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Meta diária: ${progress.goalMinutes()} minutos. Ajuste em Configurações.",
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                if (speaker.hasBrazilian) "Voz pt-BR disponível: ${speaker.voiceCount} opção(ões)."
                else "Nenhuma voz pt-BR instalada neste aparelho.",
                style = MaterialTheme.typography.bodySmall,
            )
            OutlinedButton(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) {
                Text("Configurações")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(modifier: Modifier = Modifier, progress: Progress, speaker: Speaker, onBack: () -> Unit) {
    var rate by remember { mutableStateOf(speaker.speechRate) }
    var goal by remember { mutableStateOf(progress.goalMinutes()) }

    Column(modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Configurações", fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Voltar") }
            },
        )
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Velocidade da voz: ${"%.2f".format(rate)}x")
            Slider(
                value = rate,
                onValueChange = { rate = it; speaker.setRate(it) },
                valueRange = 0.4f..1.4f,
            )
            Text("Meta diária: $goal min")
            Slider(
                value = goal.toFloat(),
                onValueChange = { goal = it.toInt() },
                onValueChangeFinished = { progress.setGoalMinutes(goal) },
                valueRange = 5f..60f,
            )
            Button(onClick = { speaker.speak("Olá! Eu estou aprendendo português brasileiro.") }) {
                Text("Testar a voz")
            }
            Text(
                "Áudio usa o TextToSpeech do Android em pt-BR. Para mais vozes, instale pacotes de voz em " +
                    "Configurações do sistema → Idioma e entrada.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
