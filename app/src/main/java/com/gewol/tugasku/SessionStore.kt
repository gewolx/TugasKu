package com.gewol.tugasku

import android.content.Context

/**
 * Menyimpan sesi login dan riwayat singkat login.
 * Password TIDAK disimpan. Google/GitHub diautentikasi Firebase Auth;
 * tautan provider disimpan di sini supaya mudah ditampilkan di Pengaturan.
 * Riwayat (waktu terakhir & jumlah login) sengaja dipertahankan saat
 * keluar/ganti akun.
 */
object SessionStore {
    private const val PREFS = "tugasku_session"
    private const val KEY_ENTERED = "entered"
    private const val KEY_EMAIL = "email"
    private const val KEY_NAME = "name"
    private const val KEY_PHOTO = "photo"
    private const val KEY_PROVIDER = "provider"
    private const val KEY_UID = "firebase_uid"
    private const val KEY_LINKED = "linked_providers"
    private const val KEY_LOGIN_AT = "login_at"
    private const val KEY_LOGIN_COUNT = "login_count"
    private const val KEY_DRIVE_PERMISSION = "drive_permission_seen"
    private const val KEY_NOTIFICATION_EXPLAINED = "notification_permission_explained"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun hasEntered(context: Context): Boolean = prefs(context).getBoolean(KEY_ENTERED, false)

    fun email(context: Context): String = prefs(context).getString(KEY_EMAIL, "").orEmpty()

    fun name(context: Context): String = prefs(context).getString(KEY_NAME, "").orEmpty()

    fun photoUrl(context: Context): String? = prefs(context).getString(KEY_PHOTO, null)

    fun provider(context: Context): String = prefs(context).getString(KEY_PROVIDER, "").orEmpty()

    fun isGoogle(context: Context): Boolean = provider(context) == PROVIDER_GOOGLE

    fun firebaseUid(context: Context): String = prefs(context).getString(KEY_UID, "").orEmpty()

    fun isFirebaseAccount(context: Context): Boolean = firebaseUid(context).isNotBlank()

    fun linkedProviders(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_LINKED, emptySet<String>()) ?: emptySet()

    fun hasProvider(context: Context, providerId: String): Boolean =
        providerId in linkedProviders(context)

    fun lastLoginAt(context: Context): Long = prefs(context).getLong(KEY_LOGIN_AT, 0L)

    fun loginCount(context: Context): Int = prefs(context).getInt(KEY_LOGIN_COUNT, 0)

    /** Penjelasan izin Drive hanya ditampilkan sekali per akun. Bukan token. */
    fun drivePermissionSeen(context: Context): Boolean =
        prefs(context).getBoolean(KEY_DRIVE_PERMISSION, false)

    fun markDrivePermissionSeen(context: Context) {
        prefs(context).edit().putBoolean(KEY_DRIVE_PERMISSION, true).apply()
    }

    /**
     * Penjelasan izin notifikasi cukup sekali per instalasi, bukan per akun.
     * Karena itu flag ini sengaja tidak dihapus saat signOut.
     */
    fun notificationPermissionExplained(context: Context): Boolean =
        prefs(context).getBoolean(KEY_NOTIFICATION_EXPLAINED, false)

    fun markNotificationPermissionExplained(context: Context) {
        prefs(context).edit().putBoolean(KEY_NOTIFICATION_EXPLAINED, true).apply()
    }

    /** Login email lokal (fallback; belum diverifikasi server). */
    fun enter(context: Context, email: String = "") {
        prefs(context).edit()
            .putBoolean(KEY_ENTERED, true)
            .putString(KEY_EMAIL, email)
            .putString(KEY_NAME, email.substringBefore("@"))
            .putString(KEY_PROVIDER, PROVIDER_EMAIL)
            .remove(KEY_UID)
            .putStringSet(KEY_LINKED, emptySet<String>())
            .recordLogin(loginCount(context))
            .apply()
    }

    /** Dipanggil setelah Firebase Auth berhasil (Google atau GitHub). */
    fun enterFirebase(
        context: Context,
        uid: String,
        name: String,
        email: String,
        photoUrl: String?,
        providerId: String
    ) {
        prefs(context).edit()
            .putBoolean(KEY_ENTERED, true)
            .putString(KEY_UID, uid)
            .putString(KEY_EMAIL, email)
            .putString(KEY_NAME, name)
            .putString(KEY_PHOTO, photoUrl)
            .putString(KEY_PROVIDER, providerId)
            .putStringSet(KEY_LINKED, setOf(providerId))
            .recordLogin(loginCount(context))
            .apply()
    }

    fun addLinkedProvider(context: Context, providerId: String) {
        prefs(context).edit()
            .putStringSet(KEY_LINKED, linkedProviders(context) + providerId)
            .apply()
    }

    fun removeLinkedProvider(context: Context, providerId: String) {
        prefs(context).edit()
            .putStringSet(KEY_LINKED, linkedProviders(context) - providerId)
            .apply()
    }

    /**
     * Ganti akun: sesi dihapus supaya Welcome muncul lagi, tetapi riwayat
     * login (waktu terakhir & total) sengaja tidak dihapus.
     */
    fun signOut(context: Context) {
        prefs(context).edit()
            .remove(KEY_ENTERED)
            .remove(KEY_EMAIL)
            .remove(KEY_NAME)
            .remove(KEY_PHOTO)
            .remove(KEY_PROVIDER)
            .remove(KEY_UID)
            .remove(KEY_LINKED)
            .remove(KEY_DRIVE_PERMISSION)
            .apply()
    }

    private fun android.content.SharedPreferences.Editor.recordLogin(currentCount: Int) =
        putLong(KEY_LOGIN_AT, System.currentTimeMillis())
            .putInt(KEY_LOGIN_COUNT, currentCount + 1)
}
