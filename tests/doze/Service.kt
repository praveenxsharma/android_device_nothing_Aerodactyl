// SPDX-License-Identifier: Apache-2.0
package android.app
import android.content.Context
import android.content.Intent
import android.os.IBinder
abstract class Service : Context() {
    open fun onCreate() {}
    open fun onDestroy() {}
    abstract fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int
    abstract fun onBind(intent: Intent?): IBinder?
    companion object { const val START_STICKY = 1 }
}
