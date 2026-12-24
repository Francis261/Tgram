package com.example.ui.screens.chats

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.database.AccountEntity
import com.example.core.database.ChatEntity
import com.example.core.database.FolderEntity
import com.example.domain.model.ChatFilterTab
import com.example.domain.model.FormatUtils
import com.example.ui.theme.TygramAvatar
import com.example.ui.theme.TygramEmptyState
import com.example.ui.theme.TygramPrimaryButton
import com.example.ui.theme.TygramTheme
import com.example.ui.theme.VerifiedBadge

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatsListScreen(
    chats: List<ChatEntity>,
    folders: List<FolderEntity>,
    accounts: List<AccountEntity>,
    activeAccount: AccountEntity?,
    compactMode: Boolean,
    unifiedInbox: Boolean,
    hideSensitivePreviews: Boolean,
    onOpenChat: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenFolders: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenDiscover: () -> Unit,
    onSwitchAccount: (String) -> Unit,
    onCreateChat: (title: String, kind: String) -> Unit,
    onTogglePin: (ChatEntity) -> Unit,
    onToggleMute: (ChatEntity) -> Unit,
    onToggleArchive: (ChatEntity) -> Unit,
    onToggleFolder: (ChatEntity, String) -> Unit,
    onDeleteChat: (String) -> Unit,
) {
    var selectedTab by remember { mutableStateOf("ALL") } // ChatFilterTab name or folder id
    var showOverflow by remember { mutableStateOf(false) }
    var showNewChatSheet by remember { mutableStateOf(false) }
    var showAccountSheet by remember { mutableStateOf(false) }
    var actionTargetChat by remember { mutableStateOf<ChatEntity?>(null) }

    val archivedCount = remember(chats) { chats.count { it.isArchived } }
    val nonArchived = remember(chats) { chats.filter { !it.isArchived } }

    val tabCounts = remember(nonArchived, archivedCount) {
        mapOf(
            "ALL" to nonArchived.sumOf { it.unreadCount },
            "PERSONAL" to nonArchived.filter { it.kind == "PRIVATE" || it.kind == "SAVED" }.sumOf { it.unreadCount },
            "GROUPS" to nonArchived.filter { it.kind == "GROUP" || it.kind == "SUPERGROUP" }.sumOf { it.unreadCount },
            "CHANNELS" to nonArchived.filter { it.kind == "CHANNEL" }.sumOf { it.unreadCount },
            "UNREAD" to nonArchived.count { it.unreadCount > 0 },
            "ARCHIVED" to archivedCount,
        )
    }

    val filteredChats = remember(chats, selectedTab, folders) {
        when (selectedTab) {
            "ALL" -> chats.filter { !it.isArchived }
            "PERSONAL" -> chats.filter { !it.isArchived && (it.kind == "PRIVATE" || it.kind == "SAVED") }
            "GROUPS" -> chats.filter { !it.isArchived && (it.kind == "GROUP" || it.kind == "SUPERGROUP") }
            "CHANNELS" -> chats.filter { !it.isArchived && it.kind == "CHANNEL" }
            "UNREAD" -> chats.filter { !it.isArchived && it.unreadCount > 0 }
            "ARCHIVED" -> chats.filter { it.isArchived }
            else -> chats.filter { !it.isArchived && it.folderIds.split(",").contains(selectedTab) }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showAccountSheet = true }
                        .padding(vertical = 4.dp, horizontal = 2.dp),
                ) {
                    Text(
                        text = "Chats",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (unifiedInbox) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = TygramTheme.colors.accentBlueContainer,
                        ) {
                            Text(
                                text = "Unified",
                                style = MaterialTheme.typography.labelSmall,
                                color = TygramTheme.colors.accentBlue,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    } else if (accounts.size > 1 && activeAccount != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        TygramAvatar(
                            name = activeAccount.displayName,
                            size = 24.dp,
                            accentHex = activeAccount.accentHex,
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenSearch,
                        modifier = Modifier.testTag("chats_search_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Search chats",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Box {
                        IconButton(onClick = { showOverflow = true }) {
                            Icon(
                                imageVector = Icons.Outlined.MoreVert,
                                contentDescription = "More options",
                                tint = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        DropdownMenu(
                            expanded = showOverflow,
                            onDismissRequest = { showOverflow = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Manage Smart Folders") },
                                leadingIcon = { Icon(Icons.Outlined.Folder, null) },
                                onClick = { showOverflow = false; onOpenFolders() },
                            )
                            DropdownMenuItem(
                                text = { Text("Saved Bookmarks") },
                                leadingIcon = { Icon(Icons.Filled.Bookmark, null) },
                                onClick = { showOverflow = false; onOpenBookmarks() },
                            )
                            DropdownMenuItem(
                                text = { Text("Discover Channels") },
                                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                                onClick = { showOverflow = false; onOpenDiscover() },
                            )
                            DropdownMenuItem(
                                text = { Text("Switch Account") },
                                onClick = { showOverflow = false; showAccountSheet = true },
                            )
                        }
                    }
                }
            }

            // Filter & Folder Tab Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ChatFilterTab.entries.forEach { tab ->
                    val count = tabCounts[tab.name] ?: 0
                    val selected = selectedTab == tab.name
                    ChatTabItem(
                        label = tab.label,
                        badgeCount = count,
                        selected = selected,
                        onClick = { selectedTab = tab.name },
                    )
                }
                folders.forEach { folder ->
                    val selected = selectedTab == folder.id
                    val count = nonArchived.filter {
                        it.folderIds.split(",").contains(folder.id)
                    }.sumOf { it.unreadCount }
                    ChatTabItem(
                        label = folder.name,
                        badgeCount = count,
                        selected = selected,
                        onClick = { selectedTab = folder.id },
                    )
                }
            }

            HorizontalDivider(color = TygramTheme.colors.divider, thickness = 0.7.dp)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 96.dp),
            ) {
                if (selectedTab == "ALL" && archivedCount > 0) {
                    item(key = "archived_banner") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedTab = "ARCHIVED" }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                modifier = Modifier.size(44.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Archive,
                                        contentDescription = "Archived chats",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Archived Chats",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                Text(
                                    text = "$archivedCount archived conversation${if (archivedCount == 1) "" else "s"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        HorizontalDivider(
                            color = TygramTheme.colors.divider,
                            thickness = 0.5.dp,
                            modifier = Modifier.padding(start = 74.dp),
                        )
                    }
                }

                if (filteredChats.isEmpty()) {
                    item(key = "empty") {
                        TygramEmptyState(
                            icon = Icons.Outlined.ChatBubbleOutline,
                            title = "No conversations here",
                            subtitle = "Start a new chat, join a channel from Discovery, or adjust your active folder filter.",
                            actionLabel = "New Chat",
                            onAction = { showNewChatSheet = true },
                        )
                    }
                } else {
                    items(filteredChats, key = { it.id }) { chat ->
                        ChatRowItem(
                            chat = chat,
                            compact = compactMode,
                            hidePreview = hideSensitivePreviews,
                            onClick = { onOpenChat(chat.id) },
                            onLongClick = { actionTargetChat = chat },
                        )
                        HorizontalDivider(
                            color = TygramTheme.colors.divider,
                            thickness = 0.5.dp,
                            modifier = Modifier.padding(start = if (compactMode) 68.dp else 78.dp),
                        )
                    }
                }
            }
        }

        // Floating Compose Button (matches mockup electric blue circular FAB)
        FloatingActionButton(
            onClick = { showNewChatSheet = true },
            containerColor = TygramTheme.colors.accentBlue,
            contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 16.dp)
                .testTag("chats_new_fab"),
        ) {
            Icon(
                imageVector = Icons.Filled.Edit,
                contentDescription = "New message or group",
            )
        }
    }

    if (showNewChatSheet) {
        NewChatModalSheet(
            onDismiss = { showNewChatSheet = false },
            onCreate = { title, kind ->
                showNewChatSheet = false
                onCreateChat(title, kind)
            },
        )
    }

    if (showAccountSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAccountSheet = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Text(
                text = "Switch Account",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
            accounts.forEach { acc ->
                val active = acc.id == activeAccount?.id
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onSwitchAccount(acc.id)
                            showAccountSheet = false
                        }
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TygramAvatar(name = acc.displayName, size = 44.dp, accentHex = acc.accentHex)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(acc.displayName, style = MaterialTheme.typography.titleSmall)
                        Text(
                            acc.phoneNumber,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (active) {
                        Surface(
                            shape = CircleShape,
                            color = TygramTheme.colors.accentBlueContainer,
                        ) {
                            Text(
                                text = "Active",
                                style = MaterialTheme.typography.labelSmall,
                                color = TygramTheme.colors.accentBlue,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    actionTargetChat?.let { target ->
        ModalBottomSheet(
            onDismissRequest = { actionTargetChat = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Text(
                text = target.title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
            SheetActionRow(
                icon = if (target.isPinned) Icons.Outlined.PushPin else Icons.Filled.PushPin,
                label = if (target.isPinned) "Unpin chat" else "Pin chat to top",
                onClick = { onTogglePin(target); actionTargetChat = null },
            )
            SheetActionRow(
                icon = if (target.isMuted) Icons.Outlined.NotificationsActive else Icons.Outlined.NotificationsOff,
                label = if (target.isMuted) "Unmute notifications" else "Mute notifications",
                onClick = { onToggleMute(target); actionTargetChat = null },
            )
            SheetActionRow(
                icon = if (target.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                label = if (target.isArchived) "Unarchive chat" else "Archive chat",
                onClick = { onToggleArchive(target); actionTargetChat = null },
            )
            if (folders.isNotEmpty()) {
                Text(
                    text = "Folders",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 6.dp),
                )
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val assigned = target.folderIds.split(",").filter { it.isNotBlank() }.toSet()
                    folders.forEach { folder ->
                        FilterChip(
                            selected = assigned.contains(folder.id),
                            onClick = { onToggleFolder(target, folder.id); actionTargetChat = null },
                            label = { Text(folder.name) },
                        )
                    }
                }
            }
            SheetActionRow(
                icon = Icons.Outlined.Delete,
                label = "Delete chat",
                tint = TygramTheme.colors.accentRed,
                onClick = { onDeleteChat(target.id); actionTargetChat = null },
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ChatTabItem(
    label: String,
    badgeCount: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clickable { onClick() }
            .padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 10.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onBackground
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (badgeCount > 0) {
                Spacer(modifier = Modifier.width(5.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (selected) TygramTheme.colors.accentBlue
                            else MaterialTheme.colorScheme.surfaceContainerHighest
                        )
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = badgeCount.toString(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .width(if (selected) 36.dp else 0.dp)
                .height(2.5.dp)
                .clip(CircleShape)
                .background(if (selected) TygramTheme.colors.accentBlue else Color.Transparent)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatRowItem(
    chat: ChatEntity,
    compact: Boolean,
    hidePreview: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val avatarSize = if (compact) 42.dp else 52.dp
    val vPad = if (compact) 8.dp else 12.dp

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 16.dp, vertical = vPad),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (chat.kind == "SAVED") {
            Surface(
                modifier = Modifier.size(avatarSize),
                shape = CircleShape,
                color = TygramTheme.colors.accentBlueContainer,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Bookmark,
                        contentDescription = "Saved Messages",
                        tint = TygramTheme.colors.accentBlue,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        } else {
            TygramAvatar(
                name = chat.title,
                size = avatarSize,
                accentHex = chat.accentHex,
                isOnline = chat.isOnline,
                isOfficial = chat.isOfficial,
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = chat.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (chat.isVerified) {
                        Spacer(modifier = Modifier.width(4.dp))
                        VerifiedBadge(size = 14.dp)
                    }
                    if (chat.isMuted) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.VolumeOff,
                            contentDescription = "Muted",
                            tint = TygramTheme.colors.textTertiary,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = FormatUtils.relativeTime(chat.lastMessageTime),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (chat.unreadCount > 0) TygramTheme.colors.accentBlue
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(3.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val previewModifier = Modifier.weight(1f)
                when {
                    chat.draftText.isNotBlank() -> {
                        Text(
                            text = "Draft: ${chat.draftText}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TygramTheme.colors.accentRed,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = previewModifier,
                        )
                    }
                    chat.isTyping -> {
                        Text(
                            text = "typing...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TygramTheme.colors.accentBlue,
                            modifier = previewModifier,
                        )
                    }
                    hidePreview -> {
                        Text(
                            text = "Message preview hidden",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TygramTheme.colors.textTertiary,
                            modifier = previewModifier,
                        )
                    }
                    else -> {
                        Text(
                            text = chat.lastMessagePreview,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = previewModifier,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (chat.localLabel.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Text(
                                text = chat.localLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                    if (chat.unreadCount > 0) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (chat.isMuted) MaterialTheme.colorScheme.surfaceContainerHighest
                                    else TygramTheme.colors.accentBlue
                                )
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = chat.unreadCount.toString(),
                                color = if (chat.isMuted) MaterialTheme.colorScheme.onSurfaceVariant else Color.White,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    } else if (chat.isPinned) {
                        Icon(
                            imageVector = Icons.Filled.PushPin,
                            contentDescription = "Pinned",
                            tint = TygramTheme.colors.textTertiary,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onBackground,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Text(text = label, style = MaterialTheme.typography.bodyLarge, color = tint)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewChatModalSheet(
    onDismiss: () -> Unit,
    onCreate: (title: String, kind: String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var selectedKind by remember { mutableStateOf("PRIVATE") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(text = "New Conversation", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("PRIVATE" to "Direct", "GROUP" to "Group", "CHANNEL" to "Channel").forEach { (k, l) ->
                    FilterChip(
                        selected = selectedKind == k,
                        onClick = { selectedKind = k },
                        label = { Text(l) },
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Name") },
                placeholder = { Text(if (selectedKind == "PRIVATE") "e.g. Jordan Lee" else "e.g. Android Guild") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            )
            Spacer(modifier = Modifier.height(16.dp))
            TygramPrimaryButton(
                text = "Create",
                enabled = title.trim().length >= 2,
                onClick = { onCreate(title, selectedKind) },
            )
        }
    }
}
