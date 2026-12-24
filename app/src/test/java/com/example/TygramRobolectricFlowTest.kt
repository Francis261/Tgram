package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.core.database.AccountEntity
import com.example.core.database.ChatEntity
import com.example.core.database.MessageEntity
import com.example.data.ai.AiResponse
import com.example.domain.model.AiToolKind
import com.example.ui.screens.chats.ChatsListScreen
import com.example.ui.screens.chats.ConversationScreen
import com.example.ui.screens.productivity.AiAssistantScreen
import com.example.ui.theme.TygramTheme
import com.example.ui.viewmodel.AiUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TygramRobolectricFlowTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun aiAssistant_respectsConsentGate_andRendersStreamingAndSuccessStates() {
        var stopped = false
        val consentState = androidx.compose.runtime.mutableStateOf(false)
        val uiState = androidx.compose.runtime.mutableStateOf<AiUiState>(AiUiState.Idle)

        composeTestRule.setContent {
            TygramTheme(darkTheme = true) {
                AiAssistantScreen(
                    initialPrompt = "Summarize launch notes",
                    aiEnabled = true,
                    consentGranted = consentState.value,
                    aiState = uiState.value,
                    onBack = {},
                    onSetAiEnabled = {},
                    onSetConsentGranted = { consentState.value = it },
                    onRunTool = { _, _, _ -> },
                    onCancelGeneration = { stopped = true },
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ai_generate_button")
            .assertIsNotEnabled()
        composeTestRule.onNodeWithText("Grant Consent Above to Run")
            .assertExists()

        // Verify live streaming state renders partial output and Stop button
        composeTestRule.runOnIdle {
            consentState.value = true
            uiState.value = AiUiState.Streaming(
                tool = AiToolKind.SUMMARIZE_CHAT,
                partialOutput = "Bullet one complete",
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ai_streaming_card").assertExists()
        composeTestRule.onNodeWithTag("ai_output_text").assertExists()
        composeTestRule.onNodeWithTag("ai_stop_button")
            .performScrollTo()
            .assertIsEnabled()
            .performClick()
        assertTrue("Expected Stop button to invoke cancel callback", stopped)

        // Verify success state renders completed text and Copy action
        composeTestRule.runOnIdle {
            uiState.value = AiUiState.Success(
                AiResponse(
                    tool = AiToolKind.SUMMARIZE_CHAT,
                    output = "Final summary ready.",
                )
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Final summary ready.").assertExists()
        composeTestRule.onNodeWithTag("ai_copy_button").assertExists()
    }

    @Test
    fun conversationScreen_supportsDraftsSchedulingQueueAndLinkPreview() {
        val now = System.currentTimeMillis()
        val chat = ChatEntity(
            id = "chat_test",
            accountId = "acc_primary",
            title = "Core Engineering",
            handle = "@core_eng",
            kind = "GROUP",
            lastMessagePreview = "Review docs",
            lastMessageTime = now,
            draftText = "Hold for review",
            memberCount = 4,
        )
        val messages = listOf(
            MessageEntity(
                id = "m_link",
                chatId = chat.id,
                senderName = "Alex",
                isOutgoing = false,
                text = "Read the spec at https://kotlinlang.org/docs/home.html",
                timestamp = now - 60_000L,
            ),
            MessageEntity(
                id = "m_sched",
                chatId = chat.id,
                senderName = "You",
                isOutgoing = true,
                text = "Release checklist goes live",
                deliveryState = "SCHEDULED",
                scheduledFor = now + 3_600_000L,
                timestamp = now + 3_600_000L,
            ),
        )

        var lastDraft = ""
        var scheduledTimestamp = 0L
        var sentScheduledNowId = ""

        composeTestRule.setContent {
            TygramTheme(darkTheme = true) {
                ConversationScreen(
                    chat = chat,
                    messages = messages,
                    allChats = listOf(chat),
                    onBack = {},
                    onSendMessage = { _, _, _, _, _, _, _, sched -> scheduledTimestamp = sched },
                    onSaveDraft = { lastDraft = it },
                    onEditMessage = { _, _ -> },
                    onDeleteMessage = {},
                    onSendScheduledNow = { sentScheduledNowId = it },
                    onTogglePin = {},
                    onToggleBookmark = { _, _ -> },
                    onToggleReaction = { _, _ -> },
                    onVotePoll = { _, _ -> },
                    onForwardMessage = { _, _, _ -> },
                    onTranslateMessage = {},
                    onQueueDownload = { _, _, _, _, _ -> },
                    onOpenAiSummarize = {},
                    onUpdateNotificationProfile = {},
                    onNotify = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        // Rich link preview renders domain extracted from message URL
        composeTestRule.onNodeWithTag("link_preview_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("kotlinlang.org").assertIsDisplayed()

        // Draft restored in composer and typing persists updates
        composeTestRule.onNodeWithTag("composer_input").performTextInput(" now")
        composeTestRule.waitForIdle()
        assertTrue("Expected draft to persist updated text", lastDraft.contains("now"))

        // Scheduled queue banner opens queue sheet and Send Now triggers callback
        composeTestRule.onNodeWithTag("scheduled_queue_banner").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("scheduled_send_now_m_sched").performClick()
        composeTestRule.waitForIdle()
        assertEquals("m_sched", sentScheduledNowId)

        // Schedule button opens preset picker and confirms scheduled send
        composeTestRule.onNodeWithTag("composer_schedule_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("schedule_confirm_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue("Expected scheduled timestamp in the future", scheduledTimestamp > now)
    }

    @Test
    fun chatsListScreen_displaysDraftIndicatorFiltersTabsAndOpensSearch() {
        val now = System.currentTimeMillis()
        val account = AccountEntity(
            id = "acc_primary",
            displayName = "Francis",
            username = "francis",
            phoneNumber = "+10000000000",
            isPrimary = true,
        )
        val chats = listOf(
            ChatEntity(
                id = "c1",
                accountId = account.id,
                title = "Maya Lin",
                handle = "@maya",
                kind = "PRIVATE",
                lastMessagePreview = "Ping me later",
                lastMessageTime = now,
                draftText = "Sending roadmap",
            ),
            ChatEntity(
                id = "c2",
                accountId = account.id,
                title = "Tygram Updates",
                handle = "@tygram",
                kind = "CHANNEL",
                lastMessagePreview = "New release notes",
                lastMessageTime = now - 30_000L,
                unreadCount = 2,
            ),
        )
        var searchOpened = false

        composeTestRule.setContent {
            TygramTheme(darkTheme = true) {
                ChatsListScreen(
                    chats = chats,
                    folders = emptyList(),
                    accounts = listOf(account),
                    activeAccount = account,
                    compactMode = false,
                    unifiedInbox = false,
                    hideSensitivePreviews = false,
                    onOpenChat = {},
                    onOpenSearch = { searchOpened = true },
                    onOpenFolders = {},
                    onOpenBookmarks = {},
                    onOpenDiscover = {},
                    onSwitchAccount = {},
                    onCreateChat = { _, _ -> },
                    onTogglePin = {},
                    onToggleMute = {},
                    onToggleArchive = {},
                    onToggleFolder = { _, _ -> },
                    onDeleteChat = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Draft: Sending roadmap").assertIsDisplayed()
        composeTestRule.onNodeWithText("Tygram Updates").assertIsDisplayed()

        // Filter to Channels tab
        composeTestRule.onNodeWithText("Channels").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Tygram Updates").assertIsDisplayed()

        // Open global search
        composeTestRule.onNodeWithTag("chats_search_button").performClick()
        assertTrue("Expected search button callback", searchOpened)
    }
}
