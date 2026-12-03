// SPDX-FileCopyrightText: 2024-2026 Eclipse 2 contributors
// SPDX-FileCopyrightText: 2026 eclipse2-reseam contributors
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.eclipse2

import app.reseam.instagram.settings.Eclipse2DeveloperSettings
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.patch.Type
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck

/**
 * Eclipse-2's build-expired popup removal. The popup is shown from one method that reads the
 * "lockout_active" preference; making it a no-op blocks the lockout, snooze and force-update
 * paths at once.
 */
val eclipse2BuildExpired = patch(InstagramPatchStrings.eclipse2BuildExpired) {
    description(InstagramPatchStrings.eclipse2BuildExpiredDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(instagramSettings, section(InstagramStrings.sectionDeveloper, Eclipse2DeveloperSettings.removeBuildExpiredPopup))

    execute {
        gate(Eclipse2DeveloperSettings.removeBuildExpiredPopup) {
            buildExpiredShow.alwaysReturn()
        }
    }
}

private val buildExpiredShow = method("buildExpiredShow") {
    strings("lockout_active")
    returns(Type.Void)
    hasParam("androidx.fragment.app.FragmentActivity")
}
