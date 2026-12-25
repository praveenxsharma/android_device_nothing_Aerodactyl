/*
 * Copyright (C) 2021-2022 The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings.doze

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import android.os.IBinder
import android.util.Log

class DozeService : Service() {
    private lateinit var pickupSensor: PickupSensor
    private lateinit var pocketSensor: PocketSensor

    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            refreshSensors()
        }
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "Creating service")
        pickupSensor = PickupSensor(
            this,
            resources.getString(R.string.pickup_sensor_type),
            resources.getFloat(R.dimen.pickup_sensor_value),
        )
        pocketSensor = PocketSensor(
            this,
            resources.getString(R.string.pocket_sensor_type),
            resources.getFloat(R.dimen.pocket_sensor_value)
        )

        val screenStateFilter = IntentFilter()
        screenStateFilter.addAction(Intent.ACTION_SCREEN_ON)
        screenStateFilter.addAction(Intent.ACTION_SCREEN_OFF)
        registerReceiver(screenStateReceiver, screenStateFilter)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        refreshSensors()
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()

        unregisterReceiver(screenStateReceiver)
        pickupSensor.setListening(false)
        pocketSensor.setListening(false)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun refreshSensors() {
        val asleep = !getSystemService(PowerManager::class.java)!!.isInteractive
        val gesturesAllowed = asleep && Utils.isDozeEnabled(this) && !Utils.isAlwaysOnEnabled(this)
        pickupSensor.setListening(gesturesAllowed && Utils.isPickUpEnabled(this))
        pocketSensor.setListening(gesturesAllowed && Utils.isPocketEnabled(this))
    }

    companion object {
        private const val TAG = "DozeService"
    }
}
