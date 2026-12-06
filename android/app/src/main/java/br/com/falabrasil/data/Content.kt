package br.com.falabrasil.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser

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
)

data class Question(
    val q: String = "",
    val choices: List<String> = emptyList(),
    val answer: Int = 0,
    val why: String = "",
)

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
    val questions: List<Question> = emptyList(),
    val pairs: List<MinimalPair> = emptyList(),
    val table: GrammarTable? = null,
    val pt: String = "",
    val en: String = "",
    val glossary: List<Item> = emptyList(),
    val prompt: String = "",
    val hint: String = "",
    val criteria: List<String> = emptyList(),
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
    val questions: List<Question>,
    val writingPrompt: String,
    val source: String,
    val rights: String,
)

data class ReadingLibrary(val intro: String, val texts: List<ReadingText>)

/* ---------------------------------------------------------------------------
 * Repository
 * ------------------------------------------------------------------------- */

object Content {

    private val gson = Gson()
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

    /** Generated clips shipped in assets: text key -> "content/audio/<key>.wav". */
    var audioClips: Map<String, String> = emptyMap()
        private set

    /** Every vocabulary row found anywhere in the course, tagged with its origin. */
    var vocabulary: List<VocabEntry> = emptyList()
        private set

    fun load(context: Context) {
        val assets = context.assets
        index = readJson(assets, "content/course.json")?.let { parseIndex(it) }
            ?: CourseIndex("Fala Brasil", "", emptyList())
        pronunciation = readJson(assets, "content/pronunciation.json")?.let { parsePron(it) }
        music = readJson(assets, "content/music.json")?.let { parseMusic(it) }
        films = readJson(assets, "content/films.json")?.let { parseFilms(it) }
        reading = readJson(assets, "content/reading.json")?.let { parseReading(it) }
        audioClips = parseClips(readJson(assets, "content/audio/manifest.json"))
        vocabulary = collectVocabulary()
    }

