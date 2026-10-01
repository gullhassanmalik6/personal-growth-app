package com.ghm.personalgrowth.Activities

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.ghm.personalgrowth.R

class SplashScreen : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Get SharedPreferences
        val sharedPreferences: SharedPreferences = getSharedPreferences("AppPrefs", MODE_PRIVATE)
        val isFirstLaunch = sharedPreferences.getBoolean("isFirstLaunch", true)

        if (isFirstLaunch) {
            // First launch, show the splash screen
            setContentView(R.layout.activity_splash_screen)
            ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
                val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
                insets
            }

            // Mark that the app has been launched
            with(sharedPreferences.edit()) {
                putBoolean("isFirstLaunch", false)
                apply()
            }

            // Delay for the splash screen (optional)
            Thread {
                Thread.sleep(3000) // Display splash screen for 2 seconds
                launchMainActivity()
            }.start()
        } else {
            // Not the first launch, directly go to MainActivity
            launchMainActivity()
        }
    }

    private fun launchMainActivity() {
        startActivity(Intent(this, MainActivity::class.java))
        finish() // Close the splash screen activity
    }
}
