package br.com.falabrasil.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.Calendar

/**
 * Local progress: completed lessons, daily streak and a light SM-2 scheduler
 * for the vocabulary deck.
 */
class Progress(context: Context) {

    private val prefs = context.getSharedPreferences("fala_brasil", Context.MODE_PRIVATE)
    private val gson = Gson()

    /* --- lessons ------------------------------------------------------- */

    fun completedLessons(): Set<String> {
        val raw = prefs.getString(KEY_DONE, null) ?: return emptySet()
        return try {
            gson.fromJson<Set<String>>(raw, object : TypeToken<Set<String>>() {}.type) ?: emptySet()
        } catch (e: Exception) {
            emptySet()
        }
    }

    fun isComplete(lessonId: String): Boolean = completedLessons().contains(lessonId)

    fun markComplete(lessonId: String) {
        val done = completedLessons().toMutableSet()
        if (!done.add(lessonId)) return
        prefs.edit().putString(KEY_DONE, gson.toJson(done)).apply()
        touchDay()
        addMinutes(12)
    }

    /* --- streak / study time ------------------------------------------- */

    private fun today(): String {
        val c = Calendar.getInstance()
        return "${c.get(Calendar.YEAR)}-${c.get(Calendar.MONTH) + 1}-${c.get(Calendar.DAY_OF_MONTH)}"
    }

    private fun touchDay() {
        val last = prefs.getString(KEY_LAST_DAY, null)
        val streak = prefs.getInt(KEY_STREAK, 0)
        val today = today()
        if (last == today) return
        val newStreak = if (last == yesterday()) streak + 1 else 1
        prefs.edit()
            .putString(KEY_LAST_DAY, today)
            .putInt(KEY_STREAK, newStreak)
            .apply()
    }

    private fun yesterday(): String {
        val c = Calendar.getInstance()
        c.add(Calendar.DAY_OF_YEAR, -1)
        return "${c.get(Calendar.YEAR)}-${c.get(Calendar.MONTH) + 1}-${c.get(Calendar.DAY_OF_MONTH)}"
    }

    fun streak(): Int = prefs.getInt(KEY_STREAK, 0)

    fun minutes(): Int = prefs.getInt(KEY_MINUTES, 0)

    fun addMinutes(value: Int) {
        prefs.edit().putInt(KEY_MINUTES, minutes() + value).apply()
    }

    fun goalMinutes(): Int = prefs.getInt(KEY_GOAL, 15)

    fun setGoalMinutes(value: Int) {
        prefs.edit().putInt(KEY_GOAL, value.coerceIn(5, 120)).apply()
    }

    /* --- vocabulary scheduling ----------------------------------------- */

    data class Card(val key: String, val interval: Int = 0, val ease: Double = 2.5, val due: Long = 0L, val reps: Int = 0)

    fun cards(): Map<String, Card> {
        val raw = prefs.getString(KEY_CARDS, null) ?: return emptyMap()
        return try {
            gson.fromJson<Map<String, Card>>(raw, object : TypeToken<Map<String, Card>>() {}.type)
                ?: emptyMap()
        } catch (e: Exception) {
            emptyMap()
        }
    }

    fun dueCards(limit: Int = 20): List<String> {
        val now = System.currentTimeMillis()
        val known = cards()
        return Content.vocabulary
            .map { it.key }
            .filter { key ->
                val card = known[key]
                card == null || card.due <= now
            }
            .take(limit)
    }

    /** quality: 0 = again, 1 = hard, 2 = good, 3 = easy */
    fun grade(key: String, quality: Int) {
        val all = cards().toMutableMap()
        val card = all[key] ?: Card(key = key)
        var ease = card.ease
        var interval = card.interval
        when (quality) {
            0 -> { interval = 0; ease = (ease - 0.2).coerceAtLeast(1.3) }
            1 -> { interval = if (interval == 0) 1 else maxOf(1, (interval * 1.2).toInt()); ease = (ease - 0.15).coerceAtLeast(1.3) }
            2 -> { interval = if (interval == 0) 1 else (interval * ease).toInt().coerceAtLeast(1) }
            else -> { interval = if (interval == 0) 2 else (interval * ease * 1.3).toInt().coerceAtLeast(2); ease += 0.15 }
        }
        val due = System.currentTimeMillis() + interval.toLong() * 24L * 60L * 60L * 1000L
        all[key] = Card(key = key, interval = interval, ease = ease, due = due, reps = card.reps + 1)
        prefs.edit().putString(KEY_CARDS, gson.toJson(all)).apply()
        addMinutes(1)
    }

    fun learnedCount(): Int = cards().size

    /* --- writing drafts ------------------------------------------------- */

    fun saveDraft(lessonId: String, text: String) {
        prefs.edit().putString("draft_$lessonId", text).apply()
    }

    fun draft(lessonId: String): String = prefs.getString("draft_$lessonId", "") ?: ""

    private companion object {
        const val KEY_DONE = "done_lessons"
        const val KEY_STREAK = "streak"
        const val KEY_LAST_DAY = "last_day"
        const val KEY_MINUTES = "minutes"
        const val KEY_GOAL = "goal_minutes"
        const val KEY_CARDS = "cards"
    }
}
