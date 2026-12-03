// SPDX-FileCopyrightText: 2024-2026 Eclipse 2 contributors
// SPDX-FileCopyrightText: 2026 eclipse2-reseam contributors
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("FeedUfi")

package app.reseam.instagram.eclipse2.feed

import app.reseam.instagram.settings.Eclipse2FeedSettings
import app.reseam.runtime.Export
import java.lang.reflect.Field
import java.lang.reflect.Modifier

// Labels in the UFI state's Kotlin data-class toString(); they survive obfuscation.
private const val SHARE = ", isShareEnabled="
private const val SHARE_COUNT = ", shouldShowShareCountInUfi="
private const val SAVE = ", isSaveEnabled="
private const val REPOST = ", isRepostButtonEnabled="
private const val LIKE_COUNT = ", shouldShowLikeCountInUfi="
private val labels = listOf(SHARE, SHARE_COUNT, SAVE, REPOST, LIKE_COUNT)

private val lock = Any()
private var fields: Map<String, Field>? = null
private var resolveFailed = false

/**
 * Clears the chosen booleans on a freshly built feed UFI state, the same state Instagram builds
 * for a post with sharing or saving turned off. The object has not been published yet.
 */
@Export
fun apply(state: Any?) {
    state ?: return
    val hiddenShare = Eclipse2FeedSettings.hideFeedShareButton.value
    if (!hiddenShare &&
        !Eclipse2FeedSettings.hideFeedSaveButton.value &&
        !Eclipse2FeedSettings.hideFeedRepostButton.value &&
        !Eclipse2FeedSettings.hideFeedLikeCount.value
    ) {
        return
    }
    val map = fieldsFor(state) ?: return
    if (hiddenShare) {
        clear(map, state, SHARE)
        clear(map, state, SHARE_COUNT)
    }
    if (Eclipse2FeedSettings.hideFeedSaveButton.value) clear(map, state, SAVE)
    if (Eclipse2FeedSettings.hideFeedRepostButton.value) clear(map, state, REPOST)
    if (Eclipse2FeedSettings.hideFeedLikeCount.value) clear(map, state, LIKE_COUNT)
}

private fun fieldsFor(state: Any): Map<String, Field>? {
    fields?.let { return it }
    if (resolveFailed) return null
    synchronized(lock) {
        fields?.let { return it }
        if (resolveFailed) return null
        return try {
            resolve(state, labels).also { fields = it }
        } catch (_: Throwable) {
            resolveFailed = true
            null
        }
    }
}

private fun clear(map: Map<String, Field>, state: Any, label: String) {
    try {
        map[label]?.setBoolean(state, false)
    } catch (_: Throwable) {
        // Leave the field alone.
    }
}

// Field names are obfuscated, so each label is matched by flipping a boolean and seeing which
// printed value changes. Every original value is restored.
private fun resolve(state: Any, wanted: List<String>): Map<String, Field> {
    val base = state.toString()
    val present = wanted.filter { valueAfter(base, it) != null }
    if (present.isEmpty()) return emptyMap()
    val hits = present.associateWith { mutableListOf<Field>() }
    for (field in booleanFields(state.javaClass)) {
        val original = try {
            field.getBoolean(state)
        } catch (_: Throwable) {
            continue
        }
        val flipped = try {
            field.setBoolean(state, !original)
            state.toString()
        } catch (_: Throwable) {
            continue
        } finally {
            try {
                field.setBoolean(state, original)
            } catch (_: Throwable) {
                // Best effort.
            }
        }
        for (label in present) {
            if (valueAfter(flipped, label) != valueAfter(base, label)) hits.getValue(label).add(field)
        }
    }
    return hits.filterValues { it.size == 1 }.mapValues { it.value.single() }
}

private fun valueAfter(text: String, label: String): String? {
    val at = text.indexOf(label)
    if (at < 0) return null
    val start = at + label.length
    return when {
        text.startsWith("true", start) -> "true"
        text.startsWith("false", start) -> "false"
        else -> null
    }
}

private fun booleanFields(cls: Class<*>): List<Field> =
    cls.declaredFields.filter { field ->
        field.type == Boolean::class.javaPrimitiveType && !Modifier.isStatic(field.modifiers)
    }.onEach {
        try {
            it.isAccessible = true
        } catch (_: Throwable) {
            // Skip inaccessible fields below.
        }
    }
