// SPDX-License-Identifier: Apache-2.0
// Minimal host doubles for the APIs actually called by the service. Not part of the APK.
package android.content
import android.hardware.SensorManager
import android.os.PowerManager
open class Context {
    val resources = Resources()
    val power = PowerManager()
    val sensors = SensorManager()
    var receiver: BroadcastReceiver? = null
    fun <T> getSystemService(type: Class<T>): T? = listOf(power, sensors).firstOrNull(type::isInstance)?.let(type::cast)
    fun registerReceiver(r: BroadcastReceiver, filter: IntentFilter) { receiver = r }
    fun unregisterReceiver(r: BroadcastReceiver) { check(r === receiver); receiver = null }
}
class Resources {
    fun getString(id: Int) = if (id == 1) "pickup" else "pocket"
    fun getFloat(id: Int) = 0f
}
abstract class BroadcastReceiver { abstract fun onReceive(context: Context, intent: Intent) }
class Intent { companion object { const val ACTION_SCREEN_ON = "ON"; const val ACTION_SCREEN_OFF = "OFF" } }
class IntentFilter { fun addAction(action: String) {} }
