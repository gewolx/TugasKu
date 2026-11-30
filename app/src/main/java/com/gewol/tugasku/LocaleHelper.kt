package com.gewol.tugasku

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import androidx.core.os.ConfigurationCompat
import java.util.Locale

object LocaleHelper {
    private const val PREFS = "tugasku_prefs"
    private const val KEY_LANG = "app_language"

    const val SYSTEM = "system"
    const val INDONESIAN = "id"
    const val ENGLISH = "en"
    const val SPANISH = "es"
    const val FRENCH = "fr"
    const val GERMAN = "de"
    const val PORTUGUESE = "pt"
    const val JAPANESE = "ja"
    const val KOREAN = "ko"
    const val CHINESE = "zh"
    const val ARABIC = "ar"
    const val HINDI = "hi"
    const val JAVANESE = "jv"
    const val SUNDANESE = "su"

    private val LOCALE_TAGS = linkedMapOf(
        // "in" (kode lama) sengaja dipakai agar cocok dengan folder res/values-in.
        // Sejak targetSdk 35, Android tidak lagi mengubah "id" menjadi "in".
        INDONESIAN to "in-ID",
        ENGLISH to "en-US",
        SPANISH to "es-ES",
        FRENCH to "fr-FR",
        GERMAN to "de-DE",
        PORTUGUESE to "pt-BR",
        JAPANESE to "ja-JP",
        KOREAN to "ko-KR",
        CHINESE to "zh-CN",
        ARABIC to "ar-SA",
        HINDI to "hi-IN",
        JAVANESE to "jv-ID",
        SUNDANESE to "su-ID"
    )

    fun getSaved(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LANG, SYSTEM) ?: SYSTEM

    private fun systemLocale(): Locale =
        ConfigurationCompat.getLocales(Resources.getSystem().configuration).get(0)
            ?: Locale.getDefault()

    private fun localeFor(code: String): Locale? {
        val tag = when (code) {
            SYSTEM -> null
            "id" -> "in-ID"
            else -> LOCALE_TAGS[code]
        } ?: return null
        return Locale.forLanguageTag(tag)
    }

    fun wrap(base: Context): Context {
        val sys = systemLocale()
        val locale = localeFor(getSaved(base))
            ?: localeFor(if (sys.language == "in") "id" else sys.language)
            ?: Locale.ENGLISH
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }

    /** LocalContext Compose bisa berupa Activity atau ContextWrapper; unwrapping aman. */
    private tailrec fun findActivity(context: Context): Activity? = when (context) {
        is Activity -> context
        is ContextWrapper -> findActivity(context.baseContext)
        else -> null
    }

    fun setLanguage(context: Context, lang: String) {
        // commit() memastikan nilai terbaca sebelum Activity di-recreate.
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_LANG, lang).commit()

        // Sejak API 33 (targetSdk aplikasi 36), LocaleManager sistem mengelola locale app
        // dan dapat menimpa createConfigurationContext(). Pakai API resminya.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            if (localeManager != null) {
                localeManager.applicationLocales = if (lang == SYSTEM) {
                    LocaleList.getEmptyLocaleList()
                } else {
                    LocaleList.forLanguageTags(localeFor(lang)?.toLanguageTag().orEmpty())
                }
                return // sistem akan me-recreate Activity otomatis
            }
        }

        // Fallback untuk API < 33.
        findActivity(context)?.recreate()
    }

    /**
     * Kode bahasa untuk Firebase Auth. Firebase yang menerjemahkan email
     * reset memakai kode ini, jadi kami meneruskan bahasa aplikasi (atau
     * bahasa perangkat saat pengaturan = system).
     */
    fun firebaseLanguage(context: Context): String {
        val locale = wrap(context).resources.configuration.locales[0]
        return when (locale.language.lowercase()) {
            INDONESIAN, "in" -> "id"
            ENGLISH -> "en"
            SPANISH -> "es"
            FRENCH -> "fr"
            GERMAN -> "de"
            PORTUGUESE -> "pt-BR"
            JAPANESE -> "ja"
            KOREAN -> "ko"
            CHINESE -> "zh-CN"
            ARABIC -> "ar"
            HINDI -> "hi"
            // Firebase belum punya template bawaan untuk jv/su; Cloud Function
            // TugasKu menyediakan template sendiri untuk kode ini.
            JAVANESE -> "jv"
            SUNDANESE -> "su"
            else -> "en"
        }
    }
}
