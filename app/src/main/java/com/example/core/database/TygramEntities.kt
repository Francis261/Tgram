package com.example.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val username: String,
    val phoneNumber: String,
    val bio: String = "",
    val accentHex: Long = 0xFF3B82F6,
    val isPrimary: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "chats")
data class ChatEntity(
    @PrimaryKey val id: String,
    val accountId: String,
    val title: String,
    val handle: String,
    val kind: String, // ChatKind name
    val lastMessagePreview: String,
    val lastMessageTime: Long,
    val unreadCount: Int = 0,
    val isPinned: Boolean = false,
    val isMuted: Boolean = false,
    val isArchived: Boolean = false,
    val isVerified: Boolean = false,
    val isOfficial: Boolean = false,
    val isOnline: Boolean = false,
    val isTyping: Boolean = false,
    val isSecretInfo: Boolean = false, // Always false for ordinary cloud chats
    val memberCount: Int = 0,
    val draftText: String = "",
    val pinnedBanner: String = "",
    val folderIds: String = "", // comma-separated folder ids
    val customNotificationProfile: String = "Default",
    val localLabel: String = "",
    val accentHex: Long = 0xFF2563EB,
)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey val id: String,
    val chatId: String,
    val senderName: String,
    val isOutgoing: Boolean,
    val text: String,
    val kind: String = "TEXT", // MessageKind name
    val mediaResKey: String = "", // drawable key e.g. "kmp", "workspace", "network"
    val mediaUri: String = "", // optional user-picked Photo Picker URI
    val mediaLabel: String = "",
    val mediaDurationSec: Int = 0,
    val mediaSizeBytes: Long = 0L,
    val timestamp: Long,
    val deliveryState: String = "READ", // DeliveryState name
    val replyToId: String = "",
    val replyToPreview: String = "",
    val forwardedFrom: String = "",
    val reactionsCsv: String = "", // e.g. "👍:3,❤️:5"
    val isEdited: Boolean = false,
    val isPinned: Boolean = false,
    val isBookmarked: Boolean = false,
    val translatedText: String = "",
    val scheduledFor: Long = 0L,
    val pollQuestion: String = "",
    val pollOptionsCsv: String = "", // pipe-separated
    val pollSelectedIndex: Int = -1,
)

@Entity(tableName = "contacts")
data class ContactEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val username: String,
    val phoneNumber: String,
    val statusText: String,
    val isOnline: Boolean = false,
    val isVerified: Boolean = false,
    val accentHex: Long = 0xFF6C5CE7,
    val linkedChatId: String = "",
)

@Entity(tableName = "feed_posts")
data class FeedPostEntity(
    @PrimaryKey val id: String,
    val channelId: String,
    val channelName: String,
    val channelHandle: String,
    val isVerified: Boolean = false,
    val isOfficial: Boolean = false,
    val isFollowing: Boolean = true,
    val isMuted: Boolean = false,
    val category: String = "TECH",
    val body: String,
    val mediaKind: String = "NONE", // NONE, IMAGE, VIDEO, LINK, ALBUM
    val mediaResKey: String = "",
    val mediaDurationSec: Int = 0,
    val linkTitle: String = "",
    val linkUrl: String = "",
    val timestamp: Long,
    val localReplyCount: Int = 0,
    val localRepostCount: Int = 0,
    val localLikeCount: Int = 0,
    val isLikedByMe: Boolean = false,
    val isRepostedByMe: Boolean = false,
    val isSavedByMe: Boolean = false,
    val isHidden: Boolean = false,
    val originalPostRef: String = "",
    val accentHex: Long = 0xFF3B82F6,
)

@Entity(tableName = "discover_channels")
data class DiscoverChannelEntity(
    @PrimaryKey val id: String,
    val title: String,
    val handle: String,
    val description: String,
    val category: String, // DiscoverCategory name
    val isVerified: Boolean = false,
    val isJoined: Boolean = false,
    val isSaved: Boolean = false,
    val accentHex: Long = 0xFF3B82F6,
    val samplePreview: String = "",
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val id: String,
    val title: String,
    val content: String,
    val sourceType: String, // "Message", "Channel Post", "Channel", "Note", "Link"
    val sourceRef: String,
    val collectionName: String = "Reading List",
    val tagsCsv: String = "",
    val note: String = "",
    val mediaResKey: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val filterKind: String = "CUSTOM", // CUSTOM, UNREAD, PERSONAL, GROUPS, CHANNELS, WORK
    val includeMuted: Boolean = true,
    val sortOrder: Int = 0,
)

@Entity(tableName = "automation_rules")
data class AutomationRuleEntity(
    @PrimaryKey val id: String,
    val name: String,
    val triggerType: String,
    val triggerValue: String,
    val actionType: String,
    val actionValue: String,
    val isEnabled: Boolean = true,
    val executionCount: Int = 0,
    val lastTriggeredAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "automation_logs")
data class AutomationLogEntity(
    @PrimaryKey val id: String,
    val ruleId: String,
    val ruleName: String,
    val summary: String,
    val isError: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey val id: String,
    val fileName: String,
    val fileType: String, // Image, Video, Document, Audio, Voice
    val sourceTitle: String,
    val totalBytes: Long,
    val downloadedBytes: Long,
    val status: String, // DownloadStatus name
    val mediaResKey: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val body: String,
    val category: String, // NotificationCategory name
    val targetType: String = "CHAT", // CHAT, FEED, AUTOMATION, SYSTEM
    val targetId: String = "",
    val isRead: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val timestamp: Long = System.currentTimeMillis(),
)
