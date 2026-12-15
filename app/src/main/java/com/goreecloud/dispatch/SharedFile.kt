package com.goreecloud.dispatch

/** Select one explicitly granted file; never forward the original intent or its extras. */
object SharedFile {
    enum class Action { VIEW, SEND }

    fun candidate(action: Action, data: String?, stream: String?, streamPresent: Boolean,
                  clipPresent: Boolean, clipUri: String?, clipCount: Int, nestedIntent: Boolean,
                  declaredMime: String?, readFlag: Boolean, prefixFlag: Boolean): FileRoute? {
        if (!readFlag || prefixFlag || nestedIntent) return null
        val source = when (action) {
            Action.VIEW -> if (!streamPresent && stream == null) data else null
            Action.SEND -> if (streamPresent && stream != null && (data == null || data == stream)) stream else null
        } ?: return null
        if (clipPresent && (clipCount != 1 || clipUri != source)) return null
        if (!clipPresent && (clipCount != 0 || clipUri != null)) return null
        return FileRoute.parse(source, declaredMime)
    }

    /** Both declarations must agree; the provider's MIME is still not content verification. */
    fun verified(candidate: FileRoute, providerMime: String?, readGranted: Boolean): FileRoute? =
        candidate.takeIf { readGranted && providerMime == it.mime }
}
