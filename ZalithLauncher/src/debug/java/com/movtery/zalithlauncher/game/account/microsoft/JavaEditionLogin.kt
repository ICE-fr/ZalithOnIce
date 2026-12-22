package com.movtery.zalithlauncher.game.account.microsoft

import com.movtery.zalithlauncher.game.account.Account
import com.movtery.zalithlauncher.game.account.AccountLoginException
import com.movtery.zalithlauncher.game.account.LoginError
import com.movtery.zalithlauncher.game.account.LoginStage
import com.movtery.zalithlauncher.game.account.microsoft.models.MinecraftAuthResponse
import kotlinx.coroutines.*
import net.lenni0451.commons.httpclient.HttpClient
import net.lenni0451.commons.httpclient.exceptions.HttpRequestException
import net.raphimc.minecraftauth.MinecraftAuth
import net.raphimc.minecraftauth.java.JavaAuthManager
import net.raphimc.minecraftauth.msa.exception.MsaRequestException
import net.raphimc.minecraftauth.msa.service.impl.DeviceCodeMsaAuthService
import com.movtery.zalithlauncher.game.account.LoginApiError
import net.raphimc.minecraftauth.util.http.exception.ApiHttpRequestException
import net.raphimc.minecraftauth.xbl.exception.XblRequestException
import java.net.URI

// Only the debug source set can initiate a Java Edition default session.
// Change the binding if the pinned library or its default application changes.
internal const val JAVA_BINDING = "ma-java:5.0.2:live:android:"

internal suspend fun javaSession(
    stored: String?,
    showCode: (String, String) -> Unit,
    client: HttpClient = MinecraftAuth.createHttpClient()
): JavaAuthManager = runInterruptible(Dispatchers.IO) {
    val builder = JavaAuthManager.create(client).deviceType("Android")
    if (stored != null) {
        if (!stored.startsWith(JAVA_BINDING) || stored.removePrefix(JAVA_BINDING).isBlank()) {
            throw AccountLoginException(LoginError.CredentialsExpired(LoginStage.MICROSOFT_TOKEN))
        }
        builder.login(stored.removePrefix(JAVA_BINDING))
    } else {
        builder.login { http, config ->
            DeviceCodeMsaAuthService(http, config) { code ->
                val uri = URI(code.verificationUri)
                require(uri.scheme == "https" && uri.userInfo == null &&
                    uri.host in setOf("microsoft.com", "www.microsoft.com", "login.live.com",
                        "login.microsoftonline.com", "aka.ms"))
                require(code.userCode.isNotBlank() && code.intervalMs > 0 && !code.isExpired)
                showCode(code.userCode, code.verificationUri)
            }
        }
    }
}

internal suspend fun javaEditionLogin(
    stored: String?,
    showCode: (String, String) -> Unit,
    update: (AsyncStatus) -> Unit
): Account {
    if (!com.movtery.zalithlauncher.BuildConfig.EXPERIMENTAL_JAVA_LOGIN) {
        throw AccountLoginException(LoginError.CredentialsExpired(LoginStage.MICROSOFT_TOKEN))
    }
    val session = exchangeJavaSession(stored, showCode, update, MinecraftAuth.createHttpClient())
    currentCoroutineContext().ensureActive()
    return verifiedAccount(session.first, session.second, session.third, update)
}

private val safeCodes = setOf(
    "invalid_grant", "invalid_client", "unauthorized_client", "invalid_scope", "access_denied",
    "authorization_declined", "expired_token", "bad_verification_code", "slow_down",
    "ForbiddenOperationException", "NOT_FOUND", "FORBIDDEN", "UNAUTHORIZED"
)

internal suspend fun exchangeJavaSession(
    stored: String?,
    showCode: (String, String) -> Unit,
    update: (AsyncStatus) -> Unit,
    client: HttpClient
): Triple<MinecraftAuthResponse, String, String> {
    var stage = if (stored == null) LoginStage.MICROSOFT_DEVICE_CODE else LoginStage.MICROSOFT_TOKEN
    var host = "login.live.com"
    try {
        val manager = javaSession(stored, { code, url ->
            showCode(code, url)
            stage = LoginStage.MICROSOFT_TOKEN
        }, client)
        // Resolve the same cached holders in dependency order so a failed request
        // is attributed to its actual service, including non-HTTP failures.
        stage = LoginStage.XBOX_LIVE
        host = "device.auth.xboxlive.com"
        update(AsyncStatus.GETTING_XBL_TOKEN)
        runInterruptible(Dispatchers.IO) { manager.xblDeviceToken.upToDate }
        stage = LoginStage.XBOX_SECURITY_TOKEN
        host = "sisu.xboxlive.com"
        update(AsyncStatus.GETTING_XSTS_TOKEN)
        val xsts = runInterruptible(Dispatchers.IO) { manager.javaXstsToken.upToDate }
        stage = LoginStage.MINECRAFT_LOGIN
        host = "api.minecraftservices.com"
        update(AsyncStatus.AUTHENTICATE_MINECRAFT)
        val token = runInterruptible(Dispatchers.IO) { manager.minecraftToken.upToDate }
        val seconds = (token.expireTimeMs - System.currentTimeMillis()) / 1000
        require(seconds in 1..Int.MAX_VALUE.toLong() && token.token.isNotBlank())
        require(token.type.equals("Bearer", true))
        val refresh = manager.msaToken.cached.refreshToken ?: stored?.removePrefix(JAVA_BINDING)
        require(!refresh.isNullOrBlank())
        return Triple(MinecraftAuthResponse(token.token, expiresIn = seconds.toInt()),
            JAVA_BINDING + refresh, xsts.userHash)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        currentCoroutineContext().ensureActive()
        if (e is AccountLoginException) throw e
        if (stored != null && e is MsaRequestException && e.error == "invalid_grant") {
            throw AccountLoginException(LoginError.CredentialsExpired(LoginStage.MICROSOFT_TOKEN))
        }
        // Do not propagate library messages, URLs, arbitrary error codes or causes.
        if (e is HttpRequestException) {
            val code = when (e) {
                is XblRequestException -> e.errorCode.takeIf {
                    it == 2148916227L || it == 2148916229L || it in 2148916233L..2148916238L
                }?.toString()
                is ApiHttpRequestException -> e.error.takeIf { it in safeCodes }
                else -> null
            }
            throw AccountLoginException(LoginError.Api(stage, e.response.statusCode,
                LoginApiError(code = code, path = host)))
        }
        throw AccountLoginException(LoginError.Local(stage, "MinecraftAuth failed at $stage ($host)."))
    }
}
