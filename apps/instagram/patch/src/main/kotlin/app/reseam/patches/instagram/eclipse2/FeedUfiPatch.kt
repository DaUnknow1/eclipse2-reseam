// SPDX-FileCopyrightText: 2024-2026 Eclipse 2 contributors
// SPDX-FileCopyrightText: 2026 eclipse2-reseam contributors
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.eclipse2

import app.reseam.instagram.eclipse2.feed.bindings.FeedUfi
import app.reseam.instagram.settings.Eclipse2FeedSettings
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck

/**
 * Eclipse-2's feed UFI buttons: hide share, save, repost and the like count under feed posts.
 * The renderer reads a boolean state built per post, so clearing those flags is the same state
 * Instagram builds when the post disables the control.
 */
val eclipse2FeedUfi = patch(InstagramPatchStrings.eclipse2FeedUfi) {
    description(InstagramPatchStrings.eclipse2FeedUfiDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(
        instagramSettings,
        section(
            InstagramStrings.sectionFeed,
            Eclipse2FeedSettings.hideFeedShareButton,
            Eclipse2FeedSettings.hideFeedSaveButton,
            Eclipse2FeedSettings.hideFeedRepostButton,
            Eclipse2FeedSettings.hideFeedLikeCount,
        ),
    )

    execute {
        // All four switches are read inside the extension, so one hook covers them.
        feedUfiCtors.forEach { after { FeedUfi.apply(thisObject) } }
    }
}

private val feedUfiState = klass("feedUfiState") {
    strings("MediaUfiUiState(mediaForActionHandler=")
}

private val feedUfiCtors = methods("feedUfiCtors") {
    inClass(feedUfiState)
    name("<init>")
    returns(Type.Void)
}
