// SPDX-License-Identifier: Apache-2.0
package org.lineageos.settings.doze

internal enum class GestureAvailability {
    READY, MASTER_OFF, ALWAYS_ON, STALE_ALWAYS_ON, NO_SENSOR
}

/** One policy for visibility, enablement and status copy. Does not mutate settings. */
internal data class DozeUiState(
    val ambientEnabled: Boolean,
    val alwaysOnAvailable: Boolean,
    val alwaysOnEnabled: Boolean,
    val pickupConfigured: Boolean,
    val pickupPresent: Boolean,
    val pocketConfigured: Boolean,
    val pocketPresent: Boolean
) {
    val showGestures = pickupConfigured || pocketConfigured
    val pickupAvailable = pickupConfigured && pickupPresent
    val pocketAvailable = pocketConfigured && pocketPresent
    val availability = when {
        !ambientEnabled -> GestureAvailability.MASTER_OFF
        alwaysOnEnabled && !alwaysOnAvailable -> GestureAvailability.STALE_ALWAYS_ON
        alwaysOnEnabled -> GestureAvailability.ALWAYS_ON
        !pickupAvailable && !pocketAvailable -> GestureAvailability.NO_SENSOR
        else -> GestureAvailability.READY
    }
    val pickupEnabled = availability == GestureAvailability.READY && pickupAvailable
    val pocketEnabled = availability == GestureAvailability.READY && pocketAvailable
}
