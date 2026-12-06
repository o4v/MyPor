package br.com.falabrasil.data

import android.content.Context
import android.content.res.AssetManager
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.text.Normalizer

/* ---------------------------------------------------------------------------
 * Models. Everything the UI shows comes from the JSON files in ../content,
 * which the build copies into assets. No curriculum text lives in Kotlin.
 * ------------------------------------------------------------------------- */

data class StageRef(
    val id: Int,
    val level: String,
    val title: String,
    val blurb: String,
    val goal: String,
    val file: String,
    val status: String,
) {
    val isReady: Boolean get() = status == "ready"
}

data class CourseIndex(
    val title: String,
    val subtitle: String,
    val stages: List<StageRef>,
)

data class Lesson(
    val id: String,
    val title: String,
    val type: String,
    val minutes: Int,
    val objectives: List<String>,
    val blocks: List<Block>,
)

data class Stage(
    val id: Int,
    val level: String,
    val title: String,
    val goal: String,
    val lessons: List<Lesson>,
)

/** One row inside phrases / vocab / listen / speak / sounds blocks. */
data class Item(
    val pt: String = "",
    val en: String = "",
    val pos: String = "",
    val gender: String = "",
    val example: String = "",
    val exampleEn: String = "",
    val note: String = "",
    val label: String = "",
    val word: String = "",
    val ipa: String = "",
    val tip: String = "",
    /* fill and translate */
    val answer: String = "",
    val answers: List<String> = emptyList(),
    val choices: List<String> = emptyList(),
    val direction: String = "",
    /** Why the answer is what it is, shown once the item is checked. */
    val why: String = "",
)

data class Question(
    val q: String = "",
    val choices: List<String> = emptyList(),
    val answer: Int = 0,
    val why: String = "",
)

/** Reading comprehension: the answer is shown, not graded. */
data class ReadingQuestion(val q: String = "", val a: String = "")

data class MinimalPair(val a: String = "", val b: String = "", val hint: String = "")

data class GrammarTable(val head: List<String> = emptyList(), val rows: List<List<String>> = emptyList())

/**
 * A single union block. Content files are authored by different people, so
 * every field is optional and parsed defensively.
 */
data class Block(
    val type: String,
    val title: String = "",
    val text: String = "",
    val explain: String = "",
    val note: String = "",
    val items: List<Item> = emptyList(),
    /** quiz only */
    val questions: List<Question> = emptyList(),
    /** read only */
    val reading: List<ReadingQuestion> = emptyList(),
    val pairs: List<MinimalPair> = emptyList(),
    val table: GrammarTable? = null,
    val pt: String = "",
    val en: String = "",
    val glossary: List<Item> = emptyList(),
    val prompt: String = "",
    val hint: String = "",
    /** checkpoint rows; these are plain strings, not Items. */
    val checklist: List<String> = emptyList(),
)

/* ---------------------------------------------------------------------------
 * Sources
 * ------------------------------------------------------------------------- */

data class PronunciationSection(
    val id: String,
    val title: String,
    val blurb: String,
    val groups: List<SoundGroup>,
)

data class SoundGroup(val title: String, val rows: List<Item>)

data class PronLibrary(
    val intro: String,
    val sections: List<PronunciationSection>,
    val minimalPairs: List<MinimalPair>,
)

data class MusicTrack(
    val id: String,
    val artist: String,
    val song: String,
    val year: Int,
    val genre: String,
    val difficulty: String,
    val tempo: String,
    val focus: String,
    val note: String,
    val contentNote: String,
)

data class MusicLibrary(val intro: String, val genres: List<String>, val tracks: List<MusicTrack>)

data class Film(
    val id: String,
    val title: String,
    val titleEn: String,
    val year: Int,
    val genre: String,
    val difficulty: String,
    val accent: String,
    val themes: List<String>,
    val note: String,
    val director: String = "",
)

data class FilmLibrary(val intro: String, val method: List<String>, val films: List<Film>)

