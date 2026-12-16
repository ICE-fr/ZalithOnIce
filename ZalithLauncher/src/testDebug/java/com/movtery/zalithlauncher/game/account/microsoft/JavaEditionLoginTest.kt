package com.movtery.zalithlauncher.game.account.microsoft

import com.movtery.zalithlauncher.game.account.AccountLoginException
import kotlinx.coroutines.*
import net.lenni0451.commons.httpclient.HttpClient
import net.lenni0451.commons.httpclient.HttpResponse
import net.lenni0451.commons.httpclient.executor.RequestExecutor
import net.lenni0451.commons.httpclient.requests.HttpRequest
import net.raphimc.minecraftauth.MinecraftAuth
import net.raphimc.minecraftauth.msa.exception.MsaRequestException
import org.junit.Assert.*
import org.junit.Test

class JavaEditionLoginTest {
    private val device = """{"user_code":"fixture","device_code":"test","verification_uri":"https://www.microsoft.com/link","expires_in":120,"interval":1}"""
    private val grant = """{"access_token":"fixture","refresh_token":"rotated","expires_in":3600}"""

    private fun mock(reply: (HttpRequest) -> Pair<Int, String>): HttpClient =
        MinecraftAuth.createHttpClient().setExecutor { client ->
            object : RequestExecutor(client) {
                override fun execute(request: HttpRequest): HttpResponse {
                    assertEquals("https", request.getURL().protocol)
                    val (status, body) = reply(request)
                    return HttpResponse(request.getURL(), status, body.toByteArray(),
                        mapOf("Content-Type" to listOf("application/json")))
                }
            }
        }

    @Test fun deviceCodeAndRefreshUseSameConfiguration() = runBlocking {
        var calls = 0
        var shown = false
        val client = mock {
            assertEquals("login.live.com", it.getURL().host)
            200 to if (++calls == 1) device else grant
        }
        val login = javaSession(null, { code, url ->
            assertEquals("fixture", code)
            assertEquals("https://www.microsoft.com/link", url)
            shown = true
        }, client)
        assertTrue(shown)
        assertEquals(2, calls)
        val next = javaSession(JAVA_BINDING + "old", { _, _ -> fail() }, client)
        assertEquals(login.msaApplicationConfig, next.msaApplicationConfig)
        assertEquals("rotated", next.msaToken.cached.refreshToken)
        assertEquals(3, calls)
    }

    @Test fun refreshedSessionExchangesXboxAndMinecraftTokens() = runBlocking {
        val xbox = """{"NotAfter":"2099-01-01T00:00:00Z","Token":"fixture","DisplayClaims":{"xdi":{"did":"device"},"xti":{"tid":"title"},"xui":[{"uhs":"user"}]}}"""
        val client = mock {
            200 to when (it.getURL().host) {
                "login.live.com" -> grant
                "device.auth.xboxlive.com" -> xbox
                "sisu.xboxlive.com" -> """{"UserToken":$xbox,"TitleToken":$xbox,"AuthorizationToken":$xbox}"""
                "api.minecraftservices.com" -> """{"token_type":"Bearer","access_token":"game","expires_in":3600}"""
                else -> error("Unexpected host")
            }
        }
        val manager = javaSession(JAVA_BINDING + "old", { _, _ -> fail() }, client)
        assertEquals("game", manager.minecraftToken.upToDate.token)
        assertEquals("user", manager.javaXstsToken.upToDate.userHash)
    }

    @Test fun foreignCredentialsNeverLeaveDevice() {
        for (stored in listOf("consumers-v2:fixture", "ma-java:unknown:fixture", JAVA_BINDING)) {
            assertThrows(AccountLoginException::class.java) {
                runBlocking { javaSession(stored, { _, _ -> fail() }, mock { error("unexpected network") }) }
            }
        }
    }

    @Test fun denialStopsPolling() {
        var calls = 0
        assertThrows(MsaRequestException::class.java) {
            runBlocking {
                javaSession(null, { _, _ -> }, mock {
                    if (++calls == 1) 200 to device
                    else 400 to """{"error":"access_denied","error_description":"denied"}"""
                })
            }
        }
        assertEquals(2, calls)
    }

    @Test fun cancellationInterruptsPendingPoll() = runBlocking {
        val pending = CompletableDeferred<Unit>()
        var calls = 0
        val job = launch {
            javaSession(null, { _, _ -> }, mock {
                if (++calls == 1) 200 to device else {
                    pending.complete(Unit)
                    400 to """{"error":"authorization_pending","error_description":"pending"}"""
                }
            })
        }
        withTimeout(5000) {
            pending.await()
            job.cancelAndJoin()
        }
        assertTrue(job.isCancelled)
        assertEquals(2, calls)
    }
}
