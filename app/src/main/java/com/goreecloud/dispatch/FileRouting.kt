package com.goreecloud.dispatch

import java.net.URI

/** Only a user-selected, single read-granted content URI with a supported MIME type. */
class FileRoute private constructor(val uri: String, val mime: String) {
    override fun toString() = "FileRoute(redacted)"
    companion object {
        val supportedTypes = listOf("application/pdf", "text/plain", "image/jpeg", "image/png", "image/webp", "audio/mpeg", "video/mp4")
        fun parse(value: String, mime: String?): FileRoute? {
            if (mime !in supportedTypes || value.length !in 1..8192 ||
                value.any { it.isWhitespace() || it.isISOControl() || it == '\\' }) return null
            val parsed = try { URI(value) } catch (_: Exception) { return null }
            val authority = parsed.rawAuthority ?: return null
            // Exclude embedded user IDs, ports, escaped authorities, fragments and tree grants.
            if (parsed.scheme != "content" || parsed.isOpaque ||
                !authority.matches(Regex("[A-Za-z0-9_.-]{1,253}")) ||
                parsed.rawPath.isNullOrEmpty() || parsed.rawPath == "/" ||
                parsed.rawPath.startsWith("/tree/") || parsed.rawFragment != null) return null
            return FileRoute(value, mime!!)
        }
    }
}
