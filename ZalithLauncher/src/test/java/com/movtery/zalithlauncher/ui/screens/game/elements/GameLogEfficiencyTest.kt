package com.movtery.zalithlauncher.ui.screens.game.elements

import com.movtery.zalithlauncher.ui.screens.game.elements.log_parser.LogParseCore
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test

class GameLogEfficiencyTest {
    @Test fun idleConsumerSuspendsAndBurstsRetainOnlyVisibleTail() = runBlocking {
        val logs = PendingGameLogs(3)
        repeat(2) {
            val batch = async(start = CoroutineStart.UNDISPATCHED) { logs.nextBatch(0) }
            assertFalse(batch.isCompleted)
            for (i in 0..10) logs.append("line $i")
            assertEquals(listOf("line 8", "line 9", "line 10"), withTimeout(2000) { batch.await().lines })
        }
    }

    @Test fun linesBeforeSubscriptionAreDeliveredOnce() = runBlocking {
        val logs = PendingGameLogs(1)
        logs.append("first")
        logs.append("last")
        assertEquals(listOf("last"), withTimeout(2000) { logs.nextBatch(0).lines })
        val next = async(start = CoroutineStart.UNDISPATCHED) { logs.nextBatch(0) }
        assertFalse(next.isCompleted)
        next.cancel()
    }

    @Test fun clearingDropsPendingLinesAndInvalidatesInFlightBatch() = runBlocking {
        val logs = PendingGameLogs(3)
        logs.append("in flight")
        val old = logs.nextBatch(0)
        logs.append("stale")
        logs.clear()
        assertNotEquals(old.generation, logs.generation)
        logs.append("new")
        assertEquals(listOf("new"), withTimeout(2000) { logs.nextBatch(0).lines })
    }

    @Test fun timestampMatchesOnlyAtCursor() {
        for (time in listOf("2026-11-01T01:02:03.45Z", "2026-11-01 9:10:11", "1:02:03.004")) {
            val text = "1 foo [$time] INFO"
            assertNull(LogParseCore.matchTime(text, 0))
            assertNull(LogParseCore.matchTime(text, 2))
            assertEquals(time, LogParseCore.matchTime(text, 7))
            assertNull(LogParseCore.matchTime(text, text.length))
        }
    }
}
