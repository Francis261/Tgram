package com.example.ui.screens.feed

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.DynamicFeed
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tune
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.database.FeedPostEntity
import com.example.core.preferences.TygramSettings
import com.example.domain.model.FeedTab
import com.example.domain.model.FormatUtils
import com.example.ui.components.MediaDrawableMapper
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TygramAvatar
import com.example.ui.theme.TygramEmptyState
import com.example.ui.theme.TygramLogoMark
import com.example.ui.theme.TygramNoticeBanner
import com.example.ui.theme.TygramPrimaryButton
import com.example.ui.theme.TygramTheme
import com.example.ui.theme.VerifiedBadge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SocialFeedScreen(
    posts: List<FeedPostEntity>,
    settings: TygramSettings,
    onToggleLike: (String) -> Unit,
    onToggleRepost: (String) -> Unit,
    onToggleBookmark: (FeedPostEntity) -> Unit,
    onHidePost: (String) -> Unit,
    onHideChannel: (String) -> Unit,
    onUnhideChannel: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onOpenDiscover: () -> Unit,
    onOpenSearch: () -> Unit,
    onSetSortMode: (String) -> Unit,
    onSetExcludeMuted: (Boolean) -> Unit,
    onToggleMutedKeyword: (String, Boolean) -> Unit,
    onPublishLocalPost: (channelName: String, body: String, category: String, mediaKind: String) -> Unit,
    onQueueDownload: (fileName: String, fileType: String, sourceTitle: String, bytes: Long, mediaResKey: String) -> Unit,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(FeedTab.FOR_YOU) }
    var showCustomizeSheet by remember { mutableStateOf(false) }
    var showPublishSheet by remember { mutableStateOf(false) }
    var fullScreenImageRes by remember { mutableStateOf<Int?>(null) }
    var playingVideoPostId by remember { mutableStateOf<String?>(null) }

    val filteredPosts = remember(posts, selectedTab, settings) {
        val base = posts.filter { post ->
            val hiddenByPref = settings.feedHiddenChannels.contains(post.channelHandle)
            val mutedExcluded = settings.feedExcludeMuted && post.isMuted
            val keywordHit = settings.feedMutedKeywords.any { kw ->
                kw.isNotBlank() && post.body.contains(kw, ignoreCase = true)
            }
            !hiddenByPref && !mutedExcluded && !keywordHit
        }
        val tabFiltered = when (selectedTab) {
            FeedTab.FOR_YOU -> base
            FeedTab.FOLLOWING -> base.filter { it.isFollowing }
            FeedTab.TRENDING -> base.sortedByDescending { it.localLikeCount + it.localRepostCount * 2 + it.localReplyCount }
            FeedTab.VIDEOS -> base.filter { it.mediaKind == "VIDEO" }
            FeedTab.IMAGES -> base.filter { it.mediaKind == "IMAGE" }
            FeedTab.SAVED -> base.filter { it.isSavedByMe }
        }
        if (selectedTab == FeedTab.TRENDING) {
            tabFiltered
        } else if (settings.feedSortMode == "CHRONOLOGICAL") {
            tabFiltered.sortedByDescending { it.timestamp }
        } else {
            tabFiltered.sortedByDescending {
                val boost = if (it.isFollowing) 1_000_000_000L else 0L
                val likes = it.localLikeCount * 60_000L
                it.timestamp + boost + likes
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar with centered Tygram wing mark (clean dark X-inspired structure, original identity)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = { showCustomizeSheet = true }) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = "Customize feed",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                TygramLogoMark(
                    color = MaterialTheme.colorScheme.onBackground,
                    size = 28.dp,
                )
                Row {
                    IconButton(onClick = onOpenDiscover) {
                        Icon(
                            imageVector = Icons.Outlined.Explore,
                            contentDescription = "Discover channels",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    IconButton(onClick = onOpenSearch) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Search feed",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            }

            // Section Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                FeedTab.entries.forEach { tab ->
                    val selected = tab == selectedTab
                    Column(
                        modifier = Modifier
                            .clickable { selectedTab = tab }
                            .padding(top = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onBackground
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 10.dp),
                        )
                        Box(
                            modifier = Modifier
                                .width(if (selected) 36.dp else 0.dp)
                                .height(2.5.dp)
                                .clip(CircleShape)
                                .background(if (selected) TygramTheme.colors.accentBlue else Color.Transparent)
                        )
                    }
                }
            }

            HorizontalDivider(color = TygramTheme.colors.divider, thickness = 0.7.dp)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 96.dp),
            ) {
                if (selectedTab == FeedTab.TRENDING) {
                    item(key = "trending_notice") {
                        TygramNoticeBanner(
                            text = "Trending is ranked using local workspace signals only — global Telegram views and counts are not fabricated.",
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        )
                    }
                }

                if (filteredPosts.isEmpty()) {
                    item(key = "empty") {
                        TygramEmptyState(
                            icon = Icons.Outlined.DynamicFeed,
                            title = "Nothing in ${selectedTab.label}",
                            subtitle = if (selectedTab == FeedTab.SAVED) "Bookmark channel posts to save them in your local library."
                            else "Adjust your muted keywords or discover more channels to populate your feed.",
                            actionLabel = "Discover Channels",
                            onAction = onOpenDiscover,
                        )
                    }
                } else {
                    items(filteredPosts, key = { it.id }) { post ->
                        FeedPostCard(
                            post = post,
                            isVideoPreviewPlaying = playingVideoPostId == post.id,
                            onToggleVideoPreview = {
                                playingVideoPostId = if (playingVideoPostId == post.id) null else post.id
                            },
                            onOpenImage = { resId -> fullScreenImageRes = resId },
                            onToggleLike = { onToggleLike(post.id) },
                            onToggleRepost = { onToggleRepost(post.id) },
                            onToggleBookmark = { onToggleBookmark(post) },
                            onShare = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "${post.channelName} (${post.channelHandle}):\n\n${post.body}")
                                }
                                context.startActivity(Intent.createChooser(intent, "Share post"))
                            },
                            onOpenOriginal = {
                                if (post.channelId.startsWith("chat_")) {
                                    onOpenChannel(post.channelId)
                                } else {
                                    onOpenDiscover()
                                }
                            },
                            onHidePost = { onHidePost(post.id) },
                            onHideChannel = { onHideChannel(post.channelHandle) },
                            onSaveMedia = {
                                onQueueDownload(
                                    "${post.channelHandle.removePrefix("@")}_${post.id}.${if (post.mediaKind == "VIDEO") "mp4" else "jpg"}",
                                    if (post.mediaKind == "VIDEO") "Video" else "Image",
                                    post.channelName,
                                    if (post.mediaKind == "VIDEO") 12_400_000L else 2_800_000L,
                                    post.mediaResKey,
                                )
                            },
                            onReport = { onNotify("Report recorded locally — live Telegram reporting requires TDLib") },
                        )
                        HorizontalDivider(color = TygramTheme.colors.divider, thickness = 0.6.dp)
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showPublishSheet = true },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onBackground,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 16.dp)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                .testTag("feed_compose_fab"),
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Publish local channel post")
        }
    }

    fullScreenImageRes?.let { resId ->
        Dialog(
            onDismissRequest = { fullScreenImageRes = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .clickable { fullScreenImageRes = null },
            ) {
                Image(
                    painter = painterResource(id = resId),
                    contentDescription = "Full screen preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
                IconButton(
                    onClick = { fullScreenImageRes = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp),
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close viewer", tint = Color.White)
                }
            }
        }
    }

    if (showCustomizeSheet) {
        var newKeyword by remember { mutableStateOf("") }
        ModalBottomSheet(
            onDismissRequest = { showCustomizeSheet = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Customize Feed", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = settings.feedSortMode == "PERSONALIZED",
                        onClick = { onSetSortMode("PERSONALIZED") },
                        label = { Text("Personalized") },
                    )
                    FilterChip(
                        selected = settings.feedSortMode == "CHRONOLOGICAL",
                        onClick = { onSetSortMode("CHRONOLOGICAL") },
                        label = { Text("Chronological") },
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Exclude muted channels", style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = settings.feedExcludeMuted,
                        onCheckedChange = onSetExcludeMuted,
                    )
                }
                Text("Muted Keywords", style = MaterialTheme.typography.labelLarge)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newKeyword,
                        onValueChange = { newKeyword = it },
                        placeholder = { Text("e.g. giveaway") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = {
                            if (newKeyword.isNotBlank()) {
                                onToggleMutedKeyword(newKeyword, true)
                                newKeyword = ""
                            }
                        }
                    ) { Text("Add") }
                }
                if (settings.feedMutedKeywords.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        settings.feedMutedKeywords.forEach { kw ->
                            FilterChip(
                                selected = true,
                                onClick = { onToggleMutedKeyword(kw, false) },
                                label = { Text("$kw ×") },
                            )
                        }
                    }
                }
                if (settings.feedHiddenChannels.isNotEmpty()) {
                    Text("Hidden Channels", style = MaterialTheme.typography.labelLarge)
                    settings.feedHiddenChannels.forEach { handle ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(handle, style = MaterialTheme.typography.bodyMedium)
                            TextButton(onClick = { onUnhideChannel(handle) }) {
                                Text("Restore")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPublishSheet) {
        var channelName by remember { mutableStateOf("Tygram Notes") }
        var body by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("TECH") }
        var mediaKind by remember { mutableStateOf("NONE") }

        ModalBottomSheet(
            onDismissRequest = { showPublishSheet = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Publish Local Post", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = channelName,
                    onValueChange = { channelName = it },
                    label = { Text("Channel Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("What's worth sharing?") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("NONE" to "Text", "IMAGE" to "Image", "VIDEO" to "Video").forEach { (k, l) ->
                        FilterChip(
                            selected = mediaKind == k,
                            onClick = { mediaKind = k },
                            label = { Text(l) },
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("TECH", "PROGRAMMING", "SCIENCE", "EDUCATION", "NEWS").forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.lowercase().replaceFirstChar { it.uppercase() }) },
                        )
                    }
                }
                TygramPrimaryButton(
                    text = "Publish",
                    enabled = body.trim().length >= 3,
                    onClick = {
                        showPublishSheet = false
                        onPublishLocalPost(channelName, body, category, mediaKind)
                    },
                )
            }
        }
    }
}

