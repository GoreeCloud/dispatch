package com.goreecloud.dispatch

/** Main-thread-only generation gate. A cancelled or superseded result cannot complete a request. */
internal class ProviderRequestGate {
    private var generation = 0L
    private var active: Long? = null
    fun begin(): Long = (++generation).also { active = it }
    fun invalidate() { generation++; active = null }
    fun finish(token: Long): Boolean {
        if (active != token) return false
        active = null
        return true
    }
}
