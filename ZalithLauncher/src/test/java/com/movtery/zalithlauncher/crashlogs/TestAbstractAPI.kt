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

package com.movtery.zalithlauncher.crashlogs

import com.movtery.zalithlauncher.crashlogs.platform.MCLogsAPI
import com.movtery.zalithlauncher.crashlogs.platform.MirroredAPI
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URI
import java.net.URLDecoder
import java.util.concurrent.TimeUnit

class TestAbstractAPI {
    @Test fun testMirroredAPI() = checkUpload(MirroredAPI, "api.logshare.cn")
    @Test fun testMCLogsAPI() = checkUpload(MCLogsAPI, "api.mclo.gs")

    private fun checkUpload(provider: AbstractAPI, host: String) {
        val endpoint = URI(provider.api)
        assertEquals("https", endpoint.scheme)
        assertEquals(host, endpoint.host)
        assertEquals("/1/log", endpoint.path)
        val content = "TEST + & CONTENT\n雪"
        MockWebServer().use { server ->
            server.start()
            val local = object : AbstractAPI(server.url(endpoint.path).toString(), provider.root) {}
            server.enqueue(MockResponse.Builder().body("""{"success":true,"id":"abc"}""").build())
            val response = runBlocking { local.onUpload(content) }
            assertTrue(response.success)
            assertEquals("abc", response.id)
            val request = requireNotNull(server.takeRequest(5, TimeUnit.SECONDS))
            assertEquals("POST", request.method)
            assertEquals(endpoint.path, request.url.encodedPath)
            assertEquals("content=$content", URLDecoder.decode(requireNotNull(request.body).utf8(), "UTF-8"))
        }

        // Keep the live smoke test explicit. Ordinary unit runs never publish logs.
        if (System.getenv("ZALITH_LIVE_LOG_TESTS") == "1") {
            assertTrue(runBlocking { provider.onUpload("TEST CONTENT") }.success)
        }
    }
}
