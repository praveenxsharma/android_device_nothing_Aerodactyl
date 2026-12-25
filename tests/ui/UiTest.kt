// SPDX-License-Identifier: Apache-2.0
package org.lineageos.settings.doze

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Bundle
import android.os.Handler
import android.widget.Toast
import androidx.preference.*
import com.android.settingslib.widget.MainSwitchPreference

internal object R {
    object xml { const val doze_settings = 1 }
    object string {
        const val pickup_sensor_type = 1
        const val pocket_sensor_type = 2
        const val aerodactyl_doze_status_ready = 3
        const val aerodactyl_doze_status_master_off = 4
        const val aerodactyl_doze_status_aod_on = 5
        const val aerodactyl_doze_status_aod_unavailable = 6
        const val aerodactyl_doze_status_no_sensor = 7
        const val aerodactyl_doze_pickup_off = 8
        const val aerodactyl_doze_sensor_unavailable = 9
        const val aerodactyl_doze_pocket_summary = 10
        const val aerodactyl_doze_save_failed = 11
    }
    var pickup = "pickup"
    var pocket = "pocket"
    fun resolve(id: Int) = when(id) { 1 -> pickup; 2 -> pocket; else -> "string-$id" }
}

internal object Utils {
    const val DOZE_ENABLE = "doze_enable"
    const val ALWAYS_ON_DISPLAY = "always_on_display"
    const val GESTURE_PICK_UP_KEY = "gesture_pick_up_type"
    const val GESTURE_POCKET_KEY = "gesture_pocket"
    var ambient = true
    var aod = false
    var aodAvailable = true
    var fail = false
    var throwOnWrite = false
    var reconciles = 0
    fun isDozeEnabled(context: Context) = ambient
    fun alwaysOnDisplayAvailable(context: Context) = aodAvailable
    fun isAlwaysOnEnabled(context: Context) = aod
    fun getSensor(manager: SensorManager, type: String) = if (type in manager.available) Sensor() else null
    fun enableAlwaysOn(context: Context, enabled: Boolean): Boolean {
        if (throwOnWrite) throw SecurityException()
        if (fail) return false
        aod = enabled
        return true
    }
    fun enableDoze(context: Context, enabled: Boolean): Boolean {
        if (throwOnWrite) throw SecurityException()
        if (fail) return false
        ambient = enabled
        return true
    }
    fun checkDozeService(context: Context) { reconciles++ }
}
fun main() {
    // Every combination of master/AOD/capabilities. A disallowed gesture can
    // never be enabled and a configured-but-missing sensor cannot fake support.
    for (bits in 0 until 128) {
        fun bit(n: Int) = bits and (1 shl n) != 0
        val state = DozeUiState(bit(0), bit(1), bit(2), bit(3), bit(4), bit(5), bit(6))
        check(state.showGestures == (bit(3) || bit(5)))
        check(state.pickupEnabled == (bit(0) && !bit(2) && bit(3) && bit(4)))
        check(state.pocketEnabled == (bit(0) && !bit(2) && bit(5) && bit(6)))
    }

    val ui = DozeSettingsFragment()
    ui.onCreatePreferences(null, null)
    val master = ui.rows.getValue("doze_enable") as MainSwitchPreference
    val aod = ui.rows.getValue("always_on_display") as SwitchPreferenceCompat
    val pickup = ui.rows.getValue("gesture_pick_up_type") as ListPreference
    val pocket = ui.rows.getValue("gesture_pocket") as SwitchPreferenceCompat
    val display = ui.rows.getValue("screen_off_display")
    val gestures = ui.rows.getValue("screen_off_gestures")
    val status = ui.rows.getValue("gesture_availability")
    check(master.isChecked && pickup.isEnabled && pocket.isEnabled && pickup.summary == "off")

    check(pickup.click("2")); Handler.flush()
    check(pickup.summary == "wake")
    check(!pickup.click("unexpected")); check(pickup.value == "2")
    check(aod.click(true)); Handler.flush()
    check(aod.isChecked && !pickup.isEnabled && !pocket.isEnabled && status.summary == "string-5")
    check(aod.click(false)); Handler.flush()
    check(pickup.isEnabled && pickup.summary == "wake")
    check(master.click(false)); Handler.flush()
    check(!master.isChecked && !aod.isEnabled && !pickup.isEnabled && status.summary == "string-4")
    check(master.click(true)); Handler.flush()
    check(master.isChecked && pickup.isEnabled)
    ui.context.manager.available.remove("pickup")
    ui.onResume()
    check(!pickup.isEnabled && pocket.isEnabled && pickup.summary == "string-9")
    ui.context.manager.available.clear()
    ui.onResume()
    check(!pickup.isEnabled && !pocket.isEnabled && status.summary == "string-7")
    Utils.aodAvailable = false
    Utils.aod = true
    ui.onResume()
    check(!display.isVisible && status.summary == "string-6")
    R.pickup = ""
    R.pocket = ""
    ui.onResume()
    check(!gestures.isVisible && !pickup.isVisible && !pocket.isVisible)
    Utils.fail = true
    check(!master.click(false)); Handler.flush()
    check(Toast.shown == 1 && master.isChecked && Utils.ambient)
    Utils.fail = false
    Utils.throwOnWrite = true
    check(!master.click(false)); Handler.flush()
    check(Toast.shown == 2 && master.isChecked && Utils.ambient)

    val fresh = DozeSettingsActivity()
    fresh.onCreate(null)
    check(fresh.supportFragmentManager.commits == 1)
    val restored = DozeSettingsActivity()
    restored.onCreate(Bundle())
    check(restored.supportFragmentManager.commits == 0)

    println("PASS: 128 UI states, actual fragment preference selection, gating, state restoration, save failures")
}
