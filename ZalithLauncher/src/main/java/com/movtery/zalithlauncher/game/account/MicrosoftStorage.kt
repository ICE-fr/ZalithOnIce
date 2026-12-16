package com.movtery.zalithlauncher.game.account

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val ALIAS = "zalith.microsoft.v1"
private const val PREFIX = "ms-gcm1:"
private val storage by lazy {
    val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    val key = store.getKey(ALIAS, null) as? SecretKey
        ?: KeyGenerator.getInstance("AES", "AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build())
            generateKey()
        }
    TokenCipher(key)
}

internal class TokenCipher(private val key: SecretKey) {
    fun encrypt(value: String, binding: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        cipher.updateAAD(binding.toByteArray())
        check(cipher.iv.size == 12)
        return PREFIX + Base64.getEncoder().encodeToString(cipher.iv + cipher.doFinal(value.toByteArray()))
    }

    fun decrypt(value: String, binding: String): String {
        require(value.startsWith(PREFIX))
        val bytes = Base64.getDecoder().decode(value.removePrefix(PREFIX))
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, bytes, 0, 12))
        cipher.updateAAD(binding.toByteArray())
        return cipher.doFinal(bytes, 12, bytes.size - 12).decodeToString()
    }
}

internal fun Account.forDatabase(): Account {
    if (accountType != AccountType.MICROSOFT.tag) return this
    return copy(
        accessToken = storage.encrypt(accessToken, "$uniqueUUID:access"),
        refreshToken = storage.encrypt(refreshToken, "$uniqueUUID:refresh")
    )
}

internal fun Account.fromDatabase(): Account {
    if (accountType != AccountType.MICROSOFT.tag) return this
    // Existing plaintext rows are upgraded on save. Never send ciphertext as credentials.
    if (!accessToken.startsWith(PREFIX) && !refreshToken.startsWith(PREFIX)) return this
    return try {
        copy(
            accessToken = storage.decrypt(accessToken, "$uniqueUUID:access"),
            refreshToken = storage.decrypt(refreshToken, "$uniqueUUID:refresh")
        )
    } catch (_: Exception) {
        // A restored database may lack its device key. Keep the profile for re-login.
        copy(accessToken = "", refreshToken = "", expiresAt = 0L)
    }
}
