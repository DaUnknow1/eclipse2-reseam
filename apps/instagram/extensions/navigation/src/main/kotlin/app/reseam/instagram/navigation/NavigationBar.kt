// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("NavigationBar")

package app.reseam.instagram.navigation

import app.reseam.instagram.settings.Eclipse2NavigationSettings
import app.reseam.instagram.settings.NavigationSettings
import app.reseam.runtime.Export

// The first name is the tab Instagram builds when the server didn't send one.
private val tabNames =
    mapOf(
        "home" to listOf("FEED"),
        "reels" to listOf("CLIPS"),
        "messages" to listOf("DIRECT"),
        "search" to listOf("SEARCH"),
        "notifications" to listOf("NEWS"),
        "create" to listOf("CREATION", "SHARE"),
        "profile" to listOf("PROFILE"),
    )

// Reseam settings open from the profile, so a bar without it has no way back to them.
private const val PROFILE = "profile"

private val slots =
    listOf(NavigationSettings.firstTab, NavigationSettings.secondTab, NavigationSettings.thirdTab, NavigationSettings.fourthTab, NavigationSettings.fifthTab)

private var visibleTabs: List<Any> = emptyList()

@Export
fun arrange(tabs: List<Any>): List<Any> {
    val all = (tabs.firstOrNull() as? Enum<*>)?.declaringJavaClass?.enumConstants ?: return tabs
    val order = slots.map { it.value }.let { if (PROFILE in it) it else it + PROFILE }.distinct()
    val hidden = hiddenTabs()
    return order
        .filterNot { it in hidden }
        .mapNotNull { tabNames[it] }
        .mapNotNull { names -> tabs.firstOrNull { (it as Enum<*>).name in names } ?: all.firstOrNull { it.name == names.first() } }
        .also { visibleTabs = it }
}

@Export
fun landingTab(tab: Any): Any = if (visibleTabs.isEmpty() || tab in visibleTabs) tab else visibleTabs.first()

// Eclipse-2's individual hide switches. The profile stays so Reseam settings remain reachable.
private fun hiddenTabs(): Set<String> {
    val hidden = mutableSetOf<String>()
    if (Eclipse2NavigationSettings.hideTabHome.value) hidden += "home"
    if (Eclipse2NavigationSettings.hideTabReels.value) hidden += "reels"
    if (Eclipse2NavigationSettings.hideTabCreate.value) hidden += "create"
    if (Eclipse2NavigationSettings.hideTabMessages.value) hidden += "messages"
    if (Eclipse2NavigationSettings.hideTabActivity.value) hidden += "notifications"
    if (Eclipse2NavigationSettings.hideTabProfile.value) hidden += PROFILE
    return hidden
}
