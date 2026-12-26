package com.developersphere.syncvault.fakes

import com.developersphere.syncvault.data.security.TextCipher
import java.security.GeneralSecurityException

class FakeTextCipher : TextCipher {

    var failDecryptFor: Set<String> = emptySet()

    override fun encrypt(plainText: String): String = PREFIX + plainText.reversed()

    override fun decrypt(cipherText: String): String {
        if (!cipherText.startsWith(PREFIX) || cipherText in failDecryptFor) {
            throw GeneralSecurityException("bad cipher text")
        }
        return cipherText.removePrefix(PREFIX).reversed()
    }

    companion object {
        const val PREFIX = "enc:"
    }
}