@Composable
private fun FeedPostCard(
    post: FeedPostEntity,
    isVideoPreviewPlaying: Boolean,
    onToggleVideoPreview: () -> Unit,
    onOpenImage: (Int) -> Unit,
    onToggleLike: () -> Unit,
    onToggleRepost: () -> Unit,
    onToggleBookmark: () -> Unit,
    onShare: () -> Unit,
    onOpenOriginal: () -> Unit,
    onHidePost: () -> Unit,
    onHideChannel: () -> Unit,
    onSaveMedia: () -> Unit,
    onReport: () -> Unit,
) {
    var showMenu by remember { mutableStateOf(false) }
    val drawableId = MediaDrawableMapper.resolve(post.mediaResKey)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        TygramAvatar(
            name = post.channelName,
            size = 42.dp,
            accentHex = post.accentHex,
            isOfficial = post.isOfficial,
        )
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
                        text = post.channelName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (post.isVerified) {
                        Spacer(modifier = Modifier.width(4.dp))
                        VerifiedBadge(size = 14.dp)
                    }
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "${post.channelHandle} · ${FormatUtils.relativeTime(post.timestamp)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(
                            imageVector = Icons.Outlined.MoreHoriz,
                            contentDescription = "Post options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Open channel") },
                            onClick = { showMenu = false; onOpenOriginal() },
                        )
                        if (post.mediaKind == "IMAGE" || post.mediaKind == "VIDEO") {
                            DropdownMenuItem(
                                text = { Text("Save media to Downloads") },
                                leadingIcon = { Icon(Icons.Outlined.Download, null) },
                                onClick = { showMenu = false; onSaveMedia() },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Hide this post") },
                            onClick = { showMenu = false; onHidePost() },
                        )
                        DropdownMenuItem(
                            text = { Text("Mute ${post.channelHandle}") },
                            onClick = { showMenu = false; onHideChannel() },
                        )
                        DropdownMenuItem(
                            text = { Text("Report content") },
                            onClick = { showMenu = false; onReport() },
                        )
                    }
                }
            }

            Text(
                text = post.body,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )

            if (post.mediaKind == "LINK" && post.linkTitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.7.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                        .clickable { onOpenOriginal() },
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.Link, null, tint = TygramTheme.colors.accentBlue)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(post.linkTitle, style = MaterialTheme.typography.titleSmall)
                            Text(
                                post.linkUrl,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (drawableId != null && (post.mediaKind == "IMAGE" || post.mediaKind == "VIDEO")) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            if (post.mediaKind == "VIDEO") onToggleVideoPreview()
                            else onOpenImage(drawableId)
                        },
                ) {
                    Image(
                        painter = painterResource(id = drawableId),
                        contentDescription = post.channelName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (post.mediaKind == "VIDEO") {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = if (isVideoPreviewPlaying) 0.45f else 0.18f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isVideoPreviewPlaying) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.Black.copy(alpha = 0.78f),
                                ) {
                                    Text(
                                        text = "Preview playback paused (local asset)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.65f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = "Play video", tint = Color.White)
                                }
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp),
                            shape = RoundedCornerShape(6.dp),
                            color = Color.Black.copy(alpha = 0.72f),
                        ) {
                            Text(
                                text = FormatUtils.formatDuration(post.mediaDurationSec),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Actions Bar (48dp touch targets via IconButton)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                FeedStatButton(
                    icon = Icons.Outlined.ChatBubbleOutline,
                    count = post.localReplyCount,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    contentDesc = "Reply",
                    onClick = onOpenOriginal,
                )
                FeedStatButton(
                    icon = Icons.Filled.Repeat,
                    count = post.localRepostCount,
                    tint = if (post.isRepostedByMe) TygramTheme.colors.accentGreen
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    contentDesc = "Forward",
                    onClick = onToggleRepost,
                )
                FeedStatButton(
                    icon = if (post.isLikedByMe) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    count = post.localLikeCount,
                    tint = if (post.isLikedByMe) TygramTheme.colors.accentRed
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    contentDesc = "React",
                    onClick = onToggleLike,
                )
                IconButton(onClick = onToggleBookmark) {
                    Icon(
                        imageVector = if (post.isSavedByMe) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = "Save locally",
                        tint = if (post.isSavedByMe) TygramTheme.colors.accentBlue
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp),
                    )
                }
                IconButton(onClick = onShare) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Share post",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun FeedStatButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    count: Int,
    tint: Color,
    contentDesc: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = icon, contentDescription = contentDesc, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
            color = tint,
        )
    }
}
