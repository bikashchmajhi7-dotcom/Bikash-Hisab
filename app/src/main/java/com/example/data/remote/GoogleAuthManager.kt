package com.example.data.remote

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class GoogleAuthManager {

    private val auth: FirebaseAuth
        get() = Firebase.auth

    fun observeAuthState(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        trySend(auth.currentUser)
        awaitClose {
            auth.removeAuthStateListener(listener)
        }
    }

    fun currentUser(): FirebaseUser? = auth.currentUser

    suspend fun signInWithGoogle(activityContext: Context): Result<FirebaseUser> {
        return try {
            val serverClientId = activityContext.getString(R.string.default_web_client_id)
            if (serverClientId.isBlank()) {
                return Result.failure(IllegalStateException("Google Sign-In client ID is missing"))
            }

            val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(serverClientId)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInWithGoogleOption)
                .build()

            val credentialManager = CredentialManager.create(activityContext)
            val result = credentialManager.getCredential(
                context = activityContext,
                request = request
            )

            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCredential = GoogleAuthProvider.getCredential(
                    googleIdTokenCredential.idToken,
                    null
                )
                val authResult = auth.signInWithCredential(firebaseCredential).await()
                val user = authResult.user
                if (user != null) {
                    Result.success(user)
                } else {
                    Result.failure(IllegalStateException("Firebase sign-in returned no user"))
                }
            } else {
                Result.failure(IllegalStateException("Unexpected credential type received"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            Log.i("GoogleAuthManager", "Google Sign-In cancelled by user", e)
            Result.failure(IllegalStateException("Sign-in cancelled"))
        } catch (e: NoCredentialException) {
            Log.w("GoogleAuthManager", "No Google credentials available on device", e)
            Result.failure(IllegalStateException("No Google account found on device. Please add a Gmail account in Android Settings."))
        } catch (e: GoogleIdTokenParsingException) {
            Log.e("GoogleAuthManager", "Invalid Google ID token response", e)
            Result.failure(IllegalStateException("Failed to verify Google ID token"))
        } catch (e: GetCredentialException) {
            Log.e("GoogleAuthManager", "Credential Manager error: ${e.message}", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Google Sign-In failed"))
        } catch (e: Exception) {
            Log.e("GoogleAuthManager", "Unexpected sign-in failure: ${e.message}", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Sign-in failed"))
        }
    }

    suspend fun signOut(context: Context) {
        withContext(NonCancellable) {
            try {
                CredentialManager.create(context).clearCredentialState(
                    ClearCredentialStateRequest()
                )
            } catch (e: Exception) {
                Log.w("GoogleAuthManager", "Credential clear failed: ${e.message}")
            }
            try {
                auth.signOut()
            } catch (e: Exception) {
                Log.e("GoogleAuthManager", "Firebase signOut error: ${e.message}")
            }
        }
    }
}
