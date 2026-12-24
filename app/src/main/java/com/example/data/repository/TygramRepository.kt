package com.example.data.repository

import com.example.core.database.AccountEntity
import com.example.core.database.AutomationLogEntity
import com.example.core.database.AutomationRuleEntity
import com.example.core.database.BookmarkEntity
import com.example.core.database.ChatEntity
import com.example.core.database.ContactEntity
import com.example.core.database.DatabaseSeeder
import com.example.core.database.DiscoverChannelEntity
import com.example.core.database.DownloadEntity
import com.example.core.database.FeedPostEntity
import com.example.core.database.FolderEntity
import com.example.core.database.MessageEntity
import com.example.core.database.NotificationEntity
import com.example.core.database.SearchHistoryEntity
import com.example.core.database.TygramDatabase
import com.example.core.preferences.TygramPreferences
import com.example.core.preferences.TygramSettings
import com.example.data.ai.AiRepository
import com.example.data.ai.AiResponse
import com.example.data.telegram.TdLibClient
import com.example.data.telegram.TdLibDiagnostics
import com.example.domain.model.AiToolKind
import com.example.domain.model.TdLibAuthState
import com.example.domain.model.TdLibConnectionState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import java.util.UUID

class TygramRepository(
    private val db: TygramDatabase,
    val preferences: TygramPreferences,
    private val tdLibClient: TdLibClient,
    private val aiRepository: AiRepository,
) {
    val settings: Flow<TygramSettings> = preferences.settingsFlow
    val authState: StateFlow<TdLibAuthState> = tdLibClient.authState
    val connectionState: StateFlow<TdLibConnectionState> = tdLibClient.connectionState
    val tdLibDiagnostics: TdLibDiagnostics get() = tdLibClient.diagnostics

    val accounts: Flow<List<AccountEntity>> = db.accountDao().observeAccounts()
    val allChats: Flow<List<ChatEntity>> = db.chatDao().observeAllChats()
    val recentMessages: Flow<List<MessageEntity>> = db.messageDao().observeRecentMessages()
    val contacts: Flow<List<ContactEntity>> = db.contactDao().observeContacts()
    val feedPosts: Flow<List<FeedPostEntity>> = db.feedPostDao().observeVisiblePosts()
    val allFeedPosts: Flow<List<FeedPostEntity>> = db.feedPostDao().observeAllPosts()
    val discoverChannels: Flow<List<DiscoverChannelEntity>> = db.discoverChannelDao().observeAll()
    val bookmarks: Flow<List<BookmarkEntity>> = db.bookmarkDao().observeAll()
    val folders: Flow<List<FolderEntity>> = db.folderDao().observeAll()
    val automationRules: Flow<List<AutomationRuleEntity>> = db.automationDao().observeRules()
    val automationLogs: Flow<List<AutomationLogEntity>> = db.automationDao().observeLogs()
    val downloads: Flow<List<DownloadEntity>> = db.downloadDao().observeAll()
    val notifications: Flow<List<NotificationEntity>> = db.notificationDao().observeAll()
    val searchHistory: Flow<List<SearchHistoryEntity>> = db.searchHistoryDao().observeHistory()

    fun observeMessages(chatId: String): Flow<List<MessageEntity>> =
        db.messageDao().observeMessagesForChat(chatId)

    fun observeChat(chatId: String): Flow<ChatEntity?> =
        db.chatDao().observeChat(chatId)

    suspend fun bootstrap() {
        DatabaseSeeder.seedIfEmpty(db)
        val current = preferences.settingsFlow.first()
        tdLibClient.initialize(
            activeAccountId = current.activeAccountId,
            alreadyAuthenticated = current.isAuthenticated,
        )
    }

    // Auth & Accounts
    suspend fun submitPhoneNumber(phone: String): Result<Unit> = tdLibClient.submitPhoneNumber(phone)
    suspend fun submitAuthCode(code: String): Result<Unit> = tdLibClient.submitAuthCode(code)
    suspend fun submitTwoFactorPassword(password: String): Result<Unit> = tdLibClient.submitTwoFactorPassword(password)
    fun resetAuthToPhone() = tdLibClient.resetToPhoneEntry()

    suspend fun finishAccountSetup(displayName: String, username: String, phone: String): Result<Unit> {
        val accountId = "acc_primary"
        val res = tdLibClient.completeAccountSetup(displayName, username, accountId)
        if (res.isSuccess) {
            val cleanUser = username.trim().removePrefix("@").ifBlank {
                displayName.trim().lowercase().replace(" ", "_")
            }
            db.accountDao().upsert(
                AccountEntity(
                    id = accountId,
                    displayName = displayName.trim(),
                    username = cleanUser,
                    phoneNumber = phone.ifBlank { "+234 812 345 6789" },
                    isPrimary = true,
                )
            )
            preferences.setActiveAccountId(accountId)
            preferences.setOnboardingCompleted(true)
            preferences.setAuthenticated(true)
        }
        return res
    }

    suspend fun enterWorkspaceQuickly() {
        val current = preferences.settingsFlow.first()
        preferences.setOnboardingCompleted(true)
        preferences.setAuthenticated(true)
        tdLibClient.initialize(current.activeAccountId, alreadyAuthenticated = true)
    }

    suspend fun addAccount(displayName: String, phone: String, username: String) {
        val id = "acc_${UUID.randomUUID().toString().take(8)}"
        db.accountDao().upsert(
            AccountEntity(
                id = id,
                displayName = displayName.trim(),
                username = username.trim().removePrefix("@").ifBlank { "user_${id.takeLast(4)}" },
                phoneNumber = phone.trim(),
                accentHex = 0xFF6C5CE7,
                isPrimary = false,
            )
        )
        // Seed an isolated Saved Messages vault for the new account
        db.chatDao().upsert(
            ChatEntity(
                id = "chat_saved_$id",
                accountId = id,
                title = "Saved Messages",
                handle = "saved",
                kind = "SAVED",
                lastMessagePreview = "Isolated vault for ${displayName.trim()}",
                lastMessageTime = System.currentTimeMillis(),
                isPinned = true,
                accentHex = 0xFF334155,
            )
        )
        switchAccount(id)
    }

    suspend fun switchAccount(accountId: String) {
        preferences.setActiveAccountId(accountId)
        tdLibClient.switchAccount(accountId)
    }

    suspend fun removeAccount(accountId: String) {
        db.chatDao().deleteByAccount(accountId)
        db.accountDao().deleteById(accountId)
        val remaining = db.accountDao().observeAccounts().first()
        val nextId = remaining.firstOrNull()?.id ?: "acc_primary"
        switchAccount(nextId)
    }

    suspend fun logout() {
        preferences.setAuthenticated(false)
        tdLibClient.logout()
    }

    // Chats & Messaging
    suspend fun markChatRead(chatId: String) = db.chatDao().markRead(chatId)
    suspend fun saveDraft(chatId: String, draft: String) = db.chatDao().updateDraft(chatId, draft)

    suspend fun createChat(title: String, kind: String, accountId: String, handle: String = ""): String {
        val id = "chat_${UUID.randomUUID().toString().take(8)}"
        val now = System.currentTimeMillis()
        db.chatDao().upsert(
            ChatEntity(
                id = id,
                accountId = accountId,
                title = title.trim(),
                handle = handle.ifBlank { title.trim().lowercase().replace(" ", "_") },
                kind = kind,
                lastMessagePreview = "Created in Tygram workspace",
                lastMessageTime = now,
                memberCount = if (kind == "GROUP" || kind == "SUPERGROUP") 2 else 0,
            )
        )
        return id
    }

    suspend fun updateChatFlag(
        chatId: String,
        isPinned: Boolean? = null,
        isMuted: Boolean? = null,
        isArchived: Boolean? = null,
        folderIds: String? = null,
        notificationProfile: String? = null,
        localLabel: String? = null,
    ) {
        val existing = db.chatDao().getChatById(chatId) ?: return
        db.chatDao().update(
            existing.copy(
                isPinned = isPinned ?: existing.isPinned,
                isMuted = isMuted ?: existing.isMuted,
                isArchived = isArchived ?: existing.isArchived,
                folderIds = folderIds ?: existing.folderIds,
                customNotificationProfile = notificationProfile ?: existing.customNotificationProfile,
                localLabel = localLabel ?: existing.localLabel,
            )
        )
    }

    suspend fun deleteChat(chatId: String) {
        db.messageDao().deleteByChat(chatId)
        db.chatDao().deleteById(chatId)
    }

    suspend fun sendMessage(
        chatId: String,
        text: String,
        kind: String = "TEXT",
        replyToId: String = "",
        replyToPreview: String = "",
        forwardedFrom: String = "",
        mediaUri: String = "",
        mediaResKey: String = "",
        mediaLabel: String = "",
        mediaDurationSec: Int = 0,
        scheduledFor: Long = 0L,
    ) {
        val now = System.currentTimeMillis()
        val msgId = "msg_${UUID.randomUUID().toString().take(8)}"
        val state = if (scheduledFor > now) "SCHEDULED" else "READ"
        val message = MessageEntity(
            id = msgId,
            chatId = chatId,
            senderName = "You",
            isOutgoing = true,
            text = text.trim(),
            kind = kind,
            mediaUri = mediaUri,
            mediaResKey = mediaResKey,
            mediaLabel = mediaLabel,
            mediaDurationSec = mediaDurationSec,
            timestamp = if (scheduledFor > now) scheduledFor else now,
            deliveryState = state,
            replyToId = replyToId,
            replyToPreview = replyToPreview,
            forwardedFrom = forwardedFrom,
            scheduledFor = scheduledFor,
        )
        db.messageDao().upsert(message)

        val chat = db.chatDao().getChatById(chatId)
        if (chat != null) {
            val preview = when {
                scheduledFor > now -> "Scheduled: ${text.trim()}"
                kind == "IMAGE" -> "Photo" + if (text.isNotBlank()) " · ${text.trim()}" else ""
                kind == "VOICE" -> "Voice message (${mediaDurationSec}s)"
                else -> text.trim()
            }
            db.chatDao().update(
                chat.copy(
                    lastMessagePreview = preview,
                    lastMessageTime = now,
                    draftText = "",
                )
            )
            evaluateAutomationRules(chat, message)
        }
    }

    suspend fun editMessage(messageId: String, newText: String) {
        val existing = db.messageDao().getById(messageId) ?: return
        db.messageDao().upsert(existing.copy(text = newText.trim(), isEdited = true))
    }

    suspend fun sendScheduledNow(messageId: String) {
        val existing = db.messageDao().getById(messageId) ?: return
        val now = System.currentTimeMillis()
        val updated = existing.copy(
            deliveryState = "READ",
            scheduledFor = 0L,
            timestamp = now,
        )
        db.messageDao().upsert(updated)
        val chat = db.chatDao().getChatById(existing.chatId)
        if (chat != null) {
            val preview = when (updated.kind) {
                "IMAGE" -> "Photo" + if (updated.text.isNotBlank()) " · ${updated.text}" else ""
                "VOICE" -> "Voice message (${updated.mediaDurationSec}s)"
                else -> updated.text
            }
            db.chatDao().update(
                chat.copy(
                    lastMessagePreview = preview,
                    lastMessageTime = now,
                )
            )
            evaluateAutomationRules(chat, updated)
        }
    }

    suspend fun deleteMessage(messageId: String) {
        db.messageDao().deleteById(messageId)
    }

    suspend fun toggleMessagePin(messageId: String) {
        val existing = db.messageDao().getById(messageId) ?: return
        val newPinned = !existing.isPinned
        db.messageDao().upsert(existing.copy(isPinned = newPinned))
        val chat = db.chatDao().getChatById(existing.chatId)
        if (chat != null) {
            db.chatDao().update(chat.copy(pinnedBanner = if (newPinned) existing.text else ""))
        }
    }

    suspend fun toggleMessageBookmark(message: MessageEntity, chatTitle: String) {
        val nowBookmarked = !message.isBookmarked
        db.messageDao().upsert(message.copy(isBookmarked = nowBookmarked))
        if (nowBookmarked) {
            db.bookmarkDao().upsert(
                BookmarkEntity(
                    id = "bm_msg_${message.id}",
                    title = chatTitle,
                    content = message.text.ifBlank { message.mediaLabel },
                    sourceType = "Message",
                    sourceRef = "tygram://chat/${message.chatId}",
                    collectionName = "Saved Messages",
                    tagsCsv = "chat",
                    mediaResKey = message.mediaResKey,
                )
            )
        } else {
            db.bookmarkDao().deleteById("bm_msg_${message.id}")
        }
    }

    suspend fun toggleReaction(messageId: String, emoji: String) {
        val existing = db.messageDao().getById(messageId) ?: return
        val map = existing.reactionsCsv
            .split(",")
            .filter { it.contains(":") }
            .associate {
                val (e, c) = it.split(":", limit = 2)
                e to (c.toIntOrNull() ?: 1)
            }
            .toMutableMap()
        val current = map[emoji] ?: 0
        map[emoji] = if (current >= 1 && existing.isOutgoing) current - 1 else current + 1
        if ((map[emoji] ?: 0) <= 0) map.remove(emoji)
        val csv = map.entries.joinToString(",") { "${it.key}:${it.value}" }
        db.messageDao().upsert(existing.copy(reactionsCsv = csv))
    }

    suspend fun votePoll(messageId: String, optionIndex: Int) {
        val existing = db.messageDao().getById(messageId) ?: return
        db.messageDao().upsert(existing.copy(pollSelectedIndex = optionIndex))
    }

    suspend fun saveMessageTranslation(messageId: String, translated: String) {
        val existing = db.messageDao().getById(messageId) ?: return
        db.messageDao().upsert(existing.copy(translatedText = translated))
    }

    suspend fun forwardMessage(message: MessageEntity, targetChatId: String) {
        sendMessage(
            chatId = targetChatId,
            text = message.text,
            kind = message.kind,
            forwardedFrom = message.senderName,
            mediaResKey = message.mediaResKey,
            mediaLabel = message.mediaLabel,
            mediaDurationSec = message.mediaDurationSec,
        )
    }

    // Contacts
    suspend fun addContact(name: String, phone: String, username: String, accountId: String): String {
        val contactId = "c_${UUID.randomUUID().toString().take(8)}"
        val chatId = createChat(name, "PRIVATE", accountId, username)
        db.contactDao().upsert(
            ContactEntity(
                id = contactId,
                displayName = name.trim(),
                username = username.trim().let { if (it.isBlank()) "" else if (it.startsWith("@")) it else "@$it" },
                phoneNumber = phone.trim(),
                statusText = "Available on Tygram",
                isOnline = true,
                linkedChatId = chatId,
            )
        )
        return chatId
    }

    // Social Feed
    suspend fun togglePostLike(postId: String) {
        val post = db.feedPostDao().getById(postId) ?: return
        val next = !post.isLikedByMe
        db.feedPostDao().upsert(
            post.copy(
                isLikedByMe = next,
                localLikeCount = (post.localLikeCount + if (next) 1 else -1).coerceAtLeast(0),
            )
        )
    }

    suspend fun togglePostRepost(postId: String) {
        val post = db.feedPostDao().getById(postId) ?: return
        val next = !post.isRepostedByMe
        db.feedPostDao().upsert(
            post.copy(
                isRepostedByMe = next,
                localRepostCount = (post.localRepostCount + if (next) 1 else -1).coerceAtLeast(0),
            )
        )
    }

    suspend fun togglePostBookmark(post: FeedPostEntity) {
        val next = !post.isSavedByMe
        db.feedPostDao().upsert(post.copy(isSavedByMe = next))
        if (next) {
            db.bookmarkDao().upsert(
                BookmarkEntity(
                    id = "bm_post_${post.id}",
                    title = post.channelName,
                    content = post.body,
                    sourceType = "Channel Post",
                    sourceRef = post.originalPostRef.ifBlank { "tygram://post/${post.id}" },
                    collectionName = "Feed Saved",
                    tagsCsv = post.category.lowercase(),
                    mediaResKey = post.mediaResKey,
                )
            )
        } else {
            db.bookmarkDao().deleteById("bm_post_${post.id}")
        }
    }

    suspend fun hidePost(postId: String) {
        val post = db.feedPostDao().getById(postId) ?: return
        db.feedPostDao().upsert(post.copy(isHidden = true))
    }

    suspend fun hideChannel(channelHandle: String) {
        db.feedPostDao().hideChannelPosts(channelHandle)
        preferences.toggleHiddenChannel(channelHandle, true)
    }

    suspend fun unhideChannel(channelHandle: String) {
        db.feedPostDao().unhideChannelPosts(channelHandle)
        preferences.toggleHiddenChannel(channelHandle, false)
    }

    suspend fun publishLocalChannelPost(channelName: String, body: String, category: String, mediaKind: String) {
        val now = System.currentTimeMillis()
        val id = "fp_${UUID.randomUUID().toString().take(8)}"
        val handle = "@${channelName.trim().lowercase().replace(" ", "")}"
        db.feedPostDao().upsert(
            FeedPostEntity(
                id = id,
                channelId = "local_pub",
                channelName = channelName.trim().ifBlank { "Tygram Notes" },
                channelHandle = handle,
                isVerified = true,
                isFollowing = true,
                category = category,
                body = body.trim(),
                mediaKind = mediaKind,
                mediaResKey = when (mediaKind) {
                    "IMAGE" -> "kmp"
                    "VIDEO" -> "workspace"
                    else -> ""
                },
                mediaDurationSec = if (mediaKind == "VIDEO") 28 else 0,
                timestamp = now,
                localLikeCount = 1,
                isLikedByMe = true,
                originalPostRef = "tygram://post/$id",
            )
        )
    }

    // Channel Discovery
    suspend fun toggleJoinChannel(channel: DiscoverChannelEntity, activeAccountId: String) {
        val nextJoined = !channel.isJoined
        db.discoverChannelDao().setJoined(channel.id, nextJoined)
        db.feedPostDao().setChannelFollowing(channel.handle, nextJoined)
        if (nextJoined) {
            db.chatDao().upsert(
                ChatEntity(
                    id = "ch_${channel.id}",
                    accountId = activeAccountId,
                    title = channel.title,
                    handle = channel.handle,
                    kind = "CHANNEL",
                    lastMessagePreview = channel.samplePreview.ifBlank { channel.description },
                    lastMessageTime = System.currentTimeMillis(),
                    isVerified = channel.isVerified,
                    accentHex = channel.accentHex,
                )
            )
        } else {
            db.chatDao().deleteById("ch_${channel.id}")
        }
    }

    suspend fun toggleSaveChannel(channel: DiscoverChannelEntity) {
        val next = !channel.isSaved
        db.discoverChannelDao().setSaved(channel.id, next)
        if (next) {
            db.bookmarkDao().upsert(
                BookmarkEntity(
                    id = "bm_ch_${channel.id}",
                    title = channel.title,
                    content = channel.description,
                    sourceType = "Channel",
                    sourceRef = "tygram://channel/${channel.handle}",
                    collectionName = "Channels",
                    tagsCsv = channel.category.lowercase(),
                )
            )
        } else {
            db.bookmarkDao().deleteById("bm_ch_${channel.id}")
        }
    }

    // Bookmarks & Folders
    suspend fun addBookmark(title: String, content: String, collection: String, tagsCsv: String, note: String) {
        db.bookmarkDao().upsert(
            BookmarkEntity(
                id = "bm_${UUID.randomUUID().toString().take(8)}",
                title = title.trim(),
                content = content.trim(),
                sourceType = "Note",
                sourceRef = "tygram://local/note",
                collectionName = collection.trim().ifBlank { "Reading List" },
                tagsCsv = tagsCsv.trim(),
                note = note.trim(),
            )
        )
    }

    suspend fun deleteBookmark(id: String) = db.bookmarkDao().deleteById(id)

    suspend fun addFolder(name: String, filterKind: String) {
        val id = "fld_${UUID.randomUUID().toString().take(8)}"
        db.folderDao().upsert(
            FolderEntity(id = id, name = name.trim(), filterKind = filterKind, sortOrder = 10)
        )
    }

    suspend fun deleteFolder(id: String) = db.folderDao().deleteById(id)

    // Automation Engine
    suspend fun saveAutomationRule(rule: AutomationRuleEntity) = db.automationDao().upsertRule(rule)
    suspend fun deleteAutomationRule(id: String) = db.automationDao().deleteRuleById(id)
    suspend fun clearAutomationLogs() = db.automationDao().clearLogs()

    private suspend fun evaluateAutomationRules(chat: ChatEntity, message: MessageEntity) {
        val rules = db.automationDao().observeRules().first().filter { it.isEnabled }
        val now = System.currentTimeMillis()
        for (rule in rules) {
            val matched = when (rule.triggerType) {
                "KEYWORD_CONTAINS" -> rule.triggerValue.isNotBlank() &&
                    message.text.contains(rule.triggerValue, ignoreCase = true)
                "MESSAGE_FROM_CHAT" -> chat.title.contains(rule.triggerValue, ignoreCase = true) ||
                    chat.handle.contains(rule.triggerValue, ignoreCase = true)
                "FILE_TYPE_RECEIVED" -> message.kind.equals(rule.triggerValue, ignoreCase = true) ||
                    message.mediaLabel.contains(rule.triggerValue, ignoreCase = true)
                "CHAT_MUTED" -> chat.isMuted
                else -> false
            }
            if (!matched) continue

            val summary = when (rule.actionType) {
                "SAVE_TO_BOOKMARKS" -> {
                    db.bookmarkDao().upsert(
                        BookmarkEntity(
                            id = "bm_auto_${message.id}_${rule.id}",
                            title = "Auto: ${chat.title}",
                            content = message.text,
                            sourceType = "Message",
                            sourceRef = "tygram://chat/${chat.id}",
                            collectionName = rule.actionValue.ifBlank { "Automated" },
                            tagsCsv = "automation",
                        )
                    )
                    "Saved message from ${chat.title} → ${rule.actionValue.ifBlank { "Automated" }}"
                }
                "APPLY_LABEL" -> {
                    db.chatDao().update(chat.copy(localLabel = rule.actionValue.ifBlank { "Labeled" }))
                    "Applied label '${rule.actionValue}' to ${chat.title}"
                }
                "CREATE_REMINDER" -> {
                    db.notificationDao().upsert(
                        NotificationEntity(
                            id = "n_auto_${UUID.randomUUID().toString().take(8)}",
                            title = "Reminder: ${rule.name}",
                            body = message.text.take(100),
                            category = "SYSTEM",
                            targetType = "CHAT",
                            targetId = chat.id,
                            timestamp = now,
                        )
                    )
                    "Created reminder notification for ${chat.title}"
                }
                "EXCLUDE_FROM_FEED" -> {
                    if (chat.handle.startsWith("@")) {
                        preferences.toggleHiddenChannel(chat.handle, true)
                    }
                    "Excluded ${chat.handle.ifBlank { chat.title }} from Feed"
                }
                else -> "Tagged item for ${rule.actionValue.ifBlank { "Downloads" }}"
            }

            db.automationDao().upsertRule(
                rule.copy(executionCount = rule.executionCount + 1, lastTriggeredAt = now)
            )
            db.automationDao().insertLog(
                AutomationLogEntity(
                    id = "log_${UUID.randomUUID().toString().take(8)}",
                    ruleId = rule.id,
                    ruleName = rule.name,
                    summary = summary,
                    timestamp = now,
                )
            )
        }
    }

    // Downloads
    suspend fun enqueueDownload(fileName: String, fileType: String, sourceTitle: String, totalBytes: Long, mediaResKey: String = "") {
        val id = "dl_${UUID.randomUUID().toString().take(8)}"
        db.downloadDao().upsert(
            DownloadEntity(
                id = id,
                fileName = fileName,
                fileType = fileType,
                sourceTitle = sourceTitle,
                totalBytes = totalBytes,
                downloadedBytes = 0L,
                status = "ACTIVE",
                mediaResKey = mediaResKey,
            )
        )
    }

    suspend fun updateDownload(download: DownloadEntity) = db.downloadDao().upsert(download)
    suspend fun deleteDownload(id: String) = db.downloadDao().deleteById(id)

    // Notifications & Search History
    suspend fun markNotificationRead(id: String) = db.notificationDao().markRead(id)
    suspend fun markAllNotificationsRead() = db.notificationDao().markAllRead()
    suspend fun recordSearch(query: String) {
        val clean = query.trim()
        if (clean.isNotEmpty()) db.searchHistoryDao().upsert(SearchHistoryEntity(clean))
    }
    suspend fun deleteSearchHistory(query: String) = db.searchHistoryDao().delete(query)
    suspend fun clearSearchHistory() = db.searchHistoryDao().clear()

    // AI Assistant
    suspend fun runAiTool(tool: AiToolKind, input: String, targetLanguage: String = "English"): AiResponse =
        aiRepository.runTool(tool, input, targetLanguage)

    fun streamAiTool(tool: AiToolKind, input: String, targetLanguage: String = "English"): Flow<String> =
        aiRepository.streamTool(tool, input, targetLanguage)

    // Data cleanup
    suspend fun clearLocalDataAndReset() {
        db.clearAllTables()
        preferences.clearAll()
        DatabaseSeeder.seedIfEmpty(db)
        tdLibClient.initialize("acc_primary", alreadyAuthenticated = false)
    }
}
