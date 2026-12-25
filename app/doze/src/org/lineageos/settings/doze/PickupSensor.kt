/*
 * Copyright (C) 2021-2025 The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings.doze

import android.content.Context
import android.os.PowerManager
import android.os.SystemClock
import android.view.Display

internal class PickupSensor(
    private val context: Context, sensorType: String, private val sensorValue: Float
) : GestureSensor(context, sensorType) {
    private val powerManager = context.getSystemService(PowerManager::class.java)!!
    private val wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, TAG)

    override fun onReading(value: Float, now: Long) {
        if (value != sensorValue || !pulses.take(now)) return
        when (Utils.pickupMode(context)) {
            PickupMode.WAKE -> {
                wakeLock.acquire(WAKELOCK_TIMEOUT_MS)
                powerManager.wakeUpWithProximityCheck(
                    SystemClock.uptimeMillis(), PowerManager.WAKE_REASON_GESTURE, TAG, Display.DEFAULT_DISPLAY
                )
            }
            PickupMode.PULSE -> Utils.launchDozePulse(context)
            PickupMode.DISABLED -> Unit
        }
    }

    companion object {
        private const val TAG = "PickupSensor"
        private const val WAKELOCK_TIMEOUT_MS = 300L
    }
}
