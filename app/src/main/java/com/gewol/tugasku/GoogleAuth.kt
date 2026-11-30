package com.gewol.tugasku

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CredentialOption
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

/** Profil pengguna dari Google Sign-In. */
data class GoogleUser(
    val id: String,
    val name: String,
    val email: String,
    val photoUrl: String? = null,
    val idToken: String? = null
)

/**
 * Google Sign-In memakai Credential Manager (API terbaru).
 * idToken perlu diverifikasi di server sebelum dipakai untuk data sensitif.
 */
object GoogleAuth {

    suspend fun signIn(activityContext: Context, serverClientId: String): Result<GoogleUser> =
        runCatching {
            // 1) Coba akun yang sudah tersimpan di perangkat (lebih cepat).
            // 2) Jika tidak ada, buka pemilih akun Google supaya pengguna tetap
            //    bisa login walaupun belum ada akun Google di perangkat.
            val credential = try {
                requestCredential(
                    activityContext,
                    GetGoogleIdOption.Builder()
                        .setFilterByAuthorizedAccounts(false)
                        .setServerClientId(serverClientId)
                        .setAutoSelectEnabled(false)
                        .build()
                )
            } catch (_: NoCredentialException) {
                requestCredential(
                    activityContext,
                    GetSignInWithGoogleOption.Builder(serverClientId).build()
                )
            }

            if (credential !is CustomCredential ||
                credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                throw IllegalStateException("Kredensial bukan Google ID token")
            }

            val google = GoogleIdTokenCredential.createFrom(credential.data)
            val email = google.email.orEmpty()
            GoogleUser(
                id = google.uniqueId,
                name = google.displayName?.takeIf { it.isNotBlank() }
                    ?: email.substringBefore("@").ifBlank { google.uniqueId },
                email = email,
                photoUrl = google.profilePictureUri?.toString(),
                idToken = google.idToken
            )
        }

    private suspend fun requestCredential(
        activityContext: Context,
        option: CredentialOption
    ): Credential {
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()

        return CredentialManager.create(activityContext)
            .getCredential(activityContext, request)
            .credential
    }

    suspend fun signOut(activityContext: Context): Result<Unit> = runCatching {
        CredentialManager.create(activityContext)
            .clearCredentialState(ClearCredentialStateRequest())
    }
}
