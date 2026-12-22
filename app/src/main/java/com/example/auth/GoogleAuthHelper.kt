package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.data.FirebaseGuard
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest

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

@Suppress("DEPRECATION")
fun getAppSignatureSha1(context: Context): String? {
    return try {
        val pm = context.packageManager
        val sigBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            val signingInfo = info.signingInfo ?: return null
            val sig = if (signingInfo.hasMultipleSigners()) {
                signingInfo.apkContentsSigners.firstOrNull()
            } else {
                signingInfo.signingCertificateHistory.firstOrNull()
            }
            sig?.toByteArray()
        } else {
            val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
            info.signatures?.firstOrNull()?.toByteArray()
        } ?: return null
        val digest = MessageDigest.getInstance("SHA-1").digest(sigBytes)
        digest.joinToString(":") { b -> "%02X".format(b) }
    } catch (_: Exception) {
        null
    }
}

private fun buildDetailedAuthError(context: Context, e: Exception): String {
    val credType = (e as? GetCredentialException)?.type.orEmpty()
    val credMsg = (e as? GetCredentialException)?.errorMessage?.toString().orEmpty()
    val authCode = (e as? FirebaseAuthException)?.errorCode.orEmpty()
    val combined = listOf(e.javaClass.simpleName, credType, credMsg, e.message.orEmpty(), e.cause?.message.orEmpty(), authCode)
        .filter { it.isNotBlank() }
        .joinToString(" | ")
    val sha1 = getAppSignatureSha1(context)
    val sha1Hint = if (!sha1.isNullOrBlank()) "\n(APK SHA-1: $sha1)" else ""

    return when {
        e is NoCredentialException || combined.contains("NoCredential", ignoreCase = true) ||
            combined.contains("no credential", ignoreCase = true) ->
            "Bu cihazda kullanılabilir Google hesabı bulunamadı. Telefon ayarlarından bir Google hesabı ekleyip Google Play Hizmetleri'nin güncel olduğundan emin olun."
        combined.contains("28444", ignoreCase = true) ||
            combined.contains("Developer console is not set up", ignoreCase = true) ||
            combined.contains("DEVELOPER_ERROR", ignoreCase = true) ||
            combined.contains("10:", ignoreCase = true) ||
            combined.contains("SHA-1", ignoreCase = true) ||
            combined.contains("reauth", ignoreCase = true) ->
            "Bu APK'nın imza anahtarı (SHA-1) Firebase projesine kayıtlı değil.$sha1Hint"
        combined.contains("ERROR_OPERATION_NOT_ALLOWED", ignoreCase = true) ->
            "Firebase Authentication panelinde Google giriş sağlayıcısı etkinleştirilmemiş."
        combined.contains("ERROR_INVALID_CREDENTIAL", ignoreCase = true) ||
            combined.contains("ERROR_USER_DISABLED", ignoreCase = true) ->
            "Google kimlik doğrulama belirteci geçersiz veya hesap devre dışı."
        combined.contains("network", ignoreCase = true) ||
            combined.contains("ERROR_NETWORK", ignoreCase = true) ||
            combined.contains("Unable to resolve", ignoreCase = true) ||
            combined.contains("timeout", ignoreCase = true) ->
            "İnternet bağlantısı kurulamadı. Bağlantınızı kontrol edip tekrar deneyin."
        e is GetCredentialUnsupportedException ||
            combined.contains("Unsupported", ignoreCase = true) ||
            combined.contains("ProviderConfiguration", ignoreCase = true) ||
            combined.contains("API_NOT_CONNECTED", ignoreCase = true) ->
            "Bu cihazda Google Play Hizmetleri / Kimlik Yöneticisi güncel değil veya desteklenmiyor. Google Play Hizmetleri'ni güncelleyip tekrar deneyin."
        credMsg.isNotBlank() -> "Google ile giriş başarısız: $credMsg"
        !e.message.isNullOrBlank() -> "Google ile giriş başarısız: ${e.message}"
        else -> "Google ile giriş yapılamadı (${e.javaClass.simpleName})."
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
    val activeCredManager = credentialManager ?: safeCreateCredentialManager(context) ?: run {
        onError("Bu cihazda Google Giriş servisi kullanılamıyor. Google Play Hizmetleri'nin kurulu olduğundan emin olun.")
        return
    }
    val activity = context.findActivity() ?: run {
        onError("Giriş penceresi açılamadı (geçerli ekran bağlamı bulunamadı).")
        return
    }
    val clientId = resolveWebClientId(context) ?: run {
        onError("Google ile Giriş yapılandırması bu APK derlemesinde eksik (default_web_client_id yok). Misafir olarak oynamaya devam edebilirsiniz.")
        return
    }

    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val primaryRequest = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        suspend fun finishWithCredential(cred: androidx.credentials.Credential): Boolean {
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onSuccess()
                return true
            }
            return false
        }

        try {
            val cred = activeCredManager.getCredential(activity, primaryRequest).credential
            if (!finishWithCredential(cred)) {
                onError("Beklenmeyen kimlik doğrulama yanıtı alındı.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (primaryErr: Exception) {
            val shouldFallback = primaryErr is NoCredentialException ||
                primaryErr is GetCredentialUnsupportedException ||
                (primaryErr is GetCredentialException &&
                    primaryErr.errorMessage?.toString()?.contains("no credential", ignoreCase = true) == true)

            if (shouldFallback) {
                Log.w("Auth", "Primary GetSignInWithGoogleOption failed (${primaryErr.javaClass.simpleName}), trying GetGoogleIdOption fallback")
                try {
                    val fallbackOption = GetGoogleIdOption.Builder()
                        .setFilterByAuthorizedAccounts(false)
                        .setServerClientId(clientId)
                        .setAutoSelectEnabled(false)
                        .build()
                    val fallbackRequest = GetCredentialRequest.Builder()
                        .addCredentialOption(fallbackOption)
                        .build()
                    val fallbackCred = activeCredManager.getCredential(activity, fallbackRequest).credential
                    if (!finishWithCredential(fallbackCred)) {
                        onError("Beklenmeyen kimlik doğrulama yanıtı alındı.")
                    }
                } catch (c: GetCredentialCancellationException) {
                    Log.w("Auth", "Fallback Google Sign-In cancelled: ${c.message}", c)
                    onCancelled()
                } catch (c: CancellationException) {
                    throw c
                } catch (fallbackErr: Exception) {
                    Log.e("Auth", "Fallback Google Sign-In failed", fallbackErr)
                    onError(buildDetailedAuthError(context, fallbackErr))
                }
            } else {
                Log.e("Auth", "Google Sign-In failed", primaryErr)
                onError(buildDetailedAuthError(context, primaryErr))
            }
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
