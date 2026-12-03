// SPDX-FileCopyrightText: 2024-2026 Eclipse 2 contributors
// SPDX-FileCopyrightText: 2026 eclipse2-reseam contributors
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.eclipse2

import app.reseam.instagram.eclipse2.maintenance.bindings.Maintenance
import app.reseam.instagram.settings.Eclipse2AppSettings
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.patch.appEntry
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck

/**
 * Eclipse-2's app housekeeping: auto-clear cache and crash reports.
 */
val eclipse2Maintenance = patch(InstagramPatchStrings.eclipse2Maintenance) {
    description(InstagramPatchStrings.eclipse2MaintenanceDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(
        instagramSettings,
        section(
            InstagramStrings.sectionAppearance,
            Eclipse2AppSettings.autoClearCache,
            Eclipse2AppSettings.autoClearCacheSizeMb,
            Eclipse2AppSettings.crashReports,
        ),
    )

    execute {
        appEntry { Maintenance.init(application) }
    }
}
