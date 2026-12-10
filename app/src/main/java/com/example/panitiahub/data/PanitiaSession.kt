package com.example.panitiahub.data

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import java.io.IOException

data class PanitiaAccount(val id: String, val role: String, val name: String)

private fun JsonObject?.text(key: String) =
    (this?.get(key) as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }

fun UserInfo.toPanitiaAccount() = PanitiaAccount(
    id = id,
    role = appMetadata.text("panitiahub_role").orEmpty().ifEmpty { "ketua" },
    name = userMetadata.text("full_name") ?: userMetadata.text("name") ?: if (email == "panitia@example.com") "Panitia" else (email ?: id)
)

suspend fun signInPanitia(address: String, secret: String) {
    supabase.auth.signInWith(Email) {
        email = address.trim()
        password = secret
    }
    check(supabase.auth.currentUserOrNull() != null) { "Sesi masuk belum tersedia. Silakan coba lagi." }
}

suspend fun registerPanitia(name: String, address: String, division: String, secret: String) {
    supabase.auth.signUpWith(Email) {
        email = address.trim()
        password = secret
        data = buildJsonObject {
            put("full_name", name.trim())
            put("division", division.trim())
        }
    }
}

// RestException.message includes request headers. Only display safe, relevant fields.
fun featureError(error: Throwable): String = when {
    error is AuthRestException && error.error == "invalid_credentials" -> "Email atau kata sandi salah."
    error is AuthRestException && error.error == "email_not_confirmed" -> "Konfirmasi email Anda sebelum masuk."
    error is AuthRestException -> error.errorDescription
    error is PostgrestRestException && error.code == "42501" ->
        "Supabase menolak akses ke data ini."
    error is RestException && error.statusCode == 401 ->
        "Supabase menolak kredensial permintaan. Coba buka ulang aplikasi."
    error is RestException && error.statusCode == 403 ->
        "Akses ditolak oleh Supabase untuk tindakan ini."
    error is RestException -> "Supabase menolak permintaan (HTTP ${error.statusCode}). ${error.error}"
    error is IOException -> "Gagal terhubung ke Supabase. Periksa koneksi dan coba lagi."
    error is IllegalArgumentException || error is IllegalStateException ->
        error.message?.lineSequence()?.firstOrNull() ?: "Data tidak valid."
    else -> "Permintaan gagal diproses. Periksa koneksi dan coba lagi."
}
