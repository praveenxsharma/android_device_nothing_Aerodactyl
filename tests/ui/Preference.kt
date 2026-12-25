// SPDX-License-Identifier: Apache-2.0
package androidx.preference
open class Preference(val key: String) {
    var isEnabled = true
    var isVisible = true
    var summary: CharSequence? = null
    var onPreferenceChangeListener: OnPreferenceChangeListener? = null
    fun interface OnPreferenceChangeListener {
        fun onPreferenceChange(preference: Preference, newValue: Any?): Boolean
    }
    fun click(value: Any?): Boolean {
        if (!isEnabled || !isVisible) return false
        if (onPreferenceChangeListener?.onPreferenceChange(this, value) == false) return false
        when (this) {
            is SwitchPreferenceCompat -> isChecked = value as Boolean
            is ListPreference -> this.value = value as String
        }
        return true
    }
}
open class SwitchPreferenceCompat(key: String) : Preference(key) { var isChecked = false }
class PreferenceCategory(key: String) : Preference(key)
class ListPreference(key: String) : Preference(key) {
    var value = "0"
    val entry: CharSequence? get() = mapOf("0" to "off", "1" to "pulse", "2" to "wake")[value]
}
