package com.example.schedulewidget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.util.Calendar

class NotifyReceiver : BroadcastReceiver() {

    override fun onReceive(ctx: Context, intent: Intent) {
        if (SettingsStore.isNotifyEnabled(ctx)) checkAndNotify(ctx)
        scheduleNext(ctx)
    }

    companion object {
        const val ACTION = "com.example.schedulewidget.NOTIFY_TICK"

        private val notifiedStart = mutableSetOf<String>()
        private val notifiedEnd = mutableSetOf<String>()

        fun scheduleNext(ctx: Context) {
            val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pi = PendingIntent.getBroadcast(ctx, 1,
                Intent(ctx, NotifyReceiver::class.java).setAction(ACTION),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            am.set(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + 60000, pi)
        }

        fun checkAndNotify(ctx: Context) {
            if (!SettingsStore.isNotifyEnabled(ctx)) return
            val all = ScheduleStore.getAll(ctx)
            val cal = Calendar.getInstance()
            val dayKey = when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> "mon"
                Calendar.TUESDAY -> "tue"
                Calendar.WEDNESDAY -> "wed"
                Calendar.THURSDAY -> "thu"
                Calendar.FRIDAY -> "fri"
                Calendar.SATURDAY -> "sat"
                else -> "sun"
            }
            val list = all[dayKey] ?: return
            if (list.isEmpty()) return

            val now = ScheduleData.nowMin()

            for (l in list) {
                val s = ScheduleData.toMin(l.start)
                val e = ScheduleData.toMin(l.end)

                val keyStart = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}-${l.n}-start"
                if (now in s..(s + 1) && keyStart !in notifiedStart) {
                    notifiedStart.add(keyStart)
                    NotificationHelper.notify(ctx, 1000 + l.n,
                        "Идёт урок: ${l.subject}",
                        "${l.start}–${l.end}" + if (l.room.isNotEmpty()) " · каб. ${l.room}" else "")
                }

                val keyEnd = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}-${l.n}-end"
                if (now in (e - 5)..(e - 4) && keyEnd !in notifiedEnd) {
                    notifiedEnd.add(keyEnd)
                    NotificationHelper.notify(ctx, 2000 + l.n,
                        "Через 5 минут звонок",
                        "${l.subject} заканчивается в ${l.end}")
                }
            }

            val next = list.firstOrNull { ScheduleData.toMin(it.start) > now }
            if (next != null) {
                val wait = ScheduleData.toMin(next.start) - now
                val keyNext = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}-${next.n}-next"
                if (wait in 4..6 && keyNext !in notifiedStart) {
                    notifiedStart.add(keyNext)
                    NotificationHelper.notify(ctx, 3000 + next.n,
                        "Через 5 минут урок",
                        "${next.subject} в ${next.start}" +
                                if (next.room.isNotEmpty()) " · каб. ${next.room}" else "")
                }
            }
        }
    }
}