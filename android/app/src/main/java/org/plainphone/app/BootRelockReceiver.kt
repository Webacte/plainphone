// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The Plainphone authors
package org.plainphone.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Exported only for protected system broadcasts (boot / package replaced).
 * Custom lab actions stay on [RelockReceiver] which is not exported.
 */
class BootRelockReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        RelockReceiver().onReceive(context, intent)
    }
}
