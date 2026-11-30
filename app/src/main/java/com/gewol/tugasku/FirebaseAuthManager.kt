package com.gewol.tugasku

import android.app.Activity
import android.content.Context
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthCredential
import com.google.firebase.auth.OAuthProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

const val PROVIDER_GOOGLE = "google.com"
const val PROVIDER_GITHUB = "github.com"
const val PROVIDER_EMAIL = "password"

/** Scope Drive paling sempit: hanya folder privat milik aplikasi ini. */
const val GOOGLE_DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"

/**
 * Firebase Auth dipakai supaya Google dan GitHub menjadi SATU akun.
 * Saat google-services.json ada, Firebase di-init otomatis oleh plugin;
 * inisialisasi manual di bawah hanya fallback.
 */
object FirebaseAuthManager {

    /** Dipakai juga oleh fitur AI supaya Firebase siap sebelum memanggil Gemini. */
    fun ensureInitialized(context: Context) {
        val app = context.applicationContext
        if (FirebaseApp.getApps(app).any { it.name == FirebaseApp.DEFAULT_APP_NAME }) return

        FirebaseApp.initializeApp(
            app,
            FirebaseOptions.Builder()
                .setApiKey(app.getString(R.string.firebase_api_key))
                .setApplicationId(app.getString(R.string.firebase_app_id))
                .setProjectId(app.getString(R.string.firebase_project_id))
                .build()
        )
    }

    private fun auth(context: Context): FirebaseAuth {
        ensureInitialized(context)
        return FirebaseAuth.getInstance()
    }

    fun currentUid(context: Context): String? = auth(context).currentUser?.uid

    /** Login dengan email/password Firebase Authentication. */
    suspend fun signInWithEmail(context: Context, email: String, password: String): FirebaseUser {
        val result = auth(context).signInWithEmailAndPassword(email, password).awaitTask()
        return userFrom(result)
    }

    /** Daftar akun email/password baru di Firebase Authentication. */
    suspend fun createUserWithEmail(context: Context, email: String, password: String): FirebaseUser {
        val result = auth(context).createUserWithEmailAndPassword(email, password).awaitTask()
        return userFrom(result)
    }

    /**
     * Fallback pengiriman tautan reset password lewat Firebase Auth.
     *
     * Dipakai bila Cloud Function pengirim email belum tersedia. Firebase yang
     * membuat dan mengirim email serta halaman reset setelah tautan dibuka.
     * `languageCode` memilih template lokal Firebase dan menambahkan parameter
     * `lang` pada tautan; isi/subjek email tetap dikonfigurasi di Console.
     */
    suspend fun sendPasswordResetEmail(
        context: Context,
        email: String,
        languageCode: String? = null
    ) {
        val firebaseAuth = auth(context)
        if (languageCode.isNullOrBlank()) {
            firebaseAuth.useAppLanguage()
        } else {
            firebaseAuth.setLanguageCode(languageCode)
        }
        firebaseAuth.sendPasswordResetEmail(email).awaitTask()
    }

    /**
     * Daftar metode login yang sudah dipakai sebuah email di Firebase.
     * API ini masih satu-satunya cara resmi Firebase Auth untuk lookup ini;
     * ditandai deprecated oleh SDK tetapi belum punya pengganti setara.
     */
    @Suppress("DEPRECATION")
    suspend fun signInMethods(context: Context, email: String): List<String> =
        auth(context).fetchSignInMethodsForEmail(email).awaitTask()
            .signInMethods.orEmpty()

    /**
     * Tautkan kredensial yang tertunda dari FirebaseAuthUserCollisionException.
     * Dipakai setelah pengguna login dengan provider lama (Google/email).
     */
    suspend fun linkCredential(context: Context, credential: AuthCredential): FirebaseUser {
        val user = auth(context).currentUser
            ?: throw IllegalStateException("Login dulu sebelum menautkan akun")
        return user.linkWithCredential(credential).awaitTask().user
            ?: throw IllegalStateException("Firebase tidak mengembalikan pengguna")
    }

    /** Login/daftar dengan token Google dari Credential Manager. */
    suspend fun signInWithGoogle(context: Context, idToken: String): FirebaseUser =
        signIn(context, GoogleAuthProvider.getCredential(idToken, null))

    /**
     * Fallback Google untuk perangkat tanpa Credential Manager/Play services.
     * Memakai OAuth generik Firebase lewat browser, jadi tidak bergantung pada
     * akun Google yang tersimpan di perangkat.
     */
    suspend fun signInWithGoogleBrowser(activity: Activity): FirebaseUser {
        val firebaseAuth = auth(activity)
        val task = firebaseAuth.pendingAuthResult
            ?: firebaseAuth.startActivityForSignInWithProvider(activity, googleProvider())
        return userFrom(task.awaitTask())
    }

