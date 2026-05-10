package com.example.postin.core.data.fcm

import com.example.postin.core.domain.repository.AuthStateProvider
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

class FcmTokenManager(
    private val firestore: FirebaseFirestore,
    private val authStateProvider: AuthStateProvider,
) {
    companion object {
        private const val COLLECTION_USERS = "users"
        private const val FIELD_TOKENS = "tokens"
    }

    suspend fun registerToken(token: String) {
        val userId = authStateProvider.currentUserId ?: return
        firestore.collection(COLLECTION_USERS)
            .document(userId)
            .set(
                mapOf(FIELD_TOKENS to FieldValue.arrayUnion(token)),
                SetOptions.merge()
            )
            .await()
    }

    suspend fun unregisterToken(token: String) {
        val userId = authStateProvider.currentUserId ?: return
        firestore.collection(COLLECTION_USERS)
            .document(userId)
            .update(FIELD_TOKENS, FieldValue.arrayRemove(token))
            .await()
    }
}
