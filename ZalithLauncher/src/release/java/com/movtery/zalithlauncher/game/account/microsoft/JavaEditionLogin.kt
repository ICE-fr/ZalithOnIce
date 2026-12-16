package com.movtery.zalithlauncher.game.account.microsoft

import com.movtery.zalithlauncher.game.account.Account
import com.movtery.zalithlauncher.game.account.AccountLoginException
import com.movtery.zalithlauncher.game.account.LoginError
import com.movtery.zalithlauncher.game.account.LoginStage

// A debug credential must never be submitted to the release provider.
internal suspend fun javaEditionLogin(
    stored: String?,
    showCode: (String, String) -> Unit,
    update: (AsyncStatus) -> Unit
): Account = throw AccountLoginException(LoginError.CredentialsExpired(LoginStage.MICROSOFT_TOKEN))
