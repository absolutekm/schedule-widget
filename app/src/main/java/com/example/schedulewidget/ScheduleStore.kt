package com.example.schedulewidget

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Lesson(
    val n: Int,
    val start: String,
    val end: String,
    val room: String,
    val subject: String
)

object ScheduleStore {
    private const val PREFS = "schedule_prefs"
    private const val KEY = "schedule_json"

    private val defaults: Map<String, List<Lesson>> = mapOf(
        "mon" to listOf(
            Lesson(1, "08:00", "08:40", "42", "Разговоры о важном 9А"),
            Lesson(2, "08:55", "09:35", "55", "Русский язык"),
            Lesson(3, "09:55", "10:35", "55", "Литература"),
            Lesson(4, "10:45", "11:25", "31", "Английский язык"),
            Lesson(5, "11:40", "12:20", "спортзал", "ОБЖ"),
            Lesson(6, "12:40", "13:20", "32", "История"),
            Lesson(7, "13:30", "14:10", "35", "Алгебра"),
            Lesson(8, "14:20", "15:00", "спортзал", "Физкультура")
        ),
        "tue" to listOf(
            Lesson(1, "08:00", "08:40", "", "Доп. русский язык"),
            Lesson(2, "08:55", "09:35", "27", "Физика"),
            Lesson(3, "09:55", "10:35", "35", "Алгебра"),
            Lesson(4, "10:45", "11:25", "35", "Геометрия"),
            Lesson(5, "11:40", "12:20", "42", "Биология"),
            Lesson(6, "12:40", "13:20", "47", "Химия")
        ),
        "wed" to listOf(
            Lesson(1, "08:00", "08:40", "35", "Алгебра"),
            Lesson(2, "08:55", "09:35", "21", "Труд (технология)"),
            Lesson(3, "09:55", "10:35", "32", "Обществознание"),
            Lesson(4, "10:45", "11:25", "31", "Английский язык"),
            Lesson(5, "11:40", "12:20", "55", "Информатика"),
            Lesson(6, "12:40", "13:20", "55", "Русский язык"),
            Lesson(7, "13:30", "14:10", "55", "Литература")
        ),
        "thu" to listOf(
            Lesson(1, "08:00", "08:40", "42", "Россия — Мои горизонты 9А"),
            Lesson(2, "08:55", "09:35", "27", "Физика"),
            Lesson(3, "09:55", "10:35", "42", "Биология"),
            Lesson(4, "10:45", "11:25", "47", "Химия"),
            Lesson(5, "11:40", "12:20", "32", "История"),
            Lesson(6, "12:40", "13:20", "35", "Вероятность и статистика"),
            Lesson(7, "13:30", "14:10", "31", "Английский язык"),
            Lesson(8, "14:20", "15:00", "55", "География")
        ),
        "fri" to listOf(
            Lesson(1, "08:00", "08:40", "55", "География"),
            Lesson(2, "08:55", "09:35", "35", "Геометрия"),
            Lesson(3, "09:55", "10:35", "44", "Русский язык"),
            Lesson(4, "10:45", "11:25", "спортзал", "Физкультура"),
            Lesson(5, "11:40", "12:20", "27", "Физика"),
            Lesson(6, "12:40", "13:20", "44", "Литература"),
            Lesson(7, "13:30", "14:30", "44", "Доп. русский язык"),
            Lesson(8, "14:30", "15:20", "32", "Доп. обществознание")
        ),
        "sat" to emptyList(),
        "sun" to emptyList()
    )

    private fun toJson(map: Map<String, List<Lesson>>): String {
        val root = JSONObject()
        for ((day, list) in map) {
            val arr = JSONArray()
            for (l in list) {
                arr.put(JSONObject().apply {
                    put("n", l.n); put("start", l.start); put("end", l.end)
                    put("room", l.room); put("subject", l.subject)
                })
            }
            root.put(day, arr)
        }
        return root.toString()
    }

    private fun fromJson(s: String): Map<String, List<Lesson>> {
        val root = JSONObject(s)
        val map = mutableMapOf<String, List<Lesson>>()
        for (day in listOf("mon","tue","wed","thu","fri","sat","sun")) {
            val arr = root.optJSONArray(day) ?: JSONArray()
            val list = mutableListOf<Lesson>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(Lesson(
                    o.optInt("n", i + 1),
                    o.optString("start"), o.optString("end"),
                    o.optString("room"), o.optString("subject")
                ))
            }
            map[day] = list
        }
        return map
    }

    fun getAll(ctx: Context): Map<String, List<Lesson>> {
        val sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = sp.getString(KEY, null)
        return if (raw != null) {
            try { fromJson(raw) } catch (e: Exception) { defaults }
        } else defaults
    }

    fun saveAll(ctx: Context, map: Map<String, List<Lesson>>) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, toJson(map)).apply()
    }
}