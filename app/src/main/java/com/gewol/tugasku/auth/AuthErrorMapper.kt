package com.gewol.tugasku.auth

import androidx.annotation.StringRes
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.firebase.auth.FirebaseAuthException
import com.gewol.tugasku.R

/** Hasil pemetaan error reset password. SENGaja punya SENT untuk kasus anti-enumeration. */
enum class ResetFailureKind {
    SENT,
    INVALID_EMAIL,
    TOO_MANY_REQUESTS,
    NETWORK,
    GENERIC
}

/** Pesan auth yang sudah bebas dari Context, sehingga bisa diuji tanpa Android. */
sealed interface AuthMessage {
    data class Res(@StringRes val id: Int) : AuthMessage
    data class Text(val value: String) : AuthMessage
}

/**
 * Pemetaan error autentikasi murni. Tidak mencatat email, token, atau isi pesan
 * sensitif ke log; hanya memilih resource pesan yang ramah untuk pengguna.
 */
object AuthErrorMapper {

    fun normalizeCode(code: String?): String =
        code.orEmpty().lowercase().replace('-', '_').replace('/', '_')

    fun normalizeCode(error: Throwable): String =
        normalizeCode((error as? FirebaseAuthException)?.errorCode)

    fun firebaseErrorRes(error: Throwable): Int = firebaseErrorResForCode(normalizeCode(error))

    /** Versi murni untuk pengujian; tidak butuh instance exception Firebase. */
    @StringRes
    fun firebaseErrorResForCode(code: String): Int {
        val value = normalizeCode(code)
        return when {
            "invalid_api_key" in value -> R.string.auth_error_invalid_api_key
            "app_not_authorized" in value -> R.string.auth_error_app_not_authorized
            "invalid_email" in value -> R.string.auth_error_email
            "weak_password" in value -> R.string.auth_error_weak_password
            "email_already_in_use" in value -> R.string.auth_error_email_in_use
            "account_exists_with_different_credential" in value -> R.string.auth_link_required
            "wrong_password" in value || "invalid_credential" in value ->
                R.string.auth_error_wrong_password
            "user_not_found" in value -> R.string.auth_error_user_not_found
            "too_many_requests" in value -> R.string.auth_error_too_many_requests
            "network" in value -> R.string.auth_error_network
            "user_disabled" in value -> R.string.auth_error_user_disabled
            "operation_not_allowed" in value -> R.string.auth_error_provider_disabled
            else -> R.string.auth_email_failed
        }
    }

    /** Urutan prioritas harus sama seperti implementasi lama di MainActivity. */
    fun authMessage(error: Throwable, @StringRes fallbackRes: Int): AuthMessage =
        when {
            error is NoCredentialException -> AuthMessage.Res(R.string.auth_google_no_account)
            error is GetCredentialCancellationException &&
                error.message?.contains("reauth", ignoreCase = true) == true ->
                AuthMessage.Res(R.string.auth_google_reauth_failed)
            error is FirebaseAuthException ->
                AuthMessage.Res(firebaseErrorRes(error))
            error.message?.contains("browser", ignoreCase = true) == true ->
                AuthMessage.Res(R.string.auth_no_browser)
            else -> AuthMessage.Res(fallbackRes)
        }

    fun resetFailureKind(error: Throwable): ResetFailureKind =
        resetFailureKindForCode(normalizeCode(error))

    /** user-not-found/email-not-found sengaja dianggap SENT agar akun tidak bisa ditebak. */
    fun resetFailureKindForCode(code: String): ResetFailureKind {
        val value = normalizeCode(code)
        return when {
            "user_not_found" in value || "email_not_found" in value -> ResetFailureKind.SENT
            "invalid_email" in value -> ResetFailureKind.INVALID_EMAIL
            "too_many_requests" in value -> ResetFailureKind.TOO_MANY_REQUESTS
            "network" in value -> ResetFailureKind.NETWORK
            else -> ResetFailureKind.GENERIC
        }
    }
}
