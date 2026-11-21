package fr.tvinterface.calme

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/** Apps that appear in the TV's own app list. */
fun installedApps(context: Context): List<InstalledApp> {
    val pm = context.packageManager
    val intents = listOf(
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER),
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),
    )
    return intents
        .flatMap { pm.queryIntentActivities(it, 0) }
        .map { InstalledApp(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
        .distinctBy { it.packageName }
}

/** Opens what the entry points to. Returns false when nothing could be opened. */
fun open(context: Context, entry: Entry, installed: List<InstalledApp>): Boolean {
    val intent = when (val t = entry.target) {
        is Target.App -> resolve(t, installed)?.let { pkg ->
            context.packageManager.getLeanbackLaunchIntentForPackage(pkg)
                ?: context.packageManager.getLaunchIntentForPackage(pkg)
        } ?: Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${t.packages.first()}"))
        Target.Settings -> Intent(Settings.ACTION_SETTINGS)
        Target.Sources -> return false
    }
    return start(context, intent)
}

private fun start(context: Context, intent: Intent?): Boolean {
    if (intent == null) return false
    return try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: SecurityException) {
        false
    }
}
