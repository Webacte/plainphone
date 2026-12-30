// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The Plainphone authors
package org.plainphone.app

/**
 * Packages the dashboard must see even when they are hidden from the launcher.
 * Hidden calculator and gallery apps are otherwise missing from the inventory, so a parent
 * cannot allow them after pairing. Probe the usual OEM and AOSP names; only installed ones count.
 */
object AppInventory {
    val EXTRA_PACKAGES = setOf(
        "com.android.calculator2",
        "com.google.android.calculator",
        "com.miui.calculator",
        "com.sec.android.app.popupcalculator",
        "org.lineageos.glimpse",
        "com.android.gallery3d",
        "com.google.android.apps.photos",
        "com.miui.gallery",
        "com.sec.android.gallery3d",
    )

    fun packagesToReport(
        launchable: Set<String>,
        hiddenStore: Set<String>,
        applicationHidden: Set<String>,
        isInstalled: (String) -> Boolean,
        ownPackage: String,
    ): Set<String> {
        val extras = EXTRA_PACKAGES.filter(isInstalled)
        return (launchable + hiddenStore.filter(isInstalled) + applicationHidden.filter(isInstalled) + extras)
            .filter { it != ownPackage }
            .toSet()
    }
}
