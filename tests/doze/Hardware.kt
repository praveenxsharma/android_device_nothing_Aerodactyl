// SPDX-License-Identifier: Apache-2.0
package android.hardware
import android.os.Handler
class Sensor(val name: String)
class SensorEvent(val values: FloatArray)
interface SensorEventListener {
    fun onSensorChanged(event: SensorEvent)
    fun onAccuracyChanged(sensor: Sensor, accuracy: Int)
}
class SensorManager {
    val listeners = mutableMapOf<String, SensorEventListener>()
    val available = mutableSetOf("pickup", "pocket")
    var failNext = false
    var registrations = 0
    fun registerListener(listener: SensorEventListener, sensor: Sensor, delay: Int, handler: Handler): Boolean {
        registrations++
        if (failNext) { failNext = false; return false }
        listeners[sensor.name] = listener
        return true
    }
    fun unregisterListener(listener: SensorEventListener) { listeners.entries.removeIf { it.value === listener } }
    companion object { const val SENSOR_DELAY_NORMAL = 3 }
}
