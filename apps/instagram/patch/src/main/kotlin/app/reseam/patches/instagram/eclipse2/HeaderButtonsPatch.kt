// SPDX-FileCopyrightText: 2024-2026 Eclipse 2 contributors
// SPDX-FileCopyrightText: 2026 eclipse2-reseam contributors
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.eclipse2

import app.reseam.instagram.eclipse2.ui.bindings.HeaderButtons
import app.reseam.instagram.settings.Eclipse2MessagesSettings
import app.reseam.instagram.settings.Eclipse2ProfileSettings
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.patch.appEntry
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck

/**
 * Eclipse-2's header-button hiding: the Threads button on profiles and the Blend button in DM
 * threads. Both read their setting on every layout pass, so toggling needs no restart.
 */
val eclipse2HeaderButtons = patch(InstagramPatchStrings.eclipse2HeaderButtons) {
    description(InstagramPatchStrings.eclipse2HeaderButtonsDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(
        instagramSettings,
        section(
            InstagramStrings.sectionAppearance,
            Eclipse2ProfileSettings.hideThreadsButton,
            Eclipse2MessagesSettings.hideDmBlend,
        ),
    )

    execute {
        appEntry { HeaderButtons.init(application) }
    }
}
