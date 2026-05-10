package com.example.postin.core.data.user.di

import com.example.postin.core.data.user.repository.UserRepositoryImpl
import com.example.postin.core.domain.repository.UserRepository
import org.koin.dsl.module

val userDataRepository = module {
    single<UserRepository> {
        UserRepositoryImpl()
    }
}