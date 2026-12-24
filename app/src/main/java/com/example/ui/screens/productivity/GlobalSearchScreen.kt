package com.example.ui.screens.productivity

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.core.database.BookmarkEntity
import com.example.core.database.ChatEntity
import com.example.core.database.ContactEntity
import com.example.core.database.DiscoverChannelEntity
import com.example.core.database.DownloadEntity
import com.example.core.database.FeedPostEntity
import com.example.core.database.MessageEntity
import com.example.core.database.SearchHistoryEntity
import com.example.ui.theme.TygramAvatar
import com.example.ui.theme.TygramEmptyState
import com.example.ui.theme.TygramTheme

@Composable
fun GlobalSearchScreen(
    chats: List<ChatEntity>,
    messages: List<MessageEntity>,
    contacts: List<ContactEntity>,
    feedPosts: List<FeedPostEntity>,
    channels: List<DiscoverChannelEntity>,
    bookmarks: List<BookmarkEntity>,
    downloads: List<DownloadEntity>,
    history: List<SearchHistoryEntity>,
    onBack: () -> Unit,
    onRecordSearch: (String) -> Unit,
    onDeleteHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onOpenChat: (String) -> Unit,
    onOpenDiscover: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenFeed: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var scope by remember { mutableStateOf("ALL") }

    val q = query.trim()

    val chatHits = remember(chats, q) {
        if (q.isEmpty()) emptyList()
        else chats.filter { it.title.contains(q, true) || it.handle.contains(q, true) }
    }
    val msgHits = remember(messages, q) {
        if (q.isEmpty()) emptyList()
        else messages.filter { it.text.contains(q, true) }.take(15)
    }
    val contactHits = remember(contacts, q) {
        if (q.isEmpty()) emptyList()
        else contacts.filter { it.displayName.contains(q, true) || it.username.contains(q, true) }
    }
    val postHits = remember(feedPosts, q) {
        if (q.isEmpty()) emptyList()
        else feedPosts.filter { it.body.contains(q, true) || it.channelName.contains(q, true) }
    }
    val channelHits = remember(channels, q) {
        if (q.isEmpty()) emptyList()
        else channels.filter { it.title.contains(q, true) || it.description.contains(q, true) }
    }
    val bookmarkHits = remember(bookmarks, q) {
        if (q.isEmpty()) emptyList()
        else bookmarks.filter { it.title.contains(q, true) || it.content.contains(q, true) || it.tagsCsv.contains(q, true) }
    }
    val downloadHits = remember(downloads, q) {
        if (q.isEmpty()) emptyList()
        else downloads.filter { it.fileName.contains(q, true) || it.sourceTitle.contains(q, true) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search chats, messages, feed, library...") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear")
                        }
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                "ALL" to "All",
                "CHATS" to "Chats",
                "MESSAGES" to "Messages",
                "FEED" to "Feed",
                "CHANNELS" to "Channels",
                "LIBRARY" to "Bookmarks",
                "DOWNLOADS" to "Downloads",
            ).forEach { (k, label) ->
                FilterChip(selected = scope == k, onClick = { scope = k }, label = { Text(label) })
            }
        }

        LazyColumn(contentPadding = PaddingValues(bottom = 32.dp)) {
            if (q.isEmpty()) {
                if (history.isNotEmpty()) {
                    item(key = "hist_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Recent Searches", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            TextButton(onClick = onClearHistory) { Text("Clear") }
                        }
                    }
                    items(history, key = { it.query }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { query = item.query }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.History, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(item.query, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onDeleteHistory(item.query) }) {
                                Icon(Icons.Filled.Close, contentDescription = "Remove history item")
                            }
                        }
                    }
                } else {
                    item(key = "idle") {
                        TygramEmptyState(
                            icon = Icons.Outlined.Search,
                            title = "Unified Search",
                            subtitle = "Find anything across chats, messages, feed posts, channels, bookmarks, and downloads.",
                        )
                    }
                }
            } else {
                val showChats = scope == "ALL" || scope == "CHATS"
                val showMsgs = scope == "ALL" || scope == "MESSAGES"
                val showFeed = scope == "ALL" || scope == "FEED"
                val showCh = scope == "ALL" || scope == "CHANNELS"
                val showLib = scope == "ALL" || scope == "LIBRARY"
                val showDl = scope == "ALL" || scope == "DOWNLOADS"

                if (showChats && chatHits.isNotEmpty()) {
                    item(key = "sec_chats") { SearchSectionHeader("Chats & Groups") }
                    items(chatHits, key = { "c_${it.id}" }) { chat ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onRecordSearch(q); onOpenChat(chat.id) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TygramAvatar(chat.title, size = 38.dp, accentHex = chat.accentHex)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(chat.title, style = MaterialTheme.typography.titleSmall)
                                Text(chat.lastMessagePreview, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                        }
                    }
                }

                if (showMsgs && msgHits.isNotEmpty()) {
                    item(key = "sec_msgs") { SearchSectionHeader("Messages") }
                    items(msgHits, key = { "m_${it.id}" }) { msg ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onRecordSearch(q); onOpenChat(msg.chatId) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            Text(msg.senderName, style = MaterialTheme.typography.labelLarge, color = TygramTheme.colors.accentBlue)
                            Text(msg.text, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                        }
                        HorizontalDivider(color = TygramTheme.colors.divider, thickness = 0.5.dp)
                    }
                }

                if (showChats && contactHits.isNotEmpty()) {
                    item(key = "sec_contacts") { SearchSectionHeader("Contacts") }
                    items(contactHits, key = { "ct_${it.id}" }) { ct ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onRecordSearch(q)
                                    if (ct.linkedChatId.isNotBlank()) onOpenChat(ct.linkedChatId)
                                }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TygramAvatar(ct.displayName, size = 36.dp, accentHex = ct.accentHex)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(ct.displayName, style = MaterialTheme.typography.titleSmall)
                                Text(ct.username, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                if (showFeed && postHits.isNotEmpty()) {
                    item(key = "sec_feed") { SearchSectionHeader("Feed Posts") }
                    items(postHits, key = { "fp_${it.id}" }) { p ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onRecordSearch(q); onOpenFeed() }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            Text("${p.channelName} (${p.channelHandle})", style = MaterialTheme.typography.labelLarge)
                            Text(p.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                        }
                    }
                }

                if (showCh && channelHits.isNotEmpty()) {
                    item(key = "sec_ch") { SearchSectionHeader("Discover Channels") }
                    items(channelHits, key = { "dc_${it.id}" }) { ch ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onRecordSearch(q); onOpenDiscover() }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            Text(ch.title, style = MaterialTheme.typography.titleSmall)
                            Text(ch.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                    }
                }

                if (showLib && bookmarkHits.isNotEmpty()) {
                    item(key = "sec_bm") { SearchSectionHeader("Bookmarks Library") }
                    items(bookmarkHits, key = { "bm_${it.id}" }) { bm ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onRecordSearch(q); onOpenBookmarks() }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            Text(bm.title, style = MaterialTheme.typography.titleSmall)
                            Text(bm.content, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                    }
                }

                if (showDl && downloadHits.isNotEmpty()) {
                    item(key = "sec_dl") { SearchSectionHeader("Downloads") }
                    items(downloadHits, key = { "dl_${it.id}" }) { dl ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onRecordSearch(q); onOpenDownloads() }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            Text(dl.fileName, style = MaterialTheme.typography.titleSmall)
                            Text("${dl.fileType} · ${dl.sourceTitle}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = TygramTheme.colors.accentBlue,
        modifier = Modifier.padding(start = 16.dp, top = 14.dp, bottom = 4.dp),
    )
}
