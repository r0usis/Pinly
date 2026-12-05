package com.example.widgetsapp

import android.content.Context
import android.graphics.Color
import java.time.LocalDate

data class NoteConfig(
    val title: String,
    val text: String,
    val bgColor: Int,
    val textColor: Int,
    val textSizeSp: Int,
    val bgAlphaPercent: Int,
)

data class CountdownConfig(
    val title: String,
    val targetDate: LocalDate,
    val bgColor: Int,
    val textColor: Int,
    val bgAlphaPercent: Int,
)

object WidgetStore {
    private const val FILE = "widgets"

    val BG_COLORS = intArrayOf(
        Color.parseColor("#FFF59D"), Color.parseColor("#A5D6A7"), Color.parseColor("#F48FB1"),
        Color.parseColor("#90CAF9"), Color.parseColor("#CE93D8"), Color.parseColor("#FFFFFF"),
        Color.parseColor("#263238"), Color.parseColor("#000000"),
    )
    val TEXT_COLORS = intArrayOf(
        Color.parseColor("#212121"), Color.parseColor("#FFFFFF"), Color.parseColor("#0D47A1"),
        Color.parseColor("#B71C1C"), Color.parseColor("#1B5E20"),
    )

    private fun prefs(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun loadNote(context: Context, id: Int): NoteConfig {
        val p = prefs(context)
        return NoteConfig(
            title = p.getString("note_${id}_title", "") ?: "",
            text = p.getString("note_${id}_text", "") ?: "",
            bgColor = p.getInt("note_${id}_bg", BG_COLORS[0]),
            textColor = p.getInt("note_${id}_fg", TEXT_COLORS[0]),
            textSizeSp = p.getInt("note_${id}_size", 14),
            bgAlphaPercent = p.getInt("note_${id}_alpha", 100),
        )
    }

    fun saveNote(context: Context, id: Int, c: NoteConfig) {
        prefs(context).edit()
            .putString("note_${id}_title", c.title)
            .putString("note_${id}_text", c.text)
            .putInt("note_${id}_bg", c.bgColor)
            .putInt("note_${id}_fg", c.textColor)
            .putInt("note_${id}_size", c.textSizeSp)
            .putInt("note_${id}_alpha", c.bgAlphaPercent)
            .apply()
    }

    fun loadCountdown(context: Context, id: Int): CountdownConfig {
        val p = prefs(context)
        val date = p.getString("cd_${id}_date", null)?.let { LocalDate.parse(it) } ?: LocalDate.now().plusDays(7)
        return CountdownConfig(
            title = p.getString("cd_${id}_title", null) ?: context.getString(R.string.default_countdown_title),
            targetDate = date,
            bgColor = p.getInt("cd_${id}_bg", BG_COLORS[3]),
            textColor = p.getInt("cd_${id}_fg", TEXT_COLORS[0]),
            bgAlphaPercent = p.getInt("cd_${id}_alpha", 100),
        )
    }

    fun saveCountdown(context: Context, id: Int, c: CountdownConfig) {
        prefs(context).edit()
            .putString("cd_${id}_title", c.title)
            .putString("cd_${id}_date", c.targetDate.toString())
            .putInt("cd_${id}_bg", c.bgColor)
            .putInt("cd_${id}_fg", c.textColor)
            .putInt("cd_${id}_alpha", c.bgAlphaPercent)
            .apply()
    }

    fun delete(context: Context, id: Int) {
        val e = prefs(context).edit()
        for (k in prefs(context).all.keys) {
            if (k.startsWith("note_${id}_") || k.startsWith("cd_${id}_")) e.remove(k)
        }
        e.apply()
    }
}
