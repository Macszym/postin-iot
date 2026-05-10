package com.example.postin

import android.app.Application
import android.util.Log
import com.example.postin.core.app.di.appModule
import com.example.postin.core.data.auth.di.authDataModule
import com.example.postin.core.data.fcm.FcmTokenManager
import com.example.postin.core.data.mailbox.di.mailboxDataRepository
import com.example.postin.core.data.user.di.userDataRepository
import com.example.postin.core.domain.repository.AuthState
import com.example.postin.core.domain.repository.AuthStateProvider
import com.example.postin.core.firebase.di.firebaseModule
import com.example.postin.core.network.di.networkModule
import com.example.postin.core.notifications.NotificationChannels
import com.example.postin.features.auth.di.authModule
import com.example.postin.features.dashboard.di.dashboardModule
import com.example.postin.features.mailbox.di.mailboxModule
import com.example.postin.features.provisioning.di.provisioningModule
import com.example.postin.features.settings.di.settingsModule
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.koin.android.ext.android.inject
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin

class PostInApplication : Application() {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val authStateProvider: AuthStateProvider by inject()
    private val fcmTokenManager: FcmTokenManager by inject()

    override fun onCreate() {
        super.onCreate()

        NotificationChannels.createChannels(this)

        startKoin {
            androidLogger()
            androidContext(this@PostInApplication)
            modules(
                firebaseModule,
                provisioningModule,
                mailboxModule,
                dashboardModule,
                authModule,
                authDataModule,
                networkModule,
                appModule,
                userDataRepository,
                mailboxDataRepository,
                settingsModule,
            )
        }

        observeAuthAndRegisterFcmToken()
    }

    private fun observeAuthAndRegisterFcmToken() {
        applicationScope.launch {
            authStateProvider.authState
                .filter { it is AuthState.Authenticated }
                .first()

            try {
                val token = FirebaseMessaging.getInstance().token.await()
                fcmTokenManager.registerToken(token)
                Log.d("FCM", "Token registered: $token")
            } catch (e: Exception) {
                Log.e("FCM", "Failed to register token", e)
            }
        }
    }
}
