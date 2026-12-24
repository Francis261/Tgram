package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.database.AccountEntity
import com.example.core.database.AutomationLogEntity
import com.example.core.database.AutomationRuleEntity
import com.example.core.database.BookmarkEntity
import com.example.core.database.ChatEntity
import com.example.core.database.ContactEntity
import com.example.core.database.DiscoverChannelEntity
import com.example.core.database.DownloadEntity
import com.example.core.database.FeedPostEntity
import com.example.core.database.FolderEntity
import com.example.core.database.MessageEntity
import com.example.core.database.NotificationEntity
import com.example.core.database.SearchHistoryEntity
import com.example.core.preferences.TygramSettings
import com.example.core.security.SecurityManager
import com.example.data.ai.AiResponse
import com.example.data.ai.FIREBASE_AI_NOTICE
import com.example.data.repository.TygramRepository
import com.example.data.telegram.TdLibDiagnostics
import com.example.domain.model.AiToolKind
import com.example.domain.model.DownloadStatus
import com.example.domain.model.TdLibAuthState
import com.example.domain.model.TdLibConnectionState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(
        val tool: AiToolKind,
        val partialOutput: String,
        val notice: String = FIREBASE_AI_NOTICE,
    ) : AiUiState
    data class Success(val response: AiResponse) : AiUiState
    data class Error(val message: String) : AiUiState
}

