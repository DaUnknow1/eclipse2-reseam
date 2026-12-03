// SPDX-FileCopyrightText: 2024-2026 Eclipse 2 contributors
// SPDX-FileCopyrightText: 2026 eclipse2-reseam contributors
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.eclipse2

import app.reseam.instagram.settings.Eclipse2PostMenuSettings
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.patch.Type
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
 * Eclipse-2's "Always upload at highest quality". Instagram stores the user's choice as the int
 * preference "high_quality_media_upload" and one helper turns it into the boolean every upload
 * path asks for, so forcing that helper true reuses Instagram's own highest-quality path.
 */
val eclipse2MaxUploadQuality = patch(InstagramPatchStrings.eclipse2MaxUploadQuality) {
    description(InstagramPatchStrings.eclipse2MaxUploadQualityDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(instagramSettings, section(InstagramStrings.sectionPostMenu, Eclipse2PostMenuSettings.maxUploadQuality))

    execute {
        gate(Eclipse2PostMenuSettings.maxUploadQuality) {
            highestQualityUploads.forEach { alwaysReturn(true) }
        }
    }
}

// IG 457 moved the literal into a shared (int) -> String table. Index 0x322 is the string.
private val uploadQualityTable = method("uploadQualityTable") {
    strings("high_quality_media_upload")
    params(Type.Int)
    returns(Type.String)
}

private val highestQualityUploads = methods("highestQualityUploads") {
    literals(0x322L)
    calls(uploadQualityTable)
    returns(Type.Boolean)
}
