// SPDX-FileCopyrightText: 2024-2026 Eclipse 2 contributors
// SPDX-FileCopyrightText: 2026 eclipse2-reseam contributors
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("NetworkDrop")

package app.reseam.instagram.eclipse2.network

import app.reseam.instagram.settings.Eclipse2AdsSettings
import app.reseam.instagram.settings.FeedSettings
import app.reseam.instagram.settings.GhostSettings
import app.reseam.instagram.settings.Eclipse2DistractionSettings
import app.reseam.instagram.settings.Eclipse2FeedSettings
import app.reseam.instagram.settings.Eclipse2GhostSettings
import app.reseam.instagram.settings.Eclipse2MessagesSettings
import app.reseam.runtime.Export
import java.lang.reflect.Field
import java.lang.reflect.Modifier
import java.net.URI

private val dead = URI.create("https://127.0.0.1/404")
private const val DEAD_URL = "https://127.0.0.1/404"

/**
 * Eclipse-2's network rules, applied to the request object before Instagram dispatches it. A
 * dropped request is pointed at a dead local URL instead of being cancelled, which keeps every
 * layer of the request chain happy.
 */
@Export
fun intercept(request: Any?) {
    request ?: return
    val uri = uriOf(request) ?: return
    if (!shouldDrop(uri)) return
    rewrite(request, uri)
}

private fun shouldDrop(uri: URI): Boolean {
    val host = uri.host
    val path = uri.path ?: return false

    if (GhostSettings.hideDmSeen.value &&
        path.contains("/threads/") && path.contains("/opened")
    ) {
        return true
    }
    if (GhostSettings.hideStorySeen.value && path.contains("/media/seen/")) return true
    if (Eclipse2GhostSettings.isGhostViewOnce.value && path.contains("/item_seen/")) return true
    if (GhostSettings.hideLiveSeen.value && path.contains("/heartbeat_and_get_viewer_count/")) return true
    if (Eclipse2GhostSettings.spoofLastSeen.value &&
        (path.contains("/push/setForegroundState/") ||
            path.contains("/accounts/update_active_status") ||
            path.contains("/notes/create_note") ||
            path.contains("/accounts/set_presence_disabled") ||
            path.contains("/banyan/banyan/") ||
            path.endsWith("/last_active/") ||
            path.contains("/presence/"))
    ) {
        return true
    }
    if (Eclipse2MessagesSettings.keepEphemeralMessages.value && path.contains("/mark_ephemeral_item_ranges_viewed")) {
        return true
    }
    if (Eclipse2DistractionSettings.disableStories.value &&
        (path.contains("/feed/reels_tray/") ||
            path.contains("feed/get_latest_reel_media/") ||
            path.contains("direct_v2/pending_inbox/?visual_message") ||
            path.contains("stories/hallpass/") ||
            path.contains("/api/v1/feed/reels_media_stream/"))
    ) {
        return true
    }
    if (Eclipse2DistractionSettings.disableFeed.value && path.endsWith("/feed/timeline/")) {
        return true
    }
    if (Eclipse2DistractionSettings.disableReels.value && !Eclipse2DistractionSettings.disableReelsExceptDM.value &&
        (path.endsWith("/qp/batch_fetch/") ||
            path.contains("api/v1/clips") ||
            path.contains("clips") ||
            path.contains("mixed_media") ||
            path.contains("mixed_media/discover/stream/"))
    ) {
        return true
    }
    if (Eclipse2DistractionSettings.disableReelsExceptDM.value) {
        if (path.startsWith("/api/v1/direct_v2/")) return false
        if ((path.startsWith("/api/v1/clips/") && uri.query != null &&
                (uri.query.contains("next_media_ids=") || uri.query.contains("max_id="))) ||
            path.contains("/clips/discover/") ||
            path.contains("/mixed_media/discover/stream/")
        ) {
            return true
        }
    }
    if (Eclipse2AdsSettings.removeMetaAI.value &&
        (path.contains("/ig_meta_ai_side_chat_send_contextual_query/") ||
            path.contains("/ig_meta_ai_side_chat_new_session/") ||
            path.contains("/create_ig_meta_ai_side_chat/") ||
            path.contains("/genai/response") ||
            host?.contains("aistudio.instagram.com") == true)
    ) {
        return true
    }
    if (Eclipse2AdsSettings.isAnalyticsBlocked.value &&
        (host?.contains("graph.instagram.com") == true ||
            host?.contains("graph.facebook.com") == true ||
            path.contains("/logging_client_events"))
    ) {
        return true
    }
    if (FeedSettings.hideAds.value &&
        (path.contains("profile_ads/get_profile_ads/") ||
            path.contains("/async_ads/") ||
            path.contains("/feed/injected_reels_media/") ||
            path == "/api/v1/ads/graphql/")
    ) {
        return true
    }
    if (Eclipse2DistractionSettings.disableExplore.value &&
        (path.contains("/discover/topical_explore") ||
            (host?.contains("i.instagram.com") == true && path.contains("/api/v1/fbsearch/top_serp/")))
    ) {
        return true
    }
    if (Eclipse2DistractionSettings.disableComments.value &&
        path.contains("/api/v1/media/") && path.contains("comments/")
    ) {
        return true
    }
    if (Eclipse2FeedSettings.disableDiscoverPeople.value &&
        (path.contains("/discover/ayml/") || path.contains("discover/chaining/"))
    ) {
        return true
    }
    return false
}

private fun rewrite(request: Any, original: URI) {
    val originalText = original.toString()
    val originalPath = original.path
    for (field in fields(request.javaClass)) {
        val value = try {
            field.get(request)
        } catch (_: Throwable) {
            continue
        }
        try {
            when {
                value is URI -> field.set(request, dead)
                value is String && value.startsWith("http") &&
                    (value == originalText || (originalPath != null && originalPath.isNotEmpty() && value.contains(originalPath))) ->
                    field.set(request, DEAD_URL)
            }
        } catch (_: Throwable) {
            // Leave this field alone.
        }
    }
}

private fun uriOf(request: Any): URI? {
    for (field in fields(request.javaClass)) {
        val value = try {
            field.get(request)
        } catch (_: Throwable) {
            continue
        }
        if (value is URI) return value
    }
    return null
}

private fun fields(cls: Class<*>): List<Field> =
    cls.declaredFields.filter { !Modifier.isStatic(it.modifiers) }.onEach {
        try {
            it.isAccessible = true
        } catch (_: Throwable) {
            // Skip inaccessible fields.
        }
    }
