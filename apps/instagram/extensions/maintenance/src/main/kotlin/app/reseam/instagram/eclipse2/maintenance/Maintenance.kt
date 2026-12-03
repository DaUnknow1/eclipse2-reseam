// SPDX-FileCopyrightText: 2024-2026 Eclipse 2 contributors
// SPDX-FileCopyrightText: 2026 eclipse2-reseam contributors
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Maintenance")

package app.reseam.instagram.eclipse2.maintenance

import android.app.Application
import app.reseam.instagram.settings.Eclipse2AppSettings
import app.reseam.runtime.Export
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Eclipse-2's app housekeeping: clear the cache when it grows past the chosen size, and save a
 * crash report instead of losing it.
 */
@Export
fun init(application: Application?) {
    application ?: return
    if (Eclipse2AppSettings.autoClearCache.value) clearCache(application)
    if (Eclipse2AppSettings.crashReports.value) installCrashHandler(application)
}

private fun clearCache(application: Application) {
    val limit = (Eclipse2AppSettings.autoClearCacheSizeMb.value * 1024 * 1024).toLong()
    val cache = application.cacheDir ?: return
    if (sizeOf(cache) <= limit) return
    runCatching { cache.listFiles()?.forEach { it.deleteRecursively() } }
}

private fun sizeOf(file: File): Long =
    if (file.isFile) file.length() else file.listFiles()?.sumOf(::sizeOf) ?: 0L

private fun installCrashHandler(application: Application) {
    val previous = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
        runCatching { write(application, thread, throwable) }
        previous?.uncaughtException(thread, throwable)
    }
}

private fun write(application: Application, thread: Thread, throwable: Throwable) {
    val folder = File(application.filesDir, "eclipse2-crashes").apply { mkdirs() }
    val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
    val stack = StringWriter().also { throwable.printStackTrace(PrintWriter(it)) }.toString()
    File(folder, "crash-$stamp.txt").writeText(
        "thread: ${thread.name}\nwhen: $stamp\n\n$stack",
    )
}
