package com.umaimafawad711.fitnessposecoach.data

import android.content.Context
import android.content.SharedPreferences
import androidx.appcompat.app.AppCompatDelegate

class UserPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /** Null until the user answered onboarding. */
    var userName: String?
        get() = prefs.getString(KEY_NAME, null)?.takeIf { it.isNotBlank() }
        set(value) {
            prefs.edit().putString(KEY_NAME, value?.trim()?.take(MAX_NAME_LENGTH)).apply()
        }

    val displayName: String
        get() = userName ?: DEFAULT_NAME

    /** Reps per day, for every exercise except the plank. */
    var dailyTarget: Int
        get() = prefs.getInt(KEY_TARGET, DEFAULT_TARGET).coerceIn(MIN_TARGET, MAX_TARGET)
        set(value) {
            prefs.edit().putInt(KEY_TARGET, value.coerceIn(MIN_TARGET, MAX_TARGET)).apply()
        }

    /** Seconds of plank per day: the plank is timed, so it cannot share the reps target. */
    var plankTargetSeconds: Int
        get() = prefs.getInt(KEY_PLANK_TARGET, DEFAULT_PLANK_TARGET)
            .coerceIn(MIN_PLANK_TARGET, MAX_PLANK_TARGET)
        set(value) {
            prefs.edit()
                .putInt(KEY_PLANK_TARGET, value.coerceIn(MIN_PLANK_TARGET, MAX_PLANK_TARGET))
                .apply()
        }

    /** One of the AppCompatDelegate.MODE_NIGHT_* constants. */
    var themeMode: Int
        get() = prefs.getInt(KEY_THEME, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        set(value) {
            prefs.edit().putInt(KEY_THEME, value).apply()
        }
    /** Voice coach on/off. */
    var voiceEnabled: Boolean
        get() = prefs.getBoolean(KEY_VOICE, true)
        set(value) {
            prefs.edit().putBoolean(KEY_VOICE, value).apply()
        }
    companion object {
        const val FILE = "user_prefs"
        const val DEFAULT_NAME = "Champ"
        const val DEFAULT_TARGET = 50
        const val MIN_TARGET = 1
        const val MAX_TARGET = 1000
        const val DEFAULT_PLANK_TARGET = 60
        const val MIN_PLANK_TARGET = 10
        const val MAX_PLANK_TARGET = 900
        const val MAX_NAME_LENGTH = 30

        private const val KEY_NAME = "user_name"
        private const val KEY_TARGET = "daily_target"
        private const val KEY_PLANK_TARGET = "plank_target_seconds"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_VOICE = "voice_enabled"
    }
}