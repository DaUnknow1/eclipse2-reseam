// SPDX-FileCopyrightText: 2024-2026 Eclipse 2 contributors
// SPDX-FileCopyrightText: 2026 eclipse2-reseam contributors
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PermanentView")

package app.reseam.instagram.ghost

import app.reseam.runtime.Export
import java.lang.reflect.Field
import java.lang.reflect.Modifier

private val ephemeral = setOf("once", "replayable")

/**
 * Rewrites the media model's view-mode string from "once"/"replayable" to "permanent", so
 * Instagram renders it as ordinary re-viewable media.
 */
@Export
fun makePermanent(media: Any?) {
    media ?: return
    for (field in stringFields(media.javaClass)) {
        val value = try {
            field.get(media) as? String
        } catch (_: Throwable) {
            null
        } ?: continue
        if (value !in ephemeral) continue
        try {
            field.set(media, "permanent")
        } catch (_: Throwable) {
            // Leave the field alone.
        }
    }
}

private fun stringFields(cls: Class<*>): List<Field> =
    cls.declaredFields.filter { field ->
        field.type == String::class.java && !Modifier.isStatic(field.modifiers)
    }.onEach {
        try {
            it.isAccessible = true
        } catch (_: Throwable) {
            // Skip inaccessible fields.
        }
    }
