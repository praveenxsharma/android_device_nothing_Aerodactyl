/*
 * Copyright (C) 2021-2025 The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings.doze

import android.content.Context
import android.os.SystemProperties

internal class PocketSensor(
    private val context: Context, sensorType: String, private val sensorValue: Float
) : GestureSensor(context, sensorType) {
    override fun onReading(value: Float, now: Long) {
        val near = value == sensorValue
        // The touch driver needs every state transition; debounce only the display pulse.
        setPocketMode(near)
        if (near && pulses.take(now)) Utils.launchDozePulse(context)
    }

    override fun onInactive() = setPocketMode(false)

    private fun setPocketMode(near: Boolean) {
        val value = if (near) "1" else "0"
        if (SystemProperties.get(POCKET_MODE, "0") != value) SystemProperties.set(POCKET_MODE, value)
    }

    companion object {
        private const val POCKET_MODE = "sys.touch.pocket_mode"
    }
}
