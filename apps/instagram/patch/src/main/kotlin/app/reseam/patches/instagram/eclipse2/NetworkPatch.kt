// SPDX-FileCopyrightText: 2024-2026 Eclipse 2 contributors
// SPDX-FileCopyrightText: 2026 eclipse2-reseam contributors
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.eclipse2

import app.reseam.instagram.eclipse2.network.bindings.NetworkDrop
import app.reseam.instagram.settings.Eclipse2AdsSettings
import app.reseam.instagram.settings.FeedSettings
import app.reseam.instagram.settings.GhostSettings
import app.reseam.instagram.settings.Eclipse2DistractionSettings
import app.reseam.instagram.settings.Eclipse2FeedSettings
import app.reseam.instagram.settings.Eclipse2GhostSettings
import app.reseam.instagram.settings.Eclipse2MessagesSettings
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.patch.Type
import app.reseam.patch.before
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
 * Eclipse-2's network rules: ghost seen/story/view-once/live, last-seen spoofing, ephemeral
 * keeps, analytics and ads, Explore/comments blocking and Discover people. The decision is made
 * inside the extension from the live settings, so one hook covers every switch.
 */
val eclipse2Network = patch(InstagramPatchStrings.eclipse2Network) {
    description(InstagramPatchStrings.eclipse2NetworkDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(
        instagramSettings,
        section(
            InstagramStrings.sectionPrivacy,
            GhostSettings.hideDmSeen,
            GhostSettings.hideStorySeen,
            Eclipse2GhostSettings.isGhostViewOnce,
            GhostSettings.hideLiveSeen,
            Eclipse2GhostSettings.spoofLastSeen,
            Eclipse2MessagesSettings.keepEphemeralMessages,
            Eclipse2AdsSettings.isAnalyticsBlocked,
            FeedSettings.hideAds,
            Eclipse2DistractionSettings.disableStories,
            Eclipse2DistractionSettings.disableFeed,
            Eclipse2DistractionSettings.disableReels,
            Eclipse2DistractionSettings.disableReelsExceptDM,
            Eclipse2DistractionSettings.disableExplore,
            Eclipse2DistractionSettings.disableComments,
            Eclipse2AdsSettings.removeMetaAI,
            Eclipse2FeedSettings.disableDiscoverPeople,
        ),
    )

    execute {
        tigonStart.forEach {
            before { NetworkDrop.intercept(param(0)) }
        }
    }
}

private val tigonLayer = klass("com.instagram.api.tigon.TigonServiceLayer")

private val tigonStart = methods("tigonStart") {
    inClass(tigonLayer)
    name("startRequest")
    paramCount(3)
    returns(Type.Void)
}
