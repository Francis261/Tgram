package com.example.domain.model

enum class ChatKind(val label: String) {
    PRIVATE("Personal"),
    GROUP("Group"),
    SUPERGROUP("Supergroup"),
    CHANNEL("Channel"),
    SAVED("Saved"),
}

enum class ChatFilterTab(val label: String) {
    ALL("All"),
    PERSONAL("Personal"),
    GROUPS("Groups"),
    CHANNELS("Channels"),
    UNREAD("Unread"),
    ARCHIVED("Archived"),
}

enum class MessageKind {
    TEXT,
    IMAGE,
    VIDEO,
    DOCUMENT,
    VOICE,
    POLL,
    LINK,
    SYSTEM,
}

enum class DeliveryState {
    SENDING,
    SENT,
    READ,
    SCHEDULED,
    FAILED,
}

enum class FeedTab(val label: String) {
    FOR_YOU("For You"),
    FOLLOWING("Following"),
    TRENDING("Trending"),
    VIDEOS("Videos"),
    IMAGES("Images"),
    SAVED("Saved"),
}

enum class FeedSortMode(val label: String) {
    PERSONALIZED("Personalized"),
    CHRONOLOGICAL("Chronological"),
}

enum class DiscoverCategory(val label: String) {
    ALL("All"),
    TECH("Tech"),
    NEWS("News"),
    GAMING("Gaming"),
    BUSINESS("Business"),
    SCIENCE("Science"),
    EDUCATION("Education"),
    PROGRAMMING("Programming"),
    ENTERTAINMENT("Entertainment"),
}

enum class DownloadStatus(val label: String) {
    ACTIVE("Active"),
    PAUSED("Paused"),
    COMPLETED("Completed"),
    FAILED("Failed"),
}

enum class AutomationTriggerType(val label: String) {
    MESSAGE_FROM_CHAT("Message from chat"),
    KEYWORD_CONTAINS("Message contains keyword"),
    CHANNEL_POST("Channel publishes post"),
    FILE_TYPE_RECEIVED("Specific file type received"),
    CHAT_MUTED("Chat is muted"),
}

enum class AutomationActionType(val label: String) {
    APPLY_LABEL("Apply local label"),
    SAVE_TO_BOOKMARKS("Save to Bookmarks"),
    CREATE_REMINDER("Create notification reminder"),
    EXCLUDE_FROM_FEED("Exclude from selected feed views"),
    ORGANIZE_DOWNLOAD("Tag in Downloads library"),
}

enum class NotificationCategory(val label: String) {
    ALL("All"),
    MENTIONS("Mentions"),
    CHANNELS("Channels"),
    SYSTEM("System"),
}

enum class AiToolKind(val label: String, val subtitle: String) {
    SUMMARIZE_CHAT("Summarize Thread", "Condense a long conversation into key takeaways"),
    TRANSLATE("Translate Text", "Translate messages cleanly across languages"),
    SUGGEST_REPLIES("Suggested Replies", "Draft context-aware quick responses"),
    WRITE_ASSIST("Writing Assistant", "Polish tone, clarity, and structure before sending"),
    CHANNEL_DIGEST("Channel Digest", "Digest recent channel posts into one brief"),
    KNOWLEDGE_QUERY("Library Search Assist", "Find insights across your saved bookmarks"),
}

sealed interface TdLibAuthState {
    data object Uninitialized : TdLibAuthState
    data object WaitPhoneNumber : TdLibAuthState
    data class WaitCode(val phoneNumber: String, val codeLength: Int = 5) : TdLibAuthState
    data class WaitPassword(val phoneNumber: String, val passwordHint: String) : TdLibAuthState
    data class AccountSetup(val phoneNumber: String) : TdLibAuthState
    data class Ready(val activeAccountId: String) : TdLibAuthState
    data class Error(val message: String, val recoverable: Boolean = true) : TdLibAuthState
}

enum class TdLibConnectionState(val label: String) {
    CONNECTING("Connecting..."),
    WAITING_FOR_NETWORK("Waiting for network"),
    LOCAL_WORKSPACE("Local TDLib Workspace"),
    READY_LIVE("Connected (MTProto)"),
}

data class CountryCodeOption(
    val iso: String,
    val name: String,
    val dialCode: String,
    val flag: String,
)

val DefaultCountryCodes = listOf(
    CountryCodeOption("US", "United States", "+1", "🇺🇸"),
    CountryCodeOption("GB", "United Kingdom", "+44", "🇬🇧"),
    CountryCodeOption("NG", "Nigeria", "+234", "🇳🇬"),
    CountryCodeOption("DE", "Germany", "+49", "🇩🇪"),
    CountryCodeOption("FR", "France", "+33", "🇫🇷"),
    CountryCodeOption("IN", "India", "+91", "🇮🇳"),
    CountryCodeOption("CA", "Canada", "+1", "🇨🇦"),
    CountryCodeOption("AE", "United Arab Emirates", "+971", "🇦🇪"),
    CountryCodeOption("JP", "Japan", "+81", "🇯🇵"),
    CountryCodeOption("BR", "Brazil", "+55", "🇧🇷"),
)

object FormatUtils {
    fun relativeTime(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): String {
        val diffSec = ((nowMs - timestampMs) / 1000L).coerceAtLeast(0L)
        return when {
            diffSec < 60L -> "now"
            diffSec < 3600L -> "${diffSec / 60L}m"
            diffSec < 86400L -> "${diffSec / 3600L}h"
            diffSec < 604800L -> "${diffSec / 86400L}d"
            else -> "${diffSec / 604800L}w"
        }
    }

    fun shortClock(timestampMs: Long): String {
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = timestampMs }
        val h24 = cal.get(java.util.Calendar.HOUR_OF_DAY)
        val m = cal.get(java.util.Calendar.MINUTE)
        val amPm = if (h24 < 12) "AM" else "PM"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return String.format(java.util.Locale.US, "%d:%02d %s", h12, m, amPm)
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(java.util.Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) return String.format(java.util.Locale.US, "%.1f MB", mb)
        return String.format(java.util.Locale.US, "%.2f GB", mb / 1024.0)
    }

    fun formatDuration(seconds: Int): String {
        val m = seconds / 60
        val s = seconds % 60
        return String.format(java.util.Locale.US, "%d:%02d", m, s)
    }
}
