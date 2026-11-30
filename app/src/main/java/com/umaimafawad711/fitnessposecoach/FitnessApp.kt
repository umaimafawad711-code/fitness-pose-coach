package com.umaimafawad711.fitnessposecoach

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.umaimafawad711.fitnessposecoach.data.UserPreferences
import com.umaimafawad711.fitnessposecoach.data.local.AppDatabase
import com.umaimafawad711.fitnessposecoach.data.repository.WorkoutRepository

class FitnessApp : Application() {

    val userPreferences: UserPreferences by lazy { UserPreferences(this) }
    val database: AppDatabase by lazy { AppDatabase.get(this) }
    val repository: WorkoutRepository by lazy { WorkoutRepository(database.workoutDao()) }

    override fun onCreate() {
        super.onCreate()
        // Before any activity exists, so the saved theme is used from the very first frame.
        AppCompatDelegate.setDefaultNightMode(userPreferences.themeMode)
    }
}