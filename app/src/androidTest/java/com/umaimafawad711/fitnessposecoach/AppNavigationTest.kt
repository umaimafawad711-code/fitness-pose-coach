package com.umaimafawad711.fitnessposecoach

import android.content.Context
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.umaimafawad711.fitnessposecoach.data.UserPreferences
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppNavigationTest {

    @Before
    fun setUp() {
        // A saved name skips onboarding, so the app opens on Home.
        UserPreferences(ApplicationProvider.getApplicationContext<Context>()).userName = "Tester"
    }

    @Test
    fun bottomNav_switchesBetweenTabs() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.rvExercises)).check(matches(isDisplayed()))

            onView(withText("History")).perform(click())
            onView(withText("History and progress")).check(matches(isDisplayed()))

            onView(withText("Settings")).perform(click())
            onView(withText("Voice coach")).check(matches(isDisplayed()))

            onView(withText("Home")).perform(click())
            onView(withId(R.id.rvExercises)).check(matches(isDisplayed()))
        }
    }
}