package com.movtery.zalithlauncher.ui.activities

import org.junit.Assert.*
import org.junit.Test

class GameDisplayPolicyTest {
    @Test fun respectsLifecycleAndOverrides() {
        assertEquals(GameDisplayPolicy.SYSTEM, GameDisplayPolicy.choose(false, true, true, false))
        assertEquals(GameDisplayPolicy.SYSTEM, GameDisplayPolicy.choose(true, false, false, true))
        assertEquals(GameDisplayPolicy.MAXIMUM, GameDisplayPolicy.choose(true, true, true, false))
        assertEquals(GameDisplayPolicy.SIXTY, GameDisplayPolicy.choose(true, true, true, true))
        assertEquals(GameDisplayPolicy.SYSTEM, GameDisplayPolicy.choose(true, true, false, true))
    }

    @Test fun onlySixtyHertzIncludingFractional() {
        val policy = GameDisplayPolicy.choose(true, false, true, false)
        assertEquals(listOf(59.94f, 60f), listOf(30f, 48f, 59.94f, 60f, 90f, 120f).filter(policy::accepts))
    }
}
