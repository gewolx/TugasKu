package com.gewol.tugasku

/**
 * Tempat untuk URL kebijakan publik yang akan dipakai di listing Play Store.
 *
 * Nilainya sengaja null sampai pemilik aplikasi menyediakan URL resmi:
 * jangan mengarang URL. Menambahkan URL di sini tidak mengubah alur login,
 * karena tombol di Welcome tetap membuka halaman dokumen lokal.
 *
 * Catatan: halaman di dalam APK TIDAK menggantikan kewajiban Google Play
 * untuk mencantumkan URL Kebijakan Privasi yang dapat diakses publik.
 */
object LegalLinks {
    val PRIVACY_URL: String? = null
    val TERMS_URL: String? = null
}
