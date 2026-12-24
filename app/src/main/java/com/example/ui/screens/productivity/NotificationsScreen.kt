package com.example.ui.screens.productivity

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoMode
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.DynamicFeed
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.example.core.database.NotificationEntity
import com.example.domain.model.FormatUtils
import com.example.domain.model.NotificationCategory
import com.example.ui.theme.TygramEmptyState
import com.example.ui.theme.TygramTheme

@Composable
fun NotificationsScreen(
    notifications: List<NotificationEntity>,
    activeProfile: String,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onOpenTarget: (targetType: String, targetId: String) -> Unit,
) {
    var selectedCategory by remember { mutableStateOf(NotificationCategory.ALL) }

    val filtered = remember(notifications, selectedCategory) {
        if (selectedCategory == NotificationCategory.ALL) notifications
        else notifications.filter { it.category == selectedCategory.name }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("Notifications", style = MaterialTheme.typography.displayMedium)
                Text(
                    text = "Profile: $activeProfile",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onMarkAllRead) {
                Icon(Icons.Outlined.DoneAll, contentDescription = "Mark all read")
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            NotificationCategory.entries.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat.label) },
                )
            }
        }

        HorizontalDivider(color = TygramTheme.colors.divider, thickness = 0.6.dp)

        LazyColumn(contentPadding = PaddingValues(bottom = 96.dp)) {
            if (filtered.isEmpty()) {
                item(key = "empty") {
                    TygramEmptyState(
                        icon = Icons.Outlined.NotificationsNone,
                        title = "All caught up",
                        subtitle = "New mentions, channel posts, and automation alerts will appear here.",
                    )
                }
            } else {
                items(filtered, key = { it.id }) { notif ->
                    val icon = when (notif.targetType) {
                        "FEED" -> Icons.Outlined.DynamicFeed
                        "AUTOMATION" -> Icons.Outlined.AutoMode
                        else -> Icons.Outlined.ChatBubbleOutline
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (notif.isRead) MaterialTheme.colorScheme.background
                                else TygramTheme.colors.accentBlue.copy(alpha = 0.06f)
                            )
                            .clickable {
                                onMarkRead(notif.id)
                                onOpenTarget(notif.targetType, notif.targetId)
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Surface(
                            modifier = Modifier.size(42.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(icon, null, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(notif.title, style = MaterialTheme.typography.titleSmall)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        FormatUtils.relativeTime(notif.timestamp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (!notif.isRead) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(TygramTheme.colors.accentBlue)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = notif.body,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    HorizontalDivider(
                        color = TygramTheme.colors.divider,
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(start = 70.dp),
                    )
                }
            }
        }
    }
}
