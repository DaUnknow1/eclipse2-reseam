// SPDX-FileCopyrightText: 2024-2026 Eclipse 2 contributors
// SPDX-FileCopyrightText: 2026 eclipse2-reseam contributors
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ExtrasUi")

package app.reseam.instagram.eclipse2.extras

import app.reseam.runtime.Export
import java.lang.reflect.Field
import java.lang.reflect.Modifier

private const val CONTACTS = "com.bloks.www.bloks.ig.ndx.ci.entry.screen"
private const val LOCATION = "com.bloks.www.bloks.ig.ndx.ls.entry.screen"

/** True when this Bloks launcher is the optional contacts or location onboarding page. */
@Export
fun isOnboardingPrompt(owner: Any?): Boolean {
    owner ?: return false
    for (field in fields(owner.javaClass, String::class.java)) {
        val value = try {
            field.get(owner) as? String
        } catch (_: Throwable) {
            null
        }
        if (value == CONTACTS || value == LOCATION) return true
    }
    return false
}

/** Turns a swipe-to-camera position into a spring-back to the feed. */
@Export
fun redirectSwipe(config: Any?) {
    config ?: return
    val fromSwipe = fields(config.javaClass, String::class.java).any { field ->
        try {
            field.get(config) == "swipe"
        } catch (_: Throwable) {
            false
        }
    }
    if (!fromSwipe) return
    for (field in fields(config.javaClass, Float::class.javaPrimitiveType!!)) {
        try {
            if (field.getFloat(config) < 0f) field.setFloat(config, 0f)
        } catch (_: Throwable) {
            // Leave the field alone.
        }
    }
}

private fun fields(cls: Class<*>, type: Class<*>): List<Field> =
    cls.declaredFields.filter { field ->
        field.type == type && !Modifier.isStatic(field.modifiers)
    }.onEach {
        try {
            it.isAccessible = true
        } catch (_: Throwable) {
            // Skip inaccessible fields.
        }
    }
