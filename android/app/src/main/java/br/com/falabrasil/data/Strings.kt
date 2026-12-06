package br.com.falabrasil.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.gson.JsonParser

enum class Lang { EN, PT }

/**
 * Interface strings. The lessons are Portuguese; the *interface* starts in
 * English and switches only when the learner chooses Portuguese in Settings.
 *
 * The dictionary lives in content/ui-strings.json so the web app and the
 * Android app cannot drift apart.
 */
object Strings {

    private const val PREFS = "fala_brasil"
    private const val KEY = "ui_lang"

    private var prefs: SharedPreferences? = null
    private var table: Map<String, Pair<String, String>> = emptyMap()

    var lang by mutableStateOf(Lang.EN)
        private set

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        lang = if (prefs?.getString(KEY, "en") == "pt") Lang.PT else Lang.EN
        table = read(context)
    }

    fun setLang(context: Context, next: Lang) {
        lang = next
        prefs?.edit()?.putString(KEY, if (next == Lang.PT) "pt" else "en")?.apply()
    }

    /** Look up a string, interpolating {name} placeholders. */
    fun s(key: String, vararg vars: Pair<String, Any>): String {
        val entry = table[key]
        var text = when {
            entry == null -> key
            lang == Lang.PT -> entry.second
            else -> entry.first
        }
        for ((name, value) in vars) text = text.replace("{$name}", value.toString())
        return text
    }

    /** Localised label for a lesson type, falling back to the raw value. */
    fun lessonType(type: String): String {
        val key = "type.$type"
        return if (table.containsKey(key)) s(key) else type
    }

    private fun read(context: Context): Map<String, Pair<String, String>> = try {
        val text = context.assets.open("content/ui-strings.json").bufferedReader().use { it.readText() }
        val root = JsonParser.parseString(text).asJsonObject
        root.entrySet().mapNotNull { (key, value) ->
            val entry = value.takeIf { it.isJsonObject }?.asJsonObject ?: return@mapNotNull null
            val en = entry.get("en")?.takeIf { !it.isJsonNull }?.asString ?: return@mapNotNull null
            val pt = entry.get("pt")?.takeIf { !it.isJsonNull }?.asString ?: en
            key to (en to pt)
        }.toMap()
    } catch (e: Exception) {
        emptyMap()
    }
}
