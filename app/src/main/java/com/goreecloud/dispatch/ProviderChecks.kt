package com.goreecloud.dispatch

import android.os.Handler as MainHandler
import android.os.Looper
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.Future
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

/**
 * Asks another app's file provider in the background, one request at a time. Main thread only.
 * A slow provider cannot spawn unlimited threads, and a late or cancelled answer is never used.
 */
class ProviderChecks(private val busy: (Boolean) -> Unit) {
    companion object {
        const val TIMEOUT_MS = 5000L
        private val workers = ThreadPoolExecutor(2, 2, 30, TimeUnit.SECONDS, ArrayBlockingQueue(2),
            ThreadPoolExecutor.AbortPolicy()).apply { allowCoreThreadTimeOut(true) }
    }
    private val gate = ProviderRequestGate()
    private val main = MainHandler(Looper.getMainLooper())
    private var future: Future<*>? = null
    private var timeout: Runnable? = null

    fun cancel() {
        gate.invalidate()
        future?.cancel(true); future = null
        workers.purge()
        timeout?.let(main::removeCallbacks); timeout = null
        busy(false)
    }

    fun <T> ask(task: () -> T?, done: (T?) -> Unit) {
        cancel()
        val token = gate.begin()
        busy(true)
        fun finish(value: T?) {
            if (!gate.finish(token)) return
            timeout?.let(main::removeCallbacks); timeout = null
            future?.cancel(true); future = null
            busy(false)
            done(value)
        }
        val limit = Runnable { finish(null) }
        timeout = limit
        main.postDelayed(limit, TIMEOUT_MS)
        try {
            future = workers.submit {
                val value = try { task() } catch (_: RuntimeException) { null }
                main.post { finish(value) }
            }
        } catch (_: RejectedExecutionException) { finish(null) }
    }
}
