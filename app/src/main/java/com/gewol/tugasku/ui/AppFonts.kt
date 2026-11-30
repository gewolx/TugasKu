package com.gewol.tugasku.ui

import android.graphics.Typeface
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.gewol.tugasku.R

/** Instalasi baru mengikuti font sistem perangkat; pengguna bisa menggantinya kemudian. */
const val DEFAULT_FONT_ID = 0
const val MAX_FONT_ID = 30

data class AppFont(
    val id: Int,
    val labelRes: Int,
    val family: FontFamily
)

private fun namedFamily(name: String): FontFamily =
    FontFamily(Typeface.create(name, Typeface.NORMAL) ?: Typeface.DEFAULT)

/** Font variabel Google Fonts: satu berkas dipetakan ke beberapa berat teks. */
private fun variableFamily(resId: Int): FontFamily = FontFamily(
    Font(resId, FontWeight.Normal),
    Font(resId, FontWeight.Bold)
)

/** Font dengan satu berat teks; heading memakai berat terdekat yang tersedia. */
private fun singleFamily(resId: Int): FontFamily = FontFamily(Font(resId, FontWeight.Normal))

private fun staticFamily(regularResId: Int, boldResId: Int): FontFamily = FontFamily(
    Font(regularResId, FontWeight.Normal),
    Font(boldResId, FontWeight.Bold)
)

/**
 * 7 gaya sistem + 24 font Google Fonts berlisensi OFL yang dibundel.
 * Font sistem tidak menambah ukuran APK; font bundel disimpan sebagai resource
 * `res/font` dan lisensinya ada di `assets/font_licenses`.
 */
val APP_FONTS: List<AppFont> = listOf(
    AppFont(0, R.string.font_default, FontFamily.Default),
    AppFont(1, R.string.font_sans, FontFamily.SansSerif),
    AppFont(2, R.string.font_serif, FontFamily.Serif),
    AppFont(3, R.string.font_condensed, namedFamily("sans-serif-condensed")),
    AppFont(4, R.string.font_mono, FontFamily.Monospace),
    AppFont(5, R.string.font_light, namedFamily("sans-serif-light")),
    AppFont(6, R.string.font_cursive, FontFamily.Cursive),

    AppFont(7, R.string.font_poppins, staticFamily(R.font.poppins_regular, R.font.poppins_bold)),
    AppFont(8, R.string.font_montserrat, variableFamily(R.font.montserrat)),
    AppFont(9, R.string.font_nunito, variableFamily(R.font.nunito)),
    AppFont(10, R.string.font_quicksand, variableFamily(R.font.quicksand)),
    AppFont(11, R.string.font_comfortaa, variableFamily(R.font.comfortaa)),
    AppFont(12, R.string.font_baloo2, variableFamily(R.font.baloo2)),
    AppFont(13, R.string.font_fredoka, variableFamily(R.font.fredoka)),
    AppFont(14, R.string.font_pacifico, singleFamily(R.font.pacifico)),
    AppFont(15, R.string.font_lobster, singleFamily(R.font.lobster)),
    AppFont(16, R.string.font_bebas_neue, singleFamily(R.font.bebas_neue)),
    AppFont(17, R.string.font_abril_fatface, singleFamily(R.font.abril_fatface)),
    AppFont(18, R.string.font_dancing_script, variableFamily(R.font.dancing_script)),
    AppFont(19, R.string.font_great_vibes, singleFamily(R.font.great_vibes)),
    AppFont(20, R.string.font_caveat, variableFamily(R.font.caveat)),
    AppFont(21, R.string.font_patrick_hand, singleFamily(R.font.patrick_hand)),
    AppFont(22, R.string.font_indie_flower, singleFamily(R.font.indie_flower)),
    AppFont(23, R.string.font_oswald, variableFamily(R.font.oswald)),
    AppFont(24, R.string.font_raleway, variableFamily(R.font.raleway)),
    AppFont(25, R.string.font_urbanist, variableFamily(R.font.urbanist)),
    AppFont(26, R.string.font_outfit, variableFamily(R.font.outfit)),
    AppFont(27, R.string.font_playfair_display, variableFamily(R.font.playfair_display)),
    AppFont(28, R.string.font_lora, variableFamily(R.font.lora)),
    AppFont(29, R.string.font_rubik, variableFamily(R.font.rubik)),
    AppFont(30, R.string.font_dm_sans, variableFamily(R.font.dm_sans))
)

fun appFont(id: Int): AppFont =
    APP_FONTS.getOrElse(id) { APP_FONTS[DEFAULT_FONT_ID] }
