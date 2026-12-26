package com.developersphere.syncvault.data.security

interface TextCipher {

    fun encrypt(plainText: String): String

    fun decrypt(cipherText: String): String
}
