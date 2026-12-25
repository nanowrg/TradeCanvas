package com.example.data.cloud

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.BuildConfig
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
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

data class CloudUser(
    val uid: String,
    val email: String,
    val displayName: String,
    val photoUrl: String = ""
)

sealed interface CloudAuthResult {
    data class Success(val user: CloudUser) : CloudAuthResult
    data object Cancelled : CloudAuthResult
    data object NoCredentials : CloudAuthResult
    data class Failure(val message: String) : CloudAuthResult
}

fun Context?.findActivity(): Activity? {
    var current = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

class CloudAuthManager(private val appContext: Context) {

    private fun isFirebaseReady(): Boolean = runCatching {
        if (FirebaseApp.getApps(appContext).isNotEmpty()) true
        else FirebaseApp.initializeApp(appContext) != null
    }.getOrDefault(false)

    fun currentUserOrNull(): CloudUser? {
        if (!isFirebaseReady()) return null
        return runCatching { Firebase.auth.currentUser?.toCloudUser() }.getOrNull()
    }

    fun observeAuthState(): Flow<CloudUser?> = callbackFlow {
        if (!isFirebaseReady()) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val auth = Firebase.auth
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser?.toCloudUser())
        }
        auth.addAuthStateListener(listener)
        trySend(auth.currentUser?.toCloudUser())
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    suspend fun trySilentGoogleSignIn(context: Context): CloudAuthResult {
        if (!isFirebaseReady()) return CloudAuthResult.NoCredentials
        currentUserOrNull()?.let { return CloudAuthResult.Success(it) }
        val activity = context.findActivity() ?: return CloudAuthResult.NoCredentials
        val webClientId = runCatching { appContext.getString(R.string.default_web_client_id) }.getOrNull()
            ?.takeIf { it.isNotBlank() } ?: return CloudAuthResult.NoCredentials

        return try {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val credentialManager = CredentialManager.create(activity)
            val result = credentialManager.getCredential(activity, request)
            val googleCred = GoogleIdTokenCredential.createFrom(result.credential.data)
            val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
            val authResult = Firebase.auth.signInWithCredential(firebaseCred).await()
            val user = authResult.user?.toCloudUser()
                ?: return CloudAuthResult.NoCredentials
            CloudAuthResult.Success(user)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: GetCredentialCancellationException) {
            CloudAuthResult.Cancelled
        } catch (_: NoCredentialException) {
            CloudAuthResult.NoCredentials
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "Silent Google sign-in skipped", e)
            } else {
                Log.w(TAG, "Silent Google sign-in skipped [${e.javaClass.simpleName}]")
            }
            CloudAuthResult.NoCredentials
        }
    }

    suspend fun signInWithGoogle(context: Context): CloudAuthResult {
        if (!isFirebaseReady()) {
            return CloudAuthResult.Failure("Firebase not initialized on this device")
        }
        val activity = context.findActivity()
            ?: return CloudAuthResult.Failure("No active Activity found for Google Sign-In")
        val webClientId = runCatching { appContext.getString(R.string.default_web_client_id) }.getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: return CloudAuthResult.Failure("Missing default_web_client_id configuration")

        return try {
            val signInOption = GetSignInWithGoogleOption.Builder(webClientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInOption)
                .build()
            val credentialManager = CredentialManager.create(activity)
            val result = credentialManager.getCredential(activity, request)
            val googleCred = GoogleIdTokenCredential.createFrom(result.credential.data)
            val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
            val authResult = Firebase.auth.signInWithCredential(firebaseCred).await()
            val user = authResult.user?.toCloudUser()
                ?: return CloudAuthResult.Failure("Authentication returned empty user")
            CloudAuthResult.Success(user)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: GetCredentialCancellationException) {
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "Google sign-in cancelled by user", e)
            } else {
                Log.w(TAG, "Google sign-in cancelled by user")
            }
            CloudAuthResult.Cancelled
        } catch (e: NoCredentialException) {
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "No Google credentials available", e)
            } else {
                Log.w(TAG, "No Google credentials available")
            }
            CloudAuthResult.NoCredentials
        } catch (e: GetCredentialException) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Credential Manager error during Google sign-in", e)
            } else {
                Log.e(TAG, "Credential Manager error during Google sign-in [${e.type}]")
            }
            CloudAuthResult.Failure(e.localizedMessage ?: "Google Sign-In failed")
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Unexpected error during Google sign-in", e)
            } else {
                Log.e(TAG, "Unexpected error during Google sign-in [${e.javaClass.simpleName}]")
            }
            CloudAuthResult.Failure(e.localizedMessage ?: "Google Sign-In failed")
        }
    }

    suspend fun signOut(context: Context = appContext) {
        withContext(NonCancellable) {
            if (isFirebaseReady()) {
                runCatching { Firebase.auth.signOut() }
            }
            runCatching {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            }
        }
    }

    private fun FirebaseUser.toCloudUser(): CloudUser = CloudUser(
        uid = uid,
        email = email.orEmpty(),
        displayName = displayName.orEmpty().ifBlank { email.orEmpty().substringBefore('@') },
        photoUrl = photoUrl?.toString().orEmpty()
    )

    companion object {
        private const val TAG = "CloudAuthManager"
    }
}
