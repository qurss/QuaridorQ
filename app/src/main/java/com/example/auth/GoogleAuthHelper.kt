package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.data.FirebaseGuard
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun resolveWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    if (resId == 0) return null
    return try {
        context.getString(resId).takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }
}

fun safeCreateCredentialManager(context: Context): CredentialManager? {
    return try {
        CredentialManager.create(context)
    } catch (e: Exception) {
        Log.w("Auth", "CredentialManager oluşturulamadı: ${e.message}")
        null
    }
}

fun attemptSilentGoogleSignIn(
    context: Context,
    credentialManager: CredentialManager?,
    scope: CoroutineScope,
    onSuccess: () -> Unit,
    onUnauthenticated: () -> Unit
) {
    val auth = FirebaseGuard.safeAuth(context) ?: run {
        onUnauthenticated()
        return
    }
    if (auth.currentUser != null) {
        onSuccess()
        return
    }
    if (credentialManager == null) {
        onUnauthenticated()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = resolveWebClientId(context) ?: run {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun launchGoogleSignIn(
    context: Context,
    credentialManager: CredentialManager?,
    scope: CoroutineScope,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
    onCancelled: () -> Unit
) {
    val auth = FirebaseGuard.safeAuth(context) ?: run {
        onError(FirebaseGuard.UNAVAILABLE_MESSAGE)
        return
    }
    if (credentialManager == null) {
        onError("Bu cihazda Google Giriş servisi kullanılamıyor. Misafir olarak oynayabilirsiniz.")
        return
    }
    val activity = context.findActivity() ?: run {
        onError("Giriş penceresi açılamadı (geçerli ekran bağlamı bulunamadı).")
        return
    }
    val clientId = resolveWebClientId(context) ?: run {
        onError("Google ile Giriş yapılandırması bu derlemede eksik. Misafir olarak oynamaya devam edebilirsiniz.")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onSuccess()
            } else {
                onError("Beklenmeyen kimlik doğrulama yanıtı alındı.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            val raw = e.message.orEmpty()
            val friendly = when {
                raw.contains("NoCredential", ignoreCase = true) ||
                    e.javaClass.simpleName.contains("NoCredential") ->
                    "Bu cihazda kayıtlı Google hesabı bulunamadı. Telefon ayarlarından bir Google hesabı ekleyin."
                raw.contains("10:", ignoreCase = true) ||
                    raw.contains("DEVELOPER_ERROR", ignoreCase = true) ||
                    raw.contains("SHA-1", ignoreCase = true) ->
                    "Bu APK'nın imza anahtarı (SHA-1) Firebase'e kayıtlı değil. Debug keystore SHA-1 anahtarını Firebase Console'a ekleyin."
                raw.contains("network", ignoreCase = true) ||
                    raw.contains("Unable to resolve", ignoreCase = true) ->
                    "İnternet bağlantısı yok. Bağlantınızı kontrol edip tekrar deneyin."
                raw.isNotBlank() -> raw
                else -> "Google ile giriş yapılamadı."
            }
            onError(friendly)
        }
    }
}

fun signOutGoogle(
    credentialManager: CredentialManager?,
    scope: CoroutineScope,
    onBeforeSignOut: suspend () -> Unit = {},
    onComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                onBeforeSignOut()
            } catch (e: Exception) {
                Log.w("Auth", "Cleanup before sign-out failed: ${e.message}")
            }
            try {
                credentialManager?.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                FirebaseGuard.safeAuth()?.signOut()
                onComplete()
            }
        }
    }
}
