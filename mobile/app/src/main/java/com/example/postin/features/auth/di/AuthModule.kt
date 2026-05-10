package com.example.postin.features.auth.di

import com.example.postin.features.auth.domain.usecase.LoginUseCase
import com.example.postin.features.auth.domain.usecase.RegisterUseCase
import com.example.postin.features.auth.domain.usecase.ValidateConfirmPasswordUseCase
import com.example.postin.features.auth.domain.usecase.ValidateEmailUseCase
import com.example.postin.features.auth.domain.usecase.ValidatePasswordUseCase
import com.example.postin.features.auth.ui.login.LoginViewModel
import com.example.postin.features.auth.ui.register.RegisterViewModel
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val authModule = module {
    viewModelOf(::RegisterViewModel)
    viewModelOf(::LoginViewModel)

    singleOf(::ValidateEmailUseCase)
    singleOf(::ValidatePasswordUseCase)
    singleOf(::ValidateConfirmPasswordUseCase)
    singleOf(::LoginUseCase)
    singleOf(::RegisterUseCase)
}