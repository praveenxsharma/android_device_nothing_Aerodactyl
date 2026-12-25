// SPDX-License-Identifier: Apache-2.0
package android.content
import android.hardware.SensorManager
class Context {
    val manager = SensorManager()
    val applicationContext get() = this
    fun <T> getSystemService(type: Class<T>): T? = if (type.isInstance(manager)) type.cast(manager) else null
}
