package com.shakeelbirmani.btremote

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class WidgetActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent == null) return
        if (intent.action == ACTION_WIDGET_KEY) {
            val keyId = intent.getStringExtra(EXTRA_KEY_ID) ?: return
            val app = context.applicationContext
            val hid = HidManager.get(app)
            val accepted = hid.executeKey(keyId)
            if (accepted) {
                if (hid.shouldBuzz) buzz(app)
            } else {
                Toast.makeText(app, "BT Remote isn't connected. Open the app to pair or connect.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Widgets have no built-in press feedback, so give a short buzz.
    private fun buzz(context: Context) {
        try {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= 31) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            vibrator?.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
        } catch (_: Exception) {
        }
    }

    companion object {
        const val ACTION_WIDGET_KEY = "com.shakeelbirmani.btremote.ACTION_WIDGET_KEY"
        const val EXTRA_KEY_ID = "extra_key_id"
    }
}