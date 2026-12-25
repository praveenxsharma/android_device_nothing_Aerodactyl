// SPDX-License-Identifier: Apache-2.0
package com.android.settingslib.collapsingtoolbar
import android.os.Bundle
import com.android.settingslib.widget.SettingsBasePreferenceFragment
object R {
    object id { const val content_frame = 1 }
}
open class CollapsingToolbarBaseActivity {
    val supportFragmentManager = FragmentManager()
    open fun onCreate(savedInstanceState: Bundle?) {}
}
class FragmentManager {
    var commits = 0
    fun beginTransaction() = Transaction(this)
}
class Transaction(private val manager: FragmentManager) {
    fun replace(id: Int, fragment: SettingsBasePreferenceFragment, tag: String) = this
    fun commit() { manager.commits++ }
}
