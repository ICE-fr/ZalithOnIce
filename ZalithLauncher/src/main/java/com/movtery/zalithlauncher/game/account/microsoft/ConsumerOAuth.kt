package com.movtery.zalithlauncher.game.account.microsoft

import com.movtery.zalithlauncher.game.account.AccountLoginException
import com.movtery.zalithlauncher.game.account.LoginError
import com.movtery.zalithlauncher.game.account.LoginStage
import com.movtery.zalithlauncher.game.account.microsoft.models.TokenResponse
import io.ktor.http.Parameters
import io.ktor.http.parseQueryString
import kotlinx.serialization.json.*
import net.raphimc.minecraftauth.msa.data.MsaEnvironment
import net.raphimc.minecraftauth.msa.model.MsaApplicationConfig
import net.raphimc.minecraftauth.msa.request.MsaDeviceCodeRequest
import net.raphimc.minecraftauth.msa.request.MsaRefreshTokenRequest

// Use only public-client requests. Ktor owns cancellation and v2 device polling.
internal class ConsumerOAuth(rawId: String, private val useLibrary: Boolean) {
    val id = rawId.trim().lowercase().also {
        if (!it.matches(Regex("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}")) ||
            it.all { c -> c == '0' || c == '-' }
        ) throw AccountLoginException(LoginError.Local(
            LoginStage.MICROSOFT_DEVICE_CODE,
            "Microsoft login requires a build with an approved project public-client ID (OAUTH_CLIENT_ID)."
        ))
    }
    private val scope = "XboxLive.signin offline_access"
    private val config by lazy {
        MsaApplicationConfig(id, scope, null, null, MsaEnvironment.MICROSOFT_ONLINE_CONSUMERS)
    }
    private val endpoint = "$MICROSOFT_AUTH_URL/consumers/oauth2/v2.0"
    val tokenUrl = "$endpoint/token"

    suspend fun <T> device(post: suspend (String, Parameters) -> T): T {
        if (useLibrary) {
            val request = MsaDeviceCodeRequest(config)
            return post(request.getURL().toString(), parseQueryString(checkNotNull(request.content).asString))
        }
        return post("$endpoint/devicecode", Parameters.build {
            append("client_id", id)
            append("scope", scope)
        })
    }

    // Keep the binding inside the encrypted refresh field, without a Room migration.
    fun bind(token: String): String {
        if (token.isBlank()) expired()
        return "consumers-v2:$id:$token"
    }

    private fun expired(): Nothing =
        throw AccountLoginException(LoginError.CredentialsExpired(LoginStage.MICROSOFT_TOKEN))

    private fun access(response: JsonObject): String {
        if ("error" in response || !response.token("token_type").equals("Bearer", true)) expired()
        return response.token("access_token") ?: expired()
    }

    fun deviceGrant(response: JsonObject) = TokenResponse(
        accessToken = access(response),
        refreshToken = bind(response.token("refresh_token") ?: expired()),
        expiresIn = (response["expires_in"] as? JsonPrimitive)?.intOrNull?.takeIf { it > 0 } ?: expired()
    )

    suspend fun refresh(stored: String, post: suspend (String, Parameters) -> JsonObject): Pair<String, String> {
        // Unmarked credentials have no verifiable issuer/client. Require interactive login.
        val prefix = "consumers-v2:$id:"
        if (!stored.startsWith(prefix)) expired()
        val token = stored.removePrefix(prefix)
        if (token.isBlank()) expired()
        val response = if (useLibrary) {
            val request = MsaRefreshTokenRequest(config, token)
            post(request.getURL().toString(), parseQueryString(checkNotNull(request.content).asString))
        } else {
            post(tokenUrl, Parameters.build {
                append("client_id", id)
                append("scope", scope)
                append("grant_type", "refresh_token")
                append("refresh_token", token)
            })
        }
        return access(response) to bind(response.token("refresh_token") ?: token)
    }
}

internal fun JsonObject.token(key: String) =
    (get(key) as? JsonPrimitive)?.takeIf { it.isString }?.content?.takeIf { it.isNotBlank() }

internal fun requireMinecraftOwnership(response: JsonObject) {
    val owned = (response["items"] as? JsonArray)?.any {
        when ((it as? JsonObject)?.token("name")) {
            "game_minecraft", "product_minecraft" -> true
            else -> false
        }
    }
    if (owned != true) throw AccountLoginException(LoginError.GameNotOwned())
}