data class ReadingText(
    val id: String,
    val title: String,
    val level: String,
    val mode: String,
    val kind: String,
    val minutes: Int,
    val pt: String,
    val en: String,
    val glossary: List<Item>,
    val notes: List<String>,
    val questions: List<ReadingQuestion>,
    val writingPrompt: String,
    val source: String,
    val rights: String,
)

data class ReadingLibrary(val intro: String, val texts: List<ReadingText>)

data class VocabEntry(
    val key: String,
    val pt: String,
    val en: String,
    val pos: String,
    val gender: String,
    val example: String,
    val exampleEn: String,
    val stage: Int,
    val level: String,
)

/* --- homework assignments ---------------------------------------------- */

/** Where the learner consumes the media: an external legal source, or the app itself. */
data class AssignmentSource(
    val kind: String = "",
    val label: String = "",
    val url: String = "",
)

/** The word a question tests; a missed answer puts it into the review deck. */
data class AssignmentWord(
    val pt: String = "",
    val en: String = "",
    val example: String = "",
)

data class AssignmentQuestion(
    val q: String = "",
    val choices: List<String> = emptyList(),
    val answer: Int = 0,
    val why: String = "",
    val word: AssignmentWord = AssignmentWord(),
)

data class Assignment(
    val id: String,
    val stage: Int,
    val level: String,
    val kind: String,
    val ref: String,
    val title: String,
    val by: String,
    val minutes: Int,
    val task: String,
    val focus: String,
    val source: AssignmentSource,
    val questions: List<AssignmentQuestion>,
)

/* --- mistakes ------------------------------------------------------------ */

/**
 * A drill item whose latest answer was wrong, rebuilt from the curriculum so
 * it can be asked again. Only quiz, fill and translate are scored, so only
 * those can become mistakes.
 */
data class Mistake(
    val key: String,
    val kind: String,
    val stageId: Int,
    val lessonId: String,
    val lessonTitle: String,
    val blockIndex: Int,
    val itemIndex: Int,
    val prompt: String,
    val hint: String = "",
    val choices: List<String> = emptyList(),
    val answer: String = "",
    val accepted: List<String> = emptyList(),
    val direction: String = "",
    val why: String = "",
)

/* ---------------------------------------------------------------------------
 * Repository
 * ------------------------------------------------------------------------- */

object Content {

    private val stageCache = HashMap<Int, Stage>()

    var index: CourseIndex = CourseIndex("Fala Brasil", "", emptyList())
        private set

    var pronunciation: PronLibrary? = null
        private set
    var music: MusicLibrary? = null
        private set
    var films: FilmLibrary? = null
        private set
    var reading: ReadingLibrary? = null
        private set

    /** Generated clips shipped in assets: text key -> "content/audio/<key>.mp3". */
    var audioClips: Map<String, String> = emptyMap()
        private set

    /** Slower variants for the "Slow" button, same keys as [audioClips]. */
    var slowClips: Map<String, String> = emptyMap()
        private set

    /** Every vocabulary row found anywhere in the course, tagged with its origin. */
    var vocabulary: List<VocabEntry> = emptyList()
        private set

    /** Homework: one song, film or reading per stage, with its comprehension check. */
    var assignments: List<Assignment> = emptyList()
        private set

    /** Words tested by homework questions, keyed "hw:<pt>" so a miss can seed a card. */
    var assignmentWords: List<VocabEntry> = emptyList()
        private set

    fun load(context: Context) {
        val assets = context.assets
        index = readJson(assets, "content/course.json")?.let { parseIndex(it) }
            ?: CourseIndex("Fala Brasil", "", emptyList())
        pronunciation = readJson(assets, "content/pronunciation.json")?.let { parsePron(it) }
        music = readJson(assets, "content/music.json")?.let { parseMusic(it) }
        films = readJson(assets, "content/films.json")?.let { parseFilms(it) }
        reading = readJson(assets, "content/reading.json")?.let { parseReading(it) }
        assignments = readJson(assets, "content/assignments.json")?.let { parseAssignments(it) }
            ?: emptyList()
        val audioManifest = readJson(assets, "content/audio/manifest.json")
        audioClips = audioManifest?.let { parseClipMap(it, "clips") } ?: emptyMap()
        slowClips = audioManifest?.let { parseClipMap(it, "slow") } ?: emptyMap()
        vocabulary = collectVocabulary()
        assignmentWords = collectAssignmentWords()
    }

