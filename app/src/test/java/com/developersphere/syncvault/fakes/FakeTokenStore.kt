package com.developersphere.syncvault.fakes

import com.developersphere.syncvault.data.security.TokenStore

class FakeTokenStore(private var token: String? = null) : TokenStore {

    override fun getToken(): String? = token

    override fun saveToken(token: String) {
        this.token = token
    }

    override fun clear() {
        token = null
    }
}
