// SPDX-FileCopyrightText: 2024-2026 Eclipse 2 contributors
// SPDX-FileCopyrightText: 2026 eclipse2-reseam contributors
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.eclipse2

import app.reseam.instagram.eclipse2.location.bindings.LocationSpoof
import app.reseam.instagram.settings.Eclipse2LocationSettings
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck

/**
 * Eclipse-2's GPS spoof. Instagram reads coordinates through android.location.Location, so the
 * three getters are redirected at every app call site; the extension decides at runtime.
 */
val eclipse2Location = patch(InstagramPatchStrings.eclipse2Location) {
    description(InstagramPatchStrings.eclipse2LocationDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(
        instagramSettings,
        section(
            InstagramStrings.sectionEclipse2Extras,
            Eclipse2LocationSettings.spoofLocation,
            Eclipse2LocationSettings.spoofLatitude,
            Eclipse2LocationSettings.spoofLongitude,
        ),
    )

    execute {
        bytecode.redirectCalls("android.location.Location", "getLatitude", LocationSpoof.getLatitude)
        bytecode.redirectCalls("android.location.Location", "getLongitude", LocationSpoof.getLongitude)
        bytecode.redirectCalls("android.location.Location", "isFromMockProvider", LocationSpoof.isFromMockProvider)
    }
}
