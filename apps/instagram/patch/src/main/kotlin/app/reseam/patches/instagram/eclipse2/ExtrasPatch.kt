// SPDX-FileCopyrightText: 2024-2026 Eclipse 2 contributors
// SPDX-FileCopyrightText: 2026 eclipse2-reseam contributors
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.eclipse2

import app.reseam.instagram.settings.Eclipse2GhostSettings
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck

/**
 * Eclipse-2's airplane mode. MQTT starts are rejected and incoming realtime events are dropped,
 * so presence, typing, live views and incoming calls never arrive. REST browsing keeps working.
 */
val eclipse2Extras = patch(InstagramPatchStrings.eclipse2Extras) {
    description(InstagramPatchStrings.eclipse2ExtrasDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(
        instagramSettings,
        section(
            InstagramStrings.sectionEclipse2Extras,
            Eclipse2GhostSettings.airplaneMode,
        ),
    )

    execute {
        gate(Eclipse2GhostSettings.airplaneMode) {
            realtimeStart.alwaysReturn()
            realtimeEvents.forEach { alwaysReturn() }
        }
    }
}

private val realtimeManager = klass("com.instagram.realtimeclient.RealtimeClientManager")

private val realtimeStart = method("realtimeStart") {
    inClass(realtimeManager)
    name("startMqttClient")
}

private val realtimeEvents = methods("realtimeEvents") {
    inClass(klass("com.instagram.realtimeclient.MainRealtimeEventHandler"))
    name("onRealtimeEvent")
}
