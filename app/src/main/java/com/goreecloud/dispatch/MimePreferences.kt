package com.goreecloud.dispatch

/** Stores only a supported exact MIME type, component and optional expiry. */
data class MimePreference(val mime: String, val targetId: String, val expiresAt: Long?) {
    fun active(now: Long): Boolean = expiresAt == null || now < expiresAt
}

object MimePreferences {
    fun create(mime: String, target: String, expiresAt: Long?): MimePreference? {
        if (mime !in FileRoute.supportedTypes || !PreferenceCodec.validTarget(target) ||
            (expiresAt != null && expiresAt <= 0)) return null
        return MimePreference(mime, target, expiresAt)
    }

    fun encode(value: MimePreference): String = "1|${value.targetId}|${value.expiresAt ?: ""}"

    fun decode(mime: String, raw: String): MimePreference? {
        if (raw.length > 550) return null
        val fields = raw.split('|')
        if (fields.size != 3 || fields[0] != "1") return null
        val expiry = if (fields[2].isEmpty()) null else fields[2].toLongOrNull() ?: return null
        return create(mime, fields[1], expiry)
    }

    /** An exact, eligible, unexpired preference changes ordering only; never launches. */
    fun preferred(mime: String, handlers: List<Handler>, saved: MimePreference?, now: Long): String? {
        if (saved == null || saved.mime != mime || !saved.active(now) ||
            create(saved.mime, saved.targetId, saved.expiresAt) == null) return null
        return saved.targetId.takeIf { id -> handlers.any { it.id == id } }
    }
}
