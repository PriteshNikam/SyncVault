package com.developersphere.syncvault.di

import com.developersphere.syncvault.data.security.KeystoreCipher
import com.developersphere.syncvault.data.security.SecureTokenStore
import com.developersphere.syncvault.data.security.TextCipher
import com.developersphere.syncvault.data.security.TokenStore
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class SecurityModule {

    @Binds
    @Singleton
    abstract fun bindTextCipher(impl: KeystoreCipher): TextCipher

    @Binds
    @Singleton
    abstract fun bindTokenStore(impl: SecureTokenStore): TokenStore
}
