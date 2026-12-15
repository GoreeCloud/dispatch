package com.goreecloud.dispatch

import org.junit.Assert.*
import org.junit.Test

class FileRoutingTest {
    private val valid = "content://org.example.documents/document/123"
    @Test fun acceptsSupportedTypes() {
        FileRoute.supportedTypes.forEach { assertEquals(it, FileRoute.parse(valid,it)!!.mime) }
    }
    @Test fun originalPreserved() {
        val uri = "$valid%2F456?key=synthetic"
        assertEquals(uri,FileRoute.parse(uri,"application/pdf")!!.uri)
    }
    @Test fun unsupportedMimesRejected() {
        listOf(null,"*/*","application/octet-stream","application/vnd.android.package-archive","text/html","image/svg+xml","application/pdf; charset=utf-8").forEach {
            assertNull(FileRoute.parse(valid,it))
        }
    }
    @Test fun invalidSchemesRejected() {
        listOf("file:///tmp/one.pdf","https://example.com/one.pdf","intent://example.com","CONTENT://org.example/doc/1").forEach {
            assertNull(FileRoute.parse(it,"application/pdf"))
        }
    }
    @Test fun malformedAuthoritiesRejected() {
        listOf("content:///document/1","content://10@org.example/doc/1","content://org.example:9/doc/1","content://org%2eexample/doc/1").forEach {
            assertNull(FileRoute.parse(it,"application/pdf"))
        }
    }
    @Test fun fragmentsAndTreeRejected() {
        listOf("content://org.example/tree/1","content://org.example/doc/1#fragment","content://org.example/").forEach {
            assertNull(FileRoute.parse(it,"application/pdf"))
        }
    }
    @Test fun bounded() { assertNull(FileRoute.parse(valid+"a".repeat(8192),"application/pdf")) }
    @Test fun invalidCharacters() {
        listOf(" ","\\","\n").forEach { assertNull(FileRoute.parse(valid+it,"application/pdf")) }
    }
    @Test fun redacted() { assertEquals("FileRoute(redacted)",FileRoute.parse(valid,"application/pdf").toString()) }
}
