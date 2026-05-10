package com.example.postin.features.provisioning.di

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import com.example.postin.features.provisioning.data.repository.ProvisioningRepositoryImpl
import com.example.postin.features.provisioning.data.repository.ProvisioningSessionRepositoryImpl
import com.example.postin.features.provisioning.domain.repository.ProvisioningRepository
import com.example.postin.features.provisioning.domain.repository.ProvisioningSessionRepository
import com.example.postin.features.provisioning.ui.proof.ProofViewModel
import com.example.postin.features.provisioning.ui.scan.ScanViewModel
import com.example.postin.features.provisioning.ui.shared.ProvisioningFlowViewModel
import com.example.postin.features.provisioning.ui.success.SuccessViewModel
import com.example.postin.features.provisioning.ui.wifi.WifiViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val provisioningModule = module {
    // ViewModels
    viewModelOf(::ProvisioningFlowViewModel)
    viewModelOf(::ScanViewModel)
    viewModelOf(::ProofViewModel)
    viewModelOf(::WifiViewModel)
    viewModelOf(::SuccessViewModel)

    // Bluetooth
    single<BluetoothManager> {
        androidContext().getSystemService(BluetoothManager::class.java)
    }
    single<BluetoothAdapter> {
        get<BluetoothManager>().adapter
    }

    // Repositories
    single<ProvisioningRepository> {
        ProvisioningRepositoryImpl(get(), get())
    }
    single<ProvisioningSessionRepository> {
        ProvisioningSessionRepositoryImpl()
    }
}
