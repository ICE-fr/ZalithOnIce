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

package com.movtery.zalithlauncher.game.download.engine

import com.movtery.zalithlauncher.game.version.mod.computeModFingerprints
import com.movtery.zalithlauncher.utils.file.calculateFileSha1
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FileSinkDigestTest {
    @get:Rule val directory = TemporaryFolder()

    @Test fun sha1MatchesAcrossChunkedDownloadsAndModScans() = runBlocking {
        val file = directory.newFile("fixture.jar")
        val sha1 = "a9993e364706816aba3e25717850c26c9cd0d89d"
        val bytes = "_abc_".toByteArray()
        FileSink(file, sha1.uppercase()).use {
            it.write(bytes, 1, 1)
            it.write(bytes, 2, 2)
            it.finish()
        }
        assertArrayEquals("abc".toByteArray(), file.readBytes())
        assertEquals(sha1, calculateFileSha1(file))
        assertEquals(sha1, computeModFingerprints(file).sha1)
    }
}
