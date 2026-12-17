// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The Plainphone authors
package org.plainphone.app.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import org.plainphone.app.RelockReceiver

/**
 * Debug builds only: re-exports lab diagnostics that production keeps on the
 * non-exported [RelockReceiver].
 */
class DebugRelockReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val mapped = when (intent.action) {
            ACTION_DEBUG_RELOCK -> Intent(intent).setAction(RelockReceiver.ACTION_RELOCK)
            ACTION_DEBUG_UNHIDE_CONTACTS -> Intent(intent).setAction(RelockReceiver.ACTION_UNHIDE_CONTACTS)
            else -> return
        }
        RelockReceiver().onReceive(context, mapped)
    }

    companion object {
        const val ACTION_DEBUG_RELOCK = "org.plainphone.app.DEBUG_RELOCK"
        const val ACTION_DEBUG_UNHIDE_CONTACTS = "org.plainphone.app.DEBUG_UNHIDE_CONTACTS"
    }
}
