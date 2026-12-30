package com.mohammed.smartstudents.ui

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.mohammed.smartstudents.R
import com.mohammed.smartstudents.data.SessionManager

/**
 * Shared UI helpers for edge-to-edge system bars (Light & Dark adaptive),
 * logout confirmation, and session redirection.
 */
object UiUtils {

    fun ComponentActivity.setupGreenStatusBar(rootView: View, toolbarView: View? = null) {
        val toolbarColor = ContextCompat.getColor(this, R.color.bg_toolbar)
        val navBarColor = ContextCompat.getColor(this, R.color.nav_bar_color)
        val isNight = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

        val navStyle = if (isNight) {
            SystemBarStyle.dark(navBarColor)
        } else {
            SystemBarStyle.light(navBarColor, navBarColor)
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(toolbarColor),
            navigationBarStyle = navStyle
        )

        ViewCompat.setOnApplyWindowInsetsListener(rootView) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            if (toolbarView != null) {
                toolbarView.updatePadding(top = systemBars.top)
                view.updatePadding(
                    left = systemBars.left,
                    right = systemBars.right,
                    bottom = systemBars.bottom
                )
            } else {
                view.updatePadding(
                    left = systemBars.left,
                    top = systemBars.top,
                    right = systemBars.right,
                    bottom = systemBars.bottom
                )
            }
            insets
        }
    }

    fun showLogoutConfirmation(activity: ComponentActivity, sessionManager: SessionManager) {
        AlertDialog.Builder(activity)
            .setTitle(R.string.confirm_logout_title)
            .setMessage(R.string.confirm_logout_message)
            .setNegativeButton(R.string.btn_cancel, null)
            .setPositiveButton(R.string.home_logout) { _, _ ->
                sessionManager.clearSession()
                navigateToLoginClearStack(activity)
            }
            .show()
    }

    fun navigateToLoginClearStack(context: Context) {
        val intent = Intent(context, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        context.startActivity(intent)
    }
}
