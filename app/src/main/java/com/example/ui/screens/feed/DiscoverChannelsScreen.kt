package com.example.ui.screens.feed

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
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.database.DiscoverChannelEntity
import com.example.domain.model.DiscoverCategory
import com.example.ui.theme.TygramAvatar
import com.example.ui.theme.TygramEmptyState
import com.example.ui.theme.TygramNoticeBanner
import com.example.ui.theme.TygramPrimaryButton
import com.example.ui.theme.TygramTheme
import com.example.ui.theme.VerifiedBadge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverChannelsScreen(
    channels: List<DiscoverChannelEntity>,
    onBack: () -> Unit,
    onToggleJoin: (DiscoverChannelEntity) -> Unit,
    onToggleSave: (DiscoverChannelEntity) -> Unit,
) {
    var selectedCategory by remember { mutableStateOf(DiscoverCategory.ALL) }
    var query by remember { mutableStateOf("") }
    var previewChannel by remember { mutableStateOf<DiscoverChannelEntity?>(null) }

    val filtered = remember(channels, selectedCategory, query) {
        channels.filter { ch ->
            val catOk = selectedCategory == DiscoverCategory.ALL || ch.category == selectedCategory.name
            val qOk = query.isBlank() ||
                ch.title.contains(query, ignoreCase = true) ||
                ch.description.contains(query, ignoreCase = true) ||
                ch.handle.contains(query, ignoreCase = true)
            catOk && qOk
        }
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
            Text(
                text = "Discover Channels",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f),
            )
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Outlined.Search, null) },
            placeholder = { Text("Search channels or topics") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DiscoverCategory.entries.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat.label) },
                )
            }
        }

        LazyColumn(contentPadding = PaddingValues(bottom = 32.dp)) {
            item(key = "notice") {
                TygramNoticeBanner(
                    text = "Local discovery catalog. Subscriber counts are intentionally omitted until live Telegram directory data is connected.",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }

            if (filtered.isEmpty()) {
                item(key = "empty") {
                    TygramEmptyState(
                        icon = Icons.Outlined.Explore,
                        title = "No matching channels",
                        subtitle = "Try another topic filter or search query.",
                    )
                }
            } else {
                items(filtered, key = { it.id }) { channel ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { previewChannel = channel }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TygramAvatar(name = channel.title, size = 48.dp, accentHex = channel.accentHex)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = channel.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (channel.isVerified) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    VerifiedBadge(size = 13.dp)
                                }
                            }
                            Text(
                                text = channel.handle,
                                style = MaterialTheme.typography.labelSmall,
                                color = TygramTheme.colors.accentBlue,
                            )
                            Text(
                                text = channel.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { onToggleJoin(channel) },
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (channel.isJoined) MaterialTheme.colorScheme.surfaceContainerHigh
                                else TygramTheme.colors.pillPrimaryBg,
                                contentColor = if (channel.isJoined) MaterialTheme.colorScheme.onSurface
                                else TygramTheme.colors.pillPrimaryFg,
                            ),
                        ) {
                            Text(
                                text = if (channel.isJoined) "Joined" else "Join",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                    HorizontalDivider(
                        color = TygramTheme.colors.divider,
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(start = 76.dp),
                    )
                }
            }
        }
    }

    previewChannel?.let { ch ->
        ModalBottomSheet(
            onDismissRequest = { previewChannel = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TygramAvatar(name = ch.title, size = 56.dp, accentHex = ch.accentHex)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ch.title, style = MaterialTheme.typography.titleLarge)
                        Text(ch.handle, style = MaterialTheme.typography.bodySmall, color = TygramTheme.colors.accentBlue)
                    }
                    IconButton(onClick = { onToggleSave(ch) }) {
                        Icon(
                            imageVector = if (ch.isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "Save channel",
                            tint = if (ch.isSaved) TygramTheme.colors.accentBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(ch.description, style = MaterialTheme.typography.bodyLarge)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = ch.samplePreview,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp),
                    )
                }
                TygramPrimaryButton(
                    text = if (ch.isJoined) "Leave Channel" else "Join Channel",
                    onClick = {
                        onToggleJoin(ch)
                        previewChannel = null
                    },
                )
            }
        }
    }
}
