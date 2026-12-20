package com.wanderwildwood.mizumori.device

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** The phone's vibration motor, or null on a phone without one. */
fun vibrator(context: Context): Vibrator? {
    val manager = context.getSystemService(VibratorManager::class.java) ?: return null
    return manager.defaultVibrator.takeIf { it.hasVibrator() }
}

/**
 * One short, firm buzz: the moment it comes level, felt in the hand holding the phone
 * against a shelf or a frame, where the screen is often out of sight.
 *
 * Short on purpose. A long one shakes the phone off the very level it has just found.
 */
fun buzz(vibrator: Vibrator) {
    runCatching { vibrator.vibrate(VibrationEffect.createOneShot(BUZZ_MS, VibrationEffect.DEFAULT_AMPLITUDE)) }
}

private const val BUZZ_MS = 60L
