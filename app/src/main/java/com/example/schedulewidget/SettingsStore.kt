package com.example.schedulewidget

import android.content.Context

object SettingsStore {
    private const val PREFS = "settings_prefs"
    private const val KEY_API = "api_key"

    fun getApiKey(ctx: Context): String =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_API, "") ?: ""

    fun setApiKey(ctx: Context, key: String) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_API, key).apply()
    }
}