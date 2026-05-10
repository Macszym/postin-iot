package com.example.postin.core.data.auth.di

import com.example.postin.core.data.auth.repository.FirebaseAuthRepository
import com.example.postin.core.domain.repository.AuthRepository
import org.koin.dsl.module

val authDataModule = module {
    single<AuthRepository> {
        FirebaseAuthRepository(get())
    }
}
