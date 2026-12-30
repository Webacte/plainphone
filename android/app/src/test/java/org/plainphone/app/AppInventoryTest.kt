// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The Plainphone authors
package org.plainphone.app

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class AppInventoryTest {
    @Test
    fun `hidden calculator and gallery still appear when the prefs store missed them`() {
        val installed = setOf("com.dialer", "com.android.calculator2", "org.lineageos.glimpse", "org.plainphone.app")
        val reported = AppInventory.packagesToReport(
            launchable = setOf("com.dialer"),
            hiddenStore = emptySet(),
            applicationHidden = setOf("com.android.calculator2", "org.lineageos.glimpse"),
            isInstalled = installed::contains,
            ownPackage = "org.plainphone.app",
        )
        assertThat(reported).containsExactly("com.dialer", "com.android.calculator2", "org.lineageos.glimpse")
    }

    @Test
    fun `known calculator packages are reported even if they never entered the hide store`() {
        val installed = setOf("com.android.calculator2", "com.whatsapp")
        val reported = AppInventory.packagesToReport(
            launchable = setOf("com.whatsapp"),
            hiddenStore = emptySet(),
            applicationHidden = emptySet(),
            isInstalled = installed::contains,
            ownPackage = "org.plainphone.app",
        )
        assertThat(reported).contains("com.android.calculator2")
        assertThat(reported).doesNotContain("org.lineageos.glimpse")
    }

    @Test
    fun `update window snapshot still includes hidden Play when PackageManager omitted it`() {
        val present = setOf("com.whatsapp", "com.android.vending")
        val snapshot = AppInventory.packagesOnPhone(
            listed = setOf("com.whatsapp"),
            hiddenStore = emptySet(),
            applicationHidden = emptySet(),
            isPresent = present::contains,
        )
        assertThat(snapshot).contains("com.android.vending")
        assertThat(snapshot).contains("com.whatsapp")
    }
}
