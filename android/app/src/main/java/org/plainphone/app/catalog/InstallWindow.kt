// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The Plainphone authors
package org.plainphone.app.catalog

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import org.plainphone.app.Lock
import org.plainphone.app.PolicyConfig
import org.plainphone.app.sync.SyncStore
import org.plainphone.app.time.TrustedClock
import org.plainphone.app.update.BatteryExemptionMissingException
import org.plainphone.app.update.InstallLease

/**
 * Installing an app the parent picked from the catalog (R2, docs/app-catalog.md).
 *
 * Strong mode: installs are blocked and Play is hidden. For one approved app Plainphone opens a
 * short window: the install restriction is lifted, Play is shown and opened on that app's page.
 * The window closes as soon as the app is installed, or after [WINDOW_MS]. Anything else the child
 * installs meanwhile is unknown to the parent and therefore hidden at once.
 *
 * Light mode: Play is one of the apps the guard closes, so the same window lets it through for
 * that time.
 */
object InstallWindow {
    const val WINDOW_MS = 15 * 60_000L
    private const val PREFS = "plainphone_install"
    /** Bumped when failed opens must not keep burning the day (Play still hidden / unusable). */
    private const val QUOTA_FIX = 3

    /** The package whose install window is open right now, or null. */
    fun current(context: Context, nowMs: Long = TrustedClock.of(context).now().ms): String? {
        val p = prefs(context)
        val pkg = p.getString("pkg", null) ?: return null
        if (!InstallLease.android(context).isOpen(InstallLease.CATALOG)) return null
        return pkg.takeIf { p.getLong("until", 0L) > nowMs && !isInstalled(context, pkg) }
    }

    /**
     * Lifts the install restriction and shows Play for [packageName], without starting an activity.
     * Blocking in strong mode: call off the main thread. Then [launchPlay] on the UI thread.
     */
    fun prepare(context: Context, packageName: String): OpenResult =
        open(context.applicationContext, packageName, applyCatalogPolicy(context.applicationContext, packageName))

    /** Opens Play for [packageName]. Blocking in strong mode (applies the lock): call off the main thread. */
    fun open(context: Context, packageName: String): OpenResult {
        val app = context.applicationContext
        val result = prepare(app, packageName)
        if (result != OpenResult.OPENED) return result
        if (current(app) != packageName) {
            Log.w("Plainphone", "catalog install window opened but target lost for $packageName")
            if (!isInstalled(app, packageName)) abandonFailedWindow(app, packageName)
            return OpenResult.OPEN_FAILED
        }
        if (!launchPlay(app, packageName)) {
            Log.w("Plainphone", "catalog install window open but Play did not start for $packageName")
            abandonFailedWindow(app, packageName)
            return OpenResult.PLAY_UNAVAILABLE
        }
        return OpenResult.OPENED
    }

    /** Only called after the parent PIN has been verified. */
    internal fun openForParent(context: Context, packageName: String): OpenResult {
        val result = prepare(context, packageName)
        if (result != OpenResult.OPENED) return result
        // Parent flow launches Play itself (MaintenanceActivity); still refund if the target vanished.
        if (current(context) != packageName && !isInstalled(context, packageName)) {
            abandonFailedWindow(context.applicationContext, packageName)
            return OpenResult.OPEN_FAILED
        }
        return result
    }

    enum class OpenResult {
        OPENED, UNAVAILABLE, DAILY_LIMIT, BATTERY_EXEMPTION_NEEDED, OPEN_FAILED,
        /** Strong-mode lock lift is still open; catalog install cannot run until it ends. */
        MAINTENANCE_ACTIVE,
        /** Restriction lifted but the Play Store activity could not be started. */
        PLAY_UNAVAILABLE,
    }

    private fun applyCatalogPolicy(
        context: Context,
        packageName: String,
    ): (() -> Unit) -> Unit = { onInstallsAllowed ->
        Lock.applyForInstall(
            context.applicationContext, "install window for $packageName",
            catalogChanged = true, onInstallsAllowed = onInstallsAllowed,
        )
    }