class TygramViewModel(
    private val repository: TygramRepository,
) : ViewModel() {

    val settings: StateFlow<TygramSettings> = repository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TygramSettings(),
    )

    val authState: StateFlow<TdLibAuthState> = repository.authState
    val connectionState: StateFlow<TdLibConnectionState> = repository.connectionState
    val tdLibDiagnostics: TdLibDiagnostics get() = repository.tdLibDiagnostics

    val accounts: StateFlow<List<AccountEntity>> = repository.accounts.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val activeAccount: StateFlow<AccountEntity?> = combine(accounts, settings) { list, s ->
        list.find { it.id == s.activeAccountId } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allChats: StateFlow<List<ChatEntity>> = repository.allChats.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val visibleChats: StateFlow<List<ChatEntity>> = combine(allChats, settings) { chats, s ->
        if (s.unifiedInbox) chats else chats.filter { it.accountId == s.activeAccountId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentMessages: StateFlow<List<MessageEntity>> = repository.recentMessages.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val contacts: StateFlow<List<ContactEntity>> = repository.contacts.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val feedPosts: StateFlow<List<FeedPostEntity>> = repository.feedPosts.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val discoverChannels: StateFlow<List<DiscoverChannelEntity>> = repository.discoverChannels.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val bookmarks: StateFlow<List<BookmarkEntity>> = repository.bookmarks.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val folders: StateFlow<List<FolderEntity>> = repository.folders.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val automationRules: StateFlow<List<AutomationRuleEntity>> = repository.automationRules.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val automationLogs: StateFlow<List<AutomationLogEntity>> = repository.automationLogs.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val downloads: StateFlow<List<DownloadEntity>> = repository.downloads.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val notifications: StateFlow<List<NotificationEntity>> = repository.notifications.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val searchHistory: StateFlow<List<SearchHistoryEntity>> = repository.searchHistory.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    private val _isAppReady = MutableStateFlow(false)
    val isAppReady: StateFlow<Boolean> = _isAppReady.asStateFlow()

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val activeDownloadJobs = mutableMapOf<String, Job>()
    private var activeAiJob: Job? = null

    init {
        viewModelScope.launch {
            repository.bootstrap()
            delay(650L) // Brief crisp splash reveal
            _isAppReady.value = true
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun observeMessages(chatId: String): Flow<List<MessageEntity>> =
        repository.observeMessages(chatId)

    fun observeChat(chatId: String): Flow<ChatEntity?> =
        repository.observeChat(chatId)

    // Auth Actions
    fun clearAuthError() {
        _authError.value = null
    }

    fun submitPhone(phone: String) {
        viewModelScope.launch {
            _authError.value = null
            repository.submitPhoneNumber(phone).onFailure {
                _authError.value = it.message ?: "Invalid phone number"
            }
        }
    }

    fun submitCode(code: String) {
        viewModelScope.launch {
            _authError.value = null
            repository.submitAuthCode(code).onFailure {
                _authError.value = it.message ?: "Invalid code"
            }
        }
    }

    fun submitTwoFactor(password: String) {
        viewModelScope.launch {
            _authError.value = null
            repository.submitTwoFactorPassword(password).onFailure {
                _authError.value = it.message ?: "Invalid password"
            }
        }
    }

    fun finishSetup(displayName: String, username: String, phone: String) {
        viewModelScope.launch {
            _authError.value = null
            repository.finishAccountSetup(displayName, username, phone).onFailure {
                _authError.value = it.message ?: "Could not finish account setup"
            }
        }
    }

    fun skipToWorkspace() {
        viewModelScope.launch {
            repository.enterWorkspaceQuickly()
        }
    }

    fun resetAuthToPhone() {
        _authError.value = null
        repository.resetAuthToPhone()
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _isUnlocked.value = false
        }
    }

    // App Lock
    fun unlockWithPin(pin: String): Boolean {
        val s = settings.value
        val ok = SecurityManager.verifyPin(pin, s.pinSalt, s.pinHash)
        if (ok) _isUnlocked.value = true
        return ok
    }

    fun markUnlocked() {
        _isUnlocked.value = true
    }

    fun enablePinLock(pin: String) {
        viewModelScope.launch {
            val salt = SecurityManager.generateSalt()
            val hash = SecurityManager.hashPin(pin, salt)
            repository.preferences.setAppLock(enabled = true, salt = salt, hash = hash)
            _isUnlocked.value = true
            showMessage("PIN app lock enabled")
        }
    }

    fun disablePinLock() {
        viewModelScope.launch {
            repository.preferences.setAppLock(enabled = false)
            _isUnlocked.value = true
            showMessage("App lock disabled")
        }
    }

    // Accounts
    fun addAccount(displayName: String, phone: String, username: String) {
        viewModelScope.launch {
            repository.addAccount(displayName, phone, username)
            showMessage("Switched to $displayName")
        }
    }

    fun switchAccount(accountId: String) {
        viewModelScope.launch {
            repository.switchAccount(accountId)
        }
    }

    fun removeAccount(accountId: String) {
        viewModelScope.launch {
            repository.removeAccount(accountId)
            showMessage("Account removed")
        }
    }

    // Chats & Messages
    fun markChatRead(chatId: String) {
        viewModelScope.launch { repository.markChatRead(chatId) }
    }

    fun saveDraft(chatId: String, draft: String) {
        viewModelScope.launch { repository.saveDraft(chatId, draft) }
    }

    fun createChat(title: String, kind: String, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val id = repository.createChat(title, kind, settings.value.activeAccountId)
            onCreated(id)
        }
    }

    fun togglePinChat(chat: ChatEntity) {
        viewModelScope.launch {
            repository.updateChatFlag(chat.id, isPinned = !chat.isPinned)
        }
    }

    fun toggleMuteChat(chat: ChatEntity) {
        viewModelScope.launch {
            repository.updateChatFlag(chat.id, isMuted = !chat.isMuted)
            showMessage(if (chat.isMuted) "Unmuted ${chat.title}" else "Muted ${chat.title}")
        }
    }

    fun toggleArchiveChat(chat: ChatEntity) {
        viewModelScope.launch {
            repository.updateChatFlag(chat.id, isArchived = !chat.isArchived)
            showMessage(if (chat.isArchived) "Unarchived ${chat.title}" else "Archived ${chat.title}")
        }
    }

    fun toggleChatFolder(chat: ChatEntity, folderId: String) {
        viewModelScope.launch {
            val ids = chat.folderIds.split(",").filter { it.isNotBlank() }.toMutableSet()
            if (ids.contains(folderId)) ids.remove(folderId) else ids.add(folderId)
            repository.updateChatFlag(chat.id, folderIds = ids.joinToString(","))
        }
    }

    fun updateChatNotificationProfile(chatId: String, profile: String) {
        viewModelScope.launch {
            repository.updateChatFlag(chatId, notificationProfile = profile)
            showMessage("Notification profile: $profile")
        }
    }

    fun deleteChat(chatId: String) {
        viewModelScope.launch {
            repository.deleteChat(chatId)
            showMessage("Chat removed")
        }
    }

    fun sendMessage(
        chatId: String,
        text: String,
        kind: String = "TEXT",
        replyToId: String = "",
        replyToPreview: String = "",
        mediaUri: String = "",
        mediaLabel: String = "",
        mediaDurationSec: Int = 0,
        scheduledFor: Long = 0L,
    ) {
        viewModelScope.launch {
            repository.sendMessage(
                chatId = chatId,
                text = text,
                kind = kind,
                replyToId = replyToId,
                replyToPreview = replyToPreview,
                mediaUri = mediaUri,
                mediaLabel = mediaLabel,
                mediaDurationSec = mediaDurationSec,
                scheduledFor = scheduledFor,
            )
            if (scheduledFor > System.currentTimeMillis()) {
                showMessage("Message scheduled in local queue")
            }
        }
    }

    fun editMessage(messageId: String, newText: String) {
        viewModelScope.launch { repository.editMessage(messageId, newText) }
    }

    fun sendScheduledNow(messageId: String) {
        viewModelScope.launch {
            repository.sendScheduledNow(messageId)
            showMessage("Scheduled message sent")
        }
    }

    fun deleteMessage(messageId: String) {
        viewModelScope.launch { repository.deleteMessage(messageId) }
    }

    fun toggleMessagePin(messageId: String) {
        viewModelScope.launch { repository.toggleMessagePin(messageId) }
    }

    fun toggleMessageBookmark(message: MessageEntity, chatTitle: String) {
        viewModelScope.launch {
            repository.toggleMessageBookmark(message, chatTitle)
            showMessage(if (message.isBookmarked) "Removed from Bookmarks" else "Saved to local Bookmarks")
        }
    }

    fun toggleReaction(messageId: String, emoji: String) {
        viewModelScope.launch { repository.toggleReaction(messageId, emoji) }
    }

    fun votePoll(messageId: String, optionIndex: Int) {
        viewModelScope.launch { repository.votePoll(messageId, optionIndex) }
    }

    fun forwardMessage(message: MessageEntity, targetChatId: String, targetTitle: String) {
        viewModelScope.launch {
            repository.forwardMessage(message, targetChatId)
            showMessage("Forwarded to $targetTitle")
        }
    }

    fun translateMessagePreview(message: MessageEntity) {
        viewModelScope.launch {
            try {
                val res = repository.runAiTool(AiToolKind.TRANSLATE, message.text, settings.value.languageLabel)
                repository.saveMessageTranslation(message.id, res.output)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                showMessage(e.localizedMessage ?: "Translation failed")
            }
        }
    }

    // Contacts
    fun addContact(name: String, phone: String, username: String, onOpenChat: (String) -> Unit) {
        viewModelScope.launch {
            val chatId = repository.addContact(name, phone, username, settings.value.activeAccountId)
            onOpenChat(chatId)
        }
    }

    // Social Feed
    fun togglePostLike(postId: String) {
        viewModelScope.launch { repository.togglePostLike(postId) }
    }

    fun togglePostRepost(postId: String) {
        viewModelScope.launch { repository.togglePostRepost(postId) }
    }

    fun togglePostBookmark(post: FeedPostEntity) {
        viewModelScope.launch {
            repository.togglePostBookmark(post)
            showMessage(if (post.isSavedByMe) "Removed from local Saved" else "Saved to local Bookmarks")
        }
    }

    fun hidePost(postId: String) {
        viewModelScope.launch {
            repository.hidePost(postId)
            showMessage("Post hidden from Feed")
        }
    }

    fun hideChannel(channelHandle: String) {
        viewModelScope.launch {
            repository.hideChannel(channelHandle)
            showMessage("Muted $channelHandle in Feed")
        }
    }

    fun unhideChannel(channelHandle: String) {
        viewModelScope.launch {
            repository.unhideChannel(channelHandle)
            showMessage("Restored $channelHandle to Feed")
        }
    }

    fun publishLocalPost(channelName: String, body: String, category: String, mediaKind: String) {
        viewModelScope.launch {
            repository.publishLocalChannelPost(channelName, body, category, mediaKind)
            showMessage("Published to local Feed")
        }
    }

    // Discovery
    fun toggleJoinChannel(channel: DiscoverChannelEntity) {
        viewModelScope.launch {
            repository.toggleJoinChannel(channel, settings.value.activeAccountId)
            showMessage(if (channel.isJoined) "Left ${channel.title}" else "Joined ${channel.title}")
        }
    }

    fun toggleSaveChannel(channel: DiscoverChannelEntity) {
        viewModelScope.launch {
            repository.toggleSaveChannel(channel)
            showMessage(if (channel.isSaved) "Removed channel bookmark" else "Saved to Library")
        }
    }

    // Bookmarks & Folders
    fun addBookmark(title: String, content: String, collection: String, tags: String, note: String) {
        viewModelScope.launch {
            repository.addBookmark(title, content, collection, tags, note)
            showMessage("Saved to Library")
        }
    }

    fun deleteBookmark(id: String) {
        viewModelScope.launch { repository.deleteBookmark(id) }
    }

    fun addFolder(name: String, kind: String) {
        viewModelScope.launch {
            repository.addFolder(name, kind)
            showMessage("Created folder '$name'")
        }
    }

    fun deleteFolder(id: String) {
        viewModelScope.launch { repository.deleteFolder(id) }
    }

    // Automation
    fun saveAutomationRule(rule: AutomationRuleEntity) {
        viewModelScope.launch {
            repository.saveAutomationRule(rule)
            showMessage("Saved rule '${rule.name}'")
        }
    }

    fun toggleAutomationRule(rule: AutomationRuleEntity) {
        viewModelScope.launch {
            repository.saveAutomationRule(rule.copy(isEnabled = !rule.isEnabled))
        }
    }

    fun deleteAutomationRule(id: String) {
        viewModelScope.launch { repository.deleteAutomationRule(id) }
    }

    fun clearAutomationLogs() {
        viewModelScope.launch { repository.clearAutomationLogs() }
    }

    // Downloads
    fun startDownload(fileName: String, fileType: String, sourceTitle: String, totalBytes: Long, mediaResKey: String = "") {
        viewModelScope.launch {
            repository.enqueueDownload(fileName, fileType, sourceTitle, totalBytes, mediaResKey)
            showMessage("Added to Downloads")
        }
    }

    fun toggleDownloadPauseResume(download: DownloadEntity) {
        if (download.status == DownloadStatus.ACTIVE.name) {
            activeDownloadJobs[download.id]?.cancel()
            viewModelScope.launch {
                repository.updateDownload(download.copy(status = DownloadStatus.PAUSED.name, updatedAt = System.currentTimeMillis()))
            }
        } else {
            val active = download.copy(status = DownloadStatus.ACTIVE.name, updatedAt = System.currentTimeMillis())
            viewModelScope.launch {
                repository.updateDownload(active)
                runDownloadProgress(active)
            }
        }
    }

    private fun runDownloadProgress(download: DownloadEntity) {
        activeDownloadJobs[download.id]?.cancel()
        activeDownloadJobs[download.id] = viewModelScope.launch {
            var current = download.downloadedBytes
            val step = (download.totalBytes / 8L).coerceAtLeast(250_000L)
            while (current < download.totalBytes) {
                delay(350L)
                current = (current + step).coerceAtMost(download.totalBytes)
                val status = if (current >= download.totalBytes) {
                    DownloadStatus.COMPLETED.name
                } else {
                    DownloadStatus.ACTIVE.name
                }
                repository.updateDownload(
                    download.copy(
                        downloadedBytes = current,
                        status = status,
                        updatedAt = System.currentTimeMillis(),
                    )
                )
            }
        }
    }

    fun deleteDownload(id: String) {
        activeDownloadJobs[id]?.cancel()
        viewModelScope.launch { repository.deleteDownload(id) }
    }

    // Notifications & Search
    fun markNotificationRead(id: String) {
        viewModelScope.launch { repository.markNotificationRead(id) }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch { repository.markAllNotificationsRead() }
    }

    fun recordSearch(query: String) {
        viewModelScope.launch { repository.recordSearch(query) }
    }

    fun deleteSearchHistory(query: String) {
        viewModelScope.launch { repository.deleteSearchHistory(query) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { repository.clearSearchHistory() }
    }

    // AI Assistant
    fun runAiTool(tool: AiToolKind, input: String, targetLanguage: String = "Spanish") {
        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            _aiState.value = AiUiState.Loading
            val buffer = StringBuilder()
            try {
                repository.streamAiTool(tool, input, targetLanguage).collect { chunk ->
                    if (chunk.isNotEmpty()) {
                        buffer.append(chunk)
                        _aiState.value = AiUiState.Streaming(
                            tool = tool,
                            partialOutput = buffer.toString(),
                        )
                    }
                }
                val finalOutput = buffer.toString().trim()
                if (finalOutput.isBlank()) {
                    _aiState.value = AiUiState.Error("Model returned an empty response.")
                } else {
                    _aiState.value = AiUiState.Success(AiResponse(tool = tool, output = finalOutput))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _aiState.value = AiUiState.Error(e.localizedMessage ?: "AI request failed")
            }
        }
    }

    fun cancelAiGeneration() {
        val current = _aiState.value
        activeAiJob?.cancel()
        activeAiJob = null
        _aiState.value = if (current is AiUiState.Streaming && current.partialOutput.isNotBlank()) {
            AiUiState.Success(
                AiResponse(
                    tool = current.tool,
                    output = current.partialOutput.trim(),
                    notice = "Stopped early · generated with Gemini via Firebase AI Logic.",
                )
            )
        } else {
            AiUiState.Idle
        }
    }

    fun resetAiState() {
        activeAiJob?.cancel()
        activeAiJob = null
        _aiState.value = AiUiState.Idle
    }

    // Settings Preferences
    fun setDarkTheme(dark: Boolean) { viewModelScope.launch { repository.preferences.setDarkTheme(dark) } }
    fun setCompactChatList(compact: Boolean) { viewModelScope.launch { repository.preferences.setCompactChatList(compact) } }
    fun setUnifiedInbox(enabled: Boolean) { viewModelScope.launch { repository.preferences.setUnifiedInbox(enabled) } }
    fun setBiometricEnabled(enabled: Boolean) { viewModelScope.launch { repository.preferences.setBiometricEnabled(enabled) } }
    fun setScreenshotProtection(enabled: Boolean) { viewModelScope.launch { repository.preferences.setScreenshotProtection(enabled) } }
    fun setHideSensitivePreviews(enabled: Boolean) { viewModelScope.launch { repository.preferences.setHideSensitivePreviews(enabled) } }
    fun setNotificationsEnabled(enabled: Boolean) { viewModelScope.launch { repository.preferences.setNotificationsEnabled(enabled) } }
    fun setFeedNotificationsEnabled(enabled: Boolean) { viewModelScope.launch { repository.preferences.setFeedNotificationsEnabled(enabled) } }
    fun setNotificationProfile(profile: String) { viewModelScope.launch { repository.preferences.setNotificationProfile(profile) } }
    fun setAiEnabled(enabled: Boolean) { viewModelScope.launch { repository.preferences.setAiEnabled(enabled) } }
    fun setAiConsentGranted(granted: Boolean) { viewModelScope.launch { repository.preferences.setAiConsentGranted(granted) } }
    fun setFeedSortMode(mode: String) { viewModelScope.launch { repository.preferences.setFeedSortMode(mode) } }
    fun setFeedExcludeMuted(exclude: Boolean) { viewModelScope.launch { repository.preferences.setFeedExcludeMuted(exclude) } }
    fun toggleMutedKeyword(keyword: String, add: Boolean) { viewModelScope.launch { repository.preferences.toggleMutedKeyword(keyword, add) } }
    fun setLanguageLabel(lang: String) { viewModelScope.launch { repository.preferences.setLanguageLabel(lang) } }
    fun setChatWallpaperStyle(style: String) { viewModelScope.launch { repository.preferences.setChatWallpaperStyle(style) } }

    fun clearLocalDataAndReset() {
        viewModelScope.launch {
            repository.clearLocalDataAndReset()
            _isUnlocked.value = false
            showMessage("Local data cleared")
        }
    }

    class Factory(private val repository: TygramRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TygramViewModel(repository) as T
        }
    }
}