    /**
     * Stable clip key: FNV-1a 64-bit over NFC, whitespace-collapsed text.
     * Must stay identical to key_for() in tools/voice/generate.py and
     * keyFor() in web/src/lib/audio.ts.
     */
    fun keyFor(text: String): String {
        val normalized = Normalizer.normalize(text, Normalizer.Form.NFC).replace(WHITESPACE, " ").trim()
        var hash = -3750763034362895579L            // 0xcbf29ce484222325
        for (byte in normalized.toByteArray(Charsets.UTF_8)) {
            hash = hash xor byte.toLong()
            hash *= 1099511628211L                 // 0x100000001b3
        }
        return java.lang.Long.toUnsignedString(hash, 16).padStart(16, '0')
    }

    fun stage(context: Context, ref: StageRef): Stage? {
        stageCache[ref.id]?.let { return it }
        val json = readJson(context.assets, "content/${ref.file}") ?: return null
        return parseStage(json, ref).also { stageCache[ref.id] = it }
    }

    /** Already-loaded stage, or null when the file is missing. */
    fun stageById(id: Int): Stage? = stageCache[id]

    fun stageCount(id: Int): Int = stageCache[id]?.lessons?.size ?: 0

    fun assignmentForStage(stageId: Int): Assignment? = assignments.firstOrNull { it.stage == stageId }

    fun assignmentById(id: String): Assignment? = assignments.firstOrNull { it.id == id }

    fun completedInStage(id: Int, progress: Progress): Int =
        stageCache[id]?.lessons?.count { progress.isComplete(it.id) } ?: 0

    /**
     * Every wrong quiz, fill and translate item, in course order.
     *
     * The list is rebuilt from the stored results each time, so answering an
     * item correctly (writing `true`) makes it disappear on the next read.
     */
    fun mistakes(results: Map<String, Boolean>): List<Mistake> {
        val out = mutableListOf<Mistake>()
        index.stages.forEach { ref ->
            val stage = stageById(ref.id) ?: return@forEach
            stage.lessons.forEach { lesson ->
                lesson.blocks.forEachIndexed { blockIndex, block ->
                    fun wasWrong(itemIndex: Int): Boolean =
                        results["${lesson.id}|$blockIndex|$itemIndex"] == false

                    when (block.type) {
                        "quiz" -> block.questions.forEachIndexed { itemIndex, question ->
                            if (wasWrong(itemIndex)) {
                                out += Mistake(
                                    key = "${lesson.id}|$blockIndex|$itemIndex",
                                    kind = "quiz",
                                    stageId = stage.id,
                                    lessonId = lesson.id,
                                    lessonTitle = lesson.title,
                                    blockIndex = blockIndex,
                                    itemIndex = itemIndex,
                                    prompt = question.q,
                                    choices = question.choices,
                                    answer = question.choices.getOrNull(question.answer).orEmpty(),
                                    why = question.why,
                                )
                            }
                        }

                        "fill" -> block.items.forEachIndexed { itemIndex, item ->
                            if (wasWrong(itemIndex)) {
                                out += Mistake(
                                    key = "${lesson.id}|$blockIndex|$itemIndex",
                                    kind = "fill",
                                    stageId = stage.id,
                                    lessonId = lesson.id,
                                    lessonTitle = lesson.title,
                                    blockIndex = blockIndex,
                                    itemIndex = itemIndex,
                                    prompt = item.pt,
                                    hint = item.en,
                                    choices = item.choices,
                                    answer = item.answer,
                                    accepted = item.answers,
                                    why = item.why,
                                )
                            }
                        }

                        "translate" -> block.items.forEachIndexed { itemIndex, item ->
                            if (wasWrong(itemIndex)) {
                                val toPortuguese = item.direction == "en-pt"
                                out += Mistake(
                                    key = "${lesson.id}|$blockIndex|$itemIndex",
                                    kind = "translate",
                                    stageId = stage.id,
                                    lessonId = lesson.id,
                                    lessonTitle = lesson.title,
                                    blockIndex = blockIndex,
                                    itemIndex = itemIndex,
                                    prompt = if (toPortuguese) item.en else item.pt,
                                    answer = if (toPortuguese) item.pt else item.en,
                                    direction = item.direction,
                                    why = item.why,
                                )
                            }
                        }
                    }
                }
            }
        }
        return out
    }

