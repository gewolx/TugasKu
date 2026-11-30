package com.gewol.tugasku.auth

import com.gewol.tugasku.R
import org.junit.Assert.assertEquals
import org.junit.Test

class AuthErrorMapperTest {

    @Test
    fun normalizeCode_handlesFirebaseFormat() {
        assertEquals("auth_invalid_api_key", AuthErrorMapper.normalizeCode("AUTH/INVALID-API-KEY"))
        assertEquals("auth_wrong_password", AuthErrorMapper.normalizeCode("auth/wrong-password"))
        assertEquals("", AuthErrorMapper.normalizeCode(null))
    }

    @Test
    fun firebaseErrorResForCode_mapsKnownCodes() {
        assertEquals(
            R.string.auth_error_wrong_password,
            AuthErrorMapper.firebaseErrorResForCode("auth/wrong-password")
        )
        assertEquals(
            R.string.auth_error_invalid_api_key,
            AuthErrorMapper.firebaseErrorResForCode("auth/invalid-api-key")
        )
        assertEquals(
            R.string.auth_link_required,
            AuthErrorMapper.firebaseErrorResForCode("auth/account-exists-with-different-credential")
        )
        assertEquals(
            R.string.auth_email_failed,
            AuthErrorMapper.firebaseErrorResForCode("auth/something-else")
        )
    }

    @Test
    fun resetFailureKind_hidesUnknownAccounts() {
        assertEquals(ResetFailureKind.SENT, AuthErrorMapper.resetFailureKindForCode("auth/user-not-found"))
        assertEquals(ResetFailureKind.SENT, AuthErrorMapper.resetFailureKindForCode("auth/email-not-found"))
        assertEquals(ResetFailureKind.INVALID_EMAIL, AuthErrorMapper.resetFailureKindForCode("auth/invalid-email"))
        assertEquals(
            ResetFailureKind.TOO_MANY_REQUESTS,
            AuthErrorMapper.resetFailureKindForCode("auth/too-many-requests")
        )
        assertEquals(ResetFailureKind.NETWORK, AuthErrorMapper.resetFailureKindForCode("auth/network-request-failed"))
        assertEquals(ResetFailureKind.GENERIC, AuthErrorMapper.resetFailureKindForCode("auth/unknown"))
    }

    @Test
    fun authMessage_prefersFriendlyBrowserMessage() {
        val message = AuthErrorMapper.authMessage(
            IllegalStateException("Could not open browser"),
            R.string.auth_email_failed
        )
        assertEquals(AuthMessage.Res(R.string.auth_no_browser), message)
    }

    @Test
    fun authMessage_fallsBackWhenMessageIsBlank() {
        val message = AuthErrorMapper.authMessage(Exception(" "), R.string.auth_email_failed)
        assertEquals(AuthMessage.Res(R.string.auth_email_failed), message)
    }

    @Test
    fun authMessage_keepsShortNonSensitiveMessage() {
        val message = AuthErrorMapper.authMessage(Exception("Gagal"), R.string.auth_email_failed)
        assertEquals(AuthMessage.Text("Gagal"), message)
    }
}
