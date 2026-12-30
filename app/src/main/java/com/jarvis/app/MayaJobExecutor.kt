package com.jarvis.app

import android.os.Handler
import android.os.Looper
import java.util.concurrent.atomic.AtomicBoolean

/** Single bounded job: observe, act, verify, retry at most twice, then stop. */
class MayaJobExecutor(
    private val service: JarvisAccess,
    private val onStatus: (String) -> Unit = {}
) {
    data class Step(val label: String, val action: (OpenRingMayaBridge) -> Boolean,
                    val verify: (OpenRingMayaBridge) -> Boolean)
    enum class State { IDLE, RUNNING, VERIFYING, COMPLETED, NEEDS_USER, CANCELLED }

    companion object { private val globalRunning = AtomicBoolean(false) }

    private val handler = Handler(Looper.getMainLooper())
    private val cancelled = AtomicBoolean(false)
    @Volatile var state = State.IDLE
        private set

    @Synchronized fun start(steps: List<Step>, onFinished: (State, String) -> Unit): Boolean {
        if (state == State.RUNNING || state == State.VERIFYING || steps.isEmpty()) return false
        if (!globalRunning.compareAndSet(false, true)) return false
        cancelled.set(false)
        state = State.RUNNING
        onStatus("काम शुरू")
        runStep(OpenRingMayaBridge(service), steps, 0, 0, onFinished)
        return true
    }

    fun cancel() {
        cancelled.set(true)
        handler.removeCallbacksAndMessages(null)
        state = State.CANCELLED
        globalRunning.set(false)
        onStatus("काम रोक दिया")
    }

    private fun runStep(b: OpenRingMayaBridge, steps: List<Step>, index: Int, retry: Int,
                        done: (State, String) -> Unit) {
        if (cancelled.get()) return finish(State.CANCELLED, "काम रोक दिया", done)
        if (index >= steps.size) return finish(State.COMPLETED, "सभी चरण पूरे और जाँचे गए", done)
        val step = steps[index]
        onStatus("काम: ${step.label}")
        val acted = try { step.action(b) } catch (_: Exception) { false }
        state = State.VERIFYING
        handler.postDelayed({
            if (cancelled.get()) return@postDelayed finish(State.CANCELLED, "काम रोक दिया", done)
            val verified = try { acted && step.verify(b) } catch (_: Exception) { false }
            if (verified) {
                state = State.RUNNING
                runStep(b, steps, index + 1, 0, done)
            } else if (retry < 2) {
                state = State.RUNNING
                onStatus("${step.label}: दोबारा जाँच")
                handler.postDelayed({ runStep(b, steps, index, retry + 1, done) }, 700L)
            } else finish(State.NEEDS_USER, "${step.label}: स्क्रीन पर बदलाव सत्यापित नहीं हुआ। कृपया फोन जाँचें।", done)
        }, 900L)
    }

    private fun finish(next: State, message: String, done: (State, String) -> Unit) {
        state = next
        globalRunning.set(false)
        onStatus(message)
        done(next, message)
    }
}
