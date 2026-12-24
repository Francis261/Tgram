package com.example.ui.screens.chats

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.database.ChatEntity
import com.example.core.database.MessageEntity
import com.example.domain.model.FormatUtils
import com.example.ui.components.MediaDrawableMapper
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TygramAvatar
import com.example.ui.theme.TygramTheme
import com.example.ui.theme.VerifiedBadge
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationScreen(
    chat: ChatEntity?,
    messages: List<MessageEntity>,
    allChats: List<ChatEntity>,
    onBack: () -> Unit,
    onSendMessage: (
        text: String,
        kind: String,
        replyToId: String,
        replyToPreview: String,
        mediaUri: String,
        mediaLabel: String,
        mediaDurationSec: Int,
        scheduledFor: Long,
    ) -> Unit,
    onSaveDraft: (String) -> Unit,
    onEditMessage: (String, String) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onSendScheduledNow: (String) -> Unit = {},
    onTogglePin: (String) -> Unit,
    onToggleBookmark: (MessageEntity, String) -> Unit,
    onToggleReaction: (String, String) -> Unit,
    onVotePoll: (String, Int) -> Unit,
    onForwardMessage: (MessageEntity, String, String) -> Unit,
    onTranslateMessage: (MessageEntity) -> Unit,
    onQueueDownload: (fileName: String, fileType: String, sourceTitle: String, bytes: Long, mediaResKey: String) -> Unit,
    onOpenAiSummarize: (String) -> Unit,
    onUpdateNotificationProfile: (String) -> Unit,
    onNotify: (String) -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()

    var composerText by remember(chat?.id) { mutableStateOf(chat?.draftText.orEmpty()) }
    var draftHydrated by remember(chat?.id) { mutableStateOf(!chat?.draftText.isNullOrBlank()) }
    var replyTarget by remember { mutableStateOf<MessageEntity?>(null) }
    var editingTarget by remember { mutableStateOf<MessageEntity?>(null) }
    var selectedMessage by remember { mutableStateOf<MessageEntity?>(null) }
    var forwardTarget by remember { mutableStateOf<MessageEntity?>(null) }
    var previewMediaMessage by remember { mutableStateOf<MessageEntity?>(null) }
    var showScheduleSheet by remember { mutableStateOf(false) }
    var showScheduledQueue by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showHeaderMenu by remember { mutableStateOf(false) }
    var showPinnedBanner by remember(chat?.id) { mutableStateOf(true) }
    var isRecordingVoice by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }

    // Hydrate draft if Room emits chat asynchronously after initial composition
    LaunchedEffect(chat?.id, chat?.draftText) {
        if (!draftHydrated && chat != null) {
            if (composerText.isEmpty() && chat.draftText.isNotBlank()) {
                composerText = chat.draftText
            }
            draftHydrated = true
        }
    }

    val latestDraft by rememberUpdatedState(composerText)
    val latestOnSaveDraft by rememberUpdatedState(onSaveDraft)
    DisposableEffect(chat?.id) {
        onDispose {
            if (chat != null) {
                latestOnSaveDraft(latestDraft)
            }
        }
    }

    val scheduledMessages = remember(messages) {
        messages.filter { it.deliveryState == "SCHEDULED" }
    }

    // Zero-permission Android Photo Picker
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onSendMessage(
                composerText,
                "IMAGE",
                replyTarget?.id.orEmpty(),
                replyTarget?.let { "${it.senderName}: ${it.text.take(40)}" }.orEmpty(),
                uri.toString(),
                "Selected Photo",
                0,
                0L,
            )
            composerText = ""
            replyTarget = null
            onSaveDraft("")
        }
    }

    LaunchedEffect(isRecordingVoice) {
        if (isRecordingVoice) {
            recordingSeconds = 0
            while (isRecordingVoice) {
                delay(1000L)
                recordingSeconds += 1
            }
        }
    }

    val displayedMessages = remember(messages, searchQuery) {
        if (searchQuery.isBlank()) messages
        else messages.filter { it.text.contains(searchQuery, ignoreCase = true) || it.senderName.contains(searchQuery, ignoreCase = true) }
    }

    LaunchedEffect(displayedMessages.size) {
        if (displayedMessages.isNotEmpty() && searchQuery.isBlank()) {
            listState.animateScrollToItem(displayedMessages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .imePadding(),
    ) {
        // Header Bar
        Surface(
            color = MaterialTheme.colorScheme.background,
            tonalElevation = 0.dp,
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = {
                        onSaveDraft(composerText)
                        onBack()
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                    if (chat != null) {
                        TygramAvatar(
                            name = chat.title,
                            size = 38.dp,
                            accentHex = chat.accentHex,
                            isOnline = chat.isOnline,
                            isOfficial = chat.isOfficial,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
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
                            }
                            Text(
                                text = when {
                                    chat.kind == "SAVED" -> "Local vault"
                                    chat.isOnline -> "online"
                                    chat.memberCount > 0 -> "${chat.memberCount} members • Cloud chat"
                                    chat.kind == "CHANNEL" -> "Channel • Local workspace"
                                    else -> "Cloud chat (not E2E Secret Chat)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (chat.isOnline) TygramTheme.colors.accentBlue
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            val summarySource = messages.takeLast(12).joinToString(" | ") { "${it.senderName}: ${it.text}" }
                            onOpenAiSummarize(summarySource)
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = "AI summary preview",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Box {
                        IconButton(onClick = { showHeaderMenu = true }) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "Chat options")
                        }
                        DropdownMenu(
                            expanded = showHeaderMenu,
                            onDismissRequest = { showHeaderMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Search in conversation") },
                                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                                onClick = { showHeaderMenu = false; showSearchBar = !showSearchBar },
                            )
                            DropdownMenuItem(
                                text = { Text("Notifications: All") },
                                onClick = { showHeaderMenu = false; onUpdateNotificationProfile("All") },
                            )
                            DropdownMenuItem(
                                text = { Text("Notifications: Mentions Only") },
                                onClick = { showHeaderMenu = false; onUpdateNotificationProfile("Mentions Only") },
                            )
                            DropdownMenuItem(
                                text = { Text("Notifications: Silent") },
                                onClick = { showHeaderMenu = false; onUpdateNotificationProfile("Silent") },
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = showSearchBar) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search messages...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                        )
                        IconButton(onClick = { searchQuery = ""; showSearchBar = false }) {
                            Icon(Icons.Filled.Close, contentDescription = "Close search")
                        }
                    }
                }

                if (showPinnedBanner && !chat?.pinnedBanner.isNullOrBlank()) {
                    HorizontalDivider(color = TygramTheme.colors.divider, thickness = 0.6.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(2.5.dp)
                                .height(28.dp)
                                .clip(CircleShape)
                                .background(TygramTheme.colors.accentBlue)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pinned Message",
                                style = MaterialTheme.typography.labelSmall,
                                color = TygramTheme.colors.accentBlue,
                            )
                            Text(
                                text = chat?.pinnedBanner.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(onClick = { showPinnedBanner = false }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Dismiss pinned banner",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                if (scheduledMessages.isNotEmpty()) {
                    HorizontalDivider(color = TygramTheme.colors.divider, thickness = 0.6.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(TygramTheme.colors.accentBlueContainer.copy(alpha = 0.55f))
                            .clickable { showScheduledQueue = true }
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                            .testTag("scheduled_queue_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = "Scheduled messages",
                            tint = TygramTheme.colors.accentBlue,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${scheduledMessages.size} scheduled message${if (scheduledMessages.size == 1) "" else "s"} queued",
                            style = MaterialTheme.typography.labelMedium,
                            color = TygramTheme.colors.accentBlue,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "Manage",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }

                HorizontalDivider(color = TygramTheme.colors.divider, thickness = 0.6.dp)
            }
        }

        // Messages List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(displayedMessages, key = { it.id }) { msg ->
                MessageBubbleRow(
                    message = msg,
                    isGroupChat = chat?.kind == "GROUP" || chat?.kind == "SUPERGROUP",
                    onTapBubble = { selectedMessage = msg },
                    onTapMedia = { previewMediaMessage = msg },
                    onTapReaction = { emoji -> onToggleReaction(msg.id, emoji) },
                    onVotePoll = { idx -> onVotePoll(msg.id, idx) },
                    onDownloadMedia = {
                        onQueueDownload(
                            msg.mediaLabel.ifBlank { "tygram_media_${msg.id}" },
                            if (msg.kind == "VIDEO") "Video" else if (msg.kind == "DOCUMENT") "Document" else "Image",
                            chat?.title.orEmpty(),
                            msg.mediaSizeBytes.takeIf { it > 0L } ?: 2_400_000L,
                            msg.mediaResKey,
                        )
                    },
                )
            }
        }

        // Reply / Edit Strip
        AnimatedVisibility(visible = replyTarget != null || editingTarget != null) {
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (editingTarget != null) Icons.Outlined.Edit else Icons.AutoMirrored.Filled.Forward,
                        contentDescription = null,
                        tint = TygramTheme.colors.accentBlue,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (editingTarget != null) "Editing message" else "Reply to ${replyTarget?.senderName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TygramTheme.colors.accentBlue,
                        )
                        Text(
                            text = (editingTarget ?: replyTarget)?.text.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = {
                        replyTarget = null
                        editingTarget = null
                        composerText = ""
                    }) {
                        Icon(Icons.Filled.Close, contentDescription = "Cancel", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Composer Bar
        HorizontalDivider(color = TygramTheme.colors.divider, thickness = 0.6.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.testTag("composer_attach_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.AttachFile,
                    contentDescription = "Attach photo",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (isRecordingVoice) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp),
                    color = TygramTheme.colors.accentRed.copy(alpha = 0.14f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Recording local note • ${FormatUtils.formatDuration(recordingSeconds)}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = TygramTheme.colors.accentRed,
                        )
                        Text(
                            text = "Cancel",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.clickable { isRecordingVoice = false },
                        )
                    }
                }
            } else {
                TextField(
                    value = composerText,
                    onValueChange = {
                        composerText = it
                        onSaveDraft(it)
                    },
                    placeholder = { Text("Message...", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .testTag("composer_input"),
                    maxLines = 4,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedTextColor = MaterialTheme.colorScheme.onBackground,
                        unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
                    ),
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            if (composerText.isNotBlank() && !isRecordingVoice && editingTarget == null) {
                IconButton(
                    onClick = { showScheduleSheet = true },
                    modifier = Modifier.testTag("composer_schedule_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = "Schedule message",
                        tint = TygramTheme.colors.accentBlue,
                    )
                }
            }

            if (composerText.isNotBlank() || isRecordingVoice) {
                Surface(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable {
                            if (isRecordingVoice) {
                                isRecordingVoice = false
                                onSendMessage(
                                    "Voice note",
                                    "VOICE",
                                    "",
                                    "",
                                    "",
                                    "voice_${recordingSeconds}s.ogg",
                                    recordingSeconds.coerceAtLeast(1),
                                    0L,
                                )
                            } else if (editingTarget != null) {
                                onEditMessage(editingTarget!!.id, composerText)
                                editingTarget = null
                                composerText = ""
                                onSaveDraft("")
                            } else {
                                onSendMessage(
                                    composerText,
                                    "TEXT",
                                    replyTarget?.id.orEmpty(),
                                    replyTarget?.let { "${it.senderName}: ${it.text.take(40)}" }.orEmpty(),
                                    "",
                                    "",
                                    0,
                                    0L,
                                )
                                replyTarget = null
                                composerText = ""
                                onSaveDraft("")
                            }
                        }
                        .testTag("composer_send_button"),
                    shape = CircleShape,
                    color = TygramTheme.colors.accentBlue,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send message",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            } else {
                IconButton(onClick = { isRecordingVoice = true }) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = "Record voice note",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    // Message Action Sheet
    selectedMessage?.let { msg ->
        ModalBottomSheet(
            onDismissRequest = { selectedMessage = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            // Quick Reaction Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                listOf("👍", "❤️", "🔥", "👏", "🎯").forEach { emoji ->
                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable {
                                onToggleReaction(msg.id, emoji)
                                selectedMessage = null
                            },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(emoji, fontSize = 20.sp)
                        }
                    }
                }
            }
            HorizontalDivider(color = TygramTheme.colors.divider)
            MessageSheetOption(Icons.AutoMirrored.Filled.Forward, "Reply") {
                replyTarget = msg; selectedMessage = null
            }
            if (msg.isOutgoing && msg.kind == "TEXT") {
                MessageSheetOption(Icons.Outlined.Edit, "Edit") {
                    editingTarget = msg; composerText = msg.text; selectedMessage = null
                }
            }
            MessageSheetOption(Icons.AutoMirrored.Filled.Forward, "Forward") {
                forwardTarget = msg; selectedMessage = null
            }
            MessageSheetOption(Icons.Filled.PushPin, if (msg.isPinned) "Unpin" else "Pin") {
                onTogglePin(msg.id); selectedMessage = null
            }
            MessageSheetOption(Icons.Filled.Bookmark, if (msg.isBookmarked) "Remove Bookmark" else "Bookmark (Local)") {
                onToggleBookmark(msg, chat?.title ?: "Chat"); selectedMessage = null
            }
            MessageSheetOption(Icons.Outlined.Translate, "Translate Preview (AI)") {
                onTranslateMessage(msg); selectedMessage = null
            }
            MessageSheetOption(Icons.Outlined.ContentCopy, "Copy Text") {
                clipboard.setText(AnnotatedString(msg.text))
                onNotify("Copied to clipboard")
                selectedMessage = null
            }
            MessageSheetOption(Icons.Outlined.Schedule, "Duplicate as Scheduled (+1h)") {
                onSendMessage(msg.text, msg.kind, "", "", msg.mediaUri, msg.mediaLabel, 0, System.currentTimeMillis() + 3_600_000L)
                selectedMessage = null
            }
            MessageSheetOption(Icons.Outlined.Delete, "Delete", tint = TygramTheme.colors.accentRed) {
                onDeleteMessage(msg.id); selectedMessage = null
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    forwardTarget?.let { msg ->
        ModalBottomSheet(
            onDismissRequest = { forwardTarget = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Text(
                text = "Forward to...",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            )
            LazyColumn(modifier = Modifier.padding(bottom = 24.dp)) {
                items(allChats.filter { it.id != chat?.id }, key = { it.id }) { target ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onForwardMessage(msg, target.id, target.title)
                                forwardTarget = null
                            }
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TygramAvatar(name = target.title, size = 38.dp, accentHex = target.accentHex)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(target.title, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }

    if (showScheduleSheet) {
        ScheduleMessageSheet(
            draftPreview = composerText,
            onDismiss = { showScheduleSheet = false },
            onSchedule = { targetTs ->
                showScheduleSheet = false
                if (composerText.isNotBlank()) {
                    onSendMessage(
                        composerText,
                        "TEXT",
                        replyTarget?.id.orEmpty(),
                        replyTarget?.let { "${it.senderName}: ${it.text.take(40)}" }.orEmpty(),
                        "",
                        "",
                        0,
                        targetTs,
                    )
                    replyTarget = null
                    composerText = ""
                    onSaveDraft("")
                }
            },
        )
    }

    if (showScheduledQueue) {
        ScheduledQueueSheet(
            scheduledMessages = scheduledMessages,
            onDismiss = { showScheduledQueue = false },
            onSendNow = { msg ->
                onSendScheduledNow(msg.id)
                if (scheduledMessages.size <= 1) showScheduledQueue = false
            },
            onDelete = { msg ->
                onDeleteMessage(msg.id)
                if (scheduledMessages.size <= 1) showScheduledQueue = false
            },
        )
    }

    previewMediaMessage?.let { msg ->
        MediaPreviewDialog(
            message = msg,
            onDismiss = { previewMediaMessage = null },
            onSaveToDownloads = {
                onQueueDownload(
                    msg.mediaLabel.ifBlank { "tygram_media_${msg.id}" },
                    if (msg.kind == "VIDEO") "Video" else "Image",
                    chat?.title.orEmpty(),
                    msg.mediaSizeBytes.takeIf { it > 0L } ?: 2_400_000L,
                    msg.mediaResKey,
                )
                previewMediaMessage = null
            },
        )
    }
}

@Composable
private fun MessageSheetOption(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onBackground,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = tint)
    }
}

@Composable
private fun MessageBubbleRow(
    message: MessageEntity,
    isGroupChat: Boolean,
    onTapBubble: () -> Unit,
    onTapMedia: () -> Unit,
    onTapReaction: (String) -> Unit,
    onVotePoll: (Int) -> Unit,
    onDownloadMedia: () -> Unit,
) {
    val isOut = message.isOutgoing
    val bubbleColor = if (isOut) TygramTheme.colors.bubbleOutgoing else TygramTheme.colors.bubbleIncoming
    val textColor = if (isOut) TygramTheme.colors.bubbleOutgoingText else MaterialTheme.colorScheme.onSurface
    val bubbleShape = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = if (isOut) 18.dp else 4.dp,
        bottomEnd = if (isOut) 4.dp else 18.dp,
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isOut) Alignment.End else Alignment.Start,
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = if (isOut) Arrangement.End else Arrangement.Start,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (!isOut && isGroupChat) {
                TygramAvatar(name = message.senderName, size = 30.dp)
                Spacer(modifier = Modifier.width(8.dp))
            }

            Column(horizontalAlignment = if (isOut) Alignment.End else Alignment.Start) {
                Surface(
                    modifier = Modifier
                        .widthIn(max = 296.dp)
                        .clip(bubbleShape)
                        .clickable { onTapBubble() },
                    shape = bubbleShape,
                    color = bubbleColor,
                ) {
                    Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)) {
                        if (!isOut && isGroupChat) {
                            Text(
                                text = message.senderName,
                                style = MaterialTheme.typography.labelMedium,
                                color = TygramTheme.colors.accentBlue,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                        }

                        if (message.forwardedFrom.isNotBlank()) {
                            Text(
                                text = "Forwarded from ${message.forwardedFrom}",
                                style = MaterialTheme.typography.labelSmall,
                                color = textColor.copy(alpha = 0.72f),
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }

                        if (message.replyToPreview.isNotBlank()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.Black.copy(alpha = 0.18f))
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .height(20.dp)
                                        .background(Color.White.copy(alpha = 0.75f))
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = message.replyToPreview,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = textColor.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                        }

                        // Media content
                        if (message.mediaUri.isNotBlank()) {
                            AsyncImage(
                                model = message.mediaUri,
                                contentDescription = message.mediaLabel,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onTapMedia() }
                                    .testTag("message_media_preview_${message.id}"),
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        } else if (message.mediaResKey.isNotBlank()) {
                            val drawableId = MediaDrawableMapper.resolve(message.mediaResKey)
                            if (drawableId != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(150.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onTapMedia() }
                                        .testTag("message_media_preview_${message.id}"),
                                ) {
                                    Image(
                                        painter = painterResource(id = drawableId),
                                        contentDescription = message.mediaLabel,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    if (message.kind == "VIDEO") {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .align(Alignment.Center)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.65f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = "Video", tint = Color.White)
                                        }
                                        Surface(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(8.dp),
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color.Black.copy(alpha = 0.72f),
                                        ) {
                                            Text(
                                                text = FormatUtils.formatDuration(message.mediaDurationSec),
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                        }

                        if (message.kind == "DOCUMENT") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.Black.copy(alpha = 0.18f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onDownloadMedia() },
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Outlined.Description, null, tint = textColor)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = message.mediaLabel.ifBlank { "Document" },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = textColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = FormatUtils.formatBytes(message.mediaSizeBytes),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = textColor.copy(alpha = 0.72f),
                                        )
                                    }
                                    Icon(Icons.Outlined.Download, contentDescription = "Save to Downloads", tint = textColor)
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                        }

                        if (message.kind == "VOICE") {
                            var playingPreview by remember(message.id) { mutableStateOf(false) }
                            val waveformBars = remember(message.id) {
                                listOf(6, 12, 18, 9, 20, 14, 22, 10, 16, 11, 19, 8, 15, 7)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .padding(vertical = 2.dp)
                                    .clickable { playingPreview = !playingPreview },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = "Voice note preview",
                                        tint = textColor,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.height(22.dp),
                                    ) {
                                        waveformBars.forEachIndexed { idx, h ->
                                            val active = playingPreview && idx < 7
                                            Box(
                                                modifier = Modifier
                                                    .width(3.dp)
                                                    .height(h.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (active) Color.White
                                                        else textColor.copy(alpha = 0.45f)
                                                    ),
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${if (playingPreview) "Previewing" else "Voice note"} • ${FormatUtils.formatDuration(message.mediaDurationSec)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = textColor.copy(alpha = 0.85f),
                                    )
                                }
                            }
                        }

                        if (message.kind == "POLL" && message.pollQuestion.isNotBlank()) {
                            val options = message.pollOptionsCsv.split("|").filter { it.isNotBlank() }
                            Text(
                                text = message.pollQuestion,
                                style = MaterialTheme.typography.titleSmall,
                                color = textColor,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            options.forEachIndexed { idx, opt ->
                                val picked = message.pollSelectedIndex == idx
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(
                                            1.dp,
                                            if (picked) Color.White else Color.White.copy(alpha = 0.25f),
                                            RoundedCornerShape(10.dp),
                                        )
                                        .clickable { onVotePoll(idx) },
                                    color = if (picked) Color.White.copy(alpha = 0.22f) else Color.Transparent,
                                ) {
                                    Text(
                                        text = if (picked) "✓ $opt" else opt,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = textColor,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                        }

                        if (message.text.isNotBlank() && message.kind != "POLL") {
                            Text(
                                text = message.text,
                                style = MaterialTheme.typography.bodyLarge,
                                color = textColor,
                            )
                            val firstUrl = remember(message.text) { extractFirstUrl(message.text) }
                            if (firstUrl != null) {
                                LinkPreviewCard(url = firstUrl, tintColor = textColor)
                            }
                        }

                        if (message.translatedText.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.Black.copy(alpha = 0.2f),
                            ) {
                                Text(
                                    text = message.translatedText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = textColor.copy(alpha = 0.9f),
                                    modifier = Modifier.padding(8.dp),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(3.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.align(Alignment.End),
                        ) {
                            if (message.deliveryState == "SCHEDULED") {
                                Text(
                                    text = "Scheduled · ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = textColor.copy(alpha = 0.7f),
                                )
                            }
                            if (message.isEdited) {
                                Text(
                                    text = "edited · ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = textColor.copy(alpha = 0.7f),
                                )
                            }
                            Text(
                                text = FormatUtils.shortClock(message.timestamp),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = textColor.copy(alpha = 0.72f),
                            )
                            if (isOut) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Filled.DoneAll,
                                    contentDescription = "Read",
                                    tint = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }
                    }
                }

                // Reactions row
                if (message.reactionsCsv.isNotBlank()) {
                    val pairs = message.reactionsCsv.split(",").filter { it.contains(":") }
                    if (pairs.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            pairs.forEach { entry ->
                                val (emoji, countStr) = entry.split(":", limit = 2)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onTapReaction(emoji) },
                                ) {
                                    Text(
                                        text = "$emoji $countStr",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
