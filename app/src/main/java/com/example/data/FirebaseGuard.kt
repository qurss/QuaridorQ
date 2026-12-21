package com.example.data

import android.content.Context
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Safely guards Firebase access so builds exported without google-services.json
 * (or with placeholder values) launch cleanly in offline/guest mode without crashing.
 */
object FirebaseGuard {
    private const val TAG = "FirebaseGuard"
    const val UNAVAILABLE_MESSAGE =
        "Çevrimiçi özellikler bu derlemede aktif değil (Firebase yapılandırması eksik). Misafir modunda tüm yerel maçları, özel kuralları, bulmacaları ve turnuvayı oynayabilirsiniz."

    fun isFirebaseInitialized(context: Context? = null): Boolean {
        return try {
            if (context != null) {
                FirebaseApp.getApps(context.applicationContext).isNotEmpty()
            } else {
                FirebaseApp.getInstance()
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    fun safeAuth(context: Context? = null): FirebaseAuth? {
        return try {
            if (context != null && FirebaseApp.getApps(context.applicationContext).isEmpty()) {
                return null
            }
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
            if (FirebaseApp.getApps(appCtx).isEmpty()) {
                Log.w(TAG, "FirebaseApp başlatılamadı (google-services.json eksik olabilir).")
                return null
            }
            val dbIdRes = appCtx.resources.getIdentifier(
                "firestore_database_id",
                "string",
                appCtx.packageName
            )
            val dbId = if (dbIdRes != 0) appCtx.getString(dbIdRes).trim() else ""
            if (dbId.isNotEmpty()) {
                FirebaseFirestore.getInstance(dbId)
            } else {
                FirebaseFirestore.getInstance()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Firestore kullanılamıyor: ${e.message}")
            null
        }
    }
}
