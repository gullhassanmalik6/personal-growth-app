package com.ghm.personalgrowth.Activities

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.navigation.NavOptions
import androidx.navigation.fragment.NavHostFragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.Fragment.HomeFragment
import com.ghm.personalgrowth.R

class MainActivity : AppCompatActivity() {
    private lateinit var bottomNavigationView: BottomNavigationView
    private var adjustingNav = false

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* user choice respected */ }

    private val activityRecognitionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startStepCountingIfPossible()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        bottomNavigationView = findViewById(R.id.bottom_navigation)

        val navHostFragment =
            supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHostFragment.navController
        val graph = navController.navInflater.inflate(R.navigation.nav_graph)
        if (getSharedPreferences(HomeFragment.PREFS, MODE_PRIVATE).getBoolean("completed", false)) {
            graph.setStartDestination(R.id.mainhomeFragment)
        }
        navController.graph = graph

        navController.addOnDestinationChangedListener { _, destination, _ ->
            val tabId = tabFor(destination.id)
            bottomNavigationView.visibility = if (tabId == null) View.GONE else View.VISIBLE
            if (tabId != null && bottomNavigationView.selectedItemId != tabId) {
                adjustingNav = true
                bottomNavigationView.selectedItemId = tabId
                adjustingNav = false
            }
        }

        requestNotificationPermissionIfNeeded()
        requestActivityRecognitionIfNeeded()
        setupBottomNav(navController)
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun requestActivityRecognitionIfNeeded() {
        val app = application as MyApp
        if (!app.stepCounterHelper.isStepCounterAvailable()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                startStepCountingIfPossible()
            } else {
                activityRecognitionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
            }
        } else {
            startStepCountingIfPossible()
        }
    }

    private fun startStepCountingIfPossible() {
        val app = application as MyApp
        if (app.stepCounterHelper.isStepCounterAvailable()) {
            app.stepCounterHelper.startCounting()
        }
    }

    private fun setupBottomNav(navController: androidx.navigation.NavController) {
        val options = NavOptions.Builder()
            .setLaunchSingleTop(true)
            .setPopUpTo(R.id.mainhomeFragment, false)
            .build()
        bottomNavigationView.setOnItemSelectedListener { item ->
            if (adjustingNav) return@setOnItemSelectedListener true
            val destination = when (item.itemId) {
                R.id.navHome -> R.id.mainhomeFragment
                R.id.navPlan -> R.id.planHubFragment
                R.id.navFitness -> R.id.fitnessDashboardFragment
                R.id.navWellness -> R.id.wellnessHubFragment
                R.id.navProfile -> R.id.profileHubFragment
                else -> return@setOnItemSelectedListener false
            }
            if (navController.currentDestination?.id != destination) {
                navController.navigate(destination, null, options)
            }
            true
        }
    }

    private fun tabFor(destinationId: Int): Int? {
        return when (destinationId) {
            R.id.mainhomeFragment -> R.id.navHome
            R.id.planHubFragment, R.id.todo_mainFragment, R.id.goal_mainFragment -> R.id.navPlan
            R.id.fitnessDashboardFragment -> R.id.navFitness
            R.id.wellnessHubFragment,
            R.id.sleepDashboardFragment,
            R.id.habitsDashboardFragment -> R.id.navWellness
            R.id.profileHubFragment -> R.id.navProfile
            else -> null
        }
    }
}
