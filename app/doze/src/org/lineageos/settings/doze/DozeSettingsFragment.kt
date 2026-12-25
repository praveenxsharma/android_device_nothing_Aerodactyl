/*
 * Copyright (C) 2021-2025 The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings.doze

import android.content.Context
import android.hardware.SensorManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import androidx.preference.SwitchPreferenceCompat
import com.android.settingslib.widget.MainSwitchPreference
import com.android.settingslib.widget.SettingsBasePreferenceFragment

class DozeSettingsFragment : SettingsBasePreferenceFragment(), Preference.OnPreferenceChangeListener {
    private lateinit var switchBar: MainSwitchPreference
    private lateinit var displayCategory: PreferenceCategory
    private lateinit var gestureCategory: PreferenceCategory
    private lateinit var availabilityPreference: Preference
    private lateinit var alwaysOnDisplayPreference: SwitchPreferenceCompat
    private lateinit var pickUpPreference: ListPreference
    private lateinit var pocketPreference: SwitchPreferenceCompat

    private val handler = Handler(Looper.getMainLooper())

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.doze_settings, rootKey)
        switchBar = findPreference(Utils.DOZE_ENABLE)!!
        displayCategory = findPreference("screen_off_display")!!
        gestureCategory = findPreference("screen_off_gestures")!!
        availabilityPreference = findPreference("gesture_availability")!!
        alwaysOnDisplayPreference = findPreference(Utils.ALWAYS_ON_DISPLAY)!!
        pickUpPreference = findPreference(Utils.GESTURE_PICK_UP_KEY)!!
        pocketPreference = findPreference(Utils.GESTURE_POCKET_KEY)!!
        refreshUi()
        listOf(switchBar, alwaysOnDisplayPreference, pickUpPreference, pocketPreference)
            .forEach { it.onPreferenceChangeListener = this }
    }

    override fun onResume() {
        super.onResume()
        refreshUi()
    }

    private fun refreshUi() {
        val context = requireContext()
        val sensors = context.getSystemService(SensorManager::class.java)
        val pickupType = getString(R.string.pickup_sensor_type)
        val pocketType = getString(R.string.pocket_sensor_type)
        val state = DozeUiState(
            ambientEnabled = Utils.isDozeEnabled(context),
            alwaysOnAvailable = Utils.alwaysOnDisplayAvailable(context),
            alwaysOnEnabled = Utils.isAlwaysOnEnabled(context),
            pickupConfigured = pickupType.isNotBlank(),
            pickupPresent = sensors != null && Utils.getSensor(sensors, pickupType) != null,
            pocketConfigured = pocketType.isNotBlank(),
            pocketPresent = sensors != null && Utils.getSensor(sensors, pocketType) != null,
        )

        switchBar.isChecked = state.ambientEnabled
        displayCategory.isVisible = state.alwaysOnAvailable
        alwaysOnDisplayPreference.isChecked = state.alwaysOnEnabled
        alwaysOnDisplayPreference.isEnabled = state.ambientEnabled && state.alwaysOnAvailable
        gestureCategory.isVisible = state.showGestures
        pickUpPreference.isVisible = state.pickupConfigured
        pocketPreference.isVisible = state.pocketConfigured
        pickUpPreference.isEnabled = state.pickupEnabled
        pocketPreference.isEnabled = state.pocketEnabled

        availabilityPreference.summary = getString(when (state.availability) {
            GestureAvailability.READY -> R.string.aerodactyl_doze_status_ready
            GestureAvailability.MASTER_OFF -> R.string.aerodactyl_doze_status_master_off
            GestureAvailability.ALWAYS_ON -> R.string.aerodactyl_doze_status_aod_on
            GestureAvailability.STALE_ALWAYS_ON -> R.string.aerodactyl_doze_status_aod_unavailable
            GestureAvailability.NO_SENSOR -> R.string.aerodactyl_doze_status_no_sensor
        })
        pickUpPreference.summary = if (state.pickupAvailable) {
            pickUpPreference.entry ?: getString(R.string.aerodactyl_doze_pickup_off)
        } else {
            getString(R.string.aerodactyl_doze_sensor_unavailable)
        }
        pocketPreference.summary = getString(if (state.pocketAvailable) {
            R.string.aerodactyl_doze_pocket_summary
        } else {
            R.string.aerodactyl_doze_sensor_unavailable
        })
    }

    private fun saveSetting(context: Context, action: () -> Boolean): Boolean {
        val success = try {
            action()
        } catch (_: SecurityException) {
            false
        }
        if (!success) {
            Toast.makeText(context, R.string.aerodactyl_doze_save_failed, Toast.LENGTH_SHORT).show()
            handler.post { if (isAdded) refreshUi() }
        }
        return success
    }

    override fun onPreferenceChange(preference: Preference, newValue: Any?): Boolean {
        val context = requireContext()
        when (preference.key) {
            Utils.ALWAYS_ON_DISPLAY -> {
                val enabled = newValue as? Boolean ?: return false
                if (!saveSetting(context) { Utils.enableAlwaysOn(context, enabled) }) return false
            }
            Utils.DOZE_ENABLE -> {
                val enabled = newValue as? Boolean ?: return false
                if (!saveSetting(context) { Utils.enableDoze(context, enabled) }) return false
                if (!enabled) saveSetting(context) { Utils.enableAlwaysOn(context, false) }
            }
            Utils.GESTURE_PICK_UP_KEY -> if (PickupMode.from(newValue) == null) return false
            Utils.GESTURE_POCKET_KEY -> if (newValue !is Boolean) return false
            else -> return false
        }

        // Preference listeners run before AndroidX persists the new value.
        val appContext = context.applicationContext
        handler.post {
            Utils.checkDozeService(appContext)
            if (isAdded) refreshUi()
        }
        return true
    }
}
