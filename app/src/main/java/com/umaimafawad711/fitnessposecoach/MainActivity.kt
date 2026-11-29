package com.umaimafawad711.fitnessposecoach

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHostFragment.navController
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNav)

        // Link BottomNavigationView with NavController
        bottomNav.setupWithNavController(navController)

        // Hide BottomNavigationView on specific screens
        navController.addOnDestinationChangedListener { _, destination, _ ->
            when (destination.id) {
                R.id.onboardingScreen, R.id.cameraScreen, R.id.summaryScreen -> {
                    bottomNav.visibility = View.GONE
                }
                else -> {
                    bottomNav.visibility = View.VISIBLE
                }
            }
        }

        // Check if user already has a name saved. If yes, skip Onboarding.
        val prefs = (application as FitnessApp).userPreferences
        if (prefs.userName != null && navController.currentDestination?.id == R.id.onboardingScreen) {
            navController.navigate(R.id.action_onboarding_to_home)
        }
    }
}