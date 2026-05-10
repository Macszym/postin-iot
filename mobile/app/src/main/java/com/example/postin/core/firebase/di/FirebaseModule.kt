package com.example.postin.core.firebase.di

import com.example.postin.core.data.fcm.FcmTokenManager
import com.example.postin.core.domain.repository.AuthStateProvider
import com.example.postin.core.firebase.auth.FirebaseAuthStateProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.dsl.module

val firebaseModule = module {
    single { FirebaseAuth.getInstance() }
    single { FirebaseFirestore.getInstance() }
    single { CoroutineScope(SupervisorJob() + Dispatchers.Main) }
    single<AuthStateProvider> { FirebaseAuthStateProvider(get(), get()) }
    single { FcmTokenManager(get(), get()) }
}
