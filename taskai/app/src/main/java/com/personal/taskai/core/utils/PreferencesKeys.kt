package com.personal.taskai.core.utils

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

object PreferencesKeys {
    val MODEL_PATH = stringPreferencesKey("local_model_path")
    val MORNING_SUMMARY_TIME = stringPreferencesKey("morning_summary_time")
    val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    val HABIT_REMINDERS_ENABLED = booleanPreferencesKey("habit_reminders_enabled")
    val AI_LANGUAGE = stringPreferencesKey("ai_language")
    val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
}
