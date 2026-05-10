package com.example.postin.features.dashboard.di

import com.example.postin.features.dashboard.ui.DashboardViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val dashboardModule = module {
    viewModelOf(::DashboardViewModel)
}