    /** Menautkan Google lewat browser sebagai fallback Credential Manager. */
    suspend fun linkGoogleBrowser(activity: Activity): FirebaseUser {
        val user = auth(activity).currentUser
            ?: throw IllegalStateException("Login dulu sebelum menautkan akun")
        val task = user.startActivityForLinkWithProvider(activity, googleProvider())
        return userFrom(task.awaitTask())
    }

    /**
     * Login/daftar dengan GitHub lewat OAuth generik Firebase.
     * Client ID & Client Secret cukup disimpan di Firebase Console,
     * tidak pernah dimasukkan ke aplikasi.
     */
    suspend fun signInWithGitHub(activity: Activity): FirebaseUser {
        val firebaseAuth = auth(activity)
        val task = firebaseAuth.pendingAuthResult
            ?: firebaseAuth.startActivityForSignInWithProvider(activity, githubProvider())
        return userFrom(task.awaitTask())
    }

    /** Menautkan Google ke akun Firebase yang sedang login. */
    suspend fun linkGoogle(context: Context, idToken: String): FirebaseUser =
        link(context, GoogleAuthProvider.getCredential(idToken, null))

    /** Menautkan GitHub ke akun Firebase yang sedang login. */
    suspend fun linkGitHub(activity: Activity): FirebaseUser {
        val user = auth(activity).currentUser
            ?: throw IllegalStateException("Login dulu sebelum menautkan akun")
        val task = user.startActivityForLinkWithProvider(activity, githubProvider())
        return userFrom(task.awaitTask())
    }

    /**
     * Ambil access token Google untuk Google Drive.
     *
     * Token sengaja tidak disimpan dan tidak dipakai untuk login. Setiap operasi
     * cadangan meminta konfirmasi ulang lewat provider Google Firebase agar
     * scope drive.appdata diberikan saat itu juga. `requestConsent` hanya dipakai
     * pada operasi pertama agar layar izin Google benar-benar muncul.
     */
    suspend fun googleDriveAccessToken(
        activity: Activity,
        requestConsent: Boolean = false
    ): String {
        val user = auth(activity).currentUser
            ?: throw IllegalStateException("Belum ada akun Firebase yang login")
        if (user.providerData.none { it.providerId == PROVIDER_GOOGLE }) {
            throw IllegalStateException("Akun Google belum tertaut")
        }

        val provider = OAuthProvider.newBuilder(PROVIDER_GOOGLE)
            .setScopes(listOf("email", "profile", GOOGLE_DRIVE_APPDATA_SCOPE))
            .addCustomParameter("prompt", if (requestConsent) "consent" else "select_account")
            .build()

        val result = user.startActivityForReauthenticateWithProvider(activity, provider)
            .awaitTask()
        return (result.credential as? OAuthCredential)?.accessToken?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Token Google Drive tidak tersedia")
    }

    /** Memutus tautan sebuah provider (minimal satu provider harus tersisa). */
    suspend fun unlink(context: Context, providerId: String): FirebaseUser {
        val user = auth(context).currentUser
            ?: throw IllegalStateException("Belum ada akun Firebase yang login")
        return user.unlink(providerId).awaitTask().user
            ?: throw IllegalStateException("Firebase tidak mengembalikan pengguna")
    }

    fun signOut(context: Context) {
        auth(context).signOut()
    }

    private fun githubProvider(): OAuthProvider =
        OAuthProvider.newBuilder(PROVIDER_GITHUB)
            .setScopes(listOf("read:user", "user:email"))
            .build()

    private fun googleProvider(): OAuthProvider =
        OAuthProvider.newBuilder(PROVIDER_GOOGLE)
            .setScopes(listOf("email", "profile"))
            .addCustomParameter("prompt", "select_account")
            .build()

    private fun userFrom(result: AuthResult): FirebaseUser =
        result.user ?: throw IllegalStateException("Firebase tidak mengembalikan pengguna")

    private suspend fun signIn(context: Context, credential: AuthCredential): FirebaseUser {
        val result: AuthResult = auth(context).signInWithCredential(credential).awaitTask()
        return userFrom(result)
    }

    private suspend fun link(context: Context, credential: AuthCredential): FirebaseUser {
        val user = auth(context).currentUser
            ?: throw IllegalStateException("Login dulu sebelum menautkan akun")
        val result: AuthResult = user.linkWithCredential(credential).awaitTask()
        return userFrom(result)
    }
}

private suspend fun <T> Task<T>.awaitTask(): T = withContext(Dispatchers.IO) {
    try {
        Tasks.await(this@awaitTask)
    } catch (e: java.util.concurrent.ExecutionException) {
        throw e.cause ?: e
    }
}