    @SuppressLint("ApplySharedPref")
    internal fun open(
        context: Context,
        packageName: String,
        applyPolicy: (() -> Unit) -> Unit,
    ): OpenResult {
        val app = context.applicationContext
        Log.i("Plainphone", "catalog install open requested for $packageName")
        // Both modes: strong mode lifts the install restriction and shows Play, light mode's guard
        // lets Play through for the window instead of closing it.
        // Tapping again does not extend an open window, or Play could be kept open for good.
        // At most MAX_PER_DAY windows a day, so alternating between approved apps cannot keep Play open.
        synchronized(this) {
            if (SyncStore(app).rules()?.toInstall?.none { it.packageName == packageName } != false ||
                isInstalled(app, packageName)
            ) {
                Log.w("Plainphone", "catalog install unavailable for $packageName")
                return OpenResult.UNAVAILABLE
            }
            if (current(app) == packageName) {
                // Window already open: still re-apply so Play is shown again if a later lock run hid it.
                try {
                    applyPolicy {}
                } catch (e: Exception) {
                    Log.w("Plainphone", "catalog install window re-apply failed", e)
                    return openFailure(e)
                }
            } else {
                // The trusted day, so setting the date forward gives no new windows (time/TrustedClock.kt).
                val time = TrustedClock.of(app).now()
                val day = time.instant.atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString()
                val p = prefs(app)
                val previousDay = p.getString("day", null)
                val previousCount = p.getInt("windows", 0)
                val used = if (previousDay == day) previousCount else 0
                if (used >= MAX_PER_DAY) {
                    Log.w("Plainphone", "catalog install daily limit reached ($used/$MAX_PER_DAY)")
                    return OpenResult.DAILY_LIMIT
                }

                val lease = InstallLease.android(app)
                var started = false
                var usedWindow = false
                try {
                    // A restart may relock the phone, but it must retain this reservation.
                    check(p.edit().putString("day", day).putInt("windows", used + 1).commit()) {
                        "Could not reserve the catalog quota"
                    }
                    lease.begin(InstallLease.CATALOG, WINDOW_MS)
                    started = true
                    check(p.edit().putString("pkg", packageName)
                        .putLong("until", time.ms + WINDOW_MS)
                        .commit()) { "Could not save the catalog target" }
                    applyPolicy { usedWindow = true }
                    check(current(app) == packageName) { "Catalog target is no longer eligible" }
                } catch (e: Exception) {
                    Log.w("Plainphone", "catalog install window failed", e)
                    try {
                        if (started) runCatching { close(app, "catalog install window failed", packageName) }
                            .onFailure { Log.w("Plainphone", "could not close failed catalog window", it) }
                    } finally {
                        // usedWindow means the restriction was lifted briefly; if we still failed to keep
                        // a usable window (Play unusable, target gone without install), refund the day slot.
                        // Exception: the approved app installed during apply — that consumed the window for real.
                        val installedDuringOpen = isInstalled(app, packageName)
                        if ((!usedWindow || !installedDuringOpen) &&
                            !p.edit().putString("day", previousDay).putInt("windows", previousCount).commit()
                        ) {
                            Log.e("Plainphone", "could not restore the catalog quota")
                        }
                    }
                    return openFailure(e)
                }
            }
        }
        Log.i("Plainphone", "catalog install window opened for $packageName")
        return OpenResult.OPENED
    }

    private fun openFailure(e: Exception): OpenResult = when {
        e is BatteryExemptionMissingException -> OpenResult.BATTERY_EXEMPTION_NEEDED
        e.message?.contains("Maintenance unlock") == true -> OpenResult.MAINTENANCE_ACTIVE
        e.message?.contains("Play Store") == true -> OpenResult.PLAY_UNAVAILABLE
        else -> OpenResult.OPEN_FAILED
    }

    const val MAX_PER_DAY = 5

    /** Ends the window (app installed or time up) and puts the lock back. */
    @Synchronized
    fun close(context: Context, reason: String, expectedPackage: String? = null) {
        val app = context.applicationContext
        val openPackage = prefs(app).getString("pkg", null) ?: return
        if (expectedPackage != null && openPackage != expectedPackage) return
        prefs(app).edit().remove("pkg").remove("until").apply()
        try {
            InstallLease.android(app).invalidate(InstallLease.CATALOG)
        } finally {
            Lock.recoverInstallAsync(app, reason)
        }
    }

    /** Closes a window that never became usable and gives the daily slot back. */
    @SuppressLint("ApplySharedPref")
    @Synchronized
    fun abandonFailedWindow(context: Context, packageName: String) {
        val app = context.applicationContext
        val p = prefs(app)
        val time = TrustedClock.of(app).now()
        val day = time.instant.atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString()
        if (p.getString("day", null) == day) {
            val windows = p.getInt("windows", 0)
            if (windows > 0) check(p.edit().putInt("windows", windows - 1).commit()) {
                "Could not refund the catalog quota"
            }
        }
        runCatching { close(app, "catalog install window abandoned", packageName) }
            .onFailure { Log.w("Plainphone", "could not close abandoned catalog window", it) }
    }

