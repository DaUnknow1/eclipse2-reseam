// SPDX-FileCopyrightText: 2024-2026 Eclipse 2 contributors
// SPDX-FileCopyrightText: 2026 eclipse2-reseam contributors
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("HighResImages")

package app.reseam.instagram.media.highres

import app.reseam.runtime.Export

/**
 * Picks the candidate with the largest pixel area, the way Eclipse-2's high-resolution image
 * feature does. Only real candidates are considered; no CDN URL is built.
 */
@Export
fun largest(candidates: List<Any?>?): Any? {
    if (candidates == null) return null
    var best: Any? = null
    var area = 0L
    for (candidate in candidates) {
        candidate ?: continue
        val width = dimension(candidate, "getWidth") ?: continue
        val height = dimension(candidate, "getHeight") ?: continue
        if (width <= 0 || height <= 0 || width > 65536 || height > 65536) continue
        val pixels = width.toLong() * height.toLong()
        if (pixels > area) {
            area = pixels
            best = candidate
        }
    }
    return best
}

private fun dimension(target: Any, getter: String): Int? =
    try {
        (target.javaClass.getMethod(getter).invoke(target) as? Number)?.toInt()
    } catch (_: Throwable) {
        null
    }
