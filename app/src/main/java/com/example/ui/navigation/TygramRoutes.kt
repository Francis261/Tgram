package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DynamicFeed
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector

object TygramRoutes {
    const val CHATS = "chats"
    const val CONTACTS = "contacts"
    const val FEED = "feed"
    const val NOTIFICATIONS = "notifications"
    const val SETTINGS = "settings"

    const val CONVERSATION = "conversation/{chatId}"
    const val DISCOVER = "discover"
    const val SEARCH = "search"
    const val BOOKMARKS = "bookmarks"
    const val DOWNLOADS = "downloads"
    const val AUTOMATION = "automation"
    const val AI_ASSISTANT = "ai_assistant"
    const val FOLDERS = "folders"
    const val PRIVACY = "privacy"
    const val ACCOUNTS = "accounts"
    const val TDLIB_DIAGNOSTICS = "tdlib_diagnostics"

    fun conversation(chatId: String): String = "conversation/$chatId"
}

data class TopLevelTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

val TygramTopLevelTabs = listOf(
    TopLevelTab(
        route = TygramRoutes.CHATS,
        label = "Chats",
        selectedIcon = Icons.Filled.ChatBubble,
        unselectedIcon = Icons.Outlined.ChatBubbleOutline,
    ),
    TopLevelTab(
        route = TygramRoutes.CONTACTS,
        label = "Contacts",
        selectedIcon = Icons.Filled.People,
        unselectedIcon = Icons.Outlined.PeopleOutline,
    ),
    TopLevelTab(
        route = TygramRoutes.FEED,
        label = "Feed",
        selectedIcon = Icons.Filled.DynamicFeed,
        unselectedIcon = Icons.Outlined.DynamicFeed,
    ),
    TopLevelTab(
        route = TygramRoutes.NOTIFICATIONS,
        label = "Notifs",
        selectedIcon = Icons.Filled.Notifications,
        unselectedIcon = Icons.Outlined.NotificationsNone,
    ),
    TopLevelTab(
        route = TygramRoutes.SETTINGS,
        label = "Settings",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
    ),
)
