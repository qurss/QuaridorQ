package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings

sealed class FirebaseConnectionStatus(
    val titleTr: String,
    val detailTr: String,
    val isHealthy: Boolean
) {
    data object Checking : FirebaseConnectionStatus(
        titleTr = "Kontrol ediliyor…",
        detailTr = "Firebase ve ağ bağlantısı test ediliyor.",
        isHealthy = false
    )

    data class Connected(val latencyMs: Long, val userLabel: String) : FirebaseConnectionStatus(
        titleTr = "Bağlı ($latencyMs ms)",
        detailTr = "Bulut sunucusu ve hesap ($userLabel) sorunsuz çalışıyor.",
        isHealthy = true
    )

    data object ReadySignedOut : FirebaseConnectionStatus(
        titleTr = "Hazır (Giriş bekleniyor)",
        detailTr = "Firebase bağlantısı aktif. Çevrimiçi maç, ELO ve arkadaş sistemi için Google ile giriş yapın.",
        isHealthy = true
    )

    data object MissingConfig : FirebaseConnectionStatus(
        titleTr = "Yapılandırma eksik",
        detailTr = "Bu APK derlemesinde google-services.json eksik veya yer tutucu. GitHub Secrets içine GOOGLE_SERVICES_JSON ekleyerek yeniden derleyin. Misafir modunda tüm yerel özellikler açıktır.",
        isHealthy = false
    )

    data object Offline : FirebaseConnectionStatus(
        titleTr = "İnternet bağlantısı yok",
        detailTr = "Cihaz çevrimdışı görünüyor. Bağlantı geldiğinde bulut senkronizasyonu otomatik devam eder.",
        isHealthy = false
    )

    data class Error(val reasonTr: String) : FirebaseConnectionStatus(
        titleTr = "Bağlantı sorunu",
        detailTr = reasonTr,
        isHealthy = false
    )
}

/**
 * Safely guards Firebase access, validates real project config vs placeholders,
 * enables bounded offline caching, and exposes live Turkish diagnostics.
 */
object FirebaseGuard {
    private const val TAG = "FirebaseGuard"
    private const val CACHE_SIZE_BYTES = 20L * 1024L * 1024L
    const val UNAVAILABLE_MESSAGE =
        "Çevrimiçi özellikler bu derlemede aktif değil (Firebase yapılandırması eksik). Misafir modunda tüm yerel maçları, özel kuralları, bulmacaları ve turnuvayı oynayabilirsiniz."

    private val PLACEHOLDER_IDS = setOf(
        "remixed-project-id",
        "placeholder",
        "your-project-id",
        "example-project"
    )

    @Volatile
    private var cacheConfiguredForInstance: Boolean = false

    fun isNetworkAvailable(context: Context): Boolean {
        return try {
            val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val active = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(active) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } catch (_: Exception) {
            // If capability check fails, assume true so real network call can decide
            true
        }
    }

    fun hasValidConfig(context: Context): Boolean {
        return try {
            val app = FirebaseApp.getApps(context.applicationContext).firstOrNull() ?: return false
            val opts = app.options
            val pid = opts.projectId?.trim().orEmpty()
            val appId = opts.applicationId.trim()
            val apiKey = opts.apiKey.trim()
            if (pid.isEmpty() || appId.isEmpty() || apiKey.isEmpty()) return false
            if (pid.lowercase() in PLACEHOLDER_IDS) return false
            if (apiKey.contains("YOUR_API_KEY", ignoreCase = true) || apiKey.contains("REPLACE_ME", ignoreCase = true)) {
                return false
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun hasGoogleSignInClientId(context: Context): Boolean {
        val appCtx = context.applicationContext
        val resId = appCtx.resources.getIdentifier("default_web_client_id", "string", appCtx.packageName)
        if (resId == 0) return false
        return try {
            appCtx.getString(resId).isNotBlank()
        } catch (_: Exception) {
            false
        }
    }

    fun isFirebaseInitialized(context: Context? = null): Boolean {
        return try {
            if (context != null) {
                hasValidConfig(context)
            } else {
                val app = FirebaseApp.getInstance()
                val pid = app.options.projectId?.trim().orEmpty()
                pid.isNotEmpty() && pid.lowercase() !in PLACEHOLDER_IDS && app.options.apiKey.isNotBlank()
            }
        } catch (_: Exception) {
            false
        }
    }

    fun diagnose(context: Context): FirebaseConnectionStatus {
        val appCtx = context.applicationContext
        if (!hasValidConfig(appCtx)) {
            return FirebaseConnectionStatus.MissingConfig
        }
        if (!isNetworkAvailable(appCtx)) {
            return FirebaseConnectionStatus.Offline
        }
        val auth = safeAuth(appCtx)
        if (auth == null) {
            return FirebaseConnectionStatus.Error("Firebase kimlik doğrulama servisi başlatılamadı.")
        }
        val user = auth.currentUser
        return if (user == null) {
            if (!hasGoogleSignInClientId(appCtx)) {
                FirebaseConnectionStatus.Error(
                    "Google ile Giriş istemci kimliği (default_web_client_id) eksik. google-services.json dosyasını kontrol edin."
                )
            } else {
                FirebaseConnectionStatus.ReadySignedOut
            }
        } else {
            FirebaseConnectionStatus.Connected(0L, user.displayName ?: user.email ?: "Oyuncu")
        }
    }

    fun safeAuth(context: Context? = null): FirebaseAuth? {
        return try {
            if (!isFirebaseInitialized(context)) {
                return null
            }
            Firebase.auth
        } catch (e: Exception) {
            Log.w(TAG, "FirebaseAuth kullanılamıyor: ${e.message}")
            null
        }
    }

    fun safeFirestore(context: Context): FirebaseFirestore? {
        val appCtx = context.applicationContext
        return try {
            if (!hasValidConfig(appCtx)) {
                Log.w(TAG, "FirebaseApp yapılandırması eksik veya yer tutucu.")
                return null
            }
            val dbIdRes = appCtx.resources.getIdentifier(
                "firestore_database_id",
                "string",
                appCtx.packageName
            )
            val dbId = if (dbIdRes != 0) appCtx.getString(dbIdRes).trim() else ""
            val instance = if (dbId.isNotEmpty()) {
                FirebaseFirestore.getInstance(dbId)
            } else {
                FirebaseFirestore.getInstance()
            }
            if (!cacheConfiguredForInstance) {
                try {
                    val settings = FirebaseFirestoreSettings.Builder()
                        .setLocalCacheSettings(
                            PersistentCacheSettings.newBuilder()
                                .setSizeBytes(CACHE_SIZE_BYTES)
                                .build()
                        )
                        .build()
                    instance.firestoreSettings = settings
                    cacheConfiguredForInstance = true
                } catch (cfgErr: Exception) {
                    // Safe to ignore if settings were already applied before first call
                    cacheConfiguredForInstance = true
                    Log.d(TAG, "Firestore cache ayarı zaten aktif: ${cfgErr.message}")
                }
            }
            instance
        } catch (e: Exception) {
            Log.w(TAG, "Firestore kullanılamıyor: ${e.message}")
            null
        }
    }
}
