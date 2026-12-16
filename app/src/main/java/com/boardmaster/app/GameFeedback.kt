package com.boardmaster.app

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator

/** Small, local-only move feedback controlled by the user's settings. */
object GameFeedback {
    private val tone: ToneGenerator? by lazy {
        runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 45) }.getOrNull()
    }

    fun onMove(context: Context) {
        val prefs = context.getSharedPreferences("boardmaster_settings", Context.MODE_PRIVATE)
        if (prefs.getBoolean("game_sounds", false)) {
            runCatching { tone?.startTone(ToneGenerator.TONE_PROP_BEEP, 65) }
        }
        if (prefs.getBoolean("haptic_feedback", false)) {
            runCatching {
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (vibrator?.hasVibrator() == true) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vibrator.vibrate(VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE))
                    } else {
                        @Suppress("DEPRECATION")
                        vibrator.vibrate(18)
                    }
                }
            }
        }
    }
}
