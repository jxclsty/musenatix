package com.musenatix.app.integration

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build

/** Which app (and optional web fallback) represents "Muse AI". Fully user-configurable. */
data class LaunchConfig(val packageName: String = "", val fallbackUrl: String = "")

data class InstalledApp(val label: String, val packageName: String)

sealed interface LaunchResult {
    /** Muse AI app opened. The user must still switch accounts manually inside it. */
    data object Launched : LaunchResult

    /** The optional web link opened instead of an app. */
    data object OpenedWebFallback : LaunchResult

    data object NotConfigured : LaunchResult
    data class NotInstalled(val packageName: String) : LaunchResult
    data object Failed : LaunchResult
}

val LaunchResult.isSuccess: Boolean
    get() = this is LaunchResult.Launched || this is LaunchResult.OpenedWebFallback

/**
 * Integration seam. V1 only opens the app (manual account switching).
 * A future official Muse AI deep link / API can be added as another implementation
 * without touching ViewModels or UI.
 */
interface MuseIntegration {
    fun isInstalled(packageName: String): Boolean
    fun launch(config: LaunchConfig): LaunchResult
    fun launchableApps(): List<InstalledApp>
}

object TargetValidator {
    private val PACKAGE = Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+$")
    private val URL = Regex("^https?://[^\\s/]+(/\\S*)?$", RegexOption.IGNORE_CASE)

    fun isValidPackage(value: String): Boolean = value.isEmpty() || PACKAGE.matches(value)
    fun isValidUrl(value: String): Boolean = value.isEmpty() || URL.matches(value)
}

class MuseLauncher(context: Context) : MuseIntegration {
    private val appContext = context.applicationContext
    private val pm: PackageManager = appContext.packageManager

    override fun isInstalled(packageName: String): Boolean =
        packageName.isNotBlank() && pm.getLaunchIntentForPackage(packageName.trim()) != null

    override fun launch(config: LaunchConfig): LaunchResult {
        val pkg = config.packageName.trim()
        val url = config.fallbackUrl.trim()

        if (pkg.isNotEmpty()) {
            val intent = pm.getLaunchIntentForPackage(pkg)
            if (intent != null) {
                return try {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    appContext.startActivity(intent)
                    LaunchResult.Launched
                } catch (e: ActivityNotFoundException) {
                    LaunchResult.Failed
                } catch (e: SecurityException) {
                    LaunchResult.Failed
                }
            }
        }

        if (url.isNotEmpty() && TargetValidator.isValidUrl(url)) {
            return try {
                val view = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                appContext.startActivity(view)
                LaunchResult.OpenedWebFallback
            } catch (e: ActivityNotFoundException) {
                LaunchResult.Failed
            }
        }

        return if (pkg.isEmpty()) LaunchResult.NotConfigured else LaunchResult.NotInstalled(pkg)
    }

    override fun launchableApps(): List<InstalledApp> {
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = if (Build.VERSION.SDK_INT >= 33) {
            pm.queryIntentActivities(query, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(query, 0)
        }
        return resolved
            .map { InstalledApp(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
            .filter { it.packageName != appContext.packageName }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }
}
