package com.gewol.tugasku.auth

import com.gewol.tugasku.PROVIDER_EMAIL
import com.gewol.tugasku.PROVIDER_GITHUB
import com.gewol.tugasku.PROVIDER_GOOGLE
import com.gewol.tugasku.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthPolicyTest {

    @Test
    fun lastProviderCannotBeUnlinked() {
        assertFalse(AuthPolicy.canUnlink(1))
        assertTrue(AuthPolicy.canUnlink(2))
        assertTrue(AuthPolicy.canUnlink(3))
    }

    @Test
    fun linkedAndUnlinkedMessagesMatchProvider() {
        assertEquals(R.string.auth_linked_google, AuthPolicy.linkedMessageRes(PROVIDER_GOOGLE))
        assertEquals(R.string.auth_linked_github, AuthPolicy.linkedMessageRes(PROVIDER_GITHUB))
        assertEquals(R.string.auth_unlinked_google, AuthPolicy.unlinkedMessageRes(PROVIDER_GOOGLE))
        assertEquals(R.string.auth_unlinked_github, AuthPolicy.unlinkedMessageRes(PROVIDER_GITHUB))
    }

    @Test
    fun emptyMethodListShowsAllSupportedChoices() {
        val choices = AuthPolicy.linkChoices(emptyList())
        assertTrue(choices.showGoogle)
        assertTrue(choices.showEmail)
    }

    @Test
    fun methodListControlsVisibleChoices() {
        val googleOnly = AuthPolicy.linkChoices(listOf(PROVIDER_GOOGLE))
        assertTrue(googleOnly.showGoogle)
        assertFalse(googleOnly.showEmail)

        val emailOnly = AuthPolicy.linkChoices(listOf(PROVIDER_EMAIL))
        assertFalse(emailOnly.showGoogle)
        assertTrue(emailOnly.showEmail)

        val both = AuthPolicy.linkChoices(listOf(PROVIDER_GOOGLE, PROVIDER_EMAIL))
        assertTrue(both.showGoogle)
        assertTrue(both.showEmail)
    }

    @Test
    fun emailPrefillTreatsNullAsEmpty() {
        assertEquals("", AuthPolicy.emailPrefill(null))
        assertEquals("user@example.com", AuthPolicy.emailPrefill("user@example.com"))
    }
}
