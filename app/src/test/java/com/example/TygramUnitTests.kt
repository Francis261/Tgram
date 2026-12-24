package com.example

import com.example.core.security.SecurityManager
import com.example.data.ai.AiResponse
import com.example.data.telegram.LocalTdLibClient
import com.example.domain.model.AiToolKind
import com.example.domain.model.FormatUtils
import com.example.domain.model.TdLibAuthState
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TygramUnitTests {

    @Test
    fun pinHashing_verifiesCorrectPinAndRejectsWrongPin() {
        val salt = SecurityManager.generateSalt()
        val hash = SecurityManager.hashPin("4829", salt)

        assertTrue(SecurityManager.verifyPin("4829", salt, hash))
        assertFalse(SecurityManager.verifyPin("1234", salt, hash))
        assertFalse(SecurityManager.verifyPin("", salt, hash))
    }

    @Test
    fun tdLibAuthStateMachine_transitionsPhoneCode2faAndReady() = runTest {
        val client = LocalTdLibClient()
        client.initialize("acc_primary", alreadyAuthenticated = false)
        assertTrue(client.authState.value is TdLibAuthState.WaitPhoneNumber)

        val badPhone = client.submitPhoneNumber("12")
        assertTrue(badPhone.isFailure)

        assertTrue(client.submitPhoneNumber("+2348123456789").isSuccess)
        assertTrue(client.authState.value is TdLibAuthState.WaitCode)

        // Code ending in 22 routes to 2FA password step
        assertTrue(client.submitAuthCode("12322").isSuccess)
        assertTrue(client.authState.value is TdLibAuthState.WaitPassword)

        assertTrue(client.submitTwoFactorPassword("secret").isSuccess)
        assertTrue(client.authState.value is TdLibAuthState.AccountSetup)

        assertTrue(client.completeAccountSetup("Francis", "francis_u", "acc_primary").isSuccess)
        assertEquals(TdLibAuthState.Ready("acc_primary"), client.authState.value)
    }

    @Test
    fun aiResponse_defaultsToLiveFirebaseNotice() {
        val response = AiResponse(tool = AiToolKind.SUMMARIZE_CHAT, output = "Summary text")
        assertFalse(response.isPlaceholderPreview)
        assertTrue(response.notice.contains("Firebase AI Logic"))
    }

    @Test
    fun formatUtils_formatsBytesAndDuration() {
        assertEquals("0:42", FormatUtils.formatDuration(42))
        assertEquals("1:05", FormatUtils.formatDuration(65))
        assertEquals("512 B", FormatUtils.formatBytes(512L))
        assertEquals("2.0 KB", FormatUtils.formatBytes(2048L))
    }

    @Test
    fun extractFirstUrl_extractsAndTrimsTrailingPunctuation() {
        val url = com.example.ui.screens.chats.extractFirstUrl(
            "Check https://kotlinlang.org/docs/home.html, looks solid."
        )
        assertEquals("https://kotlinlang.org/docs/home.html", url)
        assertEquals(null, com.example.ui.screens.chats.extractFirstUrl("No link here"))
    }
}
