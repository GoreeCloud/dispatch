package com.goreecloud.dispatch

import java.net.URI

/** One line of “Inside this link”. Nothing is looked up; it only names what the link already says. */
data class LinkPart(val text: String, val note: String, val kind: Kind) {
    enum class Kind { SITE, PAGE, TAG, OTHER }
}

object LinkParts {
    const val MOST = 12
    private val notes = mapOf(
        "utm_source" to "Tells the site where you found the link", "utm_medium" to "Tells the site what kind of link it was",
        "utm_campaign" to "Tells the site which mailing it was", "utm_term" to "Tells the site which search word led here",
        "utm_content" to "Tells the site which link you tapped", "utm_id" to "Tells the site which campaign it was",
        "fbclid" to "Marks your click for Facebook", "gclid" to "Marks your click for Google Ads",
        "dclid" to "Marks your click for Google's ad network", "msclkid" to "Marks your click for Microsoft Ads")

    fun read(link: WebLink, lens: LensResult): List<LinkPart> {
        val uri = URI(link.original)
        val safe = uri.scheme.equals("https", ignoreCase = true)
        val parts = mutableListOf(LinkPart(link.host + if (uri.port == -1) "" else ":${uri.port}",
            if (safe) "The site. The connection is encrypted" else "The site. The connection is not encrypted", LinkPart.Kind.SITE))
        if (link.rawPath != "/") parts += LinkPart(link.rawPath, "The page you asked for", LinkPart.Kind.PAGE)
        val removable = lens.status == LensStatus.CLEANUP_AVAILABLE
        val fields = uri.rawQuery?.split('&')?.filter { it.isNotEmpty() }.orEmpty()
        fields.take(MOST).forEach { field ->
            val name = field.substringBefore('=')
            parts += if (removable) LinkPart(field.replaceFirst("=", " = "), notes[name] ?: "Follows where you came from", LinkPart.Kind.TAG)
                else LinkPart(field.replaceFirst("=", " = "), "Kept, because the page may need it", LinkPart.Kind.OTHER)
        }
        if (fields.size > MOST) parts += LinkPart("${fields.size - MOST} more", "Kept, because the page may need them", LinkPart.Kind.OTHER)
        uri.rawFragment?.takeIf { it.isNotEmpty() }?.let { parts += LinkPart("#$it", "A place on the page", LinkPart.Kind.OTHER) }
        return parts
    }

    fun fileName(mime: String): String = when (mime) {
        "application/pdf" -> "PDF document"; "text/plain" -> "Text file"; "image/jpeg" -> "JPEG photo"; "image/png" -> "PNG picture"
        "image/webp" -> "WebP picture"; "audio/mpeg" -> "MP3 audio"; "video/mp4" -> "MP4 video"; else -> "File"
    }
    /** For “Put Viewer first for PDF”. */
    fun fileShort(mime: String): String = when (mime) {
        "application/pdf" -> "PDF"; "text/plain" -> "text files"; "image/jpeg" -> "JPEG"; "image/png" -> "PNG"
        "image/webp" -> "WebP"; "audio/mpeg" -> "MP3"; "video/mp4" -> "MP4"; else -> "this type"
    }
}
