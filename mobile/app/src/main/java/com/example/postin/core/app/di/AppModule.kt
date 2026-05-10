package com.example.postin.core.app.di

import com.example.postin.core.app.RootViewModel
import com.example.postin.core.app.state.AppStateHolder
import com.example.postin.core.app.state.AppStateHolderImpl
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val appModule = module {
    viewModelOf(::RootViewModel)
    single<AppStateHolder> {
        AppStateHolderImpl()
    }
}