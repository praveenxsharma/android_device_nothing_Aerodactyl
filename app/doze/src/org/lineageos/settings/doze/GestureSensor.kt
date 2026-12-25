/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings.doze

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock

/** Service callbacks and sensor delivery share the main looper; no per-instance worker survives stop. */
internal abstract class GestureSensor(context: Context, sensorType: String) : SensorEventListener {
    private val manager = context.getSystemService(SensorManager::class.java)!!
    private val sensor = Utils.getSensor(manager, sensorType)
    private val registration = Registration()
    private val handler = Handler(Looper.getMainLooper())
    protected val pulses = PulseWindow()

    fun setListening(wanted: Boolean) {
        registration.reconcile(wanted, register = {
            sensor != null && manager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL, handler)
                .also { if (it) pulses.arm(SystemClock.elapsedRealtime()) }
        }, unregister = { manager.unregisterListener(this) })
        if (!wanted) onInactive()
    }

    final override fun onSensorChanged(event: SensorEvent) {
        if (!registration.active) return
        val value = event.values.firstOrNull() ?: return
        onReading(value, SystemClock.elapsedRealtime())
    }

    final override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {}
    protected open fun onInactive() {}
    protected abstract fun onReading(value: Float, now: Long)
}
