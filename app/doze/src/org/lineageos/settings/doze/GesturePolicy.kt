/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings.doze

/** Settings framework delivers a String for the list preference, Booleans for switches. */
internal enum class PickupMode(val value: String) {
    DISABLED("0"), PULSE("1"), WAKE("2");

    companion object {
        fun from(value: Any?): PickupMode? = values().firstOrNull { it.value == value }
    }
}

/** The initial stabilization delay and debounce both use monotonic elapsed time. */
internal class PulseWindow(private val intervalMs: Long = 2500L) {
    private var since: Long? = null

    fun arm(now: Long) { since = now }

    fun take(now: Long): Boolean {
        val last = since ?: return false
        if (now - last < intervalMs) return false
        since = now
        return true
    }
}

/** Keep registrations idempotent and retry a failed registration on the next reconciliation. */
internal class Registration {
    var active = false
        private set

    fun reconcile(wanted: Boolean, register: () -> Boolean, unregister: () -> Unit) {
        if (wanted == active) return
        if (wanted) {
            active = register()
        } else {
            active = false
            unregister()
        }
    }
}
