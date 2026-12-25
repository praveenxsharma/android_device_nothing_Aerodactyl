// SPDX-License-Identifier: Apache-2.0
package org.lineageos.settings.doze
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorManager
import android.os.SystemClock
import android.os.SystemProperties

private const val PROPERTY = "sys.touch.pocket_mode"
internal object R {
    object string { const val pickup_sensor_type = 1; const val pocket_sensor_type = 2 }
    object dimen { const val pickup_sensor_value = 3; const val pocket_sensor_value = 4 }
}
internal object Utils {
    var mode = PickupMode.PULSE
    var pocket = true
    var doze = true
    var aod = false
    var pulses = 0
    fun launchDozePulse(context: Context) { pulses++ }
    fun pickupMode(context: Context) = mode
    fun isPickUpEnabled(context: Context) = mode != PickupMode.DISABLED
    fun isPocketEnabled(context: Context) = pocket
    fun isDozeEnabled(context: Context) = doze
    fun isAlwaysOnEnabled(context: Context) = aod
    fun getSensor(sm: SensorManager, type: String) = if (type in sm.available) Sensor(type) else null
}
fun main() {
    check(PickupMode.from("0") == PickupMode.DISABLED && PickupMode.from("1") == PickupMode.PULSE)
    check(PickupMode.from("2") == PickupMode.WAKE)
    for (bad in listOf(false, null, 2, "3")) check(PickupMode.from(bad) == null)

    val service = DozeService()
    fun start() { service.onStartCommand(null, 0, 1) }
    fun screen(interactive: Boolean) {
        service.power.isInteractive = interactive
        service.receiver!!.onReceive(service, Intent())
    }
    fun event(name: String, time: Long, vararg values: Float) {
        SystemClock.now = time
        service.sensors.listeners.getValue(name).onSensorChanged(SensorEvent(values))
    }
    service.power.isInteractive = false
    service.onCreate()
    service.sensors.failNext = true
    start()
    check(service.sensors.listeners.keys == setOf("pocket"))
    start(); start()
    check(service.sensors.registrations == 3 && service.sensors.listeners.size == 2)
    event("pickup", 10L, 0f)
    event("pickup", 2499L, 1f)
    check(Utils.pulses == 0)
    event("pickup", 2500L, 0f)
    check(Utils.pulses == 1)
    event("pocket", 2500L, 0f)
    check(Utils.pulses == 2 && SystemProperties.get(PROPERTY, "") == "1")
    event("pocket", 2501L, 5f)
    check(SystemProperties.get(PROPERTY, "") == "0")
    event("pocket", 2502L, 0f)
    check(Utils.pulses == 2 && SystemProperties.get(PROPERTY, "") == "1")
    event("pocket", 2503L)
    val oldPocket = service.sensors.listeners.getValue("pocket")
    Utils.pocket = false; start()
    check(service.sensors.listeners.keys == setOf("pickup") && SystemProperties.get(PROPERTY, "") == "0")
    oldPocket.onSensorChanged(SensorEvent(floatArrayOf(0f)))
    check(SystemProperties.get(PROPERTY, "") == "0")
    Utils.mode = PickupMode.WAKE
    event("pickup", 5000L, 0f)
    check(service.power.wakeCount == 1 && Utils.pulses == 2)
    screen(true); check(service.sensors.listeners.isEmpty())
    Utils.aod = true; screen(false); check(service.sensors.listeners.isEmpty())
    Utils.aod = false; Utils.doze = false; start(); check(service.sensors.listeners.isEmpty())
    Utils.doze = true; Utils.pocket = true; start()
    event("pocket", 5100L, 0f)
    service.onDestroy()
    check(service.receiver == null && service.sensors.listeners.isEmpty() && SystemProperties.get(PROPERTY, "") == "0")

    val missing = DozeService()
    missing.sensors.available.clear(); missing.power.isInteractive = false
    missing.onCreate(); missing.onStartCommand(null, 0, 1); missing.onDestroy()
    check(missing.sensors.registrations == 0)
    println("PASS: preference values, cold/sticky start, failed/absent sensors, screen and settings changes, cooldown, pocket release, wake, teardown")
}