    /**
     * Stable clip key: FNV-1a 64-bit over NFC, whitespace-collapsed text.
     * Must stay identical to key_for() in tools/voice/generate.py and
     * keyFor() in web/src/lib/audio.ts.
     */
    fun keyFor(text: String): String {
        val normalized = java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFC)
            .replace(Regex("\\s+"), " ")
            .trim()
        var hash = -3750763034362895579L            // 0xcbf29ce484222325
        for (byte in normalized.toByteArray(Charsets.UTF_8)) {
            hash = hash xor byte.toLong()
            hash *= 1099511628211L                 // 0x100000001b3
        }
        return java.lang.Long.toUnsignedString(hash, 16).padStart(16, '0')
    }

    private fun parseClips(o: JsonObject?): Map<String, String> {
        val clips = try { o?.getAsJsonObject("clips") } catch (e: Exception) { null } ?: return emptyMap()
        val out = HashMap<String, String>()
        clips.keySet().forEach { key ->
            val entry = clips.get(key)
            if (entry != null && entry.isJsonObject) {
                val path = entry.asJsonObject.optString("file")
                if (path.isNotBlank()) out[key] = "content/$path"
            }
        }
        return out
    }

    fun stage(context: Context, ref: StageRef): Stage? {
        stageCache[ref.id]?.let { return it }
        val json = readJson(context.assets, "content/${ref.file}") ?: return null
        val stage = parseStage(json, ref)
        stageCache[ref.id] = stage
        return stage
    }

    private fun readJson(assets: android.content.res.AssetManager, path: String): JsonObject? = try {
        assets.open(path).bufferedReader().use { JsonParser.parseString(it.readText()).asJsonObject }
    } catch (e: Exception) {
        null
    }

    private fun parseIndex(o: JsonObject): CourseIndex {
        val stages = o.getAsJsonArray("stages")?.map { el ->
            val s = el.asJsonObject
            StageRef(
                id = s.optInt("id"),
                level = s.optString("level"),
                title = s.optString("title"),
                blurb = s.optString("blurb"),
                goal = s.optString("goal"),
                file = s.optString("file"),
                status = s.optString("status", "outline"),
            )
        } ?: emptyList()
        return CourseIndex(o.optString("title", "Fala Brasil"), o.optString("subtitle"), stages)
    }

    private fun parseStage(o: JsonObject, ref: StageRef): Stage {
        val lessons = o.getAsJsonArray("lessons")?.map { el ->
            val l = el.asJsonObject
            Lesson(
                id = l.optString("id"),
                title = l.optString("title"),
                type = l.optString("type", "lesson"),
                minutes = l.optInt("minutes", 10),
                objectives = l.strings("objectives"),
                blocks = l.getAsJsonArray("blocks")?.map { b -> parseBlock(b.asJsonObject) } ?: emptyList(),
            )
        } ?: emptyList()
        return Stage(
            id = o.optInt("id", ref.id),
            level = o.optString("level", ref.level),
            title = o.optString("title", ref.title),
            goal = o.optString("goal", ref.goal),
            lessons = lessons,
        )
    }

    private fun parseBlock(o: JsonObject): Block {
        val type = o.optString("type")
        return Block(
            type = type,
            title = o.optString("title"),
            text = o.optString("text"),
            explain = o.optString("explain"),
            note = o.optString("note"),
            items = o.getAsJsonArray("items")?.mapNotNull { el ->
                when {
                    el.isJsonPrimitive -> Item(pt = el.asString)
                    el.isJsonObject -> parseItem(el.asJsonObject)
                    else -> null
                }
            } ?: emptyList(),
            questions = o.getAsJsonArray("questions")?.map { q ->
                val qo = q.asJsonObject
                Question(
                    q = qo.optString("q"),
                    choices = qo.strings("choices"),
                    answer = qo.optInt("answer"),
                    why = qo.optString("why"),
                )
            } ?: emptyList(),
            pairs = o.getAsJsonArray("pairs")?.map { p ->
                val po = p.asJsonObject
                MinimalPair(po.optString("a"), po.optString("b"), po.optString("hint"))
            } ?: emptyList(),
            table = o.getAsJsonObject("table")?.let { t ->
                GrammarTable(
                    head = t.strings("head"),
                    rows = t.getAsJsonArray("rows")?.map { r ->
                        r.asJsonArray.map { cell -> if (cell.isJsonNull) "" else cell.asString }
                    } ?: emptyList(),
                )
            },
            pt = o.optString("pt"),
            en = o.optString("en"),
            glossary = o.getAsJsonArray("glossary")?.mapNotNull { g ->
                if (g.isJsonObject) parseItem(g.asJsonObject) else null
            } ?: emptyList(),
            prompt = o.optString("prompt"),
            hint = o.optString("hint"),
            criteria = o.strings("items").ifEmpty { o.strings("criteria") },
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
    )

    private fun parsePron(o: JsonObject): PronLibrary {
        val sections = o.getAsJsonArray("sections")?.map { s ->
            val so = s.asJsonObject
            PronunciationSection(
                id = so.optString("id"),
                title = so.optString("title"),
                blurb = so.optString("blurb"),
                groups = so.getAsJsonArray("groups")?.map { g ->
                    val go = g.asJsonObject
                    SoundGroup(
                        title = go.optString("title"),
                        rows = go.getAsJsonArray("rows")?.map { parseItem(it.asJsonObject) } ?: emptyList(),
                    )
                } ?: emptyList(),
            )
        } ?: emptyList()
        return PronLibrary(
            intro = o.optString("intro"),
            sections = sections,
            minimalPairs = o.getAsJsonArray("minimalPairs")?.map { p ->
                val po = p.asJsonObject
                MinimalPair(po.optString("a"), po.optString("b"), po.optString("hint"))
            } ?: emptyList(),
        )
    }

    private fun parseMusic(o: JsonObject): MusicLibrary {
        val genres = o.getAsJsonArray("genres")?.mapNotNull { g ->
            if (g.isJsonObject) g.asJsonObject.optString("name") else g.asString
        } ?: emptyList()
        val tracks = o.getAsJsonArray("tracks")?.map { t ->
            val to = t.asJsonObject
            MusicTrack(
                id = to.optString("id"),
                artist = to.optString("artist"),
                song = to.optString("song"),
                year = to.optInt("year"),
                genre = to.optString("genre"),
                difficulty = to.optString("difficulty"),
                tempo = to.optString("tempo"),
                focus = to.optString("focus"),
                note = to.optString("note"),
                contentNote = to.optString("contentNote"),
            )
        } ?: emptyList()
        return MusicLibrary(o.optString("intro"), genres, tracks)
    }

    private fun parseFilms(o: JsonObject): FilmLibrary {
        val method = o.strings("method")
        val films = o.getAsJsonArray("films")?.map { f ->
            val fo = f.asJsonObject
            Film(
                id = fo.optString("id"),
                title = fo.optString("title"),
                titleEn = fo.optString("titleEn"),
                year = fo.optInt("year"),
                genre = fo.optString("genre"),
                difficulty = fo.optString("difficulty"),
                accent = fo.optString("accent"),
                themes = fo.strings("themes"),
                note = fo.optString("note"),
                director = fo.optString("director"),
            )
        } ?: emptyList()
        return FilmLibrary(o.optString("intro"), method, films)
    }

    private fun parseReading(o: JsonObject): ReadingLibrary {
        val texts = o.getAsJsonArray("texts")?.map { t ->
            val to = t.asJsonObject
            ReadingText(
                id = to.optString("id"),
                title = to.optString("title"),
                level = to.optString("level"),
                mode = to.optString("mode"),
                kind = to.optString("kind"),
                minutes = to.optInt("minutes", 5),
                pt = to.optString("pt"),
                en = to.optString("en"),
                glossary = to.getAsJsonArray("glossary")?.mapNotNull { g ->
                    if (g.isJsonObject) parseItem(g.asJsonObject) else null
                } ?: emptyList(),
                notes = to.strings("notes"),
                questions = to.getAsJsonArray("questions")?.map { q ->
                    val qo = q.asJsonObject
                    Question(q = qo.optString("q"), why = qo.optString("a"))
                } ?: emptyList(),
                writingPrompt = to.optString("writingPrompt"),
                source = to.optString("source"),
                rights = to.optString("rights"),
            )
        } ?: emptyList()
        return ReadingLibrary(o.optString("intro"), texts)
    }

    private fun collectVocabulary(): List<VocabEntry> {
        val out = ArrayList<VocabEntry>()
        index.stages.filter { it.isReady }.forEach { ref ->
            val stage = stageCache[ref.id] ?: return@forEach
            stage.lessons.forEach { lesson ->
                lesson.blocks.filter { it.type == "vocab" }.forEach { block ->
                    block.items.forEach { item ->
                        if (item.pt.isNotBlank() && item.en.isNotBlank()) {
                            out.add(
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
        return out
    }

    /** Already-loaded stage, or null when the file is missing. */
    fun stageById(id: Int): Stage? = stageCache[id]

    fun stageCount(id: Int): Int = stageCache[id]?.lessons?.size ?: 0

    fun completedInStage(id: Int, progress: Progress): Int =
        stageCache[id]?.lessons?.count { progress.isComplete(it.id) } ?: 0

    /** Must be called after stage files are loaded for the decks to fill. */
    fun preloadStages(context: Context) {
        index.stages.forEach { ref -> stage(context, ref) }
        vocabulary = collectVocabulary()
    }
}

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

/* --- small defensive helpers ------------------------------------------- */

private fun JsonObject.optString(key: String, fallback: String = ""): String =
    try {
        val el = get(key)
        if (el == null || el.isJsonNull) fallback else el.asString
    } catch (e: Exception) {
        fallback
    }

private fun JsonObject.optInt(key: String, fallback: Int = 0): Int =
    try {
        val el = get(key)
        if (el == null || el.isJsonNull) fallback else el.asInt
    } catch (e: Exception) {
        fallback
    }

private fun JsonObject.strings(key: String): List<String> =
    try {
        getAsJsonArray(key)?.mapNotNull { if (it.isJsonNull) null else it.asString } ?: emptyList()
    } catch (e: Exception) {
        emptyList()
    }
