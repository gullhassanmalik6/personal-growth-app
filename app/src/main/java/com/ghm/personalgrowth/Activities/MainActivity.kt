package com.ghm.personalgrowth.Activities

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.navigation.NavController
import androidx.navigation.NavOptions
import androidx.navigation.fragment.NavHostFragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.Fragment.FitnessDashboardFragment
import com.ghm.personalgrowth.Fragment.HomeFragment
import com.ghm.personalgrowth.R

class MainActivity : AppCompatActivity() {
    private lateinit var bottomNavigationView: BottomNavigationView
    private lateinit var drawerLayout: DrawerLayout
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

        drawerLayout = findViewById(R.id.drawerLayout)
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

        setupDrawer(navController)
        requestNotificationPermissionIfNeeded()
        requestActivityRecognitionIfNeeded()
        setupBottomNav(navController)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    drawerLayout.closeDrawer(GravityCompat.START)
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                    isEnabled = true
                }
            }
        })
    }

    fun openDrawer() {
        drawerLayout.openDrawer(GravityCompat.START)
    }

    private fun setupDrawer(navController: NavController) {
        val options = NavOptions.Builder()
            .setLaunchSingleTop(true)
            .setPopUpTo(R.id.mainhomeFragment, false)
            .build()

        findViewById<View>(R.id.menuCommunity).setOnClickListener {
            drawerLayout.closeDrawer(GravityCompat.START)
            if (navController.currentDestination?.id != R.id.communityFragment) {
                navController.navigate(R.id.communityFragment, null, options)
            }
        }
        findViewById<View>(R.id.menuProfile).setOnClickListener {
            drawerLayout.closeDrawer(GravityCompat.START)
            if (navController.currentDestination?.id != R.id.profileHubFragment) {
                navController.navigate(R.id.profileHubFragment, null, options)
            }
        }
        findViewById<View>(R.id.menuWater).setOnClickListener {
            drawerLayout.closeDrawer(GravityCompat.START)
            val args = Bundle().apply {
                putInt(FitnessDashboardFragment.ARG_SECTION, FitnessDashboardFragment.SECTION_WATER)
            }
            navController.navigate(R.id.fitnessDashboardFragment, args, options)
        }
        findViewById<View>(R.id.menuReminders).setOnClickListener {
            drawerLayout.closeDrawer(GravityCompat.START)
            navController.navigate(R.id.remindersFragment, null, options)
        }
        findViewById<View>(R.id.menuSettings).setOnClickListener {
            drawerLayout.closeDrawer(GravityCompat.START)
            navController.navigate(R.id.settingsFragment, null, options)
        }
        findViewById<View>(R.id.menuPrivacy).setOnClickListener {
            drawerLayout.closeDrawer(GravityCompat.START)
            navController.navigate(R.id.privacyPolicyFragment, null, options)
        }
        findViewById<View>(R.id.menuShare).setOnClickListener {
            drawerLayout.closeDrawer(GravityCompat.START)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, getString(R.string.share_app_message))
            }
            startActivity(Intent.createChooser(send, getString(R.string.share_app_chooser)))
        }
        findViewById<View>(R.id.menuRate).setOnClickListener {
            drawerLayout.closeDrawer(GravityCompat.START)
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")))
            } catch (_: Exception) {
                startActivity(
                    Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
                    )
                )
            }
        }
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

    private fun setupBottomNav(navController: NavController) {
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
            R.id.habitsDashboardFragment,
            R.id.challengeLibraryFragment,
            R.id.challengeDetailFragment,
            R.id.activeChallengeFragment -> R.id.navWellness
            else -> null
        }
    }
}
