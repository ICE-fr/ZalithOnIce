package com.movtery.zalithlauncher.ui.screens.game.elements

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay

/** Single consumer. Only the visible tail is needed; the native file log is independent. */
internal class PendingGameLogs(private val capacity: Int) {
    class Batch(val generation: Long, val lines: List<String>)

    @Volatile var generation = 0L
        private set

    private val ready = Channel<Unit>(Channel.CONFLATED)
    private var pending = ArrayDeque<String>()

    @Synchronized
    fun append(line: String) {
        val wasEmpty = pending.isEmpty()
        if (pending.size == capacity) pending.removeFirst()
        pending.addLast(line)
        if (wasEmpty) ready.trySend(Unit)
    }

    @Synchronized
    fun clear() {
        generation++
        pending.clear()
        ready.tryReceive()
    }

    suspend fun nextBatch(intervalMs: Long): Batch {
        while (true) {
            ready.receive()
            delay(intervalMs)
            synchronized(this) {
                if (pending.isNotEmpty()) {
                    ready.tryReceive() // A clear followed by new input during the delay.
                    return Batch(generation, pending.also { pending = ArrayDeque() })
                }
            }
        }
    }
}