    /** Called for every package added while the app runs. */
    fun onPackageAdded(context: Context, packageName: String) {
        val open = prefs(context).getString("pkg", null)
        when {
            packageName == open -> {
                // The app-update guard may have held this catalog app back before we closed the
                // window; release it so the next apply does not keep it DO-hidden.
                org.plainphone.app.update.AppUpdateWindow.releaseHeld(context, packageName)
                close(context, "installed $packageName", packageName)
            }
            open != null -> Lock.applyAsync(context, "app installed during install window")
            // Light mode cannot stop installs: put the new app on the guard's list straight away.
            org.plainphone.app.light.Mode.isLight(context) && !Lock.isInMaintenanceWindow(context) ->
                Lock.applyAsync(context, "app installed")
        }
    }

    fun playIntent(packageName: String): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun webIntent(packageName: String): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$packageName"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    internal fun launchPlay(context: Context, packageName: String): Boolean {
        // Never start a bare market:// intent: while Play is hidden, Plainphone's own
        // PlayExplanationActivity answers those links (update/PlayExplanation.kt).
        // Prefer an Activity context on the UI thread so Android allows the start.
        // Hold the policy lock across unhide + startActivity: a hidden Play Store reports its
        // activities as missing (Error type 3), and a concurrent apply can re-hide it instantly.
        return try {
            Lock.withPlayVisibleForCatalog(context.applicationContext) {
                val pm = context.packageManager
                val market = playIntent(packageName).setPackage(PolicyConfig.PLAY_STORE)
                val httpsPlay = webIntent(packageName).setPackage(PolicyConfig.PLAY_STORE)
                val launcher = pm.getLaunchIntentForPackage(PolicyConfig.PLAY_STORE)
                    ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                // https without setPackage: a browser can open the store page (not market://).
                val httpsBrowser = webIntent(packageName)
                val known = listOf(
                    "com.google.android.finsky.activities.MarketDeepLinkHandlerActivity",
                    "com.google.android.finsky.transparentmainactivity.TransparentMainActivity",
                    "com.google.android.finsky.activities.MainActivity",
                    "com.android.vending.AssetBrowserActivity",
                ).map { name ->
                    Intent().setClassName(PolicyConfig.PLAY_STORE, name)
                        .setAction(Intent.ACTION_VIEW)
                        .setData(Uri.parse("market://details?id=$packageName"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                Log.i(
                    "Plainphone",
                    "catalog Play launch resolve market=${pm.resolveActivity(market, 0) != null} " +
                        "httpsPlay=${pm.resolveActivity(httpsPlay, 0) != null} " +
                        "launcher=${launcher != null} " +
                        "httpsBrowser=${pm.resolveActivity(httpsBrowser, 0) != null}",
                )
                val candidates = listOfNotNull(market, httpsPlay) + known + listOfNotNull(launcher) +
                    listOf(httpsBrowser)
                for (intent in candidates) {
                    try {
                        context.startActivity(intent)
                        Log.i("Plainphone", "catalog Play launch started via ${intent.component ?: intent.data}")
                        return@withPlayVisibleForCatalog true
                    } catch (e: ActivityNotFoundException) {
                        Log.w("Plainphone", "Play launch candidate failed for $packageName", e)
                    } catch (e: Exception) {
                        Log.w("Plainphone", "Play launch candidate failed for $packageName", e)
                    }
                }
                Log.w("Plainphone", "could not open Play for $packageName")
                false
            }
        } catch (e: Exception) {
            Log.w("Plainphone", "could not show Play for catalog launch", e)
            false
        }
    }

    private fun isInstalled(context: Context, pkg: String) =
        runCatching { context.packageManager.getPackageInfo(pkg, 0) }.isSuccess

    @SuppressLint("ApplySharedPref")
    private fun prefs(context: Context): android.content.SharedPreferences {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        // One-time: failed opens before this fix burned the day while Play never appeared.
        if (p.getInt("quota_fix", 0) < QUOTA_FIX) {
            p.edit()
                .putInt("quota_fix", QUOTA_FIX)
                .putInt("windows", 0)
                .remove("pkg")
                .remove("until")
                .commit()
        }
        return p
    }
}
