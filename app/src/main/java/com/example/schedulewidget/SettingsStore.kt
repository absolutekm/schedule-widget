package com.example.schedulewidget

import android.content.Context

object SettingsStore {
    private const val PREFS = "settings_prefs"
    private const val KEY_API = "api_key"
    private const val KEY_NOTIFY = "notify_enabled"

    fun getApiKey(ctx: Context): String =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_API, "") ?: ""

    fun setApiKey(ctx: Context, key: String) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_API, key).apply()
    }

    fun isNotifyEnabled(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_NOTIFY, true)

    fun setNotifyEnabled(ctx: Context, enabled: Boolean) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_NOTIFY, enabled).apply()
        if (enabled) NotifyReceiver.scheduleNext(ctx)
    }
}