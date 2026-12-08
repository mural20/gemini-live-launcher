package com.helper.geminilive

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.widget.Toast

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!isAccessibilityEnabled()) {
            Toast.makeText(
                this,
                "Please turn ON 'Talk Auto-Start Helper' in Accessibility settings",
                Toast.LENGTH_LONG
            ).show()
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            finish()
            return
        }

        // Arm the one-shot auto-tap service for the next 8 seconds
        LiveAutoTapService.armTrigger()

        val launchIntent = packageManager.getLaunchIntentForPackage("com.google.android.apps.bard")
            ?: packageManager.getLaunchIntentForPackage("com.google.android.googlequicksearchbox")

        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            startActivity(launchIntent)
        } else {
            Toast.makeText(this, "Gemini app not installed", Toast.LENGTH_LONG).show()
        }

        finish()
    }

    private fun isAccessibilityEnabled(): Boolean {
        val expectedService = "$packageName/${LiveAutoTapService::class.java.canonicalName}"
        val enabledServices = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        while (splitter.hasNext()) {
            if (splitter.next().equals(expectedService, ignoreCase = true)) {
                return true
            }
        }
        return false
    }
}
