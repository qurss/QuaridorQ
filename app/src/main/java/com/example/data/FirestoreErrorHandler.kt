package com.example.data

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = try {
        FirebaseAuth.getInstance()
    } catch (_: Exception) {
        null
    }
    val currentUser = auth?.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

fun formatTurkishFirestoreError(error: Throwable?): String {
    val msg = error?.message ?: ""
    return when {
        msg.contains("Quota exceeded", ignoreCase = true) ->
            "Günlük ücretsiz veritabanı kotasına ulaşıldı. Kota yarın yenilenecektir."
        msg.contains("PERMISSION_DENIED", ignoreCase = true) ->
            "Bu işlem için yetkiniz bulunmuyor. Lütfen Google hesabınızla tekrar giriş yapın."
        msg.contains("UNAVAILABLE", ignoreCase = true) ->
            "Sunucuya şu an ulaşılamıyor. İnternet bağlantınızı kontrol edin."
        msg.contains("ALREADY_EXISTS", ignoreCase = true) ->
            "Bu kayıt zaten mevcut."
        msg.isNotBlank() -> msg
        else -> "Beklenmeyen bir bağlantı hatası oluştu."
    }
}
