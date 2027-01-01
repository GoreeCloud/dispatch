package com.goreecloud.dispatch

import org.junit.Assert.*
import org.junit.Test

class SharedFileTest {
    private val uri = "content://org.example.documents/document/123"
    private val other = "content://org.example.documents/document/456"

    private fun candidate(action: SharedFile.Action = SharedFile.Action.SEND, data: String? = null,
                          stream: String? = uri, present: Boolean = true, clip: Boolean = true,
                          clipUri: String? = uri, count: Int = 1, nested: Boolean = false,
                          mime: String? = "text/plain", read: Boolean = true, prefix: Boolean = false) =
        SharedFile.candidate(action, data, stream, present, clip, clipUri, count, nested, mime, read, prefix)

    @Test fun singleShare() { assertEquals(uri, candidate()?.uri) }
    @Test fun singleView() {
        assertEquals(uri, candidate(SharedFile.Action.VIEW, data = uri, stream = null, present = false)?.uri)
    }
    @Test fun matchingDataAndStream() { assertEquals(uri, candidate(data = uri)?.uri) }
    @Test fun shareWithoutClip() { assertEquals(uri, candidate(clip = false, clipUri = null, count = 0)?.uri) }
    @Test fun missingReadOrPrefixRejected() {
        assertNull(candidate(read = false)); assertNull(candidate(prefix = true))
    }
    @Test fun ambiguousSourceRejected() {
        assertNull(candidate(data = other)); assertNull(candidate(clipUri = other))
        assertNull(candidate(count = 2)); assertNull(candidate(clipUri = null))
    }
    @Test fun nestedIntentRejected() { assertNull(candidate(nested = true)) }
    @Test fun malformedOrMissingStreamRejected() {
        assertNull(candidate(stream = null)); assertNull(candidate(present = false))
        assertNull(candidate(SharedFile.Action.VIEW, data = uri))
        assertNull(candidate(stream = "file:///tmp/document.txt", clipUri = "file:///tmp/document.txt"))
    }
    @Test fun unsupportedMimeRejected() { assertNull(candidate(mime = "application/octet-stream")); assertNull(candidate(mime = null)) }
    @Test fun actualReadAndProviderMimeRequired() {
        val value = candidate()!!
        assertSame(value, SharedFile.verified(value, "text/plain", true))
        assertNull(SharedFile.verified(value, "image/png", true))
        assertNull(SharedFile.verified(value, null, true))
        assertNull(SharedFile.verified(value, "text/plain", false))
    }
}
