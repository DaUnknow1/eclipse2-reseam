// SPDX-FileCopyrightText: 2024-2026 Eclipse 2 contributors
// SPDX-FileCopyrightText: 2026 eclipse2-reseam contributors
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("LocationSpoof")

package app.reseam.instagram.eclipse2.location

import app.reseam.instagram.settings.Eclipse2LocationSettings
import app.reseam.runtime.Export

private fun latitude(): Double = Eclipse2LocationSettings.spoofLatitude.value.toDoubleOrNull() ?: 0.0

private fun longitude(): Double = Eclipse2LocationSettings.spoofLongitude.value.toDoubleOrNull() ?: 0.0

private fun active(): Boolean = Eclipse2LocationSettings.spoofLocation.value

// Redirected from android.location.Location; the original location is ignored while spoofing.
@Export
fun getLatitude(ignored: Any?): Double = if (active()) latitude() else (ignored as? android.location.Location)?.latitude ?: 0.0

@Export
fun getLongitude(ignored: Any?): Double = if (active()) longitude() else (ignored as? android.location.Location)?.longitude ?: 0.0

@Export
fun isFromMockProvider(ignored: Any?): Boolean =
    if (active()) false else (ignored as? android.location.Location)?.isFromMockProvider ?: false
