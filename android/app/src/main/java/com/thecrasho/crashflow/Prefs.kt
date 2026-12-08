package com.thecrasho.crashflow

import android.content.Context

class Prefs(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("crash_flow", Context.MODE_PRIVATE)

    var apiKey: String
        get() = sp.getString(KEY_API, "")?.trim().orEmpty()
        set(value) = sp.edit().putString(KEY_API, value.trim()).apply()

    var polish: Boolean
        get() = sp.getBoolean(KEY_POLISH, false)
        set(value) = sp.edit().putBoolean(KEY_POLISH, value).apply()

    fun hasApiKey(): Boolean = apiKey.isNotBlank()

    companion object {
        private const val KEY_API = "api_key"
        private const val KEY_POLISH = "polish"
    }
}
