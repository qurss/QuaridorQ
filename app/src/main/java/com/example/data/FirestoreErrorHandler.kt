package com.example.data

import android.util.Log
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

    val auth = FirebaseGuard.safeAuth()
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
        msg.contains("Firebase yapılandırması eksik", ignoreCase = true) ||
            msg.contains("Default FirebaseApp is not initialized", ignoreCase = true) ->
            FirebaseGuard.UNAVAILABLE_MESSAGE
        msg.contains("Quota exceeded", ignoreCase = true) ||
            msg.contains("RESOURCE_EXHAUSTED", ignoreCase = true) ->
            "Günlük ücretsiz veritabanı kotasına ulaşıldı. Kota yarın yenilenecektir."
        msg.contains("PERMISSION_DENIED", ignoreCase = true) ->
            "Bu işlem için yetkiniz bulunmuyor. Lütfen Google hesabınızla tekrar giriş yapın."
        msg.contains("UNAUTHENTICATED", ignoreCase = true) ->
            "Oturumunuz sona ermiş olabilir. Lütfen tekrar Google ile giriş yapın."
        msg.contains("DEADLINE_EXCEEDED", ignoreCase = true) ||
            msg.contains("Timed out", ignoreCase = true) ->
            "Sunucu yanıt vermedi (zaman aşımı). İnternet bağlantınızı kontrol edip tekrar deneyin."
        msg.contains("UNAVAILABLE", ignoreCase = true) ||
            msg.contains("Unable to resolve host", ignoreCase = true) ||
            msg.contains("NetworkError", ignoreCase = true) ->
            "Sunucuya şu an ulaşılamıyor. İnternet bağlantınızı kontrol edin."
        msg.contains("NOT_FOUND", ignoreCase = true) ->
            "Aranan kayıt veya oda bulunamadı."
        msg.contains("ALREADY_EXISTS", ignoreCase = true) ->
            "Bu kayıt zaten mevcut."
        msg.contains("FAILED_PRECONDITION", ignoreCase = true) ->
            "Sunucu ön koşulu sağlanamadı. Lütfen daha sonra tekrar deneyin."
        msg.contains("CANCELLED", ignoreCase = true) ->
            "Bağlantı işlemi iptal edildi."
        msg.isNotBlank() -> msg
        else -> "Beklenmeyen bir bağlantı hatası oluştu."
    }
}
