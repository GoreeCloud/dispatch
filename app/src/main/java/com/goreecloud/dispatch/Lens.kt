package com.goreecloud.dispatch

import java.net.URI

enum class LensStatus { NO_QUERY, NO_TRACKERS, PRESERVED, CLEANUP_AVAILABLE }

class LensResult(val status: LensStatus, val candidate: WebLink?, val removedNames: List<String>) {
    override fun toString() = "LensResult(status=$status, removedCount=${removedNames.size})"
}

/** Conservative local-only preview. Never alters the original or performs network requests. */
object Lens {
    private val trackers = setOf("utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content", "utm_id", "fbclid", "gclid", "dclid", "msclkid")
    private val namePattern = Regex("[a-zA-Z0-9_]{1,64}")
    private fun validValue(value: String): Boolean {
        if (value.length > 2048) return false
        var i = 0
        while (i < value.length) {
            val c = value[i]
            if (c == '%') {
                if (i + 2 >= value.length) return false
                val decoded = value.substring(i + 1, i + 3).toIntOrNull(16) ?: return false
                // Do not accept encoded delimiters, control bytes or nested encoding.
                if (decoded != 32 && !plainValue(decoded.toChar())) return false
                i += 3
            } else {
                if (!plainValue(c)) return false
                i++
            }
        }
        return true
    }

    private fun plainValue(c: Char): Boolean =
        c in 'a'..'z' || c in 'A'..'Z' || c in '0'..'9' || c in "_.~+*-"

    fun inspect(link: WebLink): LensResult {
        fun result(status: LensStatus) = LensResult(status, null, emptyList())
        val uri = URI(link.original)
        val query = uri.rawQuery ?: return result(LensStatus.NO_QUERY)
        if (query.isEmpty()) return result(LensStatus.NO_TRACKERS)
        // Never modify fragments, mixed queries, unknown or encoded names, duplicate
        // fields, ambiguous delimiters, or nonstandard values. Signed URLs cannot
        // be recognized universally; the preview is optional even for allowlisted fields.
        if (uri.rawFragment != null || query.contains(';')) return result(LensStatus.PRESERVED)
        val parts = query.split('&')
        if (parts.size > 32) return result(LensStatus.PRESERVED)
        val names = mutableListOf<String>()
        for (part in parts) {
            val index = part.indexOf('=')
            if (index <= 0) return result(LensStatus.PRESERVED)
            val name = part.substring(0, index)
            val value = part.substring(index + 1)
            if (!namePattern.matches(name) || !validValue(value) || name in names)
                return result(LensStatus.PRESERVED)
            names.add(name)
        }
        if (names.none { it in trackers }) return result(LensStatus.NO_TRACKERS)
        if (names.any { it !in trackers }) return result(LensStatus.PRESERVED)
        // Remove the query only; preserve the original scheme, authority, path bytes.
        val candidate = WebLink.parse(link.original.substringBefore('?')) ?: return result(LensStatus.PRESERVED)
        if (candidate.host != link.host || candidate.rawPath != link.rawPath) return result(LensStatus.PRESERVED)
        return LensResult(LensStatus.CLEANUP_AVAILABLE, candidate, names)
    }
}
