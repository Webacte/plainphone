// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The Plainphone authors
package org.plainphone.app

import android.content.Intent
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RelockReceiverSecurityTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test fun productionRelockReceiverIsNotExported() {
        val info = context.packageManager.getReceiverInfo(
            android.content.ComponentName(context, RelockReceiver::class.java),
            PackageManager.GET_META_DATA,
        )
        assertFalse(info.exported)
    }

    @Test fun bootRelockReceiverIsExportedForSystemBroadcastsOnly() {
        val info = context.packageManager.getReceiverInfo(
            android.content.ComponentName(context, BootRelockReceiver::class.java),
            PackageManager.GET_META_DATA,
        )
        assertTrue(info.exported)
    }

    @Test fun customRelockActionsAreNotInBootReceiverFilters() {
        val filters = context.packageManager.queryBroadcastReceivers(
            Intent(RelockReceiver.ACTION_RELOCK),
            PackageManager.MATCH_ALL,
        ) + context.packageManager.queryBroadcastReceivers(
            Intent(RelockReceiver.ACTION_UNHIDE_CONTACTS),
            PackageManager.MATCH_ALL,
        )
        val our = filters.filter { it.activityInfo.packageName == context.packageName }
        // Release/githubDebug may include DebugRelockReceiver; production RelockReceiver must not match.
        assertTrue(our.none { it.activityInfo.name == RelockReceiver::class.java.name })
        assertTrue(our.none { it.activityInfo.name == BootRelockReceiver::class.java.name })
    }

    @Test fun actionConstantsStayStableForPendingIntents() {
        assertEquals("org.plainphone.app.RELOCK", RelockReceiver.ACTION_RELOCK)
        assertEquals("org.plainphone.app.WINDOW", RelockReceiver.ACTION_WINDOW)
        assertEquals("org.plainphone.app.INSTALL_DONE", RelockReceiver.ACTION_INSTALL_DONE)
        assertEquals("org.plainphone.app.UNHIDE_CONTACTS", RelockReceiver.ACTION_UNHIDE_CONTACTS)
    }
}
