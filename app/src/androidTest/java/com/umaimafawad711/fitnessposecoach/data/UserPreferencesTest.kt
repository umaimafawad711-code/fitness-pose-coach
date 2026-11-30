package com.umaimafawad711.fitnessposecoach.data

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UserPreferencesTest {

    private lateinit var prefs: UserPreferences

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences(UserPreferences.FILE, Context.MODE_PRIVATE).edit().clear().commit()
        prefs = UserPreferences(context)
    }

    @Test
    fun freshInstall_hasNoNameAndDefaultTarget() {
        assertNull(prefs.userName)
        assertEquals(UserPreferences.DEFAULT_NAME, prefs.displayName)
        assertEquals(50, prefs.dailyTarget)
        assertEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, prefs.themeMode)
    }

    @Test
    fun name_isTrimmedAndLimited() {
        prefs.userName = "  Sam  "
        assertEquals("Sam", prefs.userName)
        prefs.userName = "x".repeat(100)
        assertEquals(UserPreferences.MAX_NAME_LENGTH, prefs.userName!!.length)
    }

    @Test
    fun blankName_countsAsNotSet() {
        prefs.userName = "   "
        assertNull(prefs.userName)
    }

    @Test
    fun target_isClampedToValidRange() {
        prefs.dailyTarget = 0
        assertEquals(UserPreferences.MIN_TARGET, prefs.dailyTarget)
        prefs.dailyTarget = 99_999
        assertEquals(UserPreferences.MAX_TARGET, prefs.dailyTarget)
        prefs.dailyTarget = 120
        assertEquals(120, prefs.dailyTarget)
    }

    @Test
    fun themeMode_isPersisted() {
        prefs.themeMode = AppCompatDelegate.MODE_NIGHT_YES
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES, UserPreferences(
            ApplicationProvider.getApplicationContext()
        ).themeMode)
    }
    @Test
    fun voice_isOnByDefault_andPersisted() {
        assertEquals(true, prefs.voiceEnabled)
        prefs.voiceEnabled = false
        assertEquals(false, prefs.voiceEnabled)
    }

    @Test
    fun plankTarget_defaultsTo60_andIsClamped() {
        assertEquals(60, prefs.plankTargetSeconds)
        prefs.plankTargetSeconds = 1
        assertEquals(UserPreferences.MIN_PLANK_TARGET, prefs.plankTargetSeconds)
        prefs.plankTargetSeconds = 99_999
        assertEquals(UserPreferences.MAX_PLANK_TARGET, prefs.plankTargetSeconds)
        prefs.plankTargetSeconds = 90
        assertEquals(90, prefs.plankTargetSeconds)
    }
}