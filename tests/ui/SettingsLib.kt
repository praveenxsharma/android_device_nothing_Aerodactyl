// SPDX-License-Identifier: Apache-2.0
package com.android.settingslib.widget
import android.content.Context
import android.os.Bundle
import androidx.preference.*
class MainSwitchPreference(key: String) : SwitchPreferenceCompat(key)
open class SettingsBasePreferenceFragment {
    val context = Context()
    var isAdded = true
    val rows = mutableMapOf<String, Preference>()
    fun requireContext() = context
    fun getString(id: Int) = org.lineageos.settings.doze.R.resolve(id)
    @Suppress("UNCHECKED_CAST")
    fun <T : Preference> findPreference(key: String): T? = rows[key] as? T
    fun setPreferencesFromResource(id: Int, rootKey: String?) {
        listOf(MainSwitchPreference("doze_enable"), PreferenceCategory("screen_off_display"),
            PreferenceCategory("screen_off_gestures"), Preference("gesture_availability"),
            SwitchPreferenceCompat("always_on_display"), ListPreference("gesture_pick_up_type"),
            SwitchPreferenceCompat("gesture_pocket")).forEach { rows[it.key] = it }
    }
    open fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {}
    open fun onResume() {}
}
