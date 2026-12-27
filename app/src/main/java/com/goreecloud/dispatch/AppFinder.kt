package com.goreecloud.dispatch

import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build

/** The apps that Android lets Dispatch see for one link or file. Never Dispatch itself. */
class AppFinder(private val context: Context) {
    private companion object { const val SAMPLE = "https://example.org/" }

    fun viewIntent(link: WebLink): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse(link.original)).addCategory(Intent.CATEGORY_BROWSABLE)

    fun viewIntent(file: FileRoute): Intent = Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(file.uri), file.mime)

    fun find(intent: Intent): List<Handler> = try {
        // The user is choosing an app, not resolving Android's default, so all matching web apps are asked for.
        // Package visibility, the DEFAULT category and the exported and enabled checks stay.
        val web = intent.action == Intent.ACTION_VIEW && intent.data?.scheme?.lowercase(java.util.Locale.ROOT) in setOf("http", "https")
        val flags = PackageManager.MATCH_DEFAULT_ONLY or (if (web) PackageManager.MATCH_ALL else 0)
        @Suppress("DEPRECATION")
        val found = context.packageManager.queryIntentActivities(intent, flags).mapNotNull { entry ->
            val info = entry.activityInfo
            if (info.packageName == context.packageName || !info.exported || !info.enabled || !info.applicationInfo.enabled) null
            else Handler(ComponentName(info.packageName, info.name).flattenToString(), info.loadLabel(context.packageManager).toString())
        }
        Routing.eligibleHandlers(found)
    } catch (_: RuntimeException) { emptyList() }

    /** The apps for a remembered site or type of file. Only names are asked for; nothing is opened. */
    fun forSite(host: String, path: String = "/"): List<Handler> = WebLink.parse("https://$host$path")?.let { find(viewIntent(it)) }.orEmpty()
    fun forKind(mime: String): List<Handler> =
        find(Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse("content://${context.packageName}/none"), mime))

    /** The name of a remembered app, or null when it is gone. */
    fun label(id: String): String? = try {
        target(id)?.let { context.packageManager.getActivityInfo(it, 0).loadLabel(context.packageManager).toString() }
    } catch (_: PackageManager.NameNotFoundException) { null } catch (_: RuntimeException) { null }

    /** Whether Android gives web links to Dispatch first. Only the person can change that, in Android's settings. */
    fun linksComeHere(): Boolean = try {
        if (Build.VERSION.SDK_INT >= 29) context.getSystemService(RoleManager::class.java)?.isRoleHeld(RoleManager.ROLE_BROWSER) == true
        else context.packageManager.resolveActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SAMPLE)).addCategory(Intent.CATEGORY_BROWSABLE),
            PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName == context.packageName
    } catch (_: RuntimeException) { false }

    /** The apps for the practice of the setup. Its link is reserved for examples and is never opened. */
    fun forPractice(): List<Handler> = WebLink.parse(SAMPLE)?.let { find(viewIntent(it)) }.orEmpty().distinctBy { it.id.substringBefore('/') }

    /** A component of another app, or null. */
    fun target(id: String): ComponentName? =
        ComponentName.unflattenFromString(id)?.takeIf { it.packageName != context.packageName }
}

/** What the hand of cards shows first, and why. Changes the order only. */
object Order {
    data class Shown(val apps: List<Handler>, val first: String?, val why: Reason, val saved: Boolean)

    fun forLink(link: WebLink, found: List<Handler>, rules: List<Rule>, saved: SavedPreference?, now: Long): Shown {
        val byRule = Routing.resolve(link, found, emptySet(), rules, now = now)
        val decision = Studio.simulate(link, found, rules, saved, now)
        val viaSaved = decision.reason == Reason.RULE && byRule.reason != Reason.RULE
        return Shown(sorted(found, decision.targetId), decision.targetId, decision.reason, viaSaved)
    }

    fun forFile(mime: String, found: List<Handler>, saved: MimePreference?, now: Long): Shown {
        val first = MimePreferences.preferred(mime, found, saved, now)
        val why = if (found.isEmpty()) Reason.NO_HANDLER else if (first != null) Reason.RULE else Reason.CHOOSE
        return Shown(sorted(found, first), first, why, first != null)
    }

    private fun sorted(found: List<Handler>, first: String?) =
        found.sortedWith(compareBy<Handler>({ it.id != first }, { it.label.lowercase(java.util.Locale.ROOT) }, { it.id }))
}
