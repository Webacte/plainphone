// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The Plainphone authors
package org.plainphone.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import org.plainphone.app.catalog.InstallWindow
import org.plainphone.app.sync.SyncScheduler

/**
 * Puts the lock back after a reboot, an app update or the end of a maintenance unlock, and
 * switches school time and bedtime on and off. Boot and updates also start a sync.
 *
 * Not exported: only same-app explicit [Intent]s and [android.app.PendingIntent]s reach this
 * receiver. System boot / package-replaced go through [BootRelockReceiver].
 */
class RelockReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED, ACTION_RELOCK -> {
                val pending = goAsync()
                val reason = intent.action ?: "relock"
                if (intent.action == ACTION_RELOCK) {
                    Lock.applyAsync(context, reason) { pending.finish() }
                } else {
                    Lock.recoverInstallAsync(context, reason, force = true) {
                        try {
                            SyncScheduler.onBoot(context)
                        } finally {
                            Lock.applyAsync(context, reason) { pending.finish() }
                        }
                    }
                }
            }
            ACTION_INSTALL_DONE -> InstallWindow.close(context, "install window ended")
            ACTION_WINDOW -> {
                val pending = goAsync()
                Lock.applyIfNeededAsync(context, "school time or bedtime starts or ends") { pending.finish() }
            }
            // Light path: unhide system Contacts only (no Private DNS / full apply). Safe under Strong.
            // Production builds only accept this via same-app explicit intents (receiver not exported).
            ACTION_UNHIDE_CONTACTS -> {
                val device = AndroidDeviceControls(context)
                val store = PrefsHiddenAppsStore(context)
                val shown = AndroidDeviceControls.SYSTEM_CONTACTS_PACKAGES.filter { pkg ->
                    runCatching { device.setHidden(pkg, false) || !device.isHidden(pkg) }.getOrDefault(false)
                }
                if (shown.isNotEmpty()) store.save(store.load() - shown.toSet())
            }
        }
    }

    companion object {
        const val ACTION_RELOCK = "org.plainphone.app.RELOCK"
        const val ACTION_WINDOW = "org.plainphone.app.WINDOW"
        const val ACTION_INSTALL_DONE = "org.plainphone.app.INSTALL_DONE"
        const val ACTION_UNHIDE_CONTACTS = "org.plainphone.app.UNHIDE_CONTACTS"
    }
}