    /** Loads every stage file so the decks and the map have their data. */
    fun preloadStages(context: Context) {
        index.stages.forEach { ref -> stage(context, ref) }
        vocabulary = collectVocabulary()
    }

    /* --- parsing ------------------------------------------------------- */

    private fun readJson(assets: AssetManager, path: String): JsonObject? = try {
        assets.open(path).bufferedReader().use { JsonParser.parseString(it.readText()).asJsonObject }
    } catch (e: Exception) {
        null
    }

    private fun parseIndex(o: JsonObject) = CourseIndex(
        title = o.optString("title", "Fala Brasil"),
        subtitle = o.optString("subtitle"),
        stages = o.objects("stages") { s ->
            StageRef(
                id = s.optInt("id"),
                level = s.optString("level"),
                title = s.optString("title"),
                blurb = s.optString("blurb"),
                goal = s.optString("goal"),
                file = s.optString("file"),
                status = s.optString("status", "outline"),
            )
        },
    )

    private fun parseStage(o: JsonObject, ref: StageRef) = Stage(
        id = o.optInt("id", ref.id),
        level = o.optString("level", ref.level),
        title = o.optString("title", ref.title),
        goal = o.optString("goal", ref.goal),
        lessons = o.objects("lessons") { l ->
            Lesson(
                id = l.optString("id"),
                title = l.optString("title"),
                type = l.optString("type", "lesson"),
                minutes = l.optInt("minutes", 10),
                objectives = l.strings("objectives"),
                blocks = l.objects("blocks") { parseBlock(it) },
            )
        },
    )

    private fun parseBlock(o: JsonObject): Block {
        val type = o.optString("type")
        return Block(
            type = type,
            title = o.optString("title"),
            text = o.optString("text"),
            explain = o.optString("explain"),
            note = o.optString("note"),
            items = o.objects("items") { parseItem(it) },
            questions = if (type == "quiz") o.objects("questions") { q ->
                Question(
                    q = q.optString("q"),
                    choices = q.strings("choices"),
                    answer = q.optInt("answer"),
                    why = q.optString("why"),
                )
            } else emptyList(),
            reading = if (type == "read") o.objects("questions") { q ->
                ReadingQuestion(q = q.optString("q"), a = q.optString("a"))
            } else emptyList(),
            pairs = o.objects("pairs") { MinimalPair(it.optString("a"), it.optString("b"), it.optString("hint")) },
            table = o.getAsJsonObject("table")?.let { GrammarTable(it.strings("head"), it.rows("rows")) },
            pt = o.optString("pt"),
            en = o.optString("en"),
            glossary = o.objects("glossary") { parseItem(it) },
            prompt = o.optString("prompt"),
            hint = o.optString("hint"),
            checklist = if (type == "checkpoint") o.strings("items") else emptyList(),
        )
    }

