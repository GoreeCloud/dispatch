package com.goreecloud.dispatch

import java.net.URI
import java.util.Locale

/** Local-only, conservative URL parser. Never normalizes or rewrites the launch value. */
class WebLink private constructor(val original: String, val host: String, val rawPath: String) {
    override fun toString(): String = "WebLink(redacted)"
    companion object {
        fun parse(value: String): WebLink? {
            if (value.length !in 1..8192 || value.any { it.isWhitespace() || it.isISOControl() || it == '\\' }) return null
            val uri = try { URI(value) } catch (_: IllegalArgumentException) { return null } catch (_: java.net.URISyntaxException) { return null }
            if (uri.scheme?.lowercase(Locale.ROOT) !in setOf("http", "https") || uri.isOpaque || uri.rawUserInfo != null) return null
            val host = uri.host?.lowercase(Locale.ROOT) ?: return null
            // This milestone excludes IP literals, Unicode and trailing-dot hosts.
            if (host.length > 253 || !host.contains('.') || host.any { it !in 'a'..'z' && it !in '0'..'9' && it != '-' && it != '.' } ||
                host.split('.').any { it.isEmpty() || it.length > 63 || it.startsWith('-') || it.endsWith('-') } ||
                host.split('.').last().all { it.isDigit() } || uri.port !in -1..65535 || uri.port == 0) return null
            val authority = uri.rawAuthority ?: return null
            if (!authority.equals(host + if (uri.port == -1) "" else ":${uri.port}", ignoreCase = true)) return null
            return WebLink(value, host, uri.rawPath.orEmpty().ifEmpty { "/" })
        }
    }
}

data class Handler(val id: String, val label: String)
data class Rule(val id: String, val host: String, val pathPrefix: String = "/", val targetId: String,
                val priority: Int = 0, val expiresAt: Long? = null, val enabled: Boolean = true)
enum class Reason { EXPLICIT, RULE, CHOOSE, AMBIGUOUS, UNAVAILABLE, NO_HANDLER }
data class Decision(val targetId: String?, val reason: Reason, val candidates: List<Handler>)

object Routing {
    fun eligibleHandlers(handlers: List<Handler>, selfIds: Set<String> = emptySet()): List<Handler> =
        handlers.filter { it.id.isNotBlank() && it.id !in selfIds }
            .sortedWith(compareBy<Handler>({ it.id }, { it.label })).distinctBy { it.id }

    fun resolve(link: WebLink, handlers: List<Handler>, selfIds: Set<String>, rules: List<Rule> = emptyList(),
                explicit: String? = null, now: Long = 0): Decision {
        val eligible = eligibleHandlers(handlers, selfIds)
        val ids = eligible.map { it.id }.toSet()
        fun result(id: String?, reason: Reason) = Decision(id, reason, eligible)
        if (eligible.isEmpty()) return result(null, Reason.NO_HANDLER)
        if (explicit != null) return if (explicit in ids) result(explicit, Reason.EXPLICIT) else result(null, Reason.UNAVAILABLE)
        val matches = rules.filter {
            it.enabled && (it.expiresAt == null || it.expiresAt > now) &&
                it.host.equals(link.host, ignoreCase = true) && it.pathPrefix.startsWith("/") &&
                (it.pathPrefix == "/" || link.rawPath == it.pathPrefix ||
                    link.rawPath.startsWith(it.pathPrefix.trimEnd('/') + "/"))
        }
        if (matches.isEmpty()) return result(null, Reason.CHOOSE)
        val maxPriority = matches.maxOf { it.priority }
        val top = matches.filter { it.priority == maxPriority }
        val longest = top.maxOf { it.pathPrefix.length }
        val targets = top.filter { it.pathPrefix.length == longest }.map { it.targetId }.distinct()
        if (targets.size != 1) return result(null, Reason.AMBIGUOUS)
        val target = targets.single()
        return if (target in ids) result(target, Reason.RULE) else result(null, Reason.UNAVAILABLE)
    }
}
