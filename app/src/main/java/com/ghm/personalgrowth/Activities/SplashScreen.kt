package com.ghm.personalgrowth.Activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.ghm.personalgrowth.Fragment.HomeFragment
import com.ghm.personalgrowth.R

class SplashScreen : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val onboardingDone = getSharedPreferences(HomeFragment.PREFS, MODE_PRIVATE)
            .getBoolean("completed", false)
        if (onboardingDone) {
            openApp()
            return
        }

        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_splash_screen)

        val content = findViewById<View>(R.id.splashContent)
        ViewCompat.setOnApplyWindowInsetsListener(content) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        WindowInsetsControllerCompat(window, content).isAppearanceLightStatusBars = false

        findViewById<View>(R.id.skipButton).setOnClickListener { openApp() }
        findViewById<View>(R.id.getStartedButton).setOnClickListener { openApp() }
        // Sign-in is not available yet — hide the stub CTA.
        findViewById<View>(R.id.signInRow)?.visibility = View.GONE
        findViewById<View>(R.id.signInButton)?.visibility = View.GONE
    }

    private fun openApp() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
