package com.goreecloud.dispatch

import org.junit.Assert.*
import org.junit.Test

class StudioTest {
    private val a = "org.example.browser/.Main"
    private val b = "org.example.other/.Main"
    private val handlers = listOf(Handler(a,"A"),Handler(b,"B"))
    private val id1 = "12345678-1234-1234-1234-123456789abc"
    private val id2 = "12345678-1234-1234-1234-123456789abd"
    private val link = WebLink.parse("https://example.com/video/1?token=synthetic")!!
    private fun rule(id:String=id1, path:String="/video", target:String=a, priority:Int=10, enabled:Boolean=true) =
        Studio.create(id,"example.com",path,target,priority,enabled)!!
    @Test fun roundTrip() { val r=rule(); assertEquals(r,Studio.decode(r.id,Studio.encode(r))) }
    @Test fun disabledRoundTrip() { val r=rule(enabled=false); assertEquals(r,Studio.decode(r.id,Studio.encode(r))) }
    @Test fun invalidIdRejected() { assertNull(Studio.create("bad","example.com","/",a,1,true)) }
    @Test fun invalidPaths() { for(p in listOf("", "abc","/x?token=z","/x#secret","/x%2f","/x//y","/x/../y","/x/.","/x/","/"+ "x".repeat(256))) assertFalse(Studio.validPath(p)) }
    @Test fun validPaths() { for(p in listOf("/","/video","/video/1","/a-b_2.~")) assertTrue(Studio.validPath(p)) }
    @Test fun bounds() { for(p in listOf(-1,101)) assertNull(Studio.create(id1,"example.com","/",a,p,true)) }
    @Test fun invalidHostAndTarget() { assertNull(Studio.create(id1,"example.com/path","/",a,1,true));assertNull(Studio.create(id1,"example.com","/","invalid",1,true)) }
    @Test fun badVersionAndFields() { assertNull(Studio.decode(id1,Studio.encode(rule()).replaceFirst("1|","2|")));assertNull(Studio.decode(id1,"1|example.com|/"));assertNull(Studio.decode(id1,"1|example.com|/|$a|0|2")) }
    @Test fun conflictDetected() { assertEquals(setOf(id1,id2),Studio.conflictIds(listOf(rule(),rule(id2,target=b)))) }
    @Test fun sameTargetNoConflict() { assertTrue(Studio.conflictIds(listOf(rule(),rule(id2))).isEmpty()) }
    @Test fun disabledNoConflict() { assertTrue(Studio.conflictIds(listOf(rule(),rule(id2,target=b,enabled=false))).isEmpty()) }
    @Test fun differentPrioritiesNoConflict() { assertTrue(Studio.conflictIds(listOf(rule(),rule(id2,target=b,priority=11))).isEmpty()) }
    @Test fun ruleOverridesPreference() { assertEquals(a,Studio.simulate(link,handlers,listOf(rule()),SavedPreference("example.com",b,null),0).targetId) }
    @Test fun preferenceFallback() { assertEquals(b,Studio.simulate(link,handlers,listOf(rule(path="/other")),SavedPreference("example.com",b,null),0).targetId) }
    @Test fun conflictDoesNotFallback() { assertEquals(Reason.AMBIGUOUS,Studio.simulate(link,handlers,listOf(rule(),rule(id2,target=b)),SavedPreference("example.com",b,null),0).reason) }
    @Test fun unavailableDoesNotFallback() { assertEquals(Reason.UNAVAILABLE,Studio.simulate(link,listOf(Handler(b,"B")),listOf(rule()),SavedPreference("example.com",b,null),0).reason) }
    @Test fun expiredFallbackNotUsed() { assertEquals(Reason.CHOOSE,Studio.simulate(link,handlers,emptyList(),SavedPreference("example.com",b,10),10).reason) }
    @Test fun pathBoundary() { assertEquals(Reason.CHOOSE,Studio.simulate(link,handlers,listOf(rule(path="/vid")),null,0).reason) }
    @Test fun noQueryStored() { assertFalse(Studio.encode(rule()).contains("synthetic")) }
    @Test fun disabledDraftDoesNotOverrideFallback() {
        val draft = rule(enabled=false)
        val result = Studio.simulate(link, handlers, listOf(draft), SavedPreference("example.com",b,null), 0)
        assertEquals(b,result.targetId)
    }
    @Test fun disabledDraftWithoutFallbackPrompts() {
        assertEquals(Reason.CHOOSE,Studio.simulate(link,handlers,listOf(rule(enabled=false)),null,0).reason)
    }
}
