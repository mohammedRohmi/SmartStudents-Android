package com.mohammed.smartstudents.ui

import android.animation.ObjectAnimator
import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.animation.DecelerateInterpolator
import androidx.appcompat.app.AppCompatActivity
import com.mohammed.smartstudents.databinding.ActivitySplashBinding
import com.mohammed.smartstudents.ui.UiUtils.setupGreenStatusBar

/**
 * 01 - Splash Screen
 * Displays IUG logo, SmartStudents branding, animated progress bar,
 * and opens LoginActivity automatically after a short delay.
 */
@SuppressLint("CustomSplashScreen")
class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding
    private val handler = Handler(Looper.getMainLooper())
    private val navigateRunnable = Runnable {
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupGreenStatusBar(binding.main)

        ObjectAnimator.ofInt(binding.splashProgress, "progress", 0, 100).apply {
            duration = SPLASH_DELAY_MS
            interpolator = DecelerateInterpolator()
            start()
        }

        handler.postDelayed(navigateRunnable, SPLASH_DELAY_MS)
    }

    override fun onDestroy() {
        handler.removeCallbacks(navigateRunnable)
        super.onDestroy()
    }

    companion object {
        private const val SPLASH_DELAY_MS = 2200L
    }
}
