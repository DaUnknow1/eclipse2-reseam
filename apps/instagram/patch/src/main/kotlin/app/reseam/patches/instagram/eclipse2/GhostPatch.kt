// SPDX-FileCopyrightText: 2024-2026 Eclipse 2 contributors
// SPDX-FileCopyrightText: 2026 eclipse2-reseam contributors
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.eclipse2

import app.reseam.instagram.ghost.bindings.PermanentView
import app.reseam.instagram.settings.Eclipse2GhostSettings
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.patch.Type
import app.reseam.patch.after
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
 * Eclipse-2's view-once handling: stop reporting view-once media as seen, and optionally make
 * view-once/view-twice media behave like permanent media.
 */
val eclipse2ViewOnce = patch(InstagramPatchStrings.eclipse2ViewOnce) {
    description(InstagramPatchStrings.eclipse2ViewOnceDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(
        instagramSettings,
        section(
            InstagramStrings.sectionGhostMode,
            Eclipse2GhostSettings.isGhostViewOnce,
            Eclipse2GhostSettings.permanentViewMode,
        ),
    )

    execute {
        gate(Eclipse2GhostSettings.isGhostViewOnce) {
            viewOnceSeen.alwaysReturn()
        }
        gate(Eclipse2GhostSettings.permanentViewMode) {
            viewModeParsers.forEach {
                after {
                    whenNotNull(result) { PermanentView.makePermanent(result) }
                }
            }
        }
    }
}

// The visual-only view-once "item seen" reporter; the voice sibling uses voice_media, not
// raven_media, so this query never matches it.
private val viewOnceSeen = method("viewOnceSeen") {
    strings("direct_v2/visual_threads/%s/item_seen/", "raven_media")
    returns(Type.Void)
    paramCount(3)
}

// IG 457 moved "archived_media_timestamp" into the shared string table; index 4527 is its entry.
// The media JSON parser is the one-argument method that loads it.
private val viewModeParsers = methods("viewModeParsers") {
    literals(4527L)
    paramCount(1)
}
