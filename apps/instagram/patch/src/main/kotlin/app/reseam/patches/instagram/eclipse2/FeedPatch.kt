// SPDX-FileCopyrightText: 2024-2026 Eclipse 2 contributors
// SPDX-FileCopyrightText: 2026 eclipse2-reseam contributors
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.eclipse2

import app.reseam.instagram.settings.Eclipse2FeedSettings
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck

/**
 * Eclipse-2 feed tweaks: never truncate captions, and drop community notes.
 */
val eclipse2Feed = patch(InstagramPatchStrings.eclipse2Feed) {
    description(InstagramPatchStrings.eclipse2FeedDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(
        instagramSettings,
        section(
            InstagramStrings.sectionFeed,
            Eclipse2FeedSettings.expandCaptions,
            Eclipse2FeedSettings.hideCommunityNotes,
        ),
    )

    execute {
        // The caption builder calls a shared line-truncation helper with maxLines. Raising that
        // argument only at this call site leaves the helper's other callers alone.
        gate(Eclipse2FeedSettings.expandCaptions) {
            captionBuilder.points("captionTruncateCalls") {
                invokeStatic {
                    returns(Type.CharSequence)
                    paramCount(6)
                    hasParam(Type.Int)
                    hasParam(Type.Boolean)
                }
            }.forEach {
                captureArgumentAs("maxLines", 4, Type.Int).before {
                    capture("maxLines").assign(int(Int.MAX_VALUE))
                }
            }
        }

        // The note is media_overlay_info.notes_bloks_data, read through one getter that already
        // tolerates null. The overlay itself stays, since it also carries sensitive-content info.
        gate(Eclipse2FeedSettings.hideCommunityNotes) {
            notesGetter.alwaysReturnNull()
        }
    }
}

private val captionBuilder = method("captionBuilder") {
    strings(" [...]")
    paramCount(7)
    returns("android.text.SpannableStringBuilder")
}

private val notesGetter = method("notesGetter") {
    inClass(klass("com.instagram.api.schemas.ImmutablePandoMediaOverlayPayloadSchema"))
    paramCount(0)
    literals(0xc2d475aL)
}
