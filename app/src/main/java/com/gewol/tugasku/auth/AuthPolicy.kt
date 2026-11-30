package com.gewol.tugasku.auth

import androidx.annotation.StringRes
import com.gewol.tugasku.PROVIDER_EMAIL
import com.gewol.tugasku.PROVIDER_GITHUB
import com.gewol.tugasku.PROVIDER_GOOGLE
import com.gewol.tugasku.R

/** Keputusan/admin kecil di sekitar link, unlink, dan dialog tautan akun. */
object AuthPolicy {

    data class LinkChoices(val showGoogle: Boolean, val showEmail: Boolean)

    fun canUnlink(linkedProviderCount: Int): Boolean = linkedProviderCount > 1

    @StringRes
    fun linkedMessageRes(providerId: String): Int = when (providerId) {
        PROVIDER_GOOGLE -> R.string.auth_linked_google
        PROVIDER_GITHUB -> R.string.auth_linked_github
        else -> R.string.auth_link_failed
    }

    @StringRes
    fun unlinkedMessageRes(providerId: String): Int = when (providerId) {
        PROVIDER_GOOGLE -> R.string.auth_unlinked_google
        PROVIDER_GITHUB -> R.string.auth_unlinked_github
        else -> R.string.auth_unlink_failed
    }

    /** Daftar metode kosong berarti Firebase tidak memberi info; tampilkan dua opsi. */
    fun linkChoices(methods: List<String>): LinkChoices {
        if (methods.isEmpty()) return LinkChoices(showGoogle = true, showEmail = true)
        return LinkChoices(
            showGoogle = PROVIDER_GOOGLE in methods,
            showEmail = PROVIDER_EMAIL in methods
        )
    }

    @StringRes
    fun collisionMessageRes(methods: List<String>, hasEmail: Boolean): Int {
        val choices = linkChoices(methods)
        return when {
            choices.showEmail -> R.string.auth_collision_sign_in_email
            choices.showGoogle -> R.string.auth_collision_sign_in_google
            hasEmail -> R.string.auth_collision_sign_in_email
            else -> R.string.auth_link_required
        }
    }

    fun emailPrefill(collisionEmail: String?): String = collisionEmail.orEmpty()
}
