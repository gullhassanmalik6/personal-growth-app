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
import androidx.navigation.fragment.NavHostFragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.ghm.personalgrowth.R

class MainActivity : AppCompatActivity() {
    private lateinit var drawerLayout: DrawerLayout
    private lateinit var bottomNavigationView: BottomNavigationView

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* user choice respected */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        bottomNavigationView = findViewById(R.id.bottom_navigation)
        drawerLayout = findViewById(R.id.drawer_layout)

        val navHostFragment =
            supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHostFragment.navController

        navController.addOnDestinationChangedListener { _, destination, _ ->
            bottomNavigationView.visibility = when (destination.id) {
                R.id.homeFragment,
                R.id.privacyPolicyFragment -> View.GONE
                else -> View.VISIBLE
            }
        }

        requestNotificationPermissionIfNeeded()
        setupDrawer(navController)
        setupBottomNav(navController)
        setupBackPress()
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

    private fun setupDrawer(navController: androidx.navigation.NavController) {
        findViewById<View>(R.id.menuProfile).setOnClickListener {
            navController.navigate(R.id.fitnessDashboardFragment)
            drawerLayout.closeDrawer(GravityCompat.START)
        }
        findViewById<View>(R.id.menuSettings).setOnClickListener {
            navController.navigate(R.id.privacyPolicyFragment)
            drawerLayout.closeDrawer(GravityCompat.START)
        }
        findViewById<View>(R.id.menuPrivacyPolicy).setOnClickListener {
            navController.navigate(R.id.privacyPolicyFragment)
            drawerLayout.closeDrawer(GravityCompat.START)
        }
        findViewById<View>(R.id.menuWaterReminder).setOnClickListener {
            navController.navigate(R.id.waterIntakeFragment)
            drawerLayout.closeDrawer(GravityCompat.START)
        }
        findViewById<View>(R.id.menuShareApp).setOnClickListener {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, getString(R.string.share_app_message))
            }
            startActivity(Intent.createChooser(send, getString(R.string.share_app_chooser)))
            drawerLayout.closeDrawer(GravityCompat.START)
        }
        findViewById<View>(R.id.menuRateUs).setOnClickListener {
            try {
                startActivity(
                    Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("market://details?id=$packageName")
                    )
                )
            } catch (_: Exception) {
                startActivity(
                    Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
                    )
                )
            }
            drawerLayout.closeDrawer(GravityCompat.START)
        }
    }

    private fun setupBottomNav(navController: androidx.navigation.NavController) {
        bottomNavigationView.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.homeFragment -> {
                    navController.navigate(R.id.mainhomeFragment)
                    true
                }
                R.id.searchFragment -> {
                    navController.navigate(R.id.todo_mainFragment)
                    true
                }
                R.id.notificationsFragment -> {
                    navController.navigate(R.id.goal_mainFragment)
                    true
                }
                R.id.profileFragment -> {
                    navController.navigate(R.id.fitnessDashboardFragment)
                    true
                }
                else -> false
            }
        }
    }

    private fun setupBackPress() {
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
}
