package com.goreecloud.dispatch
import org.junit.Assert.*
import org.junit.Test

class LinkPartsTest {
    private fun parts(url: String) = WebLink.parse(url)!!.let { LinkParts.read(it, Lens.inspect(it)) }
    @Test fun siteOnly() { val p = parts("https://example.org/"); assertEquals(1, p.size); assertTrue(p[0].note.endsWith("is encrypted")) }
    @Test fun plainHttpIsNamed() { assertTrue(parts("http://example.org/a")[0].note.endsWith("not encrypted")) }
    @Test fun portIsShown() { assertEquals("example.org:8443", parts("https://example.org:8443/")[0].text) }
    @Test fun tagsAreExplained() {
        val p = parts("https://example.org/a?utm_source=news&utm_campaign=fall")
        assertEquals(listOf(LinkPart.Kind.SITE, LinkPart.Kind.PAGE, LinkPart.Kind.TAG, LinkPart.Kind.TAG), p.map { it.kind })
        assertEquals("utm_source = news", p[2].text)
    }
    @Test fun mixedFieldsAreKept() {
        val p = parts("https://example.org/a?utm_source=news&token=abc=")
        assertTrue(p.none { it.kind == LinkPart.Kind.TAG }); assertEquals("token = abc=", p[3].text); assertTrue(p[3].note.startsWith("Kept"))
    }
    @Test fun fragmentIsKept() { assertEquals("#part", parts("https://example.org/a#part").last().text) }
    @Test fun longQueriesAreShortened() {
        val p = parts("https://example.org/?" + (1..40).joinToString("&") { "k$it=v" })
        assertEquals(1 + LinkParts.MOST + 1, p.size); assertEquals("28 more", p.last().text)
    }
    @Test fun everyFileTypeHasAName() { FileRoute.supportedTypes.forEach { assertNotEquals("File", LinkParts.fileName(it)); assertNotEquals("this type", LinkParts.fileShort(it)) } }
}
