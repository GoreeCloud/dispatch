package com.goreecloud.dispatch

/** Stores only a validated domain, component identity and optional expiry; never the original link. */
data class SavedPreference(val host: String, val targetId: String, val expiresAt: Long?) {
    fun active(now: Long): Boolean = expiresAt == null || now < expiresAt
    fun asRule() = Rule("saved-host", host, targetId = targetId, expiresAt = expiresAt)
}

object PreferenceCodec {
    const val MAX_RECORDS = 256
    private val componentPattern = Regex("[A-Za-z0-9_]+(?:\\.[A-Za-z0-9_]+)+/[A-Za-z0-9_.$]+")
    fun validTarget(target: String): Boolean = target.length <= 512 && componentPattern.matches(target)
    fun validHost(host: String): Boolean = WebLink.parse("https://$host/")?.let { it.host == host && it.rawPath == "/" && !host.contains(':') && !host.contains('/') && !host.contains('?') && !host.contains('#') } == true
    fun create(host: String, target: String, expiresAt: Long?): SavedPreference? {
        if (!validHost(host) || !validTarget(target) || (expiresAt != null && expiresAt <= 0)) return null
        return SavedPreference(host, target, expiresAt)
    }
    fun encode(preference: SavedPreference): String = "1|${preference.targetId}|${preference.expiresAt ?: ""}"
    fun decode(host: String, raw: String): SavedPreference? {
        if (raw.length > 550) return null
        val fields = raw.split('|')
        if (fields.size != 3 || fields[0] != "1") return null
        val expiry = if (fields[2].isEmpty()) null else fields[2].toLongOrNull() ?: return null
        return create(host, fields[1], expiry)
    }
    fun expiry(now: Long, duration: Long?): Long? {
        if (duration == null) return null
        require(now >= 0 && duration > 0 && now <= Long.MAX_VALUE - duration)
        return now + duration
    }
}
