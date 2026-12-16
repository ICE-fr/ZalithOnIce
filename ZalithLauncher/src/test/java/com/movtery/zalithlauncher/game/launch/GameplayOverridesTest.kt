/*
 * Zalith Launcher 2
 * Copyright (C) 2025-2026 MovTery <movtery228@qq.com> and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */

package com.movtery.zalithlauncher.game.launch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GameplayOverridesTest {
    @Test fun acceptsBytesAndBinaryUnitsAtBounds() {
        for (value in listOf("16777216", "16384k", "16M")) {
            assertEquals(16777216L, parseInitialHeap("-Xms$value", 1024))
        }
        assertEquals(1073741824L, parseInitialHeap("-Xms1G", 1024))
    }

    @Test fun rejectsInvalidOrOverflowingHeaps() {
        assertNull(parseInitialHeap(null, 1024))
        for (value in listOf("", "15m", "1025m", "-1G", "1gb", "1.0g", "17179869185G", "9223372036854775808")) {
            assertNull(value, parseInitialHeap("-Xms$value", 1024))
        }
    }

    @Test fun limitsProcessorOverridesToAvailableCpus() {
        val prefix = "-XX:ActiveProcessorCount="
        for (value in listOf("1", "8")) assertEquals(value.toInt(), parseProcessorCount(prefix + value, 8))
        for (value in listOf("", "0", "-1", "+2", "9", "2147483648")) {
            assertNull(value, parseProcessorCount(prefix + value, 8))
        }
        assertNull(parseProcessorCount(null, 8))
    }
}