    private fun parseItem(o: JsonObject) = Item(
        pt = o.optString("pt"),
        en = o.optString("en"),
        pos = o.optString("pos"),
        gender = o.optString("gender"),
        example = o.optString("example"),
        exampleEn = o.optString("exampleEn"),
        note = o.optString("note"),
        label = o.optString("label"),
        word = o.optString("word"),
        ipa = o.optString("ipa"),
        tip = o.optString("tip"),
        answer = o.optString("answer"),
        answers = o.strings("answers"),
        choices = o.strings("choices"),
        direction = o.optString("direction"),
        why = o.optString("why"),
    )

    /** The audio manifest maps text key -> { file }, so it parses as a map, not an array. */
    private fun parseClipMap(o: JsonObject, name: String): Map<String, String> {
        val clips = try { o.getAsJsonObject(name) } catch (e: Exception) { null } ?: return emptyMap()
        return buildMap {
            clips.entrySet().forEach { (key, value) ->
                if (!value.isJsonObject) return@forEach
                val file = value.asJsonObject.optString("file")
                if (file.isNotBlank()) put(key, "content/$file")
            }
        }
    }

    private fun parsePron(o: JsonObject) = PronLibrary(
        intro = o.optString("intro"),
        sections = o.objects("sections") { s ->
            PronunciationSection(
                id = s.optString("id"),
                title = s.optString("title"),
                blurb = s.optString("blurb"),
                groups = s.objects("groups") { g ->
                    SoundGroup(g.optString("title"), g.objects("rows") { parseItem(it) })
                },
            )
        },
        minimalPairs = o.objects("minimalPairs") {
            MinimalPair(it.optString("a"), it.optString("b"), it.optString("hint"))
        },
    )

    private fun parseMusic(o: JsonObject) = MusicLibrary(
        intro = o.optString("intro"),
        genres = try {
            o.getAsJsonArray("genres")?.mapNotNull { g ->
                when {
                    g.isJsonObject -> g.asJsonObject.optString("name")
                    g.isJsonPrimitive -> g.asString
                    else -> null
                }
            }.orEmpty()
        } catch (e: Exception) {
            emptyList()
        },
        tracks = o.objects("tracks") { t ->
            MusicTrack(
                id = t.optString("id"),
                artist = t.optString("artist"),
                song = t.optString("song"),
                year = t.optInt("year"),
                genre = t.optString("genre"),
                difficulty = t.optString("difficulty"),
                tempo = t.optString("tempo"),
                focus = t.optString("focus"),
                note = t.optString("note"),
                contentNote = t.optString("contentNote"),
            )
        },
    )

    private fun parseFilms(o: JsonObject) = FilmLibrary(
        intro = o.optString("intro"),
        method = o.strings("method"),
        films = o.objects("films") { f ->
            Film(
                id = f.optString("id"),
                title = f.optString("title"),
                titleEn = f.optString("titleEn"),
                year = f.optInt("year"),
                genre = f.optString("genre"),
                difficulty = f.optString("difficulty"),
                accent = f.optString("accent"),
                themes = f.strings("themes"),
                note = f.optString("note"),
                director = f.optString("director"),
            )
        },
    )

    private fun parseReading(o: JsonObject) = ReadingLibrary(
        intro = o.optString("intro"),
        texts = o.objects("texts") { t ->
            ReadingText(
                id = t.optString("id"),
                title = t.optString("title"),
                level = t.optString("level"),
                mode = t.optString("mode"),
                kind = t.optString("kind"),
                minutes = t.optInt("minutes", 5),
                pt = t.optString("pt"),
                en = t.optString("en"),
                glossary = t.objects("glossary") { parseItem(it) },
                notes = t.strings("notes"),
                questions = t.objects("questions") { q ->
                    ReadingQuestion(q = q.optString("q"), a = q.optString("a"))
                },
                writingPrompt = t.optString("writingPrompt"),
                source = t.optString("source"),
                rights = t.optString("rights"),
            )
        },
    )

