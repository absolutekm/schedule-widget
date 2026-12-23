package com.example.schedulewidget

import android.content.Context
import java.util.Calendar

object ScheduleData {

    private fun dayKey(cal: Calendar): String = when (cal.get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> "mon"
        Calendar.TUESDAY -> "tue"
        Calendar.WEDNESDAY -> "wed"
        Calendar.THURSDAY -> "thu"
        Calendar.FRIDAY -> "fri"
        Calendar.SATURDAY -> "sat"
        else -> "sun"
    }

    fun toMin(t: String): Int {
        val p = t.split(":")
        if (p.size < 2) return 0
        return p[0].toInt() * 60 + p[1].toInt()
    }

    fun nowMin(): Int {
        val c = Calendar.getInstance()
        return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
    }

    fun fmtTimer(min: Int): String {
        if (min <= 0) return "0:00"
        val h = min / 60
        val m = min % 60
        val s = 60 - Calendar.getInstance().get(Calendar.SECOND)
        return if (h > 0) "${h} ч ${m} мин" else "$m:${s.toString().padStart(2, '0')}"
    }

    fun minsToNextSchool(ctx: Context): Int? {
        val all = ScheduleStore.getAll(ctx)
        val cal = Calendar.getInstance()
        val now = nowMin()
        for (off in 0..14) {
            val c = cal.clone() as Calendar
            c.add(Calendar.DAY_OF_YEAR, off)
            val list = all[dayKey(c)] ?: emptyList()
            if (list.isEmpty()) continue
            val first = toMin(list.first().start)
            if (off == 0 && now >= first) continue
            return if (off == 0) first - now else off * 1440 + (first - now)
        }
        return null
    }

    data class State(
        val cssClass: String,
        val statusLabel: String,
        val bigTitle: String,
        val subLine: String,
        val timerNum: String,
        val timerLabel: String,
        val dayLine: String,
        val clock: String
    )

    fun currentState(ctx: Context): State {
        val all = ScheduleStore.getAll(ctx)
        val cal = Calendar.getInstance()
        val now = nowMin()
        val list = all[dayKey(cal)] ?: emptyList()

        val dayNames = mapOf(
            "mon" to "Понедельник", "tue" to "Вторник", "wed" to "Среда",
            "thu" to "Четверг", "fri" to "Пятница", "sat" to "Суббота", "sun" to "Воскресенье"
        )
        val months = listOf("января","февраля","марта","апреля","мая","июня",
            "июля","августа","сентября","октября","ноября","декабря")
        val clock = "%02d:%02d".format(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
        val dayLine = "${dayNames[dayKey(cal)]}, ${cal.get(Calendar.DAY_OF_MONTH)} ${months[cal.get(Calendar.MONTH)]}"

        if (list.isEmpty()) {
            val next = minsToNextSchool(ctx)
            val timer = when {
                next == null -> ""
                next >= 1440 -> "${next / 1440} дн ${(next / 60) % 24} ч"
                else -> "${next / 60} ч ${next % 60} мин"
            }
            return State("weekend", "Выходные", "Школа не сегодня",
                "Отдыхай — рюкзак можно не трогать.", timer, "до школы", dayLine, clock)
        }

        val first = list.first()
        val last = list.last()
        val cur = list.firstOrNull { now >= toMin(it.start) && now <= toMin(it.end) }

        if (now < toMin(first.start)) {
            return State("idle", "Ещё дома", first.subject,
                "старт в ${first.start}" + if (first.room.isNotEmpty()) " · каб. ${first.room}" else "",
                fmtTimer(toMin(first.start) - now), "до начала", dayLine, clock)
        }

        if (cur != null) {
            val isLast = cur.n == last.n
            return State("now",
                if (isLast) "Последний урок" else "Урок ${cur.n} · сейчас",
                cur.subject,
                "${cur.start}–${cur.end}" + if (cur.room.isNotEmpty()) " · каб. ${cur.room}" else "",
                fmtTimer(toMin(cur.end) - now),
                if (isLast) "до дома" else "до звонка", dayLine, clock)
        }

        if (now > toMin(last.end)) {
            val next = minsToNextSchool(ctx)
            val timer = when {
                next == null -> ""
                next >= 1440 -> "${next / 1440} дн ${(next / 60) % 24} ч"
                else -> "${next / 60} ч ${next % 60} мин"
            }
            return State("home", "Ура, домой!", "Школа закончилась",
                "последняя пара: ${last.subject} · ${last.end}", timer, "до школы", dayLine, clock)
        }

        val nextL = list.firstOrNull { toMin(it.start) > now }
        return if (nextL != null) {
            State("idle", "Ура, перемена!", nextL.subject,
                "дальше в ${nextL.start}" + if (nextL.room.isNotEmpty()) " · каб. ${nextL.room}" else "",
                fmtTimer(toMin(nextL.start) - now), "до конца перемены", dayLine, clock)
        } else {
            State("off", "…", "—", "", "", "", dayLine, clock)
        }
    }
}