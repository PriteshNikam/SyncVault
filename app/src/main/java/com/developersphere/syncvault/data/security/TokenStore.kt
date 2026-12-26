package com.developersphere.syncvault.data.security

interface TokenStore {

    fun getToken(): String?

    fun saveToken(token: String)

    fun clear()
}