    private fun parseAssignments(o: JsonObject) = o.objects("assignments") { a ->
        Assignment(
            id = a.optString("id"),
            stage = a.optInt("stage"),
            level = a.optString("level"),
            kind = a.optString("kind"),
            ref = a.optString("ref"),
            title = a.optString("title"),
            by = a.optString("by"),
            minutes = a.optInt("minutes", 5),
            task = a.optString("task"),
            focus = a.optString("focus"),
            source = a.getAsJsonObject("source")?.let { s ->
                AssignmentSource(
                    kind = s.optString("kind"),
                    label = s.optString("label"),
                    url = s.optString("url"),
                )
            } ?: AssignmentSource(),
            questions = a.objects("questions") { q ->
                AssignmentQuestion(
                    q = q.optString("q"),
                    choices = q.strings("choices"),
                    answer = q.optInt("answer"),
                    why = q.optString("why"),
                    word = q.getAsJsonObject("word")?.let { w ->
                        AssignmentWord(
                            pt = w.optString("pt"),
                            en = w.optString("en"),
                            example = w.optString("example"),
                        )
                    } ?: AssignmentWord(),
                )
            },
        )
    }

    /** Homework words join the deck under a "hw:" key, one entry per word. */
    private fun collectAssignmentWords(): List<VocabEntry> {
        val byKey = LinkedHashMap<String, VocabEntry>()
        assignments.forEach { assignment ->
            assignment.questions.forEach questions@{ question ->
                val word = question.word
                if (word.pt.isBlank() || word.en.isBlank()) return@questions
                val key = "hw:${word.pt}"
                byKey[key] = VocabEntry(
                    key = key,
                    pt = word.pt,
                    en = word.en,
                    pos = "",
                    gender = "",
                    example = word.example,
                    exampleEn = "",
                    stage = assignment.stage,
                    level = assignment.level,
                )
            }
        }
        return byKey.values.toList()
    }

    private fun collectVocabulary(): List<VocabEntry> = buildList {
        index.stages.filter { it.isReady }.forEach { ref ->
            val stage = stageCache[ref.id] ?: return@forEach
            stage.lessons.forEach { lesson ->
                lesson.blocks.filter { it.type == "vocab" }.forEach { block ->
                    block.items.filter { it.pt.isNotBlank() && it.en.isNotBlank() }.forEach { item ->
                        add(
                            VocabEntry(
                                key = "${stage.id}/${lesson.id}/${item.pt}",
                                pt = item.pt,
                                en = item.en,
                                pos = item.pos,
                                gender = item.gender,
                                example = item.example,
                                exampleEn = item.exampleEn,
                                stage = stage.id,
                                level = stage.level,
                            )
                        )
                    }
                }
            }
        }
    }
}

/* --- defensive helpers ------------------------------------------------- */

private val WHITESPACE = Regex("\\s+")

/** Iterates the object elements of an array field, ignoring anything else. */
private fun <T> JsonObject.objects(key: String, parse: (JsonObject) -> T): List<T> = try {
    getAsJsonArray(key)?.mapNotNull { el -> if (el.isJsonObject) el.asJsonObject else null }?.map(parse)
        ?: emptyList()
} catch (e: Exception) {
    emptyList()
}

/** Table rows: every cell as text, nulls as empty strings. */
private fun JsonObject.rows(key: String): List<List<String>> = try {
    getAsJsonArray(key)?.map { row -> row.asJsonArray.map { if (it.isJsonNull) "" else it.asString } }
        ?: emptyList()
} catch (e: Exception) {
    emptyList()
}

private fun JsonObject.optString(key: String, fallback: String = ""): String = try {
    val el = get(key)
    if (el == null || el.isJsonNull) fallback else el.asString
} catch (e: Exception) {
    fallback
}

private fun JsonObject.optInt(key: String, fallback: Int = 0): Int = try {
    val el = get(key)
    if (el == null || el.isJsonNull) fallback else el.asInt
} catch (e: Exception) {
    fallback
}

private fun JsonObject.strings(key: String): List<String> = try {
    getAsJsonArray(key)?.mapNotNull { if (it.isJsonNull) null else it.asString } ?: emptyList()
} catch (e: Exception) {
    emptyList()
}
