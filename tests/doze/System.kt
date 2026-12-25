// SPDX-License-Identifier: Apache-2.0
package android.os
class IBinder
class Looper { companion object { fun getMainLooper() = Looper() } }
class Handler(looper: Looper)
object SystemClock { var now = 0L; fun elapsedRealtime() = now; fun uptimeMillis() = now }
object SystemProperties {
    val values = mutableMapOf<String, String>()
    fun get(key: String, fallback: String) = values[key] ?: fallback
    fun set(key: String, value: String) { values[key] = value }
}
class PowerManager {
    var isInteractive = true
    var wakeCount = 0
    class WakeLock { fun acquire(timeout: Long) {} }
    fun newWakeLock(level: Int, tag: String) = WakeLock()
    fun wakeUpWithProximityCheck(time: Long, reason: Int, tag: String, display: Int) { wakeCount++ }
    companion object { const val PARTIAL_WAKE_LOCK = 1; const val WAKE_REASON_GESTURE = 4 }
}
