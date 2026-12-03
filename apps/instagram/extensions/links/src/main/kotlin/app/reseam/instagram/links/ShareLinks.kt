// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2024-2026 Eclipse 2 contributors
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ShareLinks")

package app.reseam.instagram.links

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.BaseBundle
import app.reseam.instagram.settings.LinkSettings
import app.reseam.runtime.Export

private val instagramLink = Regex("""https?://(?:www\.)?instagram\.com/\S*""")

// Embed hosts mirror posts and Reels, not profiles or stories.
private val postPath = Regex("""^/(?:p|reel|reels|tv)/""")

// Only params that identify the sharer or session; they never change what the link opens.
private val trackingKeys =
    setOf("igshid", "igsh", "ig_rid", "ig_mid", "stkn", "story_media_id", "saved_by", "saved-by", "psln")

@Export
fun setPrimaryClip(clipboard: ClipboardManager, clip: ClipData) = clipboard.setPrimaryClip(rewrite(clip))

@Export
fun setText(clipboard: android.text.ClipboardManager, text: CharSequence?) = clipboard.setText(rewrite(text?.toString()))

@Export
fun putString(bundle: BaseBundle, key: String?, value: String?) = bundle.putString(key, rewrite(value))

@Export
fun putExtra(intent: Intent, key: String?, value: String?): Intent = intent.putExtra(key, rewrite(value))

@Export
fun putExtraText(intent: Intent, key: String?, value: CharSequence?): Intent =
    intent.putExtra(key, rewrite(value?.toString()))

@Export
fun sanitizeChooser(target: Intent?): Intent? {
    target ?: return null
    val text = target.getCharSequenceExtra(Intent.EXTRA_TEXT)
    if (text != null) {
        val cleaned = rewrite(text.toString())
        if (cleaned != text) target.putExtra(Intent.EXTRA_TEXT, cleaned)
    }
    val clip = target.clipData
    if (clip != null) target.clipData = rewrite(clip)
    return target
}

private fun rewrite(clip: ClipData): ClipData {
    val text = clip.takeIf { it.itemCount == 1 }?.getItemAt(0)?.text?.toString() ?: return clip
    val rewritten = rewrite(text)
    return if (rewritten == text) clip else ClipData.newPlainText(clip.description.label, rewritten)
}

private fun rewrite(text: String?): String? = text?.let { instagramLink.replace(it) { link -> rewriteLink(link.value) } }

private fun rewriteLink(link: String): String {
    val uri = Uri.parse(link)
    val host = providerHost()?.takeIf { postPath.containsMatchIn(uri.path.orEmpty()) }
    val stripAll = LinkSettings.cleanShareLinks.value
    val stripTracking = LinkSettings.disableTrackingLinks.value
    if (host == null && !stripAll && !stripTracking) return link
    return uri.buildUpon()
        .apply { if (host != null) authority(host) }
        .apply {
            when {
                stripAll -> clearQuery().fragment(null)
                stripTracking -> stripTrackingParams(uri)
            }
        }
        .build()
        .toString()
}

private fun Uri.Builder.stripTrackingParams(uri: Uri) {
    val kept = uri.queryParameterNames.filterNot(::isTrackingParam)
    clearQuery()
    kept.forEach { name -> uri.getQueryParameters(name).forEach { appendQueryParameter(name, it) } }
}

private fun isTrackingParam(key: String): Boolean {
    val lower = key.lowercase()
    return lower in trackingKeys || lower.startsWith("utm_") || (lower.length == 4 && lower.all { it in 'a'..'z' })
}

private fun providerHost(): String? =
    when (val provider = LinkSettings.shareLinkProvider.value) {
        "off" -> null
        "custom" -> LinkSettings.customShareLinkHost.value.trim().substringAfter("://").trimEnd('/').ifEmpty { null }
        else -> provider
    }
