// SPDX-FileCopyrightText: 2024-2026 Eclipse 2 contributors
// SPDX-FileCopyrightText: 2026 eclipse2-reseam contributors
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("HeaderButtons")

package app.reseam.instagram.eclipse2.ui

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import app.reseam.instagram.settings.Eclipse2MessagesSettings
import app.reseam.instagram.settings.Eclipse2ProfileSettings
import app.reseam.runtime.Export

private const val PROFILE_BAR = "right_action_bar_buttons"
private const val DM_HEADER = "header_right_buttons"

/**
 * Hides two header buttons that have no id of their own: the Threads button in a profile action
 * bar and the Blend button in a DM thread header. Both are matched by content description inside
 * those containers only, and re-hidden whenever Instagram rebuilds the header.
 */
@Export
fun init(application: Application?) {
    application ?: return
    application.registerActivityLifecycleCallbacks(
        object : Application.ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, state: Bundle?) {}

            override fun onActivityStarted(activity: Activity) {}

            override fun onActivityResumed(activity: Activity) {
                val decor = activity.window?.decorView ?: return
                if (decor.getTag(0x7e1c0de1) != null) return
                decor.setTag(0x7e1c0de1, true)
                decor.viewTreeObserver.addOnGlobalLayoutListener { scan(decor, activity) }
                scan(decor, activity)
            }

            override fun onActivityPaused(activity: Activity) {}

            override fun onActivityStopped(activity: Activity) {}

            override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) {}

            override fun onActivityDestroyed(activity: Activity) {}
        }
    )
}

private fun scan(decor: View, activity: Activity) {
    val resources = activity.resources
    val pkg = activity.packageName
    if (Eclipse2ProfileSettings.hideThreadsButton.value) {
        hideIn(decor.findViewById(resources.getIdentifier(PROFILE_BAR, "id", pkg)), "Threads", prefix = false)
    }
    if (Eclipse2MessagesSettings.hideDmBlend.value) {
        hideIn(decor.findViewById(resources.getIdentifier(DM_HEADER, "id", pkg)), "Blend", prefix = true)
    }
}

private fun hideIn(container: View?, word: String, prefix: Boolean) {
    val group = container as? ViewGroup ?: return
    for (index in 0 until group.childCount) {
        val child = group.getChildAt(index) ?: continue
        val description = child.contentDescription?.toString() ?: continue
        val match = if (prefix) description.startsWith(word) else description.contains(word)
        if (match && child.visibility != View.GONE) child.visibility = View.GONE
    }
}
