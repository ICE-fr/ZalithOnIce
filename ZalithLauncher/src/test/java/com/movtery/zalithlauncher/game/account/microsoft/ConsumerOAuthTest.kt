package com.movtery.zalithlauncher.game.account.microsoft

import com.movtery.zalithlauncher.game.account.AccountLoginException
import com.movtery.zalithlauncher.game.account.LoginError
import com.movtery.zalithlauncher.game.account.TokenCipher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.*
import org.junit.Test
import java.security.GeneralSecurityException
import javax.crypto.KeyGenerator

class ConsumerOAuthTest {
    private val id = "12345678-1234-1234-1234-123456789abc"
    private val base = "https://login.microsoftonline.com/consumers/oauth2/v2.0"
    private fun json(text: String) = Json.parseToJsonElement(text).jsonObject

    @Test fun missingConfigurationStopsBeforeNetwork() {
        for (value in listOf(" ", "invalid", "00000000-0000-0000-0000-000000000000")) {
            val error = assertThrows(AccountLoginException::class.java) { ConsumerOAuth(value, true) }
            assertTrue(error.error is LoginError.Local)
        }
    }

    @Test fun publicDeviceRequestsAndRefreshRotation() = runBlocking {
        for (enabled in listOf(true, false)) {
            val client = ConsumerOAuth(" $id\n", enabled)
            client.device { url, form ->
                assertEquals("$base/devicecode", url)
                assertEquals(setOf("client_id", "scope"), form.names())
                assertEquals(id, form["client_id"])
                assertEquals("XboxLive.signin offline_access", form["scope"])
            }
            val result = client.refresh(client.bind("fixture+/=% &")) { url, form ->
                assertEquals("$base/token", url)
                assertEquals("fixture+/=% &", form["refresh_token"])
                assertEquals("refresh_token", form["grant_type"])
                assertEquals(id, form["client_id"])
                assertNull(form["client_secret"])
                json("""{"access_token":"a","refresh_token":"b","token_type":"Bearer"}""")
            }
            assertEquals("a" to client.bind("b"), result)
            val retained = client.refresh(result.second) { _, form ->
                assertEquals("b", form["refresh_token"])
                json("""{"access_token":"c","token_type":"Bearer"}""")
            }
            assertEquals("c" to result.second, retained)
        }
    }

    @Test fun onlyCompleteBearerGrantsCanCreateSessions() {
        val client = ConsumerOAuth(id, true)
        val grant = json("""{"access_token":"a","refresh_token":"r","token_type":"Bearer","expires_in":3600}""")
        assertEquals(client.bind("r"), client.deviceGrant(grant).refreshToken)
        for (field in grant.keys) {
            assertThrows(AccountLoginException::class.java) {
                client.deviceGrant(kotlinx.serialization.json.JsonObject(grant - field))
            }
        }
    }

    @Test fun unknownIssuerOrDifferentClientNeverPosts() {
        val client = ConsumerOAuth(id, true)
        for (token in listOf("legacy", client.bind("fixture").replace(id, id.reversed()))) {
            assertThrows(AccountLoginException::class.java) {
                runBlocking { client.refresh(token) { _, _ -> error("unexpected request") } }
            }
        }
    }

    @Test fun malformedResponseAndCancellationFailClosed() {
        val client = ConsumerOAuth(id, true)
        assertThrows(AccountLoginException::class.java) {
            runBlocking { client.refresh(client.bind("fixture")) { _, _ -> json("""{"access_token":null}""") } }
        }
        assertThrows(CancellationException::class.java) {
            runBlocking { client.device<Unit> { _, _ -> throw CancellationException() } }
        }
    }

    @Test fun ownershipRequiresMinecraft() {
        for (items in listOf("null", "[]", """[{"name":"other"}]""", "[null]")) {
            val e = assertThrows(AccountLoginException::class.java) {
                requireMinecraftOwnership(json("""{"items":$items}"""))
            }
            assertTrue(e.error is LoginError.GameNotOwned)
        }
        for (name in listOf("product_minecraft", "game_minecraft")) {
            requireMinecraftOwnership(json("""{"items":[{"name":"$name"}]}"""))
        }
    }

    @Test fun ciphertextBoundToAccountAndField() {
        val cipher = TokenCipher(KeyGenerator.getInstance("AES").generateKey())
        val sealed = cipher.encrypt("fixture", "id:refresh")
        assertNotEquals(sealed, cipher.encrypt("fixture", "id:refresh"))
        assertEquals("fixture", cipher.decrypt(sealed, "id:refresh"))
        for (label in listOf("other:refresh", "id:access")) {
            assertThrows(GeneralSecurityException::class.java) { cipher.decrypt(sealed, label) }
        }
    }
}
