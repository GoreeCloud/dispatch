package com.goreecloud.dispatch

import java.util.UUID

/** Versioned, bounded local rule records. No URL history or executable actions. */
object Studio {
    const val LIMIT = 128
    private val pathPattern = Regex("/[A-Za-z0-9_./~-]{0,255}")
    fun validPath(path: String): Boolean = pathPattern.matches(path) &&
        (path == "/" || !path.endsWith('/')) && !path.contains("//") &&
        path.split('/').none { it == "." || it == ".." }
    fun create(id: String, host: String, path: String, target: String, priority: Int, enabled: Boolean): Rule? {
        val uuid = try { UUID.fromString(id) } catch (_: IllegalArgumentException) { return null }
        if (uuid.toString() != id || !validPath(path) || priority !in 0..100 ||
            PreferenceCodec.create(host, target, null) == null) return null
        return Rule(id, host, path, target, priority, enabled = enabled)
    }
    fun encode(rule: Rule): String = listOf("1", rule.host, rule.pathPrefix, rule.targetId, rule.priority.toString(), if (rule.enabled) "1" else "0").joinToString("|")
    fun decode(id: String, raw: String): Rule? {
        if (raw.length > 1100) return null
        val f = raw.split('|')
        if (f.size != 6 || f[0] != "1" || f[5] !in setOf("0","1")) return null
        return create(id, f[1], f[2], f[3], f[4].toIntOrNull() ?: return null, f[5] == "1")
    }
    fun conflictIds(rules: List<Rule>): Set<String> = rules.filter { it.enabled }
        .groupBy { Triple(it.host, it.pathPrefix, it.priority) }.values
        .filter { group -> group.map { it.targetId }.distinct().size > 1 }
        .flatten().map { it.id }.toSet()
    fun simulate(link: WebLink, handlers: List<Handler>, rules: List<Rule>, fallback: SavedPreference?, now: Long): Decision {
        val decision = Routing.resolve(link, handlers, emptySet(), rules, now = now)
        return if (decision.reason == Reason.CHOOSE && fallback?.active(now) == true)
            Routing.resolve(link, handlers, emptySet(), listOf(fallback.asRule()), now = now)
        else decision
    }
}
