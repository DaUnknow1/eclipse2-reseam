// SPDX-FileCopyrightText: 2024-2026 Eclipse 2 contributors
// SPDX-FileCopyrightText: 2026 eclipse2-reseam contributors
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.eclipse2

import app.reseam.instagram.settings.Eclipse2MessagesSettings
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.instagram.shim.bindings.Shim
import app.reseam.patch.Type
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck

/**
 * Eclipse-2's "Hide Notes in Messages". On IG 457 the inbox tray is a Jetpack Compose lambda
 * tagged "DirectInboxNotesTray"; returning Unit leaves that group empty.
 */
val eclipse2HideNotesTray = patch(InstagramPatchStrings.eclipse2HideNotesTray) {
    description(InstagramPatchStrings.eclipse2HideNotesTrayDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(instagramSettings, section(InstagramStrings.sectionMessages, Eclipse2MessagesSettings.hideNotesTray))

    execute {
        gate(Eclipse2MessagesSettings.hideNotesTray) {
            notesTray.before { returnValue(Shim.kotlinUnit()) }
        }
    }
}

private val notesTray = method("notesTray") {
    strings("DirectInboxNotesTray")
    name("invoke")
    returns(Type.Object)
    paramCount(3)
}
