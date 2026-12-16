package com.movtery.zalithlauncher.game.account.microsoft

import com.movtery.zalithlauncher.game.account.AccountLoginException
import com.movtery.zalithlauncher.game.account.LoginError
import com.movtery.zalithlauncher.game.account.LoginStage
import com.movtery.zalithlauncher.game.account.LoginApiError
import com.movtery.zalithlauncher.game.account.persistMicrosoftLogin
import com.movtery.zalithlauncher.ui.androidText
import com.movtery.zalithlauncher.viewmodel.ErrorViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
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

    private fun mock(xErr: String? = null, reply: (HttpRequest) -> Pair<Int, String>): HttpClient =
        MinecraftAuth.createHttpClient().setExecutor { client ->
            object : RequestExecutor(client) {
                override fun execute(request: HttpRequest): HttpResponse {
                    assertEquals("https", request.getURL().protocol)
                    val (status, body) = reply(request)
                    return HttpResponse(request.getURL(), status, body.toByteArray(),
                        buildMap {
                            put("Content-Type", listOf("application/json"))
                            if (status == 401 && xErr != null) put("X-Err", listOf(xErr))
                        })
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
        val client = mock { 200 to success(it.getURL().host) }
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
    private val xbox = """{"NotAfter":"2099-01-01T00:00:00Z","Token":"fixture","DisplayClaims":{"xdi":{"did":"device"},"xti":{"tid":"title"},"xui":[{"uhs":"user"}]}}"""

    private fun success(host: String) = when (host) {
        "login.live.com" -> grant
        "device.auth.xboxlive.com" -> xbox
        "sisu.xboxlive.com" -> """{"UserToken":$xbox,"TitleToken":$xbox,"AuthorizationToken":$xbox}"""
        "api.minecraftservices.com" -> """{"token_type":"Bearer","access_token":"game","expires_in":3600}"""
        else -> error("Unexpected host")
    }

    @Test fun rejectionIdentifiesOnlyStageHostAndAllowedCode() {
        val stages = listOf(
            LoginStage.MICROSOFT_DEVICE_CODE to "login.live.com",
            LoginStage.MICROSOFT_TOKEN to "login.live.com",
            LoginStage.XBOX_LIVE to "device.auth.xboxlive.com",
            LoginStage.XBOX_SECURITY_TOKEN to "sisu.xboxlive.com",
            LoginStage.MINECRAFT_LOGIN to "api.minecraftservices.com"
        )
        stages.forEachIndexed { index, (stage, host) ->
            var n = 0
            val client = mock {
                val step = n++
                if (step == index) {
                    val body = when (stage) {
                        LoginStage.XBOX_SECURITY_TOKEN -> """{"XErr":2148916233,"Message":"private"}"""
                        LoginStage.MICROSOFT_TOKEN -> """{"error":"access_denied","error_description":"private"}"""
                        else -> """{"error":"private","errorMessage":"private","error_description":"private"}"""
                    }
                    401 to body
                } else 200 to if (step == 0) device else success(it.getURL().host)
            }
            val failure = assertThrows(AccountLoginException::class.java) {
                runBlocking { exchangeJavaSession(null, { _, _ -> }, {}, client) }
            }
            val api = failure.error as LoginError.Api
            assertEquals(stage, api.stage)
            assertEquals(401, api.httpStatus)
            assertEquals(host, api.response.path)
            assertFalse(failure.toString().contains("private"))
            assertNull(failure.cause)
            assertEquals(index + 1, n)
            if (index == 3) assertEquals("2148916233", api.response.code)
            if (index == 1) assertEquals("access_denied", api.response.code)
        }
    }

    @Test fun downstreamRejectionsDoNotEchoBodies() {
        for (stage in listOf(LoginStage.MINECRAFT_ENTITLEMENTS, LoginStage.MINECRAFT_PROFILE)) {
            val failure = assertThrows(AccountLoginException::class.java) {
                runBlocking {
                    minecraftStep<Unit>(stage) {
                        throw AccountLoginException(LoginError.Api(stage, 401, LoginApiError(message = "private")))
                    }
                }
            }
            assertEquals(LoginError.Api(stage, 401, LoginApiError(path = "api.minecraftservices.com")), failure.error)
        }
    }

    @Test fun browserReturnDeliversQueuedErrorOnce() = runBlocking {
        val model = ErrorViewModel()
        val message = ErrorViewModel.ThrowableMessage(androidText("Login"), androidText("401"))
        model.showError(message) // No STARTED collector while browser is open.
        assertEquals(message, withTimeout(2000) { model.errorEvents.first() })
        val next = message.copy(message = androidText("Next"))
        model.showError(next)
        assertEquals(next, withTimeout(2000) { model.errorEvents.first() })
    }

    @Test fun pendingThenApprovedPublishesBeforeCosmetics() = runBlocking {
        var calls = 0
        val client = mock {
            when (++calls) {
                1 -> 200 to device
                2 -> 400 to """{"error":"authorization_pending","error_description":"pending"}"""
                else -> 200 to success(it.getURL().host)
            }
        }
        val grant = exchangeJavaSession(null, { _, _ -> }, {}, client)
        assertEquals("game", grant.first.accessToken)
        assertEquals(JAVA_BINDING + "rotated", grant.second)
        assertEquals(6, calls)
        var saved = false
        persistMicrosoftLogin({ yield(); saved = true }, { saved })
        assertTrue(saved)
    }

    @Test fun failedSaveOrMissingPublicationNeverReportsSuccess() {
        for (failSave in listOf(true, false)) {
            val failure = assertThrows(AccountLoginException::class.java) {
                runBlocking { persistMicrosoftLogin({ if (failSave) error("private") }, { false }) }
            }
            assertTrue(failure.error is LoginError.Local)
            assertFalse(failure.toString().contains("private"))
        }
    }

    @Test fun sisuReportsOnlyRecognizedXboxCodes() {
        for (raw in listOf(0x87DD000EL, 0x8015DC23L, 0x8015DC0EL, 0x87DD000EL.toInt().toLong(), 0x8015DC07L, 123L)) {
            val client = mock {
                if (it.getURL().host == "sisu.xboxlive.com") {
                    401 to """{"XErr":$raw,"Message":"private"}"""
                } else 200 to success(it.getURL().host)
            }
            val failure = assertThrows(AccountLoginException::class.java) {
                runBlocking { exchangeJavaSession(JAVA_BINDING + "old", { _, _ -> fail() }, {}, client) }
            }
            val api = failure.error as LoginError.Api
            assertEquals(LoginStage.XBOX_SECURITY_TOKEN, api.stage)
            assertEquals("sisu.xboxlive.com", api.response.path)
            assertEquals(if (raw == 123L || raw == 0x8015DC07L) null else raw.toUInt().toString(), api.response.code)
            if (raw.toUInt().toLong() == 0x87DD000EL) assertEquals("AM_E_TITLE_NOT_AUTHORIZED", api.response.detailReason)
            if (raw == 123L || raw == 0x8015DC07L) assertNull(api.response.detailReason)
            assertFalse(failure.toString().contains("private"))
        }
    }

    @Test fun nestedDeviceFailureUsesResponseHostWithoutQueryOrBody() {
        val client = mock {
            if (it.getURL().host == "sisu.xboxlive.com") {
                throw net.lenni0451.commons.httpclient.exceptions.HttpRequestException(
                    HttpResponse(java.net.URL("https://device.auth.xboxlive.com/device/authenticate?private"),
                        401, "private".toByteArray(), emptyMap()))
            }
            200 to success(it.getURL().host)
        }
        val failure = assertThrows(AccountLoginException::class.java) {
            runBlocking { exchangeJavaSession(JAVA_BINDING + "old", { _, _ -> fail() }, {}, client) }
        }
        assertEquals(LoginError.Api(LoginStage.XBOX_LIVE, 401,
            LoginApiError(path = "device.auth.xboxlive.com")), failure.error)
        assertFalse(failure.toString().contains("private"))
    }

    @Test fun xboxHeaderSurvivesEmptyUnauthorizedResponse() {
        val client = mock(xErr = "2148916233") {
            if (it.getURL().host == "sisu.xboxlive.com") 401 to ""
            else 200 to success(it.getURL().host)
        }
        val failure = assertThrows(AccountLoginException::class.java) {
            runBlocking { exchangeJavaSession(JAVA_BINDING + "old", { _, _ -> fail() }, {}, client) }
        }
        val response = (failure.error as LoginError.Api).response
        assertEquals("2148916233", response.code)
        assertEquals("XO_E_ACCOUNT_CREATION_REQUIRED", response.detailReason)
    }
}
