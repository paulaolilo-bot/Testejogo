package com.example.engine

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class SoundFeedback(context: Context) {
    private val appContext = context.applicationContext
    @Volatile var soundEnabled: Boolean = true
    @Volatile var hapticsEnabled: Boolean = true

    private var toneGenerator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 32)
    } catch (_: Exception) {
        null
    }

    private var lastHitToneMs: Long = 0L

    fun playHit(isCrit: Boolean) {
        val now = System.currentTimeMillis()
        if (now - lastHitToneMs < 95L) return
        lastHitToneMs = now
        if (soundEnabled) {
            try {
                toneGenerator?.startTone(
                    if (isCrit) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_BEEP,
                    if (isCrit) 45 else 24
                )
            } catch (_: Exception) {
            }
        }
        if (hapticsEnabled && isCrit) {
            vibrateShort(18L)
        }
    }

    fun playLevelUp() {
        if (soundEnabled) {
            try {
                toneGenerator?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 130)
            } catch (_: Exception) {
            }
        }
        if (hapticsEnabled) {
            vibrateShort(35L)
        }
    }

    fun playBossAlert() {
        if (soundEnabled) {
            try {
                toneGenerator?.startTone(ToneGenerator.TONE_SUP_ERROR, 180)
            } catch (_: Exception) {
            }
        }
        if (hapticsEnabled) {
            vibrateShort(60L)
        }
    }

    fun playPickup() {
        val now = System.currentTimeMillis()
        if (now - lastHitToneMs < 80L) return
        lastHitToneMs = now
        if (soundEnabled) {
            try {
                toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP2, 22)
            } catch (_: Exception) {
            }
        }
    }

    private fun vibrateShort(ms: Long) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(ms)
                }
            }
        } catch (_: Exception) {
        }
    }

    fun release() {
        try {
            toneGenerator?.release()
        } catch (_: Exception) {
        }
        toneGenerator = null
    }
}
