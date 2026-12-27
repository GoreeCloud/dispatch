package com.goreecloud.dispatch

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** One line of “Your choices”. */
sealed interface Choice {
    val targetId: String
    data class Site(val saved: SavedPreference) : Choice { override val targetId get() = saved.targetId }
    data class Kind(val saved: MimePreference) : Choice { override val targetId get() = saved.targetId }
    data class Page(val rule: Rule, val disagrees: Boolean) : Choice { override val targetId get() = rule.targetId }
}

/** The words and the order of “Your choices”. Nothing here decides which app comes first. */
object Choices {
    /** Rules made with “Wins over other rules” and without it. Older rules keep the number they have. */
    const val STRONG = 90
    const val PLAIN = 10
    fun strong(priority: Int) = priority >= 50

    fun sites(saved: List<SavedPreference>, rules: List<Rule>): List<Choice> {
        val disagreeing = Studio.conflictIds(rules)
        return (saved.map { Choice.Site(it) } + rules.map { Choice.Page(it, it.id in disagreeing) })
            .sortedWith(compareBy({ host(it) }, { it is Choice.Page }, { (it as? Choice.Page)?.rule?.pathPrefix.orEmpty() }, { it.targetId }))
    }

    private fun host(choice: Choice) = when (choice) {
        is Choice.Site -> choice.saved.host; is Choice.Page -> choice.rule.host; is Choice.Kind -> ""
    }

    fun title(choice: Choice): String = when (choice) {
        is Choice.Site -> choice.saved.host
        is Choice.Page -> choice.rule.host + if (choice.rule.pathPrefix == "/") "" else choice.rule.pathPrefix
        is Choice.Kind -> kind(choice.saved.mime)
    }

    /** [label] is null when the app is no longer on the phone. */
    fun note(choice: Choice, label: String?, now: Long, zone: ZoneId, locale: Locale = Locale.getDefault()): String {
        if (label == null) return "Its app is no longer here"
        return when (choice) {
            is Choice.Site -> "$label first, ${left(choice.saved.expiresAt, now, zone, locale)}"
            is Choice.Kind -> "$label first, ${left(choice.saved.expiresAt, now, zone, locale)}"
            is Choice.Page -> if (!choice.rule.enabled) "Your rule for $label is off"
                else if (choice.disagrees) "Another rule says something else" else "$label first, by your rule"
        }
    }

    fun left(expiresAt: Long?, now: Long, zone: ZoneId, locale: Locale = Locale.getDefault()): String {
        if (expiresAt == null) return "until you change it"
        val minutes = (expiresAt - now + 59_999) / 60_000
        return if (minutes <= 1) "1 minute left" else if (minutes < 60) "$minutes minutes left" else moment(expiresAt, now, zone, locale, false)
    }

    /** “until 5:30 PM today”, “until tomorrow at 4:30 PM”. [exact] adds the time for tomorrow. */
    fun moment(at: Long, now: Long, zone: ZoneId, locale: Locale = Locale.getDefault(), exact: Boolean = true): String {
        val then = Instant.ofEpochMilli(at).atZone(zone); val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        // Some systems put a narrow space before PM, which looks like a missing one.
        val time = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale).format(then).replace('\u202F', ' ')
        return when (then.toLocalDate()) {
            today -> "until $time today"
            today.plusDays(1) -> if (exact) "until tomorrow at $time" else "until tomorrow"
            else -> "until " + DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(then)
        }
    }

    fun kind(mime: String): String = when (mime) {
        "application/pdf" -> "PDF documents"; "text/plain" -> "Plain text"; "image/jpeg" -> "JPEG photos"; "image/png" -> "PNG pictures"
        "image/webp" -> "WebP pictures"; "audio/mpeg" -> "MP3 audio"; "video/mp4" -> "MP4 videos"; else -> "Other files"
    }

    fun count(choices: Int, rules: Int): String {
        val first = if (choices == 1) "1 choice" else "$choices choices"
        val second = if (rules == 1) "1 rule" else "$rules rules"
        return if (choices == 0 && rules == 0) "Nothing chosen yet" else if (rules == 0) first else if (choices == 0) second else "$first, $second"
    }

    /** One line of “What it would do”. */
    data class Effect(val path: String, val text: String, val changes: Boolean)

    /** Asks the real routing what a rule would do on one page it covers and on one it does not. */
    fun effects(rule: Rule, others: List<Rule>, apps: List<Handler>): List<Effect> {
        val inside = if (rule.pathPrefix == "/") "/any/page" else rule.pathPrefix.trimEnd('/') + "/page"
        val outside = if (rule.pathPrefix == "/") null else if (rule.pathPrefix.startsWith("/other")) "/something/page" else "/other/page"
        return listOfNotNull(inside, outside).mapNotNull { path ->
            val link = WebLink.parse("https://${rule.host}$path") ?: return@mapNotNull null
            val before = Routing.resolve(link, apps, emptySet(), others)
            val after = Routing.resolve(link, apps, emptySet(), others + rule)
            val name = apps.firstOrNull { it.id == after.targetId }?.label
            Effect(path, when {
                after.reason == Reason.AMBIGUOUS -> "Rules disagree"
                after.targetId == before.targetId -> if (name == null) "Not changed" else "$name stays first"
                else -> "${name ?: "Nothing"} first"
            }, after.targetId == rule.targetId && after.targetId != before.targetId)
        }
    }
}
