package com.example.schedulewidget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews

class ScheduleWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        for (id in ids) updateWidget(ctx, mgr, id)
    }

    override fun onEnabled(ctx: Context) {
        startTicker(ctx)
    }

    override fun onDisabled(ctx: Context) {
        stopTicker(ctx)
    }

    override fun onReceive(ctx: Context, intent: Intent) {
        super.onReceive(ctx, intent)
        if (intent.action == ACTION_TICK) {
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, ScheduleWidgetProvider::class.java))
            for (id in ids) updateWidget(ctx, mgr, id)
        }
    }

    private fun updateWidget(ctx: Context, mgr: AppWidgetManager, id: Int) {
        val st = ScheduleData.currentState(ctx)
        val v = RemoteViews(ctx.packageName, R.layout.widget_schedule)

        v.setTextViewText(R.id.dayLine, st.dayLine)
        v.setTextViewText(R.id.clock, st.clock)
        v.setTextViewText(R.id.stLabel, st.statusLabel)
        v.setTextViewText(R.id.bigTitle, st.bigTitle)
        v.setTextViewText(R.id.subLine, st.subLine)
        v.setTextViewText(R.id.timerNum, st.timerNum)
        v.setTextViewText(R.id.timerLabel, st.timerLabel)

        val accent = when (st.cssClass) {
            "now" -> Color.parseColor("#3FB950")
            "idle" -> Color.parseColor("#5B9DFF")
            "home" -> Color.parseColor("#FF7B72")
            "weekend" -> Color.parseColor("#B98BFF")
            else -> Color.parseColor("#E3B341")
        }
        v.setInt(R.id.accentBar, "setBackgroundColor", accent)
        v.setTextColor(R.id.timerNum, accent)

        mgr.updateAppWidget(id, v)
    }

    private fun startTicker(ctx: Context) {
        val pi = android.app.PendingIntent.getBroadcast(
            ctx, 0,
            Intent(ctx, ScheduleWidgetProvider::class.java).setAction(ACTION_TICK),
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
        am.setRepeating(
            android.app.AlarmManager.RTC,
            System.currentTimeMillis() + 1000,
            15000, pi
        )
    }

    private fun stopTicker(ctx: Context) {
        val pi = android.app.PendingIntent.getBroadcast(
            ctx, 0,
            Intent(ctx, ScheduleWidgetProvider::class.java).setAction(ACTION_TICK),
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
        am.cancel(pi)
    }

    companion object {
        const val ACTION_TICK = "com.example.schedulewidget.TICK"
    }
}