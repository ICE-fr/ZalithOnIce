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
    val session = try {
        val manager = javaSession(stored, showCode)
        update(AsyncStatus.AUTHENTICATE_MINECRAFT)
        runInterruptible(Dispatchers.IO) {
            val token = manager.minecraftToken.upToDate
            val seconds = (token.expireTimeMs - System.currentTimeMillis()) / 1000
            require(seconds in 1..Int.MAX_VALUE.toLong() && token.token.isNotBlank())
            require(token.type.equals("Bearer", true))
            val refresh = manager.msaToken.cached.refreshToken
                ?: stored?.removePrefix(JAVA_BINDING)
            require(!refresh.isNullOrBlank())
            Triple(MinecraftAuthResponse(token.token, expiresIn = seconds.toInt()),
                JAVA_BINDING + refresh, manager.javaXstsToken.upToDate.userHash)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        currentCoroutineContext().ensureActive()
        if (e is AccountLoginException) throw e
        if (e is MsaRequestException && e.error == "invalid_grant") {
            throw AccountLoginException(LoginError.CredentialsExpired(LoginStage.MICROSOFT_TOKEN))
        }
        // Library exceptions may include complete response bodies.
        val status = (e as? HttpRequestException)?.response?.statusCode
        val message = if (status != null) "MinecraftAuth request rejected (HTTP $status)."
            else "MinecraftAuth sign-in failed or expired. Try again."
        throw AccountLoginException(LoginError.Local(LoginStage.MICROSOFT_TOKEN, message))
    }
    currentCoroutineContext().ensureActive()
    return verifiedAccount(session.first, session.second, session.third, update)
}
